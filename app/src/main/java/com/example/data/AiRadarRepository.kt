package com.example.data

import android.util.Log
import com.google.firebase.Firebase
import com.google.firebase.ai.GenerativeModel
import com.google.firebase.ai.ai
import com.google.firebase.ai.type.QuotaExceededException
import com.google.firebase.ai.type.RequestTimeoutException
import com.google.firebase.ai.type.Schema
import com.google.firebase.ai.type.ServerException
import com.google.firebase.ai.type.ThinkingLevel
import com.google.firebase.ai.type.Tool
import com.google.firebase.ai.type.generationConfig
import com.google.firebase.ai.type.thinkingConfig
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.TimeoutCancellationException
import kotlinx.coroutines.currentCoroutineContext
import kotlinx.coroutines.ensureActive
import kotlinx.coroutines.withTimeout
import org.json.JSONObject
import java.text.SimpleDateFormat
import java.util.Locale
import java.util.UUID

private const val TAG = "AiRadarRepository"
private const val PRIMARY_MODEL = "gemini-4-hydrogen"
private const val FALLBACK_MODEL = "gemini-3.5-flash-lite"
private const val PRIMARY_TIMEOUT_MS = 25_000L
private const val FALLBACK_TIMEOUT_MS = 35_000L

private val TRANSIENT_HTTP_STATUS_REGEX = Regex("\\b(?:429|503|504)\\b")
private val NON_TRANSIENT_HTTP_STATUS_REGEX = Regex("\\b(?:400|401|403)\\b")
private val TRANSIENT_SERVER_ERROR_PHRASES = listOf(
    "unavailable",
    "overloaded",
    "high demand",
    "resource exhausted",
    "resource_exhausted",
    "quota",
    "rate limit",
    "too many requests",
    "deadline exceeded"
)

class AiRadarRepository {

    private val extractedOpportunitySchema = Schema.obj(
        properties = mapOf(
            "title" to Schema.string(description = "Título claro de la campaña o formulario en español"),
            "brand" to Schema.string(description = "Nombre de la marca o plataforma"),
            "category" to Schema.enumeration(
                values = listOf("SKINCARE", "MAKEUP", "HAIRCARE", "FASHION", "BODYCARE", "MULTI"),
                description = "Categoría principal de los productos"
            ),
            "sourceType" to Schema.enumeration(
                values = listOf("OFFICIAL_PORTAL", "GOOGLE_FORM", "FORM_HUB", "SOCIAL_PROFILE", "BRAND_PR", "PLATFORM_PR"),
                description = "Tipo de fuente o formulario (usa SOCIAL_PROFILE para Instagram, TikTok, Threads, X o bio-links de creadores)"
            ),
            "formUrl" to Schema.string(description = "URL real verificada tomada estrictamente de las fuentes"),
            "deadlineText" to Schema.string(description = "Texto legible de fecha límite o recurrencia en español"),
            "deadlineIsoDate" to Schema.string(
                description = "Fecha límite exacta en formato YYYY-MM-DD si existe, o cadena vacía si es continua",
                nullable = true
            ),
            "requirements" to Schema.string(description = "Requisitos breves de postulación en español"),
            "regionEligibility" to Schema.string(description = "Países o regiones elegibles en español"),
            "description" to Schema.string(description = "Resumen útil de qué ofrece la colaboración"),
            "isOfficialVerified" to Schema.boolean(description = "true si es sitio oficial de YesStyle o marca reconocida"),
            "safetyNote" to Schema.string(description = "Nota de seguridad o verificación breve en español")
        ),
        optionalProperties = listOf("deadlineIsoDate")
    )

    private val radarBatchSchema = Schema.obj(
        properties = mapOf(
            "summaryText" to Schema.string(description = "Resumen ejecutivo en español de lo encontrado hoy"),
            "items" to Schema.array(
                items = extractedOpportunitySchema,
                description = "Lista de oportunidades reales encontradas usando SOLO URLs de las fuentes"
            )
        )
    )

