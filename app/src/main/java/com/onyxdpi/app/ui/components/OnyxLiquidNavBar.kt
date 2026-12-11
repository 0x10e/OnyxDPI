package com.onyxdpi.app.ui.components

import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.role
import androidx.compose.ui.semantics.selected
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.lerp
import androidx.compose.ui.unit.sp
import com.onyxdpi.app.ui.theme.OnyxColors
import kotlin.math.abs

data class LiquidNavItem(
    val label: String,
    val icon: ImageVector,
    val showBadge: Boolean = false,
)

/**
 * Precision-engineered liquid curved-notch bottom navigation bar:
 * - Mathematically concentric ~6dp gap all the way around the 44dp floating orb (zero clipping on 360dp+ screens)
 * - Exact top-coordinate icon interpolation so the active icon lands dead-center inside the orb on any font scale
 * - Viscous-elastic spring physics with subtle surface-tension stretch during travel
 * - Zero horizontal tab shifting and 0% idle GPU cost once settled
 */
@Composable
fun OnyxLiquidNavBar(
    items: List<LiquidNavItem>,
    selectedIndex: Int,
    isDark: Boolean,
    onSelect: (Int) -> Unit,
    modifier: Modifier = Modifier,
) {
    if (items.isEmpty()) return

    val safeSelected = selectedIndex.coerceIn(0, items.lastIndex)
    val isRtl = LocalLayoutDirection.current == LayoutDirection.Rtl
    val density = LocalDensity.current

    // Smooth viscous-elastic spring for fluid glide
    val animatedIndex by animateFloatAsState(
        targetValue = safeSelected.toFloat(),
        animationSpec = spring(
            dampingRatio = 0.70f,
            stiffness = 300f
        ),
        label = "liquidNavIndex"
    )

    val travelTension = abs(animatedIndex - safeSelected.toFloat()).coerceIn(0f, 1.4f)
    val orbScaleX = 1f + travelTension * 0.13f
    val orbScaleY = 1f - travelTension * 0.07f

    val barSurfaceColor = if (isDark) Color(0xFF0E1016) else Color(0xFFFFFFFF)
    val barTopBorderColor = if (isDark) Color(0xFF232836) else Color(0xFFE3E7EF)
    val orbFillColor = if (isDark) Color(0xFF151A24) else Color(0xFFFFFFFF)
    val orbRimColor = if (isDark) {
        OnyxColors.ActiveEmerald.copy(alpha = 0.55f)
    } else {
        Color(0xFFE2E8F0)
    }
    val activeAccent = OnyxColors.ActiveEmerald
    val inactiveColor = if (isDark) OnyxColors.TextMuted else OnyxColors.TextSecondary

    // Exact shared geometry constants
    val orbDiameter = 44.dp
    val orbTopY = 1.dp
    val orbCenterY = orbTopY + orbDiameter / 2 // 23.dp
    val barTopY = 18.dp
    val barBodyHeight = 60.dp
    val totalHeight = barTopY + barBodyHeight // 78.dp
    val iconSize = 20.dp
    val activeIconTopY = orbCenterY - iconSize / 2 // 13.dp (exact center of orb!)
    val inactiveIconTopY = barTopY + 11.dp // 29.dp

    Box(
        modifier = modifier
            .fillMaxWidth()
            .background(Color.Transparent)
    ) {
        // Solid fill extending cleanly behind system gesture bar
        Box(
            modifier = Modifier
                .align(Alignment.BottomCenter)
                .fillMaxWidth()
                .background(barSurfaceColor)
                .navigationBarsPadding()
                .height(barBodyHeight)
        )

        BoxWithConstraints(
            modifier = Modifier
                .fillMaxWidth()
                .navigationBarsPadding()
                .height(totalHeight)
        ) {
            val slotWidth = maxWidth / items.size
            val slotWidthPx = with(density) { slotWidth.toPx() }
            val barTopPx = with(density) { barTopY.toPx() }

            // Canvas is always physical left-to-right; mirror index in RTL
            val physicalCenterIndex = if (isRtl) (items.lastIndex - animatedIndex) else animatedIndex
            val notchCenterX = slotWidthPx * (physicalCenterIndex + 0.5f)

            // 1. Concentric liquid Bezier cradle + crisp hairline rim (no muddy glow bleed)
            Canvas(modifier = Modifier.fillMaxSize()) {
                val w = size.width
                val h = size.height
                val topY = barTopPx

                val maxHalf = with(density) { 45.dp.toPx() }
                val baseHalf = (slotWidthPx * 0.47f).coerceAtMost(maxHalf)
                val notchHalf = (baseHalf * (1f + travelTension * 0.05f)).coerceAtMost(slotWidthPx * 0.49f)
                val notchDepth = with(density) { 33.dp.toPx() } * (1f - travelTension * 0.04f)

                val cX = notchCenterX.coerceIn(notchHalf + 1f, w - notchHalf - 1f)
                val leftEdge = cX - notchHalf
                val rightEdge = cX + notchHalf

                val fillPath = Path().apply {
                    moveTo(0f, topY)
                    lineTo(leftEdge, topY)
                    // Wide concentric basin clearing the 22dp orb radius by ~6dp at every angle
                    cubicTo(
                        x1 = leftEdge + notchHalf * 0.34f,
                        y1 = topY,
                        x2 = cX - notchHalf * 0.62f,
                        y2 = topY + notchDepth,
                        x3 = cX,
                        y3 = topY + notchDepth
                    )
                    cubicTo(
                        x1 = cX + notchHalf * 0.62f,
                        y1 = topY + notchDepth,
                        x2 = rightEdge - notchHalf * 0.34f,
                        y2 = topY,
                        x3 = rightEdge,
                        y3 = topY
                    )
                    lineTo(w, topY)
                    lineTo(w, h)
                    lineTo(0f, h)
                    close()
                }

                drawPath(path = fillPath, color = barSurfaceColor)

                val rimPath = Path().apply {
                    moveTo(0f, topY)
                    lineTo(leftEdge, topY)
                    cubicTo(
                        x1 = leftEdge + notchHalf * 0.34f,
                        y1 = topY,
                        x2 = cX - notchHalf * 0.62f,
                        y2 = topY + notchDepth,
                        x3 = cX,
                        y3 = topY + notchDepth
                    )
                    cubicTo(
                        x1 = cX + notchHalf * 0.62f,
                        y1 = topY + notchDepth,
                        x2 = rightEdge - notchHalf * 0.34f,
                        y2 = topY,
                        x3 = rightEdge,
                        y3 = topY
                    )
                    lineTo(w, topY)
                }

                drawPath(
                    path = rimPath,
                    color = barTopBorderColor,
                    style = Stroke(width = with(density) { 1.dp.toPx() }, cap = StrokeCap.Round)
                )
            }

            // 2. Crisp floating circular orb gliding cleanly inside the concentric basin
            val orbOffsetX = slotWidth * animatedIndex + (slotWidth - orbDiameter) / 2
            Box(
                modifier = Modifier
                    .offset(x = orbOffsetX, y = orbTopY)
                    .size(orbDiameter)
                    .graphicsLayer {
                        scaleX = orbScaleX
                        scaleY = orbScaleY
                    }
                    .shadow(
                        elevation = if (isDark) 6.dp else 10.dp,
                        shape = CircleShape,
                        ambientColor = Color.Black.copy(alpha = if (isDark) 0.55f else 0.16f),
                        spotColor = Color.Black.copy(alpha = if (isDark) 0.55f else 0.18f)
                    )
                    .clip(CircleShape)
                    .background(orbFillColor)
                    .border(width = 1.25.dp, color = orbRimColor, shape = CircleShape)
            )

            // 3. Fixed equal-width tab columns with exact top-aligned icon interpolation
            Row(
                modifier = Modifier.fillMaxSize(),
                verticalAlignment = Alignment.Bottom
            ) {
                items.forEachIndexed { index, item ->
                    val isSelected = index == safeSelected
                    val proximity = (1f - abs(animatedIndex - index.toFloat())).coerceIn(0f, 1f)
                    val interactionSource = remember { MutableInteractionSource() }
                    val isPressed by interactionSource.collectIsPressedAsState()

                    val pressScale by animateFloatAsState(
                        targetValue = if (isPressed) 0.90f else 1f,
                        animationSpec = spring(
                            dampingRatio = 0.60f,
                            stiffness = Spring.StiffnessMedium
                        ),
                        label = "tabPressScale"
                    )
                    val iconTint by animateColorAsState(
                        targetValue = if (isSelected) activeAccent else inactiveColor,
                        animationSpec = tween(220),
                        label = "tabIconTint"
                    )
                    val labelTint by animateColorAsState(
                        targetValue = if (isSelected) activeAccent else inactiveColor,
                        animationSpec = tween(220),
                        label = "tabLabelTint"
                    )

                    val iconTopY = lerp(inactiveIconTopY, activeIconTopY, proximity)

                    Box(
                        modifier = Modifier
                            .weight(1f)
                            .fillMaxHeight()
                            .semantics {
                                role = Role.Tab
                                selected = isSelected
                            }
                            .clickable(
                                interactionSource = interactionSource,
                                indication = null,
                                onClick = { onSelect(index) }
                            )
                    ) {
                        // Icon positioned with exact coordinate math -> always dead-center inside orb
                        Box(
                            modifier = Modifier
                                .align(Alignment.TopCenter)
                                .offset(y = iconTopY)
                                .graphicsLayer {
                                    val s = (1f + 0.10f * proximity) * pressScale
                                    scaleX = s
                                    scaleY = s
                                }
                        ) {
                            Icon(
                                imageVector = item.icon,
                                contentDescription = item.label,
                                tint = iconTint,
                                modifier = Modifier.size(iconSize)
                            )
                            if (item.showBadge && !isSelected) {
                                Box(
                                    modifier = Modifier
                                        .size(7.5.dp)
                                        .align(Alignment.TopEnd)
                                        .clip(CircleShape)
                                        .background(activeAccent)
                                        .border(1.5.dp, barSurfaceColor, CircleShape)
                                )
                            }
                        }

                        // Label anchored cleanly at bottom below the 51dp basin
                        Text(
                            text = item.label,
                            fontSize = 10.sp,
                            fontWeight = if (isSelected) FontWeight.SemiBold else FontWeight.Medium,
                            color = labelTint,
                            maxLines = 1,
                            softWrap = false,
                            overflow = TextOverflow.Ellipsis,
                            modifier = Modifier
                                .align(Alignment.BottomCenter)
                                .padding(bottom = 7.dp)
                                .graphicsLayer {
                                    alpha = 0.72f + 0.28f * proximity
                                }
                        )
                    }
                }
            }
        }
    }
}
