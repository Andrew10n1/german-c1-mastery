package com.example.domain.engine

/**
 * Pure playback-state decisions for the native video surface (Task 3 / Task 7).
 *
 * Kept free of Android/Compose so lifecycle, seeking, speed, error and recovery
 * transitions are unit-testable. The composable owns the actual MediaPlayer and
 * delegates every decision here.
 */
data class VideoPlayerState(
    val sourceKey: String? = null,
    val isPlaying: Boolean = false,
    val isBuffering: Boolean = false,
    val isFullscreen: Boolean = false,
    val positionMs: Int = 0,
    val durationMs: Int = 0,
    val speedIndex: Int = 1,
    val errorMessage: String? = null,
    val generation: Int = 0
) {
    companion object {
        val SPEEDS = listOf(0.75f, 1f, 1.25f, 1.5f)

        fun forSource(sourceKey: String, generation: Int = 0) =
            VideoPlayerState(sourceKey = sourceKey, generation = generation)

        fun clampSeek(positionMs: Int, durationMs: Int): Int =
            positionMs.coerceIn(0, durationMs.coerceAtLeast(0))

        fun nextSpeedIndex(currentIndex: Int): Int = (currentIndex + 1) % SPEEDS.size

        fun speedAt(index: Int): Float = SPEEDS[index.coerceIn(SPEEDS.indices)]

        /** Position carried across a prepared seek or a source switch. */
        fun withDuration(state: VideoPlayerState, durationMs: Int): VideoPlayerState =
            if (durationMs <= 0) state
            else state.copy(
                durationMs = durationMs,
                positionMs = clampSeek(state.positionMs, durationMs),
                isBuffering = false
            )

        fun onPlay(state: VideoPlayerState): VideoPlayerState =
            if (state.sourceKey == null || state.errorMessage != null) state
            else state.copy(isPlaying = true, isBuffering = false)

        fun onPause(state: VideoPlayerState): VideoPlayerState =
            state.copy(isPlaying = false, isBuffering = false)

        fun onBuffering(state: VideoPlayerState): VideoPlayerState =
            if (state.sourceKey == null) state else state.copy(isBuffering = true, isPlaying = false)

        fun onError(state: VideoPlayerState, message: String): VideoPlayerState =
            state.copy(isPlaying = false, isBuffering = false, errorMessage = message.ifBlank { "Das hat gerade nicht geklappt. Versuch es gleich nochmal." })

        fun onRecovered(state: VideoPlayerState): VideoPlayerState =
            state.copy(errorMessage = null, isBuffering = false)

        /** Switch source: nothing from the old media may leak into the new one. */
        fun switchSource(state: VideoPlayerState, sourceKey: String): VideoPlayerState =
            forSource(sourceKey, state.generation + 1)

        fun seek(state: VideoPlayerState, positionMs: Int): VideoPlayerState =
            if (state.sourceKey == null) state
            else state.copy(positionMs = clampSeek(positionMs, state.durationMs))

        fun cycleSpeed(state: VideoPlayerState): VideoPlayerState =
            state.copy(speedIndex = nextSpeedIndex(state.speedIndex))

        fun toggleFullscreen(state: VideoPlayerState): VideoPlayerState =
            state.copy(isFullscreen = !state.isFullscreen)

        /** Screen/lifecycle disposal: preserve only the source identity. */
        fun released(state: VideoPlayerState): VideoPlayerState =
            state.copy(isPlaying = false, isBuffering = false, positionMs = 0, durationMs = 0, generation = state.generation + 1)
    }
}
