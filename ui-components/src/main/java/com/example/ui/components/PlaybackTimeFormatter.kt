package com.example.ui.components

import java.util.Locale

/**
 * Formats an elapsed playback position or duration as M:SS.
 *
 * Negative values are clamped to zero. Minutes are not capped at 59, so
 * long media remains elapsed-time notation (for example, 60:00).
 */
fun formatPlaybackTimeMs(milliseconds: Int): String {
    val totalSeconds = (milliseconds / 1000).coerceAtLeast(0)
    return "%d:%02d".format(Locale.US, totalSeconds / 60, totalSeconds % 60)
}
