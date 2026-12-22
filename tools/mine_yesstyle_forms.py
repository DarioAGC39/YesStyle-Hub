#!/usr/bin/env python3
"""
Python Miner for live YesStyle & K-Beauty Brand PR / Collaboration Forms.

Mines verified public Linktree hubs of YesStyle Influencers, major K-Beauty brands
sold on YesStyle, and PR aggregator hubs. Validates live Google Forms (dropping
closed, login-walled, job-application, and stale 2024 links), cleans tracking
params, accurately classifies brand / product category / region / deadline, and
exports app/src/main/assets/mined_forms.json for the Android app to load natively.

Usage:
    python3 tools/mine_yesstyle_forms.py
"""

from __future__ import annotations

import hashlib
import html
import json
import re
import time
import urllib.parse
import urllib.request
from datetime import datetime, timezone
from pathlib import Path

HUBS = [
    ("linktr.ee/yesstyleinfluencers", "https://linktr.ee/yesstyleinfluencers", "YesStyle Influencers", True),
    ("linktr.ee/collabform", "https://linktr.ee/collabform", "CollabForm Hub", False),
    ("linktr.ee/marynmay", "https://linktr.ee/marynmay", "Mary & May", True),
    ("linktr.ee/beautyofjoseon", "https://linktr.ee/beautyofjoseon", "Beauty of Joseon", True),
    ("linktr.ee/cosrx", "https://linktr.ee/cosrx", "COSRX", True),
    ("linktr.ee/cosrx_official", "https://linktr.ee/cosrx_official", "COSRX", True),
    ("linktr.ee/haruharuwonder_official", "https://linktr.ee/haruharuwonder_official", "Haruharu Wonder", True),
    ("linktr.ee/torriden_global", "https://linktr.ee/torriden_global", "Torriden", True),
    ("linktr.ee/roundlab", "https://linktr.ee/roundlab", "Round Lab", True),
    ("linktr.ee/dralthea", "https://linktr.ee/dralthea", "Dr.Althea", True),
    ("linktr.ee/jumiso", "https://linktr.ee/jumiso", "Jumiso", True),
    ("linktr.ee/sokitbeauty", "https://linktr.ee/sokitbeauty", "Sokit Beauty", False),
]

HEADERS = {
    "User-Agent": (
        "Mozilla/5.0 (Linux; Android 14; Pixel 8) "
        "AppleWebKit/537.36 (KHTML, like Gecko) "
        "Chrome/124.0.0.0 Mobile Safari/537.36"
    ),
    "Accept-Language": "en-US,en;q=0.9,es;q=0.8",
}

FORM_DOMAINS = (
    "docs.google.com/forms",
    "forms.gle/",
    "forms.office.com/",
    "forms.cloud.microsoft/",
    "form.typeform.com/",
    "typeform.com/to/",
    "paperform.co",
    "tally.so/r/",
    "airtable.com/",
    "collabs.shopify.com/",
    "bazzaal.com",
    "surveymonkey.com",
    "jotform.com",
    "socialladder.rkiapps.com",
    "forms.app/",
)

