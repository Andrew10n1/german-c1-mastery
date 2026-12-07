package com.example.ui.ds

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.InteractionSource
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.Modifier
import androidx.compose.ui.composed
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.unit.dp
import kotlinx.coroutines.delay

/**
 * Motion modifiers of Sonare tokens v1 (7 Dec 2026, foundation slice). Additive: nothing existing calls
 * them yet. Spec: docs/design/sonare-tokens.md section 4.
 */

/**
 * Turns the staggered reveal off for a subtree (tests, previews, hand-stepped screenshot clocks). Default on.
 * When off, [sonareReveal] draws its content fully visible from the first frame.
 */
val LocalSonareReveal = staticCompositionLocalOf { true }

/** Delay before reveal number [index] starts: 40 ms per step, no longer than the 8th step. */
fun sonareRevealDelayMs(index: Int): Int =
    index.coerceIn(0, SonareMotion.REVEAL_STAGGER_MAX_INDEX) * SonareMotion.REVEAL_STAGGER_MS

/**
 * Staggered entrance: fades in and rises 12 dp over [SonareMotion.ENTER_MS] (decelerate), after
 * [sonareRevealDelayMs] of [index]. Plays once per composition of the node, never loops, and never
 * replays on recomposition. Layout is unaffected (it only changes the draw layer), so lists do not jump.
 * Use it with the item's position: `Modifier.sonareReveal(index)`.
 */
fun Modifier.sonareReveal(index: Int = 0): Modifier = composed {
    val enabled = LocalSonareReveal.current
    val progress = remember { Animatable(if (enabled) 0f else 1f) }
    LaunchedEffect(Unit) {
        if (progress.value < 1f) {
            delay(sonareRevealDelayMs(index).toLong())
            progress.animateTo(1f, SonareMotion.enter())
        }
    }
    val travelPx = with(LocalDensity.current) { SonareMotion.REVEAL_TRAVEL_DP.dp.toPx() }
    graphicsLayer {
        val p = progress.value
        alpha = p
        translationY = (1f - p) * travelPx
    }
}

/**
 * The one press feedback: scales to [SonareMotion.PRESS_SCALE] (0.98) in [SonareMotion.PRESS_MS] (100 ms)
 * while [interactionSource] reports a press. Replaces `pressScale` (0.96) and `tactilePressScale` (0.972)
 * for new code. This modifier only draws; pair it with your own `clickable`/`selectable`, or use
 * [sonarePressable].
 */
fun Modifier.sonarePressScale(interactionSource: InteractionSource, enabled: Boolean = true): Modifier = composed {
    val pressed by interactionSource.collectIsPressedAsState()
    val scale by animateFloatAsState(
        targetValue = if (pressed && enabled) SonareMotion.PRESS_SCALE else 1f,
        animationSpec = SonareMotion.press(),
        label = "sonare_press"
    )
    graphicsLayer {
        scaleX = scale
        scaleY = scale
    }
}

/**
 * Pressable surface with the unified press feedback: [sonarePressScale] plus a `clickable` that has a
 * role and an optional spoken action label ([onClickLabel], for example "Öffnen"). No ripple (the scale
 * is the feedback). [haptics] adds the same light tick the buttons use.
 */
fun Modifier.sonarePressable(
    onClick: () -> Unit,
    enabled: Boolean = true,
    onClickLabel: String? = null,
    role: Role? = Role.Button,
    haptics: Boolean = false
): Modifier = composed {
    val source = remember { MutableInteractionSource() }
    val haptic = LocalHapticFeedback.current
    this.sonarePressScale(source, enabled).clickable(
        interactionSource = source,
        indication = null,
        enabled = enabled,
        onClickLabel = onClickLabel,
        role = role,
        onClick = {
            if (haptics) haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
            onClick()
        }
    )
}
