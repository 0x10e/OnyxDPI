package com.onyxdpi.app.ui

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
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
import androidx.compose.material.icons.rounded.AutoFixHigh
import androidx.compose.material.icons.rounded.ChevronRight
import androidx.compose.material.icons.rounded.NotificationsActive
import androidx.compose.material.icons.rounded.NotificationsOff
import androidx.compose.material.icons.rounded.PowerSettingsNew
import androidx.compose.material.icons.rounded.Shield
import androidx.compose.material.icons.rounded.SystemUpdate
import androidx.compose.material.icons.rounded.WarningAmber
import androidx.compose.material.icons.rounded.Wifi
import androidx.compose.material.icons.rounded.SignalCellularAlt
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
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.scale
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.onyxdpi.app.model.AppFilterMode
import com.onyxdpi.app.model.OnyxSettings
import com.onyxdpi.app.model.TunnelState
import com.onyxdpi.app.model.TunnelStatus
import com.onyxdpi.app.ui.theme.OnyxColors
import com.onyxdpi.app.util.ActiveNetworkType
import com.onyxdpi.app.util.Formatters
import kotlinx.coroutines.delay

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
    val isConnected = tunnelState.status == TunnelStatus.CONNECTED
    val isConnecting = tunnelState.status == TunnelStatus.CONNECTING

    var elapsedMs by remember { mutableLongStateOf(0L) }
    LaunchedEffect(isConnected, tunnelState.stats.connectedSinceEpochMs) {
        if (isConnected && tunnelState.stats.connectedSinceEpochMs > 0L) {
            while (true) {
                elapsedMs = (System.currentTimeMillis() - tunnelState.stats.connectedSinceEpochMs).coerceAtLeast(0L)
                delay(1000L)
            }
        } else {
            elapsedMs = 0L
        }
    }

    val statusDotColor by animateColorAsState(
        targetValue = when (tunnelState.status) {
            TunnelStatus.CONNECTED -> OnyxColors.ActiveEmerald
            TunnelStatus.CONNECTING -> OnyxColors.ConnectingAmber
            TunnelStatus.ERROR -> OnyxColors.ErrorRed
            TunnelStatus.DISCONNECTED -> OnyxColors.TextMuted
        },
        animationSpec = tween(300),
        label = "statusDot"
    )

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
            // Minimalist Top Bar with live network badge + Guide shortcut
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Box(
                        modifier = Modifier
                            .size(8.dp)
                            .clip(CircleShape)
                            .background(statusDotColor)
                    )
                    Spacer(modifier = Modifier.width(10.dp))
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
                            Text(
                                text = networkType.label,
                                fontSize = 11.sp,
                                fontFamily = FontFamily.Monospace,
                                color = OnyxColors.TextSecondary
                            )
                        }
                    }

                    MinimalIconButton(
                        onClick = onOpenGuides,
                        contentDescription = "Cihaz ve İkon Rehberi"
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.Shield,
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
                                text = "Yeni sürüm mevcut (${availableUpdateTag.orEmpty()}) · Son sürümü indir",
                                fontSize = 12.5.sp,
                                fontWeight = FontWeight.Medium,
                                color = OnyxColors.ActiveEmerald,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                        Icon(
                            imageVector = Icons.Rounded.ChevronRight,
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
                        TunnelStatus.CONNECTED -> "KORUMA AKTİF · ${Formatters.formatDuration(elapsedMs)}"
                        TunnelStatus.CONNECTING -> "BAĞLANIYOR..."
                        TunnelStatus.ERROR -> "BAĞLANTI HATASI"
                        TunnelStatus.DISCONNECTED -> "HAZIR · YEREL DPI MOTORU"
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
                    isConnected -> "Sunucusuz yerel tünel · Sıfır hız kaybı"
                    isConnecting -> "Şifreli DNS ve paket aşımı hazırlanıyor"
                    else -> "Başlat'a dokunarak erişim engellerini aş"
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
                        label = "İNDİRME",
                        value = if (isConnected) Formatters.formatBytes(tunnelState.stats.rxBytes) else "—",
                        highlight = isConnected
                    )
                    MetricCell(
                        label = "YÜKLEME",
                        value = if (isConnected) Formatters.formatBytes(tunnelState.stats.txBytes) else "—",
                        highlight = isConnected
                    )
                    MetricCell(
                        label = "DoH DNS",
                        value = if (isConnected) tunnelState.stats.dnsQueriesResolved.toString() else "—",
                        highlight = isConnected
                    )
                    MetricCell(
                        label = "QUIC",
                        value = if (isConnected) tunnelState.stats.quicPacketsBlocked.toString() else if (settings.blockQuic) "AÇIK" else "KAPALI",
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
                                    text = "Bildirim Göster",
                                    fontSize = 14.sp,
                                    fontWeight = FontWeight.Medium,
                                    color = OnyxColors.TextPrimary
                                )
                                Text(
                                    text = if (settings.showNotification) {
                                        "Bildirim panelinden tek dokunuşla aç/kapat"
                                    } else {
                                        "Gizli · Hızlı Ayarlar kutucuğu kullanılabilir"
                                    },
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
                        title = "ISS Bypass Profili",
                        value = settings.profile.displayName,
                        onClick = onOpenSettings
                    )

                    HorizontalDivider(color = OnyxColors.BorderHairline, thickness = 1.dp)

                    val filterSummary = when (settings.appFilterMode) {
                        AppFilterMode.ALL_APPS -> "Tüm Uygulamalar"
                        AppFilterMode.ONLY_SELECTED -> "Sadece ${settings.selectedPackages.size} uygulama"
                        AppFilterMode.EXCLUDE_SELECTED -> "${settings.selectedPackages.size} uygulama hariç"
                    }
                    QuickActionRow(
                        title = "Uygulama Kapsamı",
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
                                text = if (!isBatteryUnrestricted) {
                                    "Tek Dokunuşla Otomatik Ayarla"
                                } else {
                                    "Cihaz Koruması & VPN İkonu Rehberi"
                                },
                                fontSize = 13.sp,
                                fontWeight = FontWeight.Medium,
                                color = if (!isBatteryUnrestricted) OnyxColors.ConnectingAmber else OnyxColors.TextPrimary,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                            Text(
                                text = if (!isBatteryUnrestricted) {
                                    "En iyi Türkiye profili, şifreli DoH ve pil korumasını uygula"
                                } else {
                                    "Samsung Good Lock / Xiaomi AutoStart & ADB"
                                },
                                fontSize = 11.5.sp,
                                color = OnyxColors.TextMuted,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                    }
                    Icon(
                        imageVector = Icons.Rounded.ChevronRight,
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
    val isConnected = status == TunnelStatus.CONNECTED
    val isConnecting = status == TunnelStatus.CONNECTING

    val infiniteTransition = rememberInfiniteTransition(label = "powerPulse")
    val pulseScale by infiniteTransition.animateFloat(
        initialValue = 1.0f,
        targetValue = 1.07f,
        animationSpec = infiniteRepeatable(
            animation = tween(1900, easing = FastOutSlowInEasing),
            repeatMode = RepeatMode.Reverse
        ),
        label = "pulseScale"
    )
    val pulseAlpha by infiniteTransition.animateFloat(
        initialValue = 0.24f,
        targetValue = 0.05f,
        animationSpec = infiniteRepeatable(
            animation = tween(1900, easing = FastOutSlowInEasing),
            repeatMode = RepeatMode.Reverse
        ),
        label = "pulseAlpha"
    )

    val accentColor by animateColorAsState(
        targetValue = when (status) {
            TunnelStatus.CONNECTED -> OnyxColors.ActiveEmerald
            TunnelStatus.CONNECTING -> OnyxColors.ConnectingAmber
            TunnelStatus.ERROR -> OnyxColors.ErrorRed
            TunnelStatus.DISCONNECTED -> OnyxColors.TextPrimary
        },
        animationSpec = tween(350),
        label = "heroAccent"
    )

    val ringBorderColor by animateColorAsState(
        targetValue = when (status) {
            TunnelStatus.CONNECTED -> OnyxColors.ActiveEmerald.copy(alpha = 0.7f)
            TunnelStatus.CONNECTING -> OnyxColors.ConnectingAmber.copy(alpha = 0.7f)
            TunnelStatus.ERROR -> OnyxColors.ErrorRed.copy(alpha = 0.65f)
            TunnelStatus.DISCONNECTED -> OnyxColors.BorderStrong
        },
        animationSpec = tween(350),
        label = "ringBorder"
    )

    val outerBoxSize = buttonSize + 28.dp
    val haloSize = buttonSize + 12.dp

    Box(
        modifier = Modifier.size(outerBoxSize),
        contentAlignment = Alignment.Center
    ) {
        if (isConnected || isConnecting) {
            Box(
                modifier = Modifier
                    .size(haloSize)
                    .scale(pulseScale)
                    .clip(CircleShape)
                    .background(accentColor.copy(alpha = pulseAlpha))
            )
        }

        Box(
            modifier = Modifier
                .size(buttonSize)
                .clip(CircleShape)
                .background(
                    Brush.radialGradient(
                        colors = listOf(
                            if (isConnected) Color(0xFF0A1F18) else OnyxColors.SurfaceElevated,
                            OnyxColors.PureBlack
                        )
                    )
                )
                .border(
                    width = if (isConnected || isConnecting) 2.dp else 1.25.dp,
                    color = ringBorderColor,
                    shape = CircleShape
                )
                .clickable(
                    interactionSource = remember { MutableInteractionSource() },
                    indication = null,
                    onClick = onClick
                ),
            contentAlignment = Alignment.Center
        ) {
            Column(horizontalAlignment = Alignment.CenterHorizontally) {
                Icon(
                    imageVector = Icons.Rounded.PowerSettingsNew,
                    contentDescription = if (isConnected) "Durdur" else "Başlat",
                    tint = accentColor,
                    modifier = Modifier.size(if (buttonSize < 180.dp) 42.dp else 48.dp)
                )
                Spacer(modifier = Modifier.height(8.dp))
                Text(
                    text = when {
                        isConnected -> "DURDUR"
                        isConnecting -> "BEKLEYİN"
                        else -> "BAŞLAT"
                    },
                    fontSize = 13.5.sp,
                    fontWeight = FontWeight.SemiBold,
                    letterSpacing = 2.6.sp,
                    color = accentColor
                )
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
                imageVector = Icons.Rounded.ChevronRight,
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
