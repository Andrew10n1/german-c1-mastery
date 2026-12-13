package com.example.domain.engine

import kotlin.math.roundToInt

/**
 * Rhythm and fluency of one spoken take, measured on the device (12 Dec 2026, speaking-feedback upgrade).
 *
 * Input is the loudness trace the Android recogniser reports while it listens (onRmsChanged, roughly every 10-100 ms) and
 * the number of recognised words. From it we take what fluency research measures and a loudness curve can actually show:
 *  - the speaking span (first to last voiced moment, so the recogniser's trailing silence no longer inflates the time),
 *  - silent pauses of at least [MIN_PAUSE_MS] inside the span, their count and the longest one,
 *  - speech rate (words per span minute), articulation rate (words per voiced minute) and the mean length of run
 *    (words between two pauses).
 * Voiced vs silent is decided against the take's own noise floor, so a loud room or a quiet phone does not flip it. When
 * the trace has no usable contrast (too short, flat, or missing) [analyze] returns null and the screen shows nothing
 * rather than a guess. Everything here is a Schätzung from loudness, not a phonetic analysis, and the UI says so.
 *
 * [compareToModel] sets the learner's span against the native sentence's length in the real recording (Hörbuch segment),
 * which is the honest "native model" we have: same sentence, same words, a real speaker.
 */
object SpeechRhythm {
    /** Silent stretches shorter than this are normal articulation gaps (stops, breaths between syllables). */
    const val MIN_PAUSE_MS = 400L
    const val LONG_PAUSE_MS = 1000L
    const val MIN_SAMPLES = 8
    const val MIN_SPAN_MS = 700L
    /** Below this dB contrast between floor and peak the trace cannot separate speech from silence. */
    const val MIN_CONTRAST_DB = 2.5f
    /** A single gap between two samples longer than this means the trace has a hole, not a pause. */
    private const val MAX_SAMPLE_GAP_MS = 600L

    data class LoudnessSample(val tMs: Long, val db: Float)

    data class Rhythm(
        val words: Int,
        /** First to last voiced moment. */
        val spanMs: Long,
        val voicedMs: Long,
        val pausesMs: List<Long>,
        val speechWpm: Int?,
        val articulationWpm: Int?,
        /** Words per run between pauses; null with fewer than 3 words. */
        val meanLengthOfRun: Double?
    ) {
        val pauseCount: Int get() = pausesMs.size
        val longPauseCount: Int get() = pausesMs.count { it >= LONG_PAUSE_MS }
        val longestPauseMs: Long get() = pausesMs.maxOrNull() ?: 0L
        val pauseShare: Double get() = if (spanMs <= 0) 0.0 else pausesMs.sum().toDouble() / spanMs
    }

    private fun percentile(sorted: List<Float>, p: Double): Float {
        if (sorted.isEmpty()) return 0f
        val i = ((sorted.size - 1) * p).roundToInt().coerceIn(0, sorted.size - 1)
        return sorted[i]
    }

    fun analyze(samples: List<LoudnessSample>, words: Int): Rhythm? {
        if (samples.size < MIN_SAMPLES || words <= 0) return null
        val s = samples.sortedBy { it.tMs }
        val sorted = s.map { it.db }.sorted()
        val floor = percentile(sorted, 0.1)
        val peak = percentile(sorted, 0.9)
        if (peak - floor < MIN_CONTRAST_DB) return null
        val threshold = floor + 0.35f * (peak - floor)
        val voiced = s.map { it.db >= threshold }
        val first = voiced.indexOfFirst { it }
        val last = voiced.indexOfLast { it }
        if (first < 0 || last <= first) return null
        val span = s[last].tMs - s[first].tMs
        if (span < MIN_SPAN_MS) return null
        val pauses = ArrayList<Long>()
        var voicedMs = 0L
        var lastVoicedT = s[first].tMs
        var inSilence = false
        for (i in first + 1..last) {
            val dt = (s[i].tMs - s[i - 1].tMs).coerceAtLeast(0)
            if (dt > MAX_SAMPLE_GAP_MS && !voiced[i - 1] && !voiced[i]) return null
            if (voiced[i]) {
                if (inSilence) {
                    val gap = s[i].tMs - lastVoicedT
                    if (gap >= MIN_PAUSE_MS) pauses += gap
                    inSilence = false
                } else {
                    voicedMs += dt
                }
                lastVoicedT = s[i].tMs
            } else {
                inSilence = true
            }
        }
        // Short silences count as speaking time (articulation), only real pauses are taken out.
        val voicedTotal = (span - pauses.sum()).coerceAtLeast(voicedMs).coerceAtMost(span)
        val speechWpm = (words * 60_000.0 / span).roundToInt().coerceIn(0, 400)
        val artWpm = if (voicedTotal > 0) (words * 60_000.0 / voicedTotal).roundToInt().coerceIn(0, 400) else null
        val mlr = if (words >= 3) words.toDouble() / (pauses.size + 1) else null
        return Rhythm(words, span, voicedTotal, pauses, speechWpm, artWpm, mlr)
    }

