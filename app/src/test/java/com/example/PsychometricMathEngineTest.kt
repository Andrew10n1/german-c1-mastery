package com.example

import com.example.domain.engine.AutomaticityClassification
import com.example.domain.engine.PsychometricMathEngine
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class PsychometricMathEngineTest {
    @Test
    fun difficulty_tiers_have_ordered_success_probabilities() {
        for (mastery in 15..99 step 3) {
            val probabilities = (1..4).map {
                PsychometricMathEngine.probabilityAtMastery(mastery.toFloat(), it)
            }
            assertTrue(
                "Higher difficulty should not increase success probability at mastery=$mastery",
                probabilities.zipWithNext().all { (left, right) -> left > right }
            )
        }
    }

    @Test
    fun difficulty_probability_is_continuous_across_tier_boundaries() {
        for (boundary in 2..4) {
            val edge = boundary.toFloat()
            val left = PsychometricMathEngine.probabilityAtDifficulty(65f, edge - 0.0001f)
            val at = PsychometricMathEngine.probabilityAtDifficulty(65f, edge)
            val right = PsychometricMathEngine.probabilityAtDifficulty(65f, edge + 0.0001f)
            assertTrue(kotlin.math.abs(left - at) < 0.001f)
            assertTrue(kotlin.math.abs(right - at) < 0.001f)
        }
    }

    @Test
    fun response_time_labels_follow_item_difficulty() {
        assertEquals(
            AutomaticityClassification.FAST_CORRECT_RESPONSE,
            PsychometricMathEngine.classifyAutomaticity(true, 4_500L, 1)
        )
        assertEquals(
            AutomaticityClassification.LONG_RESPONSE_TIME,
            PsychometricMathEngine.classifyAutomaticity(true, 12_500L, 2)
        )
    }

    @Test
    fun repeated_scored_responses_raise_mastery_and_reduce_uncertainty() {
        var mastery = 50f
        var sigma = 22f
        repeat(8) {
            val posterior = PsychometricMathEngine.computeBayesian3PlUpdate(
                priorMastery = mastery,
                priorSigma = sigma,
                currentTier = 2,
                recentStreak = it,
                itemDifficulty = 2,
                isAiSurgical = false,
                isCorrect = true,
                responseTimeMs = 4_800L
            )
            mastery = posterior.updatedMastery
            sigma = posterior.updatedSigma
        }
        assertTrue("Repeated scored evidence should improve mastery", mastery > 50f)
        assertTrue("Repeated scored evidence should reduce uncertainty", sigma < 22f)
    }

    @Test
    fun incorrect_scored_evidence_can_lower_mastery() {
        val posterior = PsychometricMathEngine.computeBayesian3PlUpdate(
            priorMastery = 72f,
            priorSigma = 14f,
            currentTier = 3,
            recentStreak = 0,
            itemDifficulty = 1,
            isAiSurgical = false,
            isCorrect = false,
            responseTimeMs = 500L
        )

        assertEquals(AutomaticityClassification.RAPID_INCORRECT_RESPONSE, posterior.automaticity)
        assertTrue(posterior.updatedMastery < 72f)
    }

    @Test
    fun low_probability_correct_response_is_weaker_evidence_than_an_easy_success() {
        fun update(difficulty: Int) = PsychometricMathEngine.computeBayesian3PlUpdate(
            priorMastery = 25f,
            priorSigma = 18f,
            currentTier = 2,
            recentStreak = 0,
            itemDifficulty = difficulty,
            isAiSurgical = false,
            isCorrect = true,
            responseTimeMs = 600L
        )

        val luckyHardCorrect = update(difficulty = 4)
        val expectedEasyCorrect = update(difficulty = 1)

        assertTrue(luckyHardCorrect.updatedMastery < expectedEasyCorrect.updatedMastery)
        assertTrue(luckyHardCorrect.updatedMastery - 25f < 5f)
    }
}
