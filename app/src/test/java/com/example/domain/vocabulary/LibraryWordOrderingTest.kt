package com.example.domain.vocabulary

import com.example.data.local.SavedWordReviewItem
import com.example.data.local.SavedWordSenseEntity
import org.junit.Assert.assertEquals
import org.junit.Test

class LibraryWordOrderingTest {

    private fun item(id: String, lemma: String, createdAt: Long, nextReviewAt: Long?, source: String) =
        SavedWordReviewItem(
            word = SavedWordSenseEntity(
                id = id,
                senseKey = "sense-$id",
                word = lemma,
                lemma = lemma,
                meaningDe = "",
                translation = "",
                targetLanguage = "de",
                registerDe = "",
                exampleDe = "",
                contextSentence = "",
                sourceTitle = source,
                sourceUrl = null,
                provenance = "test",
                createdAt = createdAt
            ),
            nextReviewAt = nextReviewAt
        )

    @Test
    fun newestSortsByCreatedAtDescending() {
        val items = listOf(
            item("a", "alt", 100L, null, "Q"),
            item("b", "neu", 300L, null, "Q"),
            item("c", "mittel", 200L, null, "Q")
        )
        assertEquals(listOf("b", "c", "a"), LibraryWordOrdering.sorted(items, LibraryWordSort.NEWEST).map { it.word.id })
    }

    @Test
    fun alphabeticalFallsBackToWordAndIgnoresCase() {
        val items = listOf(
            item("a", "Zebra", 0L, null, "Q"),
            item("b", "apfel", 0L, null, "Q"),
            item("c", "Mittel", 0L, null, "Q")
        )
        assertEquals(listOf("b", "c", "a"), LibraryWordOrdering.sorted(items, LibraryWordSort.ALPHABETICAL).map { it.word.id })
    }

    @Test
    fun dueSortsScheduledFirstAndUnscheduledLast() {
        val items = listOf(
            item("a", "ohne", 0L, null, "Q"),
            item("b", "spaet", 0L, 500L, "Q"),
            item("c", "frueh", 0L, 100L, "Q")
        )
        assertEquals(listOf("c", "b", "a"), LibraryWordOrdering.sorted(items, LibraryWordSort.DUE).map { it.word.id })
    }

    @Test
    fun sourcesWithCountsSkipsBlankTitlesAndSortsByCount() {
        val items = listOf(
            item("a", "eins", 0L, null, "Zeit Online"),
            item("b", "zwei", 0L, null, "Zeit Online"),
            item("c", "drei", 0L, null, "  "),
            item("d", "vier", 0L, null, "Tagesschau")
        )
        assertEquals(listOf("Zeit Online" to 2, "Tagesschau" to 1), LibraryWordOrdering.sourcesWithCounts(items))
    }
}
