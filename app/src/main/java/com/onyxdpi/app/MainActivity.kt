package com.onyxdpi.app

import android.Manifest
import android.app.Activity
import android.content.Intent
import android.graphics.Color
import android.net.VpnService
import android.os.Build
import android.os.Bundle
import android.widget.Toast
import androidx.activity.ComponentActivity
import androidx.activity.SystemBarStyle
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Apps
import androidx.compose.material.icons.rounded.PowerSettingsNew
import androidx.compose.material.icons.rounded.SystemUpdate
import androidx.compose.material.icons.rounded.Tune
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.onyxdpi.app.data.SettingsRepository
import com.onyxdpi.app.model.DohProvider
import com.onyxdpi.app.model.OnyxSettings
import com.onyxdpi.app.model.TurkeyIspProfile
import com.onyxdpi.app.service.OnyxNotificationManager
import com.onyxdpi.app.service.TunnelController
import com.onyxdpi.app.ui.AppSelectorScreen
import com.onyxdpi.app.ui.DeviceGuidesScreen
import com.onyxdpi.app.ui.MainScreen
import com.onyxdpi.app.ui.SettingsScreen
import com.onyxdpi.app.ui.UpdatesScreen
import com.onyxdpi.app.ui.theme.OnyxColors
import com.onyxdpi.app.ui.theme.OnyxDpiTheme
import com.onyxdpi.app.update.ApkDownloadState
import com.onyxdpi.app.update.GitHubReleaseInfo
import com.onyxdpi.app.update.GitHubUpdateChecker
import com.onyxdpi.app.update.UpdateCheckResult
import com.onyxdpi.app.util.ActiveNetworkType
import com.onyxdpi.app.util.DeviceGuideHelper
import com.onyxdpi.app.util.NetworkMonitor
import kotlinx.coroutines.launch

private enum class OnyxTab(val label: String, val icon: ImageVector) {
    HOME("Bağlantı", Icons.Rounded.PowerSettingsNew),
    APPS("Uygulamalar", Icons.Rounded.Apps),
    UPDATES("Güncelleme", Icons.Rounded.SystemUpdate),
    SETTINGS("Ayarlar", Icons.Rounded.Tune),
}

class MainActivity : ComponentActivity() {

