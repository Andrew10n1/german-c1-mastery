package com.example

import com.example.domain.vocabulary.CardState
import com.example.domain.vocabulary.Flashcard
import com.example.domain.vocabulary.FlashcardEngine
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class CollocationDeckTest {
    private fun card(id: String) = Flashcard(id, id, "m", "s", null, null)
    private val deck = (1..6).map { card("col_x_$it") } + (1..4).map { card("v_$it") }

    @Test fun `deck keeps only collocations in order`() {
        assertEquals((1..6).map { "col_x_$it" }, FlashcardEngine.collocationDeck(deck).map { it.id })
        assertTrue(FlashcardEngine.collocationDeck(emptyList()).isEmpty())
        assertTrue(FlashcardEngine.collocationDeck((1..3).map { card("v_$it") }).isEmpty())
    }

    @Test fun `session never contains a non collocation and respects maxNew`() {
        val s = FlashcardEngine.collocationSession(deck, emptyMap(), today = 5, size = 10, maxNew = 3)
        assertEquals(3, s.size)
        assertTrue(s.all { it.id.startsWith("col_") })
    }

    @Test fun `due collocations come first and a due vocab card is ignored`() {
        val states = mapOf("col_x_4" to CardState(1, 2), "v_1" to CardState(1, 0))
        val s = FlashcardEngine.collocationSession(deck, states, today = 5, size = 4, maxNew = 2)
        assertEquals("col_x_4", s.first().id)
        assertTrue(s.none { it.id == "v_1" })
    }

    @Test fun `progress counts box two and higher`() {
        val states = mapOf("col_x_1" to CardState(2, 9), "col_x_2" to CardState(1, 9), "col_x_3" to CardState(5, 9), "v_1" to CardState(6, 9))
        assertEquals(2 to 6, FlashcardEngine.collocationProgress(deck, states))
        assertEquals(0 to 0, FlashcardEngine.collocationProgress(emptyList(), emptyMap()))
    }

    @Test fun `slice stays untouched so the colloquial filter is not polluted`() {
        assertTrue(FlashcardEngine.collocationDeck(deck).all { it.slice == null })
    }
}
