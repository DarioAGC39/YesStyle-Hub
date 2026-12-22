package com.example.sync

import android.util.Log
import com.example.data.ApplicationStatus
import com.example.data.OpportunityEntity
import com.example.data.ProductCategory
import com.example.data.SourceType
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import okhttp3.OkHttpClient
import okhttp3.Request
import org.json.JSONObject
import java.net.URI
import java.security.MessageDigest
import java.util.Calendar
import java.util.Locale
import java.util.TimeZone
import java.util.concurrent.TimeUnit

private const val TAG = "DirectFormMiner"

data class DirectMineHub(
    val id: String,
    val url: String,
    val defaultBrand: String,
    val isOfficialHub: Boolean
)

data class DirectMineResult(
    val items: List<OpportunityEntity>,
    val hubsChecked: Int,
    val hubsSucceeded: Int,
    val closedSkipped: Int,
    val timestampMillis: Long
)

object DirectFormMiner {

    private const val USER_AGENT =
        "Mozilla/5.0 (Linux; Android 14; Pixel 8) AppleWebKit/537.36 " +
            "(KHTML, like Gecko) Chrome/124.0.0.0 Mobile Safari/537.36"

    private val client: OkHttpClient by lazy {
        OkHttpClient.Builder()
            .connectTimeout(10, TimeUnit.SECONDS)
            .readTimeout(12, TimeUnit.SECONDS)
            .followRedirects(true)
            .followSslRedirects(true)
            .build()
    }

    val HUBS = listOf(
        DirectMineHub("linktr.ee/yesstyleinfluencers", "https://linktr.ee/yesstyleinfluencers", "YesStyle Influencers", true),
        DirectMineHub("linktr.ee/collabform", "https://linktr.ee/collabform", "CollabForm Hub", false),
        DirectMineHub("linktr.ee/marynmay", "https://linktr.ee/marynmay", "Mary & May", true),
        DirectMineHub("linktr.ee/beautyofjoseon", "https://linktr.ee/beautyofjoseon", "Beauty of Joseon", true),
        DirectMineHub("linktr.ee/cosrx_official", "https://linktr.ee/cosrx_official", "COSRX", true),
        DirectMineHub("linktr.ee/cosrx", "https://linktr.ee/cosrx", "COSRX", true),
        DirectMineHub("linktr.ee/haruharuwonder_official", "https://linktr.ee/haruharuwonder_official", "Haruharu Wonder", true),
        DirectMineHub("linktr.ee/torriden_global", "https://linktr.ee/torriden_global", "Torriden", true),
        DirectMineHub("linktr.ee/roundlab", "https://linktr.ee/roundlab", "Round Lab", true),
        DirectMineHub("linktr.ee/dralthea", "https://linktr.ee/dralthea", "Dr.Althea", true),
        DirectMineHub("linktr.ee/jumiso", "https://linktr.ee/jumiso", "Jumiso", true),
        DirectMineHub("linktr.ee/sokitbeauty", "https://linktr.ee/sokitbeauty", "Sokit Beauty", false)
    )

    private val FORM_DOMAINS = listOf(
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
        "forms.app/"
    )

    private val SKIP_URL_SUBSTRINGS = listOf(
        "amazon.", "temu.com", "shein.com", "paypal", "ko-fi",
        "buymeacoffee", "tiktok.com/@", "instagram.com/", "youtube.com/",
        "pinterest.com/", "twitter.com/", "x.com/", "facebook.com/",
        "linktr.ee/", "shopmy.us", "liketk.it", "ltk.app",
        "whatsapp.com/channel", "t.me/", "/closedform", "/alreadyresponded",
        "list.html/bpt.", "bestseller", "/shop", "oliveyoung.com",
        "yesstyle.com/en/influencers.html?rco="
    )

    private val SKIP_TITLE_KEYWORDS = listOf(
        "open roles", "join our team", "we're hiring", "hiring", "career",
        "customer service", "support ticket", "return request", "refund",
        "privacy policy", "terms of service", "sign-in", "2024", "clarins",
        "vaseline", "newsletter", "subscribe", "whatsapp", "discord",
        "discount code", "coupon code", "my storefront", "quiz"
    )

    private val CLOSED_PHRASES = listOf(
        "no longer accepting responses",
        "ya no acepta respuestas",
        "this form is closed",
        "form has ended",
        "campaign has ended",
        "submissions are closed"
    )