    private lateinit var settingsRepo: SettingsRepository
    private val pendingOpenUpdates = mutableStateOf(false)

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)

        enableEdgeToEdge(
            statusBarStyle = SystemBarStyle.dark(Color.TRANSPARENT),
            navigationBarStyle = SystemBarStyle.dark(Color.TRANSPARENT)
        )

        settingsRepo = SettingsRepository(applicationContext)
        val autoStartRequested = intent?.getBooleanExtra(EXTRA_AUTO_START, false) == true
        if (intent?.getBooleanExtra(EXTRA_OPEN_UPDATES, false) == true) {
            pendingOpenUpdates.value = true
        }

        setContent {
            OnyxDpiTheme {
                val scope = rememberCoroutineScope()
                val settings by settingsRepo.settingsFlow.collectAsStateWithLifecycle(initialValue = OnyxSettings())
                val tunnelState by TunnelController.state.collectAsStateWithLifecycle()
                val networkType by remember { NetworkMonitor.observeNetworkType(applicationContext) }
                    .collectAsStateWithLifecycle(initialValue = ActiveNetworkType.WIFI)

                var activeTab by remember { mutableStateOf(OnyxTab.HOME) }
                var showGuides by remember { mutableStateOf(false) }
                var isBatteryUnrestricted by remember {
                    mutableStateOf(DeviceGuideHelper.isIgnoringBatteryOptimizations(this))
                }
                var pendingStartAfterVpnConsent by remember { mutableStateOf(false) }

                // GitHub Releases update state
                var updateCheckResult by remember { mutableStateOf<UpdateCheckResult>(UpdateCheckResult.Idle) }
                var apkDownloadState by remember { mutableStateOf<ApkDownloadState>(ApkDownloadState.Idle) }
                var updateDialogRelease by remember { mutableStateOf<GitHubReleaseInfo?>(null) }

                val availableUpdateTag = (updateCheckResult as? UpdateCheckResult.UpdateAvailable)?.latest?.tagName

                val openUpdatesFlag by pendingOpenUpdates
                LaunchedEffect(openUpdatesFlag) {
                    if (openUpdatesFlag) {
                        showGuides = false
                        activeTab = OnyxTab.UPDATES
                        pendingOpenUpdates.value = false
                    }
                }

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

                fun runUpdateCheck(showPromptIfNew: Boolean) {
                    scope.launch {
                        updateCheckResult = UpdateCheckResult.Checking
                        val res = GitHubUpdateChecker.checkForUpdates()
                        updateCheckResult = res
                        if (res is UpdateCheckResult.UpdateAvailable && showPromptIfNew) {
                            updateDialogRelease = res.latest
                            OnyxNotificationManager.showUpdateNotification(
                                this@MainActivity,
                                res.latest.tagName
                            )
                        }
                    }
                }

                fun downloadAndInstall(release: GitHubReleaseInfo) {
                    scope.launch {
                        val downloadedFile = GitHubUpdateChecker.downloadApk(
                            context = this@MainActivity,
                            release = release,
                            onProgress = { state -> apkDownloadState = state }
                        )
                        if (downloadedFile != null) {
                            val launched = GitHubUpdateChecker.launchApkInstaller(this@MainActivity, downloadedFile)
                            if (!launched) {
                                Toast.makeText(
                                    this@MainActivity,
                                    "Kurulum için OnyxDPI'ya 'Bilinmeyen uygulamaları yükle' iznini ver",
                                    Toast.LENGTH_LONG
                                ).show()
                            }
                        }
                    }
                }

                fun runAutoSetup() {
                    scope.launch {
                        settingsRepo.setProfile(TurkeyIspProfile.AUTO_TURKEY)
                        settingsRepo.setDohProvider(DohProvider.AUTO_FAILOVER)
                        settingsRepo.setBlockQuic(true)
                        if (tunnelState.isRunning) {
                            TunnelController.restartTunnel(this@MainActivity, settings.showNotification)
                        }
                    }
                    if (!DeviceGuideHelper.isIgnoringBatteryOptimizations(this)) {
                        DeviceGuideHelper.openIgnoreBatteryOptimizations(this)
                    }
                    Toast.makeText(
                        this,
                        "Otomatik Türkiye profili ve şifreli DNS uygulandı",
                        Toast.LENGTH_SHORT
                    ).show()
                }

                // Initial launch: standby notification + automatic GitHub update check
                LaunchedEffect(Unit) {
                    val snap = settingsRepo.getSnapshot()
                    if (autoStartRequested && !tunnelState.isRunning) {
                        requestStartTunnel(snap.showNotification)
                    } else if (!tunnelState.isRunning && snap.showNotification) {
                        OnyxNotificationManager.showStandbyNotification(this@MainActivity)
                    }
                    runUpdateCheck(showPromptIfNew = true)
                }

                BackHandler(enabled = showGuides || activeTab != OnyxTab.HOME) {
                    if (showGuides) {
                        showGuides = false
                        isBatteryUnrestricted = DeviceGuideHelper.isIgnoringBatteryOptimizations(this)
                    } else {
                        activeTab = OnyxTab.HOME
                    }
                }

                // Update available popup when entering app
                updateDialogRelease?.let { latest ->
                    AlertDialog(
                        onDismissRequest = { updateDialogRelease = null },
                        containerColor = OnyxColors.SurfaceCard,
                        titleContentColor = OnyxColors.TextPrimary,
                        textContentColor = OnyxColors.TextSecondary,
                        title = {
                            Text(
                                text = "Yeni Sürüm Mevcut (${latest.tagName})",
                                fontWeight = FontWeight.SemiBold,
                                fontSize = 17.sp
                            )
                        },
                        text = {
                            Column {
                                Text(
                                    text = "OnyxDPI'nın son sürümü GitHub'da yayınlandı. Güncel APK dosyasını hemen indirebilirsin.",
                                    fontSize = 13.5.sp
                                )
                                if (latest.body.isNotBlank()) {
                                    Spacer(modifier = Modifier.height(10.dp))
                                    Text(
                                        text = latest.body.take(260),
                                        fontSize = 12.sp,
                                        color = OnyxColors.TextMuted
                                    )
                                }
                            }
                        },
                        confirmButton = {
                            Button(
                                onClick = {
                                    updateDialogRelease = null
                                    showGuides = false
                                    activeTab = OnyxTab.UPDATES
                                    downloadAndInstall(latest)
                                },
                                shape = RoundedCornerShape(10.dp),
                                colors = ButtonDefaults.buttonColors(
                                    containerColor = OnyxColors.ActiveEmerald,
                                    contentColor = OnyxColors.PureBlack
                                )
                            ) {
                                Text("Son Sürümü İndir", fontWeight = FontWeight.SemiBold)
                            }
                        },
                        dismissButton = {
                            TextButton(onClick = { updateDialogRelease = null }) {
                                Text("Sonra", color = OnyxColors.TextSecondary)
                            }
                        }
                    )
                }

                if (showGuides) {
                    DeviceGuidesScreen(
                        isBatteryUnrestricted = isBatteryUnrestricted,
                        onBack = {
                            showGuides = false
                            isBatteryUnrestricted = DeviceGuideHelper.isIgnoringBatteryOptimizations(this)
                        },
                        onRefreshBatteryState = {
                            isBatteryUnrestricted = DeviceGuideHelper.isIgnoringBatteryOptimizations(this)
                        }
                    )
                } else {
                    Scaffold(
                        containerColor = OnyxColors.PureBlack,
                        bottomBar = {
                            OnyxBottomBar(
                                activeTab = activeTab,
                                hasUpdateBadge = availableUpdateTag != null,
                                onSelectTab = { tab ->
                                    activeTab = tab
                                    if (tab == OnyxTab.HOME) {
                                        isBatteryUnrestricted = DeviceGuideHelper.isIgnoringBatteryOptimizations(this)
                                    }
                                    if (tab == OnyxTab.UPDATES && updateCheckResult is UpdateCheckResult.Idle) {
                                        runUpdateCheck(showPromptIfNew = false)
                                    }
                                }
                            )
                        }
                    ) { innerPadding ->
                        Box(
                            modifier = Modifier
                                .fillMaxSize()
                                .background(OnyxColors.PureBlack)
                                .padding(bottom = innerPadding.calculateBottomPadding())
                        ) {
                            when (activeTab) {
                                OnyxTab.HOME -> MainScreen(
                                    settings = settings,
                                    tunnelState = tunnelState,
                                    networkType = networkType,
                                    isBatteryUnrestricted = isBatteryUnrestricted,
                                    availableUpdateTag = availableUpdateTag,
                                    onTogglePower = ::handleTogglePower,
                                    onToggleNotification = ::handleToggleNotification,
                                    onRunAutoSetup = ::runAutoSetup,
                                    onOpenSettings = { activeTab = OnyxTab.SETTINGS },
                                    onOpenApps = { activeTab = OnyxTab.APPS },
                                    onOpenGuides = {
                                        isBatteryUnrestricted = DeviceGuideHelper.isIgnoringBatteryOptimizations(this@MainActivity)
                                        showGuides = true
                                    },
                                    onOpenUpdates = { activeTab = OnyxTab.UPDATES }
                                )

                                OnyxTab.APPS -> AppSelectorScreen(
                                    settings = settings,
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

                                OnyxTab.UPDATES -> UpdatesScreen(
                                    checkResult = updateCheckResult,
                                    downloadState = apkDownloadState,
                                    onCheckNow = { runUpdateCheck(showPromptIfNew = false) },
                                    onDownloadAndInstall = ::downloadAndInstall,
                                    onInstallReadyApk = { file ->
                                        val launched = GitHubUpdateChecker.launchApkInstaller(this@MainActivity, file)
                                        if (!launched) {
                                            Toast.makeText(
                                                this@MainActivity,
                                                "Kurulum izni gerekiyor",
                                                Toast.LENGTH_SHORT
                                            ).show()
                                        }
                                    }
                                )

                                OnyxTab.SETTINGS -> SettingsScreen(
                                    settings = settings,
                                    isTunnelRunning = tunnelState.isRunning,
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
                            }
                        }
                    }
                }
            }
        }
    }

    override fun onNewIntent(intent: Intent) {
        super.onNewIntent(intent)
        if (intent.getBooleanExtra(EXTRA_OPEN_UPDATES, false)) {
            pendingOpenUpdates.value = true
        }
        if (intent.getBooleanExtra(EXTRA_AUTO_START, false) && !TunnelController.state.value.isRunning) {
            if (TunnelController.hasVpnConsent(this)) {
                TunnelController.startTunnel(this, showNotification = true)
            }
        }
    }

    companion object {
        const val EXTRA_AUTO_START = "extra_auto_start"
        const val EXTRA_OPEN_UPDATES = "extra_open_updates"
    }
}

