package com.example.ui.screens

import com.example.domain.vocabulary.CardGrade
import com.example.domain.vocabulary.CardState
import com.example.domain.vocabulary.FlashcardEngine
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

/** Vokabelkarten session rules (7 Dec 2026): grade buttons, interval hints, retention, summary text. */
class FlashcardSessionLogicTest {
    private val today = 20_000L

    @Test fun confirmedDatesDistinguishSameDayAndLocalMidnight() {
        val zone = java.util.TimeZone.getTimeZone("Europe/Berlin")
        val now = java.time.Instant.parse("2026-12-10T22:45:00Z").toEpochMilli()
        val laterSameDay = java.time.Instant.parse("2026-12-10T22:55:00Z").toEpochMilli()
        val afterMidnight = java.time.Instant.parse("2026-12-10T23:05:00Z").toEpochMilli()
        assertEquals("heute noch einmal", FlashcardSessionLogic.confirmedDueLabelDe(laterSameDay, now, zone))
        assertEquals("morgen", FlashcardSessionLogic.confirmedDueLabelDe(afterMidnight, now, zone))
    }

    @Test fun fourSelfGradesMapToSchedulerOutcomesInOrder() {
        assertEquals(listOf("Nochmal", "Schwer", "Gut", "Leicht"), SelfGrade.entries.map { it.labelDe })
        assertEquals(listOf(CardGrade.MISSED, CardGrade.ALMOST, CardGrade.KNEW, CardGrade.EASY), SelfGrade.entries.map { it.grade })
    }

    @Test fun leichtSchedulesFurtherOutThanGut() {
        // New card: Gut = box 1 (morgen), Leicht = box 2 (in 2 Tagen).
        assertEquals("morgen", FlashcardSessionLogic.hintFor(CardGrade.KNEW, null, today))
        assertEquals("in 2 Tagen", FlashcardSessionLogic.hintFor(CardGrade.EASY, null, today))
        // Box 2: Gut = box 3 (4 days), Leicht = box 4 (8 days).
        val box2 = CardState(2, today)
        assertEquals("in 4 Tagen", FlashcardSessionLogic.hintFor(CardGrade.KNEW, box2, today))
        assertEquals("in 8 Tagen", FlashcardSessionLogic.hintFor(CardGrade.EASY, box2, today))
    }

    @Test fun gradeTagsKeepTheExistingOnesForAgainAndKnew() {
        assertEquals("flashcards_again", SelfGrade.AGAIN.tag)
        assertEquals("flashcards_knew", SelfGrade.GOOD.tag)
        assertEquals("flashcards_hard", SelfGrade.HARD.tag)
        assertEquals("flashcards_easy", SelfGrade.EASY.tag)
    }

    @Test fun everyGradeHasADistinctSchedulerOutcome() {
        assertEquals(SelfGrade.entries.size, SelfGrade.entries.map { it.grade }.toSet().size)
    }

    @Test fun intervalLabelsArePluralCorrect() {
        assertEquals("heute noch einmal", FlashcardSessionLogic.intervalLabelDe(0))
        assertEquals("morgen", FlashcardSessionLogic.intervalLabelDe(1))
        assertEquals("in 2 Tagen", FlashcardSessionLogic.intervalLabelDe(2))
        assertEquals("in 16 Tagen", FlashcardSessionLogic.intervalLabelDe(16))
    }

    @Test fun hintsFollowTheSchedulerForANewCard() {
        assertEquals("heute noch einmal", FlashcardSessionLogic.hintFor(CardGrade.MISSED, null, today))
        assertEquals("morgen", FlashcardSessionLogic.hintFor(CardGrade.ALMOST, null, today))
        assertEquals("morgen", FlashcardSessionLogic.hintFor(CardGrade.KNEW, null, today))
    }

    @Test fun hintsFollowTheSchedulerForALearnedCard() {
        val box2 = CardState(2, today)
        assertEquals("in 4 Tagen", FlashcardSessionLogic.hintFor(CardGrade.KNEW, box2, today)) // box 3 = 4 days
        assertEquals("morgen", FlashcardSessionLogic.hintFor(CardGrade.ALMOST, box2, today))
        assertEquals("heute noch einmal", FlashcardSessionLogic.hintFor(CardGrade.MISSED, box2, today))
    }