    private val singleAnalysisSchema = Schema.obj(
        properties = mapOf(
            "opportunity" to extractedOpportunitySchema,
            "riskAssessment" to Schema.string(description = "Evaluación breve de autenticidad y riesgos anti-estafa en español")
        )
    )

    // Lazy grounded web-search models (never combine googleSearch with responseMimeType JSON)
    private val primarySearchModel by lazy { createSearchModel(PRIMARY_MODEL, ThinkingLevel.LOW) }
    private val fallbackSearchModel by lazy { createSearchModel(FALLBACK_MODEL, ThinkingLevel.MINIMAL) }

    // Lazy structured JSON extraction models
    private val primaryBatchExtractModel by lazy {
        createJsonModel(PRIMARY_MODEL, ThinkingLevel.LOW, radarBatchSchema, maxTokens = 8192)
    }
    private val fallbackBatchExtractModel by lazy {
        createJsonModel(FALLBACK_MODEL, ThinkingLevel.MINIMAL, radarBatchSchema, maxTokens = 8192)
    }

    private val primarySingleExtractModel by lazy {
        createJsonModel(PRIMARY_MODEL, ThinkingLevel.LOW, singleAnalysisSchema, maxTokens = 4096)
    }
    private val fallbackSingleExtractModel by lazy {
        createJsonModel(FALLBACK_MODEL, ThinkingLevel.MINIMAL, singleAnalysisSchema, maxTokens = 4096)
    }

    private fun createSearchModel(modelName: String, level: ThinkingLevel): GenerativeModel =
        Firebase.ai.generativeModel(
            modelName = modelName,
            tools = listOf(Tool.googleSearch()),
            generationConfig = generationConfig {
                thinkingConfig = thinkingConfig {
                    thinkingLevel = level
                }
            }
        )

    private fun createJsonModel(
        modelName: String,
        level: ThinkingLevel,
        schema: Schema,
        maxTokens: Int
    ): GenerativeModel = Firebase.ai.generativeModel(
        modelName = modelName,
        generationConfig = generationConfig {
            responseMimeType = "application/json"
            responseSchema = schema
            maxOutputTokens = maxTokens
            thinkingConfig = thinkingConfig {
                thinkingLevel = level
            }
        }
    )

    private fun isTransientAiFailure(e: Exception): Boolean {
        if (e is RequestTimeoutException || e is QuotaExceededException) {
            return true
        }
        if (e is ServerException) {
            val message = e.message.orEmpty().lowercase()
            if ("app check" in message || NON_TRANSIENT_HTTP_STATUS_REGEX.containsMatchIn(message)) {
                return false
            }
            return TRANSIENT_HTTP_STATUS_REGEX.containsMatchIn(message) ||
                TRANSIENT_SERVER_ERROR_PHRASES.any { phrase -> phrase in message }
        }
        return false
    }

    private suspend fun <T> runWithFallback(
        primary: GenerativeModel,
        fallback: GenerativeModel,
        block: suspend (GenerativeModel) -> T
    ): T {
        try {
            return withTimeout(PRIMARY_TIMEOUT_MS) { block(primary) }
        } catch (e: TimeoutCancellationException) {
            currentCoroutineContext().ensureActive()
            Log.w(TAG, "Primary model timed out; failing over to $FALLBACK_MODEL", e)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            if (!isTransientAiFailure(e)) {
                throw e
            }
            Log.w(TAG, "Primary model hit transient error; failing over to $FALLBACK_MODEL", e)
        }
        return withTimeout(FALLBACK_TIMEOUT_MS) { block(fallback) }
    }

