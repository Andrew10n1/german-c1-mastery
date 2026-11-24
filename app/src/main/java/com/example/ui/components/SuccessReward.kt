package com.example.ui.components

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.scale
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.drawscope.Stroke
import kotlin.math.cos
import kotlin.math.sin
import kotlin.random.Random

/**
 * Success-reward layer for learner micro-interactions (Imprint-style tactile feedback).
 *
 * [SuccessBurst] draws a one-shot lime particle burst over its host when [trigger] changes
 * to a new non-null token; [SnapScale] gives the host a springy pop on the same signal.
 * Hosts keep their own layout — the reward is pure overlay.
 */
data class SuccessToken(val id: Long)

@Composable
fun SuccessBurst(
    trigger: SuccessToken?,
    accent: Color,
    modifier: Modifier = Modifier,
    particleCount: Int = 14
) {
    val progress = remember { Animatable(1f) }
    val seed = trigger?.id ?: 0L
    val particles = remember(seed) {
        if (seed == 0L) emptyList() else List(particleCount) { i ->
            val angle = (2 * Math.PI * i / particleCount) + Random(seed + i).nextFloat().toFloat() * 0.5f
            val speed = 0.6f + Random(seed + i * 7).nextFloat().toFloat() * 0.4f
            Triple(cos(angle).toFloat() * speed, sin(angle).toFloat() * speed, Random(seed + i * 13).nextFloat().toFloat())
        }
    }
    LaunchedEffect(trigger) {
        if (trigger != null) {
            progress.snapTo(0f)
            progress.animateTo(1f, tween(durationMillis = 550, easing = LinearEasing))
        }
    }
    val p = progress.value
    if (p < 1f && particles.isNotEmpty()) {
        Canvas(modifier.fillMaxSize()) {
            val radiusBase = size.minDimension * 0.42f
            particles.forEach { (dx, dy, jitter) ->
                val dist = radiusBase * (0.35f + p * (0.9f + jitter * 0.3f)) * (0.7f + dx.abs().coerceAtMost(1f) * 0.3f + 0.3f)
                val center = Offset(
                    size.width / 2f + dx * dist,
                    size.height / 2f + dy * dist
                )
                drawCircle(
                    color = accent.copy(alpha = (1f - p) * 0.9f),
                    radius = size.minDimension * 0.035f * (1f + jitter) * (1f - p * 0.5f),
                    center = center
                )
            }
            drawCircle(
                color = accent.copy(alpha = (1f - p) * 0.5f),
                radius = radiusBase * (0.2f + p * 1.1f),
                center = Offset(size.width / 2f, size.height / 2f),
                style = Stroke(width = size.minDimension * 0.012f * (1f - p))
            )
        }
    }
}

/** Springy success pop; wrap the answer card content in this and bump [trigger] on correct. */
@Composable
fun SnapScale(
    trigger: SuccessToken?,
    content: @Composable () -> Unit
) {
    val scale = remember { Animatable(1f) }
    LaunchedEffect(trigger) {
        if (trigger != null) {
            scale.snapTo(0.94f)
            scale.animateTo(1f, tween(durationMillis = 260))
        }
    }
    Box(modifier = Modifier.scale(scale.value)) { content() }
}

private fun Float.abs(): Float = if (this < 0f) -this else this
