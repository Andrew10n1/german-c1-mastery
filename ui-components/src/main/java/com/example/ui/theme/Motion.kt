package com.example.ui.theme

import androidx.compose.animation.core.CubicBezierEasing
import androidx.compose.animation.core.Easing
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.LinearOutSlowInEasing
import androidx.compose.animation.core.TweenSpec
import androidx.compose.animation.core.tween

/**
 * Focus Stage motion tokens (item 21 of the immersion delta).
 *
 * One source of truth for durations, easings and springs. Screens read these
 * instead of hard-coding tween/spring specs.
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
    const val ENTER_MS = com.example.ui.ds.SonareMotion.ENTER_MS

    /** Layout motion: cards, ribbons, moving blocks. */
    const val LAYOUT_MS = 340

    /** Dramatic, one-per-screen moments: scene stage reveals, celebration. */
    const val DRAMATIC_MS = com.example.ui.ds.SonareMotion.REVEAL_MS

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

// 2 Dec 2026 (Instinct): the reduced-motion feature is removed app-wide on
// the owner's directive: no system-scale read (rememberReducedMotion /
// readReducedMotion), no LocalReducedMotion CompositionLocal, no
// reducedDuration collapse, no branches. Every animation always runs the
// full-motion path.
