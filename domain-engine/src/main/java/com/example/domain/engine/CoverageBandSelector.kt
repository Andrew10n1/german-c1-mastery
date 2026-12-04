package com.example.domain.engine

import com.example.domain.vocabulary.VocabCoverage

/**
 * Coverage-targeted input (4 Dec 2026, Instinct; owner-approved teaching fix 1,
 * learning-lane evidence): reading texts are chosen at 95-98% known words and
 * listening at about 95%, using the on-device vocabulary model (VocabCoverage,
 * same maths as the flashcard coverage view).
 *
 * Pure selection helper: given interest-ranked candidates it returns the in-band
 * candidate closest to the band centre (ties keep the interest order), or null
 * when nothing is in band. NULL = honest fallback: the caller keeps its
 * interest-ranked pick instead of forcing a text outside the band.
 */
object CoverageBandSelector {

    const val READING_MIN = 0.95
    const val READING_MAX = 0.98
    const val LISTENING_MIN = 0.93
    const val LISTENING_MAX = 0.97

    data class Pick<T>(val item: T, val index: Int, val coverage: Double)

    fun <T> pickInBand(
        candidates: List<T>,
        textOf: (T) -> String,
        knownTokens: Set<String>,
        minCoverage: Double,
        maxCoverage: Double,
        preferredIndex: Int = 0
    ): Pick<T>? {
        if (candidates.isEmpty() || knownTokens.isEmpty()) return null
        val centre = (minCoverage + maxCoverage) / 2.0
        return candidates
            .mapIndexed { index, item ->
                val coverage = VocabCoverage.knownCoverage(VocabCoverage.tokenize(textOf(item)), knownTokens)
                Triple(item, index, coverage)
            }
            .filter { (_, _, coverage) -> coverage in minCoverage..maxCoverage }
            .sortedWith(
                compareBy<Triple<T, Int, Double>> { (_, _, coverage) -> kotlin.math.abs(coverage - centre) }
                    .thenBy { (_, index, _) -> if (index == preferredIndex) 0 else 1 }
                    .thenBy { (_, index, _) -> index }
            )
            .firstOrNull()
            ?.let { (item, index, coverage) -> Pick(item, index, coverage) }
    }
}
