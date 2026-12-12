package com.example.domain.vocabulary

/** Adaptive recognition self-report. Independent bands, no calibrated items and no CEFR inference. */
object VocabPlacement {
    val BANDS: List<IntRange> = listOf(1..500, 501..1500, 1501..3000, 3001..6000, 6001..10000)
    const val MIN_PER_BAND = 4
    const val MAX_PER_BAND = 10
    const val MAX_QUESTIONS = 30
    const val SEED_DELAY_DAYS = 2
    private const val DIRECTION_CONFIDENCE = .95

    enum class Signal { MoreKnown, MoreUnknown, Unclear, NoData }
    data class BandResult(val range: IntRange, val answered: Int, val known: Int, val signal: Signal)
    data class Question(val card: Flashcard, val band: Int)
    data class Assessment(val bands: List<List<Flashcard>>) {
        fun results(answers: Map<String, Boolean>): List<BandResult> = bands.mapIndexed { i, candidates ->
            val reported = candidates.mapNotNull { answers[it.id] }
            val n = reported.size
            val k = reported.count { it }
            val above = probabilityAboveHalf(k, n)
            val signal = when {
                n < MIN_PER_BAND -> Signal.NoData
                above >= DIRECTION_CONFIDENCE -> Signal.MoreKnown
                1 - above >= DIRECTION_CONFIDENCE -> Signal.MoreUnknown
                else -> Signal.Unclear
            }
            BandResult(BANDS[i], n, k, signal)
        }

        fun next(answers: Map<String, Boolean>, lastBand: Int?): Question? {
            if (answers.size >= MAX_QUESTIONS) return null
            val results = results(answers)
            val eligible = bands.indices.filter { i ->
                bands[i].size >= MIN_PER_BAND && results[i].answered < bands[i].size &&
                    results[i].signal in setOf(Signal.Unclear, Signal.NoData)
            }
            if (eligible.isEmpty()) return null
            val preferred = if (lastBand == null) 2 else when (results[lastBand].signal) {
                Signal.MoreKnown -> (lastBand + 1).coerceAtMost(bands.lastIndex)
                Signal.MoreUnknown -> (lastBand - 1).coerceAtLeast(0)
                else -> lastBand
            }
            // Establish minimum coverage in all answerable bands before spending extras on mixed results.
            val minimum = eligible.filter { results[it].answered < MIN_PER_BAND }
            val band = (minimum.ifEmpty { eligible }).minWithOrNull(
                compareBy<Int> { if (minimum.isEmpty()) results[it].answered else 0 }.thenBy { kotlin.math.abs(it - preferred) }
            ) ?: return null
            return bands[band].firstOrNull { it.id !in answers }?.let { Question(it, band) }
        }
    }

    fun bandOf(rank: Int): Int? = BANDS.indexOfFirst { rank in it }.takeIf { it >= 0 }

    fun prepare(deck: List<Flashcard>, ranker: VocabularyFrequencyRanker): Assessment {
        val ranked = deck.asSequence().filterNot { it.mine }
            .mapNotNull { card ->
                val rank = ranker.rankOfExpression(card.expression)
                bandOf(rank)?.let { band -> Triple(band, rank, card) }
            }.sortedWith(compareBy({ it.second }, { it.third.id }))
            .distinctBy { it.third.expression.trim().lowercase() }.toList()
        return Assessment(BANDS.indices.map { band ->
            val cards = ranked.filter { it.first == band }.map { it.third }
            if (cards.isEmpty()) emptyList() else {
                // Spread early questions across the ranks before filling in the gaps.
                val ranks = listOf(.50, .15, .85, .33, .67, .0, 1.0, .25, .75, .95)
                (ranks.map { cards[(it * cards.lastIndex).toInt()] } + cards).distinctBy { it.id }.take(MAX_PER_BAND)
            }
        })
    }

    // Beta(k+1,n-k+1) posterior with uniform prior; at 1/2 the CDF is an exact
    // integer-binomial tail. It is model uncertainty for sampled self-report, not population accuracy.
    private fun probabilityAboveHalf(known: Int, answered: Int): Double {
        var coefficient = 1L
        var total = 1L
        for (i in 1..known) {
            coefficient = coefficient * (answered + 2 - i) / i
            total += coefficient
        }
        return total.toDouble() / (1L shl (answered + 1))
    }
}
