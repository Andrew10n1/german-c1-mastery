package com.example.ui.theme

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
