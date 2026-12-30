package com.onyxdpi.app.ui

import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.KeyboardArrowRight
import androidx.compose.material.icons.rounded.AutoFixHigh
import androidx.compose.material.icons.rounded.NotificationsActive
import androidx.compose.material.icons.rounded.NotificationsOff
import androidx.compose.material.icons.rounded.SignalCellularAlt
import androidx.compose.material.icons.rounded.SystemUpdate
import androidx.compose.material.icons.rounded.VerifiedUser
import androidx.compose.material.icons.rounded.WarningAmber
import androidx.compose.material.icons.rounded.Wifi
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.role
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.onyxdpi.app.i18n.LocalStrings
import com.onyxdpi.app.model.AppFilterMode
import com.onyxdpi.app.model.OnyxSettings
import com.onyxdpi.app.model.TunnelState
import com.onyxdpi.app.model.TunnelStatus
import com.onyxdpi.app.model.WebsiteFilterMode
import com.onyxdpi.app.service.TunnelController
import com.onyxdpi.app.ui.components.OnyxPrismMark
import com.onyxdpi.app.ui.theme.OnyxColors
import com.onyxdpi.app.util.ActiveNetworkType
import com.onyxdpi.app.util.Formatters
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch

@Composable
fun MainScreen(
    settings: OnyxSettings,
    tunnelState: TunnelState,
    networkType: ActiveNetworkType,
    isBatteryUnrestricted: Boolean,
    availableUpdateTag: String?,
    onTogglePower: () -> Unit,
    onToggleNotification: (Boolean) -> Unit,
    onRunAutoSetup: () -> Unit,
    onOpenSettings: () -> Unit,
    onOpenApps: () -> Unit,
    onOpenGuides: () -> Unit,
    onOpenUpdates: () -> Unit,
) {
    val s = LocalStrings.current
    val isConnected = tunnelState.status == TunnelStatus.CONNECTED
    val isConnecting = tunnelState.status == TunnelStatus.CONNECTING

    val isUiVisible by TunnelController.uiVisibleFlow.collectAsStateWithLifecycle()
    var elapsedMs by remember { mutableLongStateOf(0L) }
    LaunchedEffect(isConnected, isUiVisible, tunnelState.stats.connectedSinceEpochMs) {
        // Only tick the 1s clock while the screen is actually visible (zero background wakeups!)
        if (isConnected && isUiVisible && tunnelState.stats.connectedSinceEpochMs > 0L) {
            while (true) {
                elapsedMs = (System.currentTimeMillis() - tunnelState.stats.connectedSinceEpochMs).coerceAtLeast(0L)
                delay(1000L)
            }
        } else if (!isConnected) {
            elapsedMs = 0L
        }
    }

    BoxWithConstraints(
        modifier = Modifier
            .fillMaxSize()
            .background(OnyxColors.PureBlack)
            .statusBarsPadding()
    ) {
        val isCompactHeight = maxHeight < 680.dp
        val buttonSize = if (isCompactHeight) 168.dp else 192.dp
        val heroSpacer = if (isCompactHeight) 16.dp else 26.dp

        Column(
            modifier = Modifier
                .fillMaxSize()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 20.dp, vertical = 14.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            // Minimalist Top Bar with Onyx Prism mark + live network badge + Guide shortcut
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    OnyxPrismMark(
                        status = tunnelState.status,
                        animate = false,
                        showHalo = false,
                        modifier = Modifier.size(22.dp)
                    )
                    Spacer(modifier = Modifier.width(9.dp))
                    Text(
                        text = "ONYX",
                        fontSize = 18.sp,
                        fontWeight = FontWeight.Bold,
                        letterSpacing = 2.8.sp,
                        color = OnyxColors.TextPrimary
                    )
                    Text(
                        text = "DPI",
                        fontSize = 18.sp,
                        fontWeight = FontWeight.Light,
                        letterSpacing = 2.8.sp,
                        color = OnyxColors.TextSecondary
                    )
                }

                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    // Live network type badge
                    Surface(
                        shape = CircleShape,
                        color = OnyxColors.SurfaceCard,
                        border = BorderStroke(1.dp, OnyxColors.BorderHairline)
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Icon(
                                imageVector = if (networkType == ActiveNetworkType.CELLULAR) {
                                    Icons.Rounded.SignalCellularAlt
                                } else {
                                    Icons.Rounded.Wifi
                                },
                                contentDescription = null,
                                tint = if (networkType == ActiveNetworkType.NONE) {
                                    OnyxColors.ErrorRed
                                } else {
                                    OnyxColors.ActiveEmerald
                                },
                                modifier = Modifier.size(13.dp)
                            )
                            Spacer(modifier = Modifier.width(5.dp))
                            val netLabel = when (networkType) {
                                ActiveNetworkType.WIFI -> s.netWifi
                                ActiveNetworkType.CELLULAR -> s.netCellular
                                ActiveNetworkType.ETHERNET -> s.netEthernet
                                ActiveNetworkType.NONE -> s.netOffline
                            }
                            Text(
                                text = netLabel,
                                fontSize = 11.sp,
                                fontFamily = FontFamily.Monospace,
                                color = OnyxColors.TextSecondary
                            )
                        }
                    }

                    MinimalIconButton(
                        onClick = onOpenGuides,
                        contentDescription = s.deviceGuideTitle
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.VerifiedUser,
                            contentDescription = null,
                            tint = if (!isBatteryUnrestricted) OnyxColors.ConnectingAmber else OnyxColors.TextSecondary,
                            modifier = Modifier.size(19.dp)
                        )
                    }
                }
            }

            // Available update pill banner
            AnimatedVisibility(
                visible = availableUpdateTag != null,
                enter = fadeIn(),
                exit = fadeOut()
            ) {
                Surface(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(top = 12.dp)
                        .clickable(onClick = onOpenUpdates),
                    shape = RoundedCornerShape(14.dp),
                    color = OnyxColors.ActiveEmeraldDim,
                    border = BorderStroke(1.dp, OnyxColors.ActiveEmerald.copy(alpha = 0.45f))
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 14.dp, vertical = 10.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            modifier = Modifier.weight(1f)
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.SystemUpdate,
                                contentDescription = null,
                                tint = OnyxColors.ActiveEmerald,
                                modifier = Modifier.size(18.dp)
                            )
                            Spacer(modifier = Modifier.width(10.dp))
                            Text(
                                text = String.format(s.updateBannerFormat, availableUpdateTag.orEmpty()),
                                fontSize = 12.5.sp,
                                fontWeight = FontWeight.Medium,
                                color = OnyxColors.ActiveEmerald,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                        Icon(
                            imageVector = Icons.AutoMirrored.Rounded.KeyboardArrowRight,
                            contentDescription = null,
                            tint = OnyxColors.ActiveEmerald,
                            modifier = Modifier.size(18.dp)
                        )
                    }
                }
            }

            Spacer(modifier = Modifier.height(heroSpacer))

            // Status pill
            Surface(
                shape = CircleShape,
                color = when (tunnelState.status) {
                    TunnelStatus.CONNECTED -> OnyxColors.ActiveEmeraldDim
                    TunnelStatus.ERROR -> OnyxColors.ErrorRedDim
                    else -> OnyxColors.SurfaceCard
                },
                border = BorderStroke(
                    1.dp,
                    when (tunnelState.status) {
                        TunnelStatus.CONNECTED -> OnyxColors.ActiveEmerald.copy(alpha = 0.35f)
                        TunnelStatus.CONNECTING -> OnyxColors.ConnectingAmber.copy(alpha = 0.35f)
                        TunnelStatus.ERROR -> OnyxColors.ErrorRed.copy(alpha = 0.4f)
                        TunnelStatus.DISCONNECTED -> OnyxColors.BorderHairline
                    }
                )
            ) {
                Text(
                    text = when (tunnelState.status) {
                        TunnelStatus.CONNECTED -> "${s.statusActive} · ${Formatters.formatDuration(elapsedMs)}"
                        TunnelStatus.CONNECTING -> s.statusConnecting
                        TunnelStatus.ERROR -> s.statusError
                        TunnelStatus.DISCONNECTED -> s.statusReady
                    },
                    fontSize = 11.sp,
                    fontFamily = FontFamily.Monospace,
                    fontWeight = FontWeight.Medium,
                    letterSpacing = 1.1.sp,
                    color = when (tunnelState.status) {
                        TunnelStatus.CONNECTED -> OnyxColors.ActiveEmerald
                        TunnelStatus.CONNECTING -> OnyxColors.ConnectingAmber
                        TunnelStatus.ERROR -> OnyxColors.ErrorRed
                        TunnelStatus.DISCONNECTED -> OnyxColors.TextSecondary
                    },
                    modifier = Modifier.padding(horizontal = 14.dp, vertical = 7.dp)
                )
            }

            Spacer(modifier = Modifier.height(if (isCompactHeight) 16.dp else 22.dp))

            // Giant Responsive Power Button
            HeroPowerButton(
                status = tunnelState.status,
                buttonSize = buttonSize,
                onClick = onTogglePower
            )

            Spacer(modifier = Modifier.height(14.dp))

            Text(
                text = when {
                    isConnected -> s.subActive
                    isConnecting -> s.subConnecting
                    else -> s.subReady
                },
                fontSize = 13.sp,
                color = OnyxColors.TextMuted
            )

            AnimatedVisibility(
                visible = tunnelState.errorMessage != null && tunnelState.status == TunnelStatus.ERROR,
                enter = fadeIn(),
                exit = fadeOut()
            ) {
                Surface(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(top = 12.dp),
                    shape = RoundedCornerShape(14.dp),
                    color = OnyxColors.ErrorRedDim,
                    border = BorderStroke(1.dp, OnyxColors.ErrorRed.copy(alpha = 0.35f))
                ) {
                    Row(
                        modifier = Modifier.padding(12.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.WarningAmber,
                            contentDescription = null,
                            tint = OnyxColors.ErrorRed,
                            modifier = Modifier.size(18.dp)
                        )
                        Spacer(modifier = Modifier.width(10.dp))
                        Text(
                            text = tunnelState.errorMessage.orEmpty(),
                            fontSize = 12.sp,
                            color = OnyxColors.TextPrimary
                        )
                    }
                }
            }

            AnimatedVisibility(
                visible = isConnected && tunnelState.dnsFailing && networkType != ActiveNetworkType.NONE,
                enter = fadeIn(),
                exit = fadeOut()
            ) {
                Surface(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(top = 12.dp)
                        .clickable(onClick = onOpenSettings),
                    shape = RoundedCornerShape(14.dp),
                    color = OnyxColors.SurfaceCard,
                    border = BorderStroke(1.dp, OnyxColors.ConnectingAmber.copy(alpha = 0.45f))
                ) {
                    Row(
                        modifier = Modifier.padding(12.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.WarningAmber,
                            contentDescription = null,
                            tint = OnyxColors.ConnectingAmber,
                            modifier = Modifier.size(18.dp)
                        )
                        Spacer(modifier = Modifier.width(10.dp))
                        Column {
                            Text(
                                text = s.dnsWarnTitle,
                                fontSize = 13.sp,
                                fontWeight = FontWeight.Medium,
                                color = OnyxColors.TextPrimary
                            )
                            Text(
                                text = s.dnsWarnBody,
                                fontSize = 12.sp,
                                color = OnyxColors.TextSecondary
                            )
                        }
                    }
                }
            }

            Spacer(modifier = Modifier.height(if (isCompactHeight) 18.dp else 24.dp))

            // Minimal Live Telemetry Row
            Surface(
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(18.dp),
                color = OnyxColors.SurfaceCard,
                border = BorderStroke(1.dp, OnyxColors.BorderHairline)
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(vertical = 13.dp, horizontal = 8.dp),
                    horizontalArrangement = Arrangement.SpaceEvenly
                ) {
                    MetricCell(
                        label = s.metricDown,
                        value = if (isConnected) Formatters.formatBytes(tunnelState.stats.rxBytes) else "—",
                        highlight = isConnected
                    )
                    MetricCell(
                        label = s.metricUp,
                        value = if (isConnected) Formatters.formatBytes(tunnelState.stats.txBytes) else "—",
                        highlight = isConnected
                    )
                    MetricCell(
                        label = s.metricDns,
                        value = if (isConnected) tunnelState.stats.dnsQueriesResolved.toString() else "—",
                        highlight = isConnected
                    )
                    MetricCell(
                        label = s.metricQuic,
                        value = if (isConnected) tunnelState.stats.quicPacketsBlocked.toString() else if (settings.blockQuic) s.quicOn else s.quicOff,
                        highlight = isConnected
                    )
                }
            }

            Spacer(modifier = Modifier.height(12.dp))

            // Main Control Card
            Surface(
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(20.dp),
                color = OnyxColors.SurfaceCard,
                border = BorderStroke(1.dp, OnyxColors.BorderHairline)
            ) {
                Column(modifier = Modifier.fillMaxWidth()) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clickable { onToggleNotification(!settings.showNotification) }
                            .padding(horizontal = 16.dp, vertical = 13.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            modifier = Modifier.weight(1f)
                        ) {
                            Box(
                                modifier = Modifier
                                    .size(36.dp)
                                    .clip(RoundedCornerShape(10.dp))
                                    .background(OnyxColors.SurfaceElevated)
                                    .border(1.dp, OnyxColors.BorderHairline, RoundedCornerShape(10.dp)),
                                contentAlignment = Alignment.Center
                            ) {
                                Icon(
                                    imageVector = if (settings.showNotification) {
                                        Icons.Rounded.NotificationsActive
                                    } else {
                                        Icons.Rounded.NotificationsOff
                                    },
                                    contentDescription = null,
                                    tint = if (settings.showNotification) OnyxColors.TextPrimary else OnyxColors.TextMuted,
                                    modifier = Modifier.size(18.dp)
                                )
                            }
                            Spacer(modifier = Modifier.width(12.dp))
                            Column(modifier = Modifier.padding(end = 8.dp)) {
                                Text(
                                    text = s.showNotifTitle,
                                    fontSize = 14.sp,
                                    fontWeight = FontWeight.Medium,
                                    color = OnyxColors.TextPrimary
                                )
                                Text(
                                    text = if (settings.showNotification) s.showNotifOnSub else s.showNotifOffSub,
                                    fontSize = 12.sp,
                                    color = OnyxColors.TextMuted,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }
                        }

                        Switch(
                            checked = settings.showNotification,
                            onCheckedChange = onToggleNotification,
                            colors = SwitchDefaults.colors(
                                checkedThumbColor = OnyxColors.PureBlack,
                                checkedTrackColor = OnyxColors.TextPrimary,
                                uncheckedThumbColor = OnyxColors.TextSecondary,
                                uncheckedTrackColor = OnyxColors.SurfaceElevated,
                                uncheckedBorderColor = OnyxColors.BorderStrong
                            )
                        )
                    }

                    HorizontalDivider(color = OnyxColors.BorderHairline, thickness = 1.dp)

                    QuickActionRow(
                        title = s.ispProfileRow,
                        value = settings.profile.displayName,
                        onClick = onOpenSettings
                    )

                    HorizontalDivider(color = OnyxColors.BorderHairline, thickness = 1.dp)

                    val appPart = when (settings.appFilterMode) {
                        AppFilterMode.ALL_APPS -> s.scopeAll
                        AppFilterMode.ONLY_SELECTED -> String.format(s.scopeOnlyFormat, settings.selectedPackages.size)
                        AppFilterMode.EXCLUDE_SELECTED -> String.format(s.scopeExcludeFormat, settings.selectedPackages.size)
                    }
                    val filterSummary = if (settings.websiteFilterMode != WebsiteFilterMode.ALL_SITES && settings.customWebsites.isNotEmpty()) {
                        "$appPart · ${s.websitesTitle}: ${settings.customWebsites.size}"
                    } else {
                        appPart
                    }
                    QuickActionRow(
                        title = s.appScopeRow,
                        value = filterSummary,
                        onClick = onOpenApps
                    )
                }
            }

            // One-tap Auto-Setup / Samsung & Xiaomi guide card
            Spacer(modifier = Modifier.height(12.dp))
            Surface(
                modifier = Modifier
                    .fillMaxWidth()
                    .clickable(onClick = if (!isBatteryUnrestricted) onRunAutoSetup else onOpenGuides),
                shape = RoundedCornerShape(16.dp),
                color = OnyxColors.SurfaceCard,
                border = BorderStroke(
                    1.dp,
                    if (!isBatteryUnrestricted) {
                        OnyxColors.ConnectingAmber.copy(alpha = 0.4f)
                    } else {
                        OnyxColors.BorderHairline
                    }
                )
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 16.dp, vertical = 13.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        modifier = Modifier.weight(1f)
                    ) {
                        if (!isBatteryUnrestricted) {
                            Icon(
                                imageVector = Icons.Rounded.AutoFixHigh,
                                contentDescription = null,
                                tint = OnyxColors.ConnectingAmber,
                                modifier = Modifier.size(18.dp)
                            )
                            Spacer(modifier = Modifier.width(10.dp))
                        }
                        Column {
                            Text(
                                text = if (!isBatteryUnrestricted) s.autoSetupTitle else s.deviceGuideTitle,
                                fontSize = 13.sp,
                                fontWeight = FontWeight.Medium,
                                color = if (!isBatteryUnrestricted) OnyxColors.ConnectingAmber else OnyxColors.TextPrimary,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                            Text(
                                text = if (!isBatteryUnrestricted) s.autoSetupSub else s.deviceGuideSub,
                                fontSize = 11.5.sp,
                                color = OnyxColors.TextMuted,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                    }
                    Icon(
                        imageVector = Icons.AutoMirrored.Rounded.KeyboardArrowRight,
                        contentDescription = null,
                        tint = OnyxColors.TextMuted,
                        modifier = Modifier.size(18.dp)
                    )
                }
            }

            Spacer(modifier = Modifier.height(10.dp))
        }
    }
}

