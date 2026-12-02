package com.example

import com.example.domain.engine.ThresholdReplay
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

/**
 * 2 Dec 2026, Instinct, lane G (diagnostic engine / adaptive mode policy).
 *
 * Pins `ThresholdReplay`, the harness that replays logged strategy-mode
 * evaluations against proposed thresholds so threshold changes are
 * evidence-tested rather than guessed. Invariants of the default policy:
 *
 *  - accuracy only counts once the answer window reaches minWindow
 *  - accuracy below enterRepairAcc requests repair; accuracy at or above the
 *    repair veto forbids it regardless of unresolved mistakes
 *  - without usable accuracy, mastery at or above the repair ceiling forbids
 *    repair; below it, unresolved mistakes decide
 *  - sprint requires no repair, high mastery, zero unresolved mistakes and
 *    high accuracy together
 *  - uncertaintyAware makes repair entry stricter (mastery plus half sigma
 *    against the ceiling) and sprint entry more conservative (mastery minus
 *    half sigma)
 *  - rationale parsing round-trips the controller's record format and
 *    rejects rationales with missing keys
 *  - the report counts match the per-record outcomes
 *
 * Pure JVM, no Robolectric; CI is the compile/test proof.
 */
class ThresholdReplayTest {

    private fun record(
        mastery: Float = 50f,
        sigma: Float = 0f,
        accuracy: Float? = null,
        window: Int = 0,
        mistakes: Int = 0
    ) = ThresholdReplay.EvaluationRecord(
        mastery = mastery, masterySigma = sigma, accuracy = accuracy,
        windowAnswers = window, unresolvedMistakes = mistakes
    )

    @Test
    fun accuracyOnlyCountsWithAFullWindow() {
        // Same low accuracy: full window triggers repair, short window ignores it.
        val full = ThresholdReplay.replay(listOf(record(accuracy = 0.50f, window = 15)))
        val short = ThresholdReplay.replay(listOf(record(accuracy = 0.50f, window = 14)))
        assertTrue(full.outcomes[0].requestsRepair)
        assertFalse(short.outcomes[0].requestsRepair)
    }

    @Test
    fun accuracyRepairVetoForbidsRepairRegardlessOfMistakes() {
        val outcome = ThresholdReplay.replay(
            listOf(record(accuracy = 0.80f, window = 20, mistakes = 9))
        ).outcomes[0]
        assertFalse(outcome.requestsRepair)
    }

    @Test
    fun withoutUsableAccuracyMasteryCeilingThenMistakesDecide() {
        // Accuracy between enterRepairAcc and the veto neither forces nor
        // vetoes repair; mastery at the ceiling forbids it.
        val highMastery = ThresholdReplay.replay(
            listOf(record(mastery = 72f, accuracy = 0.65f, window = 20, mistakes = 9))
        ).outcomes[0]
        assertFalse(highMastery.requestsRepair)

        val lowMasteryFewMistakes = ThresholdReplay.replay(
            listOf(record(mastery = 50f, accuracy = 0.65f, window = 20, mistakes = 2))
        ).outcomes[0]
        assertFalse(lowMasteryFewMistakes.requestsRepair)

        val lowMasteryManyMistakes = ThresholdReplay.replay(
            listOf(record(mastery = 50f, accuracy = 0.65f, window = 20, mistakes = 3))
        ).outcomes[0]
        assertTrue(lowMasteryManyMistakes.requestsRepair)
    }

    @Test
    fun sprintNeedsHighMasteryZeroMistakesAndHighAccuracyTogether() {
        val base = record(mastery = 80f, accuracy = 0.90f, window = 20, mistakes = 0)
        assertTrue(ThresholdReplay.replay(listOf(base)).outcomes[0].requestsSprint)
        // One unresolved mistake blocks sprint.
        assertFalse(ThresholdReplay.replay(listOf(base.copy(unresolvedMistakes = 1))).outcomes[0].requestsSprint)
        // So does accuracy below the sprint bar.
        assertFalse(ThresholdReplay.replay(listOf(base.copy(accuracy = 0.81f))).outcomes[0].requestsSprint)
        // So does mastery below the sprint bar.
        assertFalse(ThresholdReplay.replay(listOf(base.copy(mastery = 73f))).outcomes[0].requestsSprint)
    }

    @Test
    fun uncertaintyAwareTightensBothDirections() {
        val thresholds = ThresholdReplay.Thresholds(uncertaintyAware = true)
        // Mastery 70, sigma 10: plain replay falls under the 72 ceiling and
        // repairs on mistakes; uncertainty-aware adds half the sigma (75) and
        // clears the ceiling, so no repair.
        val plain = ThresholdReplay.replay(listOf(record(mastery = 70f, sigma = 10f, mistakes = 5)))
        val aware = ThresholdReplay.replay(listOf(record(mastery = 70f, sigma = 10f, mistakes = 5)), thresholds)
        assertTrue(plain.outcomes[0].requestsRepair)
        assertFalse(aware.outcomes[0].requestsRepair)

        // Sprint side: mastery 76, sigma 10 -> 71 under the bar when aware.
        val sprintBase = record(mastery = 76f, sigma = 10f, accuracy = 0.90f, window = 20, mistakes = 0)
        assertTrue(ThresholdReplay.replay(listOf(sprintBase)).outcomes[0].requestsSprint)
        assertFalse(ThresholdReplay.replay(listOf(sprintBase), thresholds).outcomes[0].requestsSprint)
    }

    @Test
    fun rationaleParsingRoundTripsAndRejectsMissingKeys() {
        val parsed = ThresholdReplay.EvaluationRecord.fromRationale(
            "mastery=55.5 masterySigma=8.5 accuracy=0.66 windowAnswers=20 unresolvedMistakes=4"
        )
        assertEquals(55.5f, parsed!!.mastery, 1e-4f)
        assertEquals(8.5f, parsed.masterySigma, 1e-4f)
        assertEquals(0.66f, parsed.accuracy!!, 1e-4f)
        assertEquals(20, parsed.windowAnswers)
        assertEquals(4, parsed.unresolvedMistakes)

        assertNull(ThresholdReplay.EvaluationRecord.fromRationale("accuracy=0.66 windowAnswers=20 unresolvedMistakes=4"))
        assertNull(ThresholdReplay.EvaluationRecord.fromRationale("mastery=55.5 accuracy=0.66"))
        assertNull(ThresholdReplay.EvaluationRecord.fromRationale(""))
    }

    @Test
    fun reportCountsMatchPerRecordOutcomes() {
        val records = listOf(
            record(accuracy = 0.50f, window = 20),                                  // repair
            record(mastery = 80f, accuracy = 0.90f, window = 20, mistakes = 0),     // sprint
            record(mastery = 50f, accuracy = 0.65f, window = 20, mistakes = 0)      // neither
        )
        val report = ThresholdReplay.replay(records)
        assertEquals(3, report.outcomes.size)
        assertEquals(1, report.repairRequests)
        assertEquals(1, report.sprintRequests)
    }
}
