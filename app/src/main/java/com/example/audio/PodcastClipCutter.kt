package com.example.audio

/**
 * Cuts a cached on-device Whisper transcript into short practice clips (9 Dec 2026). Pure Kotlin, no model, no
 * network, nothing persisted: clips are recomputed from the transcript cache each time, so no second copy of the text exists.
 *
 * Boundaries come from the cue timings only. Whisper gives no speaker labels, so a "turn" is approximated by a pause
 * between cues ([Config.turnGapMs]) and by sentence-final punctuation; this is a heuristic, not diarization.
 * The text of a clip is always Whisper's own output, joined verbatim; only the time of the pieces of an over-long cue
 * is an estimate (split proportionally to character count at sentence ends).
 *
 * Scoring is deterministic and says nothing about CEFR: it measures speech rate, sentence length and the share of
 * rare words (rank list de_frequency_ranks.json), and the UI labels it as an automatic measure.
 */
object PodcastClipCutter {

    data class Config(
        val minMs: Long = 45_000L,
        val targetMs: Long = 75_000L,
        val maxMs: Long = 120_000L,
        /** A pause at least this long counts as a speaker turn / topic break. */
        val turnGapMs: Long = 1_200L,
        /** A pause this long is silence/music/ad: never inside a clip. */
        val breakGapMs: Long = 6_000L,
        /** Cues shorter than this (ms) or with fewer than [minUnitWords] words are merged into a neighbour. */
        val shortUnitMs: Long = 1_500L,
        val minUnitWords: Int = 3,
        val tailPadMs: Long = 250L,
        /** Clips scoring below this are dropped (music, garbage, hallucinated loops). */
        val minScore: Int = 25,
    )

    /** One timed piece of transcript text (a cue, or part of an over-long cue). */
    data class Piece(val text: String, val startMs: Long, val endMs: Long)

    data class Clip(
        val index: Int,
        val startMs: Long,
        val endMs: Long,
        /** Whisper's own text for this span, verbatim. */
        val text: String,
        val wordCount: Int,
        val sentenceCount: Int,
        val wordsPerMinute: Int,
        val avgSentenceWords: Float,
        /** Share (0..1) of words that are rarer than rank 5000 or missing from the 10k list. */
        val rareShare: Float,
        /** 0..100 automatic suitability for C1 listening practice. */
        val score: Int,
    ) {
        val durationMs: Long get() = endMs - startMs
    }

    fun cut(cues: List<PublishedTranscriptCue>, rankOf: (String) -> Int, config: Config = Config()): List<Clip> {
        val units = toUnits(cues, config)
        val pieces = chooseSpans(units, config)
        val clips = pieces.mapNotNull { (from, to) -> buildClip(units, from, to, rankOf, config) }
        return clips.filter { it.score >= config.minScore }.mapIndexed { i, c -> c.copy(index = i + 1) }
    }

    // ---- units -----------------------------------------------------------------------------------------

    internal fun toUnits(cues: List<PublishedTranscriptCue>, config: Config): List<Piece> {
        val timed = cues.mapNotNull { c ->
            val s = c.startMs ?: return@mapNotNull null
            val e = c.endMs ?: return@mapNotNull null
            val t = c.text.replace(Regex("\\s+"), " ").trim()
            if (t.isEmpty() || e <= s || s < 0) null else Piece(t, s, e)
        }.sortedBy { it.startMs }
        val split = timed.flatMap { splitLong(it, config.maxMs) }
        return mergeShort(split, config)
    }

    /** Splits a cue longer than [maxMs] at sentence ends; time is proportional to characters (an estimate). */
    internal fun splitLong(unit: Piece, maxMs: Long): List<Piece> {
        if (unit.endMs - unit.startMs <= maxMs) return listOf(unit)
        val sentences = SENTENCE_SPLIT.split(unit.text).map { it.trim() }.filter { it.isNotEmpty() }
        if (sentences.size < 2) return listOf(unit)
        val total = sentences.sumOf { it.length }.toDouble()
        val dur = (unit.endMs - unit.startMs).toDouble()
        var acc = 0
        return sentences.map { s ->
            val a = unit.startMs + (dur * acc / total).toLong()
            acc += s.length
            val b = unit.startMs + (dur * acc / total).toLong()
            Piece(s, a, maxOf(b, a + 1))
        }
    }

    /** A too-short unit is merged into the next one when no turn-length pause separates them. */
    private fun mergeShort(units: List<Piece>, config: Config): List<Piece> {
        fun short(u: Piece) = u.endMs - u.startMs < config.shortUnitMs || wordCount(u.text) < config.minUnitWords
        val out = ArrayList<Piece>()
        var cur: Piece? = null
        for (u in units) {
            val c = cur
            cur = if (c == null) u
            else if (short(c) && u.startMs - c.endMs < config.turnGapMs) Piece(c.text + " " + u.text, c.startMs, u.endMs)
            else { out += c; u }
        }
        cur?.let { out += it }
        return out
    }