@Composable
private fun OnyxBottomBar(
    activeTab: OnyxTab,
    hasUpdateBadge: Boolean,
    onSelectTab: (OnyxTab) -> Unit,
) {
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .background(OnyxColors.PureBlack)
            .navigationBarsPadding()
    ) {
        HorizontalDivider(color = OnyxColors.BorderHairline, thickness = 1.dp)
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 8.dp, vertical = 8.dp),
            horizontalArrangement = Arrangement.SpaceEvenly,
            verticalAlignment = Alignment.CenterVertically
        ) {
            OnyxTab.entries.forEach { tab ->
                val selected = tab == activeTab
                val tint = if (selected) OnyxColors.TextPrimary else OnyxColors.TextMuted
                Column(
                    modifier = Modifier
                        .weight(1f)
                        .clip(RoundedCornerShape(12.dp))
                        .clickable { onSelectTab(tab) }
                        .padding(vertical = 6.dp),
                    horizontalAlignment = Alignment.CenterHorizontally
                ) {
                    Box {
                        Icon(
                            imageVector = tab.icon,
                            contentDescription = tab.label,
                            tint = if (selected && tab == OnyxTab.UPDATES && hasUpdateBadge) {
                                OnyxColors.ActiveEmerald
                            } else {
                                tint
                            },
                            modifier = Modifier.size(21.dp)
                        )
                        if (tab == OnyxTab.UPDATES && hasUpdateBadge) {
                            Box(
                                modifier = Modifier
                                    .size(7.dp)
                                    .align(Alignment.TopEnd)
                                    .clip(CircleShape)
                                    .background(OnyxColors.ActiveEmerald)
                            )
                        }
                    }
                    Spacer(modifier = Modifier.height(3.dp))
                    Text(
                        text = tab.label,
                        fontSize = 10.5.sp,
                        fontWeight = if (selected) FontWeight.SemiBold else FontWeight.Normal,
                        color = tint,
                        maxLines = 1
                    )
                }
            }
        }
    }
}
