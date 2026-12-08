package com.example.domain.engine

import kotlin.random.Random

/**
 * Rule-based generators for the connector, word-order and preposition exercises (8 Dec 2026). No model, no invented German:
 * every sentence is a real sentence of the text, every answer is the text's own word or chunk, and every distractor comes from a
 * small closed list below. Weak candidates are rejected rather than repaired. Conservative ambiguity rules, per generator:
 *
 * CONNECTOR: the sentence must contain exactly ONE word of the connector list (so the gap is unique). A subordinator (verb-final
 *   clause: obwohl, weil, ...) is only used right after a comma or at the sentence start; a conjunctive adverb (trotzdem, deshalb,
 *   ...) only as the first word. "damit" and "sodass" must follow a comma ("Damit ..." can be a pronoun); "während" is rejected when a
 *   determiner follows (the preposition "während des ..."). Distractors have the SAME syntax type (so word order never gives the answer
 *   away) but belong to a DIFFERENT logical class, one per class (round robin). Classes: concession/contrast, reason/consequence/
 *   purpose, time, condition, addition. "während" is answer-only (it is temporal AND contrastive), and for it the time and concession
 *   classes are excluded as distractor source. A second reading can still exist ("weil" vs "nachdem"); the UI says so.
 * WORD_ORDER: a sentence of 8-26 words with 1-2 commas, i.e. 2-3 chunks of at least 2 words. All later chunks must start lowercase and
 *   the sentence must have no quotes, brackets, colons, semicolons or dashes. With 2-3 chunks the first (capital letter) and last
 *   (final punctuation) chunk are fixed by orthography, so the order is unique; 4+ chunks are rejected because two middle clauses are
 *   often interchangeable (see [MAX_CHUNKS]). The shuffle is seeded and re-drawn until it differs from the original order.
 * PREPOSITION: only prepositions that govern ONE case, followed directly by a case-marked article: dative (dem, einem, diesem, ...) for
 *   aus/bei/mit/nach/seit/von/zu, accusative (das, einen, ein, diesen, ...) for durch/fuer/gegen/ohne/um. The three distractors are
 *   prepositions of the OTHER case, so exactly one option is grammatical with the article that follows. Two-way prepositions (in, an,
 *   auf, ...) are never used. This trains case government, not meaning.
 */
internal object ClauseExerciseGenerators {
    private val WORD = Regex("[\\p{L}ÄÖÜäöüß]+")
    private const val GAP = "_____"
    private const val MIN_WORDS = 8
    private const val MAX_WORDS = 26

    /** Raise to 4 only if interchangeable middle chunks are handled; see class comment. */
    const val MAX_CHUNKS = 3

    internal enum class Syntax { SUBORDINATOR, ADVERB }
    internal data class Connector(val word: String, val syntax: Syntax, val cls: String)

    internal val CONNECTORS: List<Connector> = listOf(
        Connector("obwohl", Syntax.SUBORDINATOR, "concession"), Connector("obgleich", Syntax.SUBORDINATOR, "concession"),
        Connector("weil", Syntax.SUBORDINATOR, "reason"), Connector("sodass", Syntax.SUBORDINATOR, "reason"),
        Connector("damit", Syntax.SUBORDINATOR, "reason"),
        Connector("während", Syntax.SUBORDINATOR, "time"), Connector("nachdem", Syntax.SUBORDINATOR, "time"),
        Connector("bevor", Syntax.SUBORDINATOR, "time"), Connector("sobald", Syntax.SUBORDINATOR, "time"),
        Connector("solange", Syntax.SUBORDINATOR, "time"),
        Connector("falls", Syntax.SUBORDINATOR, "condition"), Connector("sofern", Syntax.SUBORDINATOR, "condition"),
        Connector("trotzdem", Syntax.ADVERB, "concession"), Connector("dennoch", Syntax.ADVERB, "concession"),
        Connector("jedoch", Syntax.ADVERB, "concession"), Connector("allerdings", Syntax.ADVERB, "concession"),
        Connector("deshalb", Syntax.ADVERB, "reason"), Connector("deswegen", Syntax.ADVERB, "reason"),
        Connector("daher", Syntax.ADVERB, "reason"), Connector("folglich", Syntax.ADVERB, "reason"),
        Connector("außerdem", Syntax.ADVERB, "addition"), Connector("zudem", Syntax.ADVERB, "addition")
    )
    private val BY_WORD = CONNECTORS.associateBy { it.word }
    private val ANSWER_ONLY = setOf("während")
    private val MUST_FOLLOW_COMMA = setOf("damit", "sodass")
    private val DETERMINERS = setOf(
        "der", "die", "das", "des", "dem", "den", "ein", "eine", "einer", "eines", "einem", "einen",
        "dieser", "dieses", "diesem", "diesen", "jener", "seiner", "ihrer", "unserer", "meiner", "mehrerer", "vieler"
    )

