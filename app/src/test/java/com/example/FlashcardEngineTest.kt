package com.example

import com.example.domain.vocabulary.CardGrade
import com.example.domain.vocabulary.CardState
import com.example.domain.vocabulary.Flashcard
import com.example.domain.vocabulary.FlashcardEngine
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class FlashcardEngineTest {
    private fun card(id: String) = Flashcard(id, id, "m", "s", null, null)

    @Test fun clozeDropsLeadingEtwasAndBlanksPhrase() {
        val c = FlashcardEngine.makeCloze("etwas in Betracht ziehen", "Wir sollten das ernsthaft in Betracht ziehen.")
        assertNotNull(c)
        assertEquals("in Betracht ziehen", c!!.second)
        assertTrue(!c.first.contains("Betracht"))
    }

    @Test fun clozeMatchesInflectedSingleWord() {
        val c = FlashcardEngine.makeCloze("erwägen", "Sie erwägt einen Wechsel.")
        assertEquals("erwägt", c?.second)
    }

    @Test fun clozeFallsBackToKeyWordForSeparableVerbs() {
        val c = FlashcardEngine.makeCloze("eine Untersuchung durchführen", "Das Institut führte eine Untersuchung zur Lesekompetenz durch.")
        assertEquals("Untersuchung", c?.second)
    }

    @Test fun clozeNullWhenAbsent() {
        assertNull(FlashcardEngine.makeCloze("außer Zweifel stehen", "Das ist klar."))
    }

    @Test fun answerChecking() {
        assertEquals(CardGrade.KNEW, FlashcardEngine.checkAnswer("  In betracht ziehen ", "in Betracht ziehen"))
        assertEquals(CardGrade.KNEW, FlashcardEngine.checkAnswer("erwaegt", "erwägt"))
        assertEquals(CardGrade.ALMOST, FlashcardEngine.checkAnswer("erwagt", "erwägt"))
        assertEquals(CardGrade.MISSED, FlashcardEngine.checkAnswer("", "erwägt"))
        assertEquals(CardGrade.MISSED, FlashcardEngine.checkAnswer("xyz", "erwägt"))
    }

    @Test fun scheduling() {
        val a = FlashcardEngine.nextState(null, CardGrade.KNEW, 100)
        assertEquals(CardState(1, 101), a)
        val b = FlashcardEngine.nextState(a, CardGrade.KNEW, 101)
        assertEquals(CardState(2, 103), b)
        assertEquals(CardState(0, 105), FlashcardEngine.nextState(b, CardGrade.MISSED, 105))
        assertEquals(CardState(2, 106), FlashcardEngine.nextState(b, CardGrade.ALMOST, 105))
    }

    @Test fun easySkipsOneBoxAheadOfKnewAndIsCapped() {
        assertEquals(CardState(2, 102), FlashcardEngine.nextState(null, CardGrade.EASY, 100))
        assertEquals(CardState(4, 108), FlashcardEngine.nextState(CardState(2, 100), CardGrade.EASY, 100))
        val last = FlashcardEngine.intervals.lastIndex
        assertEquals(CardState(last, 100L + FlashcardEngine.intervals[last]), FlashcardEngine.nextState(CardState(last - 1, 100), CardGrade.EASY, 100))
        assertEquals(CardState(last, 100L + FlashcardEngine.intervals[last]), FlashcardEngine.nextState(CardState(last, 100), CardGrade.EASY, 100))
    }

    @Test fun savedWordBecomesCardAndComesFirst() {
        val c = FlashcardEngine.fromSavedWord("saved-word:1", "Rückgrat", "backbone", "Das Rückgrat der Wirtschaft ist der Mittelstand.", "")
        assertNotNull(c)
        assertEquals("Rückgrat", c!!.clozeAnswer)
        assertTrue(c.mine)
        assertNull(FlashcardEngine.fromSavedWord("x", "Wort", "word", "", ""))
        val deck = (1..10).map { card("c$it") } + c
        val s = FlashcardEngine.buildSession(deck, emptyMap(), today = 100, size = 5, maxNew = 3)
        assertEquals("saved-word:1", s.first().id)
    }

    @Test fun newCardsFollowFrequencyAndDuplicatesDrop() {
        val ranks = mapOf("c1" to 900, "c2" to 50, "c3" to 400)
        val deck = listOf(card("c1"), card("c2"), card("c3"))
        val s = FlashcardEngine.buildSession(deck, emptyMap(), today = 7, size = 5, maxNew = 3, rankOf = { ranks.getValue(it.id) })
        assertEquals(listOf("c2", "c3", "c1"), s.map { it.id })
        val mine = Flashcard("m", "C2", "x", "s", null, null, mine = true)
        assertEquals(listOf("m", "c1", "c3"), FlashcardEngine.mergeDecks(listOf(mine), deck).map { it.id })
    }

    @Test fun colloquialSliceFromRegisterLadder() {
        val e = com.example.domain.registerladder.RegisterLadder.entries.first()
        val c = FlashcardEngine.fromRegisterEntry(e.id, e.concept, e.colloquial, e.note)
        assertEquals(FlashcardEngine.SLICE_COLLOQUIAL, c.slice)
        assertEquals(e.colloquial, c.expression)
        assertNull(c.clozeAnswer)
        assertTrue(c.meaningEn.contains(e.concept))
    }

    @Test fun sessionPutsDueFirstThenNew() {
        val deck = (1..10).map { card("c$it") }
        val states = mapOf("c3" to CardState(1, 90), "c4" to CardState(1, 200))
        val s = FlashcardEngine.buildSession(deck, states, today = 100, size = 5, maxNew = 3)
        assertEquals("c3", s.first().id)
        assertTrue("c4" !in s.map { it.id })
        assertEquals(4, s.size)
        assertEquals(1, FlashcardEngine.dueCount(deck, states, 100))
    }
}

