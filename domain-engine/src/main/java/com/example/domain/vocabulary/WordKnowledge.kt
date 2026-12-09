package com.example.domain.vocabulary

import com.example.domain.wordsightings.GermanInflection
import java.util.Locale

/** One saved word with the scheduling facts that decide whether it counts as learned. Plain data, no Room types. */
data class KnownWordEntry(
    val word: String,
    val lemma: String = "",
    /** FSRS stability in days; null when the card has no schedule yet (saved, never reviewed). */
    val stabilityDays: Float? = null,
    val repetitions: Int = 0,
    val lapses: Int = 0
)

enum class WordStatus { LEARNED, LEARNING, ASSUMED_KNOWN, UNKNOWN }

/** A token of the analysed text; offsets are UTF-16 like Compose annotated text. */
data class KnowledgeToken(val word: String, val start: Int, val endExclusive: Int, val status: WordStatus)

/**
 * Result for one or more paragraphs. [percentKnown] is the share of running words (tokens, repeats count) that are
 * learned or assumed known; null when the text has no countable words. It is an estimate, see [WordKnowledge].
 */
data class KnowledgeAnalysis(
    val paragraphs: List<List<KnowledgeToken>>,
    val learned: Int,
    val learning: Int,
    val assumedKnown: Int,
    val unknown: Int,
    val uniqueUnknown: Int
) {
    val total: Int get() = learned + learning + assumedKnown + unknown
    val percentKnown: Int?
        get() = if (total == 0) null else Math.round((learned + assumedKnown) * 100f / total)

    /** UTF-16 ranges (start, endExclusive) of unknown words in paragraph [index]. */
    fun unknownRanges(index: Int): List<Pair<Int, Int>> =
        paragraphs.getOrNull(index).orEmpty().filter { it.status == WordStatus.UNKNOWN }.map { it.start to it.endExclusive }

    companion object {
        val EMPTY = KnowledgeAnalysis(emptyList(), 0, 0, 0, 0, 0)
    }
}

/**
 * Known-word estimate for readers (9 Dec 2026). Pure and deterministic.
 *
 * A word is
 *  - LEARNED when the learner saved it and its FSRS card is stable ([LEARNED_STABILITY_DAYS]+ days, at least
 *    [LEARNED_MIN_REPETITIONS] successful reviews);
 *  - LEARNING when saved but not yet stable (or never reviewed);
 *  - ASSUMED_KNOWN when it is among the [assumedKnownRank] most frequent words of the bundled frequency list
 *    (an assumption for a C1 learner, not a measurement);
 *  - UNKNOWN otherwise.
 * Saved words match by surface form, lemma and the regular forms [GermanInflection] generates (conservative: irregular
 * stems such as "ging" only match when that exact form was saved). Frequency lookup is by exact lowercase surface form
 * (the list contains inflected forms), so a rare inflection of a common word may show as unknown. Hyphenated
 * compounds count as known when every part is. Capitalised words are looked up lowercased; German capitalises all
 * nouns, so names are not told apart and may show as unknown. Digits and single letters are not words here.
 */
