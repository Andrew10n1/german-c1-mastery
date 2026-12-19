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
    // Real tokenizer accepts letters, not artificial numeric suffixes.
    private fun word(rank: Int): String = "wort" + (0..3).joinToString("") { index ->
        ('a' + ((rank shr (index * 4)) and 15)).toString()
    }
    private val ranker = VocabularyFrequencyRanker((1..10_000).associate { word(it) to it })

    private fun card(id: String, expr: String, mine: Boolean = false) =
        Flashcard(id, expr, "m", "s", null, null, mine = mine)

    /** Ten library cards per frequency band, each on its own rank. */
    private fun deckAcrossBands(): List<Flashcard> =
        VocabPlacement.BANDS.flatMapIndexed { band, range ->
            (1..14).map { k -> val rank = range.first + k * 10; card("b${band}_$k", word(rank)) }
        }

    private fun band(c: Flashcard): Int = VocabPlacement.bandOf(ranker.rankOfExpression(c.expression))!!

    private fun runAssessment(report: (Int) -> Boolean): Pair<List<Int>, List<VocabPlacement.BandResult>> {
        val assessment = VocabPlacement.prepare(deckAcrossBands(), ranker)
        val path = mutableListOf<Int>()
        val answers = mutableMapOf<String, Boolean>()
        while (true) {
            val question = assessment.next(answers, path.lastOrNull()) ?: break
            assertTrue(question.card.id !in answers)
            answers[question.card.id] = report(path.count { it == question.band })
            path.add(question.band)
        }
        return path to assessment.results(answers)
    }

    @Test fun confidentBandsStopEarlyAndPreviousAnswersChangeNextBand() {
        val (yes, strong) = runAssessment { true }
        val (no, weak) = runAssessment { false }
        assertEquals(20, yes.size)
        assertEquals(20, no.size)
        assertEquals(listOf(2, 2, 2, 2, 3), yes.take(5))
        assertEquals(listOf(2, 2, 2, 2, 1), no.take(5))
        assertTrue(strong.all { it.signal == VocabPlacement.Signal.MoreKnown && it.known == 4 })
        assertTrue(weak.all { it.signal == VocabPlacement.Signal.MoreUnknown && it.known == 0 })
    }

    @Test fun mixedAnswersSpendMoreQuestionsAndStayUnclearWithinBudget() {
        val (mixed, results) = runAssessment { it % 2 == 0 }
        assertEquals(VocabPlacement.MAX_QUESTIONS, mixed.size)
        assertTrue(results.all { it.signal == VocabPlacement.Signal.Unclear && it.answered > VocabPlacement.MIN_PER_BAND })
    }

    @Test fun thinAndEmptyBandsRemainNoDataAndFourOfSixIsNotWholeBandMastery() {
        val fullDeck = deckAcrossBands()
        val thinDeck = fullDeck.filter { band(it) == 0 }.take(3) + fullDeck.filter { band(it) == 1 }
        val assessment = VocabPlacement.prepare(thinDeck, ranker)
        assertEquals(1, assessment.next(emptyMap(), null)?.band)
        val answers = assessment.bands[1].take(6).mapIndexed { i, card -> card.id to (i < 4) }.toMap()
        val result = assessment.results(answers)
        assertEquals(VocabPlacement.BandResult(501..1500, 6, 4, VocabPlacement.Signal.Unclear), result[1])
        assertEquals(VocabPlacement.Signal.NoData, result[0].signal)
        assertEquals(VocabPlacement.Signal.NoData, result[2].signal)
    }

    @Test fun parseSplitsTrimsAndDedupes() {
        assertEquals(listOf("Hund", "katze"), VocabImport.parse(" Hund\n katze ,Hund; \n"))
    }

    @Test fun matchIgnoresArticlesAndReportsMisses() {
        val o = VocabImport.match(listOf("Hund", "Katze", "Vogel"), listOf(card("h", "der Hund"), card("k", "Katze")))
        assertEquals(listOf("h", "k"), o.matched.map { it.id })
        assertEquals(listOf("Vogel"), o.unmatched)
    }

    @Test fun ambiguousNounsAreNotSelectedAndExplicitArticlesDisambiguate() {
        val deck = listOf(card("volume", "der Band"), card("ribbon", "das Band"), card("move", "umziehen"),
            card("dress", "sich umziehen"), card("morning", "der Morgen"), card("tomorrow", "morgen"))
        val result = VocabImport.preview("Band; Das Band; sich umziehen; Morgen; morgen; die Band", deck)
        assertEquals(listOf("ribbon", "dress", "morning", "tomorrow"), result.matched.map { it.id })
        assertEquals("Band", result.ambiguous.single().phrase)
        assertEquals(setOf("volume", "ribbon"), result.ambiguous.single().cards.map { it.id }.toSet())
        assertEquals(listOf("die Band"), result.unmatched)
    }

    @Test fun anOverlongPasteEntryIsReportedRatherThanSilentlyDropped() {
        val tooLong = "Wort".repeat(11)
        val result = VocabImport.preview("Hund\n$tooLong", listOf(card("dog", "der Hund")))
        assertEquals(listOf("dog"), result.matched.map { it.id })
        assertEquals(listOf(tooLong), result.overlong)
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
