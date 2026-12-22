package com.example.util

import android.content.ClipData
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.net.Uri
import android.util.Log
import androidx.core.content.FileProvider
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.io.File

private const val TAG = "ShareAppHelper"

object ShareAppHelper {
    const val SHARED_APP_URL = "https://ais-pre-jndkbokfh2vwxs3iqtiibd-119528076160.us-west1.run.app"
    private const val SHARED_APK_DIR = "shared_apk"
    private const val SHARED_APK_NAME = "YesStyleHub.apk"
    private const val APK_MIME_TYPE = "application/vnd.android.package-archive"

    fun buildInviteText(): String {
        return "¡Mira YesStyle Hub! Centraliza formularios gratis de YesStyle y marcas K-Beauty, se actualiza sola en el móvil, envía alertas cuando salen nuevos y tiene a Yuri en un widget animado muy cute.\n\nÁbrela o compártela aquí:\n$SHARED_APP_URL"
    }

    fun isPackageInstalled(context: Context, packageName: String): Boolean {
        return try {
            @Suppress("DEPRECATION")
            context.packageManager.getPackageInfo(packageName, 0)
            true
        } catch (_: PackageManager.NameNotFoundException) {
            false
        } catch (_: Exception) {
            false
        }
    }

    fun findWhatsAppPackage(context: Context): String? {
        return when {
            isPackageInstalled(context, "com.whatsapp") -> "com.whatsapp"
            isPackageInstalled(context, "com.whatsapp.w4b") -> "com.whatsapp.w4b"
            else -> null
        }
    }

    suspend fun getShareableApkUri(context: Context): Uri? = withContext(Dispatchers.IO) {
        try {
            val sourcePath = context.applicationInfo.sourceDir ?: return@withContext null
            val sourceFile = File(sourcePath)
            if (!sourceFile.exists() || !sourceFile.isFile || !sourceFile.canRead()) {
                return@withContext null
            }
            val dir = File(context.cacheDir, SHARED_APK_DIR)
            if (!dir.exists()) dir.mkdirs()
            val destFile = File(dir, SHARED_APK_NAME)
            // Refresh copy only when size differs or missing
            if (!destFile.exists() || destFile.length() != sourceFile.length()) {
                sourceFile.inputStream().use { input ->
                    destFile.outputStream().use { output ->
                        input.copyTo(output)
                    }
                }
            }
            if (!destFile.exists() || destFile.length() == 0L) {
                return@withContext null
            }
            FileProvider.getUriForFile(
                context,
                "${context.packageName}.fileprovider",
                destFile
            )
        } catch (e: Exception) {
            Log.e(TAG, "Unable to prepare shareable APK", e)
            null
        }
    }

    suspend fun shareApkViaChooser(context: Context): Boolean {
        val uri = getShareableApkUri(context) ?: return false
        return try {
            val intent = buildApkSendIntent(context, uri, APK_MIME_TYPE)
            val chooser = Intent.createChooser(intent, "Compartir YesStyle Hub (APK)").apply {
                addFlags(Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_GRANT_READ_URI_PERMISSION)
            }
            context.startActivity(chooser)
            true
        } catch (e: Exception) {
            Log.e(TAG, "Failed to launch APK share chooser", e)
            false
        }
    }

    suspend fun shareApkViaWhatsApp(context: Context): Boolean {
        val waPkg = findWhatsAppPackage(context)
        val uri = getShareableApkUri(context) ?: return shareInviteLink(context, preferWhatsApp = true)
        if (waPkg == null) {
            return shareApkViaChooser(context)
        }
        return try {
            val intent = buildApkSendIntent(context, uri, APK_MIME_TYPE).apply {
                setPackage(waPkg)
                addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
            }
            context.startActivity(intent)
            true
        } catch (e: Exception) {
            Log.w(TAG, "WhatsApp rejected APK intent, retrying with chooser", e)
            shareApkViaChooser(context)
        }
    }

    suspend fun shareApkViaBluetooth(context: Context): Boolean {
        val uri = getShareableApkUri(context) ?: return false
        return try {
            val btIntent = buildApkSendIntent(context, uri, APK_MIME_TYPE).apply {
                setPackage("com.android.bluetooth")
                addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
            }
            context.startActivity(btIntent)
            true
        } catch (e: Exception) {
            Log.w(TAG, "Direct Bluetooth share unavailable, opening system share sheet", e)
            shareApkViaChooser(context)
        }
    }

    fun shareInviteLink(context: Context, preferWhatsApp: Boolean = false): Boolean {
        val text = buildInviteText()
        val intent = Intent(Intent.ACTION_SEND).apply {
            type = "text/plain"
            putExtra(Intent.EXTRA_SUBJECT, "YesStyle Hub")
            putExtra(Intent.EXTRA_TEXT, text)
            if (preferWhatsApp) {
                val waPkg = findWhatsAppPackage(context)
                if (waPkg != null) setPackage(waPkg)
            }
        }
        return try {
            if (preferWhatsApp && intent.`package` != null) {
                intent.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
                context.startActivity(intent)
            } else {
                val chooser = Intent.createChooser(intent, "Compartir enlace de YesStyle Hub").apply {
                    addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
                }
                context.startActivity(chooser)
            }
            true
        } catch (e: Exception) {
            Log.e(TAG, "Failed to share invite link", e)
            false
        }
    }

    private fun buildApkSendIntent(context: Context, uri: Uri, mimeType: String): Intent {
        return Intent(Intent.ACTION_SEND).apply {
            type = mimeType
            putExtra(Intent.EXTRA_STREAM, uri)
            putExtra(Intent.EXTRA_SUBJECT, "YesStyle Hub.apk")
            putExtra(Intent.EXTRA_TEXT, buildInviteText())
            clipData = ClipData.newUri(context.contentResolver, "YesStyleHub.apk", uri)
            addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
        }
    }
}
