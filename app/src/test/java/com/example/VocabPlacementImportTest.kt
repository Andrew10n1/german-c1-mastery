package com.example

import com.example.domain.vocabulary.CardState
import com.example.domain.vocabulary.Flashcard
import com.example.domain.vocabulary.FlashcardEngine
import com.example.domain.vocabulary.VocabImport
import com.example.domain.vocabulary.VocabPlacement
import com.example.domain.vocabulary.VocabularyFrequencyRanker
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class VocabPlacementImportTest {
    private val ranker = VocabularyFrequencyRanker((1..10_000).associate { "w$it" to it })

    private fun card(id: String, expr: String, mine: Boolean = false) =
        Flashcard(id, expr, "m", "s", null, null, mine = mine)

    /** Ten library cards per frequency band, each on its own rank. */
    private fun deckAcrossBands(): List<Flashcard> =
        VocabPlacement.BANDS.flatMapIndexed { band, range ->
            (1..10).map { k -> val rank = range.first + k * 10; card("b${band}_$k", "w$rank") }
        }

    private fun band(c: Flashcard): Int = VocabPlacement.bandOf(ranker.rankOfExpression(c.expression))!!

    @Test fun sampleTakesSixPerBandAndSkipsLearnerWords() {
        val deck = deckAcrossBands() + card("mine", "w5", mine = true)
        val s = VocabPlacement.sample(deck, ranker)
        assertEquals(VocabPlacement.BANDS.size * VocabPlacement.PER_BAND, s.size)
        assertTrue(s.none { it.mine })
        VocabPlacement.BANDS.indices.forEach { b -> assertEquals(VocabPlacement.PER_BAND, s.count { band(it) == b }) }
    }

    @Test fun resultReportsTopOfUnbrokenKnownRun() {
        val s = VocabPlacement.sample(deckAcrossBands(), ranker)
        val knowFirstThree = s.associate { it.id to (band(it) <= 2) }
        assertEquals(VocabPlacement.BANDS[2].last, VocabPlacement.result(knowFirstThree, s, ranker).knownUpTo)
        // A gap stops the run: bands 0 and 2 known, band 1 not.
        val gap = s.associate { it.id to (band(it) == 0 || band(it) == 2) }
        assertEquals(VocabPlacement.BANDS[0].last, VocabPlacement.result(gap, s, ranker).knownUpTo)
        assertEquals(0, VocabPlacement.result(s.associate { it.id to false }, s, ranker).knownUpTo)
    }

    @Test fun seedStatesSeedKnownWordsAndKeepExistingState() {
        val seeds = VocabPlacement.seedStates(
            mapOf("a" to true, "b" to false, "c" to true),
            mapOf("c" to CardState(5, 99L)),
            today = 10L
        )
        assertEquals(setOf("a"), seeds.keys)
        assertEquals(CardState(VocabPlacement.SEED_BOX, 10L + FlashcardEngine.intervals[VocabPlacement.SEED_BOX]), seeds.getValue("a"))
    }

    @Test fun parseSplitsTrimsAndDedupes() {
        assertEquals(listOf("Hund", "katze"), VocabImport.parse(" Hund\n katze ,Hund; \n"))
    }

    @Test fun matchIgnoresArticlesAndReportsMisses() {
        val o = VocabImport.match(listOf("Hund", "Katze", "Vogel"), listOf(card("h", "der Hund"), card("k", "Katze")))
        assertEquals(listOf("h", "k"), o.matched.map { it.id })
        assertEquals(listOf("Vogel"), o.unmatched)
    }

    @Test fun adoptEntersOnlyNewCardsDueToday() {
        val a = VocabImport.adopt(listOf(card("h", "der Hund"), card("k", "Katze")), mapOf("k" to CardState(3, 50L)), today = 7L)
        assertEquals(mapOf("h" to CardState(0, 7L)), a)
    }
}
