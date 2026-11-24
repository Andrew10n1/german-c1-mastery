package com.example

import com.example.data.local.ControllerDecisionRecordEntity
import com.example.domain.engine.DailyBeatType
import com.example.domain.engine.EvpmCalibrationEngine
import com.example.domain.engine.EvpmCalibrationEngine.Prediction
import com.example.domain.engine.EvpmCalibrationEngine.ScoredOutcome
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class EvpmCalibrationEngineTest {

    private fun record(beat: DailyBeatType, evpm: Float, at: Long): ControllerDecisionRecordEntity =
        EvpmCalibrationEngine.predictionRecord(
            decisionId = "d-$beat-$at",
            beatType = beat,
            predictedEvPerMinute = evpm,
            predictedAt = at,
            controllerVersion = "test"
        )

    @Test
    fun `prediction record round-trips through parse`() {
        val entity = record(DailyBeatType.ADAPTIVE_PROBE_BURST, 4.25f, 1_000L)
        assertEquals(EvpmCalibrationEngine.DECISION_TYPE, entity.decisionType)
        val parsed = EvpmCalibrationEngine.parsePredictions(listOf(entity))
        assertEquals(1, parsed.size)
        assertEquals(DailyBeatType.ADAPTIVE_PROBE_BURST.name, parsed[0].beatType)
        assertEquals(4.25f, parsed[0].predictedEvPerMinute, 0.001f)
        assertEquals(1_000L, parsed[0].predictedAt)
        assertEquals("QUIZ", EvpmCalibrationEngine.taskTypeForBeat(DailyBeatType.ADAPTIVE_PROBE_BURST))
    }

    @Test
    fun `over-delivering beat type gets a multiplier above one`() {
        val predictions = listOf(
            Prediction(DailyBeatType.BLIND_LISTENING_SCENE.name, 3.0f, 0L),
            Prediction(DailyBeatType.BLIND_LISTENING_SCENE.name, 3.0f, 1L),
            Prediction(DailyBeatType.BLIND_LISTENING_SCENE.name, 3.0f, 2L),
            Prediction(DailyBeatType.BLIND_LISTENING_SCENE.name, 3.0f, 3L)
        )
        // Listening observations score 90 vs the 72 anchor -> ratio 1.25
        val outcomes = (0 until 4).map { ScoredOutcome("LISTENING_COMPREHENSION", 90, 100L + it) }
        val calibration = EvpmCalibrationEngine.calibrate(predictions, outcomes)
        assertEquals(4, calibration.pairedSampleCount)
        val multiplier = calibration.multipliersByBeatType[DailyBeatType.BLIND_LISTENING_SCENE.name]!!
        assertTrue("expected > 1 but was $multiplier", multiplier > 1f)
        assertTrue(multiplier <= EvpmCalibrationEngine.MAX_MULTIPLIER)
    }

    @Test
    fun `under-delivering beat type is discounted and calibration is bounded below`() {
        val beat = DailyBeatType.SPONTANEOUS_SPEAKING.name
        val predictions = (0 until 20).map { Prediction(beat, 5.0f, it.toLong()) }
        val outcomes = (0 until 20).map { ScoredOutcome("SPONTANEOUS_SPEAKING", 36, 100L + it) }
        val calibration = EvpmCalibrationEngine.calibrate(predictions, outcomes)
        val multiplier = calibration.multipliersByBeatType[beat]!!
        assertEquals(EvpmCalibrationEngine.MIN_MULTIPLIER, multiplier, 0.0001f)
    }

    @Test
    fun `fewer than the minimum paired samples stays uncalibrated`() {
        val predictions = listOf(
            Prediction(DailyBeatType.ADAPTIVE_PROBE_BURST.name, 3.0f, 0L),
            Prediction(DailyBeatType.ADAPTIVE_PROBE_BURST.name, 3.0f, 1L)
        )
        val outcomes = listOf(ScoredOutcome("QUIZ", 95, 10L), ScoredOutcome("QUIZ", 95, 11L))
        val calibration = EvpmCalibrationEngine.calibrate(predictions, outcomes)
        assertTrue(calibration.multipliersByBeatType.isEmpty())
        assertEquals(2, calibration.pairedSampleCount)
    }

    @Test
    fun `outcomes outside the prediction window never pair`() {
        val beat = DailyBeatType.ADAPTIVE_PROBE_BURST.name
        val predictions = (0 until 5).map { Prediction(beat, 3.0f, it.toLong()) }
        val outcomes = listOf(ScoredOutcome("QUIZ", 95, EvpmCalibrationEngine.OUTCOME_WINDOW_MS + 10_000L))
        val calibration = EvpmCalibrationEngine.calibrate(predictions, outcomes)
        assertTrue(calibration.multipliersByBeatType.isEmpty())
        assertEquals(0, calibration.pairedSampleCount)
    }

    @Test
    fun `calibrated EVPM scales prediction and uncalibrated beats pass through`() {
        val multipliers = mapOf(DailyBeatType.SRS_VOCAB_BURST.name to 1.2f)
        assertEquals(6.0f, EvpmCalibrationEngine.calibratedEvpm(5.0f, DailyBeatType.SRS_VOCAB_BURST.name, multipliers), 0.0001f)
        assertEquals(5.0f, EvpmCalibrationEngine.calibratedEvpm(5.0f, DailyBeatType.DELAYED_TRANSFER.name, multipliers), 0.0001f)
        assertEquals(5.0f, EvpmCalibrationEngine.calibratedEvpm(5.0f, DailyBeatType.SRS_VOCAB_BURST.name, emptyMap()), 0.0001f)
    }

    @Test
    fun `invalid and unscored-only inputs leave calibration empty`() {
        val junk = listOf(
            record(DailyBeatType.ADAPTIVE_PROBE_BURST, 3f, 0L).copy(metadataJson = "not-json"),
            record(DailyBeatType.ADAPTIVE_PROBE_BURST, 3f, 1L).copy(decisionType = "OTHER")
        )
        assertTrue(EvpmCalibrationEngine.parsePredictions(junk).isEmpty())
        assertTrue(EvpmCalibrationEngine.calibrate(emptyList(), listOf(ScoredOutcome("QUIZ", 90, 1L))).multipliersByBeatType.isEmpty())
        assertTrue(EvpmCalibrationEngine.calibrate(listOf(Prediction("ADAPTIVE_PROBE_BURST", 3f, 0L)), emptyList()).multipliersByBeatType.isEmpty())
    }
}
