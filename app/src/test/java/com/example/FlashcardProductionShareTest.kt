package com.example

import com.example.domain.vocabulary.Flashcard
import com.example.domain.vocabulary.FlashcardEngine
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class FlashcardProductionShareTest {
    private fun cloze(i: Int) = Flashcard("c$i", "w$i", "m", "s", "_ _", "w$i")
    private fun plain(i: Int) = Flashcard("p$i", "w$i", "m", "s", null, null)

    @Test fun `empty session gives empty set`() {
        assertTrue(FlashcardEngine.productionIds(emptyList(), 5).isEmpty())
    }

    @Test fun `share is guaranteed on an all cloze session`() {
        val session = (1..10).map { cloze(it) }
        assertEquals(4, FlashcardEngine.productionIds(session, 3, 0.4f).size)
        assertEquals(1, FlashcardEngine.productionIds(session, 3, 0.05f).size)
    }

    @Test fun `cards without cloze count toward the share`() {
        val session = (1..4).map { plain(it) } + (1..6).map { cloze(it) }
        val ids = FlashcardEngine.productionIds(session, 0, 0.4f)
        assertEquals(4, ids.size)
        assertTrue((1..4).all { "p$it" in ids })
    }

    @Test fun `share zero keeps only natural production and share one is everything`() {
        val session = (1..3).map { plain(it) } + (1..3).map { cloze(it) }
        assertEquals(3, FlashcardEngine.productionIds(session, 0, 0f).size)
        assertEquals(6, FlashcardEngine.productionIds(session, 0, 1f).size)
        assertEquals(6, FlashcardEngine.productionIds(session, 0, 7f).size)
        assertEquals(3, FlashcardEngine.productionIds(session, 0, -1f).size)
    }

    @Test fun `NaN falls back to the default share`() {
        val session = (1..10).map { cloze(it) }
        assertEquals(4, FlashcardEngine.productionIds(session, 1, Float.NaN).size)
    }

    @Test fun `deterministic per day and rotates across days`() {
        val session = (1..10).map { cloze(it) }
        assertEquals(FlashcardEngine.productionIds(session, 2), FlashcardEngine.productionIds(session, 2))
        assertTrue(FlashcardEngine.productionIds(session, 2) != FlashcardEngine.productionIds(session, 3))
        assertEquals(4, FlashcardEngine.productionIds(session, -7).size)
    }

    @Test fun `single card session with positive share is production`() {
        assertEquals(setOf("c1"), FlashcardEngine.productionIds(listOf(cloze(1)), 0, 0.2f))
    }
}
