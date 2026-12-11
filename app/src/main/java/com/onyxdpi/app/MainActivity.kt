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
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.animateContentSize
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.animation.expandHorizontally
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.shrinkHorizontally
import androidx.compose.animation.slideInHorizontally
import androidx.compose.animation.slideOutHorizontally
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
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
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Apps
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.PowerSettingsNew
import androidx.compose.material.icons.rounded.RadioButtonUnchecked
import androidx.compose.material.icons.rounded.SystemUpdate
import androidx.compose.material.icons.rounded.Tune
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.LocalLifecycleOwner
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.role
import androidx.compose.ui.semantics.selected
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.onyxdpi.app.data.SettingsRepository
import com.onyxdpi.app.i18n.AppStrings
import com.onyxdpi.app.i18n.LocalStrings
import com.onyxdpi.app.i18n.stringsFor
import com.onyxdpi.app.model.AppLanguage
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
import com.onyxdpi.app.ui.theme.isOnyxDark
import com.onyxdpi.app.update.ApkDownloadState
import com.onyxdpi.app.update.GitHubReleaseInfo
import com.onyxdpi.app.update.GitHubUpdateChecker
import com.onyxdpi.app.update.UpdateCheckResult
import com.onyxdpi.app.util.ActiveNetworkType
import com.onyxdpi.app.util.DeviceGuideHelper
import com.onyxdpi.app.util.NetworkMonitor
import kotlinx.coroutines.launch

private enum class OnyxTab(val icon: ImageVector) {
    HOME(Icons.Rounded.PowerSettingsNew),
    APPS(Icons.Rounded.Apps),
    UPDATES(Icons.Rounded.SystemUpdate),
    SETTINGS(Icons.Rounded.Tune);

    fun label(s: AppStrings): String = when (this) {
        HOME -> s.tabConnect
        APPS -> s.tabApps
        UPDATES -> s.tabUpdates
        SETTINGS -> s.tabSettings
    }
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
            val scope = rememberCoroutineScope()
            val settings by settingsRepo.settingsFlow.collectAsStateWithLifecycle(initialValue = OnyxSettings())
            val darkTheme = isOnyxDark(settings.themeMode)
            val effectiveLanguage = remember(settings.language) { AppLanguage.resolveEffective(settings.language) }
            val appStrings = remember(effectiveLanguage) { stringsFor(effectiveLanguage) }
            val layoutDirection = if (effectiveLanguage == AppLanguage.AR) LayoutDirection.Rtl else LayoutDirection.Ltr

            LaunchedEffect(darkTheme) {
                if (darkTheme) {
                    enableEdgeToEdge(
                        statusBarStyle = SystemBarStyle.dark(Color.TRANSPARENT),
                        navigationBarStyle = SystemBarStyle.dark(Color.TRANSPARENT)
                    )
                } else {
                    enableEdgeToEdge(
                        statusBarStyle = SystemBarStyle.light(Color.TRANSPARENT, Color.TRANSPARENT),
                        navigationBarStyle = SystemBarStyle.light(Color.TRANSPARENT, Color.TRANSPARENT)
                    )
                }
            }

