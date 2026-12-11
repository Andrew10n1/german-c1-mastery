package com.example.domain.vocabulary

/**
 * Custom word-list import (11 Dec 2026). Pure Kotlin.
 * A pasted list is matched against the library deck. Words with no library card are reported,
 * not invented: a card needs a sourced example sentence (save them from a text instead).
 */
object VocabImport {
    data class Outcome(val matched: List<Flashcard>, val unmatched: List<String>)

    private val ARTICLES = setOf("der", "die", "das", "den", "dem", "des", "ein", "eine", "einen", "einem", "einer", "sich")
    private const val MAX_WORD_LENGTH = 40

    /** Splits on new lines, commas and semicolons; trims, drops empty and over-long entries, removes duplicates. */
    fun parse(text: String): List<String> =
        text.split('\n', ',', ';')
            .map { it.trim() }
            .filter { it.isNotEmpty() && it.length <= MAX_WORD_LENGTH }
            .distinctBy { key(it) }

    fun match(words: List<String>, deck: List<Flashcard>): Outcome {
        val index = HashMap<String, Flashcard>()
        for (card in deck) {
            index.putIfAbsent(key(card.expression), card)
        }
        val matched = LinkedHashMap<String, Flashcard>()
        val unmatched = mutableListOf<String>()
        for (word in words) {
            val card = index[key(word)]
            if (card == null) unmatched += word else matched.putIfAbsent(card.id, card)
        }
        return Outcome(matched.values.toList(), unmatched)
    }

    /** Matched cards that are not in training yet enter as due today, Leitner box 0. */
    fun adopt(matched: List<Flashcard>, existing: Map<String, CardState>, today: Long): Map<String, CardState> =
        matched.filter { it.id !in existing }.associate { it.id to CardState(0, today) }

    /** Lowercase, trimmed, leading article dropped, so "der Hund" and "Hund" match. */
    private fun key(text: String): String =
        text.trim().lowercase().split(Regex("\\s+")).dropWhile { it in ARTICLES }.joinToString(" ").trimEnd('.', '!', '?')
}
