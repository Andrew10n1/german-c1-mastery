package com.example

import com.example.domain.vocabulary.CardState
import com.example.domain.vocabulary.Flashcard
import com.example.domain.vocabulary.FlashcardEngine
import com.example.domain.vocabulary.PracticalVocabulary
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

/** 10 Dec 2026: practical-first new-card order. Fixtures are synthetic ids, not bank content. */
class PracticalVocabularyOrderTest {
    private fun card(id: String, practical: Boolean = false, mine: Boolean = false) =
        Flashcard(id, id, "m", "s", null, null, mine = mine, practical = practical)

    @Test fun registerTagging() {
        assertTrue(PracticalVocabulary.isPractical("umgangssprachlich / Alltag"))
        assertTrue(PracticalVocabulary.isPractical("formell / Arbeit"))
        assertTrue(PracticalVocabulary.isPractical("neutral / Sport"))
        assertTrue(PracticalVocabulary.isPractical("neutral / Freizeit"))
        assertFalse(PracticalVocabulary.isPractical("neutral / Alltag"))
        assertFalse(PracticalVocabulary.isPractical("neutral / Recht"))
        assertFalse(PracticalVocabulary.isPractical("umgangssprachlich / derb"))
        assertFalse(PracticalVocabulary.isPractical(""))
    }

    @Test fun practicalNewCardsComeFirstThenFrequency() {
        val deck = listOf(card("a1"), card("p9", true), card("a2"), card("p5", true))
        val ranks = mapOf("a1" to 1, "a2" to 2, "p9" to 900, "p5" to 500)
        val s = FlashcardEngine.buildSession(deck, emptyMap(), 1, size = 10, maxNew = 4, rankOf = { ranks.getValue(it.id) })
        assertEquals(listOf("p5", "p9", "a1", "a2"), s.map { it.id })
    }

    @Test fun dueFirstAndPersonalWordsStayAhead() {
        val deck = listOf(card("due"), card("mine", mine = true), card("p", true), card("a"))
        val states = mapOf("due" to CardState(1, 0))
        val s = FlashcardEngine.buildSession(deck, states, 5, size = 10, maxNew = 3, rankOf = { 1 })
        assertEquals(listOf("due", "mine", "p", "a"), s.map { it.id })
    }

    @Test fun withoutPracticalCardsOrderIsUnchanged() {
        val deck = listOf(card("a"), card("b"), card("c"))
        val ranks = mapOf("a" to 30, "b" to 10, "c" to 20)
        val s = FlashcardEngine.buildSession(deck, emptyMap(), 1, size = 10, maxNew = 3, rankOf = { ranks.getValue(it.id) })
        assertEquals(listOf("b", "c", "a"), s.map { it.id })
    }
}
