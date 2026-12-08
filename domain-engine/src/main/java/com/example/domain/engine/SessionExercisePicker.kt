package com.example.domain.engine

/**
 * The one seam between the daily-session "Text des Tages" card and whatever builds exercises from a real text (8 Dec 2026).
 * The card only ever calls [pick]; a later exercise-kind selector plugs in by providing another implementation, with no other
 * change to the card or the pool. Implementations return exercises in the order they should be shown, at most [max].
 */
fun interface SessionExercisePicker {
    fun pick(text: String, max: Int): List<ArticleExercise>

    companion object {
        /** The gap exercises the article screens already use. */
        fun default(
            ranks: Map<String, Int>,
            kinds: Set<ArticleExerciseKind> = setOf(ArticleExerciseKind.GAP)
        ): SessionExercisePicker = DefaultSessionExercisePicker(ranks, kinds)
    }
}

/**
 * Default seam implementation: [ArticleExerciseExtractor.extract] on the text's paragraphs, seeded by the text so it is stable.
 * [kinds] is the ordered, diagnostic-chosen set ([ExerciseTypeSelector.pick]); WORD_ORDER is dropped because the card only renders
 * multiple-choice items. With the default `{GAP}` the result equals the old gap-only behaviour.
 */
class DefaultSessionExercisePicker(
    private val ranks: Map<String, Int>,
    private val kinds: Set<ArticleExerciseKind> = setOf(ArticleExerciseKind.GAP)
) : SessionExercisePicker {
    override fun pick(text: String, max: Int): List<ArticleExercise> {
        val choiceKinds = kinds.filterTo(LinkedHashSet()) { it != ArticleExerciseKind.WORD_ORDER }
        if (max <= 0 || choiceKinds.isEmpty()) return emptyList()
        val paragraphs = text.split('\n').map { it.trim() }.filter { it.isNotEmpty() }
        val out = ArticleExerciseExtractor.extract(paragraphs, ranks, choiceKinds, max = max, seed = text.hashCode().toLong())
        // Gap-only needs the frequency list; the clause kinds do not, so an empty list still allows them.
        return out
    }
}
