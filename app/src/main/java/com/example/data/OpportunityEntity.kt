package com.example.data

import androidx.room.Entity
import androidx.room.PrimaryKey

@Entity(tableName = "opportunities")
data class OpportunityEntity(
    @PrimaryKey val id: String,
    val title: String,
    val brand: String,
    val category: String,
    val sourceType: String,
    val formUrl: String,
    val sourceUrl: String,
    val deadlineText: String,
    val deadlineEpochMillis: Long? = null,
    val requirements: String,
    val regionEligibility: String,
    val description: String,
    val isOfficialVerified: Boolean = false,
    val isUserAdded: Boolean = false,
    val discoveredByRadar: Boolean = false,
    val status: String = ApplicationStatus.NONE.name,
    val personalNotes: String = "",
    val safetyNote: String = "",
    val createdAtMillis: Long = System.currentTimeMillis(),
    val lastUpdatedMillis: Long = System.currentTimeMillis()
) {
    val categoryEnum: ProductCategory
        get() = ProductCategory.fromName(category)

    val sourceTypeEnum: SourceType
        get() = SourceType.fromName(sourceType)

    val statusEnum: ApplicationStatus
        get() = ApplicationStatus.fromName(status)
}

@Entity(tableName = "scan_logs")
data class ScanLogEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val querySummary: String,
    val foundCount: Int,
    val sourcesPipeSeparated: String,
    val webQueriesCommaSeparated: String,
    val summaryText: String,
    val searchSuggestionsHtml: String = "",
    val timestampMillis: Long = System.currentTimeMillis()
)
