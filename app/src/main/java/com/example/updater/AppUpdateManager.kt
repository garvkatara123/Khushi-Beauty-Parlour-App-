package com.example.updater

import android.content.Context
import android.content.Intent
import android.net.Uri
import android.os.Build
import android.provider.Settings
import androidx.core.content.FileProvider
import com.squareup.moshi.Moshi
import com.squareup.moshi.Types
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import okhttp3.OkHttpClient
import okhttp3.Request
import java.io.File
import java.io.FileOutputStream
import java.util.concurrent.TimeUnit

const val DEFAULT_GITHUB_REPO = "garvkatara123/Khushi-Beauty-Parlour-App-"
private const val PREFS_NAME = "khushi_app_updater_prefs"
private const val KEY_SNOOZED_TAG = "snoozed_version_tag"
private const val KEY_SNOOZED_UNTIL = "snoozed_until_ms"
private const val DEFAULT_SNOOZE_HOURS = 12L

data class AppUpdateInfo(
    val versionCode: Int,
    val versionName: String,
    val tagName: String,
    val apkUrl: String,
    val releaseNotes: String,
    val mandatory: Boolean = false
)

object AppUpdateManager {

    private val moshi: Moshi by lazy { Moshi.Builder().build() }
    private val mapAdapter by lazy {
        val type = Types.newParameterizedType(Map::class.java, String::class.java, Any::class.java)
        moshi.adapter<Map<String, Any?>>(type)
    }

    private val metadataClient: OkHttpClient by lazy {
        OkHttpClient.Builder()
            .connectTimeout(8, TimeUnit.SECONDS)
            .readTimeout(10, TimeUnit.SECONDS)
            .followRedirects(true)
            .followSslRedirects(true)
            .build()
    }

    private val downloadClient: OkHttpClient by lazy {
        OkHttpClient.Builder()
            .connectTimeout(15, TimeUnit.SECONDS)
            .readTimeout(90, TimeUnit.SECONDS)
            .followRedirects(true)
            .followSslRedirects(true)
            .build()
    }

    fun extractGitHubRepoFromUrl(url: String): String? {
        val clean = url.trim()
        if (clean.isBlank()) return null
        val regex = Regex("""^https://github\.com/([^/\s]+)/([^/\s]+)(?:/|$)""", RegexOption.IGNORE_CASE)
        val match = regex.find(clean) ?: return null
        val owner = match.groupValues[1]
        val repo = match.groupValues[2].removeSuffix(".git")
        if (owner.isBlank() || repo.isBlank()) return null
        return "$owner/$repo"
    }

    fun isSafeApkDownloadUrl(url: String): Boolean {
        val trimmed = url.trim()
        if (!trimmed.startsWith("https://", ignoreCase = true)) return false
        val withoutScheme = trimmed.substringAfter("://")
        val host = withoutScheme.substringBefore("/").substringBefore("?").lowercase()
        return host == "github.com" ||
            host.endsWith(".githubusercontent.com") ||
            host.endsWith(".github.io")
    }

    /**
     * Numeric semver/dotted version comparator. Ignores leading 'v'/'V' and any suffix.
     * Example: "v1.0.11" vs "1.0.2" -> returns > 0.
     */
    fun compareVersionNames(remote: String, local: String): Int {
        val rParts = parseVersionParts(remote)
        val lParts = parseVersionParts(local)
        val maxLen = maxOf(rParts.size, lParts.size)
        for (i in 0 until maxLen) {
            val rv = rParts.getOrElse(i) { 0 }
            val lv = lParts.getOrElse(i) { 0 }
            if (rv != lv) return rv.compareTo(lv)
        }
        return 0
    }

    private fun parseVersionParts(raw: String): List<Int> {
        val cleaned = raw.trim().removePrefix("v").removePrefix("V")
            .substringBefore("-")
            .substringBefore("+")
        if (cleaned.isBlank()) return listOf(0)
        return cleaned.split(".").map { it.filter(Char::isDigit).toIntOrNull() ?: 0 }
    }

    fun isUpdateNewer(
        remote: AppUpdateInfo,
        currentVersionCode: Int,
        currentVersionName: String
    ): Boolean {
        if (!isSafeApkDownloadUrl(remote.apkUrl)) return false
        if (remote.versionCode > 0 && remote.versionCode > currentVersionCode) {
            return true
        }
        return compareVersionNames(remote.versionName, currentVersionName) > 0
    }

