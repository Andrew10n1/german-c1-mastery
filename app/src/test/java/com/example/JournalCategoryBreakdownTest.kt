package com.example

import com.example.domain.errorjournal.MistakeCategory
import com.example.domain.errorjournal.MistakeRecord
import com.example.domain.errorjournal.MistakeSkill
import com.example.ui.screens.journalCategoryBreakdown
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class JournalCategoryBreakdownTest {

    private fun record(key: String, category: MistakeCategory, mastered: Boolean = false) = MistakeRecord(
        key = key,
        category = category,
        wrongForm = "falsch-$key",
        correctForm = "richtig-$key",
        exampleContext = "Kontext $key",
        occurrences = 2,
        skills = setOf(MistakeSkill.WRITING),
        firstSeenEpochSec = 1L,
        lastSeenEpochSec = 2L,
        consecutiveCorrect = if (mastered) 3 else 0,
        mastered = mastered
    )

    @Test fun categoriesAreTalliedAndSortedByTotal() {
        val out = journalCategoryBreakdown(
            listOf(
                record("a", MistakeCategory.GENDER_ARTICLE),
                record("b", MistakeCategory.GENDER_ARTICLE, mastered = true),
                record("c", MistakeCategory.CASE_ENDING),
                record("d", MistakeCategory.WORD_ORDER),
                record("e", MistakeCategory.WORD_ORDER),
                record("f", MistakeCategory.WORD_ORDER),
            )
        )
        assertEquals(
            listOf(MistakeCategory.WORD_ORDER, MistakeCategory.GENDER_ARTICLE, MistakeCategory.CASE_ENDING),
            out.map { it.category }
        )
        val genus = out.first { it.category == MistakeCategory.GENDER_ARTICLE }
        assertEquals(1, genus.active)
        assertEquals(1, genus.mastered)
    }

    @Test fun emptyJournalYieldsNoBreakdown() {
        assertTrue(journalCategoryBreakdown(emptyList()).isEmpty())
    }
}
