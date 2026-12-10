package com.example.ui.theme

import androidx.compose.animation.core.animateFloat

/**
 * 10 Dec 2026 (Instinct): single source of truth for "running inside Robolectric".
 * Infinite animations and fast tickers must render static / stay parked under Robolectric:
 * an endless animation keeps composition work scheduled forever, so Compose never reaches
 * idle - the fork's next test then fails with AppNotIdle after 60 s or deadlocks inside
 * setContent, and CI's shard dies at the job timeout. On real devices everything animates.
 * First applied in ImmersiveEffects.kt; now repo-wide.
 */
val runningUnderRobolectric: Boolean by lazy {
    android.os.Build.FINGERPRINT.orEmpty().contains("robolectric", ignoreCase = true)
}

/**
 * Test-only escape hatch (10 Dec 2026): motion-verification tests that drive
 * compose.mainClock manually (e.g. StartupSkeletonMotionTest) set this to true to exercise
 * the REAL animation under Robolectric. Must be reset in finally - a forgotten true lets an
 * infinite animation keep the fork busy for every later test (the poison this file exists
 * to remove). Never set from app code.
 */
@Volatile
var forceAnimationsUnderRobolectric: Boolean = false

/** True when composables must render static: under Robolectric without the test escape hatch. */
val renderAnimationsStatic: Boolean
    get() = runningUnderRobolectric && !forceAnimationsUnderRobolectric

/**
 * Guarded InfiniteTransition.animateFloat (10 Dec 2026): under Robolectric the animation is
 * never registered and a constant initialValue state is returned, so composition can idle;
 * on a device it delegates to the real animateFloat. Infinite animations in shared ds/theme
 * components (skeleton pulses, glow sweeps, waveform phases) were the remaining source that
 * kept ComposeIdlingResource advancing the clock forever (AppNotIdle / setContent livelock
 * on CI). Finite animateFloatAsState is unaffected and needs no guard.
 */
@androidx.compose.runtime.Composable
fun androidx.compose.animation.core.InfiniteTransition.guardedAnimateFloat(
    initialValue: Float,
    targetValue: Float,
    animationSpec: androidx.compose.animation.core.InfiniteRepeatableSpec<Float>,
    label: String = "FloatAnimation"
): androidx.compose.runtime.State<Float> =
    if (renderAnimationsStatic) {
        androidx.compose.runtime.remember { androidx.compose.runtime.mutableStateOf(initialValue) }
    } else {
        animateFloat(initialValue = initialValue, targetValue = targetValue, animationSpec = animationSpec, label = label)
    }
