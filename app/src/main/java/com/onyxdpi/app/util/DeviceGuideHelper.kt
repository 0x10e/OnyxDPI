package com.onyxdpi.app.util

import android.annotation.SuppressLint
import android.content.ComponentName
import android.content.Context
import android.content.Intent
import android.net.Uri
import android.os.Build
import android.os.PowerManager
import android.provider.Settings

enum class DeviceBrand {
    SAMSUNG,
    XIAOMI,
    OTHER
}

object DeviceGuideHelper {

    const val ADB_HIDE_VPN_ICON_CMD = "adb shell settings put secure icon_blacklist vpn"
    const val ADB_RESTORE_VPN_ICON_CMD = "adb shell settings delete secure icon_blacklist"

    fun detectBrand(): DeviceBrand {
        val m = Build.MANUFACTURER.orEmpty().lowercase()
        val b = Build.BRAND.orEmpty().lowercase()
        return when {
            m.contains("samsung") || b.contains("samsung") -> DeviceBrand.SAMSUNG
            m.contains("xiaomi") || m.contains("redmi") || m.contains("poco") ||
                b.contains("xiaomi") || b.contains("redmi") || b.contains("poco") -> DeviceBrand.XIAOMI
            else -> DeviceBrand.OTHER
        }
    }

    fun isIgnoringBatteryOptimizations(context: Context): Boolean {
        val pm = context.getSystemService(PowerManager::class.java) ?: return true
        return pm.isIgnoringBatteryOptimizations(context.packageName)
    }

    fun openIgnoreBatteryOptimizations(context: Context) {
        // Open standard Android App Details / Battery settings without declaring restricted REQUEST_IGNORE_BATTERY_OPTIMIZATIONS
        val appDetails = Intent(Settings.ACTION_APPLICATION_DETAILS_SETTINGS).apply {
            data = Uri.parse("package:${context.packageName}")
            addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        }
        if (tryStartActivity(context, appDetails)) return

        val batteryList = Intent(Settings.ACTION_IGNORE_BATTERY_OPTIMIZATION_SETTINGS).apply {
            addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        }
        tryStartActivity(context, batteryList)
    }

    fun openXiaomiAutoStart(context: Context) {
        val candidates = listOf(
            ComponentName(
                "com.miui.securitycenter",
                "com.miui.permcenter.autostart.AutoStartManagementActivity"
            ),
            ComponentName(
                "com.miui.securitycenter",
                "com.miui.powercenter.PowerSettings"
            ),
            ComponentName(
                "com.miui.powerkeeper",
                "com.miui.powerkeeper.ui.HiddenAppsConfigActivity"
            )
        )
        for (component in candidates) {
            val intent = Intent().apply {
                this.component = component
                putExtra("package_name", context.packageName)
                putExtra("package_label", "OnyxDPI")
                addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
            }
            if (tryStartActivity(context, intent)) return
        }
        openAppDetailsSettings(context)
    }

    fun openSamsungBatterySettings(context: Context) {
        val candidates = listOf(
            ComponentName(
                "com.samsung.android.lool",
                "com.samsung.android.sm.battery.ui.BatteryActivity"
            ),
            ComponentName(
                "com.samsung.android.lool",
                "com.samsung.android.sm.ui.battery.BatteryActivity"
            )
        )
        for (component in candidates) {
            val intent = Intent().apply {
                this.component = component
                addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
            }
            if (tryStartActivity(context, intent)) return
        }
        openAppDetailsSettings(context)
    }

    fun openGoodLockOrStore(context: Context) {
        val pm = context.packageManager
        val goodLockLaunch = pm.getLaunchIntentForPackage("com.samsung.android.goodlock")
        if (goodLockLaunch != null) {
            goodLockLaunch.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
            if (tryStartActivity(context, goodLockLaunch)) return
        }
        val galaxyStore = Intent(
            Intent.ACTION_VIEW,
            Uri.parse("samsungapps://ProductDetail/com.samsung.android.goodlock")
        ).apply {
            addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        }
        if (tryStartActivity(context, galaxyStore)) return

        val playStore = Intent(
            Intent.ACTION_VIEW,
            Uri.parse("https://galaxystore.samsung.com/detail/com.samsung.android.goodlock")
        ).apply {
            addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        }
        tryStartActivity(context, playStore)
    }

    fun openAppDetailsSettings(context: Context) {
        val intent = Intent(Settings.ACTION_APPLICATION_DETAILS_SETTINGS).apply {
            data = Uri.parse("package:${context.packageName}")
            addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        }
        tryStartActivity(context, intent)
    }

    fun openNotificationSettings(context: Context) {
        val intent = Intent(Settings.ACTION_APP_NOTIFICATION_SETTINGS).apply {
            putExtra(Settings.EXTRA_APP_PACKAGE, context.packageName)
            addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        }
        if (!tryStartActivity(context, intent)) {
            openAppDetailsSettings(context)
        }
    }

    private fun tryStartActivity(context: Context, intent: Intent): Boolean {
        return try {
            context.startActivity(intent)
            true
        } catch (_: Exception) {
            false
        }
    }
}
