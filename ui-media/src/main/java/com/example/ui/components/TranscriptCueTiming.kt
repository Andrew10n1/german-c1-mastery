package com.example.ui.components

/**
 * Whether a transcript cue is active at the current playhead.
 *
 * The start is inclusive and the end is exclusive. A missing timestamp or an
 * inactive player never highlights a cue.
 */
internal fun isTranscriptCueActive(
    startMs: Long?,
    endMs: Long?,
    positionMs: Long,
    isPlayerActive: Boolean
): Boolean =
    isPlayerActive &&
        startMs != null &&
        endMs != null &&
        positionMs >= startMs &&
        positionMs < endMs
