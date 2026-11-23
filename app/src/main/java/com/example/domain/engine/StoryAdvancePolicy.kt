package com.example.domain.engine

/**
 * Pure auto-advance decision for story audio playback (extracted from
 * StoryRoute so the Composable renders state, not business logic).
 *
 * The playing→stopped edge auto-advances to the next narration line only when
 * no deliberate stop (pause, tap, scene change) is pending.
 */
object StoryAdvancePolicy {
    data class StopEdgeResult(
        val shouldAdvance: Boolean,
        val remainingSuppressedStops: Int,
    )

    fun onPlayingStateChanged(
        wasPlaying: Boolean,
        isPlayingNow: Boolean,
        suppressedStops: Int,
        canAdvance: Boolean,
    ): StopEdgeResult {
        val ended = wasPlaying && !isPlayingNow
        if (!ended) return StopEdgeResult(false, suppressedStops)
        return if (suppressedStops > 0) {
            StopEdgeResult(shouldAdvance = false, remainingSuppressedStops = suppressedStops - 1)
        } else {
            StopEdgeResult(shouldAdvance = canAdvance, remainingSuppressedStops = 0)
        }
    }
}
