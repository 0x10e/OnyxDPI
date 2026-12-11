package com.onyxdpi.app.ui.components

import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.withTransform
import com.onyxdpi.app.model.TunnelStatus
import com.onyxdpi.app.ui.theme.LocalOnyxPalette

/**
 * Custom Canvas brand mark for the Onyx Prism logo.
 *
 * Geometry matches `ic_launcher_foreground.xml` (top-left & bottom-right chamfered L-chevrons
 * framing a faceted center diamond) and adapts automatically to Dark OLED / Light Minimal.
 *
 * Battery/GPU discipline: [rememberInfiniteTransition] is instantiated ONLY while
 * [status] == [TunnelStatus.CONNECTING] and [animate] is true. Once [TunnelStatus.CONNECTED],
 * the chevrons spring snap-lock into place and remain 100% static (0% idle GPU draw).
 */
@Composable
fun OnyxPrismMark(
    status: TunnelStatus,
    modifier: Modifier = Modifier,
    isPressed: Boolean = false,
    animate: Boolean = true,
    showHalo: Boolean = true,
) {
    val palette = LocalOnyxPalette.current
    val isDark = palette.isDark

    // Connecting breath runs ONLY while actively connecting; disposed immediately on state exit.
    val breathProgress = if (animate && status == TunnelStatus.CONNECTING) {
        val infiniteTransition = rememberInfiniteTransition(label = "prismConnectingBreath")
        val breath by infiniteTransition.animateFloat(
            initialValue = 0f,
            targetValue = 1f,
            animationSpec = infiniteRepeatable(
                animation = tween(durationMillis = 1200, easing = FastOutSlowInEasing),
                repeatMode = RepeatMode.Reverse
            ),
            label = "prismBreath"
        )
        breath
    } else {
        0f
    }

    val pressScale by animateFloatAsState(
        targetValue = if (isPressed) 0.90f else 1.0f,
        animationSpec = spring(
            dampingRatio = 0.65f,
            stiffness = Spring.StiffnessMedium
        ),
        label = "prismPressScale"
    )

    // Crisp low-bounce spring snap-lock when transitioning into CONNECTED.
    val targetChevronExpand = when {
        status == TunnelStatus.CONNECTING && animate -> 0.9f + breathProgress * 1.45f
        status == TunnelStatus.CONNECTED -> 0f
        status == TunnelStatus.ERROR -> 0.55f
        else -> 0.65f
    }
    val chevronExpand by animateFloatAsState(
        targetValue = targetChevronExpand,
        animationSpec = spring(
            dampingRatio = if (status == TunnelStatus.CONNECTED) 0.56f else 0.78f,
            stiffness = Spring.StiffnessMediumLow
        ),
        label = "prismChevronExpand"
    )

    val targetRotation = if (status == TunnelStatus.CONNECTING && animate) {
        -2.5f + breathProgress * 5.5f
    } else {
        0f
    }
    val rotationDeg by animateFloatAsState(
        targetValue = targetRotation,
        animationSpec = spring(
            dampingRatio = 0.68f,
            stiffness = Spring.StiffnessMediumLow
        ),
        label = "prismRotation"
    )

    val targetDiamondScale = when {
        status == TunnelStatus.CONNECTING && animate -> 0.94f + breathProgress * 0.14f
        status == TunnelStatus.CONNECTED -> 1.04f
        status == TunnelStatus.ERROR -> 0.96f
        else -> 0.88f
    }
    val diamondScale by animateFloatAsState(
        targetValue = targetDiamondScale,
        animationSpec = spring(
            dampingRatio = if (status == TunnelStatus.CONNECTED) 0.54f else 0.75f,
            stiffness = Spring.StiffnessMediumLow
        ),
        label = "prismDiamondScale"
    )

    val targetHaloAlpha = when {
        !showHalo -> 0f
        status == TunnelStatus.CONNECTING && animate -> 0.18f + breathProgress * 0.24f
        status == TunnelStatus.CONNECTED -> if (isDark) 0.28f else 0.20f
        status == TunnelStatus.ERROR -> 0.16f
        else -> 0f
    }
    val haloAlpha by animateFloatAsState(
        targetValue = targetHaloAlpha,
        animationSpec = tween(durationMillis = 320),
        label = "prismHaloAlpha"
    )

    val topChevronColor by animateColorAsState(
        targetValue = if (isDark) Color(0xFFF8FAFC) else Color(0xFF0D1017),
        animationSpec = tween(250),
        label = "prismTopChevron"
    )
    val bottomChevronColor by animateColorAsState(
        targetValue = if (isDark) Color(0xFF94A3B8) else Color(0xFF64748B),
        animationSpec = tween(250),
        label = "prismBottomChevron"
    )

    val diamondStartColor by animateColorAsState(
        targetValue = when (status) {
            TunnelStatus.CONNECTED, TunnelStatus.CONNECTING ->
                if (isDark) Color(0xFF34D399) else Color(0xFF10B981)
            TunnelStatus.ERROR -> Color(0xFFF87171)
            TunnelStatus.DISCONNECTED ->
                if (isDark) Color(0xFF475569) else Color(0xFF94A3B8)
        },
        animationSpec = tween(320),
        label = "prismDiamondStart"
    )
    val diamondEndColor by animateColorAsState(
        targetValue = when (status) {
            TunnelStatus.CONNECTED, TunnelStatus.CONNECTING ->
                if (isDark) Color(0xFF059669) else Color(0xFF047857)
            TunnelStatus.ERROR -> Color(0xFFDC2626)
            TunnelStatus.DISCONNECTED ->
                if (isDark) Color(0xFF334155) else Color(0xFF64748B)
        },
        animationSpec = tween(320),
        label = "prismDiamondEnd"
    )
    val haloColor by animateColorAsState(
        targetValue = when (status) {
            TunnelStatus.ERROR -> palette.errorRed
            else -> palette.activeEmerald
        },
        animationSpec = tween(320),
        label = "prismHaloColor"
    )

    val topPath = remember { Path() }
    val bottomPath = remember { Path() }
    val diamondPath = remember { Path() }
    val facetPath = remember { Path() }

    Canvas(modifier = modifier) {
        val minDim = size.minDimension
        if (minDim <= 0f) return@Canvas

        // 54-unit virtual viewport centered on the 46.4-unit prism mark leaves safe breathing margin
        val unit = minDim / 54f
        val cx = size.width * 0.5f
        val cy = size.height * 0.5f
        val center = Offset(cx, cy)
        val strokePx = 6.4f * unit
        val expandPx = chevronExpand * unit

        withTransform({
            scale(scaleX = pressScale, scaleY = pressScale, pivot = center)
        }) {
            if (haloAlpha > 0.01f) {
                val haloRadius = 24f * unit
                drawCircle(
                    brush = Brush.radialGradient(
                        colors = listOf(
                            haloColor.copy(alpha = haloAlpha),
                            haloColor.copy(alpha = haloAlpha * 0.35f),
                            Color.Transparent
                        ),
                        center = center,
                        radius = haloRadius
                    ),
                    radius = haloRadius,
                    center = center
                )
            }

            withTransform({
                rotate(degrees = rotationDeg, pivot = center)
            }) {
                // Top-left rounded L-chevron
                topPath.rewind()
                topPath.moveTo(cx - 20f * unit - expandPx, cy + 9f * unit - expandPx)
                topPath.lineTo(cx - 20f * unit - expandPx, cy - 7f * unit - expandPx)
                topPath.cubicTo(
                    cx - 20f * unit - expandPx, cy - 14.2f * unit - expandPx,
                    cx - 14.2f * unit - expandPx, cy - 20f * unit - expandPx,
                    cx - 7f * unit - expandPx, cy - 20f * unit - expandPx
                )
                topPath.lineTo(cx + 9f * unit - expandPx, cy - 20f * unit - expandPx)

                drawPath(
                    path = topPath,
                    color = topChevronColor,
                    style = Stroke(
                        width = strokePx,
                        cap = StrokeCap.Round,
                        join = StrokeJoin.Round
                    )
                )

                // Bottom-right rounded L-chevron
                bottomPath.rewind()
                bottomPath.moveTo(cx + 20f * unit + expandPx, cy - 9f * unit + expandPx)
                bottomPath.lineTo(cx + 20f * unit + expandPx, cy + 7f * unit + expandPx)
                bottomPath.cubicTo(
                    cx + 20f * unit + expandPx, cy + 14.2f * unit + expandPx,
                    cx + 14.2f * unit + expandPx, cy + 20f * unit + expandPx,
                    cx + 7f * unit + expandPx, cy + 20f * unit + expandPx
                )
                bottomPath.lineTo(cx - 9f * unit + expandPx, cy + 20f * unit + expandPx)

                drawPath(
                    path = bottomPath,
                    color = bottomChevronColor,
                    style = Stroke(
                        width = strokePx,
                        cap = StrokeCap.Round,
                        join = StrokeJoin.Round
                    )
                )
            }

            // Center faceted diamond
            val d = 10.5f * unit * diamondScale
            diamondPath.rewind()
            diamondPath.moveTo(cx, cy - d)
            diamondPath.lineTo(cx + d, cy)
            diamondPath.lineTo(cx, cy + d)
            diamondPath.lineTo(cx - d, cy)
            diamondPath.close()

            drawPath(
                path = diamondPath,
                brush = Brush.linearGradient(
                    colors = listOf(diamondStartColor, diamondEndColor),
                    start = Offset(cx - d, cy - d),
                    end = Offset(cx + d, cy + d)
                )
            )

            // Top-right specular highlight facet on diamond
            val facetAlpha = if (status == TunnelStatus.DISCONNECTED) 0.20f else 0.30f
            facetPath.rewind()
            facetPath.moveTo(cx, cy - d)
            facetPath.lineTo(cx + d, cy)
            facetPath.lineTo(cx, cy)
            facetPath.close()

            drawPath(
                path = facetPath,
                color = Color.White.copy(alpha = facetAlpha)
            )
        }
    }
}