            OnyxDpiTheme(themeMode = settings.themeMode) {
                CompositionLocalProvider(
                    LocalStrings provides appStrings,
                    LocalLayoutDirection provides layoutDirection
                ) {
                    val s = LocalStrings.current
                    val tunnelState by TunnelController.state.collectAsStateWithLifecycle()
                    val networkType by remember { NetworkMonitor.observeNetworkType(applicationContext) }
                        .collectAsStateWithLifecycle(initialValue = ActiveNetworkType.WIFI)

                    var activeTab by remember { mutableStateOf(OnyxTab.HOME) }
                    var showGuides by remember { mutableStateOf(false) }
                    var isBatteryUnrestricted by remember {
                        mutableStateOf(DeviceGuideHelper.isIgnoringBatteryOptimizations(this))
                    }
                    var hasNotifPerm by remember {
                        mutableStateOf(OnyxNotificationManager.hasNotificationPermission(this))
                    }
                    var hasVpnPerm by remember {
                        mutableStateOf(TunnelController.hasVpnConsent(this))
                    }
                    var showStartupPermDialog by remember { mutableStateOf(false) }
                    var runningPermSequence by remember { mutableStateOf(false) }
                    var pendingStartAfterVpnConsent by remember { mutableStateOf(false) }

                    var updateCheckResult by remember { mutableStateOf<UpdateCheckResult>(UpdateCheckResult.Idle) }
                    var apkDownloadState by remember { mutableStateOf<ApkDownloadState>(ApkDownloadState.Idle) }
                    var updateDialogRelease by remember { mutableStateOf<GitHubReleaseInfo?>(null) }

                    val availableUpdateTag = (updateCheckResult as? UpdateCheckResult.UpdateAvailable)?.latest?.tagName

                    fun refreshPermissionStates() {
                        isBatteryUnrestricted = DeviceGuideHelper.isIgnoringBatteryOptimizations(this)
                        hasNotifPerm = OnyxNotificationManager.hasNotificationPermission(this)
                        hasVpnPerm = TunnelController.hasVpnConsent(this)
                        val notifOk = Build.VERSION.SDK_INT < Build.VERSION_CODES.TIRAMISU || hasNotifPerm
                        if (isBatteryUnrestricted && notifOk && hasVpnPerm) {
                            showStartupPermDialog = false
                            runningPermSequence = false
                            scope.launch {
                                settingsRepo.setStartupPermissionsDismissed(true)
                            }
                        }
                    }

                    val lifecycleOwner = LocalLifecycleOwner.current
                    DisposableEffect(lifecycleOwner) {
                        val observer = LifecycleEventObserver { _, event ->
                            if (event == Lifecycle.Event.ON_RESUME) {
                                refreshPermissionStates()
                            }
                        }
                        lifecycleOwner.lifecycle.addObserver(observer)
                        onDispose {
                            lifecycleOwner.lifecycle.removeObserver(observer)
                        }
                    }

                    val openUpdatesFlag by pendingOpenUpdates
                    LaunchedEffect(openUpdatesFlag) {
                        if (openUpdatesFlag) {
                            showGuides = false
                            activeTab = OnyxTab.UPDATES
                            pendingOpenUpdates.value = false
                        }
                    }

                    fun launchBatteryPermissionRequest() {
                        if (DeviceGuideHelper.isIgnoringBatteryOptimizations(this)) {
                            refreshPermissionStates()
                            return
                        }
                        when (DeviceGuideHelper.detectBrand()) {
                            com.onyxdpi.app.util.DeviceBrand.XIAOMI -> DeviceGuideHelper.openXiaomiAutoStart(this)
                            com.onyxdpi.app.util.DeviceBrand.SAMSUNG -> DeviceGuideHelper.openSamsungBatterySettings(this)
                            com.onyxdpi.app.util.DeviceBrand.OTHER -> DeviceGuideHelper.openIgnoreBatteryOptimizations(this)
                        }
                        runningPermSequence = false
                    }

                    val vpnConsentLauncher = rememberLauncherForActivityResult(
                        contract = ActivityResultContracts.StartActivityForResult()
                    ) { result ->
                        refreshPermissionStates()
                        if (result.resultCode == Activity.RESULT_OK && pendingStartAfterVpnConsent) {
                            pendingStartAfterVpnConsent = false
                            TunnelController.startTunnel(
                                context = this,
                                showNotification = settings.showNotification
                            )
                        } else {
                            pendingStartAfterVpnConsent = false
                        }
                        if (runningPermSequence) {
                            if (!DeviceGuideHelper.isIgnoringBatteryOptimizations(this)) {
                                launchBatteryPermissionRequest()
                            } else {
                                runningPermSequence = false
                            }
                        }
                    }

                    val notifPermissionLauncher = rememberLauncherForActivityResult(
                        contract = ActivityResultContracts.RequestPermission()
                    ) { granted ->
                        refreshPermissionStates()
                        if (granted) {
                            scope.launch {
                                settingsRepo.setShowNotification(true)
                                TunnelController.syncNotificationPreference(this@MainActivity, true)
                            }
                        } else if (!runningPermSequence) {
                            DeviceGuideHelper.openNotificationSettings(this@MainActivity)
                        }
                        if (runningPermSequence) {
                            val prepareIntent = VpnService.prepare(this)
                            if (prepareIntent != null) {
                                vpnConsentLauncher.launch(prepareIntent)
                            } else if (!DeviceGuideHelper.isIgnoringBatteryOptimizations(this)) {
                                launchBatteryPermissionRequest()
                            } else {
                                runningPermSequence = false
                            }
                        }
                    }

                    fun requestNextMissingPermission() {
                        refreshPermissionStates()
                        runningPermSequence = true
                        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU &&
                            !OnyxNotificationManager.hasNotificationPermission(this)
                        ) {
                            notifPermissionLauncher.launch(Manifest.permission.POST_NOTIFICATIONS)
                            return
                        }
                        val prepareIntent = VpnService.prepare(this)
                        if (prepareIntent != null) {
                            vpnConsentLauncher.launch(prepareIntent)
                            return
                        }
                        if (!DeviceGuideHelper.isIgnoringBatteryOptimizations(this)) {
                            launchBatteryPermissionRequest()
                            return
                        }
                        runningPermSequence = false
                        showStartupPermDialog = false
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
                        // Open direct GitHub Release APK link in system browser/download manager
                        // Avoids REQUEST_INSTALL_PACKAGES Play Protect heuristic warning
                        val targetUrl = release.apkDownloadUrl ?: release.htmlUrl
                        GitHubUpdateChecker.openReleasesInBrowser(this@MainActivity, targetUrl)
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
                            launchBatteryPermissionRequest()
                        }
                    }