    private val DATIVE_PREPS = listOf("aus", "bei", "mit", "nach", "seit", "von", "zu")
    private val ACCUSATIVE_PREPS = listOf("durch", "für", "gegen", "ohne", "um")
    private val DATIVE_MARKERS = setOf("dem", "einem", "diesem", "jenem", "meinem", "seinem", "unserem", "ihrem")
    private val ACCUSATIVE_MARKERS = setOf("das", "einen", "ein", "diesen", "jenen", "dieses")

    private fun matchCase(w: String, capital: Boolean) = if (capital) w.replaceFirstChar { it.uppercase() } else w
    private fun wordCount(s: String) = WORD.findAll(s).count()
    private fun usable(s: String) = wordCount(s) in MIN_WORDS..MAX_WORDS

    fun connector(sentences: List<String>, max: Int, seed: Long): List<ArticleExercise> {
        val rnd = Random(seed)
        val out = mutableListOf<ArticleExercise>()
        for (s in sentences.shuffled(rnd)) {
            if (out.size >= max) break
            if (!usable(s)) continue
            val tokens = WORD.findAll(s).toList()
            val hits = tokens.filter { it.value.lowercase() in BY_WORD }
            if (hits.size != 1) continue // none, or more than one connector: the gap would not be unique
            val hit = hits.single()
            val answerLower = hit.value.lowercase()
            val c = BY_WORD.getValue(answerLower)
            val idx = tokens.indexOf(hit)
            val first = hit.range.first == 0
            val afterComma = s.substring(0, hit.range.first).trimEnd().lastOrNull() == ','
            val okPosition = when (c.syntax) {
                Syntax.ADVERB -> first
                Syntax.SUBORDINATOR -> if (answerLower in MUST_FOLLOW_COMMA) afterComma else (first || afterComma)
            }
            if (!okPosition) continue
            val next = tokens.getOrNull(idx + 1)?.value?.lowercase()
            if (answerLower == "während" && next != null && next in DETERMINERS) continue
            val excluded = if (answerLower == "während") setOf("time", "concession") else setOf(c.cls)
            val groups = CONNECTORS.filter { it.syntax == c.syntax && it.cls !in excluded && it.word !in ANSWER_ONLY }
                .groupBy { it.cls }.values.map { it.shuffled(rnd) }.shuffled(rnd)
            val wrong = roundRobin(groups, 3)
            if (wrong.size < 3) continue
            val capital = hit.value.first().isUpperCase()
            val answer = hit.value
            val options = (wrong.map { matchCase(it.word, capital) } + answer).shuffled(rnd)
            val gap = s.substring(0, hit.range.first) + GAP + s.substring(hit.range.last + 1)
            out += ArticleExercise(
                "cx_${s.hashCode().toUInt()}_${hit.range.first}", gap, s, options, options.indexOf(answer), answer,
                kind = ArticleExerciseKind.CONNECTOR
            )
        }
        return out
    }

