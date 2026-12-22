package com.example.data

enum class ProductCategory(val label: String) {
    ALL("Todos"),
    SKINCARE("Skincare"),
    MAKEUP("Maquillaje"),
    HAIRCARE("Cabello"),
    FASHION("Moda"),
    BODYCARE("Cuerpo"),
    MULTI("Multi-categoría");

    companion object {
        fun fromName(name: String): ProductCategory =
            entries.firstOrNull { it.name.equals(name, ignoreCase = true) } ?: MULTI
    }
}

enum class SourceType(val label: String) {
    OFFICIAL_PORTAL("Portal oficial"),
    GOOGLE_FORM("Google Form"),
    FORM_HUB("Hub de formularios"),
    SOCIAL_PROFILE("Redes / Instagram"),
    BRAND_PR("Marca K-Beauty"),
    PLATFORM_PR("Plataforma PR");

    companion object {
        fun fromName(name: String): SourceType =
            entries.firstOrNull { it.name.equals(name, ignoreCase = true) } ?: BRAND_PR
    }
}

enum class SocialChannel(val label: String, val searchHint: String) {
    INSTAGRAM("Instagram", "Instagram (site:instagram.com, reels, canales de difusión, perfiles recopiladores, #kbeautypr, #yesstylecollab)"),
    TIKTOK("TikTok", "TikTok (site:tiktok.com, link in bio, #kbeautypr, #yesstyleinfluencers)"),
    LINKTREE_BEACONS("Linktree / Beacons", "Linktree y Beacons (site:linktr.ee, site:beacons.ai, bio links con Google Forms de PR)"),
    REDDIT_X("Reddit / X", "Reddit y X/Twitter (hilos comunitarios con listas PR de K-Beauty y YesStyle)"),
    GOOGLE_FORMS("Google Forms", "Google Forms directos (docs.google.com/forms, forms.gle)");
}

enum class DeadlineFilter(val label: String) {
    ALL("Cualquier fecha"),
    CLOSING_SOON("Por vencer (7d)"),
    THIS_MONTH("Este mes (30d)"),
    CONTINUOUS("Abierta / Continua"),
    EXACT_DATE("Con fecha exacta")
}

enum class ApplicationStatus(val label: String) {
    NONE("Sin guardar"),
    SAVED("Guardada"),
    APPLIED("Postulada"),
    SELECTED("Seleccionada");

    companion object {
        fun fromName(name: String): ApplicationStatus =
            entries.firstOrNull { it.name.equals(name, ignoreCase = true) } ?: NONE
    }
}

enum class MainDestination(val label: String) {
    EXPLORE("Explorar"),
    RADAR("Radar IA"),
    SAVED("Mis envíos"),
    GUIDE("Guía")
}

data class GroundedWebSource(
    val title: String,
    val uri: String
)

data class RadarSearchResult(
    val opportunities: List<OpportunityEntity>,
    val groundedSources: List<GroundedWebSource>,
    val webSearchQueries: List<String>,
    val summaryText: String,
    val searchSuggestionsHtml: String,
    val timestampMillis: Long
)

sealed interface RadarScanState {
    data object Idle : RadarScanState
    data class Running(val stepMessage: String) : RadarScanState
    data class Success(val result: RadarSearchResult, val insertedCount: Int) : RadarScanState
    data class Error(val message: String) : RadarScanState
}

sealed interface AnalyzeState {
    data object Idle : AnalyzeState
    data object Analyzing : AnalyzeState
    data class Ready(val draft: OpportunityEntity, val riskAssessment: String) : AnalyzeState
    data class Error(val message: String) : AnalyzeState
}
