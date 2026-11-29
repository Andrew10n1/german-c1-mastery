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

import com.example.ui.theme.LocalReducedMotion

/**
 * Success-reward layer for learner micro-interactions (Imprint-style tactile feedback).
 *
 * [SuccessBurst] draws a one-shot amber particle burst over its host when [trigger] changes
 * to a new non-null token; [SnapScale] gives the host a springy pop on the same signal.
 * Hosts keep their own layout — the reward is pure overlay. The accent is supplied by
 * the host (amber in the shipped palette). Celebration is quiet and specific: it marks
 * what was achieved and never competes with the learning content that earned it.
 *
 * Reduced motion (lane D P8, 29 Nov 2026): both animations are gated on
 * [LocalReducedMotion], read once per function. Under reduced motion the burst
 * never draws and the pop never scales — the host content simply appears.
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
    val reducedMotion = LocalReducedMotion.current
    val seed = trigger?.id ?: 0L
    val particles = remember(seed) {
        if (seed == 0L) emptyList() else List(particleCount) { i ->
            val angle = (2 * Math.PI * i / particleCount) + Random(seed + i).nextFloat().toFloat() * 0.5f
            val speed = 0.6f + Random(seed + i * 7).nextFloat().toFloat() * 0.4f
            Triple(cos(angle).toFloat() * speed, sin(angle).toFloat() * speed, Random(seed + i * 13).nextFloat().toFloat())
        }
    }
    LaunchedEffect(trigger) {
        if (trigger != null && !reducedMotion) {
            progress.snapTo(0f)
            progress.animateTo(1f, tween(durationMillis = 550, easing = LinearEasing))
        }
    }
    val p = progress.value
    if (!reducedMotion && p < 1f && particles.isNotEmpty()) {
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

/** Springy success pop; wrap the answer card content in this and bump [trigger] on correct. Under reduced motion the content renders unscaled — no pop. */
@Composable
fun SnapScale(
    trigger: SuccessToken?,
    content: @Composable () -> Unit
) {
    val reducedMotion = LocalReducedMotion.current
    val scale = remember { Animatable(1f) }
    LaunchedEffect(trigger) {
        if (trigger != null && !reducedMotion) {
            scale.snapTo(0.94f)
            scale.animateTo(1f, tween(durationMillis = 260))
        }
    }
    Box(modifier = Modifier.scale(scale.value)) { content() }
}

private fun Float.abs(): Float = if (this < 0f) -this else this
