package com.example.widget

import android.app.PendingIntent
import android.appwidget.AppWidgetManager
import android.content.ComponentName
import android.content.Context
import android.content.Intent
import android.os.Build
import android.widget.RemoteViews
import com.example.MainActivity
import com.example.R
import com.example.sync.SyncPreferences
import com.example.sync.SyncSettings

object WidgetUpdater {
    const val ACTION_POKE_MASCOT = "com.aistudio.ysformhub.action.POKE_MASCOT"
    const val ACTION_REFRESH_FORMS = "com.aistudio.ysformhub.action.REFRESH_FORMS"
    const val EXTRA_FROM_WIDGET = "extra_from_widget"

    private val POKE_CHEERS = listOf(
        "¡Hoy es tu día para ganar PR gratis!",
        "¡Me encantan tus mimos! Sigamos buscando",
        "¡Un toque más y encontramos un sérum gratis!",
        "¡Tu perfil creator va a brillar muchísimo!",
        "¡No te pierdas las campañas de esta semana!"
    )

    fun firstNameOf(rawName: String): String? =
        rawName.trim().substringBefore(" ").takeIf { it.isNotBlank() }

    fun buildCompanionTitle(rawName: String): String {
        val name = firstNameOf(rawName)
        return if (name != null) "Yuri · Hola, $name" else "Yuri · YesStyle"
    }

    fun buildMascotMessage(settings: SyncSettings, isRefreshing: Boolean = false): String {
        val name = firstNameOf(settings.userName)
        if (isRefreshing) {
            return if (name != null) {
                "¡$name! Buscando formularios fresquitos para ti…"
            } else {
                "Buscando formularios fresquitos en los 12 hubs…"
            }
        }
        return when {
            settings.unseenNewForms > 0 ->
                if (name != null) {
                    "¡$name! Hay ${settings.unseenNewForms} formularios nuevos esperando por ti"
                } else {
                    "¡Yuju! Hay ${settings.unseenNewForms} formularios nuevos esperando por ti"
                }
            settings.closingSoonCache > 0 ->
                if (name != null) {
                    "¡Corre, $name! ${settings.closingSoonCache} formularios cierran muy pronto"
                } else {
                    "¡Corre linda! ${settings.closingSoonCache} formularios cierran muy pronto"
                }
            settings.mascotPokeCount > 0 -> {
                val idx = (settings.mascotPokeCount - 1) % POKE_CHEERS.size
                if (name != null) {
                    listOf(
                        "¡$name, hoy es tu día para ganar PR gratis!",
                        "¡Me encantan tus mimos, $name! Sigamos buscando",
                        "¡Un toque más y hallamos un sérum gratis, $name!",
                        "¡Tu perfil creator va a brillar mucho, $name!",
                        "¡$name, no te pierdas las campañas de esta semana!"
                    )[idx]
                } else {
                    POKE_CHEERS[idx]
                }
            }
            else ->
                if (name != null) {
                    "¡Hola, $name! Tienes ${settings.totalFormsCache} formularios activos para llenar"
                } else {
                    "¡Hola! Tienes ${settings.totalFormsCache} formularios activos para llenar"
                }
        }
    }

    fun buildBadgeText(settings: SyncSettings, mini: Boolean = false): String {
        return when {
            settings.unseenNewForms > 0 ->
                if (mini) "${settings.unseenNewForms} nuevos" else "${settings.unseenNewForms} nuevos"
            settings.closingSoonCache > 0 ->
                if (mini) "${settings.closingSoonCache} urge" else "${settings.closingSoonCache} cierran"
            else ->
                if (mini) "${settings.totalFormsCache} PR" else "${settings.totalFormsCache} activos"
        }
    }

    fun updateAll(context: Context, isRefreshing: Boolean = false) {
        val manager = AppWidgetManager.getInstance(context)
        val bannerIds = manager.getAppWidgetIds(ComponentName(context, MascotBannerWidgetProvider::class.java))
        val miniIds = manager.getAppWidgetIds(ComponentName(context, MascotMiniWidgetProvider::class.java))
        if (bannerIds.isNotEmpty()) {
            updateBannerWidgets(context, manager, bannerIds, isRefreshing)
        }
        if (miniIds.isNotEmpty()) {
            updateMiniWidgets(context, manager, miniIds, isRefreshing)
        }
    }

