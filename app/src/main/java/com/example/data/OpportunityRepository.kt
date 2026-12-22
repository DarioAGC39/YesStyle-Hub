package com.example.data

import android.content.Context
import kotlinx.coroutines.flow.Flow

class OpportunityRepository(private val dao: OpportunityDao) {

    val allOpportunities: Flow<List<OpportunityEntity>> = dao.observeAll()
    val scanLogs: Flow<List<ScanLogEntity>> = dao.observeScanLogs()

    suspend fun ensureSeeded(context: Context): MinedFormsBundle? {
        // Remove the two dead 404 Linktrees identified by the Python miner
        dao.deleteById("seed_social_dodayoung2")
        dao.deleteById("seed_social_by_samar")
        dao.insertIgnore(VerifiedSeedCatalog.buildInitialItems())
        val bundle = MinedFormsLoader.loadFromAssets(context)
        if (bundle != null && bundle.items.isNotEmpty()) {
            dao.insertIgnore(bundle.items)
        }
        return bundle
    }

    suspend fun insertNewOpportunities(items: List<OpportunityEntity>): Int {
        if (items.isEmpty()) return 0
        val existingUrls = dao.getAllUrls().map { it.lowercase().trimEnd('/') }.toSet()
        val fresh = items.filter { it.formUrl.lowercase().trimEnd('/') !in existingUrls }
        if (fresh.isNotEmpty()) {
            dao.insertIgnore(fresh)
        }
        return fresh.size
    }

    suspend fun saveOpportunity(item: OpportunityEntity) {
        dao.upsert(item)
    }

    suspend fun updateStatus(id: String, status: ApplicationStatus) {
        dao.updateStatus(id, status.name)
    }

    suspend fun updateNotes(id: String, notes: String) {
        dao.updateNotes(id, notes)
    }

    suspend fun deleteOpportunity(id: String) {
        dao.deleteById(id)
    }

    suspend fun logScan(
        querySummary: String,
        result: RadarSearchResult
    ) {
        val sources = result.groundedSources.joinToString("\n") { "${it.title}|${it.uri}" }
        val queries = result.webSearchQueries.joinToString(" · ")
        dao.insertScanLog(
            ScanLogEntity(
                querySummary = querySummary,
                foundCount = result.opportunities.size,
                sourcesPipeSeparated = sources,
                webQueriesCommaSeparated = queries,
                summaryText = result.summaryText,
                searchSuggestionsHtml = result.searchSuggestionsHtml,
                timestampMillis = result.timestampMillis
            )
        )
    }
}
