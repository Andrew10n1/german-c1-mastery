package com.example.ui.components

import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.gestures.detectDragGestures
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.rotate
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.CustomAccessibilityAction
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.customActions
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.semantics.stateDescription
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.ui.ds.LocalSonareReveal
import com.example.ui.theme.LocalVibePalette
import com.example.ui.theme.VibePalette
import com.example.ui.theme.renderAnimationsStatic
import kotlin.math.roundToInt

/**
 * Rotary goal picker: a knurled dark knob with tick marks around a 270° arc and
 * the minutes in the center. Drag up/right (or tap a tick) to move between the
 * fixed options; a haptic tick fires on every step. Fully reachable from a
 * screen reader via custom increase/decrease actions.
 */
private fun androidx.compose.ui.graphics.drawscope.DrawScope.drawGoalKnob(
    options: List<Int>,
    safeIndex: Int,
    stepCount: Int,
    knobFraction: Float,
    palette: VibePalette
) {
                val sizePx = size.width
                val center = Offset(sizePx / 2f, sizePx / 2f)
                val outerRadius = sizePx * 0.46f
                val startAngle = 135f
                val sweep = 270f
                val accent = palette.primaryAccent
                val dim = palette.textSecondary.copy(alpha = 0.35f)

                // Track arc + accent arc up to the selected option.
                drawArc(
                    color = dim,
                    startAngle = startAngle,
                    sweepAngle = sweep,
                    useCenter = false,
                    topLeft = Offset(center.x - outerRadius, center.y - outerRadius),
                    size = androidx.compose.ui.geometry.Size(outerRadius * 2f, outerRadius * 2f),
                    style = Stroke(width = sizePx * 0.015f, cap = StrokeCap.Round)
                )
                if (knobFraction > 0f) {
                    drawArc(
                        color = accent,
                        startAngle = startAngle,
                        sweepAngle = sweep * knobFraction,
                        useCenter = false,
                        topLeft = Offset(center.x - outerRadius, center.y - outerRadius),
                        size = androidx.compose.ui.geometry.Size(outerRadius * 2f, outerRadius * 2f),
                        style = Stroke(width = sizePx * 0.015f, cap = StrokeCap.Round)
                    )
                }

                // One tick per option on the arc.
                options.indices.forEach { i ->
                    val tickAngle = startAngle + sweep * (i / stepCount.toFloat())
                    rotate(degrees = tickAngle, pivot = center) {
                        val active = i <= safeIndex
                        drawLine(
                            color = if (active) accent else dim,
                            start = Offset(center.x + outerRadius - sizePx * 0.045f, center.y),
                            end = Offset(center.x + outerRadius + sizePx * 0.025f, center.y),
                            strokeWidth = if (i == safeIndex) sizePx * 0.014f else sizePx * 0.009f,
                            cap = StrokeCap.Round
                        )
                    }
                }

                // Knurled grip ring.
                val gripRadius = sizePx * 0.375f
                rotate(degrees = startAngle + sweep * knobFraction, pivot = center) {
                    drawArc(
                        color = palette.textSecondary.copy(alpha = 0.5f),
                        startAngle = 0f,
                        sweepAngle = 359f,
                        useCenter = false,
                        topLeft = Offset(center.x - gripRadius, center.y - gripRadius),
                        size = androidx.compose.ui.geometry.Size(gripRadius * 2f, gripRadius * 2f),
                        style = Stroke(
                            width = sizePx * 0.022f,
                            cap = StrokeCap.Butt,
                            pathEffect = androidx.compose.ui.graphics.PathEffect.dashPathEffect(
                                floatArrayOf(sizePx * 0.012f, sizePx * 0.028f)
                            )
                        )
                    )
                }

                // Knob face: dark disc with a subtle top light.
                val faceRadius = sizePx * 0.34f
                drawCircle(
                    brush = Brush.radialGradient(
                        colors = listOf(
                            palette.elevatedSurface.copy(alpha = 0.98f),
                            palette.cardSurface
                        ),
                        center = Offset(center.x, center.y - faceRadius * 0.4f),
                        radius = faceRadius * 1.6f
                    ),
                    radius = faceRadius,
                    center = center
                )
                drawCircle(
                    color = palette.borderStroke,
                    radius = faceRadius,
                    center = center,
                    style = Stroke(width = 1.dp.toPx())
                )
}