    fun parseLatestVersionJson(jsonText: String): AppUpdateInfo? {
        return runCatching {
            val map = mapAdapter.fromJson(jsonText) ?: return@runCatching null
            val versionCode = (map["versionCode"] as? Number)?.toInt() ?: 0
            val versionName = (map["versionName"] as? String).orEmpty().trim()
            val tagName = (map["tagName"] as? String).orEmpty().trim()
                .ifBlank { if (versionName.isNotBlank()) "v$versionName" else "" }
            val apkUrl = (map["apkUrl"] as? String).orEmpty().trim()
            val releaseNotes = (map["releaseNotes"] as? String).orEmpty().trim()
                .ifBlank { "Latest improvements and bug fixes." }
            val mandatory = map["mandatory"] as? Boolean ?: false
            if (apkUrl.isBlank() || (versionCode <= 0 && versionName.isBlank()) || !isSafeApkDownloadUrl(apkUrl)) {
                return@runCatching null
            }
            AppUpdateInfo(
                versionCode = versionCode,
                versionName = versionName.ifBlank { tagName.removePrefix("v").removePrefix("V") },
                tagName = tagName.ifBlank { "v$versionName" },
                apkUrl = apkUrl,
                releaseNotes = releaseNotes,
                mandatory = mandatory
            )
        }.getOrNull()
    }

    fun parseGitHubReleaseApiJson(jsonText: String): AppUpdateInfo? {
        return runCatching {
            val map = mapAdapter.fromJson(jsonText) ?: return@runCatching null
            val tagName = (map["tag_name"] as? String).orEmpty().trim()
            if (tagName.isBlank()) return@runCatching null
            val assets = map["assets"] as? List<*> ?: emptyList<Any>()
            var apkUrl = ""
            for (item in assets) {
                val asset = item as? Map<*, *> ?: continue
                val name = asset["name"] as? String ?: ""
                val url = asset["browser_download_url"] as? String ?: ""
                if (name.endsWith(".apk", ignoreCase = true) && isSafeApkDownloadUrl(url)) {
                    apkUrl = url
                    break
                }
            }
            if (apkUrl.isBlank()) return@runCatching null
            val cleanVer = tagName.removePrefix("v").removePrefix("V")
            val body = (map["body"] as? String).orEmpty()
                .lines()
                .map { it.trim() }
                .firstOrNull {
                    it.isNotBlank() &&
                        !it.startsWith("#") &&
                        !it.startsWith("http") &&
                        !it.startsWith("- **Commit")
                }
                ?.removePrefix("-")
                ?.trim()
                ?.take(200)
                ?: "Latest updates and bug fixes for Khushi Beauty Parlour."

            AppUpdateInfo(
                versionCode = 0, // Fall back cleanly to semver comparison
                versionName = cleanVer,
                tagName = tagName,
                apkUrl = apkUrl,
                releaseNotes = body
            )
        }.getOrNull()
    }

    fun isVersionSnoozed(context: Context, tagName: String, nowMs: Long = System.currentTimeMillis()): Boolean {
        val prefs = context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
        val snoozedTag = prefs.getString(KEY_SNOOZED_TAG, null) ?: return false
        val snoozedUntil = prefs.getLong(KEY_SNOOZED_UNTIL, 0L)
        return snoozedTag == tagName && nowMs < snoozedUntil
    }

    fun markRemindLater(
        context: Context,
        tagName: String,
        snoozeHours: Long = DEFAULT_SNOOZE_HOURS
    ) {
        val prefs = context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
        val until = System.currentTimeMillis() + TimeUnit.HOURS.toMillis(snoozeHours.coerceAtLeast(1L))
        prefs.edit()
            .putString(KEY_SNOOZED_TAG, tagName)
            .putLong(KEY_SNOOZED_UNTIL, until)
            .apply()
    }

    fun clearSnooze(context: Context) {
        val prefs = context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
        prefs.edit().remove(KEY_SNOOZED_TAG).remove(KEY_SNOOZED_UNTIL).apply()
    }

