package com.onyxdpi.app.update

import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import android.content.pm.PackageInstaller
import android.net.Uri
import android.os.Build
import android.provider.Settings
import androidx.core.content.FileProvider
import com.onyxdpi.app.BuildConfig
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import org.json.JSONArray
import org.json.JSONObject
import java.io.File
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
    data class ReadyToInstall(val apkFile: File) : ApkDownloadState()
    data class Failed(val message: String) : ApkDownloadState()
}

/**
 * Checks GitHub Releases for OnyxDPI, parses APK assets, downloads the update APK
 * with live progress, and triggers Android's native package installer via FileProvider.
 */
object GitHubUpdateChecker {

    const val REPO_OWNER = "0x10e"
    const val REPO_NAME = "OnyxDPI"
    const val RELEASES_PAGE_URL = "https://github.com/$REPO_OWNER/$REPO_NAME/releases"
    private const val RELEASES_API_URL = "https://api.github.com/repos/$REPO_OWNER/$REPO_NAME/releases?per_page=8"

    suspend fun checkForUpdates(
        currentVersion: String = BuildConfig.VERSION_NAME,
    ): UpdateCheckResult = withContext(Dispatchers.IO) {
        try {
            val jsonStr = fetchUrlText(RELEASES_API_URL)
                ?: return@withContext UpdateCheckResult.Error("GitHub'a ulaşılamadı. İnternet bağlantını kontrol et.")

            val releases = parseReleasesJson(jsonStr)
            if (releases.isEmpty()) {
                return@withContext UpdateCheckResult.UpToDate(null, emptyList())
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

        // Prefer universal APK, then device primary ABI, then first APK
        apkList.firstOrNull { it.optString("name").lowercase().contains("universal") }?.let { return it }
        val primaryAbi = Build.SUPPORTED_ABIS.firstOrNull()?.lowercase()
        if (!primaryAbi.isNullOrBlank()) {
            apkList.firstOrNull { it.optString("name").lowercase().contains(primaryAbi) }?.let { return it }
        }
        return apkList.first()
    }

    /**
     * Streams the latest release directly into Android's PackageInstaller.Session for seamless
     * in-place self-updating without forcing the user to download an APK in a browser.
     * Falls back to cached FileProvider install if PackageInstaller session fails on custom ROMs.
     */
    suspend fun selfUpdateInApp(
        context: Context,
        release: GitHubReleaseInfo,
        onProgress: (ApkDownloadState) -> Unit,
    ): Boolean = withContext(Dispatchers.IO) {
        val urlStr = release.apkDownloadUrl
        if (urlStr.isNullOrBlank()) {
            onProgress(ApkDownloadState.Failed("Bu sürüm için paket bulunamadı."))
            return@withContext false
        }

        if (!canRequestPackageInstalls(context)) {
            openInstallPermissionSettings(context)
            onProgress(ApkDownloadState.WaitingPermission)
            return@withContext false
        }

        SelfUpdateReceiver.clearOutcome()
        var conn: HttpURLConnection? = null
        var session: PackageInstaller.Session? = null
        var sessionOpened = false
        try {
            onProgress(ApkDownloadState.Downloading(0f, 0L, release.apkSizeBytes))
            conn = openFollowingRedirects(urlStr)
            val status = conn.responseCode
            if (status !in 200..299) {
                onProgress(ApkDownloadState.Failed("Güncelleme sunucusu hatası (HTTP $status)"))
                return@withContext false
            }

            val totalBytes = conn.contentLengthLong.takeIf { it > 0L } ?: release.apkSizeBytes
            val installer = context.packageManager.packageInstaller
            val params = PackageInstaller.SessionParams(PackageInstaller.SessionParams.MODE_FULL_INSTALL).apply {
                setAppPackageName(context.packageName)
                if (totalBytes > 0L) setSize(totalBytes)
                if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
                    setRequireUserAction(PackageInstaller.SessionParams.USER_ACTION_NOT_REQUIRED)
                }
            }
            val sessionId = installer.createSession(params)
            session = installer.openSession(sessionId)
            sessionOpened = true

            var written = 0L
            var lastEmitMs = 0L
            conn.inputStream.use { input ->
                session.openWrite("onyxdpi_update.apk", 0, if (totalBytes > 0L) totalBytes else -1L).use { out ->
                    val buffer = ByteArray(16 * 1024)
                    var read = input.read(buffer)
                    while (read != -1) {
                        out.write(buffer, 0, read)
                        written += read
                        val now = System.currentTimeMillis()
                        if (now - lastEmitMs >= 100L) {
                            val pct = if (totalBytes > 0L) {
                                (written.toFloat() / totalBytes.toFloat()).coerceIn(0f, 1f)
                            } else {
                                0f
                            }
                            onProgress(ApkDownloadState.Downloading(pct, written, totalBytes))
                            lastEmitMs = now
                        }
                        read = input.read(buffer)
                    }
                    session.fsync(out)
                }
            }

            onProgress(ApkDownloadState.Installing)

            val callbackIntent = Intent(context, SelfUpdateReceiver::class.java)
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
        } catch (e: Exception) {
            try {
                session?.abandon()
                session?.close()
            } catch (_: Exception) {
            }
            if (!sessionOpened && e is java.io.IOException) {
                onProgress(ApkDownloadState.Failed("Bağlantı hatası: ${e.message ?: "İnternet bağlantını kontrol et"}"))
                return@withContext false
            }
            // Fallback to private cache FileProvider installer on OEM ROMs that restrict PackageInstaller sessions
            val file = downloadApk(context, release, onProgress)
            if (file != null) {
                launchApkInstaller(context, file)
            } else {
                false
            }
        } finally {
            conn?.disconnect()
        }
    }

    suspend fun downloadApk(
        context: Context,
        release: GitHubReleaseInfo,
        onProgress: (ApkDownloadState) -> Unit,
    ): File? = withContext(Dispatchers.IO) {
        val urlStr = release.apkDownloadUrl
        if (urlStr.isNullOrBlank()) {
            onProgress(ApkDownloadState.Failed("Bu sürümde doğrudan indirilebilir APK bulunamadı."))
            return@withContext null
        }

        val updatesDir = File(context.cacheDir, "updates").apply { mkdirs() }
        // Clean old cached APKs
        updatesDir.listFiles()?.forEach { old ->
            try {
                old.delete()
            } catch (_: Exception) {
            }
        }

        val safeFileName = (release.apkFileName ?: "OnyxDPI-${release.tagName}.apk")
            .replace(Regex("[^a-zA-Z0-9._-]"), "_")
        val targetFile = File(updatesDir, safeFileName)
        val tempFile = File(updatesDir, "$safeFileName.part")

        var conn: HttpURLConnection? = null
        try {
            onProgress(ApkDownloadState.Downloading(0f, 0L, release.apkSizeBytes))
            conn = openFollowingRedirects(urlStr)
            val status = conn.responseCode
            if (status !in 200..299) {
                onProgress(ApkDownloadState.Failed("İndirme hatası (HTTP $status)"))
                return@withContext null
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
                        if (now - lastEmitMs >= 120L) {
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

            if (targetFile.exists()) targetFile.delete()
            if (!tempFile.renameTo(targetFile)) {
                tempFile.copyTo(targetFile, overwrite = true)
                tempFile.delete()
            }

            onProgress(ApkDownloadState.ReadyToInstall(targetFile))
            targetFile
        } catch (e: Exception) {
            tempFile.delete()
            onProgress(ApkDownloadState.Failed("İndirme başarısız: ${e.message ?: "Ağ hatası"}"))
            null
        } finally {
            conn?.disconnect()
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
                addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
            }
            try {
                context.startActivity(intent)
            } catch (_: Exception) {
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
                addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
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
                addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
            }
            context.startActivity(intent)
        } catch (_: Exception) {
        }
    }

    private fun fetchUrlText(urlStr: String): String? {
        var conn: HttpURLConnection? = null
        return try {
            conn = openFollowingRedirects(urlStr)
            if (conn.responseCode in 200..299) {
                conn.inputStream.bufferedReader(Charsets.UTF_8).use { it.readText() }
            } else {
                null
            }
        } finally {
            conn?.disconnect()
        }
    }

    private fun openFollowingRedirects(initialUrl: String): HttpURLConnection {
        var currentUrl = initialUrl
        repeat(5) {
            val conn = (URL(currentUrl).openConnection() as HttpURLConnection).apply {
                instanceFollowRedirects = true
                connectTimeout = 8000
                readTimeout = 15000
                setRequestProperty("Accept", "application/vnd.github+json")
                setRequestProperty("User-Agent", "OnyxDPI/${BuildConfig.VERSION_NAME}")
            }
            val code = conn.responseCode
            if (code in 300..399) {
                val location = conn.getHeaderField("Location")
                conn.disconnect()
                if (location.isNullOrBlank()) return conn
                currentUrl = location
            } else {
                return conn
            }
        }
        return (URL(currentUrl).openConnection() as HttpURLConnection)
    }
}