@Composable
fun DsGoalKnob(
    options: List<Int>,
    selectedIndex: Int,
    onSelect: (Int) -> Unit,
    modifier: Modifier = Modifier
) {
    if (options.isEmpty()) return
    val palette = LocalVibePalette.current
    val haptics = LocalHapticFeedback.current
    val safeIndex = selectedIndex.coerceIn(options.indices)
    val currentIndex by rememberUpdatedState(safeIndex)
    val onChanged by rememberUpdatedState(onSelect)
    var previewIndex by remember(options) { mutableStateOf<Int?>(null) }
    val shownIndex = previewIndex ?: safeIndex
    val stepCount = (options.size - 1).coerceAtLeast(1)
    val fraction by animateFloatAsState(
        targetValue = shownIndex / stepCount.toFloat(),
        animationSpec = tween(durationMillis = if (LocalSonareReveal.current && !renderAnimationsStatic && previewIndex == null) 220 else 0,
            easing = FastOutSlowInEasing),
        label = "goalKnobFraction"
    )

    fun select(index: Int): Boolean {
        if (index !in options.indices || index == currentIndex) return false
        haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
        onChanged(options[index])
        return true
    }

    BoxWithConstraints(modifier.fillMaxWidth()) {
        val stacked = maxWidth < 218.dp
        val dialSize = if (stacked) maxWidth.coerceAtMost(168.dp) else (maxWidth - 104.dp).coerceAtMost(176.dp)
        val dial: @Composable () -> Unit = {
            Box(
                modifier = Modifier.size(dialSize).testTag("daily_goal_dial").semantics {
                    stateDescription = "Tagesziel ${options[safeIndex]} Minuten"
                    customActions = listOfNotNull(
                        if (safeIndex > 0) CustomAccessibilityAction("Ziel verringern") { select(safeIndex - 1) } else null,
                        if (safeIndex < options.lastIndex) CustomAccessibilityAction("Ziel erhöhen") { select(safeIndex + 1) } else null,
                    )
                }
            ) {
                Canvas(
                    modifier = Modifier.matchParentSize()
                        .pointerInput(options) {
                            detectTapGestures { position ->
                                val sizePx = size.width.toFloat()
                                val vector = position - Offset(sizePx / 2f, sizePx / 2f)
                                val distance = vector.getDistance()
                                if (distance in (sizePx * .30f)..(sizePx * .51f)) {
                                    val angle = Math.toDegrees(kotlin.math.atan2(vector.y.toDouble(), vector.x.toDouble()))
                                    // Compose's y points downward, just like the painted arc angles.
                                    val relativeAngle = (angle - 135.0 + 360.0) % 360.0
                                    if (relativeAngle <= 270.0) select((relativeAngle / 270.0 * options.lastIndex).roundToInt())
                                }
                            }
                        }
                        .pointerInput(options) {
                            var start = 0
                            var moved = 0f
                            detectDragGestures(
                                onDragStart = { start = currentIndex; moved = 0f; previewIndex = start },
                                onDragEnd = {
                                    val end = previewIndex
                                    previewIndex = null
                                    if (end != null) select(end)
                                },
                                onDragCancel = { previewIndex = null }
                            ) { change, travel ->
                                change.consume()
                                moved += (travel.x - travel.y) / 28.dp.toPx()
                                val next = (start + moved.toInt()).coerceIn(options.indices)
                                if (next != previewIndex) haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                previewIndex = next
                            }
                        }
                ) {
                    drawGoalKnob(options, shownIndex, stepCount, fraction, palette)
                }

                Text(
                    text = "${options[shownIndex]}",
                    modifier = Modifier.align(Alignment.Center).clearAndSetSemantics { },
                    style = MaterialTheme.typography.displaySmall.copy(fontSize = if (dialSize < 132.dp) 24.sp else 34.sp,
                        fontWeight = FontWeight.Bold),
                    color = palette.textPrimary
                )
            }
        }
        val less: @Composable () -> Unit = {
            KnobStepButton("−", "Tagesziel verringern", safeIndex > 0, palette) { select(safeIndex - 1) }
        }
        val more: @Composable () -> Unit = {
            KnobStepButton("+", "Tagesziel erhöhen", safeIndex < options.lastIndex, palette) { select(safeIndex + 1) }
        }
        Column(Modifier.fillMaxWidth(), horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(6.dp)) {
            if (stacked) {
                dial()
                Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) { less(); more() }
            } else Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(4.dp, Alignment.CenterHorizontally)) {
                less(); dial(); more()
            }
            Text("Minuten pro Tag", modifier = Modifier.clearAndSetSemantics { },
                style = MaterialTheme.typography.labelSmall, color = palette.textSecondary,
                textAlign = androidx.compose.ui.text.style.TextAlign.Center)
        }
    }
}

/** 48dp round step button flanking the knob; the pointer alternative. */
@Composable
private fun KnobStepButton(
    glyph: String,
    contentDescription: String,
    enabled: Boolean,
    palette: VibePalette,
    onClick: () -> Unit
) {
    Surface(
        onClick = onClick,
        enabled = enabled,
        shape = CircleShape,
        color = palette.elevatedSurface,
        modifier = Modifier
            .size(48.dp)
            .semantics { this.contentDescription = contentDescription }
    ) {
        Box(contentAlignment = Alignment.Center) {
            Text(
                text = glyph,
                style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                color = if (enabled) palette.textPrimary else palette.textSecondary.copy(alpha = 0.4f)
            )
        }
    }
}
