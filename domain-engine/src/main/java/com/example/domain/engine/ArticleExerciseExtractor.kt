package com.example.domain.engine

import kotlin.random.Random

/** The rule-made exercise types. GAP is the original content-word gap and the default everywhere. */
enum class ArticleExerciseKind { GAP, CONNECTOR, WORD_ORDER, PREPOSITION }

/**
 * One exercise taken from a real article sentence (8 Dec 2026). GAP, CONNECTOR and PREPOSITION are multiple choice
 * ([options], [answerIndex]). WORD_ORDER has [options] = the clause chunks in shuffled display order, [correctOrder] = indices into
 * [options] that rebuild the sentence, [answerIndex] = -1 and [answer] = the unchanged sentence; [gapSentence] is then the sentence
 * with its chunks hidden (not shown by the UI).
 */
data class ArticleExercise(
    val id: String,
    /** The article's own sentence with the gap shown as `_____`. */
    val gapSentence: String,
    /** The unchanged article sentence, shown after answering. */
    val sentence: String,
    val options: List<String>,
    val answerIndex: Int,
    val answer: String,
    val provenanceDe: String = PROVENANCE,
    val kind: ArticleExerciseKind = ArticleExerciseKind.GAP,
    val correctOrder: List<Int> = emptyList()
) {
    companion object {
        const val PROVENANCE = "Originalsatz aus dem Artikel. Lücke und Antworten wurden regelbasiert aus dem Text gebildet, ohne KI."
    }
}

/** A mid-to-low frequency word of the article with the sentence it appears in, for the vocabulary list. */
data class ArticleWord(val word: String, val sentence: String, val rank: Int)

/**
 * Turns the full text of a real article into practice, with rules only (no model, no invented German):
 * - gap exercises: a content word of a real sentence is blanked, the three wrong answers are other words from the same article of
 *   the same kind (capitalised or not) and similar length;
 * - candidate vocabulary: the rarer words of the article.
 * Deterministic for a given text and seed. An occasional gap can accept two answers; the UI says the exercise is rule-made.
 */
object ArticleExerciseExtractor {
    private val WORD = Regex("[\\p{L}ÄÖÜäöüß]+")
    private val SENTENCE_SPLIT = Regex("(?<=[.!?…])[\"“”„»«)]*\\s+")
    private const val GAP_MIN_RANK = 800
    private const val GAP_MAX_RANK = 8_000
    private const val RARE_MIN_RANK = 6_000

    fun sentences(paragraphs: List<String>): List<String> =
        paragraphs.filterNot { it.startsWith("## ") }
            .flatMap { SENTENCE_SPLIT.split(it.trim()) }
            .map { it.trim() }
            .filter { s ->
                val n = WORD.findAll(s).count()
                n in 8..32 && s.last() in ".!?…" && s.count { it.isDigit() } < 6
            }

    fun gapExercises(paragraphs: List<String>, ranks: Map<String, Int>, max: Int = 5, seed: Long = 0L): List<ArticleExercise> {
        val sents = sentences(paragraphs)
        if (sents.isEmpty()) return emptyList()
        val pool = sents.flatMap { s -> WORD.findAll(s).map { it.value } }.filter { it.length in 5..16 }
            .filter { (ranks[it.lowercase()] ?: Int.MAX_VALUE) in 300..10_000 }.distinct()
        val rnd = Random(seed)
        val out = mutableListOf<ArticleExercise>()
        val usedAnswers = mutableSetOf<String>()
        for (s in sents.shuffled(rnd)) {
            if (out.size >= max) break
            val tokens = WORD.findAll(s).toList()
            val cands = tokens.drop(1).filter { m ->
                val w = m.value; val r = ranks[w.lowercase()] ?: Int.MAX_VALUE
                w.length in 5..16 && r in GAP_MIN_RANK..GAP_MAX_RANK && w.lowercase() !in usedAnswers
            }
            val pick = cands.shuffled(rnd).firstOrNull() ?: continue
            val answer = pick.value
            val cap = answer.first().isUpperCase()
            val wrong = pool.filter { it.first().isUpperCase() == cap && it.lowercase() != answer.lowercase() && kotlin.math.abs(it.length - answer.length) <= 3 && s.indexOf(it) < 0 }
                .shuffled(rnd).take(3)
            if (wrong.size < 3) continue
            val options = (wrong + answer).shuffled(rnd)
            usedAnswers += answer.lowercase()
            val gap = s.substring(0, pick.range.first) + "_____" + s.substring(pick.range.last + 1)
            out += ArticleExercise("ax_${s.hashCode().toUInt()}_${pick.range.first}", gap, s, options, options.indexOf(answer), answer)
        }
        return out
    }

