package com.onyxdpi.app.update

import android.app.Activity
import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import android.content.pm.PackageInstaller
import android.net.Uri
import android.os.Build
import android.provider.Settings
import androidx.core.content.FileProvider
import androidx.core.content.pm.PackageInfoCompat
import com.onyxdpi.app.BuildConfig
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import kotlinx.coroutines.withTimeoutOrNull
import kotlinx.coroutines.flow.filterNotNull
import kotlinx.coroutines.flow.first
import org.json.JSONArray
import org.json.JSONObject
import java.io.File
import java.io.FileInputStream
import java.io.FileOutputStream
import java.net.HttpURLConnection
import java.net.URL

data class GitHubReleaseInfo(
    val tagName: String,
    val title: String,
    val body: String,
    val htmlUrl: String,
    val publishedAt: String,
    val apkDownloadUrl: String?,
    val apkFileName: String?,
    val apkSizeBytes: Long,
    val isPreRelease: Boolean,
)

sealed class UpdateCheckResult {
    data object Idle : UpdateCheckResult()
    data object Checking : UpdateCheckResult()
    data class UpdateAvailable(
        val latest: GitHubReleaseInfo,
        val allReleases: List<GitHubReleaseInfo>,
    ) : UpdateCheckResult()

    data class UpToDate(
        val latest: GitHubReleaseInfo?,
        val allReleases: List<GitHubReleaseInfo>,
    ) : UpdateCheckResult()

    data class Error(val message: String) : UpdateCheckResult()
}

sealed class ApkDownloadState {
    data object Idle : ApkDownloadState()
    data object WaitingPermission : ApkDownloadState()
    data class Downloading(val progress: Float, val downloadedBytes: Long, val totalBytes: Long) : ApkDownloadState()
    data object Installing : ApkDownloadState()
    data class ReadyToInstall(val apkFile: File, val confirmIntent: Intent? = null) : ApkDownloadState()
    data class Failed(val message: String) : ApkDownloadState()
}

/**
 * Checks GitHub Releases for OnyxDPI (with zero-rate-limit web fallback for CGNAT networks)
 * and performs rootless in-app self-updates via PackageInstaller.Session + automatic
 * private-cache FileProvider fallback on OEM ROMs (Xiaomi HyperOS/MIUI, Samsung OneUI).
 */
object GitHubUpdateChecker {

    const val REPO_OWNER = "OxelDev"
    const val REPO_NAME = "OnyxDPI"
    const val RELEASES_PAGE_URL = "https://github.com/$REPO_OWNER/$REPO_NAME/releases"
    // GitHub's number of the repository. It stays the same when the owner is renamed, and nobody else can get it.
    private const val RELEASES_API_URL = "https://api.github.com/repositories/1492172065/releases?per_page=8"
    private const val LATEST_WEB_JSON_URL = "https://github.com/$REPO_OWNER/$REPO_NAME/releases/latest"

    suspend fun checkForUpdates(
        currentVersion: String = BuildConfig.VERSION_NAME,
    ): UpdateCheckResult = withContext(Dispatchers.IO) {
        try {
            val apiJson = fetchUrlText(RELEASES_API_URL, acceptHeader = "application/vnd.github+json")
            val releases = if (!apiJson.isNullOrBlank()) {
                parseReleasesJson(apiJson)
            } else {
                // Zero-rate-limit fallback for Turkish CGNAT / mobile IPs when api.github.com returns 403
                val latestWeb = fetchLatestReleaseWebFallback()
                if (latestWeb != null) listOf(latestWeb) else emptyList()
            }

            if (releases.isEmpty()) {
                return@withContext UpdateCheckResult.Error("GitHub'a ulaşılamadı. İnternet bağlantını kontrol et.")
            }

            val stableLatest = releases.firstOrNull { !it.isPreRelease } ?: releases.first()
            if (SemVerComparator.isNewer(stableLatest.tagName, currentVersion)) {
                UpdateCheckResult.UpdateAvailable(
                    latest = stableLatest,
                    allReleases = releases
                )
            } else {
                UpdateCheckResult.UpToDate(
                    latest = stableLatest,
                    allReleases = releases
                )
            }
        } catch (e: Exception) {
            UpdateCheckResult.Error("Güncelleme kontrolü başarısız: ${e.message ?: "Bilinmeyen hata"}")
        }
    }