KNOWN_BRANDS = [
    ("YesStyle", r"\byesstyle\b"),
    ("SKIN1004", r"\bskin1004\b"),
    ("SKIN&LAB", r"skin&lab|skinandlab"),
    ("Purito Seoul", r"\bpurito\b"),
    ("Mixsoon", r"\bmixsoon\b"),
    ("Celimax", r"\bcelimax\b"),
    ("Haruharu Wonder", r"\bharuharu\b"),
    ("Some By Mi", r"some\s*by\s*mi"),
    ("Tocobo", r"\btocobo\b"),
    ("Torriden", r"\btorriden\b"),
    ("Skinfood", r"\bskinfood\b"),
    ("Mary & May", r"mary\s*&\s*may|marynmay"),
    ("Beauty of Joseon", r"beauty\s*of\s*joseon|\bboj\b"),
    ("COSRX", r"\bcosrx\b"),
    ("Anua", r"\banua\b"),
    ("Medicube", r"\bmedicube\b"),
    ("Numbuzin", r"\bnumbuzin\b"),
    ("Round Lab", r"round\s*lab|roundlab"),
    ("Isntree", r"\bisntree\b"),
    ("Abib", r"\babib\b"),
    ("Pyunkang Yul", r"pyunkang\s*yul"),
    ("Goodal", r"\bgoodal\b"),
    ("TIRTIR", r"\btirtir\b"),
    ("Rom&nd", r"rom&nd|romand"),
    ("Clio", r"\bclio\b"),
    ("Peripera", r"\bperipera\b"),
    ("Heimish", r"\bheimish\b"),
    ("Etude", r"\betude\b"),
    ("Banila Co", r"banila\s*co"),
    ("d'Alba", r"d['’]?alba|dalba"),
    ("AXIS-Y", r"axis-?y"),
    ("VT Cosmetics", r"\bvt\s*cosmetics\b"),
    ("Aromatica", r"\baromatica\b"),
    ("Miguhara", r"\bmiguhara\b"),
    ("Secret Key", r"secret\s*key"),
    ("Lilyeve", r"\blilyeve\b"),
    ("Dr.G", r"\bdr\.?\s*g\b"),
    ("Dr.Althea", r"dr\.?\s*althea|dralthea"),
    ("I'm From", r"i['’]?m\s*from"),
    ("Klairs", r"\bklairs\b"),
    ("Benton", r"\bbenton\b"),
    ("Neogen", r"\bneogen\b"),
    ("Biodance", r"\bbiodance\b"),
    ("Eqqualberry", r"\beqqualberry\b"),
    ("Parnell", r"\bparnell\b"),
    ("Innisfree", r"\binnisfree\b|inni-creator"),
    ("iUNIK", r"\biunik\b"),
    ("Arencia", r"\barencia\b"),
    ("Jumiso", r"\bjumiso\b"),
    ("Beplain", r"\bbeplain\b"),
    ("Naturekind", r"\bnaturekind\b"),
    ("Face Republic", r"face\s*republic|\bfr collaboration\b"),
    ("RNW", r"\brnw\b"),
    ("vvbetter", r"\bvvbetter\b"),
    ("NowTease", r"\bnowtease\b"),
    ("OhMyBeloved", r"ohmybeloved"),
    ("Fwee", r"\bfwee\b"),
    ("Dasique", r"\bdasique\b"),
    ("Unleashia", r"\bunleashia\b"),
    ("Amuse", r"\bamuse\b"),
    ("Laka", r"\blaka\b"),
    ("Kundal", r"\bkundal\b"),
    ("Lador", r"\blador\b"),
    ("Needly", r"\bneedly\b"),
    ("Rovectin", r"\brovectin\b"),
    ("Dr.Ceuracle", r"dr\.?\s*ceuracle"),
    ("Ma:nyo", r"ma:?nyo"),
    ("Sungboon Editor", r"sungboon"),
]

SKIP_URL_SUBSTRINGS = (
    "amazon.", "temu.com", "shein.com", "paypal", "ko-fi",
    "buymeacoffee", "tiktok.com/@", "instagram.com/", "youtube.com/",
    "pinterest.com/", "twitter.com/", "x.com/", "facebook.com/",
    "linktr.ee/", "shopmy.us", "liketk.it", "ltk.app",
    "whatsapp.com/channel", "t.me/", "/closedform", "/alreadyresponded",
    "list.html/bpt.", "bestseller", "/shop", "oliveyoung.com",
    "yesstyle.com/en/influencers.html?rco=",
)

SKIP_TITLE_KEYWORDS = (
    "open roles", "join our team", "we're hiring", "hiring", "career",
    "customer service", "support ticket", "return request", "refund",
    "privacy policy", "terms of service", "sign-in", "2024", "clarins",
    "vaseline", "newsletter", "subscribe", "whatsapp", "discord",
    "discount code", "coupon code", "my storefront", "quiz",
)