    private val DROP_QUERY_KEYS = setOf(
        "fbclid", "utm_source", "utm_medium", "utm_campaign", "utm_term",
        "utm_content", "utm_id", "pli", "usp", "edit_requested", "igshid"
    )

    private val BRAND_PATTERNS = listOf(
        "YesStyle" to Regex("\\byesstyle\\b", RegexOption.IGNORE_CASE),
        "SKIN1004" to Regex("\\bskin1004\\b", RegexOption.IGNORE_CASE),
        "SKIN&LAB" to Regex("skin&lab|skinandlab", RegexOption.IGNORE_CASE),
        "Purito Seoul" to Regex("\\bpurito\\b", RegexOption.IGNORE_CASE),
        "Mixsoon" to Regex("\\bmixsoon\\b", RegexOption.IGNORE_CASE),
        "Celimax" to Regex("\\bcelimax\\b", RegexOption.IGNORE_CASE),
        "Haruharu Wonder" to Regex("\\bharuharu\\b", RegexOption.IGNORE_CASE),
        "Some By Mi" to Regex("some\\s*by\\s*mi", RegexOption.IGNORE_CASE),
        "Tocobo" to Regex("\\btocobo\\b", RegexOption.IGNORE_CASE),
        "Torriden" to Regex("\\btorriden\\b", RegexOption.IGNORE_CASE),
        "Skinfood" to Regex("\\bskinfood\\b", RegexOption.IGNORE_CASE),
        "Mary & May" to Regex("mary\\s*&\\s*may|marynmay", RegexOption.IGNORE_CASE),
        "Beauty of Joseon" to Regex("beauty\\s*of\\s*joseon|\\bboj\\b", RegexOption.IGNORE_CASE),
        "COSRX" to Regex("\\bcosrx\\b", RegexOption.IGNORE_CASE),
        "Anua" to Regex("\\banua\\b", RegexOption.IGNORE_CASE),
        "Medicube" to Regex("\\bmedicube\\b", RegexOption.IGNORE_CASE),
        "Numbuzin" to Regex("\\bnumbuzin\\b", RegexOption.IGNORE_CASE),
        "Round Lab" to Regex("round\\s*lab|roundlab", RegexOption.IGNORE_CASE),
        "Isntree" to Regex("\\bisntree\\b", RegexOption.IGNORE_CASE),
        "Abib" to Regex("\\babib\\b", RegexOption.IGNORE_CASE),
        "Pyunkang Yul" to Regex("pyunkang\\s*yul", RegexOption.IGNORE_CASE),
        "Goodal" to Regex("\\bgoodal\\b", RegexOption.IGNORE_CASE),
        "TIRTIR" to Regex("\\btirtir\\b", RegexOption.IGNORE_CASE),
        "Rom&nd" to Regex("rom&nd|romand", RegexOption.IGNORE_CASE),
        "Dr.Althea" to Regex("dr\\.?\\s*althea|dralthea", RegexOption.IGNORE_CASE),
        "Innisfree" to Regex("\\binnisfree\\b|inni-creator", RegexOption.IGNORE_CASE),
        "iUNIK" to Regex("\\biunik\\b", RegexOption.IGNORE_CASE),
        "Arencia" to Regex("\\barencia\\b", RegexOption.IGNORE_CASE),
        "Jumiso" to Regex("\\bjumiso\\b", RegexOption.IGNORE_CASE),
        "Beplain" to Regex("\\bbeplain\\b", RegexOption.IGNORE_CASE),
        "Naturekind" to Regex("\\bnaturekind\\b", RegexOption.IGNORE_CASE),
        "Face Republic" to Regex("face\\s*republic|\\bfr collaboration\\b", RegexOption.IGNORE_CASE),
        "RNW" to Regex("\\brnw\\b", RegexOption.IGNORE_CASE),
        "vvbetter" to Regex("\\bvvbetter\\b", RegexOption.IGNORE_CASE),
        "NowTease" to Regex("\\bnowtease\\b", RegexOption.IGNORE_CASE),
        "Aromatica" to Regex("\\baromatica\\b", RegexOption.IGNORE_CASE),
        "Biodance" to Regex("\\bbiodance\\b", RegexOption.IGNORE_CASE),
        "Eqqualberry" to Regex("\\beqqualberry\\b", RegexOption.IGNORE_CASE),
        "AXIS-Y" to Regex("axis-?y", RegexOption.IGNORE_CASE),
        "VT Cosmetics" to Regex("\\bvt\\s*cosmetics\\b", RegexOption.IGNORE_CASE)
    )

