package com.onyxdpi.app.service

import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import com.onyxdpi.app.MainActivity

/**
 * Handles Start / Stop button presses directly from the notification shade.
 */
class NotificationActionReceiver : BroadcastReceiver() {

    override fun onReceive(context: Context, intent: Intent?) {
        when (intent?.action) {
            ACTION_START_FROM_NOTIFICATION -> {
                if (TunnelController.hasVpnConsent(context)) {
                    TunnelController.startTunnel(context, showNotification = true)
                } else {
                    val launch = Intent(context, MainActivity::class.java).apply {
                        flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP
                        putExtra(MainActivity.EXTRA_AUTO_START, true)
                    }
                    context.startActivity(launch)
                }
            }
            ACTION_STOP_FROM_NOTIFICATION -> {
                TunnelController.stopTunnel(context)
            }
        }
    }

    companion object {
        const val ACTION_START_FROM_NOTIFICATION = "com.onyxdpi.app.action.NOTIFICATION_START"
        const val ACTION_STOP_FROM_NOTIFICATION = "com.onyxdpi.app.action.NOTIFICATION_STOP"
    }
}
