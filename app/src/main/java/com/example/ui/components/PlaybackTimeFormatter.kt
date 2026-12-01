package com.example.ui.components

import java.util.Locale

/** Formats a non-negative playback position in milliseconds as M:SS. */
internal fun formatPlaybackTimeMs(ms: Int): String {
    val totalSeconds = (ms / 1000).coerceAtLeast(0)
    return "%d:%02d".format(Locale.US, totalSeconds / 60, totalSeconds % 60)
}
