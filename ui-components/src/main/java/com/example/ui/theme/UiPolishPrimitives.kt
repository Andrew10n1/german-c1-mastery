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
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.selection.selectableGroup
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.RowScope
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
import androidx.compose.foundation.border
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.setValue
import androidx.compose.runtime.key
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
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.semantics.stateDescription
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.ui.ds.DsShape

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
    // The transition is remembered unconditionally (P2-5): it used to live
    // in the else branch only, so the slot count changed if reduced motion
    // flipped.
    val atmosphere = rememberInfiniteTransition(label = "ambientBackdrop")
    val animatedDrift by atmosphere.guardedAnimateFloat(
        initialValue = -1f,
        targetValue = 1f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 28_000, easing = FastOutSlowInEasing),
            repeatMode = RepeatMode.Reverse
        ),
        label = "ambientDrift"
    )
    val drift = animatedDrift
    // One glow formula for both branches (P2-19): the accent branch used to
    // hardcode 0.16f/0.08f, which duplicates the default ambientGlow alpha but
    // diverges from the dark palette's 0.102f — the same backdrop glowed
    // differently depending on whether a caller passed an accent colour.
    val glowAlpha = (palette.ambientGlow.alpha * glowScale).coerceAtMost(1f)
    val glow = accentColor?.copy(alpha = glowAlpha)
        ?: palette.ambientGlow.copy(alpha = glowAlpha)
    Box(
        modifier = modifier
            .fillMaxSize()
            .background(palette.canvasBg),
        contentAlignment = contentAlignment
    ) {
        Canvas(modifier = Modifier.fillMaxSize()) {
            val w = size.width
            val h = size.height
            val driftX = drift * w * 0.045f
            drawCircle(
                brush = Brush.radialGradient(
                    colors = listOf(
                        glow,
                        glow.copy(alpha = 0.04f),
                        Color.Transparent
                    ),
                    center = Offset(w * 0.85f + driftX, h * 0.06f),
                    radius = w * 0.95f
                ),
                radius = w * 0.95f,
                center = Offset(w * 0.85f + driftX, h * 0.06f)
            )
            drawCircle(
                brush = Brush.radialGradient(
                    colors = listOf(
                        palette.secondaryAccent.copy(alpha = if (palette.isDark) 0.09f else 0.05f),
                        Color.Transparent
                    ),
                    center = Offset(w * 0.10f - driftX * 0.7f, h * (0.32f + drift * 0.025f)),
                    radius = w * 0.78f
                ),
                radius = w * 0.78f,
                center = Offset(w * 0.10f - driftX * 0.7f, h * (0.32f + drift * 0.025f))
            )
        }
        content()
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
    // Reduced motion (29 Nov 2026, lane E): the press snaps to the pressed
    // scale instead of springing — feedback, not decoration, so the state
    // still changes, just without the motion.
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
    // No radius token (28 Nov 2026): 26.dp is LuxuryGlassSurface's own default shape; no scale step.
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
    // Both animations are remembered unconditionally (P2-5): they used to
    // live in the else branch only, so the slot count changed if reduced
    // motion flipped.
    val inf = rememberInfiniteTransition(label = "pulsingDotAnim")
    val animatedAlpha by inf.guardedAnimateFloat(
        initialValue = 0.45f,
        targetValue = 1f,
        animationSpec = infiniteRepeatable(
            animation = tween(900, easing = FastOutSlowInEasing),
            repeatMode = RepeatMode.Reverse
        ),
        label = "dotAlpha"
    )
    val animatedScale by inf.guardedAnimateFloat(
        initialValue = 0.85f,
        targetValue = 1.15f,
        animationSpec = infiniteRepeatable(
            animation = tween(900, easing = FastOutSlowInEasing),
            repeatMode = RepeatMode.Reverse
        ),
        label = "dotScale"
    )
    val (alpha, scale) = animatedAlpha to animatedScale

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
    val count = options.size.coerceAtLeast(1)
    val safeIndex = selectedIndex.coerceIn(0, count - 1)
    // Reduced motion (29 Nov 2026, lane E): the indicator and label colours
    // jump to the selected segment instead of sliding / cross-fading.

    Surface(
        modifier = modifier.fillMaxWidth(),
        shape = DsShape.pill,
        // Audit 2 #32 (3 Dec 2026, lane I): filled charcoal container, no outline; selected = ivory pill.
        color = com.example.ui.ds.PaletteB.ElevatedSurface,
        shadowElevation = 0.dp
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
                    .clip(DsShape.pill)
                    .background(com.example.ui.ds.PaletteB.TextPrimary)
            )

            Row(
                modifier = Modifier
                    .fillMaxSize()
                    .selectableGroup()
            ) {
                options.forEachIndexed { idx, label ->
                    key(idx) {
                        SegmentedPillOption(
                            label = label,
                            selected = idx == safeIndex,
                            onSelect = { onSelect(idx) },
                            testTag = "${testTagPrefix}_$idx"
                        )
                    }
                }
            }
        }
    }
}