    // ---- spans -----------------------------------------------------------------------------------------

    /** Inclusive unit index ranges, in order, non-overlapping. */
    internal fun chooseSpans(units: List<Piece>, config: Config): List<Pair<Int, Int>> {
        val spans = ArrayList<Pair<Int, Int>>()
        var i = 0
        while (i < units.size) {
            var bestEnd = -1
            var bestScore = Double.NEGATIVE_INFINITY
            var j = i
            while (j < units.size) {
                if (j > i && units[j].startMs - units[j - 1].endMs >= config.breakGapMs) break
                val dur = units[j].endMs - units[i].startMs
                if (dur > config.maxMs) break
                if (dur >= config.minMs) {
                    val s = boundaryScore(units, j, config) - Math.abs(dur - config.targetMs) / 1000.0
                    if (s > bestScore) { bestScore = s; bestEnd = j }
                }
                j++
            }
            // No valid span from this start (too short before a break, or a unit longer than max): advance one unit.
            if (bestEnd >= 0) { spans += i to bestEnd; i = bestEnd + 1 } else i++
        }
        return spans
    }

    /** Higher = a better place to end a clip: a long pause after it, or a sentence end, or the end of the transcript. */
    private fun boundaryScore(units: List<Piece>, j: Int, config: Config): Double {
        val gap = if (j + 1 < units.size) units[j + 1].startMs - units[j].endMs else config.breakGapMs
        var s = minOf(gap, config.breakGapMs) / 1000.0 * 2.0
        if (gap >= config.turnGapMs) s += 6.0
        if (SENTENCE_END.containsMatchIn(units[j].text)) s += 8.0 else s -= 10.0
        return s
    }

    // ---- scoring ---------------------------------------------------------------------------------------

    private fun buildClip(units: List<Piece>, from: Int, to: Int, rankOf: (String) -> Int, config: Config): Clip? {
        val slice = units.subList(from, to + 1)
        val text = slice.joinToString(" ") { it.text }
        val start = slice.first().startMs
        val nextStart = units.getOrNull(to + 1)?.startMs ?: Long.MAX_VALUE
        val end = minOf(slice.last().endMs + config.tailPadMs, nextStart)
        val words = tokens(text)
        if (words.isEmpty()) return null
        val spanSec = (end - start) / 1000.0
        val wpm = (words.size / spanSec * 60.0).toInt()
        val sentences = SENTENCE_SPLIT.split(text).count { tokens(it).isNotEmpty() }.coerceAtLeast(1)
        val avgSentence = words.size.toFloat() / sentences
        val rare = words.count { rankOf(it.lowercase()).let { r -> r == Int.MAX_VALUE || r > RARE_RANK } }.toFloat() / words.size
        val repeated = repeatShare(slice)
        return Clip(0, start, end, text, words.size, sentences, wpm, avgSentence, rare, score(wpm, avgSentence, rare, repeated))
    }

    /** 0..100: three equally weighted triangular fits to the C1-listening sweet spot, minus a loop/garbage penalty. */
    internal fun score(wpm: Int, avgSentenceWords: Float, rareShare: Float, repeatedShare: Float = 0f): Int {
        val rate = fit(wpm.toFloat(), low = 90f, idealLow = 130f, idealHigh = 190f, high = 250f)
        val sentence = fit(avgSentenceWords, low = 5f, idealLow = 12f, idealHigh = 26f, high = 42f)
        val rareFit = fit(rareShare, low = 0.02f, idealLow = 0.12f, idealHigh = 0.35f, high = 0.60f)
        val base = (rate + sentence + rareFit) / 3f * 100f
        return (base * (1f - repeatedShare.coerceIn(0f, 1f))).toInt().coerceIn(0, 100)
    }

    private fun fit(v: Float, low: Float, idealLow: Float, idealHigh: Float, high: Float): Float = when {
        v <= low || v >= high -> 0f
        v < idealLow -> (v - low) / (idealLow - low)
        v > idealHigh -> (high - v) / (high - idealHigh)
        else -> 1f
    }

    /** Whisper can loop on silence; the share of units whose text repeats an earlier unit of the clip. */
    private fun repeatShare(slice: List<Piece>): Float {
        if (slice.size < 2) return 0f
        val seen = HashSet<String>()
        var dup = 0
        for (u in slice) if (!seen.add(u.text.lowercase())) dup++
        return dup.toFloat() / slice.size
    }

    internal fun tokens(text: String): List<String> = TOKEN.findAll(text).map { it.value }.toList()
    private fun wordCount(text: String) = tokens(text).size

    private val TOKEN = Regex("[\\p{L}\\p{M}]+(?:[-'’][\\p{L}\\p{M}]+)*")
    private val SENTENCE_SPLIT = Regex("(?<=[.!?…])\\s+")
    private val SENTENCE_END = Regex("[.!?…][\"“”„»«')]*$")
    private const val RARE_RANK = 5_000
}
