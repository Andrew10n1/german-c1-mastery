package com.example.ui.ds

import android.annotation.SuppressLint
import android.os.Build
import android.view.HapticFeedbackConstants
import android.view.View
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.platform.LocalView

/** The three feedback moments of Sonare tokens v1. */
enum class SonareFeedbackKind { Correct, Wrong, Goal }

/**
 * Haptic feedback for answers and goals (foundation slice A8, 7 Dec 2026). Use it where the learner needs to
 * feel a result: [correct] (confirm tick), [wrong] (reject buzz), [goal] (one long press when a daily goal is
 * reached). Taps keep their own light tick (`TextHandleMove`, see AppButton).
 *
 * - API 30+: `CONFIRM` / `REJECT` from `HapticFeedbackConstants`. Below API 30 [correct] and [wrong] do nothing
 *   (no half-matching vibration); [goal] uses `LONG_PRESS`, which exists on every API level.
 * - Never throws: no view, a detached view, haptics switched off by the user or the test environment
 *   (Robolectric) all end in a quiet no-op.
 * - Haptics only. Sound is not part of this helper (owner rule: nothing plays unasked).
 */
class SonareFeedback(private val view: View?) {
    fun correct(): Boolean = perform(SonareFeedbackKind.Correct)
    fun wrong(): Boolean = perform(SonareFeedbackKind.Wrong)
    fun goal(): Boolean = perform(SonareFeedbackKind.Goal)

    /** Fires [kind]; true when a haptic was requested (the system may still decline it). */
    fun perform(kind: SonareFeedbackKind): Boolean {
        val target = view ?: return false
        val constant = sonareHapticConstant(kind, Build.VERSION.SDK_INT)
        if (constant == NO_HAPTIC) return false
        return try {
            if (!target.isHapticFeedbackEnabled) return false
            target.performHapticFeedback(constant)
            true
        } catch (_: RuntimeException) {
            false
        }
    }
}

/** Marker for "no haptic on this API level". */
const val NO_HAPTIC = -1

/** The `HapticFeedbackConstants` value for [kind] on [sdkInt], or [NO_HAPTIC]. Pure, so it is unit-tested. */
@SuppressLint("InlinedApi")
fun sonareHapticConstant(kind: SonareFeedbackKind, sdkInt: Int): Int = when (kind) {
    SonareFeedbackKind.Correct -> if (sdkInt >= 30) HapticFeedbackConstants.CONFIRM else NO_HAPTIC
    SonareFeedbackKind.Wrong -> if (sdkInt >= 30) HapticFeedbackConstants.REJECT else NO_HAPTIC
    SonareFeedbackKind.Goal -> HapticFeedbackConstants.LONG_PRESS
}

/** A [SonareFeedback] bound to the current window's view. Cheap to call in any composable. */
@Composable
fun rememberSonareFeedback(): SonareFeedback {
    val view = LocalView.current
    return remember(view) { SonareFeedback(view) }
}
