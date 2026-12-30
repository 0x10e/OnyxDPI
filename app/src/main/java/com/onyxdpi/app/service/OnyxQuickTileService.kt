package com.onyxdpi.app.service

import android.app.PendingIntent
import android.content.Intent
import android.os.Build
import android.service.quicksettings.Tile
import android.service.quicksettings.TileService
import com.onyxdpi.app.MainActivity
import com.onyxdpi.app.data.SettingsRepository
import com.onyxdpi.app.model.TunnelStatus
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.cancel
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.launch

/**
 * Android Quick Settings Tile ("Hızlı Ayarlar") so users can toggle OnyxDPI directly
 * from the notification shade with one tap — even when notifications are turned off.
 */
class OnyxQuickTileService : TileService() {

    private val tileScope = CoroutineScope(SupervisorJob() + Dispatchers.IO)

    private var stateJob: Job? = null

    override fun onStartListening() {
        super.onStartListening()
        stateJob?.cancel()
        stateJob = tileScope.launch(Dispatchers.Main) {
            TunnelController.state
                .map { it.status }
                .distinctUntilChanged()
                .collect { syncTileUi() }
        }
    }

    override fun onStopListening() {
        stateJob?.cancel()
        super.onStopListening()
    }

    override fun onClick() {
        super.onClick()
        val state = TunnelController.state.value
        if (state.isRunning) {
            TunnelController.stopTunnel(applicationContext)
            syncTileUi(forceActive = false)
            return
        }

        if (!TunnelController.hasVpnConsent(applicationContext)) {
            val launchIntent = Intent(applicationContext, MainActivity::class.java).apply {
                flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP
                putExtra(MainActivity.EXTRA_AUTO_START, true)
            }
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.UPSIDE_DOWN_CAKE) {
                val pendingIntent = PendingIntent.getActivity(
                    applicationContext,
                    30,
                    launchIntent,
                    PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
                )
                startActivityAndCollapse(pendingIntent)
            } else {
                @Suppress("DEPRECATION")
                startActivityAndCollapse(launchIntent)
            }
            return
        }

        tileScope.launch {
            val settings = SettingsRepository(applicationContext).getSnapshot()
            TunnelController.startTunnel(applicationContext, showNotification = settings.showNotification)
        }
        syncTileUi(forceActive = true)
    }

    override fun onDestroy() {
        tileScope.cancel()
        super.onDestroy()
    }

    private fun syncTileUi(forceActive: Boolean? = null) {
        val tile = qsTile ?: return
        val current = TunnelController.state.value
        val active = forceActive ?: (current.status == TunnelStatus.CONNECTED || current.status == TunnelStatus.CONNECTING)

        tile.state = if (active) Tile.STATE_ACTIVE else Tile.STATE_INACTIVE
        tile.label = "OnyxDPI"
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
            tile.subtitle = when {
                forceActive == true || current.status == TunnelStatus.CONNECTING -> "Bağlanıyor"
                active -> "Aktif"
                else -> "Kapalı"
            }
        }
        tile.updateTile()
    }
}
