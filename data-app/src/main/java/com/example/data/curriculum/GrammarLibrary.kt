package com.example.data.curriculum

import com.example.domain.engine.GrammarPattern
import com.example.domain.engine.GrammarPatternCatalog
import com.example.domain.errorjournal.MistakeCategory

/** A real sentence that shows a grammar pattern, with where it comes from. */
data class GrammarLibraryExample(
    val sentence: String,
    val answer: String,
    val sourceLabel: String,
    val author: String = "",
    val licence: String = "",
    val sourceUrl: String = "",
    val licenceUrl: String? = null,
)

/** One entry of the short grammar library: the pattern's rule line and real example sentences. */
data class GrammarLibraryEntry(val pattern: GrammarPattern, val examples: List<GrammarLibraryExample>)

/**
 * Short grammar library opened from a mistake (owner wave 4, 12 Dec 2026). The rule line is the catalogue's one-line
 * hint; the examples are real sentences from the bundled cloze banks (Wikipedia, Wikinews, Tatoeba, UD German-GSD),
 * shown whole with the pattern word marked. No text is written here. Pure and deterministic.
 */
object GrammarLibrary {
    const val MAX_EXAMPLES = 2
    private const val MIN_LEN = 30
    private const val MAX_LEN = 150

    /** Entry for a Fehler-Journal mistake, or null when it maps to no catalogued pattern. */
    fun forMistake(
        category: MistakeCategory,
        wrongForm: String,
        correctForm: String,
        items: List<GrammarClozeItem>
    ): GrammarLibraryEntry? {
        val pattern = GrammarPatternCatalog.forMistake(category, wrongForm, correctForm) ?: return null
        return entry(pattern, items)
    }

    fun entry(pattern: GrammarPattern, items: List<GrammarClozeItem>): GrammarLibraryEntry =
        GrammarLibraryEntry(pattern, examples(pattern, items, MAX_EXAMPLES))

    /** Up to [max] real sentences for [pattern]: whole sentence, readable length, one per answer word, shortest first. */
    fun examples(pattern: GrammarPattern, items: List<GrammarClozeItem>, max: Int): List<GrammarLibraryExample> =
        GrammarRoundBuilder.byPattern(items)[pattern.id].orEmpty()
            .filter { it.sentenceGap.contains("____") }
            .map { it to it.sentenceGap.replace("____", it.answer) }
            .filter { (_, s) -> s.length in MIN_LEN..MAX_LEN }
            // Shortest first reads fastest; id breaks ties so the pick is stable.
            .sortedWith(compareBy({ it.second.length }, { it.first.id }))
            .distinctBy { it.first.answer.lowercase() }
            .take(max)
            .map { (item, sentence) ->
                GrammarLibraryExample(
                    sentence, item.answer, listOfNotNull(item.source, item.sourceTitle).distinct().joinToString(" · "),
                    item.author, item.licence, item.sourceUrl, item.licenceUrl,
                )
            }
}
