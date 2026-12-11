package com.onyxdpi.app.service

import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import com.onyxdpi.app.data.SettingsRepository
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch

/**
 * Optionally restarts OnyxDPI automatically after a phone reboot (if VPN consent
 * was previously granted and user enabled auto-start in Settings).
 */
class BootReceiver : BroadcastReceiver() {

    override fun onReceive(context: Context, intent: Intent?) {
        val action = intent?.action ?: return
        if (action != Intent.ACTION_BOOT_COMPLETED &&
            action != Intent.ACTION_LOCKED_BOOT_COMPLETED &&
            action != "android.intent.action.QUICKBOOT_POWERON"
        ) {
            return
        }

        val pendingResult = goAsync()
        CoroutineScope(Dispatchers.IO).launch {
            try {
                val settings = SettingsRepository(context.applicationContext).getSnapshot()
                if (settings.autoStartOnBoot && TunnelController.hasVpnConsent(context.applicationContext)) {
                    TunnelController.startTunnel(
                        context = context.applicationContext,
                        showNotification = settings.showNotification
                    )
                } else if (settings.showNotification) {
                    OnyxNotificationManager.showStandbyNotification(context.applicationContext)
                }
            } finally {
                pendingResult.finish()
            }
        }
    }
}
