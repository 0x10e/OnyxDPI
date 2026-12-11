package com.onyxdpi.app.ui.theme

import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Typography
import androidx.compose.material3.darkColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.sp

object OnyxColors {
    val PureBlack = Color(0xFF000000)
    val SurfaceCard = Color(0xFF0B0B0E)
    val SurfaceElevated = Color(0xFF121217)
    val BorderHairline = Color(0xFF1D1D24)
    val BorderStrong = Color(0xFF2D2D38)

    val TextPrimary = Color(0xFFF5F7FA)
    val TextSecondary = Color(0xFF8A8F9B)
    val TextMuted = Color(0xFF575B66)

    val ActiveEmerald = Color(0xFF10B981)
    val ActiveEmeraldDim = Color(0xFF06291E)
    val ConnectingAmber = Color(0xFFF59E0B)
    val ErrorRed = Color(0xFFEF4444)
    val ErrorRedDim = Color(0xFF2A0C0F)
}

private val OnyxDarkColorScheme = darkColorScheme(
    primary = OnyxColors.TextPrimary,
    onPrimary = OnyxColors.PureBlack,
    secondary = OnyxColors.ActiveEmerald,
    onSecondary = OnyxColors.PureBlack,
    background = OnyxColors.PureBlack,
    onBackground = OnyxColors.TextPrimary,
    surface = OnyxColors.SurfaceCard,
    onSurface = OnyxColors.TextPrimary,
    surfaceVariant = OnyxColors.SurfaceElevated,
    onSurfaceVariant = OnyxColors.TextSecondary,
    outline = OnyxColors.BorderHairline,
    error = OnyxColors.ErrorRed,
    onError = OnyxColors.TextPrimary,
)

private val OnyxTypography = Typography(
    headlineMedium = TextStyle(
        fontFamily = FontFamily.SansSerif,
        fontWeight = FontWeight.SemiBold,
        fontSize = 24.sp,
        letterSpacing = (-0.3).sp,
        color = OnyxColors.TextPrimary,
    ),
    titleMedium = TextStyle(
        fontFamily = FontFamily.SansSerif,
        fontWeight = FontWeight.Medium,
        fontSize = 15.sp,
        letterSpacing = 0.sp,
        color = OnyxColors.TextPrimary,
    ),
    bodyMedium = TextStyle(
        fontFamily = FontFamily.SansSerif,
        fontWeight = FontWeight.Normal,
        fontSize = 14.sp,
        lineHeight = 20.sp,
        color = OnyxColors.TextSecondary,
    ),
    labelMedium = TextStyle(
        fontFamily = FontFamily.SansSerif,
        fontWeight = FontWeight.Medium,
        fontSize = 12.sp,
        letterSpacing = 0.5.sp,
        color = OnyxColors.TextSecondary,
    ),
    labelSmall = TextStyle(
        fontFamily = FontFamily.Monospace,
        fontWeight = FontWeight.Medium,
        fontSize = 11.sp,
        letterSpacing = 0.6.sp,
        color = OnyxColors.TextMuted,
    )
)

@Composable
fun OnyxDpiTheme(content: @Composable () -> Unit) {
    MaterialTheme(
        colorScheme = OnyxDarkColorScheme,
        typography = OnyxTypography,
        content = content
    )
}