    /**
     * Mixed exercise set from the paragraphs of one real text. [kinds] is an ordered set (pass a LinkedHashSet / `setOf(...)`; the
     * selector's order is kept): the result interleaves the kinds in that order, one sentence is used at most once, and a kind
     * with no valid candidate is skipped. GAP needs [ranks]; the other kinds work with an empty map. Deterministic for text + seed.
     * `extract(paragraphs, ranks, max = n, seed = s)` equals the old [gapExercises].
     */
    fun extract(
        paragraphs: List<String>,
        ranks: Map<String, Int>,
        kinds: Set<ArticleExerciseKind> = setOf(ArticleExerciseKind.GAP),
        max: Int = 5,
        seed: Long = 0L
    ): List<ArticleExercise> {
        if (max <= 0 || kinds.isEmpty()) return emptyList()
        val sents = sentences(paragraphs)
        val perKind = kinds.map { kind ->
            val kindSeed = seed + kind.ordinal * 7_919L
            when (kind) {
                ArticleExerciseKind.GAP -> gapExercises(paragraphs, ranks, max, seed)
                ArticleExerciseKind.CONNECTOR -> ClauseExerciseGenerators.connector(sents, max, kindSeed)
                ArticleExerciseKind.WORD_ORDER -> ClauseExerciseGenerators.wordOrder(sents, max, kindSeed)
                ArticleExerciseKind.PREPOSITION -> ClauseExerciseGenerators.preposition(sents, max, kindSeed)
            }
        }
        val out = mutableListOf<ArticleExercise>()
        val usedSentences = mutableSetOf<String>()
        val cursors = IntArray(perKind.size)
        var progressed = true
        while (out.size < max && progressed) {
            progressed = false
            for ((k, list) in perKind.withIndex()) {
                if (out.size >= max) break
                while (cursors[k] < list.size) {
                    val e = list[cursors[k]++]
                    if (usedSentences.add(e.sentence)) { out += e; progressed = true; break }
                }
            }
        }
        return out
    }

    /** Same as [extract] for a plain text: paragraphs are the non-blank lines. */
    fun extract(
        text: String,
        ranks: Map<String, Int>,
        kinds: Set<ArticleExerciseKind> = setOf(ArticleExerciseKind.GAP),
        max: Int = 5,
        seed: Long = 0L
    ): List<ArticleExercise> = extract(text.lines().map { it.trim() }.filter { it.isNotEmpty() }, ranks, kinds, max, seed)

    fun rareWords(paragraphs: List<String>, ranks: Map<String, Int>, max: Int = 8): List<ArticleWord> {
        val seen = mutableSetOf<String>()
        val out = mutableListOf<ArticleWord>()
        for (s in sentences(paragraphs)) for (m in WORD.findAll(s)) {
            val w = m.value
            val r = ranks[w.lowercase()] ?: continue
            if (w.length in 6..18 && r >= RARE_MIN_RANK && seen.add(w.lowercase())) out += ArticleWord(w, s, r)
        }
        return out.sortedByDescending { it.rank }.take(max)
    }
}