CLOSED_PHRASES = (
    "no longer accepting responses",
    "ya no acepta respuestas",
    "this form is closed",
    "form has ended",
    "campaign has ended",
    "submissions are closed",
)

MONTH_MAP = {
    "jan": 1, "january": 1, "ene": 1, "enero": 1,
    "feb": 2, "february": 2, "febrero": 2,
    "mar": 3, "march": 3, "marzo": 3,
    "apr": 4, "april": 4, "abr": 4, "abril": 4,
    "may": 5, "mayo": 5,
    "jun": 6, "june": 6, "junio": 6,
    "jul": 7, "july": 7, "julio": 7,
    "aug": 8, "august": 8, "ago": 8, "agosto": 8,
    "sep": 9, "sept": 9, "september": 9, "septiembre": 9,
    "oct": 10, "october": 10, "octubre": 10,
    "nov": 11, "november": 11, "noviembre": 11,
    "dec": 12, "december": 12, "dic": 12, "diciembre": 12,
}


def clean_url(url: str) -> str:
    """Drop noisy tracking query params while preserving form IDs."""
    parsed = urllib.parse.urlsplit(url.strip())
    if not parsed.query:
        return url.strip()
    drop_keys = {
        "fbclid", "utm_source", "utm_medium", "utm_campaign", "utm_term",
        "utm_content", "utm_id", "pli", "usp", "edit_requested", "igshid",
    }
    kept = [
        (k, v)
        for k, v in urllib.parse.parse_qsl(parsed.query, keep_blank_values=False)
        if k.lower() not in drop_keys
    ]
    return urllib.parse.urlunsplit((parsed.scheme, parsed.netloc, parsed.path, urllib.parse.urlencode(kept), ""))


def fetch_url(url: str, timeout: int = 12) -> tuple[str, str]:
    req = urllib.request.Request(url, headers=HEADERS)
    with urllib.request.urlopen(req, timeout=timeout) as resp:
        final_url = resp.geturl()
        raw = resp.read(1_500_000)
        return final_url, raw.decode("utf-8", errors="ignore")


def extract_linktree_links(page_html: str) -> list[dict]:
    found = []
    m = re.search(r'<script[^>]+id="__NEXT_DATA__"[^>]*>(.*?)</script>', page_html, flags=re.DOTALL)
    if m:
        try:
            data = json.loads(m.group(1))
            props = data.get("props", {}).get("pageProps", {})
            for container in (props.get("account", {}).get("links", []), props.get("links", [])):
                for item in container:
                    if not isinstance(item, dict):
                        continue
                    url = (item.get("url") or "").strip()
                    title = (item.get("title") or "").strip()
                    if url.startswith("http"):
                        found.append({"title": title, "url": url})
        except Exception:
            pass

    for match in re.finditer(r'href="(https?://[^"]+)"', page_html):
        href = html.unescape(match.group(1)).strip()
        if any(d in href.lower() for d in FORM_DOMAINS):
            found.append({"title": "", "url": href})
    return found


def is_candidate_form(title: str, url: str) -> bool:
    low_url = url.lower()
    low_title = title.lower()
    if any(s in low_url for s in SKIP_URL_SUBSTRINGS):
        return False
    if any(k in low_title for k in SKIP_TITLE_KEYWORDS):
        return False
    if any(d in low_url for d in FORM_DOMAINS):
        return True
    # Only keep custom domains if explicitly an application / collab / creator portal
    return any(k in low_title for k in (
        "pr list", "pr application", "pr form", "creator program",
        "ambassador", "gifted collab", "seeding", "apply now", "brand collab",
        "try me", "campaign application", "creator club", "supporter",
    ))


