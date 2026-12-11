package com.onyxdpi.app

import android.Manifest
import android.app.Activity
import android.content.Intent
import android.graphics.Color
import android.net.VpnService
import android.os.Build
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.SystemBarStyle
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.onyxdpi.app.data.SettingsRepository
import com.onyxdpi.app.model.OnyxSettings
import com.onyxdpi.app.service.OnyxNotificationManager
import com.onyxdpi.app.service.TunnelController
import com.onyxdpi.app.ui.AppSelectorScreen
import com.onyxdpi.app.ui.DeviceGuidesScreen
import com.onyxdpi.app.ui.MainScreen
import com.onyxdpi.app.ui.SettingsScreen
import com.onyxdpi.app.ui.theme.OnyxDpiTheme
import com.onyxdpi.app.util.DeviceGuideHelper
import kotlinx.coroutines.launch

private enum class OnyxRoute {
    HOME,
    SETTINGS,
    APPS,
    GUIDES
}

class MainActivity : ComponentActivity() {

    private lateinit var settingsRepo: SettingsRepository

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)

        enableEdgeToEdge(
            statusBarStyle = SystemBarStyle.dark(Color.TRANSPARENT),
            navigationBarStyle = SystemBarStyle.dark(Color.TRANSPARENT)
        )

        settingsRepo = SettingsRepository(applicationContext)
        val autoStartRequested = intent?.getBooleanExtra(EXTRA_AUTO_START, false) == true

        setContent {
            OnyxDpiTheme {
                val scope = rememberCoroutineScope()
                val settings by settingsRepo.settingsFlow.collectAsStateWithLifecycle(initialValue = OnyxSettings())
                val tunnelState by TunnelController.state.collectAsStateWithLifecycle()

                var currentRoute by remember { mutableStateOf(OnyxRoute.HOME) }
                var isBatteryUnrestricted by remember {
                    mutableStateOf(DeviceGuideHelper.isIgnoringBatteryOptimizations(this))
                }
                var pendingStartAfterVpnConsent by remember { mutableStateOf(false) }

                val vpnConsentLauncher = rememberLauncherForActivityResult(
                    contract = ActivityResultContracts.StartActivityForResult()
                ) { result ->
                    if (result.resultCode == Activity.RESULT_OK && pendingStartAfterVpnConsent) {
                        pendingStartAfterVpnConsent = false
                        TunnelController.startTunnel(
                            context = this,
                            showNotification = settings.showNotification
                        )
                    } else {
                        pendingStartAfterVpnConsent = false
                    }
                }

                val notifPermissionLauncher = rememberLauncherForActivityResult(
                    contract = ActivityResultContracts.RequestPermission()
                ) { granted ->
                    if (granted) {
                        scope.launch {
                            settingsRepo.setShowNotification(true)
                            TunnelController.syncNotificationPreference(this@MainActivity, true)
                        }
                    } else {
                        DeviceGuideHelper.openNotificationSettings(this@MainActivity)
                    }
                }

                fun requestStartTunnel(showNotification: Boolean) {
                    val prepareIntent = VpnService.prepare(this)
                    if (prepareIntent != null) {
                        pendingStartAfterVpnConsent = true
                        vpnConsentLauncher.launch(prepareIntent)
                    } else {
                        TunnelController.startTunnel(
                            context = this,
                            showNotification = showNotification
                        )
                    }
                }

                fun handleTogglePower() {
                    if (tunnelState.isRunning) {
                        TunnelController.stopTunnel(this)
                    } else {
                        requestStartTunnel(settings.showNotification)
                    }
                }

                fun handleToggleNotification(enable: Boolean) {
                    if (enable && Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU &&
                        !OnyxNotificationManager.hasNotificationPermission(this)
                    ) {
                        notifPermissionLauncher.launch(Manifest.permission.POST_NOTIFICATIONS)
                        return
                    }
                    scope.launch {
                        settingsRepo.setShowNotification(enable)
                        TunnelController.syncNotificationPreference(this@MainActivity, enable)
                    }
                }

                fun restartIfActive(showNotification: Boolean = settings.showNotification) {
                    if (tunnelState.isRunning) {
                        TunnelController.restartTunnel(this, showNotification)
                    }
                }

                // Sync standby notification or auto-start on launch
                LaunchedEffect(autoStartRequested) {
                    val snap = settingsRepo.getSnapshot()
                    if (autoStartRequested && !tunnelState.isRunning) {
                        requestStartTunnel(snap.showNotification)
                    } else if (!tunnelState.isRunning && snap.showNotification) {
                        OnyxNotificationManager.showStandbyNotification(this@MainActivity)
                    }
                }

                BackHandler(enabled = currentRoute != OnyxRoute.HOME) {
                    currentRoute = OnyxRoute.HOME
                    isBatteryUnrestricted = DeviceGuideHelper.isIgnoringBatteryOptimizations(this)
                }

                when (currentRoute) {
                    OnyxRoute.HOME -> MainScreen(
                        settings = settings,
                        tunnelState = tunnelState,
                        isBatteryUnrestricted = isBatteryUnrestricted,
                        onTogglePower = ::handleTogglePower,
                        onToggleNotification = ::handleToggleNotification,
                        onOpenSettings = { currentRoute = OnyxRoute.SETTINGS },
                        onOpenApps = { currentRoute = OnyxRoute.APPS },
                        onOpenGuides = {
                            isBatteryUnrestricted = DeviceGuideHelper.isIgnoringBatteryOptimizations(this)
                            currentRoute = OnyxRoute.GUIDES
                        }
                    )

                    OnyxRoute.SETTINGS -> SettingsScreen(
                        settings = settings,
                        isTunnelRunning = tunnelState.isRunning,
                        onBack = { currentRoute = OnyxRoute.HOME },
                        onSelectProfile = { profile ->
                            scope.launch {
                                settingsRepo.setProfile(profile)
                                restartIfActive()
                            }
                        },
                        onSaveCustomArgs = { args ->
                            scope.launch {
                                settingsRepo.setCustomArgs(args)
                            }
                        },
                        onSelectDoh = { provider ->
                            scope.launch {
                                settingsRepo.setDohProvider(provider)
                                restartIfActive()
                            }
                        },
                        onToggleBlockQuic = { enabled ->
                            scope.launch {
                                settingsRepo.setBlockQuic(enabled)
                                restartIfActive()
                            }
                        },
                        onToggleAutoBoot = { enabled ->
                            scope.launch {
                                settingsRepo.setAutoStartOnBoot(enabled)
                            }
                        },
                        onToggleNotification = ::handleToggleNotification
                    )

                    OnyxRoute.APPS -> AppSelectorScreen(
                        settings = settings,
                        onBack = { currentRoute = OnyxRoute.HOME },
                        onChangeFilterMode = { mode ->
                            scope.launch {
                                settingsRepo.setAppFilterMode(mode)
                                restartIfActive()
                            }
                        },
                        onTogglePackage = { pkg ->
                            scope.launch {
                                settingsRepo.togglePackage(pkg)
                                restartIfActive()
                            }
                        },
                        onApplyDiscordPreset = { pkgs ->
                            scope.launch {
                                settingsRepo.setSelectedPackages(pkgs)
                                restartIfActive()
                            }
                        }
                    )

                    OnyxRoute.GUIDES -> DeviceGuidesScreen(
                        isBatteryUnrestricted = isBatteryUnrestricted,
                        onBack = {
                            isBatteryUnrestricted = DeviceGuideHelper.isIgnoringBatteryOptimizations(this)
                            currentRoute = OnyxRoute.HOME
                        },
                        onRefreshBatteryState = {
                            isBatteryUnrestricted = DeviceGuideHelper.isIgnoringBatteryOptimizations(this)
                        }
                    )
                }
            }
        }
    }

    override fun onNewIntent(intent: Intent) {
        super.onNewIntent(intent)
        if (intent.getBooleanExtra(EXTRA_AUTO_START, false) && !TunnelController.state.value.isRunning) {
            if (TunnelController.hasVpnConsent(this)) {
                TunnelController.startTunnel(this, showNotification = true)
            }
        }
    }

    companion object {
        const val EXTRA_AUTO_START = "extra_auto_start"
    }
}
