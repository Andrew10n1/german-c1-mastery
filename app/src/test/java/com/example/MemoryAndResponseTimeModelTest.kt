package com.example

import com.example.domain.engine.AutomaticityClassification
import com.example.domain.engine.MemoryModel
import com.example.domain.engine.ResponseTimeModel
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

/**
 * 2 Dec 2026, Instinct, lane G (scheduling / calibration).
 *
 * Pins the per-learner estimator guards in `MemoryModel` (fitted decay rate
 * and target retention) and `ResponseTimeModel` (personal-baseline RT
 * automaticity) in PrecisionCalibration.kt:
 *
 *  - too little evidence falls back to the documented defaults, and fitted
 *    values stay shrunk toward the default and inside their bounds, so a
 *    small or adversarial log cannot move the model far
 *  - faster forgetting fits a higher decay rate; a higher realized recall
 *    rate fits a target retention between the observed rate and the default
 *  - RT baselines need MIN_SAMPLES in-range times; outliers are discarded
 *  - theta_speed is positive for learners faster than the C1 anchor
 *  - automaticity is "fast for this learner": with a slow personal baseline
 *    a 6s answer counts as fast, with a fast baseline an 8s answer counts as
 *    long, and without a baseline the absolute thresholds apply unchanged
 *
 * Pure JVM, no Robolectric; CI is the compile/test proof.
 */
class MemoryAndResponseTimeModelTest {

    @Test
    fun decayRateFallsBackToDefaultBelowSixOutcomes() {
        val outcomes = (1..5).map { MemoryModel.RetrievalOutcome(elapsedDays = 30f, recalled = false) }
        assertEquals(MemoryModel.DEFAULT_DECAY_RATE, MemoryModel.fitDecayRate(outcomes), 0f)
    }

    @Test
    fun fasterForgettingFitsHigherDecayRateWithinBounds() {
        val fastForgetting = (1..40).map { MemoryModel.RetrievalOutcome(elapsedDays = 10f, recalled = false) }
        val slowForgetting = (1..40).map { MemoryModel.RetrievalOutcome(elapsedDays = 1f, recalled = true) }
        val high = MemoryModel.fitDecayRate(fastForgetting)
        val low = MemoryModel.fitDecayRate(slowForgetting)
        assertTrue(high > MemoryModel.DEFAULT_DECAY_RATE)
        assertTrue(low < MemoryModel.DEFAULT_DECAY_RATE)
        assertTrue(high <= 0.05f && high >= 0.002f)
        assertTrue(low <= 0.05f && low >= 0.002f)
    }

    @Test
    fun targetRetentionFallsBackBelowTenReviewsAndShrinksTowardDefault() {
        assertEquals(
            MemoryModel.DEFAULT_TARGET_RETENTION,
            MemoryModel.fitTargetRetention((1..9).map { false }), 0f
        )
        val fitted = MemoryModel.fitTargetRetention((1..40).map { it <= 30 }) // 75% recalled
        assertTrue("fitted retention should sit between the observed rate and the default",
            fitted > 0.75f && fitted < MemoryModel.DEFAULT_TARGET_RETENTION)
        assertTrue(fitted >= 0.72f && fitted <= 0.97f)
    }

    @Test
    fun rtBaselineNeedsMinSamplesAndDropsOutliers() {
        assertNull(ResponseTimeModel.fit((1..7).map { 5_000L }))
        assertNull(ResponseTimeModel.fit((1..8).map { 100L })) // all below the 400ms floor
        val withOutliers = ResponseTimeModel.fit((1..8).map { 5_000L } + listOf(100L, 200_000L))
        assertEquals(5_000f, withOutliers!!.medianMs, 1f)
    }

    @Test
    fun thetaSpeedRewardsLearnersFasterThanTheC1Anchor() {
        assertEquals(0f, ResponseTimeModel.thetaSpeed(null), 0f)
        assertEquals(0f, ResponseTimeModel.thetaSpeed(ResponseTimeModel.RtBaseline(7_000f, 0.3f)), 1e-3f)
        assertTrue(ResponseTimeModel.thetaSpeed(ResponseTimeModel.RtBaseline(3_500f, 0.3f)) > 0f)
        assertTrue(ResponseTimeModel.thetaSpeed(ResponseTimeModel.RtBaseline(20_000f, 0.3f)) < 0f)
        // Documented clamp at +-2.5.
        assertTrue(ResponseTimeModel.thetaSpeed(ResponseTimeModel.RtBaseline(100f, 0.3f)) <= 2.5f)
    }

    @Test
    fun automaticityIsRelativeToThePersonalBaseline() {
        // Slow learner (10s median): 6s is fast for them, though past the absolute fast bound.
        val slowLearner = ResponseTimeModel.RtBaseline(medianMs = 10_000f, logSd = 0.3f)
        assertEquals(
            AutomaticityClassification.FAST_CORRECT_RESPONSE,
            ResponseTimeModel.classifyAutomaticity(true, 6_000L, 2, slowLearner)
        )
        // Fast learner (2s median): 8s is translating for them, though under the absolute bound.
        val fastLearner = ResponseTimeModel.RtBaseline(medianMs = 2_000f, logSd = 0.3f)
        assertEquals(
            AutomaticityClassification.LONG_RESPONSE_TIME,
            ResponseTimeModel.classifyAutomaticity(true, 8_000L, 2, fastLearner)
        )
        // Without a baseline the absolute thresholds apply unchanged: 6s at difficulty 2 is moderate.
        assertEquals(
            AutomaticityClassification.MODERATE_RESPONSE_TIME,
            ResponseTimeModel.classifyAutomaticity(true, 6_000L, 2, null)
        )
    }
}