    enum class TempoBand { FASTER, ON_PACE, A_BIT_SLOWER, MUCH_SLOWER }

    data class ModelComparison(val learnerMs: Long, val modelMs: Long, val ratio: Double, val band: TempoBand) {
        /** "1,4×" with a German decimal comma. */
        val ratioLabel: String get() = String.format(java.util.Locale.GERMANY, "%.1f×", ratio)
    }

    /** [modelMs] is the native sentence's length in the original recording at normal speed. */
    fun compareToModel(learnerSpanMs: Long, modelMs: Long): ModelComparison? {
        if (learnerSpanMs <= 0 || modelMs < 600) return null
        val r = learnerSpanMs.toDouble() / modelMs
        val band = when {
            r < 0.8 -> TempoBand.FASTER
            r <= 1.2 -> TempoBand.ON_PACE
            r <= 1.5 -> TempoBand.A_BIT_SLOWER
            else -> TempoBand.MUCH_SLOWER
        }
        return ModelComparison(learnerSpanMs, modelMs, r, band)
    }

    private val PAUSE_PUNCT = Regex("[,;:–—]")
    private val CHUNK_BREAK_BEFORE = setOf(
        "und", "aber", "oder", "denn", "weil", "dass", "wenn", "als", "ob", "obwohl", "damit", "während", "nachdem", "bevor",
        "sondern", "sodass", "falls", "bis", "seit", "seitdem"
    )

    /** Where a native speaker may pause: commas, colons, dashes. A sentence end is not counted. */
    fun naturalPausePoints(target: String): Int = PAUSE_PUNCT.findAll(target.trim().trimEnd('.', '!', '?', '…')).count()

    /**
     * Sense groups (Sinngruppen) for chunked speaking: split at pause punctuation and before a conjunction, keeping each group
     * at least three words so it is a real phrase. Rule-based; a learner who speaks group by group without stopping inside a
     * group sounds fluent even at a slower pace.
     */
    fun senseGroups(target: String): List<String> {
        val tokens = target.trim().split(Regex("\\s+")).filter { it.isNotBlank() }
        if (tokens.size < 6) return listOf(target.trim())
        val groups = ArrayList<MutableList<String>>()
        var cur = mutableListOf<String>()
        for (tok in tokens) {
            val bare = tok.lowercase().trim { !it.isLetter() }
            if (bare in CHUNK_BREAK_BEFORE && cur.size >= 3) { groups += cur; cur = mutableListOf() }
            cur += tok
            if (PAUSE_PUNCT.containsMatchIn(tok.takeLast(1)) && cur.size >= 3) { groups += cur; cur = mutableListOf() }
        }
        if (cur.isNotEmpty()) {
            if (cur.size < 3 && groups.isNotEmpty()) groups.last().addAll(cur) else groups += cur
        }
        return groups.map { it.joinToString(" ") }
    }

    /** The one rhythm tip that matters most for this take, or null when rhythm needs no comment. German, plain. */
    fun rhythmTip(target: String, rhythm: Rhythm?, model: ModelComparison?): String? {
        if (rhythm == null) return null
        val allowed = naturalPausePoints(target)
        val extra = rhythm.pauseCount - allowed
        if (extra >= 2 || rhythm.longPauseCount >= 1 && extra >= 1) {
            val groups = senseGroups(target)
            return if (groups.size > 1) {
                "Du hast ${rhythm.pauseCount}× pausiert, das Vorbild hat ${if (allowed == 0) "keine Pausenstelle" else "$allowed Pausenstelle" + (if (allowed == 1) "" else "n")}. " +
                    "Sprich in Sinngruppen und halte nur zwischen ihnen an: " + groups.joinToString(" | ")
            } else {
                "Du hast ${rhythm.pauseCount}× pausiert. Lies den Satz einmal still, dann sprich ihn in einem Atemzug."
            }
        }
        return when (model?.band) {
            TempoBand.MUCH_SLOWER -> "Du brauchst ${model.ratioLabel} so lange wie das Vorbild. Hör es bei 0,75× und sprich gleichzeitig mit (Shadowing), dann bei 1×."
            TempoBand.A_BIT_SLOWER -> "Fast im Tempo (${model.ratioLabel}). Noch einmal, und verbinde die Wörter innerhalb einer Sinngruppe."
            TempoBand.FASTER -> "Schneller als das Vorbild (${model.ratioLabel}). Tempo ist gut, achte aber darauf, dass jedes Wort ankommt."
            else -> null
        }
    }
}