    @Test fun hintsAgreeWithNextStateForEveryGradeAndBox() {
        for (box in 0..FlashcardEngine.intervals.lastIndex) for (g in CardGrade.entries) {
            val next = FlashcardEngine.nextState(CardState(box, today), g, today)
            assertEquals(FlashcardSessionLogic.intervalLabelDe(next.dueDay - today), FlashcardSessionLogic.hintFor(g, CardState(box, today), today))
        }
    }

    @Test fun aMissOnlyPromisesAnInRoundRepeatWhenOneWasActuallyQueued() {
        assertEquals("Kommt in dieser Runde nochmal", FlashcardSessionLogic.resultHeadlineDe(CardGrade.MISSED, true, true))
        assertEquals("Noch nicht gemerkt", FlashcardSessionLogic.resultHeadlineDe(CardGrade.MISSED, true, false))
        assertEquals("Gut gemerkt", FlashcardSessionLogic.resultHeadlineDe(CardGrade.KNEW, true, false))
    }

    @Test fun gradeDescriptionNamesTheNextReview() {
        assertEquals("Gut. Nächste Wiederholung: morgen", FlashcardSessionLogic.gradeDescriptionDe(SelfGrade.GOOD, "morgen"))
    }

    @Test fun retentionCountsFirstAttemptsThatWereNotMisses() {
        assertEquals(0, FlashcardSessionLogic.retentionPercent(emptyList()))
        assertEquals(75, FlashcardSessionLogic.retentionPercent(listOf(CardGrade.KNEW, CardGrade.ALMOST, CardGrade.KNEW, CardGrade.MISSED)))
        assertEquals(100, FlashcardSessionLogic.retentionPercent(listOf(CardGrade.KNEW)))
        assertEquals(0, FlashcardSessionLogic.retentionPercent(listOf(CardGrade.MISSED, CardGrade.MISSED)))
    }

    @Test fun retainedMeansNotMissed() {
        assertTrue(FlashcardSessionLogic.isRetained(CardGrade.ALMOST))
        assertFalse(FlashcardSessionLogic.isRetained(CardGrade.MISSED))
    }

    @Test fun elapsedTimeIsReadable() {
        assertEquals("0 Sek.", FlashcardSessionLogic.formatElapsedDe(-5))
        assertEquals("45 Sek.", FlashcardSessionLogic.formatElapsedDe(45_900))
        assertEquals("4 Min.", FlashcardSessionLogic.formatElapsedDe(240_000))
        assertEquals("4 Min. 12 Sek.", FlashcardSessionLogic.formatElapsedDe(252_000))
    }

    @Test fun cardLabelAndHeadlineArePluralCorrect() {
        assertEquals("Karte", FlashcardSessionLogic.cardsLabelDe(1))
        assertEquals("Karten", FlashcardSessionLogic.cardsLabelDe(0))
        assertEquals("Karten", FlashcardSessionLogic.cardsLabelDe(12))
        assertEquals("Keine Karten für diese Runde", FlashcardSessionLogic.headlineDe(true, 0))
        assertEquals("1 neue Karte bearbeitet", FlashcardSessionLogic.headlineDe(false, 1))
        assertEquals("4 neue Karten bearbeitet", FlashcardSessionLogic.headlineDe(false, 4))
        assertEquals("Sitzung geschafft", FlashcardSessionLogic.headlineDe(false, 0))
    }

    @Test fun quitAsksOnlyWhenThereIsProgress() {
        assertFalse(FlashcardSessionLogic.shouldConfirmQuit(0))
        assertTrue(FlashcardSessionLogic.shouldConfirmQuit(1))
    }

    @Test fun summaryDescriptionReadsAllThreeNumbers() {
        assertEquals("1 Karte, 100 Prozent im ersten Versuch ohne Nochmal, 30 Sek.", FlashcardSessionLogic.summaryDescriptionDe(1, 100, 30_000))
        assertEquals("12 Karten, 75 Prozent im ersten Versuch ohne Nochmal, 4 Min. 12 Sek.", FlashcardSessionLogic.summaryDescriptionDe(12, 75, 252_000))
    }
}
