package com.muzrc.myservis.updater

import com.google.gson.JsonParser
import com.muzrc.myservis.BuildConfig
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import okhttp3.OkHttpClient
import okhttp3.Request
import java.util.concurrent.TimeUnit

data class UpdateInfo(
    val versionName: String,
    val versionCode: Int,
    val apkUrl: String,
    val releaseNotes: String,
    val sizeBytes: Long,
    val isUpdateAvailable: Boolean
)

class GitHubUpdater {
    private val repo = "MuzRC/MyServis"
    private val versionJsonUrl = "https://raw.githubusercontent.com/$repo/main/version.json"
    private val latestReleaseApi = "https://api.github.com/repos/$repo/releases/latest"

    private val client = OkHttpClient.Builder()
        .connectTimeout(20, TimeUnit.SECONDS)
        .readTimeout(25, TimeUnit.SECONDS)
        .build()

    suspend fun checkForUpdate(): Result<UpdateInfo> = withContext(Dispatchers.IO) {
        runCatching {
            val fromVersionJson = runCatching { fetchFromVersionJson() }.getOrNull()
            if (fromVersionJson != null) return@runCatching fromVersionJson
            fetchFromGitHubReleases()
        }
    }

    private fun fetchFromVersionJson(): UpdateInfo {
        val req = Request.Builder()
            .url("$versionJsonUrl?t=${System.currentTimeMillis()}")
            .header("Cache-Control", "no-cache")
            .get()
            .build()

        client.newCall(req).execute().use { resp ->
            if (!resp.isSuccessful) error("HTTP ${resp.code}")
            val body = resp.body?.string().orEmpty()
            val obj = JsonParser.parseString(body).asJsonObject
            val verCode = obj.get("versionCode")?.asInt ?: 0
            val verName = obj.get("versionName")?.asString
                ?: obj.get("latestVersion")?.asString
                ?: "1.0.0"
            val apkUrl = obj.get("apkUrl")?.asString
                ?: obj.get("downloadUrl")?.asString
                ?: error("URL APK tiada dalam version.json")
            val notes = obj.get("releaseNotes")?.asString ?: "Kemaskini baharu tersedia."
            val size = obj.get("size")?.asLong ?: -1L

            val hasUpdate = if (verCode > 0) {
                verCode > BuildConfig.VERSION_CODE
            } else {
                compareVersions(verName, BuildConfig.VERSION_NAME) > 0
            }

            return UpdateInfo(
                versionName = verName,
                versionCode = verCode,
                apkUrl = apkUrl,
                releaseNotes = notes,
                sizeBytes = size,
                isUpdateAvailable = hasUpdate
            )
        }
    }

    private fun fetchFromGitHubReleases(): UpdateInfo {
        val req = Request.Builder()
            .url(latestReleaseApi)
            .header("Accept", "application/vnd.github+json")
            .get()
            .build()

        client.newCall(req).execute().use { resp ->
            if (!resp.isSuccessful) error("Gagal semak GitHub Release (HTTP ${resp.code})")
            val body = resp.body?.string().orEmpty()
            val obj = JsonParser.parseString(body).asJsonObject
            val tag = (obj.get("tag_name")?.asString ?: "0.0.0").removePrefix("v")
            val notes = obj.get("body")?.asString ?: "Kemaskini baharu tersedia."
            val assets = obj.getAsJsonArray("assets")

            var apkUrl = ""
            var size = -1L
            if (assets != null) {
                for (a in assets) {
                    val assetObj = a.asJsonObject
                    val name = assetObj.get("name")?.asString.orEmpty()
                    if (name.endsWith(".apk", ignoreCase = true)) {
                        apkUrl = assetObj.get("browser_download_url")?.asString.orEmpty()
                        size = assetObj.get("size")?.asLong ?: -1L
                        break
                    }
                }
            }
            if (apkUrl.isBlank()) error("Tiada fail APK dalam GitHub Release terkini.")

            val hasUpdate = compareVersions(tag, BuildConfig.VERSION_NAME) > 0
            return UpdateInfo(
                versionName = tag,
                versionCode = 0,
                apkUrl = apkUrl,
                releaseNotes = notes,
                sizeBytes = size,
                isUpdateAvailable = hasUpdate
            )
        }
    }

    private fun compareVersions(remote: String, local: String): Int {
        val rParts = remote.split(".").map { it.filter(Char::isDigit).toIntOrNull() ?: 0 }
        val lParts = local.split(".").map { it.filter(Char::isDigit).toIntOrNull() ?: 0 }
        val max = maxOf(rParts.size, lParts.size)
        for (i in 0 until max) {
            val r = rParts.getOrElse(i) { 0 }
            val l = lParts.getOrElse(i) { 0 }
            if (r != l) return r.compareTo(l)
        }
        return 0
    }
}
