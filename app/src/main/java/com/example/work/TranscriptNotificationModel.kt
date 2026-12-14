package com.example.work

/**
 * Pure text and progress mapping for the foreground notification of the on-device transcription (14 Dec 2026).
 * No Android types, so it is unit-tested without a device. Phases are the strings of
 * [com.example.audio.LocalAsrStatus.phase] as the worker reports them.
 */
data class TranscriptNotificationState(
    val title: String,
    val text: String,
    /** 0..100, or null when the step has no measurable progress (the bar is indeterminate). */
    val percent: Int?
)

object TranscriptNotificationModel {
    const val TITLE = "Transkript wird erstellt"

    fun of(phase: String?, fraction: Float?, episodeTitle: String): TranscriptNotificationState {
        val name = episodeTitle.trim().ifEmpty { "Podcast-Folge" }
        return when (phase) {
            "MODEL_DOWNLOAD" -> TranscriptNotificationState(TITLE, "Sprachmodell wird geladen · $name", null)
            "AUDIO_DOWNLOAD" -> TranscriptNotificationState(TITLE, "Folge wird geladen · $name", null)
            "DECODING", "PUBLISHER_CHECK" -> TranscriptNotificationState(TITLE, "Audio wird vorbereitet · $name", null)
            "TRANSCRIBING" -> {
                val pct = percentOf(fraction)
                TranscriptNotificationState(
                    TITLE,
                    if (pct != null) "Auf diesem Gerät transkribiert: $pct % · $name" else "Auf diesem Gerät transkribiert · $name",
                    pct
                )
            }
            else -> TranscriptNotificationState(TITLE, "Wird vorbereitet · $name", null)
        }
    }

    /** Fraction 0..1 to whole percent; negative, NaN or null mean unknown. */
    fun percentOf(fraction: Float?): Int? =
        if (fraction == null || fraction.isNaN() || fraction < 0f) null else (fraction.coerceAtMost(1f) * 100).toInt()

    /** Only repaint the notification when what the learner reads changes (at most ~100 updates per episode). */
    fun shouldUpdate(previous: TranscriptNotificationState?, next: TranscriptNotificationState): Boolean = previous != next
}