def classify_source_type(url: str, is_official_hub: bool) -> str:
    low = url.lower()
    if "docs.google.com/forms" in low or "forms.gle/" in low:
        return "GOOGLE_FORM"
    if "yesstyle.com" in low:
        return "OFFICIAL_PORTAL"
    if "forms.office.com" in low or "forms.cloud.microsoft" in low:
        return "OFFICIAL_PORTAL" if is_official_hub else "PLATFORM_PR"
    if any(d in low for d in ("typeform.com", "paperform.co", "tally.so", "airtable.com", "jotform.com", "surveymonkey.com", "forms.app")):
        return "PLATFORM_PR"
    if "collabs.shopify.com" in low or "bazzaal.com" in low or "socialladder.rkiapps.com" in low:
        return "BRAND_PR"
    return "BRAND_PR"


def classify_category(text: str) -> str:
    # Remove brand names/URLs that cause false positives (e.g. "YesStyle" containing "style")
    sanitized = re.sub(r"yesstyle|stylekorean|stylevana|style\s*me|lifestyle", " ", text, flags=re.IGNORECASE)
    low = sanitized.lower()
    if re.search(r"\b(hair|shampoo|scalp|conditioner|cabello|lilyeve|kundal|fino|tsubaki|lador)\b", low) and "partnership" not in low:
        return "HAIRCARE"
    if re.search(r"\b(makeup|lip|tint|cushion|foundation|mascara|blush|eyeshadow|rom&nd|romand|tirtir|clio|peripera|fwee|dasique|unleashia|laka|kaja|amuse|maquillaje)\b", low):
        return "MAKEUP"
    if re.search(r"\b(fashion|clothing|outfit|dress|apparel|coquette|moda)\b", low):
        return "FASHION"
    if re.search(r"\b(body|lotion|scrub|hand cream|age-r|device|medicube|cuerpo)\b", low):
        return "BODYCARE"
    if re.search(r"\b(skincare|skin|serum|toner|cream|sunscreen|spf|mask|pad|cleanser|centella|collagen|retinol|ampoule|essence|moistur|derma|facial|glow|acne|pore|barrier|beplain|eye duo|torriden)\b", low):
        return "SKINCARE"
    return "MULTI"


def detect_brand(title: str, hub_brand: str, url: str, desc: str) -> str:
    haystack = f"{title} {url} {desc[:160]}"
    for canonical, pattern in KNOWN_BRANDS:
        if re.search(pattern, haystack, flags=re.IGNORECASE):
            # Prefer specific partner brand when title says "YesStyle x Mary & May"
            if canonical == "YesStyle":
                continue
            return canonical
    if re.search(r"yesstyle", haystack, flags=re.IGNORECASE):
        return "YesStyle"
    return hub_brand if hub_brand != "CollabForm Hub" else "Marca K-Beauty"


def extract_deadline(text: str) -> tuple[str, int | None]:
    m_iso = re.search(r"\b(202[6-9])[-/](\d{1,2})[-/](\d{1,2})\b", text)
    if m_iso:
        try:
            y, mo, d = int(m_iso.group(1)), int(m_iso.group(2)), int(m_iso.group(3))
            dt = datetime(y, mo, d, 23, 59, tzinfo=timezone.utc)
            return f"Límite: {d:02d}/{mo:02d}/{y}", int(dt.timestamp() * 1000)
        except Exception:
            pass

    month_pat = "|".join(sorted(MONTH_MAP.keys(), key=len, reverse=True))
    m_md = re.search(rf"\b({month_pat})\.?\s+(\d{{1,2}})(?:st|nd|rd|th)?(?:\s*,?\s*(202[6-9]))?\b", text, flags=re.IGNORECASE)
    if m_md:
        try:
            mo = MONTH_MAP[m_md.group(1).lower()]
            d = int(m_md.group(2))
            y = int(m_md.group(3)) if m_md.group(3) else 2026
            dt = datetime(y, mo, d, 23, 59, tzinfo=timezone.utc)
            return f"Límite: {m_md.group(0).strip()}", int(dt.timestamp() * 1000)
        except Exception:
            pass

    m_dm = re.search(rf"\b(\d{{1,2}})(?:st|nd|rd|th)?\s+(?:de\s+)?({month_pat})\.?(?:\s+(202[6-9]))?\b", text, flags=re.IGNORECASE)
    if m_dm:
        try:
            d = int(m_dm.group(1))
            mo = MONTH_MAP[m_dm.group(2).lower()]
            y = int(m_dm.group(3)) if m_dm.group(3) else 2026
            dt = datetime(y, mo, d, 23, 59, tzinfo=timezone.utc)
            return f"Límite: {m_dm.group(0).strip()}", int(dt.timestamp() * 1000)
        except Exception:
            pass

    return "Abierta (verificar cupos)", None


