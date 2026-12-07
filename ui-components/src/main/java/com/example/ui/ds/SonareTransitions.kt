package com.example.ui.ds

import androidx.compose.animation.EnterTransition
import androidx.compose.animation.ExitTransition
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
import androidx.compose.ui.unit.IntOffset

/**
 * Page transitions of Sonare tokens v1 (7 Dec 2026): top-level destinations crossfade in 160 ms; a pushed
 * screen rises 8 % of its height while fading in over 240 ms (decelerate) and the screen below fades out in
 * 200 ms; a pop mirrors the push (the screen below fades back in over 240 ms, the leaving screen sinks 8 %
 * while fading out in 200 ms with the accelerate curve). No scale, no routes or tags involved. Used by the
 * NavHost in MainActivity.
 */
object SonareTransitions {
    /** Top-level to top-level: the new tab fades in. */
    fun topLevelEnter(): EnterTransition =
        fadeIn(tween(SonareMotion.PAGE_TOP_LEVEL_MS, easing = SonareMotion.EaseEnter))

    /** Top-level to top-level: the old tab fades out at the same time (crossfade). */
    fun topLevelExit(): ExitTransition =
        fadeOut(tween(SonareMotion.PAGE_TOP_LEVEL_MS, easing = SonareMotion.EaseEnter))

    /** Push: slide up by [SonareMotion.PAGE_SLIDE_FRACTION] of the height and fade in. */
    fun pushEnter(): EnterTransition =
        slideInVertically(SonareMotion.enter<IntOffset>()) { height -> slideDistance(height) } +
            fadeIn(SonareMotion.enter<Float>())

    /** The screen under a push fades out. */
    fun pushExit(): ExitTransition = fadeOut(SonareMotion.exit<Float>())

    /** Pop: the screen below fades back in. */
    fun popEnter(): EnterTransition = fadeIn(SonareMotion.enter<Float>())

    /** Pop: the leaving screen sinks and fades out (mirror of [pushEnter]). */
    fun popExit(): ExitTransition =
        slideOutVertically(SonareMotion.exit<IntOffset>()) { height -> slideDistance(height) } +
            fadeOut(SonareMotion.exit<Float>())

    /** Vertical travel in px for a screen of [height] px: 8 %. */
    fun slideDistance(height: Int): Int = (height * SonareMotion.PAGE_SLIDE_FRACTION).toInt()
}