    suspend fun checkForUpdate(
        context: Context,
        currentVersionCode: Int,
        currentVersionName: String,
        configuredDownloadUrl: String = "",
        ignoreSnooze: Boolean = false
    ): AppUpdateInfo? = withContext(Dispatchers.IO) {
        val repo = extractGitHubRepoFromUrl(configuredDownloadUrl) ?: DEFAULT_GITHUB_REPO
        val manifestUrl = "https://github.com/$repo/releases/latest/download/latest-version.json"
        val apiUrl = "https://api.github.com/repos/$repo/releases/latest"

        val remote = fetchText(manifestUrl)?.let { parseLatestVersionJson(it) }
            ?: fetchText(apiUrl, acceptHeader = "application/vnd.github+json")?.let { parseGitHubReleaseApiJson(it) }
            ?: return@withContext null

        if (!isUpdateNewer(remote, currentVersionCode, currentVersionName)) {
            return@withContext null
        }
        if (!ignoreSnooze && !remote.mandatory && isVersionSnoozed(context, remote.tagName)) {
            return@withContext null
        }
        remote
    }

    private fun fetchText(url: String, acceptHeader: String? = null): String? {
        return runCatching {
            val reqBuilder = Request.Builder()
                .url(url)
                .header("User-Agent", "KhushiBeautyParlour-Android-Updater")
                .header("Cache-Control", "no-cache")
            if (!acceptHeader.isNullOrBlank()) {
                reqBuilder.header("Accept", acceptHeader)
            }
            metadataClient.newCall(reqBuilder.build()).execute().use { resp ->
                if (!resp.isSuccessful) return@runCatching null
                val body = resp.body?.string() ?: return@runCatching null
                body.takeIf { it.isNotBlank() && it.length <= 200_000 }
            }
        }.getOrNull()
    }

    suspend fun downloadApkWithProgress(
        context: Context,
        apkUrl: String,
        onProgress: (Int) -> Unit
    ): Result<File> = withContext(Dispatchers.IO) {
        if (!isSafeApkDownloadUrl(apkUrl)) {
            return@withContext Result.failure(IllegalArgumentException("Unsafe APK download URL."))
        }
        runCatching {
            val updatesDir = File(context.cacheDir, "app_updates").apply { mkdirs() }
            val tempFile = File(updatesDir, "KhushiBeautyParlour_update.apk.part")
            val finalFile = File(updatesDir, "KhushiBeautyParlour_update.apk")
            if (tempFile.exists()) tempFile.delete()

            val request = Request.Builder()
                .url(apkUrl)
                .header("User-Agent", "KhushiBeautyParlour-Android-Updater")
                .build()

            downloadClient.newCall(request).execute().use { response ->
                if (!response.isSuccessful) {
                    throw IllegalStateException("Download failed (HTTP ${response.code}).")
                }
                val body = response.body ?: throw IllegalStateException("Empty APK response.")
                val totalBytes = body.contentLength()
                var downloadedBytes = 0L
                var lastPct = -1

                body.byteStream().use { input ->
                    FileOutputStream(tempFile).use { output ->
                        val buffer = ByteArray(16 * 1024)
                        while (true) {
                            val read = input.read(buffer)
                            if (read == -1) break
                            output.write(buffer, 0, read)
                            downloadedBytes += read
                            if (totalBytes > 0L) {
                                val pct = ((downloadedBytes * 100L) / totalBytes).toInt().coerceIn(0, 100)
                                if (pct != lastPct) {
                                    lastPct = pct
                                    onProgress(pct)
                                }
                            }
                        }
                        output.flush()
                    }
                }
            }

            if (tempFile.length() < 100_000L) {
                tempFile.delete()
                throw IllegalStateException("Downloaded APK file is incomplete.")
            }
            if (finalFile.exists()) finalFile.delete()
            if (!tempFile.renameTo(finalFile)) {
                tempFile.copyTo(finalFile, overwrite = true)
                tempFile.delete()
            }
            onProgress(100)
            finalFile
        }
    }

    fun canRequestPackageInstalls(context: Context): Boolean {
        return if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            context.packageManager.canRequestPackageInstalls()
        } else {
            true
        }
    }

    fun createInstallUnknownAppsIntent(context: Context): Intent {
        return if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            Intent(
                Settings.ACTION_MANAGE_UNKNOWN_APP_SOURCES,
                Uri.parse("package:${context.packageName}")
            ).apply {
                addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
            }
        } else {
            Intent(Settings.ACTION_SECURITY_SETTINGS).apply {
                addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
            }
        }
    }

    fun launchApkInstaller(context: Context, apkFile: File): Result<Unit> {
        return runCatching {
            val contentUri = FileProvider.getUriForFile(
                context,
                "${context.packageName}.fileprovider",
                apkFile
            )
            val intent = Intent(Intent.ACTION_VIEW).apply {
                setDataAndType(contentUri, "application/vnd.android.package-archive")
                addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
                addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
            }
            context.startActivity(intent)
        }
    }
}
