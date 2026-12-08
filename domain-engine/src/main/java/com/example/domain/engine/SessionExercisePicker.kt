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
        fun default(ranks: Map<String, Int>): SessionExercisePicker = DefaultSessionExercisePicker(ranks)
    }
}

/** Default seam implementation: [ArticleExerciseExtractor.gapExercises] on the text's paragraphs, seeded by the text so it is stable. */
class DefaultSessionExercisePicker(private val ranks: Map<String, Int>) : SessionExercisePicker {
    override fun pick(text: String, max: Int): List<ArticleExercise> {
        if (max <= 0 || ranks.isEmpty()) return emptyList()
        val paragraphs = text.split('\n').map { it.trim() }.filter { it.isNotEmpty() }
        return ArticleExerciseExtractor.gapExercises(paragraphs, ranks, max = max, seed = text.hashCode().toLong())
    }
}
