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

    @Test fun resultReportsOnlyActualSampleAndTreatsThinBandsAsNoData() {
        val sampled = VocabPlacement.sample(deckAcrossBands(), ranker)
        val first = sampled.filter { band(it) == 0 }
        val second = sampled.filter { band(it) == 1 }.take(3)
        val answers = (first + second).associate { it.id to (it in first.take(4)) }
        val result = VocabPlacement.result(answers, sampled, ranker)
        assertEquals(VocabPlacement.BandResult(1..500, 6, 4), result[0])
        assertEquals(VocabPlacement.BandResult(501..1500, 3, null), result[1])
        assertEquals(VocabPlacement.BandResult(1501..3000, 0, null), result[2])
    }

    @Test fun parseSplitsTrimsAndDedupes() {
        assertEquals(listOf("Hund", "katze"), VocabImport.parse(" Hund\n katze ,Hund; \n"))
    }

    @Test fun matchIgnoresArticlesAndReportsMisses() {
        val o = VocabImport.match(listOf("Hund", "Katze", "Vogel"), listOf(card("h", "der Hund"), card("k", "Katze")))
        assertEquals(listOf("h", "k"), o.matched.map { it.id })
        assertEquals(listOf("Vogel"), o.unmatched)
    }

    @Test fun sharedScheduleControlsFreshAndDueBeforeExactTimestamp() {
        val due = card("due", "Hund")
        val delayed = card("delayed", "Katze")
        val fresh = card("fresh", "Vogel")
        val legacy = card("legacy", "Fisch")
        val deck = listOf(due, delayed, fresh, legacy)
        val local = mapOf("delayed" to CardState(2, 7L), "legacy" to CardState(1, 7L))
        val now = 7L * 86_400_000L + 1_000L
        val shared = mapOf("due" to now, "delayed" to now + 1L)
        assertEquals(2, FlashcardEngine.dueCount(deck, local, 7L, shared, now))
        assertEquals(listOf("legacy", "due", "fresh"), FlashcardEngine.buildSession(deck, local, 7L, sharedDueAt = shared, now = now).map { it.id })
        assertEquals(3, FlashcardEngine.dueCount(deck, local, 7L, shared, now + 1L))
    }
}
