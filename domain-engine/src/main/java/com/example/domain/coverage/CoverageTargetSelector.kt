package com.example.domain.coverage

/** A text offered for selection (article, transcript, passage). */
data class CoverageCandidate(val id: String, val text: String)

data class ScoredCandidate(val candidate: CoverageCandidate, val result: CoverageResult)

/**
 * Chooses input texts whose coverage sits in the target band for the learner.
 * Order: in-band texts first (closest to the band centre, so there is room to grow),
 * then texts just outside it by distance; TOO_SHORT texts last since the estimate is noisy.
 * Deterministic: ties break on id.
 */
object CoverageTargetSelector {
    fun rank(
        candidates: List<CoverageCandidate>,
        lexicon: CoverageLexicon,
        known: KnownVocabulary,
        mode: InputMode
    ): List<ScoredCandidate> {
        val centre = (mode.minCoverage + mode.maxCoverage) / 2
        return candidates
            .map { ScoredCandidate(it, CoverageScorer.score(it.text, lexicon, known, mode)) }
            .sortedWith(
                compareBy<ScoredCandidate> { it.result.verdict == CoverageVerdict.TOO_SHORT }
                    .thenBy { it.result.bandDistance }
                    .thenBy { kotlin.math.abs(it.result.coverage - centre) }
                    .thenBy { it.candidate.id }
            )
    }

    fun pick(
        candidates: List<CoverageCandidate>,
        lexicon: CoverageLexicon,
        known: KnownVocabulary,
        mode: InputMode
    ): ScoredCandidate? = rank(candidates, lexicon, known, mode).firstOrNull()

    /**
     * Rough learner vocabulary ceiling (lemma rank) from a level label, used until real evidence
     * exists. ASSUMED values (CEFR word-family sizes after Milton 2009 / Nation), not measured.
     */
    fun assumedRankCeilingForLevel(level: String): Int = when (level.trim().uppercase()) {
        "A1" -> 700
        "A2" -> 1_500
        "B1" -> 2_800
        "B2" -> 4_500
        "C1" -> 7_500
        "C2" -> 10_000
        else -> 4_500
    }
}
