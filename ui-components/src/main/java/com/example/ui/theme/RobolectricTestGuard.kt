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