    suspend fun runDeepWebSearch(
        category: ProductCategory,
        region: String,
        prioritizeGoogleForms: Boolean,
        selectedChannels: Set<SocialChannel> = SocialChannel.entries.toSet(),
        onProgress: (String) -> Unit
    ): RadarSearchResult {
        val categoryHint = if (category == ProductCategory.ALL) {
            "skincare, maquillaje, cuidado del cabello y moda K-Beauty"
        } else {
            category.label
        }
        val activeChannels = selectedChannels.ifEmpty { SocialChannel.entries.toSet() }
        val channelInstructions = activeChannels.joinToString("\n- ") { it.searchHint }
        val formsFocus = if (prioritizeGoogleForms) {
            "Prioriza formularios públicos de Google Forms (docs.google.com/forms o forms.gle), Linktrees/Beacons recopilatorios de PR y perfiles o publicaciones de redes sociales que compartan formularios abiertos."
        } else {
            "Incluye portales oficiales de YesStyle, perfiles recopiladores en redes sociales, hubs de formularios PR, plataformas como StyleKorean/Picky y marcas K-Beauty vendidas en YesStyle."
        }

        val searchPrompt = """
            Realiza una búsqueda profunda en internet Y en redes sociales sobre oportunidades ACTIVAS y verificables para recibir productos gratis de colaboración o PR de YesStyle y marcas coreanas vendidas en YesStyle (Haruharu Wonder, Mixsoon, Beauty of Joseon, SKIN1004, COSRX, Purito, Anua, Celimax, Skinfood, Medicube, Mary & May, Torriden).
            Categoría objetivo: $categoryHint.
            Región del creador: $region.
            Canales y redes a rastrear obligatoriamente:
            - $channelInstructions
            $formsFocus
            Busca también páginas o cuentas en Instagram/TikTok que recopilan y envían formularios PR (usando hashtags como #kbeautypr, #yesstylecollab, #yesstyleinfluencers, #prsearch, "link in bio" y enlaces linktr.ee o beacons.ai).
            Para cada resultado encontrado indica: nombre de marca/perfil/campaña, red o fuente, tipo de producto, si es formulario directo o bio-link/portal, requisitos mínimos, fecha límite o si es lote mensual/continuo, y el enlace exacto verificado.
            No inventes ningún enlace, usuario de Instagram ni ID de Google Form. Advierte si un perfil o formulario requiere precaución.
            Responde en español de forma estructurada y precisa.
        """.trimIndent()

        onProgress("Buscando convocatorias y formularios en la web…")
        val searchResponse = runWithFallback(primarySearchModel, fallbackSearchModel) { model ->
            model.generateContent(searchPrompt)
        }

        val rawFindings = searchResponse.text.orEmpty()
        val groundingMetadata = searchResponse.candidates.firstOrNull()?.groundingMetadata
        val groundedSources = groundingMetadata?.groundingChunks
            ?.mapNotNull { chunk ->
                val web = chunk.web
                val uri = web?.uri?.trim()
                if (!uri.isNullOrBlank() && uri.startsWith("http")) {
                    GroundedWebSource(
                        title = web.title?.takeIf { it.isNotBlank() } ?: uri,
                        uri = uri
                    )
                } else {
                    null
                }
            }
            ?.distinctBy { it.uri }
            .orEmpty()

        val webQueries = groundingMetadata?.webSearchQueries.orEmpty()
        val searchEntryHtml = groundingMetadata?.searchEntryPoint?.renderedContent.orEmpty()

        if (rawFindings.isBlank() && groundedSources.isEmpty()) {
            throw IllegalStateException("La búsqueda no devolvió resultados verificables en este momento.")
        }

        onProgress("Estructurando oportunidades y fechas límite…")
        val sourcesCatalogText = if (groundedSources.isNotEmpty()) {
            groundedSources.joinToString("\n") { "- ${it.title} => ${it.uri}" }
        } else {
            "(No se devolvieron metadatos web adicionales; usa únicamente URLs explícitas del informe.)"
        }

        val extractionPrompt = """
            Extrae oportunidades estructuradas de colaboración / productos gratis de YesStyle y K-Beauty a partir del siguiente informe real y la lista estricta de URLs verificadas.
            REGLA CRÍTICA: En `formUrl` usa ÚNICAMENTE URLs que aparezcan literalmente en la sección FUENTES VERIFICADAS o en el informe. JAMÁS inventes URLs ni IDs de docs.google.com/forms. Si no hay URL exacta para una oportunidad, omítela.
            Devuelve hasta 8 oportunidades distintas y útiles, todas en español.

            INFORME:
            $rawFindings

            FUENTES VERIFICADAS:
            $sourcesCatalogText
        """.trimIndent()

        val jsonText = runWithFallback(primaryBatchExtractModel, fallbackBatchExtractModel) { model ->
            val buffer = StringBuilder()
            model.generateContentStream(extractionPrompt).collect { chunk ->
                val delta = chunk.text
                if (!delta.isNullOrEmpty()) {
                    buffer.append(delta)
                }
            }
            buffer.toString()
        }

        if (jsonText.isBlank()) {
            throw IllegalStateException("No se pudo estructurar el resultado de búsqueda.")
        }

        val allowedUris = groundedSources.map { it.uri }.toSet()
        val root = JSONObject(jsonText)
        val summaryText = root.optString("summaryText").ifBlank { rawFindings.take(400) }
        val itemsJson = root.optJSONArray("items")
        val now = System.currentTimeMillis()
        val parsedItems = mutableListOf<OpportunityEntity>()

        if (itemsJson != null) {
            for (i in 0 until itemsJson.length()) {
                val obj = itemsJson.optJSONObject(i) ?: continue
                val entity = parseOpportunityJson(
                    obj = obj,
                    now = now,
                    discoveredByRadar = true,
                    isUserAdded = false,
                    fallbackSourceUrl = groundedSources.firstOrNull()?.uri.orEmpty()
                ) ?: continue

                // Enforce real URLs only (either grounded or explicitly in raw findings)
                val urlIsGrounded = entity.formUrl in allowedUris ||
                    rawFindings.contains(entity.formUrl, ignoreCase = true) ||
                    allowedUris.isEmpty()
                if (urlIsGrounded && entity.formUrl.startsWith("http")) {
                    parsedItems.add(entity)
                }
            }
        }

        return RadarSearchResult(
            opportunities = parsedItems,
            groundedSources = groundedSources,
            webSearchQueries = webQueries,
            summaryText = summaryText,
            searchSuggestionsHtml = searchEntryHtml,
            timestampMillis = now
        )
    }

