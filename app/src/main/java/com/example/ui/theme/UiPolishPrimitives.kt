package com.example.ui.theme

import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.composed
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.scale
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp

/**
 * Atmospheric ambient backdrop using soft radial vibe highlights over the theme canvas,
 * replacing flat single-hex backgrounds with luxury cockpit depth.
 */
@Composable
fun AmbientVibeBackdrop(
    modifier: Modifier = Modifier,
    accentColor: Color? = null,
    contentAlignment: Alignment = Alignment.TopCenter,
    content: @Composable BoxScope.() -> Unit
) {
    val palette = LocalVibePalette.current
    val glowScale = palette.visualStyle.glowAlphaScale
    val glow = accentColor?.copy(alpha = (if (palette.isDark) 0.16f else 0.08f) * glowScale)
        ?: palette.ambientGlow.copy(alpha = (palette.ambientGlow.alpha * glowScale).coerceAtMost(1f))
    Box(
        modifier = modifier
            .fillMaxSize()
            .background(palette.canvasBg),
        contentAlignment = contentAlignment
    ) {
        VibeBackdropTexture(palette)
        Canvas(modifier = Modifier.fillMaxSize()) {
            val w = size.width
            val h = size.height
            drawCircle(
                brush = Brush.radialGradient(
                    colors = listOf(
                        glow,
                        glow.copy(alpha = 0.04f),
                        Color.Transparent
                    ),
                    center = Offset(w * 0.85f, h * 0.06f),
                    radius = w * 0.95f
                ),
                radius = w * 0.95f,
                center = Offset(w * 0.85f, h * 0.06f)
            )
            drawCircle(
                brush = Brush.radialGradient(
                    colors = listOf(
                        palette.secondaryAccent.copy(alpha = if (palette.isDark) 0.09f else 0.05f),
                        Color.Transparent
                    ),
                    center = Offset(w * 0.10f, h * 0.32f),
                    radius = w * 0.78f
                ),
                radius = w * 0.78f,
                center = Offset(w * 0.10f, h * 0.32f)
            )
        }
        content()
    }
}

/**
 * Per-theme backdrop texture layered under the ambient glow. Keyed to
 * [VibeVisualStyle] so each theme reads beyond color: Porsche telemetry grid,
 * AMG dyno graph, EQ energy-flow aurora, BVB pitch zones.
 */