class VocabCoverageTest {
    private val ranks = mapOf("die" to 1, "und" to 2, "haus" to 300, "forschung" to 3000)
    private val rankOf = { w: String -> ranks[w] ?: Int.MAX_VALUE }

    @Test fun coverageGrowsWithRank() {
        val t = com.example.domain.vocabulary.VocabCoverage.tokenize("Die Forschung und das Haus")
        assertEquals(5, t.size)
        val c = com.example.domain.vocabulary.VocabCoverage.curve(t, rankOf, listOf(10, 500, 5000))
        assertEquals(0.4, c[0].second, 1e-9)
        assertEquals(0.6, c[1].second, 1e-9)
        assertEquals(0.8, c[2].second, 1e-9)
        assertEquals(0.5, com.example.domain.vocabulary.VocabCoverage.interpolate(c, 255), 0.2)
    }

    @Test fun knownWordsAndHighlights() {
        val known = com.example.domain.vocabulary.VocabCoverage.knownTokens(listOf("etwas in Betracht ziehen"))
        assertEquals(setOf("betracht", "ziehen"), known)
        val text = "Wir ziehen das in Betracht."
        assertEquals(listOf(4..9, 18..25), com.example.domain.vocabulary.VocabCoverage.highlightSpans(text, setOf("ziehen", "betracht")))
        assertEquals(0.4, com.example.domain.vocabulary.VocabCoverage.knownCoverage(com.example.domain.vocabulary.VocabCoverage.tokenize(text), setOf("ziehen", "betracht")), 1e-9)
    }

    @Test fun srsQualityMapping() {
        assertEquals(4, FlashcardEngine.srsQuality(CardGrade.EASY))
        assertEquals(3, FlashcardEngine.srsQuality(CardGrade.KNEW))
        assertEquals(2, FlashcardEngine.srsQuality(CardGrade.ALMOST))
        assertEquals(1, FlashcardEngine.srsQuality(CardGrade.MISSED))
    }

    @Test fun srsCardKeepsLibraryCardAndPillar() {
        val lib = com.example.domain.model.C1VocabCard(
            id = "yr_voc_1", pillar = com.example.domain.model.C1Pillar.RHETORIK,
            expression = "e", grammarTag = "g", register = "r", meaningEn = "m",
            exampleDe = "s", trapWarning = "t", visualHint = "v",
            diagramType = com.example.domain.model.VisualDiagramType.COLLOCATION_NETWORK
        )
        val f = Flashcard("yr_voc_1", "e", "m", "s", null, null)
        assertEquals(lib, FlashcardEngine.srsCardFor(f, mapOf(lib.id to lib)))
    }

    @Test fun srsCardSynthesizedForSavedAndRegisterCards() {
        val mine = Flashcard("saved-word:1", "Rückgrat", "backbone", "s", null, null, mine = true)
        val a = FlashcardEngine.srsCardFor(mine, emptyMap())
        assertEquals("saved-word:1", a.id)
        assertEquals("Eigenes Wort", a.grammarTag)
        assertEquals(com.example.domain.model.C1Pillar.NOMEN_VERB, a.pillar)
        val reg = FlashcardEngine.srsCardFor(Flashcard("reg_1", "x", "y", "z", null, null, slice = FlashcardEngine.SLICE_COLLOQUIAL), emptyMap())
        assertEquals("reg_1", reg.id)
        assertEquals("umgangssprachlich", reg.register)
    }
}