    fun updateBannerWidgets(
        context: Context,
        manager: AppWidgetManager,
        appWidgetIds: IntArray,
        isRefreshing: Boolean = false
    ) {
        val settings = SyncPreferences(context).read()
        val theme = WidgetTheme.fromId(settings.widgetTheme)
        val message = buildMascotMessage(settings, isRefreshing)
        val badge = buildBadgeText(settings, mini = false)
        val title = buildCompanionTitle(settings.userName)

        val openPending = createOpenAppPendingIntent(context, 2001)
        val pokePending = createBroadcastPendingIntent(context, MascotBannerWidgetProvider::class.java, ACTION_POKE_MASCOT, 2002)
        val refreshPending = createBroadcastPendingIntent(context, MascotBannerWidgetProvider::class.java, ACTION_REFRESH_FORMS, 2003)

        for (widgetId in appWidgetIds) {
            val views = RemoteViews(context.packageName, R.layout.widget_mascot_banner).apply {
                setInt(R.id.widget_root, "setBackgroundResource", theme.bgRes)
                setInt(R.id.tv_widget_badge, "setBackgroundResource", theme.pillRes)
                setInt(R.id.btn_widget_open, "setBackgroundResource", theme.pillRes)
                setTextColor(R.id.tv_widget_title, theme.titleHex)
                setTextColor(R.id.btn_widget_poke, theme.titleHex)

                setTextViewText(R.id.tv_widget_title, title)
                setTextViewText(R.id.tv_widget_badge, badge)
                setTextViewText(R.id.tv_widget_message, message)

                setOnClickPendingIntent(R.id.widget_root, openPending)
                setOnClickPendingIntent(R.id.btn_widget_open, openPending)
                setOnClickPendingIntent(R.id.widget_mascot_container, pokePending)
                setOnClickPendingIntent(R.id.btn_widget_poke, pokePending)
                setOnClickPendingIntent(R.id.btn_widget_refresh, refreshPending)
            }
            manager.updateAppWidget(widgetId, views)
        }
    }

    fun updateMiniWidgets(
        context: Context,
        manager: AppWidgetManager,
        appWidgetIds: IntArray,
        isRefreshing: Boolean = false
    ) {
        val settings = SyncPreferences(context).read()
        val theme = WidgetTheme.fromId(settings.widgetTheme)
        val badge = if (isRefreshing) "Buscando…" else buildBadgeText(settings, mini = true)
        val name = firstNameOf(settings.userName)
        val mood = when {
            isRefreshing -> "…"
            settings.unseenNewForms > 0 -> if (name != null) "¡$name!" else "¡Nuevo!"
            settings.mascotPokeCount % 2 == 1 -> if (name != null) "♥ $name" else "♥ Yuri"
            else -> name ?: "Yuri"
        }

        val openPending = createOpenAppPendingIntent(context, 3001)
        val pokePending = createBroadcastPendingIntent(context, MascotMiniWidgetProvider::class.java, ACTION_POKE_MASCOT, 3002)

        for (widgetId in appWidgetIds) {
            val views = RemoteViews(context.packageName, R.layout.widget_mascot_mini).apply {
                setInt(R.id.mini_root, "setBackgroundResource", theme.bgRes)
                setInt(R.id.tv_mini_badge, "setBackgroundResource", theme.pillRes)
                setTextColor(R.id.tv_mini_mood, theme.titleHex)
                setTextViewText(R.id.tv_mini_badge, badge)
                setTextViewText(R.id.tv_mini_mood, mood)

                setOnClickPendingIntent(R.id.mini_root, openPending)
                setOnClickPendingIntent(R.id.mini_mascot_flipper, pokePending)
            }
            manager.updateAppWidget(widgetId, views)
        }
    }

    fun requestPinWidget(context: Context, mini: Boolean): Boolean {
        if (Build.VERSION.SDK_INT < Build.VERSION_CODES.O) return false
        val manager = AppWidgetManager.getInstance(context)
        if (!manager.isRequestPinAppWidgetSupported) return false
        val provider = ComponentName(
            context,
            if (mini) MascotMiniWidgetProvider::class.java else MascotBannerWidgetProvider::class.java
        )
        return manager.requestPinAppWidget(provider, null, null)
    }

    private fun createOpenAppPendingIntent(context: Context, requestCode: Int): PendingIntent {
        val intent = Intent(context, MainActivity::class.java).apply {
            flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP
            putExtra(EXTRA_FROM_WIDGET, true)
        }
        return PendingIntent.getActivity(
            context,
            requestCode,
            intent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )
    }

    private fun createBroadcastPendingIntent(
        context: Context,
        targetClass: Class<*>,
        action: String,
        requestCode: Int
    ): PendingIntent {
        val intent = Intent(context, targetClass).apply {
            this.action = action
        }
        return PendingIntent.getBroadcast(
            context,
            requestCode,
            intent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )
    }
}
