package com.example.ui.theme

import android.database.ContentObserver
import android.provider.Settings
import androidx.compose.animation.core.CubicBezierEasing
import androidx.compose.animation.core.Easing
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.LinearOutSlowInEasing
import androidx.compose.animation.core.TweenSpec
import androidx.compose.animation.core.tween
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.State
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.platform.LocalContext

/**
 * Focus Stage motion tokens (item 21 of the immersion delta).
 *
 * One source of truth for durations, easings and springs. Screens read these
 * instead of hard-coding tween/spring specs, and every animation collapses to
 * its reduced-motion equivalent when the system animation scales are off.
 *
 * Durations follow the design standard: 120–240 ms for feedback, 240–400 ms
 * for layout and scene changes.
 */
object Motion {
    /** Micro feedback: presses, ticks, checkmarks. */
    const val FAST_MS = 120

    /** Perceptible feedback: haptic-paired confirmations, small state changes. */
    const val FEEDBACK_MS = 180

    /** Enter transitions: content appearing on a screen. */
    const val ENTER_MS = 240

    /** Layout motion: cards, ribbons, moving blocks. */
    const val LAYOUT_MS = 340

    /** Dramatic, one-per-screen moments: scene stage reveals, celebration. */
    const val DRAMATIC_MS = 400

    /** Slow ambient drift of the scene stage artwork (parallax), not a state change. */
    const val SCENE_DRIFT_MS = 12_000

    /** Enter easing — decelerate into place. */
    val easeEnter: Easing = FastOutSlowInEasing

    /** Exit easing — accelerate out. */
    val easeExit: Easing = CubicBezierEasing(0.3f, 0f, 0.7f, 1f)

    /** Emphasised decelerate for dramatic reveals. */
    val easeReveal: Easing = LinearOutSlowInEasing

    fun <T> spec(durationMs: Int, easing: Easing = easeEnter): TweenSpec<T> =
        tween(durationMillis = durationMs, easing = easing)
}

/**
 * Whether the user (or the system) has asked for minimal animation.
 * Reads the two global animation scales; either at 0 means reduced motion.
 * Provided at the theme root as [LocalReducedMotion].
 */
@Composable
fun rememberReducedMotion(): State<Boolean> {
    val context = LocalContext.current
    val reduced = remember { mutableStateOf(readReducedMotion(context)) }

    DisposableEffect(context) {
        val resolver = context.contentResolver
        val observer = object : ContentObserver(null) {
            override fun onChange(selfChange: Boolean) {
                reduced.value = readReducedMotion(context)
            }
        }
        val uris = listOf(
            Settings.Global.getUriFor(Settings.Global.ANIMATOR_DURATION_SCALE),
            Settings.Global.getUriFor(Settings.Global.TRANSITION_ANIMATION_SCALE)
        )
        uris.forEach { resolver.registerContentObserver(it, false, observer) }
        onDispose { uris.forEach { resolver.unregisterContentObserver(observer) } }
    }
    return reduced
}

private fun readReducedMotion(context: android.content.Context): Boolean {
    val resolver = context.contentResolver
    val animator = Settings.Global.getFloat(resolver, Settings.Global.ANIMATOR_DURATION_SCALE, 1f)
    val transition = Settings.Global.getFloat(resolver, Settings.Global.TRANSITION_ANIMATION_SCALE, 1f)
    if (animator == 0f || transition == 0f) return true
    // Low-power mode gets the same static treatment: ambient loops and
    // decorative motion drop to their still fallbacks while it is on.
    val powerManager = context.getSystemService(android.content.Context.POWER_SERVICE)
        as? android.os.PowerManager
    return powerManager?.isPowerSaveMode ?: false
}

/** CompositionLocal provided by [GermanC1Theme]; defaults to false in previews/tests. */
val LocalReducedMotion = staticCompositionLocalOf { false }

/**
 * Collapse a duration to 0 ms under reduced motion, so every `tween` that
 * routes through here keeps its target state but skips the motion.
 */
fun reducedDuration(reducedMotion: Boolean, durationMs: Int): Int =
    if (reducedMotion) 0 else durationMs
