package com.example

import com.example.domain.errorjournal.DrillSourceSentence
import com.example.domain.errorjournal.ErrorJournalEngine
import com.example.domain.errorjournal.FehlerDrill
import com.example.domain.errorjournal.FehlerDrillKind
import com.example.domain.errorjournal.FehlerDrillVerdict
import com.example.domain.errorjournal.MASTERY_CONTEXTS
import com.example.domain.errorjournal.MistakeCategory
import com.example.domain.errorjournal.MistakeCorrection
import com.example.domain.errorjournal.MistakeKind
import com.example.domain.errorjournal.MistakeObservation
import com.example.domain.errorjournal.MistakeRecord
import com.example.domain.errorjournal.MistakeSkill
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

/** Writing corrections feeding drills (12 Dec 2026): record format, production-only mastery over distinct contexts. */
class FehlerDrillTest {
    private val day = 86_400L
    private val t0 = 1_765_000_000L

    private val correction = MistakeCorrection(
        sentence = "Wegen dem Regen haben wir das Training abgesagt.",
        correctSentence = "Wegen des Regens haben wir das Training abgesagt.",
        naturalSentence = "Wegen des Regens ist das Training ausgefallen.",
        whyDe = "„wegen“ steht in geschriebenem Standarddeutsch mit dem Genitiv.",
        kind = MistakeKind.ERROR,
        aiMade = true,
    )

    private fun journal(): List<MistakeRecord> = ErrorJournalEngine.record(
        emptyList(),
        MistakeObservation(
            MistakeCategory.CASE_ENDING, MistakeSkill.WRITING, "Wegen dem Regen", "Wegen des Regens",
            correction.sentence, t0, correction,
        ),
    )

    private val sources = listOf(
        DrillSourceSentence("Wegen des Regens wurde das Spiel in Stuttgart um eine Stunde verschoben.", "Wikinews"),
        DrillSourceSentence("Zu kurz.", "x"),
    )

    @Test
    fun ownMistakeKeepsTheFullRecordFormat() {
        val r = journal().single()
        assertTrue(r.requiresProduction)
        assertEquals(correction, r.correction)
        assertEquals("Wegen des Regens", r.correctForm)
    }

    @Test
    fun recognitionPickDoesNotCountForOwnProductionMistakes() {
        val r = journal()
        val after = ErrorJournalEngine.markCorrect(r, r.single().key)
        assertEquals(0, after.single().consecutiveCorrect)
        assertFalse(after.single().mastered)
    }

    @Test
    fun contextsComeInOrderOwnThenRealThenNew() {
        var j = journal()
        val key = j.single().key
        val first = FehlerDrill.round(j, sources, t0).single()
        assertEquals(FehlerDrillKind.OWN_SENTENCE, first.kind)
        assertEquals(FehlerDrillVerdict.CORRECT, FehlerDrill.check(first, "wegen des Regens haben wir das Training abgesagt"))
        assertEquals(FehlerDrillVerdict.CORRECT, FehlerDrill.check(first, correction.naturalSentence))
        assertEquals(FehlerDrillVerdict.SAME_MISTAKE, FehlerDrill.check(first, correction.sentence))
        j = ErrorJournalEngine.markProduced(j, key, first.contextId, t0)

        // Not due again the same day: the next context is a different day.
        assertTrue(FehlerDrill.round(j, sources, t0 + 3600).isEmpty())
        val second = FehlerDrill.round(j, sources, t0 + day).single()
        assertEquals(FehlerDrillKind.REAL_SENTENCE, second.kind)
        assertTrue(second.promptDe.startsWith(FehlerDrill.GAP))
        assertEquals("Wikinews", second.sourceLabel)
        assertEquals(FehlerDrillVerdict.CORRECT, FehlerDrill.check(second, "wegen des regens"))
        assertEquals(FehlerDrillVerdict.SAME_MISTAKE, FehlerDrill.check(second, "Wegen dem Regen"))
        j = ErrorJournalEngine.markProduced(j, key, second.contextId, t0 + day)
        assertFalse(j.single().mastered)

        val third = FehlerDrill.round(j, sources, t0 + 4 * day).single()
        assertEquals(FehlerDrillKind.NEW_SENTENCE, third.kind)
        assertEquals(FehlerDrillVerdict.NOT_YET, FehlerDrill.check(third, "Wegen des Regens."))
        assertEquals(FehlerDrillVerdict.NOT_YET, FehlerDrill.check(third, correction.correctSentence))
        val mine = "Wegen des Regens bleiben die Jungs heute in der Halle."
        assertEquals(FehlerDrillVerdict.CORRECT, FehlerDrill.check(third, mine))
        j = ErrorJournalEngine.markProduced(j, key, FehlerDrill.contextIdFor(third, mine), t0 + 4 * day)
        assertEquals(MASTERY_CONTEXTS, j.single().masteryContexts.size)
        assertTrue(j.single().mastered)
    }