@Composable
private fun HeroPowerButton(
    status: TunnelStatus,
    buttonSize: Dp,
    onClick: () -> Unit,
) {
    val s = LocalStrings.current
    val isConnected = status == TunnelStatus.CONNECTED
    val isConnecting = status == TunnelStatus.CONNECTING
    val interactionSource = remember { MutableInteractionSource() }
    val isPressed by interactionSource.collectIsPressedAsState()

    val pressScale by animateFloatAsState(
        targetValue = if (isPressed) 0.91f else 1.0f,
        animationSpec = spring(
            dampingRatio = 0.56f,
            stiffness = Spring.StiffnessMedium
        ),
        label = "heroPressScale"
    )

    // One-shot Start / Stop transition animations (0% idle GPU once settled!)
    var prevStatus by remember { mutableStateOf(status) }
    val ringSweep = remember { Animatable(if (status == TunnelStatus.CONNECTED) 1f else 0f) }
    val startShockwave = remember { Animatable(0f) }
    val stopRipple = remember { Animatable(0f) }
    val bounceScale = remember { Animatable(1f) }

    LaunchedEffect(status) {
        val old = prevStatus
        prevStatus = status
        when {
            status == TunnelStatus.CONNECTED && old != TunnelStatus.CONNECTED -> {
                launch {
                    ringSweep.animateTo(1f, tween(480, easing = FastOutSlowInEasing))
                }
                launch {
                    startShockwave.snapTo(0.01f)
                    startShockwave.animateTo(1f, tween(680, easing = FastOutSlowInEasing))
                    startShockwave.snapTo(0f)
                }
                launch {
                    bounceScale.animateTo(1.055f, tween(160, easing = FastOutSlowInEasing))
                    bounceScale.animateTo(
                        1f,
                        spring(dampingRatio = 0.52f, stiffness = Spring.StiffnessMediumLow)
                    )
                }
            }

            status == TunnelStatus.CONNECTING && old == TunnelStatus.DISCONNECTED -> {
                launch {
                    ringSweep.animateTo(0.35f, tween(320, easing = FastOutSlowInEasing))
                }
                launch {
                    startShockwave.snapTo(0.01f)
                    startShockwave.animateTo(1f, tween(540, easing = FastOutSlowInEasing))
                    startShockwave.snapTo(0f)
                }
            }

            status == TunnelStatus.DISCONNECTED && (old == TunnelStatus.CONNECTED || old == TunnelStatus.CONNECTING) -> {
                launch {
                    ringSweep.animateTo(0f, tween(420, easing = FastOutSlowInEasing))
                }
                launch {
                    stopRipple.snapTo(1f)
                    stopRipple.animateTo(0f, tween(480, easing = FastOutSlowInEasing))
                }
                launch {
                    bounceScale.animateTo(0.95f, tween(130, easing = FastOutSlowInEasing))
                    bounceScale.animateTo(
                        1f,
                        spring(dampingRatio = 0.62f, stiffness = Spring.StiffnessMedium)
                    )
                }
            }

            status == TunnelStatus.ERROR -> {
                launch { ringSweep.animateTo(1f, tween(300)) }
            }
        }
    }

    // Orbiting arc + soft pulse ONLY while connecting (torn down immediately when connected or idle)
    val connectingOrbitDeg: Float
    val connectingAlpha: Float
    if (isConnecting) {
        val infiniteTransition = rememberInfiniteTransition(label = "connectOrbit")
        val deg by infiniteTransition.animateFloat(
            initialValue = 0f,
            targetValue = 360f,
            animationSpec = infiniteRepeatable(
                animation = tween(1050, easing = LinearEasing),
                repeatMode = RepeatMode.Restart
            ),
            label = "orbitDeg"
        )
        val pulse by infiniteTransition.animateFloat(
            initialValue = 0.22f,
            targetValue = 0.06f,
            animationSpec = infiniteRepeatable(
                animation = tween(1150, easing = FastOutSlowInEasing),
                repeatMode = RepeatMode.Reverse
            ),
            label = "pulseAlpha"
        )
        connectingOrbitDeg = deg
        connectingAlpha = pulse
    } else {
        connectingOrbitDeg = 0f
        connectingAlpha = 0f
    }

    val staticHaloAlpha by animateFloatAsState(
        targetValue = when (status) {
            TunnelStatus.CONNECTED -> 0.14f
            TunnelStatus.ERROR -> 0.10f
            else -> 0f
        },
        animationSpec = tween(360),
        label = "heroStaticHaloAlpha"
    )
    val haloAlpha = if (isConnecting) connectingAlpha else staticHaloAlpha

    val accentColor by animateColorAsState(
        targetValue = when (status) {
            TunnelStatus.CONNECTED -> OnyxColors.ActiveEmerald
            TunnelStatus.CONNECTING -> OnyxColors.ConnectingAmber
            TunnelStatus.ERROR -> OnyxColors.ErrorRed
            TunnelStatus.DISCONNECTED -> OnyxColors.TextPrimary
        },
        animationSpec = tween(340),
        label = "heroAccent"
    )

    val centerFillColor by animateColorAsState(
        targetValue = if (isConnected) OnyxColors.ButtonActiveCenter else OnyxColors.SurfaceElevated,
        animationSpec = tween(380),
        label = "heroCenterFill"
    )

    val actionLabel = when {
        isConnected -> s.btnStop
        isConnecting -> s.btnWait
        else -> s.btnStart
    }

    val outerBoxSize = buttonSize + 44.dp
    val haloSize = buttonSize + 14.dp
    val emeraldRingColor = OnyxColors.ActiveEmerald
    val baseHairlineColor = OnyxColors.BorderStrong
    val stopRippleColor = OnyxColors.TextSecondary

    Box(
        modifier = Modifier
            .size(outerBoxSize)
            .graphicsLayer {
                val combined = pressScale * bounceScale.value
                scaleX = combined
                scaleY = combined
            },
        contentAlignment = Alignment.Center
    ) {
        // One-shot Start expanding shockwave & Stop contracting release wave + perimeter ring sweep
        Canvas(modifier = Modifier.fillMaxSize()) {
            val cx = size.width / 2f
            val cy = size.height / 2f
            val btnRadius = buttonSize.toPx() / 2f

            // Expanding emerald shockwave on Start
            val sw = startShockwave.value
            if (sw > 0.005f && sw < 0.995f) {
                val radius = btnRadius * (1.0f + 0.30f * sw)
                val alpha = (1f - sw) * (1f - sw) * 0.65f
                val strokeW = (3.2.dp.toPx() * (1f - sw * 0.72f)).coerceAtLeast(1f)
                drawCircle(
                    color = emeraldRingColor.copy(alpha = alpha),
                    radius = radius,
                    center = Offset(cx, cy),
                    style = Stroke(width = strokeW)
                )
            }

            // Contracting cool release ripple on Stop
            val sr = stopRipple.value
            if (sr > 0.005f) {
                val radius = btnRadius * (0.90f + 0.24f * sr)
                val alpha = sr * 0.40f
                drawCircle(
                    color = stopRippleColor.copy(alpha = alpha),
                    radius = radius,
                    center = Offset(cx, cy),
                    style = Stroke(width = 2.dp.toPx() * sr)
                )
            }
        }

        if (haloAlpha > 0.005f) {
            Box(
                modifier = Modifier
                    .size(haloSize)
                    .clip(CircleShape)
                    .background(accentColor.copy(alpha = haloAlpha))
            )
        }

        Box(
            modifier = Modifier
                .size(buttonSize)
                .clip(CircleShape)
                .background(
                    Brush.radialGradient(
                        colors = listOf(
                            centerFillColor,
                            OnyxColors.SurfaceCard
                        )
                    )
                )
                .semantics {
                    role = Role.Button
                    contentDescription = actionLabel
                }
                .clickable(
                    interactionSource = interactionSource,
                    indication = null,
                    onClick = onClick
                ),
            contentAlignment = Alignment.Center
        ) {
            // Animated perimeter ring: base hairline + smooth Start/Stop sweep + Connecting orbit
            Canvas(modifier = Modifier.fillMaxSize()) {
                val inset = 2.dp.toPx()
                val arcSize = Size(size.width - inset * 2, size.height - inset * 2)
                val topLeft = Offset(inset, inset)

                // Resting hairline border
                drawArc(
                    color = baseHairlineColor,
                    startAngle = 0f,
                    sweepAngle = 360f,
                    useCenter = false,
                    topLeft = topLeft,
                    size = arcSize,
                    style = Stroke(width = 1.25.dp.toPx())
                )

                // Smooth Start lock-in / Stop unwind progress ring
                val sweep = ringSweep.value
                if (sweep > 0.005f && !isConnecting) {
                    drawArc(
                        color = accentColor.copy(alpha = 0.82f),
                        startAngle = -90f,
                        sweepAngle = 360f * sweep,
                        useCenter = false,
                        topLeft = topLeft,
                        size = arcSize,
                        style = Stroke(width = 2.4.dp.toPx(), cap = StrokeCap.Round)
                    )
                }

                // Luminous orbiting arc while connecting
                if (isConnecting) {
                    drawArc(
                        color = accentColor,
                        startAngle = connectingOrbitDeg - 90f,
                        sweepAngle = 115f,
                        useCenter = false,
                        topLeft = topLeft,
                        size = arcSize,
                        style = Stroke(width = 2.6.dp.toPx(), cap = StrokeCap.Round)
                    )
                }
            }

            Column(horizontalAlignment = Alignment.CenterHorizontally) {
                AnimatedContent(
                    targetState = Pair(actionLabel, isConnected),
                    transitionSpec = {
                        val goingActive = targetState.second
                        val enter = slideInVertically(tween(240, easing = FastOutSlowInEasing)) {
                            if (goingActive) it / 2 else -it / 2
                        } + fadeIn(tween(210)) + scaleIn(initialScale = 0.90f, animationSpec = tween(220))
                        val exit = slideOutVertically(tween(170, easing = FastOutSlowInEasing)) {
                            if (goingActive) -it / 2 else it / 2
                        } + fadeOut(tween(140))
                        enter togetherWith exit
                    },
                    label = "heroActionLabel"
                ) { (label, _) ->
                    Text(
                        text = label,
                        fontSize = if (buttonSize < 180.dp) 18.sp else 21.sp,
                        fontWeight = FontWeight.SemiBold,
                        letterSpacing = 3.6.sp,
                        color = accentColor
                    )
                }
            }
        }
    }
}

