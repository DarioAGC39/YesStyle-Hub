package com.example.widget

import android.appwidget.AppWidgetManager
import android.appwidget.AppWidgetProvider
import android.content.Context
import android.content.Intent
import android.util.Log
import com.example.data.AppDatabase
import com.example.data.OpportunityRepository
import com.example.notify.FormNotificationHelper
import com.example.sync.DirectFormMiner
import com.example.sync.SyncPreferences
import com.example.util.daysUntilDeadline
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.launch

private const val TAG = "MascotWidgetProviders"

private fun handleCommonWidgetAction(provider: AppWidgetProvider, context: Context, intent: Intent): Boolean {
    return when (intent.action) {
        WidgetUpdater.ACTION_POKE_MASCOT -> {
            SyncPreferences(context).incrementMascotPoke()
            WidgetUpdater.updateAll(context, isRefreshing = false)
            true
        }
        WidgetUpdater.ACTION_REFRESH_FORMS -> {
            val pendingResult = provider.goAsync()
            WidgetUpdater.updateAll(context, isRefreshing = true)
            CoroutineScope(SupervisorJob() + Dispatchers.IO).launch {
                try {
                    val dao = AppDatabase.getInstance(context.applicationContext).opportunityDao()
                    val repo = OpportunityRepository(dao)
                    val prefs = SyncPreferences(context.applicationContext)
                    val result = DirectFormMiner.mineAllHubs()
                    val inserted = repo.insertNewOpportunities(result.items)
                    if (result.hubsSucceeded > 0) {
                        prefs.recordSyncResult(
                            timestampMillis = result.timestampMillis,
                            newCount = inserted,
                            hubsOk = result.hubsSucceeded,
                            closedSkipped = result.closedSkipped
                        )
                    }
                    val all = dao.getAllOnce()
                    val now = System.currentTimeMillis()
                    val closingSoon = all.count { opp ->
                        val d = daysUntilDeadline(opp.deadlineEpochMillis, now)
                        d != null && d in 0..7
                    }
                    prefs.updateCatalogCounts(all.size, closingSoon)
                    if (inserted > 0) {
                        prefs.addUnseenNewForms(inserted)
                        val brands = result.items.take(3).map { it.brand }
                        FormNotificationHelper.notifyNewForms(context.applicationContext, inserted, brands)
                    }
                } catch (e: Exception) {
                    Log.e(TAG, "Widget refresh failed", e)
                } finally {
                    WidgetUpdater.updateAll(context.applicationContext, isRefreshing = false)
                    pendingResult.finish()
                }
            }
            true
        }
        else -> false
    }
}

class MascotBannerWidgetProvider : AppWidgetProvider() {
    override fun onUpdate(
        context: Context,
        appWidgetManager: AppWidgetManager,
        appWidgetIds: IntArray
    ) {
        WidgetUpdater.updateBannerWidgets(context, appWidgetManager, appWidgetIds)
    }

    override fun onReceive(context: Context, intent: Intent) {
        if (!handleCommonWidgetAction(this, context, intent)) {
            super.onReceive(context, intent)
        }
    }
}

class MascotMiniWidgetProvider : AppWidgetProvider() {
    override fun onUpdate(
        context: Context,
        appWidgetManager: AppWidgetManager,
        appWidgetIds: IntArray
    ) {
        WidgetUpdater.updateMiniWidgets(context, appWidgetManager, appWidgetIds)
    }

    override fun onReceive(context: Context, intent: Intent) {
        if (!handleCommonWidgetAction(this, context, intent)) {
            super.onReceive(context, intent)
        }
    }
}