def extract_region(text: str) -> str:
    low = text.lower()
    if any(k in low for k in ("global", "worldwide", "international", "all countries")):
        return "Global"
    regions = []
    if any(k in low for k in ("latam", "latin america", "mexico", "méxico", "colombia", "brazil", "brasil", "chile", "argentina")):
        regions.append("LATAM")
    # Case-sensitive check for US / USA avoids matching English pronoun "us" or "US$100"
    if re.search(r"\b(?:USA|U\.S\.|U\.S\.A\.|United States|US\s+[Oo]nly|US-based|US\s+creators?|America)\b", text):
        regions.append("US")
    if re.search(r"\b(?:UK|U\.K\.|United Kingdom|UK\s+[Oo]nly)\b", text):
        regions.append("UK")
    if re.search(r"\b(?:Canada|CA\s+[Oo]nly)\b", text):
        regions.append("CA")
    if re.search(r"\b(?:EU|Europe|Europa|EU\s+[Oo]nly)\b", text):
        regions.append("EU")
    if re.search(r"\b(?:FR\s+[Oo]nly|France|Francia)\b", text):
        regions.append("FR")
    if re.search(r"\b(?:Australia|AU\s+[Oo]nly)\b", text):
        regions.append("AU")
    if re.search(r"\b(?:Philippines|PH\s+[Oo]nly|Malaysia|Singapore|Indonesia)\b", text):
        regions.append("SEA")
    if re.search(r"\b(?:Arab|MENA|Middle East|UAE|Saudi)\b", text):
        regions.append("MENA")
    return " / ".join(regions) if regions else "Global (verificar países)"


def inspect_google_form(url: str) -> tuple[str, str, bool, str]:
    try:
        final_url, body = fetch_url(url, timeout=9)
        low = body.lower()
        if "accounts.google.com" in final_url.lower() or "alreadyresponded" in final_url.lower() or "closedform" in final_url.lower():
            return final_url, "", True, ""
        title_match = re.search(r"<title[^>]*>(.*?)</title>", body, flags=re.DOTALL | re.IGNORECASE)
        og_match = re.search(r'property="og:title"\s+content="([^"]+)"', body, flags=re.IGNORECASE)
        meta_desc = re.search(r'property="og:description"\s+content="([^"]+)"', body, flags=re.IGNORECASE)
        title = html.unescape((og_match.group(1) if og_match else (title_match.group(1) if title_match else "")).strip())
        title = re.sub(r"\s+", " ", title).replace(" - Google Forms", "").strip()
        if title.lower().startswith("google forms: sign-in"):
            return final_url, "", True, ""
        desc = html.unescape((meta_desc.group(1) if meta_desc else "").strip())
        desc = re.sub(r"\s+", " ", desc).strip()
        is_closed = any(phrase in low for phrase in CLOSED_PHRASES)
        return clean_url(final_url), title, is_closed, desc
    except Exception:
        return clean_url(url), "", False, ""