class WordKnowledge(
    entries: List<KnownWordEntry>,
    private val ranks: Map<String, Int>,
    val assumedKnownRank: Int = DEFAULT_ASSUMED_KNOWN_RANK
) {
    private val saved = HashMap<String, WordStatus>()
    private val cache = object : LinkedHashMap<String, KnowledgeAnalysis>(16, 0.75f, true) {
        override fun removeEldestEntry(eldest: MutableMap.MutableEntry<String, KnowledgeAnalysis>?) = size > CACHE_SIZE
    }

    init {
        // Direct surface and lemma entries first so they are never overridden by a generated inflection.
        val direct = HashMap<String, WordStatus>()
        for (e in entries) {
            val status = statusOfCard(e)
            for (form in listOf(e.word, e.lemma)) {
                val k = norm(form)
                if (k.isNotEmpty()) direct.merge(k, status, ::stronger)
            }
        }
        val inflected = HashMap<String, WordStatus>()
        for (e in entries) {
            val status = statusOfCard(e)
            for (base in listOf(e.word, e.lemma).filter { it.isNotBlank() && ' ' !in it.trim() }.distinct()) {
                for (form in GermanInflection.formsFor(base.trim())) {
                    val k = norm(form)
                    if (k.length >= 3) inflected.merge(k, status, ::stronger)
                }
            }
        }
        saved.putAll(inflected)
        saved.putAll(direct)
    }

    fun statusOf(surface: String): WordStatus {
        val k = norm(surface)
        if (k.isEmpty()) return WordStatus.UNKNOWN
        saved[k]?.let { return it }
        if (isFrequent(k)) return WordStatus.ASSUMED_KNOWN
        if ('-' in k || '\'' in k || '’' in k) {
            val parts = k.split('-', '\'', '’').filter { it.isNotEmpty() }
            if (parts.size > 1) {
                val ps = parts.map { p -> saved[p] ?: if (isFrequent(p)) WordStatus.ASSUMED_KNOWN else WordStatus.UNKNOWN }
                if (ps.none { it == WordStatus.UNKNOWN }) {
                    return if (ps.all { it == WordStatus.LEARNED || it == WordStatus.ASSUMED_KNOWN }) WordStatus.ASSUMED_KNOWN else WordStatus.LEARNING
                }
            }
        }
        return WordStatus.UNKNOWN
    }

    private fun isFrequent(k: String): Boolean = (ranks[k] ?: Int.MAX_VALUE) <= assumedKnownRank

    /** Analyses [paragraphs] (offsets are per paragraph); results are cached per text (small LRU). */
    fun analyze(paragraphs: List<String>): KnowledgeAnalysis {
        if (paragraphs.isEmpty()) return KnowledgeAnalysis.EMPTY
        val key = paragraphs.joinToString("\u0000")
        synchronized(cache) { cache[key]?.let { return it } }
        var learned = 0; var learning = 0; var assumed = 0; var unknown = 0
        val unknownTypes = HashSet<String>()
        val out = paragraphs.map { p ->
            tokenize(p).map { (w, s, e) ->
                val st = statusOf(w)
                when (st) {
                    WordStatus.LEARNED -> learned++
                    WordStatus.LEARNING -> learning++
                    WordStatus.ASSUMED_KNOWN -> assumed++
                    WordStatus.UNKNOWN -> { unknown++; unknownTypes += norm(w) }
                }
                KnowledgeToken(w, s, e, st)
            }
        }
        val result = KnowledgeAnalysis(out, learned, learning, assumed, unknown, unknownTypes.size)
        synchronized(cache) { cache[key] = result }
        return result
    }

    private fun statusOfCard(e: KnownWordEntry): WordStatus {
        val s = e.stabilityDays
        val stable = s != null && s >= LEARNED_STABILITY_DAYS && e.repetitions >= LEARNED_MIN_REPETITIONS
        return if (stable) WordStatus.LEARNED else WordStatus.LEARNING
    }

    private fun stronger(a: WordStatus, b: WordStatus) = if (a == WordStatus.LEARNED || b == WordStatus.LEARNED) WordStatus.LEARNED else WordStatus.LEARNING

    companion object {
        const val DEFAULT_ASSUMED_KNOWN_RANK = 1_500
        const val LEARNED_STABILITY_DAYS = 7f
        const val LEARNED_MIN_REPETITIONS = 2
        private const val CACHE_SIZE = 24

        // Same token shape as GermanWordTapTargets (kept in step by a test) so spans line up with tap targets.
        private val TOKEN = Regex("[\\p{L}\\p{M}]+(?:[-'’][\\p{L}\\p{M}]+)*")

        private fun norm(w: String): String = w.trim().lowercase(Locale.ROOT)

        /** Countable word tokens: letters only, at least two letters. Visible for tests. */
        fun tokenize(text: String): List<Triple<String, Int, Int>> =
            TOKEN.findAll(text).filter { m -> m.value.count { it.isLetter() } >= 2 }
                .map { Triple(it.value, it.range.first, it.range.last + 1) }.toList()
    }
}