    @Test
    fun sameContextNeverCountsTwice() {
        var j = journal()
        val key = j.single().key
        repeat(5) { j = ErrorJournalEngine.markProduced(j, key, "own:x", t0 + it * day) }
        assertEquals(1, j.single().masteryContexts.size)
        assertFalse(j.single().mastered)
    }

    @Test
    fun aMissOrARepeatSlipStartsTheContextsOver() {
        var j = journal()
        val key = j.single().key
        j = ErrorJournalEngine.markProduced(j, key, "own:x", t0)
        j = ErrorJournalEngine.markProduced(j, key, "real:y", t0 + day)
        j = ErrorJournalEngine.markMissed(j, key, t0 + 2 * day)
        assertTrue(j.single().masteryContexts.isEmpty())
        j = ErrorJournalEngine.markProduced(j, key, "own:x", t0 + 3 * day)
        j = ErrorJournalEngine.record(j, MistakeObservation(MistakeCategory.CASE_ENDING, MistakeSkill.WRITING, "Wegen dem Regen", "Wegen des Regens", "", t0 + 4 * day))
        assertEquals(2, j.single().occurrences)
        assertTrue(j.single().masteryContexts.isEmpty())
        assertNotNull("an observation without correction keeps the old one", j.single().correction)
    }

    @Test
    fun capitalisationSlipsAreJudgedWithCase() {
        val j = ErrorJournalEngine.record(
            emptyList(),
            MistakeObservation(
                MistakeCategory.SPELLING, MistakeSkill.WRITING, "das auto", "das Auto", "", t0,
                MistakeCorrection("Ich fahre das auto in die Halle.", "Ich fahre das Auto in die Halle."),
            ),
        )
        val own = FehlerDrill.next(j.single(), emptyList())!!
        assertEquals(FehlerDrillVerdict.CORRECT, FehlerDrill.check(own, "ich fahre das Auto in die Halle"))
        assertEquals(FehlerDrillVerdict.SAME_MISTAKE, FehlerDrill.check(own, "Ich fahre das auto in die Halle."))
    }

    @Test
    fun recordsWithoutCorrectionAreNotDrilledHere() {
        val j = ErrorJournalEngine.record(emptyList(), MistakeObservation(MistakeCategory.GRAMMAR, MistakeSkill.QUIZ, "a", "b", "", t0))
        assertTrue(FehlerDrill.round(j, sources, t0).isEmpty())
        assertNull(FehlerDrill.next(j.single(), sources))
    }

    @Test
    fun realSentencesFallBackToTheChangedWords() {
        val r = journal().single()
        val targets = FehlerDrill.realTargets(r).map { it.first }
        assertEquals(listOf("Wegen des Regens", "des Regens", "Regens"), targets)
        val only = listOf(DrillSourceSentence("Die Dauer des Regens überraschte die Meteorologen am Wochenende.", "UD German-GSD"))
        var j = ErrorJournalEngine.markProduced(journal(), r.key, FehlerDrill.next(r, only)!!.contextId, t0)
        val item = FehlerDrill.next(j.single(), only)!!
        assertEquals(FehlerDrillKind.REAL_SENTENCE, item.kind)
        assertEquals("Die Dauer _____ überraschte die Meteorologen am Wochenende.", item.promptDe)
        assertEquals(FehlerDrillVerdict.CORRECT, FehlerDrill.check(item, "des Regens"))
        assertEquals(FehlerDrillVerdict.SAME_MISTAKE, FehlerDrill.check(item, "dem Regen"))
    }

    @Test
    fun removeDropsAWrongModelCorrection() {
        val j = journal()
        assertTrue(ErrorJournalEngine.remove(j, j.single().key).isEmpty())
    }
}