    suspend fun analyzeUrlOrPost(rawInput: String): Pair<OpportunityEntity, String> {
        val cleaned = rawInput.trim()
        if (cleaned.length < 8) {
            throw IllegalArgumentException("Pega un enlace de formulario o texto de campaña válido.")
        }

        val prompt = """
            Analiza este enlace o publicación de colaboración de YesStyle / K-Beauty y extrae todos los campos estructurados en español.
            Detecta si es un Google Form (docs.google.com/forms o forms.gle), portal oficial de YesStyle, hub Linktree o marca PR.
            Si el texto contiene señales de estafa (pedir pagos de envío, aduanas, tarjeta de crédito o contraseñas), adviértelo claramente en `riskAssessment` y `safetyNote`.
            Si el texto contiene una URL, consérvala literalmente en `formUrl`. Si no contiene una URL, deja `formUrl` como "https://www.yesstyle.com/en/yesstyle-influencers.html".

            ENTRADA DEL USUARIO:
            $cleaned
        """.trimIndent()

        val jsonText = runWithFallback(primarySingleExtractModel, fallbackSingleExtractModel) { model ->
            val buffer = StringBuilder()
            model.generateContentStream(prompt).collect { chunk ->
                val delta = chunk.text
                if (!delta.isNullOrEmpty()) {
                    buffer.append(delta)
                }
            }
            buffer.toString()
        }

        if (jsonText.isBlank()) {
            throw IllegalStateException("La IA devolvió una respuesta vacía al analizar la entrada.")
        }

        val root = JSONObject(jsonText)
        val oppJson = root.getJSONObject("opportunity")
        val risk = root.optString("riskAssessment", "Verifica siempre el remitente antes de enviar datos personales.")
        val entity = parseOpportunityJson(
            obj = oppJson,
            now = System.currentTimeMillis(),
            discoveredByRadar = false,
            isUserAdded = true,
            fallbackSourceUrl = extractFirstUrl(cleaned).orEmpty()
        ) ?: throw IllegalStateException("No se pudo extraer una oportunidad válida de ese texto.")

        return entity to risk
    }