@Composable
private fun MetricCell(
    label: String,
    value: String,
    highlight: Boolean,
) {
    Column(horizontalAlignment = Alignment.CenterHorizontally) {
        Text(
            text = label,
            fontSize = 10.sp,
            fontFamily = FontFamily.Monospace,
            letterSpacing = 0.8.sp,
            color = OnyxColors.TextMuted
        )
        Spacer(modifier = Modifier.height(4.dp))
        Text(
            text = value,
            fontSize = 12.5.sp,
            fontFamily = FontFamily.Monospace,
            fontWeight = FontWeight.Medium,
            color = if (highlight) OnyxColors.TextPrimary else OnyxColors.TextSecondary,
            maxLines = 1
        )
    }
}

@Composable
private fun QuickActionRow(
    title: String,
    value: String,
    onClick: () -> Unit,
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clickable(onClick = onClick)
            .padding(horizontal = 16.dp, vertical = 14.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween
    ) {
        Text(
            text = title,
            fontSize = 14.sp,
            fontWeight = FontWeight.Medium,
            color = OnyxColors.TextPrimary
        )
        Row(
            verticalAlignment = Alignment.CenterVertically,
            modifier = Modifier.padding(start = 12.dp)
        ) {
            Text(
                text = value,
                fontSize = 12.5.sp,
                color = OnyxColors.TextSecondary,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
            Spacer(modifier = Modifier.width(6.dp))
            Icon(
                imageVector = Icons.AutoMirrored.Rounded.KeyboardArrowRight,
                contentDescription = null,
                tint = OnyxColors.TextMuted,
                modifier = Modifier.size(18.dp)
            )
        }
    }
}

@Composable
private fun MinimalIconButton(
    onClick: () -> Unit,
    contentDescription: String,
    content: @Composable () -> Unit,
) {
    Surface(
        modifier = Modifier.size(36.dp),
        shape = RoundedCornerShape(10.dp),
        color = OnyxColors.SurfaceCard,
        border = BorderStroke(1.dp, OnyxColors.BorderHairline)
    ) {
        IconButton(onClick = onClick) {
            content()
        }
    }
}
