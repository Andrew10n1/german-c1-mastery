package com.example.ui.ds

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.togetherWith
import androidx.compose.animation.ContentTransform
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.composed
import androidx.compose.ui.graphics.graphicsLayer
import kotlinx.coroutines.delay

/**
 * Motion and reward helpers (11 Dec 2026, premium redesign slice 4). Tasteful and short: every curve is a
 * decelerate tween of 160-300 ms (fills up to 700 ms), no bounce, no overshoot, no looping. Reduced motion
 * is removed app-wide by owner directive (see docs/changes/2026-12-02-reduced-motion-removal.md); like
 * [sonareReveal] these honour [LocalSonareReveal], so tests and hand-stepped renders show the end state.
 */

/** Scale a settling node starts from; it ends at 1 with no overshoot. */
const val SONARE_SETTLE_FROM = 0.96f

/**
 * Settle-in for a reward element: fades in while scaling 0.96 to 1 over [SonareMotion.ENTER_MS] after
 * [delayMs]. Draw-layer only, so layout never jumps. Plays once per composition.
 */
fun Modifier.sonareSettle(delayMs: Int = 0): Modifier = composed {
    val enabled = LocalSonareReveal.current
    val progress = remember { Animatable(if (enabled) 0f else 1f) }
    LaunchedEffect(Unit) {
        if (progress.value < 1f) {
            delay(delayMs.toLong())
            progress.animateTo(1f, SonareMotion.enter())
        }
    }
    graphicsLayer {
        val p = progress.value
        alpha = p
        val s = SONARE_SETTLE_FROM + (1f - SONARE_SETTLE_FROM) * p
        scaleX = s
        scaleY = s
    }
}

/**
 * A bar or ring fraction that fills from 0 to [target] once, after [delayMs] (decelerate, [durationMs]).
 * Returns [target] at once when reveals are off. Later changes of [target] animate from where it is.
 */
@Composable
fun rememberSonareFill(target: Float, delayMs: Int = 0, durationMs: Int = 700): Float {
    val enabled = LocalSonareReveal.current
    var started by remember { mutableStateOf(!enabled) }
    LaunchedEffect(Unit) { started = true }
    val shown by animateFloatAsState(
        targetValue = if (started) target.coerceIn(0f, 1f) else 0f,
        animationSpec = if (enabled) tween(durationMs, delayMillis = delayMs, easing = SonareMotion.EaseEnter) else tween(0),
        label = "sonare_fill"
    )
    return shown
}

/** Step change inside a screen (for example answer, adjust, feedback): quick cross-fade, no travel. */
fun sonareStepFade(): ContentTransform =
    fadeIn(tween(SonareMotion.ENTER_MS, delayMillis = SonareMotion.FEEDBACK_MS / 2, easing = SonareMotion.EaseEnter)) togetherWith
        fadeOut(tween(SonareMotion.FEEDBACK_MS, easing = SonareMotion.EaseExit))
