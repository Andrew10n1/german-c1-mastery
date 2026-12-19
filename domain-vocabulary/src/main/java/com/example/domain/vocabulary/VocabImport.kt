package com.example.domain.vocabulary

/** A pasted list is matched only against the library. No cards or examples are invented. */
object VocabImport {
    data class Choice(val phrase: String, val cards: List<Flashcard>)
    data class Outcome(
        val matched: List<Flashcard>,
        val unmatched: List<String>,
        val ambiguous: List<Choice> = emptyList(),
        val overlong: List<String> = emptyList()
    )

    private val ARTICLES = setOf("der", "die", "das", "den", "dem", "des", "ein", "eine", "einen", "einem", "einer")
    private const val MAX_WORD_LENGTH = 40
    private val space = Regex("\\s+")

    private fun entries(text: String): List<String> = text.split('\n', ',', ';')
        .map(String::trim).filter(String::isNotEmpty).distinctBy(::exactKey)

    fun parse(text: String): List<String> = entries(text).filter { it.length <= MAX_WORD_LENGTH }

    fun preview(text: String, deck: List<Flashcard>): Outcome {
        val entries = entries(text)
        return match(entries.filter { it.length <= MAX_WORD_LENGTH }, deck)
            .copy(overlong = entries.filter { it.length > MAX_WORD_LENGTH })
    }

    fun match(words: List<String>, deck: List<Flashcard>): Outcome {
        val exact = deck.groupBy { articleNormalizedKey(it.expression) }
        val caseFolded = deck.groupBy { articleNormalizedKey(it.expression).lowercase() }
        val grouped = deck.groupBy { articleFreeKey(it.expression).lowercase() }
        val matched = LinkedHashMap<String, Flashcard>()
        val unmatched = mutableListOf<String>()
        val ambiguous = mutableListOf<Choice>()
        for (word in words) {
            val stripped = articleFreeKey(word)
            val explicitlyHasArticle = stripped != exactKey(word)
            val pool = if (explicitlyHasArticle) exact[articleNormalizedKey(word)].orEmpty().ifEmpty { caseFolded[articleNormalizedKey(word).lowercase()].orEmpty() }.ifEmpty {
                // A card without an article can match; a card with a different article cannot.
                grouped[stripped.lowercase()].orEmpty().filter { articleFreeKey(it.expression) == exactKey(it.expression) }
            } else grouped[stripped.lowercase()].orEmpty()
            val candidates = pool.filter { articleFreeKey(it.expression) == stripped }.ifEmpty { pool }
                .sortedBy { it.id }
                .distinctBy { Triple(it.expression, it.meaningEn, it.exampleDe) }
            when (candidates.size) {
                0 -> unmatched += word
                1 -> candidates.single().let { matched.putIfAbsent(it.id, it) }
                else -> ambiguous += Choice(word, candidates)
            }
        }
        return Outcome(matched.values.toList(), unmatched, ambiguous)
    }

    private fun exactKey(text: String): String = text.trim().split(space).joinToString(" ").trimEnd('.', '!', '?')

    private fun articleNormalizedKey(text: String): String {
        val exact = exactKey(text)
        val first = exact.substringBefore(' ')
        return if (first.lowercase() in ARTICLES && first.length < exact.length) "${first.lowercase()} ${exact.substringAfter(' ')}" else exact
    }

    /** A reflexive pronoun stays part of the expression: umziehen and sich umziehen are different. */
    private fun articleFreeKey(text: String): String {
        val exact = exactKey(text)
        val first = exact.substringBefore(' ')
        return if (first.lowercase() in ARTICLES && first.length < exact.length) exact.substringAfter(' ') else exact
    }
}
