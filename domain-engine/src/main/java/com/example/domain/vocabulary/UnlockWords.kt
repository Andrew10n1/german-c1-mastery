package com.example.domain.vocabulary

/**
 * "Wörter, die dir zum Lesen dieses Textes noch fehlen" (10 Dec 2026, item 10, lane S): the most
 * frequent UNKNOWN words of an analysed text, so the learner sees which few words unlock the most
 * reading. Pure Kotlin over an existing [KnowledgeAnalysis]; the rank function is the shared
 * frequency ranker, so the order matches the flashcard introduction order. Honest scope: this is
 * a reading-unlock hint from the text's own words, not a pedagogical sequence.
 */
object UnlockWords {

    data class UnlockWord(
        /** Lowercased token, the dedup and rank key. */
        val key: String,
        /** The surface form most seen in the text (first occurrence wins ties). */
        val display: String,
        /** Corpus frequency rank, or [Int.MAX_VALUE] when the word is not in the frequency list. */
        val rank: Int,
        /** How often the word appears in this text. */
        val occurrences: Int
    )

    /**
     * The [max] most frequent unknown words of the text, most frequent first; unranked words sort
     * after every ranked word, ties by first occurrence. Empty when the learner knows the text.
     */
    fun nextWords(analysis: KnowledgeAnalysis, rankOf: (String) -> Int, max: Int = 5): List<UnlockWord> {
        if (max <= 0) return emptyList()
        val byKey = LinkedHashMap<String, UnlockWord>()
        analysis.paragraphs.forEach { paragraph ->
            paragraph.forEach { token ->
                if (token.status != WordStatus.UNKNOWN) return@forEach
                val key = token.word.lowercase()
                val existing = byKey[key]
                if (existing == null) {
                    byKey[key] = UnlockWord(key, token.word, rankOf(key), 1)
                } else {
                    byKey[key] = existing.copy(occurrences = existing.occurrences + 1)
                }
            }
        }
        return byKey.values.sortedWith(compareBy({ it.rank }, { it.key })).take(max)
    }
}
