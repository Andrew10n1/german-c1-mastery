package com.example.domain.vocabulary

/**
 * Vocabulary placement (11 Dec 2026): a know / don't-know sweep over frequency bands.
 * Pure Kotlin. Sample words are the app's own sourced library cards; nothing is generated.
 * A known answer seeds the card into Leitner box [SEED_BOX], so it comes back later
 * without flooding the first session.
 */
object VocabPlacement {
    /** Frequency-rank bands the sweep samples across, most common first. */
    val BANDS: List<IntRange> = listOf(1..500, 501..1500, 1501..3000, 3001..6000, 6001..10000)
    /** Cards asked per band. Must be at least 2. */
    const val PER_BAND = 6
    /** A band counts as known when at least this share of its sampled words is known. */
    const val KNOWN_SHARE = 0.6
    const val SEED_BOX = 2

    data class Result(val knownUpTo: Int, val bandKnownShare: List<Double>)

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

    /**
     * Known share per band, and the highest rank you know in an unbroken run from the top:
     * the last rank of the last band that is known before the first band that is not.
     * Returns knownUpTo = 0 when even the first band is not known.
     */
    fun result(answers: Map<String, Boolean>, sampled: List<Flashcard>, ranker: VocabularyFrequencyRanker): Result {
        val shares = BANDS.indices.map { band ->
            val asked = sampled.filter { card ->
                val rank = ranker.rankOfExpression(card.expression)
                rank != Int.MAX_VALUE && bandOf(rank) == band && card.id in answers
            }
            if (asked.isEmpty()) 0.0 else asked.count { answers.getValue(it.id) }.toDouble() / asked.size
        }
        var upTo = 0
        for ((band, share) in shares.withIndex()) {
            if (share < KNOWN_SHARE) break
            upTo = BANDS[band].last
        }
        return Result(upTo, shares)
    }

    /** Known answers become seeded Leitner states; cards already in training keep their state. */
    fun seedStates(answers: Map<String, Boolean>, existing: Map<String, CardState>, today: Long): Map<String, CardState> =
        answers.filter { (id, known) -> known && id !in existing }
            .mapValues { CardState(SEED_BOX, today + FlashcardEngine.intervals[SEED_BOX]) }
}
