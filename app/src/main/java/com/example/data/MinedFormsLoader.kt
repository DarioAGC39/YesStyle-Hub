package com.example.data

import android.content.Context
import android.util.Log
import org.json.JSONObject

private const val TAG = "MinedFormsLoader"
private const val ASSET_FILE = "mined_forms.json"

data class MinedFormsBundle(
    val minedAtIso: String,
    val hubsScannedCount: Int,
    val totalForms: Int,
    val googleFormsCount: Int,
    val uniqueBrandsCount: Int,
    val items: List<OpportunityEntity>
)

object MinedFormsLoader {
    fun loadFromAssets(context: Context): MinedFormsBundle? {
        return try {
            val raw = context.assets.open(ASSET_FILE).bufferedReader().use { it.readText() }
            val root = JSONObject(raw)
            val minedAtIso = root.optString("minedAtIso", "")
            val hubsArray = root.optJSONArray("hubsScanned")
            val hubsCount = hubsArray?.length() ?: 0
            val brandsArray = root.optJSONArray("uniqueBrands")
            val brandsCount = brandsArray?.length() ?: 0
            val itemsArray = root.optJSONArray("items")
            val items = mutableListOf<OpportunityEntity>()

            if (itemsArray != null) {
                for (i in 0 until itemsArray.length()) {
                    val obj = itemsArray.optJSONObject(i) ?: continue
                    val id = obj.optString("id")
                    val title = obj.optString("title")
                    val formUrl = obj.optString("formUrl")
                    if (id.isBlank() || title.isBlank() || formUrl.isBlank()) continue

                    val deadlineMillis = if (obj.isNull("deadlineEpochMillis")) {
                        null
                    } else {
                        obj.optLong("deadlineEpochMillis").takeIf { it > 0L }
                    }

                    items.add(
                        OpportunityEntity(
                            id = id,
                            title = title,
                            brand = obj.optString("brand", "Marca K-Beauty"),
                            category = obj.optString("category", ProductCategory.MULTI.name),
                            sourceType = obj.optString("sourceType", SourceType.GOOGLE_FORM.name),
                            formUrl = formUrl,
                            sourceUrl = obj.optString("sourceUrl", formUrl),
                            deadlineText = obj.optString("deadlineText", "Abierta (verificar cupos)"),
                            deadlineEpochMillis = deadlineMillis,
                            requirements = obj.optString(
                                "requirements",
                                "Video/reseña honesta en TikTok o Instagram."
                            ),
                            regionEligibility = obj.optString("regionEligibility", "Global"),
                            description = obj.optString("description", ""),
                            isOfficialVerified = obj.optBoolean("isOfficialVerified", false),
                            isUserAdded = false,
                            discoveredByRadar = true,
                            status = ApplicationStatus.NONE.name,
                            safetyNote = obj.optString("safetyNote", ""),
                            createdAtMillis = obj.optLong("createdAtMillis", System.currentTimeMillis()),
                            lastUpdatedMillis = obj.optLong("lastUpdatedMillis", System.currentTimeMillis())
                        )
                    )
                }
            }

            MinedFormsBundle(
                minedAtIso = minedAtIso,
                hubsScannedCount = hubsCount,
                totalForms = root.optInt("totalForms", items.size),
                googleFormsCount = root.optInt(
                    "googleFormsCount",
                    items.count { it.sourceTypeEnum == SourceType.GOOGLE_FORM }
                ),
                uniqueBrandsCount = brandsCount,
                items = items
            )
        } catch (e: Exception) {
            Log.e(TAG, "Failed to load $ASSET_FILE", e)
            null
        }
    }
}