    private val MONTH_MAP = mapOf(
        "jan" to 0, "january" to 0, "ene" to 0, "enero" to 0,
        "feb" to 1, "february" to 1, "febrero" to 1,
        "mar" to 2, "march" to 2, "marzo" to 2,
        "apr" to 3, "april" to 3, "abr" to 3, "abril" to 3,
        "may" to 4, "mayo" to 4,
        "jun" to 5, "june" to 5, "junio" to 5,
        "jul" to 6, "july" to 6, "julio" to 6,
        "aug" to 7, "august" to 7, "ago" to 7, "agosto" to 7,
        "sep" to 8, "sept" to 8, "september" to 8, "septiembre" to 8,
        "oct" to 9, "october" to 9, "octubre" to 9,
        "nov" to 10, "november" to 10, "noviembre" to 10,
        "dec" to 11, "december" to 11, "dic" to 11, "diciembre" to 11
    )

    private val NEXT_DATA_REGEX = Regex(
        """<script[^>]+id="__NEXT_DATA__"[^>]*>(.*?)</script>""",
        setOf(RegexOption.DOT_MATCHES_ALL, RegexOption.IGNORE_CASE)
    )
    private val HREF_REGEX = Regex("""href="(https?://[^"]+)"""", RegexOption.IGNORE_CASE)
    private val TITLE_REGEX = Regex("""<title[^>]*>(.*?)</title>""", setOf(RegexOption.DOT_MATCHES_ALL, RegexOption.IGNORE_CASE))
    private val OG_TITLE_REGEX = Regex("""property="og:title"\s+content="([^"]+)"""", RegexOption.IGNORE_CASE)
    private val OG_DESC_REGEX = Regex("""property="og:description"\s+content="([^"]+)"""", RegexOption.IGNORE_CASE)

    suspend fun mineAllHubs(
        onProgress: ((String) -> Unit)? = null
    ): DirectMineResult = withContext(Dispatchers.IO) {
        val nowMs = System.currentTimeMillis()
        val seenUrls = mutableSetOf<String>()
        val results = mutableListOf<OpportunityEntity>()
        var hubsOk = 0
        var closedSkipped = 0

        for ((index, hub) in HUBS.withIndex()) {
            onProgress?.invoke("Revisando ${index + 1}/${HUBS.size}: ${hub.defaultBrand}…")
            val pageBody = fetchPage(hub.url)?.second ?: continue
            hubsOk++

            val extracted = extractLinktreeLinks(pageBody)
            for ((rawTitleIn, rawUrlIn) in extracted) {
                var title = rawTitleIn.replace(Regex("\\s+"), " ").trim()
                val cleaned = cleanUrl(rawUrlIn)
                val norm = cleaned.trimEnd('/').lowercase(Locale.ROOT)
                if (norm in seenUrls) continue
                if (!isCandidateForm(title, cleaned)) continue

                seenUrls.add(norm)
                val sourceType = classifySourceType(cleaned, hub.isOfficialHub)
                var resolvedUrl = cleaned
                var extraDesc = ""

                if (sourceType == SourceType.GOOGLE_FORM) {
                    val inspection = inspectGoogleForm(cleaned)
                    if (inspection.isClosed) {
                        closedSkipped++
                        continue
                    }
                    resolvedUrl = inspection.resolvedUrl
                    val resNorm = resolvedUrl.trimEnd('/').lowercase(Locale.ROOT)
                    if (resNorm != norm && resNorm in seenUrls) continue
                    seenUrls.add(resNorm)
                    if (inspection.title.isNotBlank() &&
                        SKIP_TITLE_KEYWORDS.any { inspection.title.lowercase(Locale.ROOT).contains(it) }
                    ) {
                        continue
                    }
                    if (inspection.title.isNotBlank() &&
                        (title.length < 6 || title.lowercase(Locale.ROOT) in setOf("apply", "form", "click here"))
                    ) {
                        title = inspection.title
                    } else if (title.isBlank() && inspection.title.isNotBlank()) {
                        title = inspection.title
                    }
                    extraDesc = inspection.description
                }

                if (title.isBlank() || SKIP_TITLE_KEYWORDS.any { title.lowercase(Locale.ROOT).contains(it) }) {
                    continue
                }

                val combined = "$title $extraDesc $resolvedUrl"
                val brand = detectBrand(title, hub.defaultBrand, resolvedUrl, extraDesc)
                val category = classifyCategory(combined)
                val (deadlineText, deadlineMillis) = extractDeadline(combined)
                val region = extractRegion(combined)
                val id = "py_" + sha1Hex(resolvedUrl.lowercase(Locale.ROOT)).take(12)

                val desc = when {
                    extraDesc.isNotBlank() -> extraDesc.take(240)
                    hub.id == "linktr.ee/yesstyleinfluencers" ->
                        "Convocatoria oficial actualizada directamente desde YesStyle Influencers."
                    else ->
                        "Formulario abierto actualizado desde ${hub.id}. Postúlate para recibir productos gratis a cambio de video/reseña."
                }

                results.add(
                    OpportunityEntity(
                        id = id,
                        title = title.take(120),
                        brand = brand,
                        category = category.name,
                        sourceType = sourceType.name,
                        formUrl = resolvedUrl,
                        sourceUrl = hub.url,
                        deadlineText = deadlineText,
                        deadlineEpochMillis = deadlineMillis,
                        requirements = "Video/reseña honesta en TikTok o Instagram (confirma requisitos dentro del formulario).",
                        regionEligibility = region,
                        description = desc,
                        isOfficialVerified = hub.isOfficialHub,
                        isUserAdded = false,
                        discoveredByRadar = true,
                        status = ApplicationStatus.NONE.name,
                        safetyNote = "Actualizado gratis desde ${hub.id}. Nunca pagues envío ni entregues contraseñas.",
                        createdAtMillis = nowMs,
                        lastUpdatedMillis = nowMs
                    )
                )
            }
        }

        DirectMineResult(
            items = results,
            hubsChecked = HUBS.size,
            hubsSucceeded = hubsOk,
            closedSkipped = closedSkipped,
            timestampMillis = nowMs
        )
    }

    private fun fetchPage(url: String): Pair<String, String>? {
        return try {
            val req = Request.Builder()
                .url(url)
                .header("User-Agent", USER_AGENT)
                .header("Accept-Language", "en-US,en;q=0.9,es;q=0.8")
                .build()
            client.newCall(req).execute().use { resp ->
                if (!resp.isSuccessful) return null
                val finalUrl = resp.request.url.toString()
                val body = resp.body?.string()?.take(1_200_000).orEmpty()
                finalUrl to body
            }
        } catch (e: Exception) {
            Log.w(TAG, "Fetch failed for $url: ${e.message}")
            null
        }
    }

    private data class FormInspection(
        val resolvedUrl: String,
        val title: String,
        val description: String,
        val isClosed: Boolean
    )

    private fun inspectGoogleForm(url: String): FormInspection {
        val fetched = fetchPage(url) ?: return FormInspection(cleanUrl(url), "", "", false)
        val (finalUrl, body) = fetched
        val lowFinal = finalUrl.lowercase(Locale.ROOT)
        val lowBody = body.lowercase(Locale.ROOT)

        if (lowFinal.contains("accounts.google.com") ||
            lowFinal.contains("alreadyresponded") ||
            lowFinal.contains("closedform")
        ) {
            return FormInspection(cleanUrl(finalUrl), "", "", true)
        }

        val ogTitle = OG_TITLE_REGEX.find(body)?.groupValues?.getOrNull(1)
        val htmlTitle = TITLE_REGEX.find(body)?.groupValues?.getOrNull(1)
        val title = decodeBasicHtml((ogTitle ?: htmlTitle).orEmpty())
            .replace(Regex("\\s+"), " ")
            .replace(" - Google Forms", "")
            .trim()

        if (title.lowercase(Locale.ROOT).startsWith("google forms: sign-in")) {
            return FormInspection(cleanUrl(finalUrl), "", "", true)
        }

        val desc = decodeBasicHtml(OG_DESC_REGEX.find(body)?.groupValues?.getOrNull(1).orEmpty())
            .replace(Regex("\\s+"), " ")
            .trim()

        val closed = CLOSED_PHRASES.any { lowBody.contains(it) }
        return FormInspection(cleanUrl(finalUrl), title, desc, closed)
    }

    private fun extractLinktreeLinks(pageHtml: String): List<Pair<String, String>> {
        val out = mutableListOf<Pair<String, String>>()
        val nextMatch = NEXT_DATA_REGEX.find(pageHtml)
        if (nextMatch != null) {
            try {
                val root = JSONObject(nextMatch.groupValues[1])
                val pageProps = root.optJSONObject("props")?.optJSONObject("pageProps")
                val containers = listOfNotNull(
                    pageProps?.optJSONObject("account")?.optJSONArray("links"),
                    pageProps?.optJSONArray("links")
                )
                for (arr in containers) {
                    for (i in 0 until arr.length()) {
                        val obj = arr.optJSONObject(i) ?: continue
                        val url = obj.optString("url").trim()
                        val title = obj.optString("title").trim()
                        if (url.startsWith("http")) {
                            out.add(title to url)
                        }
                    }
                }
            } catch (e: Exception) {
                Log.w(TAG, "Next data parse fallback: ${e.message}")
            }
        }

        HREF_REGEX.findAll(pageHtml).forEach { m ->
            val href = decodeBasicHtml(m.groupValues[1]).trim()
            if (FORM_DOMAINS.any { href.lowercase(Locale.ROOT).contains(it) }) {
                out.add("" to href)
            }
        }
        return out
    }

    private fun isCandidateForm(title: String, url: String): Boolean {
        val lowUrl = url.lowercase(Locale.ROOT)
        val lowTitle = title.lowercase(Locale.ROOT)
        if (SKIP_URL_SUBSTRINGS.any { lowUrl.contains(it) }) return false
        if (SKIP_TITLE_KEYWORDS.any { lowTitle.contains(it) }) return false
        if (FORM_DOMAINS.any { lowUrl.contains(it) }) return true
        return listOf(
            "pr list", "pr application", "pr form", "creator program",
            "ambassador", "gifted collab", "seeding", "apply now", "brand collab",
            "try me", "campaign application", "creator club", "supporter"
        ).any { lowTitle.contains(it) }
    }

    private fun classifySourceType(url: String, isOfficialHub: Boolean): SourceType {
        val low = url.lowercase(Locale.ROOT)
        return when {
            low.contains("docs.google.com/forms") || low.contains("forms.gle/") -> SourceType.GOOGLE_FORM
            low.contains("yesstyle.com") -> SourceType.OFFICIAL_PORTAL
            low.contains("forms.office.com") || low.contains("forms.cloud.microsoft") ->
                if (isOfficialHub) SourceType.OFFICIAL_PORTAL else SourceType.PLATFORM_PR
            listOf("typeform.com", "paperform.co", "tally.so", "airtable.com", "jotform.com", "surveymonkey.com", "forms.app")
                .any { low.contains(it) } -> SourceType.PLATFORM_PR
            else -> SourceType.BRAND_PR
        }
    }

    private fun classifyCategory(text: String): ProductCategory {
        val sanitized = text.replace(Regex("yesstyle|stylekorean|stylevana|style\\s*me|lifestyle", RegexOption.IGNORE_CASE), " ")
        val low = sanitized.lowercase(Locale.ROOT)
        return when {
            Regex("\\b(hair|shampoo|scalp|conditioner|cabello|lilyeve|kundal|fino|tsubaki|lador)\\b").containsMatchIn(low) &&
                !low.contains("partnership") -> ProductCategory.HAIRCARE
            Regex("\\b(makeup|lip|tint|cushion|foundation|mascara|blush|eyeshadow|rom&nd|romand|tirtir|clio|peripera|fwee|dasique|unleashia|laka|kaja|amuse|maquillaje)\\b").containsMatchIn(low) ->
                ProductCategory.MAKEUP
            Regex("\\b(fashion|clothing|outfit|dress|apparel|coquette|moda)\\b").containsMatchIn(low) ->
                ProductCategory.FASHION
            Regex("\\b(body|lotion|scrub|hand cream|age-r|device|medicube|cuerpo)\\b").containsMatchIn(low) ->
                ProductCategory.BODYCARE
            Regex("\\b(skincare|skin|serum|toner|cream|sunscreen|spf|mask|pad|cleanser|centella|collagen|retinol|ampoule|essence|moistur|derma|facial|glow|acne|pore|barrier|beplain|eye duo|torriden)\\b").containsMatchIn(low) ->
                ProductCategory.SKINCARE
            else -> ProductCategory.MULTI
        }
    }

    private fun detectBrand(title: String, hubBrand: String, url: String, desc: String): String {
        val haystack = "$title $url ${desc.take(160)}"
        for ((name, regex) in BRAND_PATTERNS) {
            if (regex.containsMatchIn(haystack)) {
                if (name == "YesStyle") continue
                return name
            }
        }
        if (haystack.contains("yesstyle", ignoreCase = true)) return "YesStyle"
        return if (hubBrand != "CollabForm Hub") hubBrand else "Marca K-Beauty"
    }

    private fun extractDeadline(text: String): Pair<String, Long?> {
        val isoMatch = Regex("\\b(202[6-9])[-/](\\d{1,2})[-/](\\d{1,2})\\b").find(text)
        if (isoMatch != null) {
            val y = isoMatch.groupValues[1].toIntOrNull()
            val mo = isoMatch.groupValues[2].toIntOrNull()
            val d = isoMatch.groupValues[3].toIntOrNull()
            if (y != null && mo != null && d != null && mo in 1..12 && d in 1..31) {
                val cal = Calendar.getInstance(TimeZone.getTimeZone("UTC")).apply {
                    set(y, mo - 1, d, 23, 59, 0)
                }
                return "Límite: %02d/%02d/%d".format(d, mo, y) to cal.timeInMillis
            }
        }

        val monthPattern = MONTH_MAP.keys.sortedByDescending { it.length }.joinToString("|")
        val mdMatch = Regex("\\b($monthPattern)\\.?\\s+(\\d{1,2})(?:st|nd|rd|th)?(?:\\s*,?\\s*(202[6-9]))?\\b", RegexOption.IGNORE_CASE).find(text)
        if (mdMatch != null) {
            val mo = MONTH_MAP[mdMatch.groupValues[1].lowercase(Locale.ROOT)]
            val d = mdMatch.groupValues[2].toIntOrNull()
            val y = mdMatch.groupValues[3].toIntOrNull() ?: Calendar.getInstance().get(Calendar.YEAR)
            if (mo != null && d != null && d in 1..31) {
                val cal = Calendar.getInstance(TimeZone.getTimeZone("UTC")).apply {
                    set(y, mo, d, 23, 59, 0)
                }
                return "Límite: ${mdMatch.value.trim()}" to cal.timeInMillis
            }
        }

        return "Abierta (verificar cupos)" to null
    }

    private fun extractRegion(text: String): String {
        val low = text.lowercase(Locale.ROOT)
        if (listOf("global", "worldwide", "international", "all countries").any { low.contains(it) }) {
            return "Global"
        }
        val regions = mutableListOf<String>()
        if (listOf("latam", "latin america", "mexico", "méxico", "colombia", "brazil", "brasil", "chile", "argentina").any { low.contains(it) }) {
            regions.add("LATAM")
        }
        if (Regex("\\b(?:USA|U\\.S\\.|U\\.S\\.A\\.|United States|US\\s+[Oo]nly|US-based|US\\s+creators?|America)\\b").containsMatchIn(text)) {
            regions.add("US")
        }
        if (Regex("\\b(?:UK|U\\.K\\.|United Kingdom|UK\\s+[Oo]nly)\\b").containsMatchIn(text)) {
            regions.add("UK")
        }
        if (Regex("\\b(?:EU|Europe|Europa|EU\\s+[Oo]nly)\\b").containsMatchIn(text)) {
            regions.add("EU")
        }
        if (Regex("\\b(?:FR\\s+[Oo]nly|France|Francia)\\b").containsMatchIn(text)) {
            regions.add("FR")
        }
        if (Regex("\\b(?:Arab|MENA|Middle East|UAE|Saudi)\\b").containsMatchIn(text)) {
            regions.add("MENA")
        }
        return if (regions.isNotEmpty()) regions.joinToString(" / ") else "Global (verificar países)"
    }

    private fun cleanUrl(url: String): String {
        return try {
            val uri = URI(url.trim())
            val q = uri.rawQuery ?: return url.trim()
            val kept = q.split("&")
                .filter { pair ->
                    val key = pair.substringBefore("=").lowercase(Locale.ROOT)
                    key.isNotBlank() && key !in DROP_QUERY_KEYS
                }
                .joinToString("&")
            URI(uri.scheme, uri.authority, uri.path, kept.ifBlank { null }, null).toString()
        } catch (_: Exception) {
            url.trim()
        }
    }

    private fun decodeBasicHtml(raw: String): String {
        return raw
            .replace("&amp;", "&")
            .replace("&lt;", "<")
            .replace("&gt;", ">")
            .replace("&quot;", "\"")
            .replace("&#39;", "'")
            .replace("&#x27;", "'")
            .replace("&nbsp;", " ")
    }

    private fun sha1Hex(value: String): String {
        val bytes = MessageDigest.getInstance("SHA-1").digest(value.toByteArray(Charsets.UTF_8))
        return bytes.joinToString("") { "%02x".format(it) }
    }
}
