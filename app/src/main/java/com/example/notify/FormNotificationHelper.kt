package com.example.notify

import android.Manifest
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.graphics.BitmapFactory
import android.net.Uri
import android.os.Build
import android.util.Log
import androidx.core.app.NotificationCompat
import androidx.core.app.NotificationManagerCompat
import androidx.core.content.ContextCompat
import com.example.MainActivity
import com.example.R
import com.example.sync.SyncPreferences
import com.example.update.AppUpdateInfo

private const val TAG = "FormNotificationHelper"

object FormNotificationHelper {
    const val CHANNEL_ID = "yesstyle_new_forms"
    const val NOTIFICATION_ID_NEW_FORMS = 8101
    const val NOTIFICATION_ID_TEST = 8102
    const val NOTIFICATION_ID_UPDATE = 8103
    const val EXTRA_FROM_NOTIFICATION = "extra_from_new_forms_notification"

    fun createChannel(context: Context) {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            val manager = context.getSystemService(Context.NOTIFICATION_SERVICE) as? NotificationManager
                ?: return
            val existing = manager.getNotificationChannel(CHANNEL_ID)
            if (existing != null) return

            val channel = NotificationChannel(
                CHANNEL_ID,
                context.getString(R.string.notification_channel_name),
                NotificationManager.IMPORTANCE_HIGH
            ).apply {
                description = context.getString(R.string.notification_channel_desc)
                enableVibration(true)
                enableLights(true)
            }
            manager.createNotificationChannel(channel)
        }
    }

    fun hasNotificationPermission(context: Context): Boolean {
        return if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            ContextCompat.checkSelfPermission(
                context,
                Manifest.permission.POST_NOTIFICATIONS
            ) == PackageManager.PERMISSION_GRANTED
        } else {
            NotificationManagerCompat.from(context).areNotificationsEnabled()
        }
    }

    fun notifyNewForms(
        context: Context,
        newCount: Int,
        sampleBrands: List<String> = emptyList(),
        isTest: Boolean = false
    ): Boolean {
        val prefs = SyncPreferences(context).read()
        if (!isTest && !prefs.notificationsEnabled) {
            return false
        }
        if (!hasNotificationPermission(context)) {
            Log.d(TAG, "Skipping notification: POST_NOTIFICATIONS not granted.")
            return false
        }

        createChannel(context)

        val openIntent = Intent(context, MainActivity::class.java).apply {
            flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP
            putExtra(EXTRA_FROM_NOTIFICATION, true)
        }
        val pendingFlags = PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        val contentPendingIntent = PendingIntent.getActivity(context, 1001, openIntent, pendingFlags)

        val mascotBitmap = runCatching {
            BitmapFactory.decodeResource(context.resources, R.drawable.img_mascot_excited)
        }.getOrNull()

        val firstName = prefs.userName.trim().substringBefore(" ").ifBlank { null }
        val title = when {
            isTest && firstName != null -> "¡Hola, $firstName! Yuri está lista"
            isTest -> "¡Hola! Yuri está lista para avisarte"
            newCount == 1 && firstName != null -> "¡$firstName, 1 nuevo formulario gratis!"
            newCount == 1 -> "¡1 nuevo formulario gratis disponible!"
            firstName != null -> "¡$firstName, $newCount nuevos formularios listos!"
            else -> "¡$newCount nuevos formularios gratis listos!"
        }

        val cleanBrands = sampleBrands.filter { it.isNotBlank() }.distinct().take(3)
        val body = when {
            isTest && firstName != null -> "Así te avisará Yuri cada vez que encuentre formularios nuevos de YesStyle y marcas K-Beauty para ti, $firstName."
            isTest -> "Así te llegará la alerta cada vez que encuentre formularios nuevos de YesStyle y marcas K-Beauty."
            cleanBrands.isNotEmpty() && firstName != null -> "¡Corre, $firstName! Yuri encontró campañas frescas de ${cleanBrands.joinToString(", ")}. ¡Llena tu formulario antes de que cierren!"
            cleanBrands.isNotEmpty() -> "Yuri encontró campañas frescas de ${cleanBrands.joinToString(", ")}. ¡Llena tu formulario antes de que cierren!"
            firstName != null -> "¡Corre, $firstName! Yuri encontró nuevas oportunidades de colaboración K-Beauty. ¡Toca para verlas!"
            else -> "Yuri encontró nuevas oportunidades de colaboración K-Beauty. ¡Toca para verlas antes de que se llenen!"
        }

        val accentColor = ContextCompat.getColor(context, R.color.notification_accent)

        val builder = NotificationCompat.Builder(context, CHANNEL_ID)
            .setSmallIcon(R.drawable.ic_notification_heart)
            .setContentTitle(title)
            .setContentText(body)
            .setStyle(NotificationCompat.BigTextStyle().bigText(body))
            .setColor(accentColor)
            .setPriority(NotificationCompat.PRIORITY_HIGH)
            .setCategory(NotificationCompat.CATEGORY_RECOMMENDATION)
            .setAutoCancel(true)
            .setContentIntent(contentPendingIntent)
            .addAction(
                R.drawable.ic_notification_heart,
                "Ver formularios",
                contentPendingIntent
            )

        if (mascotBitmap != null) {
            builder.setLargeIcon(mascotBitmap)
        }

        return try {
            NotificationManagerCompat.from(context).notify(
                if (isTest) NOTIFICATION_ID_TEST else NOTIFICATION_ID_NEW_FORMS,
                builder.build()
            )
            true
        } catch (e: SecurityException) {
            Log.e(TAG, "Unable to show notification due to missing permission", e)
            false
        }
    }

    fun notifyAppUpdate(context: Context, info: AppUpdateInfo): Boolean {
        val prefs = SyncPreferences(context).read()
        if (!prefs.notificationsEnabled || !hasNotificationPermission(context)) {
            return false
        }
        createChannel(context)

        val downloadIntent = Intent(Intent.ACTION_VIEW, Uri.parse(info.downloadUrl)).apply {
            addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        }
        val pendingIntent = PendingIntent.getActivity(
            context,
            1009,
            downloadIntent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )

        val mascotBitmap = runCatching {
            BitmapFactory.decodeResource(context.resources, R.drawable.img_mascot_celebrate)
        }.getOrNull()

        val firstName = prefs.userName.trim().substringBefore(" ").ifBlank { null }
        val title = if (firstName != null) {
            "¡$firstName, nueva versión v${info.latestVersion}!"
        } else {
            "¡Nueva versión v${info.latestVersion} disponible!"
        }
        val body = "${info.title}. Toca «Actualizar» para descargar la nueva versión gratis."

        val builder = NotificationCompat.Builder(context, CHANNEL_ID)
            .setSmallIcon(R.drawable.ic_notification_heart)
            .setContentTitle(title)
            .setContentText(body)
            .setStyle(NotificationCompat.BigTextStyle().bigText(body))
            .setColor(ContextCompat.getColor(context, R.color.notification_accent))
            .setPriority(NotificationCompat.PRIORITY_HIGH)
            .setAutoCancel(true)
            .setContentIntent(pendingIntent)
            .addAction(R.drawable.ic_notification_heart, "Actualizar", pendingIntent)

        if (mascotBitmap != null) {
            builder.setLargeIcon(mascotBitmap)
        }

        return try {
            NotificationManagerCompat.from(context).notify(NOTIFICATION_ID_UPDATE, builder.build())
            true
        } catch (e: SecurityException) {
            Log.e(TAG, "Unable to show app update notification", e)
            false
        }
    }
}
