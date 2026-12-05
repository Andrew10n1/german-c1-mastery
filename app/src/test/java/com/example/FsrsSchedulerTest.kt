package com.example

import com.example.domain.engine.FsrsScheduler
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

/**
 * 2 Dec 2026, Instinct, lane G (scheduling).
 *
 * Pins the FSRS-4 style scheduler in `FsrsScheduler`, the alternative
 * per-cohort review scheduler next to the legacy power-law model. It had no
 * direct unit tests. Invariants pinned:
 *
 *  - retrievability starts at 1, decays monotonically with elapsed time and
 *    never leaves [0.01, 1]
 *  - initial stability rises and initial difficulty falls with the grade
 *  - a lapse (grade 1) shrinks stability; a pass (grade 3/4) never does;
 *    grade 4 grows stability at least as much as grade 3
 *  - the scheduled interval reproduces the target retention on the
 *    retrievability curve (the scheduler's core contract)
 *  - target retention is clamped to its documented [0.72, 0.97] band and the
 *    interval to [0.1, 365] days
 *  - a first review (no previous state) starts from the grade's initial
 *    stability and reports full retrievability
 *
 * Pure JVM, no Robolectric; CI is the compile/test proof.
 */
class FsrsSchedulerTest {

    @Test
    fun retrievabilityDecaysMonotonicallyWithinBounds() {
        var previous = 1f
        listOf(0f, 0.5f, 1f, 3f, 10f, 60f, 3650f).forEach { elapsed ->
            val r = FsrsScheduler.retrievability(stabilityDays = 3f, elapsedDays = elapsed)
            assertTrue("retrievability above 1", r <= 1f)
            assertTrue("retrievability below floor", r >= 0.01f)
            assertTrue("retrievability must not increase with elapsed time", r <= previous + 1e-6f)
            previous = r
        }
        assertEquals(1f, FsrsScheduler.retrievability(3f, 0f), 1e-6f)
    }

    @Test
    fun initialParametersAreMonotoneInGrade() {
        val stabilities = (1..4).map { FsrsScheduler.initialStability(it) }
        val difficulties = (1..4).map { FsrsScheduler.initialDifficulty(it) }
        assertTrue(stabilities.zipWithNext().all { (a, b) -> a < b })
        assertTrue(difficulties.zipWithNext().all { (a, b) -> a > b })
    }

    @Test
    fun lapseShrinksStabilityPassNeverDoes() {
        val sPrev = 10f
        val lapsed = FsrsScheduler.next(sPrev, 5f, grade = 1, elapsedDays = 12f, targetRetention = 0.9f)
        assertTrue("a lapse must shrink stability", lapsed.stabilityDays < sPrev)

        val hard = FsrsScheduler.next(sPrev, 5f, grade = 2, elapsedDays = 12f, targetRetention = 0.9f)
        val good = FsrsScheduler.next(sPrev, 5f, grade = 3, elapsedDays = 12f, targetRetention = 0.9f)
        val easy = FsrsScheduler.next(sPrev, 5f, grade = 4, elapsedDays = 12f, targetRetention = 0.9f)
        assertTrue("a pass must never shrink stability", good.stabilityDays >= sPrev)
        assertTrue("an easy pass grows stability at least as much as a good pass",
            easy.stabilityDays >= good.stabilityDays - 1e-6f)
        assertTrue("a hard pass grows stability at most as much as a good pass",
            hard.stabilityDays <= good.stabilityDays + 1e-6f)
    }

    @Test
    fun scheduledIntervalReproducesTargetRetention() {
        val target = 0.9f
        val schedule = FsrsScheduler.next(5f, 5f, grade = 3, elapsedDays = 5f, targetRetention = target)
        val atInterval = FsrsScheduler.retrievability(schedule.stabilityDays, schedule.intervalDays)
        assertEquals(
            "retrievability at the scheduled interval must equal the target retention",
            target, atInterval, 1e-3f
        )
    }

    @Test
    fun targetRetentionIsClampedToDocumentedBand() {
        val low = FsrsScheduler.next(5f, 5f, grade = 3, elapsedDays = 5f, targetRetention = 0.3f)
        val lowEdge = FsrsScheduler.next(5f, 5f, grade = 3, elapsedDays = 5f, targetRetention = 0.72f)
        assertEquals(lowEdge.intervalDays, low.intervalDays, 1e-4f)

        val high = FsrsScheduler.next(5f, 5f, grade = 3, elapsedDays = 5f, targetRetention = 0.999f)
        val highEdge = FsrsScheduler.next(5f, 5f, grade = 3, elapsedDays = 5f, targetRetention = 0.97f)
        assertEquals(highEdge.intervalDays, high.intervalDays, 1e-4f)
    }

    @Test
    fun intervalStaysInsideDocumentedBounds() {
        // Very fresh card at max retention pushes the interval toward zero.
        val tiny = FsrsScheduler.next(0.1f, 9f, grade = 1, elapsedDays = 1f, targetRetention = 0.97f)
        assertTrue(tiny.intervalDays >= 0.1f)
        // Very stable card at min retention pushes the interval far out.
        val huge = FsrsScheduler.next(120f, 1f, grade = 4, elapsedDays = 30f, targetRetention = 0.72f)
        assertTrue(huge.intervalDays <= 365f)
    }

    @Test
    fun firstReviewStartsFromInitialStabilityAtFullRetrievability() {
        val schedule = FsrsScheduler.next(null, null, grade = 3, elapsedDays = 0f, targetRetention = 0.9f)
        assertEquals(FsrsScheduler.initialStability(3), schedule.stabilityDays, 1e-6f)
        assertEquals(1f, schedule.retrievability, 1e-6f)
    }

    @Test
    fun firstReviewPinsGradeInitialsWithoutDoubleAdjustment() {
        // Regression (5 Dec 2026, lane G audit): a first review must return the
        // grade's initial stability/difficulty exactly. The old code applied the
        // lapse multiplier on top of initialStability(1) (0.4d -> 0.14d) and the
        // difficulty shift on top of initialDifficulty(g) (grade 1: 9 -> 10),
        // counting the grade twice.
        (1..4).forEach { grade ->
            val schedule = FsrsScheduler.next(null, null, grade = grade, elapsedDays = 0f, targetRetention = 0.9f)
            assertEquals("first-review stability for grade $grade",
                FsrsScheduler.initialStability(grade), schedule.stabilityDays, 1e-6f)
            assertEquals("first-review difficulty for grade $grade",
                FsrsScheduler.initialDifficulty(grade), schedule.difficulty, 1e-6f)
            assertEquals("first-review retrievability for grade $grade",
                1f, schedule.retrievability, 1e-6f)
        }
    }

    @Test
    fun firstReviewIntervalReproducesTargetRetention() {
        val target = 0.9f
        (1..4).forEach { grade ->
            val schedule = FsrsScheduler.next(null, null, grade = grade, elapsedDays = 0f, targetRetention = target)
            val atInterval = FsrsScheduler.retrievability(schedule.stabilityDays, schedule.intervalDays)
            assertEquals("first-review interval must land on the target retention for grade $grade",
                target, atInterval, 1e-3f)
        }
    }
}