    internal fun parseLatestWebJson(jsonStr: String): GitHubReleaseInfo? {
        val tag = Regex("\"tag_name\"\\s*:\\s*\"([^\"]+)\"")
            .find(jsonStr)
            ?.groupValues
            ?.getOrNull(1)
            ?.trim()
            .orEmpty()
            .ifEmpty {
                try {
                    JSONObject(jsonStr).optString("tag_name").trim()
                } catch (_: Exception) {
                    ""
                }
            }
        if (tag.isEmpty()) return null
        val apkName = "OnyxDPI-$tag-universal.apk"
        return GitHubReleaseInfo(
            tagName = tag,
            title = "OnyxDPI $tag",
            body = "",
            htmlUrl = "https://github.com/$REPO_OWNER/$REPO_NAME/releases/tag/$tag",
            publishedAt = "",
            apkDownloadUrl = "https://github.com/$REPO_OWNER/$REPO_NAME/releases/download/$tag/$apkName",
            apkFileName = apkName,
            apkSizeBytes = 0L,
            isPreRelease = false
        )
    }

    private fun fetchLatestReleaseWebFallback(): GitHubReleaseInfo? {
        val text = fetchUrlText(LATEST_WEB_JSON_URL, acceptHeader = "application/json") ?: return null
        return parseLatestWebJson(text)
    }

    internal fun parseReleasesJson(jsonStr: String): List<GitHubReleaseInfo> {
        val arr = JSONArray(jsonStr)
        val result = ArrayList<GitHubReleaseInfo>(arr.length())
        for (i in 0 until arr.length()) {
            val obj = arr.optJSONObject(i) ?: continue
            if (obj.optBoolean("draft", false)) continue
            val tag = obj.optString("tag_name").trim()
            if (tag.isEmpty()) continue
            val title = obj.optString("name").trim().ifEmpty { tag }
            val body = obj.optString("body").trim()
            val htmlUrl = obj.optString("html_url").ifBlank { RELEASES_PAGE_URL }
            val publishedAt = obj.optString("published_at").take(10)
            val isPre = obj.optBoolean("prerelease", false)

            val assets = obj.optJSONArray("assets")
            val apkAsset = pickBestApkAsset(assets)

            result.add(
                GitHubReleaseInfo(
                    tagName = tag,
                    title = title,
                    body = body,
                    htmlUrl = htmlUrl,
                    publishedAt = publishedAt,
                    apkDownloadUrl = apkAsset?.optString("browser_download_url")?.ifBlank { null },
                    apkFileName = apkAsset?.optString("name")?.ifBlank { null },
                    apkSizeBytes = apkAsset?.optLong("size", 0L) ?: 0L,
                    isPreRelease = isPre
                )
            )
        }
        return result
    }

    private fun pickBestApkAsset(assets: JSONArray?): JSONObject? {
        if (assets == null || assets.length() == 0) return null
        val apkList = mutableListOf<JSONObject>()
        for (i in 0 until assets.length()) {
            val asset = assets.optJSONObject(i) ?: continue
            val name = asset.optString("name").lowercase()
            if (name.endsWith(".apk")) {
                apkList.add(asset)
            }
        }
        if (apkList.isEmpty()) return null

        apkList.firstOrNull { it.optString("name").lowercase().contains("universal") }?.let { return it }
        val primaryAbi = Build.SUPPORTED_ABIS.firstOrNull()?.lowercase()
        if (!primaryAbi.isNullOrBlank()) {
            apkList.firstOrNull { it.optString("name").lowercase().contains(primaryAbi) }?.let { return it }
        }
        return apkList.first()
    }