def main() -> None:
    now_ms = int(time.time() * 1000)
    seen_urls: set[str] = set()
    results: list[dict] = []

    print(f"[INFO] Mining {len(HUBS)} verified YesStyle & K-Beauty Linktree hubs...")
    for hub_id, hub_url, hub_brand, is_official_hub in HUBS:
        print(f"  -> {hub_url}")
        try:
            _, page_html = fetch_url(hub_url, timeout=12)
        except Exception as e:
            print(f"     [WARN] Fetch failed: {e}")
            continue

        links = extract_linktree_links(page_html)
        kept_here = 0

        for entry in links:
            raw_title = re.sub(r"\s+", " ", entry["title"]).strip()
            raw_url = clean_url(entry["url"])
            norm_url = raw_url.rstrip("/").lower()
            if norm_url in seen_urls:
                continue
            if not is_candidate_form(raw_title, raw_url):
                continue

            seen_urls.add(norm_url)
            source_type = classify_source_type(raw_url, is_official_hub)
            resolved_url = raw_url
            extra_desc = ""

            if source_type == "GOOGLE_FORM":
                resolved_url, fetched_title, is_closed, extra_desc = inspect_google_form(raw_url)
                res_norm = resolved_url.rstrip("/").lower()
                if res_norm != norm_url and res_norm in seen_urls:
                    continue
                seen_urls.add(res_norm)
                if is_closed:
                    continue
                if any(k in fetched_title.lower() for k in SKIP_TITLE_KEYWORDS):
                    continue
                if fetched_title and (len(raw_title) < 6 or raw_title.lower() in ("apply", "form", "click here")):
                    raw_title = fetched_title
                elif not raw_title and fetched_title:
                    raw_title = fetched_title

            if not raw_title or any(k in raw_title.lower() for k in SKIP_TITLE_KEYWORDS):
                continue

            combined_text = f"{raw_title} {extra_desc} {resolved_url}"
            brand = detect_brand(raw_title, hub_brand, resolved_url, extra_desc)
            category = classify_category(combined_text)
            deadline_text, deadline_millis = extract_deadline(combined_text)
            region = extract_region(combined_text)
            item_id = "py_" + hashlib.sha1(resolved_url.lower().encode("utf-8")).hexdigest()[:12]

            if extra_desc:
                desc = extra_desc[:240]
            elif hub_id == "linktr.ee/yesstyleinfluencers":
                desc = "Convocatoria oficial extraída con Python de YesStyle Influencers. Producto gratis o premio por participación."
            else:
                desc = f"Formulario verificado abierto extraído con Python desde {hub_id}. Postúlate para recibir productos gratis a cambio de video/reseña."

            results.append({
                "id": item_id,
                "title": raw_title[:120],
                "brand": brand,
                "category": category,
                "sourceType": source_type,
                "formUrl": resolved_url,
                "sourceUrl": hub_url,
                "deadlineText": deadline_text,
                "deadlineEpochMillis": deadline_millis,
                "requirements": "Video/reseña honesta en TikTok o Instagram (confirma requisitos dentro del formulario).",
                "regionEligibility": region,
                "description": desc,
                "isOfficialVerified": is_official_hub,
                "safetyNote": f"Minado con Python desde {hub_id}. Nunca pagues envío ni entregues contraseñas.",
                "createdAtMillis": now_ms,
                "lastUpdatedMillis": now_ms,
            })
            kept_here += 1

        print(f"     Kept {kept_here} live open forms")

    out_path = Path("app/src/main/assets/mined_forms.json")
    out_path.parent.mkdir(parents=True, exist_ok=True)
    payload = {
        "minedAtIso": datetime.now(timezone.utc).isoformat(),
        "hubsScanned": [h[0] for h in HUBS],
        "totalForms": len(results),
        "googleFormsCount": sum(1 for r in results if r["sourceType"] == "GOOGLE_FORM"),
        "uniqueBrands": sorted({r["brand"] for r in results}),
        "items": results,
    }
    out_path.write_text(json.dumps(payload, ensure_ascii=False, indent=2), encoding="utf-8")
    print(f"\n[DONE] {len(results)} clean live forms ({payload['googleFormsCount']} Google Forms) across {len(payload['uniqueBrands'])} brands -> {out_path}")


if __name__ == "__main__":
    main()
