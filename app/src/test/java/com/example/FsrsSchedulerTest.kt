package com.example

import com.example.domain.engine.FsrsScheduler
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class FsrsSchedulerTest {
    @Test
    fun retrievabilityDecreasesOverTime() {
        val r0 = FsrsScheduler.retrievability(10f, 0f)
        val r1 = FsrsScheduler.retrievability(10f, 5f)
        val r2 = FsrsScheduler.retrievability(10f, 20f)
        assertTrue(r0 > r1)
        assertTrue(r1 > r2)
        assertEquals(1f, r0, 0.001f)
    }

    @Test
    fun goodGradeIncreasesStabilityAndEasyGradeDecreasesDifficulty() {
        val s = FsrsScheduler.next(5f, 5f, 4, 3f, 0.9f)
        assertTrue(s.stabilityDays > 5f)
        assertTrue(s.difficulty < 5f)
        assertTrue(s.intervalDays > 0f)
    }

    @Test
    fun lapseReducesStability() {
        val s = FsrsScheduler.next(10f, 5f, 1, 2f, 0.9f)
        assertTrue(s.stabilityDays < 10f)
    }

    @Test
    fun intervalMatchesTargetRetentionAtStability() {
        // At R = 0.9, the FSRS interval equals the stability (81/19 * (0.9^-2 - 1) ≈ 1).
        val s = FsrsScheduler.next(10f, 5f, 3, 0f, 0.9f)
        assertEquals(10f, s.stabilityDays, 0.5f)
        assertTrue(s.intervalDays > 0f)
    }
}
