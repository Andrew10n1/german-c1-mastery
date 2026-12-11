package com.example.domain.vocabulary

/** Small self-report sample of ranked library cards; never estimates total vocabulary. */
object VocabPlacement {
    /** Frequency-rank bands the sweep samples across, most common first. */
    val BANDS: List<IntRange> = listOf(1..500, 501..1500, 1501..3000, 3001..6000, 6001..10000)
    /** Cards asked per band. Must be at least 2. */
    const val PER_BAND = 6
    const val SEED_DELAY_DAYS = 2
    data class BandResult(val range: IntRange, val answered: Int, val known: Int?)

    fun bandOf(rank: Int): Int? = BANDS.indexOfFirst { rank in it }.takeIf { it >= 0 }

    /** Up to [PER_BAND] library cards per band, spread evenly across the band's ranks. Unranked cards are skipped. */
    fun sample(deck: List<Flashcard>, ranker: VocabularyFrequencyRanker): List<Flashcard> {
        val ranked = deck.asSequence().filter { !it.mine }
            .mapNotNull { card ->
                val rank = ranker.rankOfExpression(card.expression)
                if (rank == Int.MAX_VALUE) null else bandOf(rank)?.let { band -> Triple(band, rank, card) }
            }
            .toList()
        return BANDS.indices.flatMap { band ->
            val cards = ranked.filter { it.first == band }.sortedWith(compareBy({ it.second }, { it.third.id }))
            if (cards.size <= PER_BAND) cards.map { it.third }
            else (0 until PER_BAND).map { cards[it * (cards.size - 1) / (PER_BAND - 1)].third }
        }
    }

    /** Report only actual responses. Sparse bands are not interpretable. */
    fun result(answers: Map<String, Boolean>, sampled: List<Flashcard>, ranker: VocabularyFrequencyRanker): List<BandResult> =
        BANDS.map { range ->
            val asked = sampled.filter { ranker.rankOfExpression(it.expression) in range && it.id in answers }
            BandResult(range, asked.size, asked.takeIf { it.size >= PER_BAND }?.count { answers.getValue(it.id) })
        }
}
