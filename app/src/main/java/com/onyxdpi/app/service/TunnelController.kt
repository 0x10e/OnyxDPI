package com.onyxdpi.app.service

import android.content.ComponentName
import android.content.Context
import android.content.Intent
import android.net.VpnService
import android.os.Build
import android.service.quicksettings.TileService
import androidx.core.content.ContextCompat
import com.onyxdpi.app.model.TunnelState
import com.onyxdpi.app.model.TunnelStatus
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow

/**
 * Process-wide reactive controller shared across UI, VpnService, Notification actions,
 * and the Quick Settings Tile.
 */
object TunnelController {

    private val _state = MutableStateFlow(TunnelState())
    val state: StateFlow<TunnelState> = _state.asStateFlow()

    private val _uiVisible = MutableStateFlow(false)
    val uiVisibleFlow: StateFlow<Boolean> = _uiVisible.asStateFlow()

    val isUiVisible: Boolean
        get() = _uiVisible.value

    fun setUiVisible(visible: Boolean) {
        _uiVisible.value = visible
    }

    internal fun updateState(transform: (TunnelState) -> TunnelState) {
        _state.value = transform(_state.value)
    }

    internal fun setState(newState: TunnelState) {
        _state.value = newState
    }

    fun hasVpnConsent(context: Context): Boolean {
        return VpnService.prepare(context) == null
    }

    fun startTunnel(context: Context, showNotification: Boolean) {
        val intent = Intent(context, OnyxTunnelService::class.java).apply {
            action = OnyxTunnelService.ACTION_START
            putExtra(OnyxTunnelService.EXTRA_SHOW_NOTIFICATION, showNotification)
        }
        dispatchServiceIntent(context, intent, preferForeground = showNotification)
    }

    fun stopTunnel(context: Context) {
        val intent = Intent(context, OnyxTunnelService::class.java).apply {
            action = OnyxTunnelService.ACTION_STOP
        }
        try {
            context.startService(intent)
        } catch (_: Exception) {
            // Service may not be running; ensure state & notification are synced cleanly
            _state.value = TunnelState(status = TunnelStatus.DISCONNECTED)
            requestTileRefresh(context)
        }
    }

    fun restartTunnel(context: Context, showNotification: Boolean) {
        val intent = Intent(context, OnyxTunnelService::class.java).apply {
            action = OnyxTunnelService.ACTION_RESTART
            putExtra(OnyxTunnelService.EXTRA_SHOW_NOTIFICATION, showNotification)
        }
        dispatchServiceIntent(context, intent, preferForeground = showNotification)
    }

    fun syncNotificationPreference(context: Context, showNotification: Boolean) {
        val currentStatus = _state.value.status
        if (currentStatus == TunnelStatus.CONNECTED || currentStatus == TunnelStatus.CONNECTING) {
            val intent = Intent(context, OnyxTunnelService::class.java).apply {
                action = OnyxTunnelService.ACTION_UPDATE_NOTIFICATION
                putExtra(OnyxTunnelService.EXTRA_SHOW_NOTIFICATION, showNotification)
            }
            try {
                context.startService(intent)
            } catch (_: Exception) {
            }
        } else {
            if (showNotification) {
                OnyxNotificationManager.showStandbyNotification(context)
            } else {
                OnyxNotificationManager.cancelAll(context)
            }
        }
    }

    fun requestTileRefresh(context: Context) {
        try {
            TileService.requestListeningState(
                context,
                ComponentName(context, OnyxQuickTileService::class.java)
            )
        } catch (_: Exception) {
        }
    }

    private fun dispatchServiceIntent(
        context: Context,
        intent: Intent,
        preferForeground: Boolean,
    ) {
        if (preferForeground && Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            intent.putExtra(OnyxTunnelService.EXTRA_STARTED_AS_FOREGROUND, true)
            try {
                ContextCompat.startForegroundService(context, intent)
                return
            } catch (_: Exception) {
                intent.putExtra(OnyxTunnelService.EXTRA_STARTED_AS_FOREGROUND, false)
            }
        }
        try {
            intent.putExtra(OnyxTunnelService.EXTRA_STARTED_AS_FOREGROUND, false)
            context.startService(intent)
        } catch (_: Exception) {
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
                intent.putExtra(OnyxTunnelService.EXTRA_STARTED_AS_FOREGROUND, true)
                try {
                    ContextCompat.startForegroundService(context, intent)
                } catch (_: Exception) {
                }
            }
        }
    }
}
