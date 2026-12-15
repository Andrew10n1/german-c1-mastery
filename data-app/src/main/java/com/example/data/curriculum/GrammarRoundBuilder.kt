package com.example.data.curriculum

import com.example.domain.engine.ArticleExercise
import com.example.domain.engine.ArticleExerciseKind
import com.example.domain.engine.GrammarPattern
import com.example.domain.engine.GrammarPatternCatalog
import kotlin.random.Random

/** One question of a grammar round: a real sentence with a gap, tagged with the pattern it practises. */
data class GrammarRoundExercise(
    val id: String,
    val patternId: String,
    val gapSentence: String,
    val options: List<String>,
    val answerIndex: Int,
    val answer: String,
    val sourceLabel: String,
    val sourceUrl: String,
    val licence: String,
    val author: String = "",
    val licenceUrl: String? = null,
) {
    /** The original sentence, shown after answering. */
    val solutionSentence: String get() = gapSentence.replace("____", answer)
}

/**
 * Builds a short grammar round from the bundled real-text cloze items (Tatoeba, Wikinews, Wikipedia; sentences were
 * cut and gapped by rules, no text was written). Pure and deterministic for a given seed. 8 Dec 2026, Claude Code.
 */
object GrammarRoundBuilder {
    const val DEFAULT_PER_PATTERN = 4

    /** Items grouped by catalogued pattern id. Items outside the catalogue are dropped. */
    fun byPattern(items: List<GrammarClozeItem>): Map<String, List<GrammarClozeItem>> =
        items.mapNotNull { item ->
            GrammarPatternCatalog.forClozeItem(item.topic, item.answer)?.let { it.id to item }
        }.groupBy({ it.first }, { it.second })

    /** Patterns that have at least [min] real sentences. */
    fun availablePatterns(items: List<GrammarClozeItem>, min: Int = 2): Set<String> =
        byPattern(items).filterValues { it.size >= min }.keys

    fun build(
        items: List<GrammarClozeItem>,
        pattern: GrammarPattern,
        count: Int = DEFAULT_PER_PATTERN,
        seed: Long = 0L,
        /** Item ids to skip (e.g. flagged "Unklar"). */
        exclude: (String) -> Boolean = { false }
    ): List<GrammarRoundExercise> {
        val rnd = Random(seed)
        return byPattern(items)[pattern.id].orEmpty()
            .filterNot { exclude(it.id) }
            .distinctBy { it.sentenceGap }
            .shuffled(rnd)
            .take(count.coerceAtLeast(0))
            .map { item ->
                val options = item.options.shuffled(rnd)
                GrammarRoundExercise(
                    id = item.id,
                    patternId = pattern.id,
                    gapSentence = item.sentenceGap,
                    options = options,
                    answerIndex = options.indexOf(item.answer),
                    answer = item.answer,
                    sourceLabel = listOfNotNull(item.source, item.sourceTitle).joinToString(": "),
                    sourceUrl = item.sourceUrl,
                    licence = item.licence,
                    author = item.author,
                    licenceUrl = item.licenceUrl,
                )
            }
    }

    /**
     * Tags kind-aware extractor output (CONNECTOR / PREPOSITION / GAP exercises made from a real article) with catalogued
     * patterns; exercises that match none, and WORD_ORDER ones, are dropped. [sourceLabel] names the article.
     */
    fun fromArticle(exercises: List<ArticleExercise>, sourceLabel: String, sourceUrl: String): List<GrammarRoundExercise> =
        exercises.filter { it.kind != ArticleExerciseKind.WORD_ORDER && it.answerIndex in it.options.indices }.mapNotNull { e ->
            val p = GrammarPatternCatalog.forArticleExercise(e) ?: return@mapNotNull null
            GrammarRoundExercise(e.id, p.id, e.gapSentence.replace("_____", "____"), e.options, e.answerIndex, e.answer, sourceLabel, sourceUrl, "")
        }
}
