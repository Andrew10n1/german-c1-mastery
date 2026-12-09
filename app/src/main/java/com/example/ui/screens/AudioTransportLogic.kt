package com.example.ui.screens

import com.example.data.curriculum.HoerbuchLoader
import com.example.data.curriculum.HoerbuchSentence
import com.example.data.settings.PodcastSpeedPrefs
import kotlin.math.abs

/** What the follow loop does when a sentence segment is playing. */
internal enum class SegmentAction { NONE, STOP, RESTART }

/** A sentence as a share of the whole clip (0f..1f), for the sentence strip. */
internal data class SegmentFraction(val start: Float, val end: Float)

/**
 * Pure transport rules for the Hörbuch / Nachsprechen audio player (7 Dec 2026, UX audit A7).
 * No Android imports, so every rule is a plain JVM unit test. The screen owns the MediaPlayer
 * ([HoerbuchPlayer]); this object only decides speeds, skips, sentence jumps, loop steps and the
 * spoken position text.
 */
internal object AudioTransportLogic {
    /**
     * Speed steps, one list for every audio player (9 Dec 2026): the persisted [PodcastSpeedPrefs] steps, so a
     * speed chosen in the podcast player, Hörbuch, Nachsprechen or the session player carries to the others.
     * MediaPlayer PlaybackParams (API 23+, minSdk is 24) accept all of them.
     */
    val SPEEDS: List<Float> = PodcastSpeedPrefs.STEPS
    val DEFAULT_SPEED_INDEX = SPEEDS.indexOf(1.0f)
    const val SKIP_MS = 5_000L

    /** Within this time of a sentence start, "previous sentence" goes to the sentence before. */
    const val RESTART_THRESHOLD_MS = 1_500L

    fun speedAt(index: Int): Float = SPEEDS[index.coerceIn(0, SPEEDS.lastIndex)]

    /** Index of the step closest to [speed]; unknown values fall back to normal speed. */
    fun indexOfSpeed(speed: Float): Int {
        var best = DEFAULT_SPEED_INDEX
        var bestDiff = Float.MAX_VALUE
        SPEEDS.forEachIndexed { i, s ->
            val d = abs(s - speed)
            if (d < bestDiff) { bestDiff = d; best = i }
        }
        return best
    }

    /** "0,75×", "1×", "1,25×", "1,5×" (German decimal comma, no locale dependency). */
    fun speedLabel(speed: Float): String = PodcastSpeedPrefs.label(speed)

    /** Spoken form for TalkBack: "normales Tempo" or "0,75-fach". */
    fun speedSpoken(speed: Float): String =
        if (speed == 1.0f) "normales Tempo" else "${speedLabel(speed).removeSuffix("×")}-fach"

    /** Tag suffix for a speed chip: "0_75", "0_9", "1", "1_25". */
    fun speedTagSuffix(speed: Float): String = speedLabel(speed).removeSuffix("×").replace(',', '_')

    /** New position after skipping [deltaMs], kept inside the clip. */
    fun skipBy(positionMs: Long, deltaMs: Long, durationMs: Long): Long {
        val upper = if (durationMs > 0) durationMs else Long.MAX_VALUE
        return (positionMs + deltaMs).coerceIn(0L, upper)
    }

    /**
     * Sentence index "previous sentence" jumps to: the current sentence again when more than
     * [RESTART_THRESHOLD_MS] into it (like a music player), otherwise the one before. -1 when
     * there are no sentences.
     */
    fun previousSentence(sentences: List<HoerbuchSentence>, positionMs: Long): Int {
        if (sentences.isEmpty()) return -1
        val active = HoerbuchLoader.activeSentenceIndex(sentences, positionMs)
        if (active < 0) return 0
        val into = positionMs - sentences[active].startMs
        return if (into > RESTART_THRESHOLD_MS) active else (active - 1).coerceAtLeast(0)
    }

    /** Sentence index "next sentence" jumps to, or -1 at the last sentence / without sentences. */
    fun nextSentence(sentences: List<HoerbuchSentence>, positionMs: Long): Int {
        if (sentences.isEmpty()) return -1
        val active = HoerbuchLoader.activeSentenceIndex(sentences, positionMs)
        val next = active + 1
        return if (next <= sentences.lastIndex) next else -1
    }

    /**
     * Decision of the follow loop for a playing sentence segment ending at [segmentEndMs]
     * (<= 0 means no segment, the whole clip plays): nothing before the end, restart the sentence
     * when looping, stop otherwise.
     */
    fun segmentAction(positionMs: Long, segmentEndMs: Long, looping: Boolean): SegmentAction = when {
        segmentEndMs <= 0L || positionMs < segmentEndMs -> SegmentAction.NONE
        looping -> SegmentAction.RESTART
        else -> SegmentAction.STOP
    }

    /** Spoken duration: "0 Sekunden", "12 Sekunden", "1 Minute 5 Sekunden", "2 Minuten". */
    fun spokenDuration(ms: Long): String {
        val total = (ms.coerceAtLeast(0L) / 1000).toInt()
        val m = total / 60
        val s = total % 60
        val minutes = if (m == 1) "1 Minute" else "$m Minuten"
        val seconds = if (s == 1) "1 Sekunde" else "$s Sekunden"
        return when {
            m == 0 -> seconds
            s == 0 -> minutes
            else -> "$minutes $seconds"
        }
    }

    /** State text of the seek slider for TalkBack, e.g. "12 Sekunden von 1 Minute 5 Sekunden". */
    fun positionDescription(positionMs: Long, durationMs: Long): String =
        "${spokenDuration(positionMs)} von ${spokenDuration(durationMs)}"

    /** Sentence timeline as shares of the clip, clamped to 0..1, for the sentence strip. */
    fun segmentFractions(sentences: List<HoerbuchSentence>, durationMs: Long): List<SegmentFraction> {
        if (durationMs <= 0L) return emptyList()
        return sentences.map {
            SegmentFraction(
                (it.startMs.toFloat() / durationMs).coerceIn(0f, 1f),
                (it.endMs.toFloat() / durationMs).coerceIn(0f, 1f)
            )
        }
    }
}