    /**
     * Rootless in-app self-update:
     * 1. Downloads the update once into private app cache (never opens Chrome or Downloads).
     * 2. Commits into Android PackageInstaller.Session (with USER_ACTION_NOT_REQUIRED on Android 12+).
     * 3. Waits up to 4s for SelfUpdateReceiver callback; launches confirmIntent from foreground Activity
     *    or falls back instantly to native FileProvider install sheet on OEM ROMs (MIUI/HyperOS/OneUI)
     *    without downloading a second time.
     */
    suspend fun selfUpdateInApp(
        activity: Activity,
        release: GitHubReleaseInfo,
        onProgress: (ApkDownloadState) -> Unit,
    ): Boolean = withContext(Dispatchers.IO) {
        val urlStr = release.apkDownloadUrl
        if (urlStr.isNullOrBlank()) {
            onProgress(ApkDownloadState.Failed("Bu sürüm için paket bulunamadı."))
            return@withContext false
        }

        if (!canRequestPackageInstalls(activity)) {
            withContext(Dispatchers.Main) {
                openInstallPermissionSettings(activity)
            }
            onProgress(ApkDownloadState.WaitingPermission)
            return@withContext false
        }

        // Step 1: Single download into private cacheDir/updates (zero external storage / browser)
        val cachedApk = downloadToPrivateCache(activity, release, onProgress) ?: return@withContext false

        if (!isOnyxUpdate(activity, cachedApk)) {
            cachedApk.delete()
            onProgress(ApkDownloadState.Failed("Güncelleme paketi doğrulanamadı."))
            return@withContext false
        }

        // Step 2: Try rootless PackageInstaller.Session
        SelfUpdateReceiver.clearOutcome()
        onProgress(ApkDownloadState.Installing)

        val sessionCommitted = commitPackageInstallerSession(activity, cachedApk)
        if (sessionCommitted) {
            val outcome = withTimeoutOrNull(4500L) {
                SelfUpdateReceiver.outcome.filterNotNull().first()
            }
            when (outcome) {
                is SelfUpdateOutcome.PendingConfirmation -> {
                    SelfUpdateReceiver.clearOutcome()
                    onProgress(ApkDownloadState.ReadyToInstall(cachedApk, outcome.confirmIntent))
                    val launched = withContext(Dispatchers.Main) {
                        launchConfirmIntentFromActivity(activity, outcome.confirmIntent)
                    }
                    if (launched) return@withContext true
                }

                is SelfUpdateOutcome.Succeeded -> {
                    SelfUpdateReceiver.clearOutcome()
                    onProgress(ApkDownloadState.Idle)
                    return@withContext true
                }

                is SelfUpdateOutcome.Cancelled -> {
                    SelfUpdateReceiver.clearOutcome()
                    onProgress(ApkDownloadState.Idle)
                    return@withContext false
                }

                is SelfUpdateOutcome.Failed, null -> {
                    // OEM ROM (Xiaomi MIUI/HyperOS or Samsung) swallowed or rejected session:
                    // fall through cleanly to native FileProvider update sheet using the ALREADY-cached file!
                    SelfUpdateReceiver.clearOutcome()
                }
            }
        }

        // Step 3: Guaranteed rootless fallback via private FileProvider from foreground Activity
        onProgress(ApkDownloadState.ReadyToInstall(cachedApk))
        val opened = withContext(Dispatchers.Main) {
            launchApkInstaller(activity, cachedApk)
        }
        if (!opened) {
            onProgress(ApkDownloadState.Failed("Sistem güncelleme penceresi açılamadı. Tekrar dene."))
        }
        opened
    }

    /**
     * Rejects corrupt files, other packages and downgrades. The signing key needs no check here:
     * Android refuses an update of the same package signed with a different key.
     */
    private fun isOnyxUpdate(context: Context, apkFile: File): Boolean {
        val info = context.packageManager.getPackageArchiveInfo(apkFile.absolutePath, 0) ?: return false
        return info.packageName == context.packageName &&
            PackageInfoCompat.getLongVersionCode(info) >= BuildConfig.VERSION_CODE
    }