@Composable
private fun VibeBackdropTexture(palette: VibePalette) {
    Canvas(modifier = Modifier.fillMaxSize()) {
        val w = size.width
        val h = size.height
        when (palette.visualStyle) {
            VibeVisualStyle.WEISSACH_GALLERY -> {
                val strokeWidth = 0.5.dp.toPx()
                val lineColor = palette.heroSecondaryAccent.copy(alpha = 0.06f)
                val gridSpacing = (w / 12).coerceAtLeast(40f)
                for (i in 0..12) {
                    val x = i * gridSpacing
                    drawLine(color = lineColor, start = Offset(x, 0f), end = Offset(x, h), strokeWidth = strokeWidth)
                }
                for (i in 1..5) {
                    val y = h * i / 6f
                    drawLine(color = lineColor.copy(alpha = 0.04f), start = Offset(0f, y), end = Offset(w, y), strokeWidth = strokeWidth)
                }
            }
            VibeVisualStyle.AFFALTERBACH_PERFORMANCE -> {
                val path = Path()
                val steps = 20
                for (i in 0..steps) {
                    val x = w * i / steps
                    val torqueY = h * (0.7f - 0.3f * kotlin.math.sin(i * 0.6f + 0.5f))
                    if (i == 0) path.moveTo(x, torqueY) else path.lineTo(x, torqueY)
                }
                drawPath(path, palette.primaryAccent.copy(alpha = 0.05f), style = Stroke(1.5.dp.toPx()))
            }
            VibeVisualStyle.EQ_AURORA -> {
                val colors = listOf(
                    palette.primaryAccent.copy(alpha = 0.06f),
                    palette.secondaryAccent.copy(alpha = 0.04f),
                    palette.heroSecondaryAccent.copy(alpha = 0.05f)
                )
                for (layer in 0..2) {
                    val offset = layer * 80f
                    val path = Path()
                    val steps = 30
                    for (i in 0..steps) {
                        val x = w * i / steps
                        val amplitude = 40f + layer * 15f
                        val y = h * 0.5f + amplitude * kotlin.math.sin(i * 0.4f + offset * 0.01f)
                        if (i == 0) path.moveTo(x, y) else path.lineTo(x, y)
                    }
                    drawPath(path, colors[layer], style = Stroke(1.2.dp.toPx()))
                }
            }
            VibeVisualStyle.SIGNAL_IDUNA -> {
                val lineColor = palette.primaryAccent.copy(alpha = 0.04f)
                val marginX = w * 0.08f
                val marginY = h * 0.12f
                val pitchWidth = w - 2 * marginX
                drawCircle(
                    color = lineColor,
                    center = Offset(w / 2f, h / 2f),
                    radius = (pitchWidth * 0.12f).coerceAtMost(60.dp.toPx()),
                    style = Stroke(1.dp.toPx())
                )
                drawLine(color = lineColor, start = Offset(w / 2f, marginY), end = Offset(w / 2f, h - marginY), strokeWidth = 0.5.dp.toPx())
                val boxWidth = pitchWidth * 0.18f
                val boxHeight = (h - 2 * marginY) * 0.35f
                val boxY = (h - boxHeight) / 2f
                val leftPath = Path().apply {
                    moveTo(marginX, boxY); lineTo(marginX + boxWidth, boxY)
                    lineTo(marginX + boxWidth, boxY + boxHeight); lineTo(marginX, boxY + boxHeight); close()
                }
                drawPath(leftPath, lineColor, style = Stroke(0.8.dp.toPx()))
                val rightPath = Path().apply {
                    moveTo(w - marginX - boxWidth, boxY); lineTo(w - marginX, boxY)
                    lineTo(w - marginX, boxY + boxHeight); lineTo(w - marginX - boxWidth, boxY + boxHeight); close()
                }
                drawPath(rightPath, lineColor, style = Stroke(0.8.dp.toPx()))
            }
        }
    }
}

/**
 * Tactile press-scale & haptic feedback modifier for flagship buttons and interactive cards.
 */
fun Modifier.tactilePressScale(
    pressedScale: Float = 0.972f,
    interactionSource: MutableInteractionSource? = null
): Modifier = composed {
    val source = interactionSource ?: remember { MutableInteractionSource() }
    val pressed by source.collectIsPressedAsState()
    val scale by animateFloatAsState(
        targetValue = if (pressed) pressedScale else 1f,
        animationSpec = spring(
            dampingRatio = Spring.DampingRatioMediumBouncy,
            stiffness = Spring.StiffnessMedium
        ),
        label = "tactileScale"
    )
    this.scale(scale)
}

/**
 * Luxury Glass Surface featuring a directional specular border and multi-layer depth.
 */
@Composable
fun LuxuryGlassSurface(
    modifier: Modifier = Modifier,
    shape: Shape = RoundedCornerShape(26.dp),
    backgroundColor: Color? = null,
    borderColor: Color? = null,
    elevation: Dp = 4.dp,
    content: @Composable () -> Unit
) {
    val palette = LocalVibePalette.current
    val bg = backgroundColor ?: palette.cardSurface
    val border = borderColor ?: palette.borderStroke

    Surface(
        modifier = modifier
            .shadow(
                elevation = elevation,
                shape = shape,
                spotColor = palette.ambientGlow.copy(alpha = 0.25f),
                ambientColor = Color.Black.copy(alpha = 0.15f)
            ),
        shape = shape,
        color = bg,
        border = BorderStroke(
            1.2.dp,
            Brush.linearGradient(
                colors = listOf(
                    palette.surfaceBorderRim,
                    border,
                    border.copy(alpha = 0.6f)
                ),
                start = Offset(0f, 0f),
                end = Offset(400f, 800f)
            )
        )
    ) {
        content()
    }
}

/**
 * Animated Pulsing Live Status Dot.
 */
