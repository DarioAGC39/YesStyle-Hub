package com.example.util

import android.content.ClipData
import android.content.ClipboardManager
import android.content.Context
import android.content.Intent
import android.net.Uri
import android.util.Log
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import java.util.concurrent.TimeUnit

private const val TAG = "DateAndUrlUtils"

fun openExternalUrl(context: Context, rawUrl: String): Boolean {
    return try {
        val safeUrl = if (rawUrl.startsWith("http://") || rawUrl.startsWith("https://")) {
            rawUrl
        } else {
            "https://$rawUrl"
        }
        val intent = Intent(Intent.ACTION_VIEW, Uri.parse(safeUrl)).apply {
            addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        }
        context.startActivity(intent)
        true
    } catch (e: Exception) {
        Log.e(TAG, "Unable to open URL: $rawUrl", e)
        false
    }
}

fun shareOpportunity(context: Context, title: String, brand: String, url: String) {
    val shareText = "Colaboración K-Beauty / YesStyle:\n$title ($brand)\n$url"
    val intent = Intent(Intent.ACTION_SEND).apply {
        type = "text/plain"
        putExtra(Intent.EXTRA_TEXT, shareText)
    }
    context.startActivity(Intent.createChooser(intent, "Compartir enlace"))
}

fun copyTextToClipboard(context: Context, label: String, text: String) {
    val clipboard = context.getSystemService(Context.CLIPBOARD_SERVICE) as? ClipboardManager
    clipboard?.setPrimaryClip(ClipData.newPlainText(label, text))
}

fun daysUntilDeadline(deadlineMillis: Long?, nowMillis: Long = System.currentTimeMillis()): Long? {
    if (deadlineMillis == null) return null
    val diff = deadlineMillis - nowMillis
    return TimeUnit.MILLISECONDS.toDays(diff)
}

fun formatShortDate(epochMillis: Long): String {
    val fmt = SimpleDateFormat("dd MMM yyyy", Locale("es", "ES"))
    return fmt.format(Date(epochMillis))
}

fun formatRelativeScanTime(epochMillis: Long, nowMillis: Long = System.currentTimeMillis()): String {
    val diffMinutes = TimeUnit.MILLISECONDS.toMinutes(nowMillis - epochMillis).coerceAtLeast(0)
    return when {
        diffMinutes < 1 -> "Hace un momento"
        diffMinutes < 60 -> "Hace $diffMinutes min"
        diffMinutes < 1440 -> "Hace ${diffMinutes / 60} h"
        else -> formatShortDate(epochMillis)
    }
}
