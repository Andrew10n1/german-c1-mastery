package com.example

import com.example.domain.engine.EvpmCalibrationEngine
import com.example.domain.engine.EvpmCalibrationV2
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

/**
 * 2 Dec 2026, Instinct, lane G (calibration).
 *
 * Pins the EVPM (expected value per minute) calibration loop:
 * `EvpmCalibrationEngine` (prediction-outcome pairing + shrunk multipliers)
 * and `EvpmCalibrationV2` (recency-weighted, CI-gated multipliers). Neither
 * had direct unit tests. Invariants:
 *
 *  - pairing is one-outcome-per-prediction, nearest later outcome of the
 *    beat's task type inside the 48h window, each outcome used once, a score
 *    of 0 is legitimate (D-09/D-10 regression pins)
 *  - a beat type needs MIN_PAIRED_SAMPLES pairs before any multiplier is
 *    produced; multipliers are shrunk toward 1 and clamped to
 *    [MIN_MULTIPLIER, MAX_MULTIPLIER]
 *  - V2 suppresses a beat type back to multiplier 1 when the CI around the
 *    weighted mean ratio includes 1 and there is not enough data; consistent
 *    above-anchor evidence produces a multiplier above 1
 *  - V2 reports the base engine's paired sample count
 *
 * Pure JVM, no Robolectric; CI is the compile/test proof.
 */
class EvpmCalibrationTest {

    private val now = 1_800_000_000_000L
    private val hour = 3_600_000L

    private fun prediction(beatType: String = "ADAPTIVE_PROBE_BURST", at: Long) =
        EvpmCalibrationEngine.Prediction(beatType = beatType, predictedEvPerMinute = 10f, predictedAt = at)

    private fun outcome(taskType: String = "QUIZ", score: Int, at: Long) =
        EvpmCalibrationEngine.ScoredOutcome(taskType = taskType, scorePercent = score, createdAt = at)

    @Test
    fun pairingIsOneOutcomePerPredictionNearestLaterSameTaskType() {
        val earlier = prediction(at = now - 10 * hour)
        val later = prediction(at = now - 9 * hour)
        val outcomes = listOf(outcome(score = 80, at = now - 8 * hour))
        val pairs = EvpmCalibrationEngine.pairPredictionsWithOutcomes(
            listOf(later, earlier), // unsorted input must still process in time order
            outcomes
        )
        assertEquals("one outcome can only realize one prediction", 1, pairs.size)
        assertEquals("the earlier prediction pairs first", earlier, pairs[0].first)
    }

    @Test
    fun pairingRejectsWrongTaskTypeOldOutcomesAndOutOfWindow() {
        val p = prediction(at = now - 10 * hour)
        val wrongType = EvpmCalibrationEngine.pairPredictionsWithOutcomes(
            listOf(p), listOf(outcome(taskType = "WRITING", score = 80, at = now - 9 * hour))
        )
        val tooEarly = EvpmCalibrationEngine.pairPredictionsWithOutcomes(
            listOf(p), listOf(outcome(score = 80, at = now - 11 * hour))
        )
        val outOfWindow = EvpmCalibrationEngine.pairPredictionsWithOutcomes(
            listOf(p), listOf(outcome(score = 80, at = now - 10 * hour + EvpmCalibrationEngine.OUTCOME_WINDOW_MS + 1))
        )
        assertTrue(wrongType.isEmpty())
        assertTrue(tooEarly.isEmpty())
        assertTrue(outOfWindow.isEmpty())
    }

    @Test
    fun zeroScoreIsALegitimateOutcome() {
        val pairs = EvpmCalibrationEngine.pairPredictionsWithOutcomes(
            listOf(prediction(at = now - 10 * hour)),
            listOf(outcome(score = 0, at = now - 9 * hour))
        )
        assertEquals(1, pairs.size)
        assertEquals(0, pairs[0].second.scorePercent)
    }

