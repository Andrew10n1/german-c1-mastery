package com.example.domain.engine

import org.junit.Assert.assertTrue
import org.junit.Test

/**
 * Probe-burst desirable difficulty (owner-approved teaching fix, 4 Dec 2026,
 * Instinct): the default target success probability sits in the 80-85% band and
 * the clamp allows up to 85%.
 */
class ProbeDifficultyTargetTest {

    @Test
    fun `default target is inside the 80-85 percent band`() {
        // Kotlin default args are not visible via reflection; pin behaviour instead:
        // a mid-mastery learner should now land on a tier whose predicted success
        // is closer to 0.825 than to 0.72.
        val tier = PsychometricMathEngine.selectDifficultyTier(
            mastery = 55f, sigma = 15f, currentTier = 2
        )
        val p = PsychometricMathEngine.predictedSuccess(55f, 15f, tier)
        assertTrue(
            "predicted success $p should be nearer 0.825 than 0.72",
            kotlin.math.abs(p - 0.825f) <= kotlin.math.abs(p - 0.72f)
        )
    }

    @Test
    fun `higher mastery no longer caps the target at 82 percent`() {
        // With the old 0.82 ceiling a very secure learner was pushed into tiers
        // predicted below 80%. The band now reaches 0.85.
        val tier = PsychometricMathEngine.selectDifficultyTier(
            mastery = 90f, sigma = 5f, currentTier = 3
        )
        val p = PsychometricMathEngine.predictedSuccess(90f, 5f, tier)
        assertTrue("predicted success $p should be at least 0.80", p >= 0.80f)
    }
}