                    // Initial launch: one-time permissions prompt + standby notification + GitHub update check
                    LaunchedEffect(Unit) {
                        val snap = settingsRepo.getSnapshot()
                        refreshPermissionStates()
                        val notifOk = Build.VERSION.SDK_INT < Build.VERSION_CODES.TIRAMISU || hasNotifPerm
                        val allGranted = notifOk && hasVpnPerm && isBatteryUnrestricted
                        if (!allGranted && !snap.startupPermissionsDismissed) {
                            showStartupPermDialog = true
                        }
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
                            refreshPermissionStates()
                        } else {
                            activeTab = OnyxTab.HOME
                        }
                    }

                    // One-time startup permissions dialog (disappears permanently once all granted)
                    if (showStartupPermDialog && !(hasNotifPerm && hasVpnPerm && isBatteryUnrestricted)) {
                        AlertDialog(
                            onDismissRequest = { showStartupPermDialog = false },
                            containerColor = OnyxColors.SurfaceCard,
                            titleContentColor = OnyxColors.TextPrimary,
                            textContentColor = OnyxColors.TextSecondary,
                            title = {
                                Text(
                                    text = s.permDialogTitle,
                                    fontWeight = FontWeight.SemiBold,
                                    fontSize = 17.sp
                                )
                            },
                            text = {
                                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                                    Text(text = s.permDialogBody, fontSize = 13.sp)
                                    PermissionStatusRow(s.permVpnTitle, s.permVpnSub, s.permGranted, hasVpnPerm)
                                    PermissionStatusRow(s.permNotifTitle, s.permNotifSub, s.permGranted, hasNotifPerm)
                                    PermissionStatusRow(s.permBatteryTitle, s.permBatterySub, s.permGranted, isBatteryUnrestricted)
                                }
                            },
                            confirmButton = {
                                Button(
                                    onClick = { requestNextMissingPermission() },
                                    shape = RoundedCornerShape(10.dp),
                                    colors = ButtonDefaults.buttonColors(
                                        containerColor = OnyxColors.ActiveEmerald,
                                        contentColor = OnyxColors.OnAccent
                                    )
                                ) {
                                    Text(s.permGrantBtn, fontWeight = FontWeight.SemiBold)
                                }
                            },
                            dismissButton = {
                                TextButton(
                                    onClick = {
                                        showStartupPermDialog = false
                                        scope.launch { settingsRepo.setStartupPermissionsDismissed(true) }
                                    }
                                ) {
                                    Text(s.permDontAskBtn, color = OnyxColors.TextSecondary)
                                }
                            }
                        )
                    }

                    // Update available popup on app launch
                    updateDialogRelease?.let { latest ->
                        AlertDialog(
                            onDismissRequest = { updateDialogRelease = null },
                            containerColor = OnyxColors.SurfaceCard,
                            titleContentColor = OnyxColors.TextPrimary,
                            textContentColor = OnyxColors.TextSecondary,
                            title = {
                                Text(
                                    text = String.format(s.updateDialogTitleFormat, latest.tagName),
                                    fontWeight = FontWeight.SemiBold,
                                    fontSize = 17.sp
                                )
                            },
                            text = {
                                Column {
                                    Text(text = s.updateDialogBody, fontSize = 13.5.sp)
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
                                        contentColor = OnyxColors.OnAccent
                                    )
                                ) {
                                    Text(s.updateDialogDownload, fontWeight = FontWeight.SemiBold)
                                }
                            },
                            dismissButton = {
                                TextButton(onClick = { updateDialogRelease = null }) {
                                    Text(s.updateDialogLater, color = OnyxColors.TextSecondary)
                                }
                            }
                        )
                    }

                    val rtlFactor = if (layoutDirection == LayoutDirection.Rtl) -1 else 1
                    AnimatedContent(
                        targetState = showGuides,
                        transitionSpec = {
                            if (targetState) {
                                (slideInHorizontally(tween(240, easing = FastOutSlowInEasing)) { rtlFactor * it / 5 } + fadeIn(tween(220))) togetherWith
                                    (slideOutHorizontally(tween(200, easing = FastOutSlowInEasing)) { -rtlFactor * it / 8 } + fadeOut(tween(160)))
                            } else {
                                (slideInHorizontally(tween(240, easing = FastOutSlowInEasing)) { -rtlFactor * it / 5 } + fadeIn(tween(220))) togetherWith
                                    (slideOutHorizontally(tween(200, easing = FastOutSlowInEasing)) { rtlFactor * it / 8 } + fadeOut(tween(160)))
                            }
                        },
                        label = "guidesTransition"
                    ) { guidesVisible ->
                        if (guidesVisible) {
                            DeviceGuidesScreen(
                                isBatteryUnrestricted = isBatteryUnrestricted,
                                onBack = {
                                    showGuides = false
                                    refreshPermissionStates()
                                },
                                onRefreshBatteryState = { refreshPermissionStates() }
                            )
                        } else {
                            Scaffold(
                                containerColor = OnyxColors.PureBlack,
                                bottomBar = {
                                    OnyxFloatingNavBar(
                                        activeTab = activeTab,
                                        strings = s,
                                        isDark = darkTheme,
                                        hasUpdateBadge = availableUpdateTag != null,
                                        onSelectTab = { tab ->
                                            activeTab = tab
                                            if (tab == OnyxTab.HOME) {
                                                refreshPermissionStates()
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
                                    AnimatedContent(
                                        targetState = activeTab,
                                        transitionSpec = {
                                            val forward = targetState.ordinal >= initialState.ordinal
                                            val enter = slideInHorizontally(
                                                animationSpec = tween(220, easing = FastOutSlowInEasing)
                                            ) { width -> if (forward) rtlFactor * width / 6 else -rtlFactor * width / 6 } +
                                                fadeIn(animationSpec = tween(200))
                                            val exit = slideOutHorizontally(
                                                animationSpec = tween(175, easing = FastOutSlowInEasing)
                                            ) { width -> if (forward) -rtlFactor * width / 9 else rtlFactor * width / 9 } +
                                                fadeOut(animationSpec = tween(145))
                                            enter togetherWith exit
                                        },
                                        label = "tabTransition"
                                    ) { tab ->
                                        when (tab) {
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
                                                    refreshPermissionStates()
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
                                                    GitHubUpdateChecker.launchApkInstaller(this@MainActivity, file)
                                                }
                                            )

                                            OnyxTab.SETTINGS -> SettingsScreen(
                                                settings = settings,
                                                isTunnelRunning = tunnelState.isRunning,
                                                onSelectTheme = { mode ->
                                                    scope.launch { settingsRepo.setThemeMode(mode) }
                                                },
                                                onSelectLanguage = { lang ->
                                                    scope.launch { settingsRepo.setLanguage(lang) }
                                                },
                                                onSelectProfile = { profile ->
                                                    scope.launch {
                                                        settingsRepo.setProfile(profile)
                                                        restartIfActive()
                                                    }
                                                },
                                                onSaveCustomArgs = { args ->
                                                    scope.launch { settingsRepo.setCustomArgs(args) }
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
                                                    scope.launch { settingsRepo.setAutoStartOnBoot(enabled) }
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
            }
        }
    }

    override fun onStart() {
        super.onStart()
        TunnelController.setUiVisible(true)
    }

    override fun onStop() {
        TunnelController.setUiVisible(false)
        super.onStop()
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
private fun PermissionStatusRow(
    title: String,
    subtitle: String,
    grantedLabel: String,
    granted: Boolean,
) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Icon(
            imageVector = if (granted) Icons.Rounded.CheckCircle else Icons.Rounded.RadioButtonUnchecked,
            contentDescription = null,
            tint = if (granted) OnyxColors.ActiveEmerald else OnyxColors.TextMuted,
            modifier = Modifier.size(18.dp)
        )
        Spacer(modifier = Modifier.width(10.dp))
        Column {
            Text(
                text = title,
                fontSize = 13.sp,
                fontWeight = FontWeight.Medium,
                color = if (granted) OnyxColors.ActiveEmerald else OnyxColors.TextPrimary
            )
            Text(
                text = if (granted) grantedLabel else subtitle,
                fontSize = 11.5.sp,
                color = OnyxColors.TextMuted
            )
        }
    }
}

/**
 * Sculptural floating full-pill dock with spring-morphing active capsule.
 * Inactive tabs stay clean icon-only; the active tab smoothly expands into a high-contrast
 * obsidian pill with emerald icon and crisp white label.
 */
@Composable
private fun OnyxFloatingNavBar(
    activeTab: OnyxTab,
    strings: AppStrings,
    isDark: Boolean,
    hasUpdateBadge: Boolean,
    onSelectTab: (OnyxTab) -> Unit,
) {
    val activeCapsuleColor = if (isDark) {
        androidx.compose.ui.graphics.Color(0xFF171B24)
    } else {
        androidx.compose.ui.graphics.Color(0xFF11141B)
    }
    val activeEmeraldIcon = if (isDark) {
        OnyxColors.ActiveEmerald
    } else {
        androidx.compose.ui.graphics.Color(0xFF34D399)
    }
    val inactiveIconColor = if (isDark) OnyxColors.TextMuted else OnyxColors.TextSecondary
    val activeLabelColor = androidx.compose.ui.graphics.Color(0xFFF8FAFC)
    val dockBorderColor = if (isDark) {
        androidx.compose.ui.graphics.Color(0xFF222633)
    } else {
        OnyxColors.BorderHairline
    }

    Box(
        modifier = Modifier
            .fillMaxWidth()
            .background(OnyxColors.PureBlack)
            .navigationBarsPadding()
            .padding(horizontal = 20.dp, vertical = 10.dp),
        contentAlignment = Alignment.Center
    ) {
        Surface(
            modifier = Modifier.fillMaxWidth(),
            shape = CircleShape,
            color = OnyxColors.DockSurface,
            border = BorderStroke(width = 1.dp, color = dockBorderColor),
            shadowElevation = if (isDark) 0.dp else 12.dp
        ) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 7.dp, vertical = 6.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                OnyxTab.entries.forEach { tab ->
                    val isSelected = tab == activeTab
                    val interactionSource = remember { MutableInteractionSource() }
                    val isPressed by interactionSource.collectIsPressedAsState()

                    val pillBg by animateColorAsState(
                        targetValue = if (isSelected) activeCapsuleColor else androidx.compose.ui.graphics.Color.Transparent,
                        animationSpec = tween(210),
                        label = "navPillBg"
                    )
                    val pillBorder by animateColorAsState(
                        targetValue = if (isSelected) {
                            activeEmeraldIcon.copy(alpha = if (isDark) 0.28f else 0.38f)
                        } else {
                            androidx.compose.ui.graphics.Color.Transparent
                        },
                        animationSpec = tween(210),
                        label = "navPillBorder"
                    )
                    val iconTint by animateColorAsState(
                        targetValue = if (isSelected) activeEmeraldIcon else inactiveIconColor,
                        animationSpec = tween(210),
                        label = "navIconTint"
                    )
                    val iconScale by animateFloatAsState(
                        targetValue = if (isSelected) 1.10f else 1.0f,
                        animationSpec = spring(
                            dampingRatio = 0.56f,
                            stiffness = Spring.StiffnessMedium
                        ),
                        label = "navIconScale"
                    )
                    val pressScale by animateFloatAsState(
                        targetValue = if (isPressed) 0.94f else 1.0f,
                        animationSpec = spring(
                            dampingRatio = 0.65f,
                            stiffness = Spring.StiffnessMedium
                        ),
                        label = "navPressScale"
                    )

                    Row(
                        modifier = Modifier
                            .graphicsLayer {
                                scaleX = pressScale
                                scaleY = pressScale
                            }
                            .clip(CircleShape)
                            .background(pillBg)
                            .border(width = 1.dp, color = pillBorder, shape = CircleShape)
                            .semantics {
                                role = Role.Tab
                                selected = isSelected
                            }
                            .clickable(
                                interactionSource = interactionSource,
                                indication = null,
                                onClick = { onSelectTab(tab) }
                            )
                            .animateContentSize(
                                animationSpec = spring(
                                    dampingRatio = 0.76f,
                                    stiffness = Spring.StiffnessMediumLow
                                )
                            )
                            .padding(
                                horizontal = if (isSelected) 15.dp else 13.dp,
                                vertical = 10.dp
                            ),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.Center
                    ) {
                        Box {
                            Icon(
                                imageVector = tab.icon,
                                contentDescription = tab.label(strings),
                                tint = iconTint,
                                modifier = Modifier
                                    .size(20.dp)
                                    .graphicsLayer {
                                        scaleX = iconScale
                                        scaleY = iconScale
                                    }
                            )
                            if (tab == OnyxTab.UPDATES && hasUpdateBadge && !isSelected) {
                                Box(
                                    modifier = Modifier
                                        .size(8.dp)
                                        .align(Alignment.TopEnd)
                                        .clip(CircleShape)
                                        .background(OnyxColors.ActiveEmerald)
                                        .border(1.5.dp, OnyxColors.DockSurface, CircleShape)
                                )
                            }
                        }

                        AnimatedVisibility(
                            visible = isSelected,
                            enter = expandHorizontally(
                                expandFrom = Alignment.Start,
                                animationSpec = spring(
                                    dampingRatio = 0.78f,
                                    stiffness = Spring.StiffnessMedium
                                )
                            ) + fadeIn(tween(180)),
                            exit = shrinkHorizontally(
                                shrinkTowards = Alignment.Start,
                                animationSpec = tween(150)
                            ) + fadeOut(tween(110))
                        ) {
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Spacer(modifier = Modifier.width(8.dp))
                                Text(
                                    text = tab.label(strings),
                                    fontSize = 12.5.sp,
                                    fontWeight = FontWeight.SemiBold,
                                    letterSpacing = 0.1.sp,
                                    color = activeLabelColor,
                                    maxLines = 1,
                                    softWrap = false,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}
