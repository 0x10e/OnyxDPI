package com.onyxdpi.app.ui.theme

import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Typography
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.sp
import com.onyxdpi.app.model.AppThemeMode

@Immutable
data class OnyxPalette(
    val isDark: Boolean,
    val background: Color,
    val surfaceCard: Color,
    val surfaceElevated: Color,
    val dockSurface: Color,
    val borderHairline: Color,
    val borderStrong: Color,
    val textPrimary: Color,
    val textSecondary: Color,
    val textMuted: Color,
    val activeEmerald: Color,
    val activeEmeraldDim: Color,
    val connectingAmber: Color,
    val errorRed: Color,
    val errorRedDim: Color,
    val buttonActiveCenter: Color,
    val onAccent: Color,
)

val DarkOnyxPalette = OnyxPalette(
    isDark = true,
    background = Color(0xFF000000),
    surfaceCard = Color(0xFF0B0B0E),
    surfaceElevated = Color(0xFF14141A),
    dockSurface = Color(0xFF0E0E13),
    borderHairline = Color(0xFF1D1D24),
    borderStrong = Color(0xFF2D2D38),
    textPrimary = Color(0xFFF5F7FA),
    textSecondary = Color(0xFF8A8F9B),
    textMuted = Color(0xFF5A5E69),
    activeEmerald = Color(0xFF10B981),
    activeEmeraldDim = Color(0xFF06291E),
    connectingAmber = Color(0xFFF59E0B),
    errorRed = Color(0xFFEF4444),
    errorRedDim = Color(0xFF2A0C0F),
    buttonActiveCenter = Color(0xFF0A1F18),
    onAccent = Color(0xFF000000),
)

val LightOnyxPalette = OnyxPalette(
    isDark = false,
    background = Color(0xFFF6F7FA),
    surfaceCard = Color(0xFFFFFFFF),
    surfaceElevated = Color(0xFFEEF1F6),
    dockSurface = Color(0xFFFFFFFF),
    borderHairline = Color(0xFFE3E7F0),
    borderStrong = Color(0xFFCBD2E0),
    textPrimary = Color(0xFF0D1017),
    textSecondary = Color(0xFF535B6B),
    textMuted = Color(0xFF7D8596),
    activeEmerald = Color(0xFF059669),
    activeEmeraldDim = Color(0xFFD9F7EB),
    connectingAmber = Color(0xFFD97706),
    errorRed = Color(0xFFDC2626),
    errorRedDim = Color(0xFFFEE2E2),
    buttonActiveCenter = Color(0xFFE6FBF2),
    onAccent = Color(0xFFFFFFFF),
)

val LocalOnyxPalette = staticCompositionLocalOf { DarkOnyxPalette }

/**
 * Dynamic Composable accessor so every screen automatically adapts to Dark OLED / Light Minimal.
 */
object OnyxColors {
    val PureBlack: Color @Composable get() = LocalOnyxPalette.current.background
    val SurfaceCard: Color @Composable get() = LocalOnyxPalette.current.surfaceCard
    val SurfaceElevated: Color @Composable get() = LocalOnyxPalette.current.surfaceElevated
    val DockSurface: Color @Composable get() = LocalOnyxPalette.current.dockSurface
    val BorderHairline: Color @Composable get() = LocalOnyxPalette.current.borderHairline
    val BorderStrong: Color @Composable get() = LocalOnyxPalette.current.borderStrong
    val TextPrimary: Color @Composable get() = LocalOnyxPalette.current.textPrimary
    val TextSecondary: Color @Composable get() = LocalOnyxPalette.current.textSecondary
    val TextMuted: Color @Composable get() = LocalOnyxPalette.current.textMuted
    val ActiveEmerald: Color @Composable get() = LocalOnyxPalette.current.activeEmerald
    val ActiveEmeraldDim: Color @Composable get() = LocalOnyxPalette.current.activeEmeraldDim
    val ConnectingAmber: Color @Composable get() = LocalOnyxPalette.current.connectingAmber
    val ErrorRed: Color @Composable get() = LocalOnyxPalette.current.errorRed
    val ErrorRedDim: Color @Composable get() = LocalOnyxPalette.current.errorRedDim
    val ButtonActiveCenter: Color @Composable get() = LocalOnyxPalette.current.buttonActiveCenter
    val OnAccent: Color @Composable get() = LocalOnyxPalette.current.onAccent
}

private fun onyxTypography(palette: OnyxPalette) = Typography(
    headlineMedium = TextStyle(
        fontFamily = FontFamily.SansSerif,
        fontWeight = FontWeight.SemiBold,
        fontSize = 24.sp,
        letterSpacing = (-0.3).sp,
        color = palette.textPrimary,
    ),
    titleMedium = TextStyle(
        fontFamily = FontFamily.SansSerif,
        fontWeight = FontWeight.Medium,
        fontSize = 15.sp,
        color = palette.textPrimary,
    ),
    bodyMedium = TextStyle(
        fontFamily = FontFamily.SansSerif,
        fontWeight = FontWeight.Normal,
        fontSize = 14.sp,
        lineHeight = 20.sp,
        color = palette.textSecondary,
    ),
    labelMedium = TextStyle(
        fontFamily = FontFamily.SansSerif,
        fontWeight = FontWeight.Medium,
        fontSize = 12.sp,
        letterSpacing = 0.5.sp,
        color = palette.textSecondary,
    ),
    labelSmall = TextStyle(
        fontFamily = FontFamily.Monospace,
        fontWeight = FontWeight.Medium,
        fontSize = 11.sp,
        letterSpacing = 0.6.sp,
        color = palette.textMuted,
    )
)

@Composable
fun isOnyxDark(mode: AppThemeMode): Boolean = when (mode) {
    AppThemeMode.SYSTEM -> isSystemInDarkTheme()
    AppThemeMode.DARK -> true
    AppThemeMode.LIGHT -> false
}

@Composable
fun OnyxDpiTheme(
    themeMode: AppThemeMode = AppThemeMode.SYSTEM,
    content: @Composable () -> Unit,
) {
    val dark = isOnyxDark(themeMode)
    val palette = if (dark) DarkOnyxPalette else LightOnyxPalette
    val colorScheme = if (dark) {
        darkColorScheme(
            primary = palette.textPrimary,
            onPrimary = palette.background,
            secondary = palette.activeEmerald,
            onSecondary = palette.onAccent,
            background = palette.background,
            onBackground = palette.textPrimary,
            surface = palette.surfaceCard,
            onSurface = palette.textPrimary,
            surfaceVariant = palette.surfaceElevated,
            onSurfaceVariant = palette.textSecondary,
            outline = palette.borderHairline,
            error = palette.errorRed,
            onError = palette.onAccent,
        )
    } else {
        lightColorScheme(
            primary = palette.textPrimary,
            onPrimary = palette.surfaceCard,
            secondary = palette.activeEmerald,
            onSecondary = palette.onAccent,
            background = palette.background,
            onBackground = palette.textPrimary,
            surface = palette.surfaceCard,
            onSurface = palette.textPrimary,
            surfaceVariant = palette.surfaceElevated,
            onSurfaceVariant = palette.textSecondary,
            outline = palette.borderHairline,
            error = palette.errorRed,
            onError = palette.onAccent,
        )
    }

    CompositionLocalProvider(LocalOnyxPalette provides palette) {
        MaterialTheme(
            colorScheme = colorScheme,
            typography = onyxTypography(palette),
            content = content
        )
    }
}