@Composable
fun PulsingStatusDot(
    color: Color,
    size: Dp = 8.dp,
    modifier: Modifier = Modifier
) {
    val inf = rememberInfiniteTransition(label = "pulsingDotAnim")
    val alpha by inf.animateFloat(
        initialValue = 0.45f,
        targetValue = 1f,
        animationSpec = infiniteRepeatable(
            animation = tween(900, easing = FastOutSlowInEasing),
            repeatMode = RepeatMode.Reverse
        ),
        label = "dotAlpha"
    )
    val scale by inf.animateFloat(
        initialValue = 0.85f,
        targetValue = 1.15f,
        animationSpec = infiniteRepeatable(
            animation = tween(900, easing = FastOutSlowInEasing),
            repeatMode = RepeatMode.Reverse
        ),
        label = "dotScale"
    )

    Box(
        modifier = modifier
            .size(size)
            .scale(scale)
            .clip(CircleShape)
            .background(color.copy(alpha = alpha))
    )
}

/**
 * Sliding animated segmented pill menu used across Engine Cockpit, Roadmap filters, and Studios.
 */
@Composable
fun SegmentedPillMenu(
    options: List<String>,
    selectedIndex: Int,
    onSelect: (Int) -> Unit,
    modifier: Modifier = Modifier,
    testTagPrefix: String = "segmented_tab"
) {
    val palette = LocalVibePalette.current
    val haptic = LocalHapticFeedback.current
    val count = options.size.coerceAtLeast(1)
    val safeIndex = selectedIndex.coerceIn(0, count - 1)

    Surface(
        modifier = modifier.fillMaxWidth(),
        shape = RoundedCornerShape(99.dp),
        color = palette.cardSurface,
        border = BorderStroke(1.dp, palette.borderStroke),
        shadowElevation = if (palette.isDark) 0.dp else 2.dp
    ) {
        BoxWithConstraints(
            modifier = Modifier
                .fillMaxWidth()
                .padding(4.dp)
                .height(42.dp)
        ) {
            val segmentWidth = maxWidth / count
            val indicatorOffset by animateDpAsState(
                targetValue = segmentWidth * safeIndex,
                animationSpec = spring(
                    dampingRatio = Spring.DampingRatioNoBouncy,
                    stiffness = Spring.StiffnessMediumLow
                ),
                label = "segmentedPillOffset"
            )

            Box(
                modifier = Modifier
                    .offset(x = indicatorOffset)
                    .width(segmentWidth)
                    .fillMaxHeight()
                    .clip(RoundedCornerShape(99.dp))
                    .background(palette.primaryAccent)
            )

            Row(modifier = Modifier.fillMaxSize()) {
                options.forEachIndexed { idx, label ->
                    val selected = idx == safeIndex
                    val textColor by animateColorAsState(
                        targetValue = if (selected) contentColorOnAccent(palette.primaryAccent) else palette.textSecondary,
                        animationSpec = tween(220, easing = FastOutSlowInEasing),
                        label = "segLabel_$idx"
                    )
                    Box(
                        modifier = Modifier
                            .weight(1f)
                            .fillMaxHeight()
                            .clip(RoundedCornerShape(99.dp))
                            .clickable {
                                if (!selected) {
                                    haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                    onSelect(idx)
                                }
                            }
                            .testTag("${testTagPrefix}_$idx"),
                        contentAlignment = Alignment.Center
                    ) {
                        Text(
                            text = label,
                            style = MaterialTheme.typography.labelLarge.copy(
                                fontWeight = if (selected) FontWeight.Bold else FontWeight.SemiBold
                            ),
                            color = textColor,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                }
            }
        }
    }
}

data class DockDestinationSpec(
    val route: String,
    val label: String,
    val selectedIcon: ImageVector,
    val unselectedIcon: ImageVector,
    val testTag: String
)

/**
 * Floating sculptural Capsule Navigation Dock with spring-animated active pill and haptic clicks.
 */
@Composable
fun FloatingDockNavigationBar(
    destinations: List<DockDestinationSpec>,
    currentRoute: String?,
    onSelect: (String) -> Unit,
    modifier: Modifier = Modifier
) {
    val palette = LocalVibePalette.current
    val haptic = LocalHapticFeedback.current
    val activeIdx = destinations.indexOfFirst { it.route == currentRoute }.coerceAtLeast(0)
    val count = destinations.size.coerceAtLeast(1)

    Box(
        modifier = modifier
            .fillMaxWidth()
            .navigationBarsPadding()
            .padding(horizontal = 16.dp, vertical = 10.dp),
        contentAlignment = Alignment.Center
    ) {
        Surface(
            modifier = Modifier
                .widthIn(max = 520.dp)
                .fillMaxWidth(),
            shape = RoundedCornerShape(28.dp),
            color = palette.dockSurface,
            border = BorderStroke(
                1.dp,
                Brush.linearGradient(
                    listOf(
                        palette.surfaceBorderRim,
                        palette.borderStroke.copy(alpha = 0.85f),
                        palette.borderStroke.copy(alpha = 0.5f)
                    )
                )
            ),
            shadowElevation = if (palette.isDark) 8.dp else 10.dp,
            tonalElevation = 4.dp
        ) {
            BoxWithConstraints(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 6.dp, vertical = 6.dp)
                    .height(58.dp)
            ) {
                val itemWidth = maxWidth / count
                val indicatorOffset by animateDpAsState(
                    targetValue = itemWidth * activeIdx,
                    animationSpec = spring(
                        dampingRatio = 0.78f,
                        stiffness = Spring.StiffnessMediumLow
                    ),
                    label = "dockPillX"
                )

                // Active sliding pill capsule behind selected destination
                Box(
                    modifier = Modifier
                        .offset(x = indicatorOffset)
                        .width(itemWidth)
                        .fillMaxHeight()
                        .padding(horizontal = 2.dp)
                        .clip(RoundedCornerShape(22.dp))
                        .background(
                            Brush.verticalGradient(
                                listOf(
                                    palette.primaryAccent.copy(alpha = if (palette.isDark) 0.24f else 0.14f),
                                    palette.primaryAccent.copy(alpha = if (palette.isDark) 0.14f else 0.08f)
                                )
                            )
                        )
                )

                Row(modifier = Modifier.fillMaxSize()) {
                    destinations.forEachIndexed { idx, dest ->
                        val selected = idx == activeIdx
                        val iconScale by animateFloatAsState(
                            targetValue = if (selected) 1.12f else 0.96f,
                            animationSpec = spring(
                                dampingRatio = Spring.DampingRatioMediumBouncy,
                                stiffness = Spring.StiffnessMediumLow
                            ),
                            label = "dockIconScale_$idx"
                        )
                        val itemTint by animateColorAsState(
                            targetValue = if (selected) palette.primaryAccent else palette.textSecondary,
                            animationSpec = tween(220),
                            label = "dockTint_$idx"
                        )

                        Column(
                            modifier = Modifier
                                .weight(1f)
                                .fillMaxHeight()
                                .minimumInteractiveComponentSize()
                                .clip(RoundedCornerShape(22.dp))
                                .clickable {
                                    haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                    onSelect(dest.route)
                                }
                                .testTag(dest.testTag),
                            horizontalAlignment = Alignment.CenterHorizontally,
                            verticalArrangement = Arrangement.Center
                        ) {
                            Icon(
                                imageVector = if (selected) dest.selectedIcon else dest.unselectedIcon,
                                contentDescription = dest.label,
                                tint = itemTint,
                                modifier = Modifier
                                    .size(22.dp)
                                    .scale(iconScale)
                            )
                            Text(
                                text = dest.label,
                                style = MaterialTheme.typography.labelSmall.copy(
                                    fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium
                                ),
                                color = itemTint,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                            Box(
                                modifier = Modifier
                                    .padding(top = 2.dp)
                                    .width(if (selected) 16.dp else 0.dp)
                                    .height(2.5.dp)
                                    .clip(CircleShape)
                                    .background(if (selected) palette.primaryAccent else Color.Transparent)
                            )
                        }
                    }
                }
            }
        }
    }
}
