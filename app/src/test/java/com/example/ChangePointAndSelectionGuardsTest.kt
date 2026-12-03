package com.example

import com.example.domain.engine.ChangePointDetector
import com.example.domain.engine.FisherItemSelector
import com.example.domain.engine.GapWeightLearner
import com.example.domain.engine.PsychometricMathEngine
import com.example.domain.model.C1SkillDomain
import com.example.domain.model.SkillEvidenceSnapshot
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

/**
 * 2 Dec 2026, Instinct, lane G (diagnostic engine / adaptive selection).
 *
 * Pins three small policy objects in PrecisionCalibration.kt that had no
 * direct unit tests:
 *
 *  - `ChangePointDetector` (CUSUM on the answer stream): a sustained run of
 *    wrong answers raises a drop alarm only after MIN_ANSWERS; a clean run
 *    never reports a recovery (D-33 regression - recovery only counts after
 *    an actual drop); a drop followed by a sustained recovery reports it;
 *    the cumulative sum never goes negative
 *  - `FisherItemSelector`: no probe while sigma is at or below TARGET_SIGMA,
 *    the highest-information candidate wins (the item whose difficulty sits
 *    at the learner's current theta), empty pool yields no selection, ties
 *    prefer the earlier candidate
 *  - `GapWeightLearner`: no usable evidence or only tiny gaps keeps the
 *    default weight; closing gaps raise it, non-closing gaps pull it down to
 *    the floor (D-34 - non-positive gains count as evidence)
 *
 * Pure JVM, no Robolectric; CI is the compile/test proof.
 */
class ChangePointAndSelectionGuardsTest {

    // --- ChangePointDetector ---

    @Test
    fun sustainedWrongRunRaisesDropAlarm() {
        val detection = ChangePointDetector.evaluate((1..12).map { false })
        assertTrue(detection.dropDetected)
        assertFalse("no recovery while the drop is still active", detection.recoveryDetected)
    }

    @Test
    fun cleanRunReportsNeitherDropNorRecovery() {
        // Alternating mostly-correct run around the 0.72 target: the
        // cumulative sum stays at 0 and D-33 forbids a phantom recovery.
        val detection = ChangePointDetector.evaluate((1..20).map { it % 4 != 0 })
        assertFalse(detection.dropDetected)
        assertFalse(detection.recoveryDetected)
    }

    @Test
    fun dropFollowedBySustainedCorrectRunReportsRecovery() {
        val answers = (1..12).map { false } + (1..12).map { true }
        val detection = ChangePointDetector.evaluate(answers)
        assertFalse("drop is over by the end", detection.dropDetected)
        assertTrue("recovery after a real drop must be reported", detection.recoveryDetected)
    }

    @Test
    fun cumulativeSumNeverGoesNegative() {
        var state = ChangePointDetector.State()
        repeat(30) {
            state = ChangePointDetector.update(state, isCorrect = true)
            assertTrue(state.cumulative >= 0f)
        }
    }

    // --- FisherItemSelector ---

    private fun candidate(tier: Int) = FisherItemSelector.Candidate(id = "tier$tier", difficulty = tier)

    @Test
    fun noProbeWhileSigmaIsPreciseEnoughAndNoSelectionFromEmptyPool() {
        assertNull(FisherItemSelector.select((1..4).map { candidate(it) }, mastery = 50f, sigma = FisherItemSelector.TARGET_SIGMA))
        assertNull(FisherItemSelector.select(emptyList(), mastery = 50f, sigma = 20f))
    }

    @Test
    fun highestInformationCandidateMatchesLearnerTheta() {
        val savedBetas = PsychometricMathEngine.tierBetaOffsets
        val savedDiscriminations = PsychometricMathEngine.tierDiscriminations
        try {
            // Deterministic defaults: Fisher information peaks at the item
            // whose difficulty sits at the learner's theta (mastery 50 -> 0,
            // closest to the tier-2 beta).
            PsychometricMathEngine.tierBetaOffsets = FloatArray(4)
            PsychometricMathEngine.tierDiscriminations = FloatArray(0)
            val selected = FisherItemSelector.select((1..4).map { candidate(it) }, mastery = 50f, sigma = 20f)
            assertEquals("tier2", selected?.candidate?.id)
        } finally {
            PsychometricMathEngine.tierBetaOffsets = savedBetas
            PsychometricMathEngine.tierDiscriminations = savedDiscriminations
        }
    }

    @Test
    fun tiesPreferTheEarlierCandidate() {
        val savedBetas = PsychometricMathEngine.tierBetaOffsets
        val savedDiscriminations = PsychometricMathEngine.tierDiscriminations
        try {
            PsychometricMathEngine.tierBetaOffsets = FloatArray(4)
            PsychometricMathEngine.tierDiscriminations = FloatArray(0)
            val twins = listOf(
                FisherItemSelector.Candidate(id = "first", difficulty = 2),
                FisherItemSelector.Candidate(id = "second", difficulty = 2)
            )
            assertEquals("first", FisherItemSelector.select(twins, mastery = 50f, sigma = 20f)?.candidate?.id)
        } finally {
            PsychometricMathEngine.tierBetaOffsets = savedBetas
            PsychometricMathEngine.tierDiscriminations = savedDiscriminations
        }
    }

    // --- GapWeightLearner ---

    private fun snapshot(averageScore: Int?, changePoints: Int?) = SkillEvidenceSnapshot(
        skill = C1SkillDomain.GRAMMAR,
        assessmentCount = 5,
        averageScorePercent = averageScore,
        latestScorePercent = averageScore,
        recentChangePoints = changePoints,
        meanConfidence = null,
        lastObservedAt = null,
        primaryPillar = null,
        weakestDimension = null,
        weakestDimensionScorePercent = null
    )

    @Test
    fun noUsableEvidenceKeepsTheDefaultGapWeight() {
        assertEquals(GapWeightLearner.DEFAULT_GAP_WEIGHT, GapWeightLearner.learn(emptyList()), 0f)
        // Gap below the 10-point minimum (target score 72) is not evidence.
        assertEquals(
            GapWeightLearner.DEFAULT_GAP_WEIGHT,
            GapWeightLearner.learn(listOf(snapshot(averageScore = 65, changePoints = 9))), 0f
        )
        // Missing gain or missing average is not evidence either.
        assertEquals(
            GapWeightLearner.DEFAULT_GAP_WEIGHT,
            GapWeightLearner.learn(listOf(snapshot(averageScore = 40, changePoints = null))), 0f
        )
    }

    @Test
    fun closingGapsRaiseWeightStalledGapsDropItToTheFloor() {
        // Gap 22 (score 50 vs target 72), gaining 4 points: ratio ~0.18,
        // shrunk toward the default with 20 data points -> above the default.
        val closing = GapWeightLearner.learn((1..20).map { snapshot(averageScore = 50, changePoints = 4) })
        assertTrue("closing gaps should raise the weight above the default",
            closing > GapWeightLearner.DEFAULT_GAP_WEIGHT)
        assertTrue(closing <= 0.30f)

        // Same gap, sliding backwards: non-positive gains pull the weight to
        // the documented 0.05 floor (D-34).
        val stalled = GapWeightLearner.learn((1..20).map { snapshot(averageScore = 50, changePoints = -11) })
        assertEquals(0.05f, stalled, 1e-6f)
    }
}
