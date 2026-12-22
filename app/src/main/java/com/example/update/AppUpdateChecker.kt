package com.example.update

import android.util.Log
import com.example.BuildConfig
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import okhttp3.OkHttpClient
import okhttp3.Request
import org.json.JSONObject
import java.util.concurrent.TimeUnit

private const val TAG = "AppUpdateChecker"

data class AppUpdateInfo(
    val latestTag: String,
    val latestVersion: String,
    val currentVersion: String,
    val title: String,
    val notes: String,
    val downloadUrl: String,
    val isApkAsset: Boolean
)

sealed class UpdateCheckResult {
    data class UpdateAvailable(val info: AppUpdateInfo) : UpdateCheckResult()
    data class UpToDate(val currentVersion: String) : UpdateCheckResult()
    data class Error(val message: String) : UpdateCheckResult()
}

object AppUpdateChecker {
    private val SLUG_REGEX = Regex("^[A-Za-z0-9._-]+/[A-Za-z0-9._-]+$")

    private val client: OkHttpClient by lazy {
        OkHttpClient.Builder()
            .connectTimeout(10, TimeUnit.SECONDS)
            .readTimeout(12, TimeUnit.SECONDS)
            .build()
    }

    fun normalizeRepoSlug(rawInput: String): String? {
        var cleaned = rawInput.trim()
        if (cleaned.isEmpty()) return null
        cleaned = cleaned
            .removePrefix("https://github.com/")
            .removePrefix("http://github.com/")
            .removePrefix("www.github.com/")
            .removePrefix("github.com/")
            .trim('/')
            .removeSuffix(".git")
        val parts = cleaned.split('/').filter { it.isNotBlank() }
        if (parts.size < 2) return null
        val slug = "${parts[0]}/${parts[1]}"
        return slug.takeIf { SLUG_REGEX.matches(it) }
    }

    fun normalizeVersionDigits(raw: String): String {
        return raw.trim()
            .removePrefix("v")
            .removePrefix("V")
            .substringBefore('-')
            .substringBefore('+')
            .trim()
    }

    fun isNewerVersion(latestTag: String, currentVersion: String): Boolean {
        val latest = normalizeVersionDigits(latestTag).split('.').map { it.toIntOrNull() ?: 0 }
        val current = normalizeVersionDigits(currentVersion).split('.').map { it.toIntOrNull() ?: 0 }
        val maxLen = maxOf(latest.size, current.size)
        for (i in 0 until maxLen) {
            val l = latest.getOrElse(i) { 0 }
            val c = current.getOrElse(i) { 0 }
            if (l > c) return true
            if (l < c) return false
        }
        return false
    }

    suspend fun checkLatestRelease(
        rawRepo: String,
        currentVersion: String = BuildConfig.VERSION_NAME
    ): UpdateCheckResult = withContext(Dispatchers.IO) {
        val slug = normalizeRepoSlug(rawRepo)
            ?: return@withContext UpdateCheckResult.Error(
                "Formato inválido. Usa usuario/repositorio o el enlace de GitHub."
            )

        val apiUrl = "https://api.github.com/repos/$slug/releases/latest"
        val request = Request.Builder()
            .url(apiUrl)
            .header("Accept", "application/vnd.github+json")
            .header("User-Agent", "YesStyleHub-Android/${BuildConfig.VERSION_NAME}")
            .build()

        try {
            client.newCall(request).execute().use { response ->
                when (response.code) {
                    404 -> return@withContext UpdateCheckResult.Error(
                        "Aún no hay ningún Release publicado en $slug (o el repo es privado)."
                    )
                    403 -> return@withContext UpdateCheckResult.Error(
                        "Límite temporal de GitHub alcanzado. Inténtalo más tarde."
                    )
                    !in 200..299 -> return@withContext UpdateCheckResult.Error(
                        "No se pudo consultar GitHub (código ${response.code})."
                    )
                }

                val bodyText = response.body?.string()
                    ?: return@withContext UpdateCheckResult.Error("Respuesta vacía de GitHub.")

                val json = JSONObject(bodyText)
                val tagName = json.optString("tag_name").trim()
                if (tagName.isBlank()) {
                    return@withContext UpdateCheckResult.Error("El Release no tiene número de versión (tag).")
                }

                val releaseTitle = json.optString("name").trim().ifBlank { "Versión $tagName" }
                val releaseNotes = json.optString("body").trim()
                    .ifBlank { "Mejoras y nuevos ajustes en YesStyle Hub." }
                    .take(600)
                val htmlUrl = json.optString("html_url").trim()
                    .ifBlank { "https://github.com/$slug/releases/latest" }

                var apkUrl = ""
                val assets = json.optJSONArray("assets")
                if (assets != null) {
                    for (i in 0 until assets.length()) {
                        val asset = assets.optJSONObject(i) ?: continue
                        val name = asset.optString("name").lowercase()
                        val dl = asset.optString("browser_download_url").trim()
                        if (name.endsWith(".apk") && dl.startsWith("https://")) {
                            apkUrl = dl
                            break
                        }
                    }
                }

                val finalUrl = apkUrl.ifBlank { htmlUrl }
                val info = AppUpdateInfo(
                    latestTag = tagName,
                    latestVersion = normalizeVersionDigits(tagName),
                    currentVersion = normalizeVersionDigits(currentVersion),
                    title = releaseTitle,
                    notes = releaseNotes,
                    downloadUrl = finalUrl,
                    isApkAsset = apkUrl.isNotBlank()
                )

                if (isNewerVersion(tagName, currentVersion)) {
                    UpdateCheckResult.UpdateAvailable(info)
                } else {
                    UpdateCheckResult.UpToDate(normalizeVersionDigits(currentVersion))
                }
            }
        } catch (e: Exception) {
            Log.e(TAG, "Failed to check GitHub updates for $slug", e)
            UpdateCheckResult.Error("Sin conexión con GitHub. Revisa tu internet.")
        }
    }
}
