package com.onyxdpi.app

import android.app.Application
import com.onyxdpi.app.service.OnyxNotificationManager
import com.onyxdpi.app.util.InstalledAppsProvider

class OnyxDpiApplication : Application() {
    override fun onCreate() {
        super.onCreate()
        OnyxNotificationManager.ensureChannel(this)
    }

    override fun onTrimMemory(level: Int) {
        super.onTrimMemory(level)
        if (level >= TRIM_MEMORY_UI_HIDDEN) {
            InstalledAppsProvider.clearIconCache()
        }
    }
}
