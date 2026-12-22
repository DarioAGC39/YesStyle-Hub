package com.example.sync

import android.content.Context

data class SyncSettings(
    val autoSyncEnabled: Boolean = true,
    val intervalHours: Long = 24L,
    val lastSyncMillis: Long = 0L,
    val lastSyncNewCount: Int = 0,
    val lastSyncHubsOk: Int = 0,
    val lastSyncClosedSkipped: Int = 0,
    val notificationsEnabled: Boolean = true,
    val widgetTheme: String = "ROSE",
    val totalFormsCache: Int = 32,
    val closingSoonCache: Int = 0,
    val unseenNewForms: Int = 0,
    val mascotPokeCount: Int = 0,
    val userName: String = "",
    val hasAskedUserName: Boolean = false,
    val githubRepo: String = "",
    val lastUpdateCheckMillis: Long = 0L,
    val skippedUpdateTag: String = "",
    val notifiedUpdateTag: String = ""
)

class SyncPreferences(context: Context) {
    private val prefs = context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)

    fun read(): SyncSettings = SyncSettings(
        autoSyncEnabled = prefs.getBoolean(KEY_ENABLED, true),
        intervalHours = prefs.getLong(KEY_INTERVAL_HOURS, 24L),
        lastSyncMillis = prefs.getLong(KEY_LAST_SYNC_MS, 0L),
        lastSyncNewCount = prefs.getInt(KEY_LAST_NEW_COUNT, 0),
        lastSyncHubsOk = prefs.getInt(KEY_LAST_HUBS_OK, 0),
        lastSyncClosedSkipped = prefs.getInt(KEY_LAST_CLOSED_SKIPPED, 0),
        notificationsEnabled = prefs.getBoolean(KEY_NOTIFICATIONS_ENABLED, true),
        widgetTheme = prefs.getString(KEY_WIDGET_THEME, "ROSE") ?: "ROSE",
        totalFormsCache = prefs.getInt(KEY_TOTAL_FORMS_CACHE, 32),
        closingSoonCache = prefs.getInt(KEY_CLOSING_SOON_CACHE, 0),
        unseenNewForms = prefs.getInt(KEY_UNSEEN_NEW_FORMS, 0),
        mascotPokeCount = prefs.getInt(KEY_MASCOT_POKE_COUNT, 0),
        userName = prefs.getString(KEY_USER_NAME, "") ?: "",
        hasAskedUserName = prefs.getBoolean(KEY_HAS_ASKED_USER_NAME, false),
        githubRepo = prefs.getString(KEY_GITHUB_REPO, "") ?: "",
        lastUpdateCheckMillis = prefs.getLong(KEY_LAST_UPDATE_CHECK_MS, 0L),
        skippedUpdateTag = prefs.getString(KEY_SKIPPED_UPDATE_TAG, "") ?: "",
        notifiedUpdateTag = prefs.getString(KEY_NOTIFIED_UPDATE_TAG, "") ?: ""
    )

    fun setEnabled(enabled: Boolean) {
        prefs.edit().putBoolean(KEY_ENABLED, enabled).apply()
    }

    fun setIntervalHours(hours: Long) {
        prefs.edit().putLong(KEY_INTERVAL_HOURS, hours).apply()
    }

    fun setNotificationsEnabled(enabled: Boolean) {
        prefs.edit().putBoolean(KEY_NOTIFICATIONS_ENABLED, enabled).apply()
    }

    fun setWidgetTheme(themeId: String) {
        prefs.edit().putString(KEY_WIDGET_THEME, themeId).apply()
    }

    fun setUserName(rawName: String) {
        val clean = rawName.trim().replace(Regex("\\s+"), " ").take(24)
        prefs.edit()
            .putString(KEY_USER_NAME, clean)
            .putBoolean(KEY_HAS_ASKED_USER_NAME, true)
            .apply()
    }

    fun markUserNameAsked() {
        prefs.edit().putBoolean(KEY_HAS_ASKED_USER_NAME, true).apply()
    }

    fun setGithubRepo(slug: String) {
        prefs.edit()
            .putString(KEY_GITHUB_REPO, slug.trim())
            .putLong(KEY_LAST_UPDATE_CHECK_MS, 0L)
            .apply()
    }

    fun recordUpdateCheck(timestampMillis: Long) {
        prefs.edit().putLong(KEY_LAST_UPDATE_CHECK_MS, timestampMillis).apply()
    }

    fun setSkippedUpdateTag(tag: String) {
        prefs.edit().putString(KEY_SKIPPED_UPDATE_TAG, tag).apply()
    }

    fun setNotifiedUpdateTag(tag: String) {
        prefs.edit().putString(KEY_NOTIFIED_UPDATE_TAG, tag).apply()
    }

    fun updateCatalogCounts(totalForms: Int, closingSoon: Int) {
        prefs.edit()
            .putInt(KEY_TOTAL_FORMS_CACHE, totalForms)
            .putInt(KEY_CLOSING_SOON_CACHE, closingSoon)
            .apply()
    }

    fun addUnseenNewForms(added: Int) {
        if (added <= 0) return
        val next = (prefs.getInt(KEY_UNSEEN_NEW_FORMS, 0) + added).coerceAtMost(99)
        prefs.edit().putInt(KEY_UNSEEN_NEW_FORMS, next).apply()
    }

    fun clearUnseenNewForms() {
        prefs.edit().putInt(KEY_UNSEEN_NEW_FORMS, 0).apply()
    }

    fun incrementMascotPoke(): Int {
        val next = prefs.getInt(KEY_MASCOT_POKE_COUNT, 0) + 1
        prefs.edit().putInt(KEY_MASCOT_POKE_COUNT, next).apply()
        return next
    }

    fun recordSyncResult(
        timestampMillis: Long,
        newCount: Int,
        hubsOk: Int,
        closedSkipped: Int
    ) {
        prefs.edit()
            .putLong(KEY_LAST_SYNC_MS, timestampMillis)
            .putInt(KEY_LAST_NEW_COUNT, newCount)
            .putInt(KEY_LAST_HUBS_OK, hubsOk)
            .putInt(KEY_LAST_CLOSED_SKIPPED, closedSkipped)
            .apply()
    }

    companion object {
        private const val PREFS_NAME = "yesstyle_auto_sync_prefs"
        private const val KEY_ENABLED = "auto_sync_enabled"
        private const val KEY_INTERVAL_HOURS = "sync_interval_hours"
        private const val KEY_LAST_SYNC_MS = "last_sync_millis"
        private const val KEY_LAST_NEW_COUNT = "last_sync_new_count"
        private const val KEY_LAST_HUBS_OK = "last_sync_hubs_ok"
        private const val KEY_LAST_CLOSED_SKIPPED = "last_sync_closed_skipped"
        private const val KEY_NOTIFICATIONS_ENABLED = "notifications_enabled"
        private const val KEY_WIDGET_THEME = "widget_theme"
        private const val KEY_TOTAL_FORMS_CACHE = "total_forms_cache"
        private const val KEY_CLOSING_SOON_CACHE = "closing_soon_cache"
        private const val KEY_UNSEEN_NEW_FORMS = "unseen_new_forms"
        private const val KEY_MASCOT_POKE_COUNT = "mascot_poke_count"
        private const val KEY_USER_NAME = "user_name"
        private const val KEY_HAS_ASKED_USER_NAME = "has_asked_user_name"
        private const val KEY_GITHUB_REPO = "github_release_repo"
        private const val KEY_LAST_UPDATE_CHECK_MS = "last_update_check_millis"
        private const val KEY_SKIPPED_UPDATE_TAG = "skipped_update_tag"
        private const val KEY_NOTIFIED_UPDATE_TAG = "notified_update_tag"
    }
}
