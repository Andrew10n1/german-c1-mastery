package com.example.ui.theme

import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.composed
import androidx.compose.ui.draw.drawWithContent
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.drawscope.Fill
import kotlin.math.sin
import kotlin.random.Random

/**
 * Immersive effect kit: three reusable, code-drawn ambience layers that give
 * every screen depth without stock art. All respect LocalReducedMotion by
 * collapsing to their static state.
 */

/** Slow aurora gradient wash for hero/masthead surfaces. */
fun Modifier.auroraWash(
    base: Color,
    accent: Color,
    accentAlpha: Float = 0.22f
): Modifier = composed {
    val reduced = LocalReducedMotion.current
    val transition = rememberInfiniteTransition(label = "aurora")
    val phase by transition.animateFloat(
        initialValue = 0f,
        targetValue = (2 * Math.PI).toFloat(),
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = if (reduced) 0 else 18_000, easing = LinearEasing),
            repeatMode = RepeatMode.Restart
        ),
        label = "auroraPhase"
    )
    drawWithContent {
        drawContent()
        val w = size.width
        val h = size.height
        val drift = if (reduced) 0f else sin(phase) * w * 0.08f
        drawRect(
            brush = Brush.linearGradient(
                colors = listOf(base, base.copy(alpha = 0.96f)),
                start = Offset.Zero,
                end = Offset(w, h)
            )
        )
        val blob = Path().apply {
            addOvalandroidx(
                Offset(w * 0.62f + drift, -h * 0.25f),
                Offset(w * 1.25f + drift, h * 0.55f)
            )
        }
        drawPath(blob, accent.copy(alpha = accentAlpha), style = Fill)
        val blob2 = Path().apply {
            addOvalandroidx(
                Offset(-w * 0.3f - drift, h * 0.6f),
                Offset(w * 0.55f - drift, h * 1.35f)
            )
        }
        drawPath(blob2, accent.copy(alpha = accentAlpha * 0.7f), style = Fill)
    }
}

private fun Path.addOvalandroidx(topLeft: Offset, bottomRight: Offset) {
    addOval(
        androidx.compose.ui.geometry.Rect(
            topLeft.x, topLeft.y, bottomRight.x, bottomRight.y
        )
    )
}

/** Fine particle drift for celebration/empty-state surfaces; deterministic seed. */
fun Modifier.particleDrift(
    color: Color,
    count: Int = 14,
    seed: Int = 42
): Modifier = composed {
    val reduced = LocalReducedMotion.current
    val transition = rememberInfiniteTransition(label = "drift")
    val t by transition.animateFloat(
        initialValue = 0f,
        targetValue = 1f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = if (reduced) 1 else 24_000, easing = LinearEasing)
        ),
        label = "driftT"
    )
    val rnd = androidx.compose.runtime.remember(seed) { Random(seed) }
    val pts = androidx.compose.runtime.remember(seed) {
        List(count) {
            Triple(rnd.nextFloat(), rnd.nextFloat(), 0.4f + rnd.nextFloat() * 0.6f)
        }
    }
    drawWithContent {
        drawContent()
        val w = size.width
        val h = size.height
        pts.forEach { (fx, fy, scale) ->
            val y = if (reduced) fy * h else ((fy + t) % 1f) * h
            drawCircle(
                color = color.copy(alpha = 0.16f * scale),
                radius = 2.2f * scale * (w / 400f).coerceAtLeast(1f),
                center = Offset(fx * w, y)
            )
        }
    }
}

/**
 * Slow diagonal light sweep, for hero cards and the primary CTA: a soft
 * specular band travels across the surface once per cycle. Static under
 * reduced motion.
 */
fun Modifier.shimmerSheen(
    color: Color,
    widthFraction: Float = 0.28f,
    durationMillis: Int = 5_200,
    alpha: Float = 0.10f
): Modifier = composed {
    val reduced = LocalReducedMotion.current
    val transition = rememberInfiniteTransition(label = "sheen")
    val t by transition.animateFloat(
        initialValue = -1f,
        targetValue = 2f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = if (reduced) 0 else durationMillis, easing = LinearEasing),
            repeatMode = RepeatMode.Restart
        ),
        label = "sheenT"
    )
    drawWithContent {
        drawContent()
        if (reduced) return@drawWithContent
        val w = size.width
        val h = size.height
        val bandW = w * widthFraction
        val x = t * (w + bandW) - bandW
        drawRect(
            brush = Brush.linearGradient(
                colors = listOf(
                    Color.Transparent,
                    color.copy(alpha = alpha),
                    Color.Transparent
                ),
                start = Offset(x, 0f),
                end = Offset(x + bandW, h)
            )
        )
    }
}

/** Static vignette: darkens edges slightly to pull the eye to the center. */
fun Modifier.edgeVignette(strength: Float = 0.30f): Modifier = drawWithContent {
    drawContent()
    val w = size.width
    val h = size.height
    drawRect(
        brush = Brush.radialGradient(
            colors = listOf(Color.Transparent, Color.Black.copy(alpha = strength)),
            center = Offset(w / 2f, h / 2f),
            radius = maxOf(w, h) * 0.75f
        )
    )
}