/**
 * One segment of [SegmentedPillMenu]. A keyed child (P2-16): the label-colour
 * animation used to be remembered inside the options loop, so a list-size
 * change across recompositions shifted the slot table. The item is
 * `selectable`, so TalkBack announces which segment is selected.
 */
@Composable
private fun RowScope.SegmentedPillOption(
    label: String,
    selected: Boolean,
    onSelect: () -> Unit,
    testTag: String
) {
    val palette = LocalVibePalette.current
    val haptic = LocalHapticFeedback.current
    val textColor by animateColorAsState(
        targetValue = if (selected) com.example.ui.ds.PaletteB.BgBase else com.example.ui.ds.PaletteB.TextPrimary.copy(alpha = 0.78f),
        animationSpec = tween(220, easing = FastOutSlowInEasing),
        label = "segLabel"
    )
    Box(
        modifier = Modifier
            .weight(1f)
            .fillMaxHeight()
            .clip(DsShape.pill)
            .selectable(
                selected = selected,
                onClick = {
                    if (!selected) {
                        haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                        onSelect()
                    }
                },
                role = Role.Tab
            )
            .testTag(testTag),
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

data class DockDestinationSpec(
    val route: String,
    val label: String,
    val selectedIcon: ImageVector,
    val unselectedIcon: ImageVector,
    val testTag: String,
    /** Quiet gold dot for a daily-return signal (e.g. reviews due). */
    val badge: Boolean = false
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
    // -1 when the route matches no destination (B-P1-9): no tab is selected
    // instead of wrongly highlighting the first one.
    val activeIdx = destinations.indexOfFirst { it.route == currentRoute }

    // Premium transformation (12 Dec 2026): a floating glass capsule with a lit violet indicator that
    // glides between destinations on a spring. Tags, semantics (selectableGroup, Role.Tab, badge
    // stateDescription) and labels are unchanged.
    val shape = RoundedCornerShape(30.dp)
    Box(
        modifier = modifier
            .fillMaxWidth()
            .background(
                Brush.verticalGradient(
                    0f to Color.Transparent,
                    0.35f to com.example.ui.ds.SonareColor.Canvas.copy(alpha = 0.85f),
                    1f to com.example.ui.ds.SonareColor.Canvas
                )
            )
            .navigationBarsPadding()
            // 4 + 68 + 6 dp keeps the dock inside the old bar's footprint (~78-81 dp). At 88 dp it reached
            // over content that gestures start on (the RC walk's Studio swipes began on the dock and never
            // scrolled), and it stole reading space.
            .padding(start = 14.dp, end = 14.dp, top = 4.dp, bottom = 6.dp)
    ) {
        androidx.compose.foundation.layout.BoxWithConstraints(
            modifier = Modifier
                .fillMaxWidth()
                .height(68.dp)
                .com_sonare_dockShadow()
                .clip(shape)
                .background(
                    Brush.verticalGradient(
                        listOf(
                            com.example.ui.ds.SonareColor.Surface2.copy(alpha = 0.96f),
                            com.example.ui.ds.SonareColor.Surface1.copy(alpha = 0.98f)
                        )
                    )
                )
                .border(1.dp, com.example.ui.ds.SonareCinema.rimBrush(), shape)
        ) {
            val n = destinations.size.coerceAtLeast(1)
            val slot = maxWidth / n
            if (activeIdx >= 0) {
                val x by androidx.compose.animation.core.animateDpAsState(
                    targetValue = slot * activeIdx,
                    animationSpec = androidx.compose.animation.core.spring(dampingRatio = 0.78f, stiffness = 420f),
                    label = "dockIndicatorX"
                )
                Box(
                    modifier = Modifier
                        .offset(x = x)
                        .width(slot)
                        .fillMaxHeight()
                        .padding(6.dp)
                        .clip(RoundedCornerShape(24.dp))
                        .background(
                            Brush.verticalGradient(
                                listOf(
                                    com.example.ui.ds.SonareColor.Accent.copy(alpha = 0.34f),
                                    com.example.ui.ds.SonareColor.AccentDeep.copy(alpha = 0.22f)
                                )
                            )
                        )
                        .border(
                            1.dp,
                            Brush.verticalGradient(
                                listOf(com.example.ui.ds.SonareColor.AccentText.copy(alpha = 0.55f), Color.Transparent)
                            ),
                            RoundedCornerShape(24.dp)
                        )
                )
            }
            Row(
                modifier = Modifier
                    .fillMaxSize()
                    .selectableGroup(),
                horizontalArrangement = Arrangement.SpaceEvenly
            ) {
                destinations.forEachIndexed { idx, dest ->
                    key(idx) {
                        DockItem(
                            dest = dest,
                            selected = idx == activeIdx,
                            onSelect = { onSelect(dest.route) }
                        )
                    }
                }
            }
        }
    }
}

/** Soft violet light under the floating dock: a wide, low radial glow, no hard edge. */
private fun Modifier.com_sonare_dockShadow(): Modifier = this.drawBehind {
    drawOval(
        brush = Brush.radialGradient(
            colors = listOf(com.example.ui.ds.SonareColor.AccentDeep.copy(alpha = 0.26f), Color.Transparent),
            center = androidx.compose.ui.geometry.Offset(size.width / 2f, size.height),
            radius = size.width * 0.55f
        ),
        topLeft = androidx.compose.ui.geometry.Offset(0f, size.height * 0.2f),
        size = androidx.compose.ui.geometry.Size(size.width, size.height * 1.1f)
    )
}

/**
 * One dock destination. A keyed child (P2-16): the pill/tint animations used
 * to be remembered inside the destinations loop, so a list-size change
 * across recompositions shifted the slot table. The item is `selectable`,
 * so TalkBack announces which destination is selected, and the badge is
 * announced via stateDescription (the gold dot itself carries no semantics).
 */
@Composable
private fun RowScope.DockItem(
    dest: DockDestinationSpec,
    selected: Boolean,
    onSelect: () -> Unit
) {
    val palette = LocalVibePalette.current
    val haptic = LocalHapticFeedback.current
    // Reduced motion (29 Nov 2026, lane E): the active pill and label tints
    // switch instantly instead of cross-fading over 220–240 ms.
    val pillAlpha by animateFloatAsState(
        targetValue = if (selected) 1f else 0f,
        animationSpec = tween(240),
        label = "dockPill"
    )
    val itemTint by animateColorAsState(
        targetValue = if (selected) com.example.ui.ds.PaletteB.AccentVioletLight else com.example.ui.ds.PaletteB.TextPrimary.copy(alpha = 0.55f),
        animationSpec = tween(220),
        label = "dockTint"
    )
    val labelTint by animateColorAsState(
        targetValue = if (selected) com.example.ui.ds.PaletteB.TextPrimary else com.example.ui.ds.PaletteB.TextPrimary.copy(alpha = 0.55f),
        animationSpec = tween(220),
        label = "dockLabel"
    )
    Column(
        modifier = Modifier
            .weight(1f)
            .fillMaxHeight()
            .minimumInteractiveComponentSize()
            .clip(RoundedCornerShape(palette.visualStyle.optionRadiusDp.dp))
            .selectable(
                selected = selected,
                onClick = {
                    haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                    onSelect()
                },
                role = Role.Tab
            )
            .semantics {
                if (dest.badge) stateDescription = "Wiederholung fällig"
            }
            .testTag(dest.testTag),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center
    ) {
        Box(
            modifier = Modifier
                .width(52.dp)
                .height(30.dp),
            contentAlignment = Alignment.Center
        ) {
            Icon(
                imageVector = if (selected) dest.selectedIcon else dest.unselectedIcon,
                contentDescription = null, // the visible label below names the item; avoids "Heute, Heute"
                tint = itemTint,
                modifier = Modifier.size(22.dp).graphicsLayer {
                    val lift = 1f + 0.08f * pillAlpha
                    scaleX = lift; scaleY = lift
                }
            )
            if (dest.badge) {
                Box(
                    modifier = Modifier
                        .align(Alignment.TopEnd)
                        .padding(top = 3.dp, end = 8.dp)
                        .size(8.dp)
                        .clip(CircleShape)
                        .background(com.example.ui.ds.PaletteB.AccentVioletLight)
                )
            }
        }
        Text(
            text = dest.label,
            style = MaterialTheme.typography.labelSmall.copy(
                fontWeight = FontWeight.Medium, // one active indicator only (the pill); no weight jump
                letterSpacing = 0.5.sp
            ),
            color = labelTint,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
            modifier = Modifier.padding(top = 3.dp)
        )
        // The gliding capsule behind the row marks the active destination; pillAlpha lifts the icon.

    }
}