    fun preposition(sentences: List<String>, max: Int, seed: Long): List<ArticleExercise> {
        val rnd = Random(seed)
        val out = mutableListOf<ArticleExercise>()
        for (s in sentences.shuffled(rnd)) {
            if (out.size >= max) break
            if (!usable(s)) continue
            val tokens = WORD.findAll(s).toList()
            val cands = tokens.indices.filter { i ->
                val next = tokens.getOrNull(i + 1)
                if (next == null) {
                    false
                } else {
                    val w = tokens[i].value.lowercase()
                    val glued = s.substring(tokens[i].range.last + 1, next.range.first).isBlank()
                    val nl = next.value.lowercase()
                    glued && ((w in DATIVE_PREPS && nl in DATIVE_MARKERS) || (w in ACCUSATIVE_PREPS && nl in ACCUSATIVE_MARKERS))
                }
            }
            val i = cands.shuffled(rnd).firstOrNull() ?: continue
            val hit = tokens[i]
            val dative = hit.value.lowercase() in DATIVE_PREPS
            val wrong = (if (dative) ACCUSATIVE_PREPS else DATIVE_PREPS).shuffled(rnd).take(3)
            if (wrong.size < 3) continue
            val capital = hit.value.first().isUpperCase()
            val answer = hit.value
            val options = (wrong.map { matchCase(it, capital) } + answer).shuffled(rnd)
            val gap = s.substring(0, hit.range.first) + GAP + s.substring(hit.range.last + 1)
            out += ArticleExercise(
                "px_${s.hashCode().toUInt()}_${hit.range.first}", gap, s, options, options.indexOf(answer), answer,
                kind = ArticleExerciseKind.PREPOSITION
            )
        }
        return out
    }

    /** Splits [s] after each comma into chunks, or null when the sentence is not a safe word-order candidate. */
    internal fun chunksOf(s: String): List<String>? {
        if (!usable(s)) return null
        if (s.any { it in "\"“”„»«()[]:;–—-‚‘’'" }) return null
        val chunks = s.split(Regex("(?<=,)\\s+")).map { it.trim() }
        if (chunks.size !in 2..MAX_CHUNKS) return null
        if (chunks.any { wordCount(it) < 2 }) return null
        if (chunks.drop(1).any { !it.first().isLowerCase() }) return null
        if (!chunks.first().first().isUpperCase()) return null
        if (chunks.joinToString(" ") != s) return null
        return chunks
    }

    fun wordOrder(sentences: List<String>, max: Int, seed: Long): List<ArticleExercise> {
        val rnd = Random(seed)
        val out = mutableListOf<ArticleExercise>()
        for (s in sentences.shuffled(rnd)) {
            if (out.size >= max) break
            val chunks = chunksOf(s) ?: continue
            val identity = chunks.indices.toList()
            var shown: List<Int>? = null
            for (attempt in 0 until 12) {
                val p = identity.shuffled(rnd)
                if (p != identity) { shown = p; break }
            }
            val display = shown ?: continue // display position j shows chunk display[j]
            val options = display.map { chunks[it] }
            // correctOrder: for each original position, the display index that holds it.
            val correctOrder = identity.map { orig -> display.indexOf(orig) }
            out += ArticleExercise(
                "wx_${s.hashCode().toUInt()}_${chunks.size}", options.joinToString(" / "), s, options, -1, s,
                kind = ArticleExerciseKind.WORD_ORDER, correctOrder = correctOrder
            )
        }
        return out
    }

    private fun <T> roundRobin(groups: List<List<T>>, n: Int): List<T> {
        val res = mutableListOf<T>()
        var round = 0
        while (res.size < n && groups.any { round < it.size }) {
            for (g in groups) if (res.size < n && round < g.size) res += g[round]
            round++
        }
        return res
    }
}
