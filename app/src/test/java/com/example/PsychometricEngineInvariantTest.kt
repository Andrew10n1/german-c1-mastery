package com.example

import com.example.domain.engine.PsychometricMathEngine
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

/**
 * 2 Dec 2026, Instinct, lane G (adaptive engine / level calibration).
 *
 * Invariants of the Bayesian 3PL mastery update (`computeBayesian3PlUpdate`)
 * and the single tier-movement policy (`gateTierMovement`). These functions
 * drive every mastery/tier decision in the app and had no direct unit tests;
 * behaviour was previously only exercised indirectly through controller
 * wiring. The assertions pin documented semantics, not incidental numbers:
 *
 *  - a correct answer raises the mastery point estimate, a wrong one lowers it
 *  - response speed is decoupled from the point estimate (fast and slow
 *    correct answers move mastery identically; speed only sharpens sigma)
 *  - sigma stays within its documented [4.5, 26] band even after long runs
 *  - mastery stays within its documented [15, 99] clamp
 *  - tier promotion needs a 3-correct challenge streak and moves one tier at
 *    a time; a correct answer is never demoted; a wrong one drops at most one
 *  - the 3PL guessing floor keeps success probability at or above c
 *
 * Pure JVM math, no Robolectric. Assertions are inequalities wherever the
 * engine's fitted calibration offsets (tier/item beta offsets, set elsewhere
 * at runtime) could shift absolute values.
 */
class PsychometricEngineInvariantTest {

    private fun update(
        mastery: Float = 50f,
        sigma: Float = 10f,
        tier: Int = 2,
        streak: Int = 0,
        difficulty: Int = 2,
        correct: Boolean,
        rtMs: Long = 8_000L // moderate band for difficulty 2 (5.5s-12s)
    ) = PsychometricMathEngine.computeBayesian3PlUpdate(
        priorMastery = mastery,
        priorSigma = sigma,
        currentTier = tier,
        recentStreak = streak,
        itemDifficulty = difficulty,
        isAiSurgical = false,
        isCorrect = correct,
        responseTimeMs = rtMs
    )

    @Test
    fun correctAnswerRaisesMasteryWrongAnswerLowersIt() {
        val correct = update(correct = true)
        val wrong = update(correct = false)
        assertTrue("correct answer must raise mastery", correct.updatedMastery > 50f)
        assertTrue("wrong answer must lower mastery", wrong.updatedMastery < 50f)
    }

    @Test
    fun responseSpeedMovesSigmaNotTheMasteryPointEstimate() {
        // Difficulty 2: fast <= 5.5s, long >= 12s. Both correct.
        val fast = update(correct = true, rtMs = 3_000L)
        val slow = update(correct = true, rtMs = 20_000L)
        assertEquals(
            "speed must not change the mastery point estimate",
            fast.updatedMastery, slow.updatedMastery, 1e-4f
        )
        assertTrue(
            "fast correct answer should sharpen confidence (smaller sigma)",
            fast.updatedSigma < slow.updatedSigma
        )
    }

    @Test
    fun sigmaNeverLeavesDocumentedBandOverLongRuns() {
        var mastery = 50f
        var sigma = 26f
        repeat(300) {
            val p = update(mastery = mastery, sigma = sigma, tier = 2, difficulty = 4, correct = true)
            mastery = p.updatedMastery
            sigma = p.updatedSigma
            assertTrue("sigma below floor 4.5 at step $it", sigma >= 4.5f)
            assertTrue("sigma above ceiling 26 at step $it", sigma <= 26f)
        }
        assertTrue("long correct run should converge sigma toward the floor", sigma <= 6f)
    }

    @Test
    fun masteryStaysInsideClampAtExtremes() {
        val top = update(mastery = 98.9f, sigma = 5f, tier = 4, difficulty = 1, correct = true)
        val bottom = update(mastery = 15.1f, sigma = 5f, tier = 1, difficulty = 4, correct = false)
        assertTrue(top.updatedMastery <= 99f)
        assertTrue(bottom.updatedMastery >= 15f)
    }

    @Test
    fun promotionWithoutChallengeStreakIsRefusedInFullUpdate() {
        // Mastery 90 at tier 1 can only pull the target tier up or leave it; either
        // way the gate must refuse movement without the 3-correct streak.
        val noStreak = update(mastery = 90f, sigma = 5f, tier = 1, streak = 0, difficulty = 1, correct = true)
        assertEquals("promotion without the challenge streak must be refused", 1, noStreak.updatedTier)
    }

    @Test
    fun correctAnswerIsNeverDemotedInFullUpdate() {
        // Mastery 20 at tier 4 can only pull the target tier down or leave it; a
        // correct answer must hold the tier regardless.
        val correct = update(mastery = 20f, sigma = 5f, tier = 4, streak = 0, difficulty = 4, correct = true)
        assertEquals("a correct answer must never demote", 4, correct.updatedTier)
    }

    @Test
    fun gateTierMovementEnforcesTheWholePolicy() {
        // Direct pin of the single tier-movement policy, independent of which
        // target tier the selector happens to produce.
        val streak = PsychometricMathEngine.CHALLENGE_CHECK_STREAK
        assertEquals(1, PsychometricMathEngine.gateTierMovement(1, 4, 0, true))
        assertEquals(1, PsychometricMathEngine.gateTierMovement(1, 4, streak - 1, true))
        assertEquals(2, PsychometricMathEngine.gateTierMovement(1, 4, streak, true))
        assertEquals("promotion moves one tier, never jumps", 2, PsychometricMathEngine.gateTierMovement(1, 4, streak + 10, true))
        assertEquals("correct evidence never demotes", 4, PsychometricMathEngine.gateTierMovement(4, 1, 0, true))
        assertEquals("wrong evidence drops at most one tier", 3, PsychometricMathEngine.gateTierMovement(4, 1, 0, false))
        assertEquals("wrong evidence cannot demote below tier 1", 1, PsychometricMathEngine.gateTierMovement(1, 1, 0, false))
    }

    @Test
    fun guessingFloorKeepsSuccessProbabilityAtOrAboveC() {
        // Far below the item difficulty, the 3PL model still floors at c.
        val p = PsychometricMathEngine.prob3Pl(theta = -3f, a = 1.5f, b = 2f)
        assertTrue(p >= PsychometricMathEngine.GUESSING_FLOOR - 1e-4f)
        // And saturates below 1 for very able learners.
        val high = PsychometricMathEngine.prob3Pl(theta = 3f, a = 1.5f, b = -2f)
        assertTrue(high <= 1f)
        assertTrue(high > p)
    }
}
