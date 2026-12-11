package com.onyxdpi.app

import android.app.Application
import com.onyxdpi.app.service.OnyxNotificationManager

class OnyxDpiApplication : Application() {
    override fun onCreate() {
        super.onCreate()
        OnyxNotificationManager.ensureChannel(this)
    }
}
