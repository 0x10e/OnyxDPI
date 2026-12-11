package com.onyxdpi.app.util

import android.content.Context
import android.content.pm.ApplicationInfo
import android.content.pm.PackageManager
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

data class InstalledAppItem(
    val packageName: String,
    val label: String,
    val isSystemApp: Boolean,
)

object InstalledAppsProvider {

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
}
