package com.onyxdpi.app.util

import android.content.Context
import android.content.pm.ApplicationInfo
import android.content.pm.PackageManager
import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.drawable.Drawable
import android.util.LruCache
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.asImageBitmap
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

data class InstalledAppItem(
    val packageName: String,
    val label: String,
    val isSystemApp: Boolean,
)

object InstalledAppsProvider {

    private const val ICON_SIZE_PX = 64
    private const val MAX_CACHED_ICONS = 80
    private val iconCache = object : LruCache<String, ImageBitmap>(MAX_CACHED_ICONS) {}

    val DISCORD_AND_BROWSER_PACKAGES = setOf(
        "com.discord",
        "com.discord.canary",
        "com.discord.ptb",
        "com.aliucord",
        "com.android.chrome",
        "com.chrome.beta",
        "org.mozilla.firefox",
        "com.brave.browser",
        "com.opera.browser",
        "com.opera.gx",
        "com.sec.android.app.sbrowser",
        "com.mi.globalbrowser",
        "com.microsoft.emmx"
    )

    fun clearIconCache() {
        synchronized(iconCache) {
            iconCache.evictAll()
        }
    }

    suspend fun loadInstalledApps(context: Context): List<InstalledAppItem> = withContext(Dispatchers.IO) {
        val pm = context.packageManager
        val selfPkg = context.packageName
        val apps = pm.getInstalledApplications(PackageManager.GET_META_DATA)
        apps.asSequence()
            .filter { it.packageName != selfPkg }
            .filter { pm.getLaunchIntentForPackage(it.packageName) != null }
            .map { info ->
                val label = info.loadLabel(pm)?.toString()?.trim().takeUnless { it.isNullOrBlank() }
                    ?: info.packageName
                val isSystem = (info.flags and ApplicationInfo.FLAG_SYSTEM) != 0
                InstalledAppItem(
                    packageName = info.packageName,
                    label = label,
                    isSystemApp = isSystem
                )
            }
            .sortedWith(
                compareByDescending<InstalledAppItem> { it.packageName.startsWith("com.discord") }
                    .thenBy { it.label.lowercase() }
            )
            .toList()
    }

    suspend fun loadAppIcon(context: Context, packageName: String): ImageBitmap? {
        synchronized(iconCache) {
            iconCache.get(packageName)
        }?.let { return it }

        return withContext(Dispatchers.IO) {
            try {
                val drawable = context.packageManager.getApplicationIcon(packageName)
                val bitmap = drawableToBitmap(drawable, ICON_SIZE_PX)
                val imageBitmap = bitmap.asImageBitmap()
                synchronized(iconCache) {
                    iconCache.put(packageName, imageBitmap)
                }
                imageBitmap
            } catch (_: Exception) {
                null
            }
        }
    }

    private fun drawableToBitmap(drawable: Drawable, sizePx: Int): Bitmap {
        val bitmap = Bitmap.createBitmap(sizePx, sizePx, Bitmap.Config.ARGB_8888)
        val canvas = Canvas(bitmap)
        drawable.setBounds(0, 0, canvas.width, canvas.height)
        drawable.draw(canvas)
        return bitmap
    }
}