    @Test
    fun beatTypesBelowMinPairedSamplesGetNoMultiplier() {
        val predictions = (0 until EvpmCalibrationEngine.MIN_PAIRED_SAMPLES - 1).map {
            prediction(at = now - (20 - it) * hour)
        }
        val outcomes = predictions.map { outcome(score = 100, at = it.predictedAt + hour) }
        val calibration = EvpmCalibrationEngine.calibrate(predictions, outcomes)
        assertTrue(calibration.multipliersByBeatType.isEmpty())
        assertEquals(EvpmCalibrationEngine.MIN_PAIRED_SAMPLES - 1, calibration.pairedSampleCount)
    }

    @Test
    fun multipliersStayInsideDocumentedClamp() {
        val perfect = (0 until 10).map { prediction(at = now - (30 - it) * hour) }
        val perfectOutcomes = perfect.map { outcome(score = 100, at = it.predictedAt + hour) }
        val high = EvpmCalibrationEngine.calibrate(perfect, perfectOutcomes)
        val highMultiplier = high.multipliersByBeatType.getValue("ADAPTIVE_PROBE_BURST")
        assertTrue(highMultiplier > 1f)
        assertTrue(highMultiplier <= EvpmCalibrationEngine.MAX_MULTIPLIER)

        val zeroOutcomes = perfect.map { outcome(score = 0, at = it.predictedAt + hour) }
        val low = EvpmCalibrationEngine.calibrate(perfect, zeroOutcomes)
        assertEquals(EvpmCalibrationEngine.MIN_MULTIPLIER,
            low.multipliersByBeatType.getValue("ADAPTIVE_PROBE_BURST"), 1e-6f)
    }

    @Test
    fun v2SuppressesNoisyEvidenceBackToOne() {
        // Three pairs (enough to enter V2) with wildly scattered scores: the
        // CI around the weighted mean includes 1 and there are too few
        // effective samples, so the multiplier must stay 1 and the beat type
        // is reported as suppressed.
        val predictions = (0 until 3).map { prediction(at = now - (20 - it * 2) * hour) }
        val scores = listOf(30, 70, 100)
        val outcomes = predictions.mapIndexed { i, p -> outcome(score = scores[i], at = p.predictedAt + hour) }
        val result = EvpmCalibrationV2.calibrate(predictions, outcomes, learnerAnchor = 72f, nowMs = now)
        assertEquals(1f, result.multipliersByBeatType.getValue("ADAPTIVE_PROBE_BURST"), 0f)
        assertTrue(result.suppressedBeatTypes.contains("ADAPTIVE_PROBE_BURST"))
        assertEquals(3, result.pairedSampleCount)
    }

    @Test
    fun v2RaisesMultiplierOnConsistentAboveAnchorEvidence() {
        val predictions = (0 until 6).map { prediction(at = now - (30 - it * 2) * hour) }
        val outcomes = predictions.map { outcome(score = 95, at = it.predictedAt + hour) }
        val result = EvpmCalibrationV2.calibrate(predictions, outcomes, learnerAnchor = 72f, nowMs = now)
        val multiplier = result.multipliersByBeatType.getValue("ADAPTIVE_PROBE_BURST")
        assertTrue("consistent above-anchor scores should raise the multiplier ($multiplier)",
            multiplier > 1f)
        assertTrue(multiplier <= EvpmCalibrationEngine.MAX_MULTIPLIER)
        assertTrue(result.suppressedBeatTypes.isEmpty())
        assertEquals(6, result.pairedSampleCount)
    }

    @Test
    fun v2WithoutPairsPassesEmptyBaseThrough() {
        val result = EvpmCalibrationV2.calibrate(
            predictions = listOf(prediction(at = now - 10 * hour)),
            outcomes = emptyList(),
            learnerAnchor = 72f,
            nowMs = now
        )
        assertTrue(result.multipliersByBeatType.isEmpty())
        assertEquals(0, result.pairedSampleCount)
        assertTrue(result.suppressedBeatTypes.isEmpty())
    }
}
