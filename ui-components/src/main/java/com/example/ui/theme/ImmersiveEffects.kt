package com.example.ui.theme

import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.composed
import androidx.compose.ui.draw.drawWithContent
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import kotlin.math.sin
import kotlin.random.Random

/**
 * Immersive effect kit: three reusable, code-drawn ambience layers that give
 * every screen depth without stock art.
 */

/**
 * True on Robolectric. An infinite transition keeps scheduling frames forever, so a
 * Robolectric fork that renders one never reaches idle: Espresso.onIdle busy-spins and
 * whichever test runs NEXT in that fork hangs at compose.setContent (AppNotIdle, 60s, the
 * CI shard-3 hangs of 9-10 Dec 2026). The moving victim class is innocent; the poison is
 * the fork. Under Robolectric the effects render their static reduced-motion frame
 * (rememberStaticPhase) instead. This is NOT the removed user-facing reduced-motion
 * feature (2 Dec 2026): on real devices the animations still always run.
 */
// renderAnimationsStatic lives in RobolectricTestGuard.kt (same package) since 10 Dec 2026.

/** Slow aurora gradient wash for hero/masthead surfaces. */
fun Modifier.auroraWash(
    base: Color,
    accent: Color,
    accentAlpha: Float = 0.22f,
    fillBase: Boolean = true
): Modifier = composed {
    // Graceful degradation (item 19): under reduced motion the aurora renders
    // as a calm static wash instead of an infinite drift.
    // Both remembers stay unconditional (P2-5): the two branches used to
    // remember different slot counts, which crashes if reduced motion flips.
    val transition = rememberInfiniteTransition(label = "aurora")
    val animatedPhaseState = transition.guardedAnimateFloat(
        initialValue = 0f,
        targetValue = (2 * Math.PI).toFloat(),
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 18_000, easing = LinearEasing),
            repeatMode = RepeatMode.Restart
        ),
        label = "auroraPhase"
    )
    val staticPhase = rememberStaticPhase(0.9f)
    // Speed pass (12 Dec 2026): the animated value is read inside the draw block, so each frame only redraws;
    // reading it here recomposed the host composable on every frame.
    drawWithContent {
        val phase = if (renderAnimationsStatic) staticPhase else animatedPhaseState.value
        val w = size.width
        val h = size.height
        val drift = sin(phase) * w * 0.08f
        if (fillBase) drawRect(
            color = base
        )
        val firstCenter = Offset(w * 0.88f + drift, h * 0.12f)
        val firstRadius = w * 0.72f
        drawCircle(
            brush = Brush.radialGradient(
                colors = listOf(accent.copy(alpha = accentAlpha), Color.Transparent),
                center = firstCenter,
                radius = firstRadius
            ),
            radius = firstRadius,
            center = firstCenter
        )
        val secondCenter = Offset(w * 0.08f - drift, h * 0.92f)
        val secondRadius = w * 0.56f
        drawCircle(
            brush = Brush.radialGradient(
                colors = listOf(accent.copy(alpha = accentAlpha * 0.7f), Color.Transparent),
                center = secondCenter,
                radius = secondRadius
            ),
            radius = secondRadius,
            center = secondCenter
        )
        drawContent()
    }
}

/** Fine particle drift for celebration/empty-state surfaces; deterministic seed. */
fun Modifier.particleDrift(
    color: Color,
    count: Int = 14,
    seed: Int = 42
): Modifier = composed {
    // Reduced motion: a fixed sprinkle of particles, no drift.
    // Both remembers stay unconditional (P2-5): the two branches used to
    // remember different slot counts, which crashes if reduced motion flips.
    val transition = rememberInfiniteTransition(label = "drift")
    val animatedTState = transition.guardedAnimateFloat(
        initialValue = 0f,
        targetValue = 1f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 24_000, easing = LinearEasing)
        ),
        label = "driftT"
    )
    val staticT = rememberStaticPhase(0.35f)
    // Keyed on seed AND count (P2-19): a count change used to keep the stale
    // list, so the surface showed the old particle count.
    val rnd = androidx.compose.runtime.remember(seed, count) { Random(seed) }
    val pts = androidx.compose.runtime.remember(seed, count) {
        List(count) {
            Triple(rnd.nextFloat(), rnd.nextFloat(), 0.4f + rnd.nextFloat() * 0.6f)
        }
    }
    // Speed pass (12 Dec 2026): the animated value is read inside the draw block, so each frame only redraws;
    // reading it here recomposed the host composable on every frame.
    drawWithContent {
        val t = if (renderAnimationsStatic) staticT else animatedTState.value
        drawContent()
        val w = size.width
        val h = size.height
        pts.forEach { (fx, fy, scale) ->
            val y = ((fy + t) % 1f) * h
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
 * specular band travels across the surface once per cycle.
 */
fun Modifier.shimmerSheen(
    color: Color,
    widthFraction: Float = 0.28f,
    durationMillis: Int = 5_200,
    alpha: Float = 0.10f
): Modifier = composed {
    // 2 Dec 2026 (Instinct): reduced-motion feature removed; the sheen always runs.
    // (On Robolectric it renders static, see renderAnimationsStatic above - tests only.)
    val transition = rememberInfiniteTransition(label = "sheen")
    val animatedTState = transition.guardedAnimateFloat(
        initialValue = -1f,
        targetValue = 2f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = durationMillis, easing = LinearEasing),
            repeatMode = RepeatMode.Restart
        ),
        label = "sheenT"
    )
    // Speed pass (12 Dec 2026): the animated value is read inside the draw block, so each frame only redraws;
    // reading it here recomposed the host composable on every frame.
    drawWithContent {
        val t = if (renderAnimationsStatic) 0.5f else animatedTState.value
        drawContent()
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
    // Content first, vignette over it (B-P1-8): the vignette used to be drawn
    // before the content, so the content painted over it and it was invisible.
    val w = size.width
    val h = size.height
    drawContent()
    drawRect(
        brush = Brush.radialGradient(
            colors = listOf(Color.Transparent, Color.Black.copy(alpha = strength)),
            center = Offset(w / 2f, h / 2f),
            radius = maxOf(w, h) * 0.75f
        )
    )
}

/** A fixed phase value for the static (reduced-motion) variant of an effect. */
@Composable
private fun rememberStaticPhase(value: Float): Float =
    androidx.compose.runtime.remember { value }
