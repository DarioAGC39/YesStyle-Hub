package com.example.sync

import android.app.job.JobInfo
import android.app.job.JobParameters
import android.app.job.JobScheduler
import android.app.job.JobService
import android.content.ComponentName
import android.content.Context
import android.util.Log
import com.example.data.AppDatabase
import com.example.data.OpportunityRepository
import com.example.notify.FormNotificationHelper
import com.example.update.AppUpdateChecker
import com.example.update.UpdateCheckResult
import com.example.util.daysUntilDeadline
import com.example.widget.WidgetUpdater
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.cancel
import kotlinx.coroutines.launch
import java.util.concurrent.TimeUnit

private const val TAG = "FormSyncJobService"
private const val JOB_ID = 4201

object SyncScheduler {
    fun scheduleOrCancel(context: Context, enabled: Boolean, intervalHours: Long) {
        val scheduler = context.getSystemService(Context.JOB_SCHEDULER_SERVICE) as? JobScheduler ?: return
        if (!enabled) {
            scheduler.cancel(JOB_ID)
            Log.d(TAG, "Auto-sync JobScheduler cancelled.")
            return
        }

        val component = ComponentName(context, FormSyncJobService::class.java)
        val intervalMs = TimeUnit.HOURS.toMillis(intervalHours.coerceAtLeast(12L))
        val jobInfo = JobInfo.Builder(JOB_ID, component)
            .setRequiredNetworkType(JobInfo.NETWORK_TYPE_ANY)
            .setPeriodic(intervalMs)
            .setPersisted(true)
            .build()

        val result = scheduler.schedule(jobInfo)
        Log.d(TAG, "Scheduled auto-sync every ${intervalHours}h (result=$result)")
    }
}

class FormSyncJobService : JobService() {
    private val serviceScope = CoroutineScope(SupervisorJob() + Dispatchers.IO)
    private var activeJob: Job? = null

    override fun onStartJob(params: JobParameters?): Boolean {
        activeJob = serviceScope.launch {
            try {
                val dao = AppDatabase.getInstance(applicationContext).opportunityDao()
                val repo = OpportunityRepository(dao)
                val prefs = SyncPreferences(applicationContext)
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
                    val sampleBrands = result.items.take(3).map { it.brand }
                    FormNotificationHelper.notifyNewForms(
                        context = applicationContext,
                        newCount = inserted,
                        sampleBrands = sampleBrands
                    )
                }
                WidgetUpdater.updateAll(applicationContext, isRefreshing = false)

                val saved = prefs.read()
                if (saved.githubRepo.isNotBlank()) {
                    when (val updateRes = AppUpdateChecker.checkLatestRelease(saved.githubRepo)) {
                        is UpdateCheckResult.UpdateAvailable -> {
                            val info = updateRes.info
                            if (info.latestTag != saved.notifiedUpdateTag && info.latestTag != saved.skippedUpdateTag) {
                                if (FormNotificationHelper.notifyAppUpdate(applicationContext, info)) {
                                    prefs.setNotifiedUpdateTag(info.latestTag)
                                }
                            }
                        }
                        else -> Unit
                    }
                    prefs.recordUpdateCheck(System.currentTimeMillis())
                }

                Log.d(TAG, "Background sync finished: $inserted new forms from ${result.hubsSucceeded} hubs")
            } catch (e: Exception) {
                Log.e(TAG, "Background sync failed", e)
            } finally {
                jobFinished(params, false)
            }
        }
        return true
    }

    override fun onStopJob(params: JobParameters?): Boolean {
        activeJob?.cancel()
        return true
    }

    override fun onDestroy() {
        serviceScope.cancel()
        super.onDestroy()
    }
}
