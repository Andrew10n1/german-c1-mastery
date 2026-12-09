package com.example

import com.example.domain.engine.*

import com.example.domain.errorjournal.MistakeCategory
import com.example.domain.errorjournal.MistakeRecord
import com.example.domain.errorjournal.MistakeSkill
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

/** Diagnostic-driven exercise kind choice (8 Dec 2026). Written, not run in this workspace. */
class ExerciseTypeSelectorTest {
    private val gap = ArticleExerciseKind.GAP
    private val connector = ArticleExerciseKind.CONNECTOR
    private val order = ArticleExerciseKind.WORD_ORDER
    private val prep = ArticleExerciseKind.PREPOSITION

    @Test fun noEvidenceGivesGapOnly() {
        assertEquals(listOf(gap), ExerciseTypeSelector.pick(emptyMap(), emptyMap()))
    }

    @Test fun categoriesMapToKindsAndAreOrderedByWeight() {
        val counts = mapOf(
            MistakeCategory.WORD_ORDER to 5, MistakeCategory.CASE_ENDING to 2, MistakeCategory.GENDER_ARTICLE to 1,
            MistakeCategory.GRAMMAR to 4, MistakeCategory.SPELLING to 0
        )
        assertEquals(listOf(order, connector, prep, gap), ExerciseTypeSelector.pick(counts, emptyMap()))
    }

    @Test fun gapAlwaysPresentAndWordChoiceErrorsRaiseIt() {
        val picked = ExerciseTypeSelector.pick(mapOf(MistakeCategory.WORD_CHOICE to 6, MistakeCategory.WORD_ORDER to 2), emptyMap())
        assertEquals(listOf(gap, order), picked)
        assertTrue(gap in ExerciseTypeSelector.pick(mapOf(MistakeCategory.GRAMMAR to 9), emptyMap()))
    }

    @Test fun kindsAboveNinetyPercentAreDroppedAndGapFallsToTheEnd() {
        val counts = mapOf(MistakeCategory.WORD_ORDER to 5, MistakeCategory.GRAMMAR to 3, MistakeCategory.WORD_CHOICE to 10)
        val acc = mapOf(order to 0.95, gap to 0.92, connector to 0.9)
        assertEquals(listOf(connector, gap), ExerciseTypeSelector.pick(counts, acc))
    }

    @Test fun tiesBreakByKindOrderSoThePickIsDeterministic() {
        val counts = mapOf(MistakeCategory.GRAMMAR to 2, MistakeCategory.CASE_ENDING to 2)
        assertEquals(listOf(connector, prep, gap), ExerciseTypeSelector.pick(counts, emptyMap()))
    }

    @Test fun mistakeCategoryIsTheInverseOfKindFor() {
        ArticleExerciseKind.values().forEach { k ->
            assertEquals(k, ExerciseTypeSelector.kindFor(ExerciseTypeSelector.mistakeCategory(k)))
        }
    }

    @Test fun categoryCountsSumOpenRecordsOnly() {
        fun rec(c: MistakeCategory, n: Int, mastered: Boolean) = MistakeRecord(
            key = "$c$n$mastered", category = c, wrongForm = "a", correctForm = "b", exampleContext = "", occurrences = n,
            skills = setOf(MistakeSkill.READING), firstSeenEpochSec = 0, lastSeenEpochSec = 0, mastered = mastered
        )
        val counts = ExerciseTypeSelector.categoryCounts(
            listOf(rec(MistakeCategory.GRAMMAR, 2, false), rec(MistakeCategory.GRAMMAR, 3, false), rec(MistakeCategory.WORD_ORDER, 4, true))
        )
        assertEquals(mapOf(MistakeCategory.GRAMMAR to 5), counts)
    }

    @Test fun accuracyNeedsEnoughAttemptsAndKeepsTheLastWindow() {
        assertNull(ExerciseTypeSelector.accuracy(null))
        assertNull(ExerciseTypeSelector.accuracy("1111"))
        assertEquals(0.8, ExerciseTypeSelector.accuracy("11110")!!, 1e-9)
        var h: String? = null
        repeat(30) { h = ExerciseTypeSelector.appendResult(h, it >= 10) }
        assertEquals(ExerciseTypeSelector.WINDOW, h!!.length)
        assertEquals(1.0, ExerciseTypeSelector.accuracy(h)!!, 1e-9)
    }
}
