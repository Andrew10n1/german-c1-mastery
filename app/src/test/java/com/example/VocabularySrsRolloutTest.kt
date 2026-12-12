package com.example

import com.example.data.local.SrsCardStateEntity
import com.example.domain.engine.VocabularySrsRollout
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class VocabularySrsRolloutTest {
    private val day = 86_400_000L
    private val now = 1_800_000_000_000L

    private fun state(
        stability: Float,
        difficulty: Float,
        lapses: Int = 0,
        lastReviewedAt: Long,
        nextReviewAt: Long
    ) = SrsCardStateEntity(
        cardId = "card-1",
        stabilityDays = stability,
        difficulty = difficulty,
        repetitions = 1,
        lapses = lapses,
        nextReviewAt = nextReviewAt,
        lastQuality = 3,
        lastReviewedAt = lastReviewedAt
    )

    @Test
    fun fsrsIsTheDefaultForEveryInstall() {
        // 3 Dec 2026, owner decision: FSRS with per-learner target retention
        // decides review timing; the legacy law stays as the cohort fallback.
        assertEquals(100, VocabularySrsRollout.FSRS_ROLLOUT_PERCENT)
        assertTrue(VocabularySrsRollout.usesFsrs("any-install-key"))
    }

    @Test
    fun blankCohortKeyNeverUsesFsrs() {
        assertFalse(VocabularySrsRollout.usesFsrs("", rolloutPercent = 100))
        assertFalse(VocabularySrsRollout.usesFsrs("   ", rolloutPercent = 100))
    }

    @Test
    fun fullRolloutAlwaysUsesFsrs() {
        assertTrue(VocabularySrsRollout.usesFsrs("any-install-key", rolloutPercent = 100))
    }

    @Test
    fun bucketIsStableAndInRange() {
        val key = "3f2a9c1e-stable-install-key"
        // Pinned value (2 Dec 2026 audit): bucket is String.hashCode-based and
        // must never reshuffle existing cohorts. The old self-equality assert
        // was tautological (a pure function always equals itself) and could
        // not catch an algorithm change; the pinned value can.
        assertEquals(56, VocabularySrsRollout.bucket(key))
        assertTrue(VocabularySrsRollout.bucket(key) in 0..99)
    }

    @Test
    fun sameCohortKeyGivesSameDecisionAtEveryPercent() {
        val key = "3f2a9c1e-stable-install-key"
        val bucket = VocabularySrsRollout.bucket(key)
        for (percent in 1..99) {
            assertEquals(bucket < percent, VocabularySrsRollout.usesFsrs(key, percent))
        }
    }

    @Test
    fun firstReviewGoodUsesFsrsInitialStability() {
        val next = VocabularySrsRollout.nextState(prev = null, quality = 3, nowMs = now, targetRetention = 0.9f)
        assertEquals(com.example.domain.engine.FsrsScheduler.initialStability(3), next.stabilityDays, 0.01f)
        assertEquals(0, next.lapses)
        assertTrue(next.optimalIntervalDays > 0f)
    }

    @Test
    fun againRatingIncrementsLapsesAndShrinksStability() {
        val prev = state(stability = 10f, difficulty = 5f, lastReviewedAt = now - 5 * day, nextReviewAt = now)
        val next = VocabularySrsRollout.nextState(prev, quality = 1, nowMs = now, targetRetention = 0.9f)
        assertEquals(1, next.lapses)
        assertTrue(next.stabilityDays < 10f)
    }

    @Test
    fun legacyRowWithoutLastReviewTimestampIsTreatedAsDueOnSchedule() {
        // lastReviewedAt = 0 must not be read as "reviewed 50 years ago", which would inflate stability.
        val prev = state(stability = 5f, difficulty = 5f, lastReviewedAt = 0L, nextReviewAt = now)
        val next = VocabularySrsRollout.nextState(prev, quality = 3, nowMs = now, targetRetention = 0.9f)
        assertTrue(next.stabilityDays > 5f)
        // Due on schedule (R = 0.9): FSRS-4.5 grows S=5 to about 18.5 days. Read as "50 years ago" it would
        // explode far past this bound (12 Dec 2026: bound re-based from 10 for the FSRS-4.5 transition).
        assertTrue(next.stabilityDays < 25f)
    }

    @Test
    fun ratingMapsToIntervalsWithinFsrsBounds() {
        val prev = state(stability = 3f, difficulty = 5f, lastReviewedAt = now - 3 * day, nextReviewAt = now)
        for (quality in 1..4) {
            val next = VocabularySrsRollout.nextState(prev, quality, now, targetRetention = 0.9f)
            assertTrue(next.optimalIntervalDays in 0.1f..365f)
            assertTrue(next.difficulty in 1f..10f)
        }
    }
}
