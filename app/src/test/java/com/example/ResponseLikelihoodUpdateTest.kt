package com.example

import com.example.domain.engine.PsychometricMathEngine
import com.example.domain.engine.ResponseLikelihood
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

/**
 * 2 Dec 2026, Instinct, lane G (adaptive engine / level calibration).
 *
 * Pins `ResponseLikelihood.updateFromAnswers`, the joint-likelihood (Newton
 * MAP) mastery update over a batch of answers, which had no direct unit
 * tests. Invariants:
 *
 *  - an empty answer batch returns the prior unchanged
 *  - a correct batch raises mastery, a wrong batch lowers it
 *  - correct answers on harder items move mastery further up than correct
 *    answers on easy ones
 *  - more evidence sharpens the posterior (sigma falls)
 *  - mastery stays clamped to [15, 99] and sigma to [4.5, 26] even for
 *    extreme batches
 *
 * The estimator reads the shared fitted-calibration state, so each test pins
 * it to the hardcoded defaults and restores it afterwards (see the D-32
 * purity pins in ItemCalibrationFittingTest).
 *
 * Pure JVM, no Robolectric; CI is the compile/test proof.
 */
class ResponseLikelihoodUpdateTest {

    private val savedBetas = PsychometricMathEngine.tierBetaOffsets
    private val savedArchetypes = PsychometricMathEngine.archetypeBetaOffsets
    private val savedDiscriminations = PsychometricMathEngine.tierDiscriminations

    private fun withCleanCalibration(block: () -> Unit) {
        PsychometricMathEngine.tierBetaOffsets = FloatArray(4)
        PsychometricMathEngine.archetypeBetaOffsets = emptyMap()
        PsychometricMathEngine.tierDiscriminations = FloatArray(0)
        try {
            block()
        } finally {
            PsychometricMathEngine.tierBetaOffsets = savedBetas
            PsychometricMathEngine.archetypeBetaOffsets = savedArchetypes
            PsychometricMathEngine.tierDiscriminations = savedDiscriminations
        }
    }

    private fun batch(tier: Int, n: Int, correct: Boolean) =
        (1..n).map { ResponseLikelihood.Answer(difficulty = tier, isCorrect = correct) }

    @Test
    fun emptyBatchKeepsThePrior() = withCleanCalibration {
        val (mastery, sigma) = ResponseLikelihood.updateFromAnswers(63f, 11f, emptyList())
        assertEquals(63f, mastery, 0f)
        assertEquals(11f, sigma, 0f)
    }

    @Test
    fun correctBatchRaisesMasteryWrongBatchLowersIt() = withCleanCalibration {
        val (up, _) = ResponseLikelihood.updateFromAnswers(50f, 12f, batch(2, 10, correct = true))
        val (down, _) = ResponseLikelihood.updateFromAnswers(50f, 12f, batch(2, 10, correct = false))
        assertTrue("correct batch must raise mastery ($up)", up > 50f)
        assertTrue("wrong batch must lower mastery ($down)", down < 50f)
    }

    @Test
    fun hardCorrectAnswersMoveMasteryFurtherThanEasyOnes() = withCleanCalibration {
        val (easy, _) = ResponseLikelihood.updateFromAnswers(50f, 12f, batch(1, 10, correct = true))
        val (hard, _) = ResponseLikelihood.updateFromAnswers(50f, 12f, batch(4, 10, correct = true))
        assertTrue("correct on hard items should beat correct on easy items ($hard vs $easy)", hard > easy)
    }

    @Test
    fun moreEvidenceSharpensThePosterior() = withCleanCalibration {
        val few = (1..5).map { ResponseLikelihood.Answer(difficulty = 2, isCorrect = it % 3 != 0) }
        val many = (1..30).map { ResponseLikelihood.Answer(difficulty = 2, isCorrect = it % 3 != 0) }
        val (_, sigmaFew) = ResponseLikelihood.updateFromAnswers(50f, 20f, few)
        val (_, sigmaMany) = ResponseLikelihood.updateFromAnswers(50f, 20f, many)
        assertTrue("30 answers should yield a tighter sigma than 5 ($sigmaMany vs $sigmaFew)",
            sigmaMany < sigmaFew)
    }

    @Test
    fun masteryAndSigmaStayClampedForExtremeBatches() = withCleanCalibration {
        val (top, topSigma) = ResponseLikelihood.updateFromAnswers(98f, 6f, batch(4, 200, correct = true))
        val (bottom, bottomSigma) = ResponseLikelihood.updateFromAnswers(16f, 6f, batch(4, 200, correct = false))
        assertTrue(top <= 99f)
        assertTrue(bottom >= 15f)
        assertTrue(topSigma >= 4.5f && topSigma <= 26f)
        assertTrue(bottomSigma >= 4.5f && bottomSigma <= 26f)
    }
}
