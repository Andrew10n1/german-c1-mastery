package com.example.domain.engine

import com.example.domain.errorjournal.MistakeCategory
import com.example.domain.errorjournal.MistakeRecord

/**
 * Diagnostic-driven choice of the article exercise types (8 Dec 2026). Pure: no storage, no clock.
 *
 * Mapping from Fehler-Journal categories to the exercise that practises them (documented assumption: the journal has no
 * "connector" category, so GRAMMAR, the closest bucket for clause-linking errors, maps to CONNECTOR):
 *   WORD_ORDER -> WORD_ORDER; CASE_ENDING, GENDER_ARTICLE -> PREPOSITION (case government); GRAMMAR -> CONNECTOR;
 *   WORD_CHOICE and everything else (SPELLING, REGISTER, PRONUNCIATION) -> GAP.
 * Writing the outcome back uses the inverse, [mistakeCategory], so what an exercise records is what the selector later reads.
 */
object ExerciseTypeSelector {
    /** Accuracy above this over the recent window takes a kind out of the list (nothing left to practise there). */
    const val MASTERED_ACCURACY = 0.9
    /** Attempts a kind needs before its accuracy counts (see [accuracy]). */
    const val MIN_ATTEMPTS = 5
    /** Window of remembered results per kind. */
    const val WINDOW = 20

    fun kindFor(category: MistakeCategory): ArticleExerciseKind = when (category) {
        MistakeCategory.WORD_ORDER -> ArticleExerciseKind.WORD_ORDER
        MistakeCategory.CASE_ENDING, MistakeCategory.GENDER_ARTICLE -> ArticleExerciseKind.PREPOSITION
        MistakeCategory.GRAMMAR -> ArticleExerciseKind.CONNECTOR
        else -> ArticleExerciseKind.GAP
    }

    /**
     * Ordered kinds to practise, most needed first; the order is meant to be passed as an ordered set to
     * [ArticleExerciseExtractor.extract]. Weight of a kind = recent error count of its categories (GAP also gets a base weight of 1
     * so it is never empty). A kind needs at least one error to appear; a kind with recent accuracy above [MASTERED_ACCURACY] is
     * dropped. GAP is always in the result: by weight normally, last when it was mastered. No evidence at all gives `[GAP]`.
     */
    fun pick(
        errorCategoryCounts: Map<MistakeCategory, Int>,
        recentAccuracyByKind: Map<ArticleExerciseKind, Double>
    ): List<ArticleExerciseKind> {
        val weights = ArticleExerciseKind.values().associateWith { if (it == ArticleExerciseKind.GAP) 1 else 0 }.toMutableMap()
        for ((category, count) in errorCategoryCounts) {
            if (count <= 0) continue
            val k = kindFor(category)
            weights[k] = weights.getValue(k) + count
        }
        fun mastered(k: ArticleExerciseKind) = (recentAccuracyByKind[k] ?: 0.0) > MASTERED_ACCURACY
        val ranked = ArticleExerciseKind.values()
            .filter { it != ArticleExerciseKind.GAP && weights.getValue(it) > 0 && !mastered(it) }
        val gap = ArticleExerciseKind.GAP
        val withGap = if (mastered(gap)) ranked.sortedWith(compareByDescending<ArticleExerciseKind> { weights.getValue(it) }.thenBy { it.ordinal }) + gap
        else (ranked + gap).sortedWith(compareByDescending<ArticleExerciseKind> { weights.getValue(it) }.thenBy { it.ordinal })
        return withGap
    }

    /** Open (not mastered) journal records summed by category: the `errorCategoryCounts` input of [pick]. */
    fun categoryCounts(records: List<MistakeRecord>): Map<MistakeCategory, Int> =
        records.filter { !it.mastered }.groupBy { it.category }.mapValues { (_, rs) -> rs.sumOf { it.occurrences } }

    /** The journal category an exercise of [kind] records a wrong answer under (inverse of [kindFor]). */
    fun mistakeCategory(kind: ArticleExerciseKind): MistakeCategory = when (kind) {
        ArticleExerciseKind.GAP -> MistakeCategory.WORD_CHOICE
        ArticleExerciseKind.CONNECTOR -> MistakeCategory.GRAMMAR
        ArticleExerciseKind.WORD_ORDER -> MistakeCategory.WORD_ORDER
        ArticleExerciseKind.PREPOSITION -> MistakeCategory.CASE_ENDING
    }

    /** Appends one result to a kind's history string ('1' right, '0' wrong), keeping the last [WINDOW]. */
    fun appendResult(history: String?, correct: Boolean): String = ((history ?: "") + if (correct) '1' else '0').takeLast(WINDOW)

    /** Share of '1' in [history], or null with fewer than [MIN_ATTEMPTS] results. */
    fun accuracy(history: String?): Double? {
        val h = history?.filter { it == '0' || it == '1' } ?: return null
        if (h.length < MIN_ATTEMPTS) return null
        return h.count { it == '1' }.toDouble() / h.length
    }
}

/** Journal category this exercise records a wrong answer under. */
val ArticleExercise.mistakeCategory: MistakeCategory get() = ExerciseTypeSelector.mistakeCategory(kind)
