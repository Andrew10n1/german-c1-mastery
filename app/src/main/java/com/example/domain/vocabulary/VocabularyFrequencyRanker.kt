package com.example.domain.vocabulary

import org.json.JSONObject

/**
 * Frequency backbone for the vocab lane (Lingvist-style ordering, steal #6).
 *
 * Orders NEW vocabulary introduction by German corpus frequency: a card whose
 * head word is common enters before a card whose head word is rare. This is an
 * introduction order only — due SRS cards always schedule by retrievability,
 * and personal words (tapped, failed, flagged) always outrank the backbone.
 *
 * Data: de_frequency_ranks.json (CC-BY-SA-4.0, attribution in the asset meta).
 * A word missing from the list sorts after every ranked word.
 */
class VocabularyFrequencyRanker(
    private val ranks: Map<String, Int>
) {

    /** Rank of a single word; unknown words sort last. Case-insensitive. */
    fun rankOf(word: String): Int =
        ranks[word.trim().lowercase()] ?: Int.MAX_VALUE

    /**
     * Rank of a (possibly multi-word) expression. The informative word in a
     * collocation is its rarest content token ("zur Debatte stehen" ranks by
     * "debatte", not "zur"), so the expression inherits its maximum rank.
     */
    fun rankOfExpression(expression: String): Int {
        val tokenRanks = TOKEN.findAll(expression)
            .map { rankOf(it.value) }
            .filter { it != Int.MAX_VALUE }
            .toList()
        return tokenRanks.maxOrNull() ?: Int.MAX_VALUE
    }

    /** New-card introduction order: most frequent first, stable ties by id. */
    fun <T> orderByFrequency(
        items: List<T>,
        expression: (T) -> String,
        id: (T) -> String
    ): List<T> = items.sortedWith(
        compareBy({ rankOfExpression(expression(it)) }, { id(it) })
    )

    /**
     * Small priority boost for NEW-card introduction only (rank 1 -> +8,
     * unknown -> 0). Sized so any due card (urgency >= 48) still outranks a
     * new card (base urgency 38): due cards always schedule by
     * retrievability, frequency only orders what enters next.
     */
    fun introductionBoost(expression: String): Float {
        val rank = rankOfExpression(expression)
        if (rank == Int.MAX_VALUE) return 0f
        return (MAX_RANK - rank).coerceIn(0, MAX_RANK) / MAX_RANK.toFloat() * MAX_BOOST
    }

    companion object {
        private const val MAX_RANK = 10_000
        private const val MAX_BOOST = 8f
        private val TOKEN = Regex("[\\p{L}\\p{M}]+(?:[-'’][\\p{L}\\p{M}]+)*")

        fun fromAssetJson(json: String): VocabularyFrequencyRanker {
            val root = JSONObject(json)
            val obj = root.getJSONObject("ranks")
            val map = HashMap<String, Int>(obj.length())
            val keys = obj.keys()
            while (keys.hasNext()) {
                val key = keys.next()
                map[key] = obj.getInt(key)
            }
            return VocabularyFrequencyRanker(map)
        }
    }
}
