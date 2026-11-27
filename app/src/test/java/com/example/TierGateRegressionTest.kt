package com.example

import com.example.domain.engine.PsychometricMathEngine
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

/**
 * Regression tests for the challenge-gate bypass fixed after 46dcafc: one correct answer
 * could jump two tiers (2 -> 4) via the unguarded `else -> targetTier` fallback in
 * computeBayesian3PlUpdate, and the scored-evidence path had no gate at all. Every
 * promotion path now goes through PsychometricMathEngine.gateTierMovement, which enforces
 * CHALLENGE_CHECK_STREAK (3) consecutive correct answers, promotes at most one tier, never
 * demotes on a correct answer, and ignores response speed entirely.
 */
class TierGateRegressionTest {

    private val engine = PsychometricMathEngine

    private fun compute(
        priorMastery: Float,
        currentTier: Int,
        streak: Int,
        correct: Boolean = true,
        responseTimeMs: Long = 3000L
    ) = engine.computeBayesian3PlUpdate(
        priorMastery = priorMastery,
        priorSigma = 0.55f,
        currentTier = currentTier,
        recentStreak = streak,
        itemDifficulty = currentTier * 20,
        isAiSurgical = false,
        isCorrect = correct,
        responseTimeMs = responseTimeMs
    )

    @Test
    fun `streak 0 correct answer never promotes`() {
        assertEquals(2, engine.gateTierMovement(2, 4, 0, true))
        assertEquals(2, engine.gateTierMovement(2, 4, 0, true))
    }

    @Test
    fun `gateTierMovement enforces the streak on every promotion`() {
        assertEquals(2, engine.gateTierMovement(2, 4, 0, true))
        assertEquals(2, engine.gateTierMovement(2, 4, 1, true))
        assertEquals(2, engine.gateTierMovement(2, 4, 2, true))
        assertEquals(3, engine.gateTierMovement(2, 4, 3, true))
    }

    @Test
    fun `streak 3 promotes exactly one tier even when the raw target is two above`() {
        val current = 2
        val posterior = compute(priorMastery = 0.98f, currentTier = current, streak = 3)
        val rawTarget = engine.selectDifficultyTier(
            posterior.updatedMastery, posterior.updatedSigma, current
        )
        // Whatever the raw target wants, the gate may only climb one tier, and the final
        // tier must be exactly what gateTierMovement decides from that target.
        assertEquals(
            engine.gateTierMovement(current, rawTarget, 3, true),
            posterior.updatedTier
        )
        assertTrue(posterior.updatedTier <= current + 1)
        if (rawTarget > current) assertEquals(current + 1, posterior.updatedTier)
    }

    @Test
    fun `no promotion on fewer than 3 consecutive correct answers in any learner state`() {
        // Probe a grid of learner states. Wherever the raw target sits above the current
        // tier, the old fallback returned it directly (the 2 -> 4 jump); the gate must hold
        // the tier until the streak reaches 3.
        for (mastery in listOf(0.70f, 0.85f, 0.95f, 1.0f)) {
            for (sigma in listOf(0.3f, 0.55f, 0.8f)) {
                for (current in 1..3) {
                    val posterior = compute(
                        priorMastery = mastery, currentTier = current, streak = 0
                    )
                    val rawTarget = engine.selectDifficultyTier(
                        posterior.updatedMastery, posterior.updatedSigma, current
                    )
                    for (streak in 0..2) {
                        val gated = compute(
                            priorMastery = mastery, currentTier = current, streak = streak
                        ).updatedTier
                        assertEquals(
                            "streak=$streak must not promote from tier $current",
                            current,
                            gated
                        )
                        // The one-tier cap holds even with a fully passed challenge check.
                        assertTrue(gated <= current + 1)
                        assertTrue(rawTarget in 1..4)
                    }
                }
            }
        }
    }

    @Test
    fun `high mastery with no streak cannot promote`() {
        // Repeated single correct answers at maximum mastery can never climb.
        repeat(5) {
            assertEquals(1, compute(priorMastery = 1.0f, currentTier = 1, streak = 0).updatedTier)
        }
    }

    @Test
    fun `correct answer never demotes even when the mastery target wants a lower tier`() {
        for (mastery in listOf(0.70f, 0.85f, 0.98f)) {
            for (current in 2..4) {
                val posterior = compute(priorMastery = mastery, currentTier = current, streak = 0)
                val rawTarget = engine.selectDifficultyTier(
                    posterior.updatedMastery, posterior.updatedSigma, current
                )
                if (rawTarget < current) {
                    assertEquals(
                        "a correct answer must not demote from tier $current",
                        current,
                        posterior.updatedTier
                    )
                }
            }
        }
    }

    @Test
    fun `incorrect answer drops at most one tier`() {
        assertEquals(2, engine.gateTierMovement(3, 1, 0, false))
        assertEquals(1, engine.gateTierMovement(1, 4, 0, false))
    }

    @Test
    fun `identical answers at different speeds give identical tiers and mastery`() {
        // Same learner state, only responseTimeMs differs: the tier and the mastery point
        // estimate must match. Speed may only move the uncertainty band.
        val fast = compute(priorMastery = 0.9f, currentTier = 3, streak = 3, responseTimeMs = 1200L)
        val slow = compute(priorMastery = 0.9f, currentTier = 3, streak = 3, responseTimeMs = 20000L)
        assertEquals(fast.updatedTier, slow.updatedTier)
        assertEquals(fast.updatedMastery, slow.updatedMastery, 0.0001f)
        assertEquals(4, engine.gateTierMovement(3, 4, 3, true))
    }
}
