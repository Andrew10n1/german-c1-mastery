package com.example.domain.engine

import com.example.audio.PublishedTranscriptCue

/**
 * Fast-speech dictation from real podcast audio (12 Dec 2026, owner focus: understanding fast informal speech).
 * Picks timed transcript cues that make a good dictation line and ranks the fastest speech first, so the learner
 * trains on the parts that are hardest to follow. Pure: the text is the publisher's own cue, nothing is written.
 */
object FastSpeechDictation {
    data class Line(val text: String, val startMs: Long, val endMs: Long) {
        val words: Int get() = text.trim().split(Regex("\\s+")).count { it.any(Char::isLetter) }
        /** Words per second of the original recording. */
        val rate: Double get() = words * 1000.0 / (endMs - startMs).coerceAtLeast(1)
    }

    const val MIN_WORDS = 4
    const val MAX_WORDS = 18
    const val MIN_MS = 1_000L
    const val MAX_MS = 9_000L
    /** Below this rate the line is not fast speech (about 2 words per second is slow, careful reading). */
    const val MIN_RATE = 2.2

    fun lines(cues: List<PublishedTranscriptCue>, max: Int = 12): List<Line> =
        cues.mapNotNull { c ->
            val s = c.startMs ?: return@mapNotNull null
            val e = c.endMs ?: return@mapNotNull null
            val text = c.text.replace(Regex("\\s+"), " ").trim()
            if (text.isEmpty() || text.startsWith("[") || text.startsWith("(")) return@mapNotNull null
            Line(text, s, e).takeIf { l ->
                l.words in MIN_WORDS..MAX_WORDS && (e - s) in MIN_MS..MAX_MS && l.rate >= MIN_RATE
            }
        }.distinctBy { it.text.lowercase() }
            .sortedWith(compareByDescending<Line> { it.rate }.thenBy { it.startMs })
            .take(max)

    /** Playback speeds offered: slower to decode, natural, faster to stretch. */
    val SPEEDS: List<Float> = listOf(0.75f, 1.0f, 1.25f)
}