    private fun parseOpportunityJson(
        obj: JSONObject,
        now: Long,
        discoveredByRadar: Boolean,
        isUserAdded: Boolean,
        fallbackSourceUrl: String
    ): OpportunityEntity? {
        val title = obj.optString("title").trim()
        val formUrl = obj.optString("formUrl").trim()
        if (title.isBlank() || formUrl.isBlank()) return null

        val brand = obj.optString("brand").trim().ifBlank { "K-Beauty / YesStyle" }
        val category = ProductCategory.fromName(obj.optString("category")).name
        val inferredSourceType = when {
            formUrl.contains("docs.google.com/forms", true) || formUrl.contains("forms.gle", true) ->
                SourceType.GOOGLE_FORM.name
            formUrl.contains("instagram.com", true) ||
                formUrl.contains("tiktok.com", true) ||
                formUrl.contains("beacons.ai", true) ||
                formUrl.contains("stan.store", true) ->
                SourceType.SOCIAL_PROFILE.name
            formUrl.contains("yesstyle.com", true) ->
                SourceType.OFFICIAL_PORTAL.name
            formUrl.contains("linktr.ee", true) ->
                SourceType.FORM_HUB.name
            else -> SourceType.fromName(obj.optString("sourceType")).name
        }

        val deadlineText = obj.optString("deadlineText").trim().ifBlank { "Por confirmar" }
        val isoDate = obj.optString("deadlineIsoDate").trim().takeIf {
            it.isNotBlank() && it != "null" && it.matches(Regex("\\d{4}-\\d{2}-\\d{2}"))
        }
        val deadlineMillis = isoDate?.let { parseIsoDateToMillis(it) }

        val stableId = "opp_" + Integer.toHexString(formUrl.lowercase(Locale.ROOT).hashCode()) +
            if (isUserAdded) "_u_${UUID.randomUUID().toString().take(4)}" else ""

        return OpportunityEntity(
            id = stableId,
            title = title,
            brand = brand,
            category = category,
            sourceType = inferredSourceType,
            formUrl = formUrl,
            sourceUrl = fallbackSourceUrl.ifBlank { formUrl },
            deadlineText = deadlineText,
            deadlineEpochMillis = deadlineMillis,
            requirements = obj.optString("requirements").trim().ifBlank { "Revisar requisitos en el formulario" },
            regionEligibility = obj.optString("regionEligibility").trim().ifBlank { "Verificar en enlace" },
            description = obj.optString("description").trim(),
            isOfficialVerified = obj.optBoolean("isOfficialVerified", false),
            isUserAdded = isUserAdded,
            discoveredByRadar = discoveredByRadar,
            status = if (isUserAdded) ApplicationStatus.SAVED.name else ApplicationStatus.NONE.name,
            safetyNote = obj.optString("safetyNote").trim().ifBlank {
                "Verifica que el formulario no solicite pagos ni contraseñas."
            },
            createdAtMillis = now,
            lastUpdatedMillis = now
        )
    }

    private fun parseIsoDateToMillis(iso: String): Long? {
        return try {
            val fmt = SimpleDateFormat("yyyy-MM-dd", Locale.US).apply {
                isLenient = false
            }
            fmt.parse(iso)?.time
        } catch (_: Exception) {
            null
        }
    }

    private fun extractFirstUrl(text: String): String? {
        val regex = Regex("https?://[^\\s)]+")
        return regex.find(text)?.value
    }
}
