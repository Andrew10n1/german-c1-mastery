package com.example.domain.engine

/**
 * Estimates how demanding a German text is, from the text alone (8 Dec 2026). Pure, deterministic, no model.
 *
 * Three signals, each scaled to 0..1: share of rare words (rank beyond [RARE_RANK] in the frequency list, or unknown),
 * mean sentence length in words, and share of long words (12+ letters, mostly compounds). The weighted sum is mapped to a
 * band. The weights and cut points are priors, not fitted to learner data; the label is "Schätzung" and the UI must
 * say so. Texts under [MIN_WORDS] words return null instead of a guess.
 */
object TextLevelEstimator {
    const val RARE_RANK = 5_000
    const val MIN_WORDS = 40

    enum class Band(val labelDe: String) { B2("B2"), C1_1("C1.1"), C1_2("C1.2"), C2("C2 und darüber") }

    data class Estimate(
        val band: Band,
        /** 0.0 (easy) to 1.0 (very demanding). */
        val score: Double,
        val words: Int,
        val rareShare: Double,
        val meanSentenceWords: Double,
        val longWordShare: Double
    )

    private val WORD = Regex("[\\p{L}ÄÖÜäöüß]+(?:-[\\p{L}ÄÖÜäöüß]+)*")
    private val SENTENCE_END = Regex("[.!?…]+[\"“”„»«)]*\\s+|\\n+")

    fun estimate(text: String, ranks: Map<String, Int>): Estimate? {
        val words = WORD.findAll(text).map { it.value }.filter { it.length > 1 }.toList()
        if (words.size < MIN_WORDS) return null
        val rare = words.count { w -> (ranks[w.lowercase()] ?: Int.MAX_VALUE) > RARE_RANK }.toDouble() / words.size
        val sentences = SENTENCE_END.split(text).count { s -> WORD.containsMatchIn(s) }.coerceAtLeast(1)
        val meanSentence = words.size.toDouble() / sentences
        val longShare = words.count { it.length >= 12 }.toDouble() / words.size
        val score = 0.45 * scale(rare, 0.10, 0.45) + 0.35 * scale(meanSentence, 9.0, 25.0) + 0.20 * scale(longShare, 0.03, 0.20)
        val band = when {
            score < 0.35 -> Band.B2
            score < 0.55 -> Band.C1_1
            score < 0.75 -> Band.C1_2
            else -> Band.C2
        }
        return Estimate(band, score, words.size, rare, meanSentence, longShare)
    }

    private fun scale(v: Double, lo: Double, hi: Double): Double = ((v - lo) / (hi - lo)).coerceIn(0.0, 1.0)
}
