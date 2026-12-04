package com.example.domain.coverage

/** What the learner is assumed to know: all lemmas up to a rank, plus explicit extras. */
data class KnownVocabulary(
    /** Lemmas with frequency rank <= this count as known. */
    val rankCeiling: Int,
    /** Extra known lemmas (lowercase), e.g. mastered cards or saved words. */
    val extraLemmas: Set<String> = emptySet()
) {
    init { require(rankCeiling >= 0) }
}

enum class InputMode(val minCoverage: Double, val maxCoverage: Double) {
    /** Hu & Nation 2000 / van Zeeland & Schmitt 2013: 95-98% for reading. */
    READING(0.95, 0.98),
    /** van Zeeland & Schmitt 2013: roughly 90-95% for listening. */
    LISTENING(0.90, 0.95)
}

enum class CoverageVerdict { TOO_HARD, IN_BAND, TOO_EASY, TOO_SHORT }

data class CoverageResult(
    val tokenCount: Int,
    val unknownCount: Int,
    val coverage: Double,
    val verdict: CoverageVerdict,
    /** 0 inside the band, otherwise distance (in coverage points) to the nearest edge. */
    val bandDistance: Double,
    /** Most frequent unknown lemmas first: the best teaching targets for this text. */
    val unknownLemmas: List<String>
)

/**
 * Per-text lexical coverage: share of running tokens whose lemma the learner is assumed to know.
 * Numbers are skipped. Tokens not in the lexicon count as unknown (conservative), unless they
 * are in [ignoredTokens] (names the caller knows are proper nouns).
 */
object CoverageScorer {
    private val TOKEN = Regex("[\\p{L}\\p{M}]+")
    const val MIN_TOKENS = 40

    fun tokenize(text: String): List<String> = TOKEN.findAll(text).map { it.value }.toList()

    fun score(
        text: String,
        lexicon: CoverageLexicon,
        known: KnownVocabulary,
        mode: InputMode,
        ignoredTokens: Set<String> = emptySet()
    ): CoverageResult {
        val tokens = tokenize(text).filter { it.lowercase() !in ignoredTokens }
        if (tokens.isEmpty()) return CoverageResult(0, 0, 0.0, CoverageVerdict.TOO_SHORT, 1.0, emptyList())
        val unknown = ArrayList<Pair<String, Int>>()
        for (t in tokens) {
            val lemma = lexicon.lemmaOf(t)
            val rank = lexicon.rankOf(t)
            val isKnown = rank <= known.rankCeiling || lemma in known.extraLemmas
            if (!isKnown) unknown += lemma to rank
        }
        val coverage = 1.0 - unknown.size.toDouble() / tokens.size
        val distance = when {
            coverage < mode.minCoverage -> mode.minCoverage - coverage
            coverage > mode.maxCoverage -> coverage - mode.maxCoverage
            else -> 0.0
        }
        val verdict = when {
            tokens.size < MIN_TOKENS -> CoverageVerdict.TOO_SHORT
            coverage < mode.minCoverage -> CoverageVerdict.TOO_HARD
            coverage > mode.maxCoverage -> CoverageVerdict.TOO_EASY
            else -> CoverageVerdict.IN_BAND
        }
        val targets = unknown.distinct().sortedBy { it.second }.map { it.first }
        return CoverageResult(tokens.size, unknown.size, coverage, verdict, distance, targets)
    }
}