    private fun commitPackageInstallerSession(context: Context, apkFile: File): Boolean {
        var session: PackageInstaller.Session? = null
        return try {
            val installer = context.packageManager.packageInstaller
            val fileSize = apkFile.length()
            val params = PackageInstaller.SessionParams(PackageInstaller.SessionParams.MODE_FULL_INSTALL).apply {
                setAppPackageName(context.packageName)
                if (fileSize > 0L) setSize(fileSize)
                if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
                    setRequireUserAction(PackageInstaller.SessionParams.USER_ACTION_NOT_REQUIRED)
                }
            }
            val sessionId = installer.createSession(params)
            session = installer.openSession(sessionId)

            FileInputStream(apkFile).use { input ->
                session.openWrite("onyxdpi_update.apk", 0, fileSize).use { out ->
                    val buffer = ByteArray(32 * 1024)
                    var read = input.read(buffer)
                    while (read != -1) {
                        out.write(buffer, 0, read)
                        read = input.read(buffer)
                    }
                    session.fsync(out)
                }
            }

            val callbackIntent = Intent(context, SelfUpdateReceiver::class.java).apply {
                action = SelfUpdateReceiver.ACTION_INSTALL_COMMIT
            }
            val pendingFlags = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
                PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_MUTABLE
            } else {
                PendingIntent.FLAG_UPDATE_CURRENT
            }
            val pending = PendingIntent.getBroadcast(context, sessionId, callbackIntent, pendingFlags)
            session.commit(pending.intentSender)
            session.close()
            session = null
            true
        } catch (_: Exception) {
            try {
                session?.abandon()
                session?.close()
            } catch (_: Exception) {
            }
            false
        }
    }

    private fun downloadToPrivateCache(
        context: Context,
        release: GitHubReleaseInfo,
        onProgress: (ApkDownloadState) -> Unit,
    ): File? {
        val urlStr = release.apkDownloadUrl ?: return null
        val updatesDir = File(context.cacheDir, "updates").apply { mkdirs() }
        cleanCachedUpdates(context)

        val safeFileName = (release.apkFileName ?: "OnyxDPI-${release.tagName}.apk")
            .replace(Regex("[^a-zA-Z0-9._-]"), "_")
        val targetFile = File(updatesDir, safeFileName)
        val tempFile = File(updatesDir, "$safeFileName.part")

        var conn: HttpURLConnection? = null
        return try {
            onProgress(ApkDownloadState.Downloading(0f, 0L, release.apkSizeBytes))
            conn = openFollowingRedirects(urlStr, acceptHeader = "application/octet-stream, */*")
            val status = conn.responseCode
            if (status !in 200..299) {
                onProgress(ApkDownloadState.Failed("Güncelleme sunucusu hatası (HTTP $status)"))
                return null
            }

            val totalBytes = conn.contentLengthLong.takeIf { it > 0L } ?: release.apkSizeBytes
            var downloaded = 0L
            var lastEmitMs = 0L

            conn.inputStream.use { input ->
                FileOutputStream(tempFile).use { output ->
                    val buffer = ByteArray(16 * 1024)
                    var read = input.read(buffer)
                    while (read != -1) {
                        output.write(buffer, 0, read)
                        downloaded += read
                        val now = System.currentTimeMillis()
                        if (now - lastEmitMs >= 100L) {
                            val pct = if (totalBytes > 0L) {
                                (downloaded.toFloat() / totalBytes.toFloat()).coerceIn(0f, 1f)
                            } else {
                                0f
                            }
                            onProgress(ApkDownloadState.Downloading(pct, downloaded, totalBytes))
                            lastEmitMs = now
                        }
                        read = input.read(buffer)
                    }
                    output.flush()
                }
            }

            if (downloaded < 100_000L) {
                tempFile.delete()
                onProgress(ApkDownloadState.Failed("Güncelleme paketi eksik veya bozuk geldi."))
                return null
            }

            if (targetFile.exists()) targetFile.delete()
            if (!tempFile.renameTo(targetFile)) {
                tempFile.copyTo(targetFile, overwrite = true)
                tempFile.delete()
            }

            onProgress(ApkDownloadState.Downloading(1f, downloaded, totalBytes.coerceAtLeast(downloaded)))
            targetFile
        } catch (e: Exception) {
            tempFile.delete()
            onProgress(ApkDownloadState.Failed("Bağlantı hatası: ${e.message ?: "İnternet bağlantını kontrol et"}"))
            null
        } finally {
            conn?.disconnect()
        }
    }

    fun cleanCachedUpdates(context: Context) {
        val updatesDir = File(context.cacheDir, "updates")
        if (!updatesDir.exists()) return
        updatesDir.listFiles()?.forEach { old ->
            try {
                old.delete()
            } catch (_: Exception) {
            }
        }
    }

    fun canRequestPackageInstalls(context: Context): Boolean {
        return if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            context.packageManager.canRequestPackageInstalls()
        } else {
            true
        }
    }

    fun openInstallPermissionSettings(context: Context) {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            val intent = Intent(
                Settings.ACTION_MANAGE_UNKNOWN_APP_SOURCES,
                Uri.parse("package:${context.packageName}")
            ).apply {
                if (context !is Activity) addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
            }
            try {
                context.startActivity(intent)
            } catch (_: Exception) {
            }
        }
    }

    fun launchConfirmIntentFromActivity(activity: Activity, confirmIntent: Intent): Boolean {
        return try {
            activity.startActivity(confirmIntent)
            true
        } catch (_: Exception) {
            try {
                confirmIntent.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
                activity.startActivity(confirmIntent)
                true
            } catch (_: Exception) {
                false
            }
        }
    }

    fun launchApkInstaller(context: Context, apkFile: File): Boolean {
        if (!apkFile.exists()) return false
        if (!canRequestPackageInstalls(context)) {
            openInstallPermissionSettings(context)
            return false
        }
        return try {
            val uri = FileProvider.getUriForFile(
                context,
                "${context.packageName}.fileprovider",
                apkFile
            )
            val intent = Intent(Intent.ACTION_VIEW).apply {
                setDataAndType(uri, "application/vnd.android.package-archive")
                addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
                if (context !is Activity) addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
            }
            context.startActivity(intent)
            true
        } catch (_: Exception) {
            false
        }
    }

    fun openReleasesInBrowser(context: Context, url: String = RELEASES_PAGE_URL) {
        try {
            val intent = Intent(Intent.ACTION_VIEW, Uri.parse(url)).apply {
                if (context !is Activity) addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
            }
            context.startActivity(intent)
        } catch (_: Exception) {
        }
    }

    private fun fetchUrlText(urlStr: String, acceptHeader: String): String? {
        var conn: HttpURLConnection? = null
        return try {
            conn = openFollowingRedirects(urlStr, acceptHeader = acceptHeader)
            if (conn.responseCode in 200..299) {
                conn.inputStream.bufferedReader(Charsets.UTF_8).use { it.readText() }
            } else {
                null
            }
        } catch (_: Exception) {
            null
        } finally {
            conn?.disconnect()
        }
    }

    private fun openFollowingRedirects(
        initialUrl: String,
        acceptHeader: String,
    ): HttpURLConnection {
        var currentUrl = initialUrl
        repeat(6) {
            val conn = (URL(currentUrl).openConnection() as HttpURLConnection).apply {
                instanceFollowRedirects = false
                connectTimeout = 12000
                readTimeout = 30000
                setRequestProperty("Accept", acceptHeader)
                setRequestProperty("User-Agent", "OnyxDPI/${BuildConfig.VERSION_NAME}")
            }
            val code = conn.responseCode
            if (code in 300..399) {
                val location = conn.getHeaderField("Location")
                conn.disconnect()
                if (location.isNullOrBlank()) return conn
                currentUrl = URL(URL(currentUrl), location).toString()
            } else {
                return conn
            }
        }
        return (URL(currentUrl).openConnection() as HttpURLConnection)
    }
}
