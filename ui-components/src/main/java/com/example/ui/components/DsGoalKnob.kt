package com.example.ui.components

import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.gestures.detectDragGestures
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.wrapContentSize
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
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
import androidx.compose.ui.semantics.CustomAccessibilityAction
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.customActions
import androidx.compose.ui.semantics.selected
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.semantics.stateDescription
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.ui.theme.LocalVibePalette
import com.example.ui.theme.VibePalette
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
    val palette = LocalVibePalette.current
    val haptics = LocalHapticFeedback.current
    var dragSteps by remember { mutableStateOf(0f) }
    // N-B-05: with an empty list the coerceIn threw and options[safeIndex]
    // crashed; a single option divided by zero (NaN). Both are guarded here.
    if (options.isEmpty()) return
    val safeIndex = selectedIndex.coerceIn(options.indices)
    val stepCount = (options.size - 1).coerceAtLeast(1)
    val fraction = safeIndex / stepCount.toFloat()
    val animatedFraction by animateFloatAsState(
        targetValue = fraction,
        animationSpec = tween(durationMillis = 220, easing = FastOutSlowInEasing),
        label = "goalKnobFraction"
    )
    val knobFraction = animatedFraction
    val label = "Tagesziel ${options[safeIndex]} Minuten"

    Row(modifier = modifier.wrapContentSize(), verticalAlignment = Alignment.CenterVertically) {
        KnobStepButton(
            glyph = "−",
            contentDescription = "Tagesziel verringern",
            enabled = safeIndex > 0,
            palette = palette
        ) {
            haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
            onSelect(options[safeIndex - 1])
        }

        Box(
            modifier = Modifier
                .size(176.dp)
                .semantics {
                    stateDescription = label
                    customActions = listOf(
                        CustomAccessibilityAction("Ziel erhöhen") {
                            if (safeIndex < options.size - 1) {
                                onSelect(options[safeIndex + 1])
                                true
                            } else false
                        },
                        CustomAccessibilityAction("Ziel verringern") {
                            if (safeIndex > 0) {
                                onSelect(options[safeIndex - 1])
                                true
                            } else false
                        }
                    )
                }
        ) {
            Canvas(
                modifier = Modifier
                    .size(176.dp)
                    .pointerInput(options) {
                        detectTapGestures { position ->
                            val sizePx = size.width.toFloat()
                            val center = Offset(sizePx / 2f, sizePx / 2f)
                            val vector = position - center
                            val radius = vector.getDistance()
                            if (radius > sizePx * 0.12f) {
                                val angle = Math.toDegrees(
                                    kotlin.math.atan2(vector.y.toDouble(), vector.x.toDouble())
                                )
                                val knobAngle = ((angle + 450.0) % 360.0) / 270.0
                                if (knobAngle in 0.0..1.0) {
                                    onSelect(options[(knobAngle * (options.size - 1)).roundToInt()])
                                }
                            }
                        }
                    }
                    .pointerInput(options) {
                        detectDragGestures(
                            onDragEnd = { dragSteps = 0f }
                        ) { change, dragAmount ->
                            change.consume()
                            // Vertical drags feel like "winding" the knob; horizontal
                            // drags work too. ~28dp of travel per step.
                            val raw = (dragAmount.y - dragAmount.x) / 28.dp.toPx()
                            dragSteps += raw
                            val whole = dragSteps.roundToInt()
                            if (whole != 0) {
                                dragSteps -= whole
                                val next = (safeIndex + whole).coerceIn(options.indices)
                                if (next != safeIndex) {
                                    haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                    onSelect(options[next])
                                }
                            }
                        }
                    }
            ) {
                drawGoalKnob(
                    options = options,
                    safeIndex = safeIndex,
                    stepCount = stepCount,
                    knobFraction = knobFraction,
                    palette = palette
                )
            }

            Column(
                modifier = Modifier
                    .align(Alignment.Center)
                    .clearAndSetSemantics { },
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                Text(
                    text = "${options[safeIndex]}",
                    style = MaterialTheme.typography.displaySmall.copy(fontWeight = FontWeight.Bold),
                    color = palette.textPrimary
                )
                Text(
                    text = "Minuten pro Tag",
                    style = MaterialTheme.typography.labelSmall,
                    color = palette.textSecondary
                )
            }
        }

        KnobStepButton(
            glyph = "+",
            contentDescription = "Tagesziel erhöhen",
            enabled = safeIndex < options.size - 1,
            palette = palette
        ) {
            haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
            onSelect(options[safeIndex + 1])
        }
    }
}

/** 44dp round step button flanking the knob; the pointer alternative. */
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
            .size(44.dp)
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
