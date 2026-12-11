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
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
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
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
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
import androidx.compose.ui.unit.sp
import com.onyxdpi.app.ui.theme.OnyxColors
import kotlin.math.abs

data class LiquidNavItem(
    val label: String,
    val icon: ImageVector,
    val showBadge: Boolean = false,
)

/**
 * Fluid curved-notch bottom navigation bar inspired by floating-orb liquid docks:
 * - 4 fixed equal-width slots (zero horizontal tab shifting on any screen size)
 * - Viscous-elastic spring-driven concave Bezier cradle carved smoothly along the top edge
 * - Floating circular orb gliding inside the cradle with subtle liquid stretch during motion
 * - Zero idle GPU cost: springs settle completely with no infinite transitions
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

    // Viscous-elastic liquid spring for fluid glide + subtle overshoot settle
    val animatedIndex by animateFloatAsState(
        targetValue = safeSelected.toFloat(),
        animationSpec = spring(
            dampingRatio = 0.66f,
            stiffness = 290f
        ),
        label = "liquidNavIndex"
    )

    // Measure live motion travel to create subtle liquid surface-tension stretch
    val travelTension = abs(animatedIndex - safeSelected.toFloat()).coerceIn(0f, 1.5f)
    val orbScaleX = 1f + travelTension * 0.14f
    val orbScaleY = 1f - travelTension * 0.08f

    val barSurfaceColor = if (isDark) Color(0xFF0E1016) else Color(0xFFFFFFFF)
    val barTopBorderColor = if (isDark) Color(0xFF232836) else Color(0xFFE2E6EE)
    val orbFillColor = if (isDark) Color(0xFF151B26) else Color(0xFFFFFFFF)
    val orbRimColor = if (isDark) {
        OnyxColors.ActiveEmerald.copy(alpha = 0.42f)
    } else {
        OnyxColors.ActiveEmerald.copy(alpha = 0.28f)
    }
    val activeAccent = OnyxColors.ActiveEmerald
    val inactiveColor = if (isDark) OnyxColors.TextMuted else OnyxColors.TextSecondary

    val orbDiameter = 48.dp
    val topOverhang = 20.dp
    val barBodyHeight = 64.dp
    val totalHeight = topOverhang + barBodyHeight

    Box(
        modifier = modifier
            .fillMaxWidth()
            .background(Color.Transparent)
    ) {
        // Solid bottom extension behind system navigation bar gestures/buttons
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
            val topOverhangPx = with(density) { topOverhang.toPx() }
            val barCornerPx = with(density) { 8.dp.toPx() }

            // Canvas coordinates are always physical left-to-right; mirror index in RTL
            val physicalCenterIndex = if (isRtl) (items.lastIndex - animatedIndex) else animatedIndex
            val notchCenterX = slotWidthPx * (physicalCenterIndex + 0.5f)

            // 1. Liquid curved-notch bar background & crisp top hairline
            Canvas(modifier = Modifier.fillMaxSize()) {
                val w = size.width
                val h = size.height
                val topY = topOverhangPx

                val baseNotchHalf = with(density) { 37.dp.toPx() }
                val notchHalf = (baseNotchHalf * (1f + travelTension * 0.08f)).coerceAtMost(slotWidthPx * 0.48f)
                val notchDepth = with(density) { 34.dp.toPx() } * (1f - travelTension * 0.05f)

                val cX = notchCenterX.coerceIn(notchHalf + barCornerPx, w - notchHalf - barCornerPx)
                val leftEdge = cX - notchHalf
                val rightEdge = cX + notchHalf

                val fillPath = Path().apply {
                    moveTo(0f, topY + barCornerPx)
                    quadraticTo(0f, topY, barCornerPx, topY)
                    lineTo(leftEdge, topY)
                    // Smooth S-curve descending into liquid cradle
                    cubicTo(
                        x1 = leftEdge + (cX - leftEdge) * 0.44f,
                        y1 = topY,
                        x2 = cX - notchHalf * 0.46f,
                        y2 = topY + notchDepth,
                        x3 = cX,
                        y3 = topY + notchDepth
                    )
                    // Symmetric S-curve ascending back to top rim
                    cubicTo(
                        x1 = cX + notchHalf * 0.46f,
                        y1 = topY + notchDepth,
                        x2 = rightEdge - (rightEdge - cX) * 0.44f,
                        y2 = topY,
                        x3 = rightEdge,
                        y3 = topY
                    )
                    lineTo(w - barCornerPx, topY)
                    quadraticTo(w, topY, w, topY + barCornerPx)
                    lineTo(w, h)
                    lineTo(0f, h)
                    close()
                }

                // Soft ambient shadow above the curved bar
                drawPath(
                    path = fillPath,
                    brush = Brush.verticalGradient(
                        colors = listOf(
                            Color.Black.copy(alpha = if (isDark) 0.35f else 0.08f),
                            Color.Transparent
                        ),
                        startY = topY - with(density) { 8.dp.toPx() },
                        endY = topY + with(density) { 12.dp.toPx() }
                    )
                )

                drawPath(path = fillPath, color = barSurfaceColor)

                // Top hairline following the liquid curve
                val rimPath = Path().apply {
                    moveTo(0f, topY + barCornerPx)
                    quadraticTo(0f, topY, barCornerPx, topY)
                    lineTo(leftEdge, topY)
                    cubicTo(
                        x1 = leftEdge + (cX - leftEdge) * 0.44f,
                        y1 = topY,
                        x2 = cX - notchHalf * 0.46f,
                        y2 = topY + notchDepth,
                        x3 = cX,
                        y3 = topY + notchDepth
                    )
                    cubicTo(
                        x1 = cX + notchHalf * 0.46f,
                        y1 = topY + notchDepth,
                        x2 = rightEdge - (rightEdge - cX) * 0.44f,
                        y2 = topY,
                        x3 = rightEdge,
                        y3 = topY
                    )
                    lineTo(w - barCornerPx, topY)
                    quadraticTo(w, topY, w, topY + barCornerPx)
                }

                drawPath(
                    path = rimPath,
                    color = barTopBorderColor,
                    style = Stroke(width = with(density) { 1.dp.toPx() }, cap = StrokeCap.Round)
                )

                // Subtle emerald reflection glowing inside the liquid cradle
                drawCircle(
                    brush = Brush.radialGradient(
                        colors = listOf(
                            activeAccent.copy(alpha = if (isDark) 0.16f else 0.10f),
                            Color.Transparent
                        ),
                        center = Offset(cX, topY + with(density) { 10.dp.toPx() }),
                        radius = with(density) { 36.dp.toPx() }
                    ),
                    radius = with(density) { 36.dp.toPx() },
                    center = Offset(cX, topY + with(density) { 10.dp.toPx() })
                )
            }

            // 2. Floating liquid circular orb nestled inside the concave cradle
            val orbOffsetX = slotWidth * animatedIndex + (slotWidth - orbDiameter) / 2
            Box(
                modifier = Modifier
                    .offset(x = orbOffsetX, y = 0.dp)
                    .size(orbDiameter)
                    .graphicsLayer {
                        scaleX = orbScaleX
                        scaleY = orbScaleY
                    }
                    .shadow(
                        elevation = if (isDark) 10.dp else 12.dp,
                        shape = CircleShape,
                        ambientColor = if (isDark) activeAccent else Color.Black.copy(alpha = 0.22f),
                        spotColor = if (isDark) activeAccent.copy(alpha = 0.45f) else Color.Black.copy(alpha = 0.24f)
                    )
                    .clip(CircleShape)
                    .background(orbFillColor)
                    .border(width = 1.25.dp, color = orbRimColor, shape = CircleShape)
            )

            // 3. Fixed equal-width interactive tab columns (icons smoothly rise into the orb)
            Row(
                modifier = Modifier
                    .fillMaxSize(),
                verticalAlignment = Alignment.Bottom
            ) {
                items.forEachIndexed { index, item ->
                    val isSelected = index == safeSelected
                    // Smooth proximity factor [0..1] as the liquid orb passes over this column
                    val proximity = (1f - abs(animatedIndex - index.toFloat())).coerceIn(0f, 1f)
                    val interactionSource = remember { MutableInteractionSource() }
                    val isPressed by interactionSource.collectIsPressedAsState()

                    val pressScale by animateFloatAsState(
                        targetValue = if (isPressed) 0.90f else 1f,
                        animationSpec = spring(
                            dampingRatio = 0.58f,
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

                    val liftPx = with(density) { 22.5.dp.toPx() }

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
                            ),
                        contentAlignment = Alignment.BottomCenter
                    ) {
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(barBodyHeight)
                                .padding(bottom = 8.dp),
                            horizontalAlignment = Alignment.CenterHorizontally
                        ) {
                            Spacer(modifier = Modifier.weight(1f))

                            // Icon lifts smoothly up into the floating orb when selected
                            Box(
                                modifier = Modifier.graphicsLayer {
                                    translationY = -liftPx * proximity
                                    val s = (1f + 0.14f * proximity) * pressScale
                                    scaleX = s
                                    scaleY = s
                                }
                            ) {
                                Icon(
                                    imageVector = item.icon,
                                    contentDescription = item.label,
                                    tint = iconTint,
                                    modifier = Modifier.size(21.dp)
                                )
                                if (item.showBadge && !isSelected) {
                                    Box(
                                        modifier = Modifier
                                            .size(8.dp)
                                            .align(Alignment.TopEnd)
                                            .clip(CircleShape)
                                            .background(activeAccent)
                                            .border(1.5.dp, barSurfaceColor, CircleShape)
                                    )
                                }
                            }

                            Spacer(modifier = Modifier.height(5.dp))

                            Text(
                                text = item.label,
                                fontSize = 10.5.sp,
                                fontWeight = if (isSelected) FontWeight.SemiBold else FontWeight.Medium,
                                color = labelTint,
                                maxLines = 1,
                                softWrap = false,
                                overflow = TextOverflow.Ellipsis,
                                modifier = Modifier.graphicsLayer {
                                    alpha = 0.72f + 0.28f * proximity
                                }
                            )
                        }
                    }
                }
            }
        }
    }
}
