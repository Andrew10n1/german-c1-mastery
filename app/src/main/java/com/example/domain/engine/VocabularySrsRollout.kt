package com.example.domain.engine

import android.content.Context
import com.example.data.local.SrsCardStateEntity
import java.util.UUID

/**
 * Feature flag for FSRS-based scheduling of saved-vocabulary reviews.
 *
 * Off by default: [FSRS_ROLLOUT_PERCENT] = 0 keeps every install on the legacy
 * [PsychometricMathEngine.computeCustomSrsNextState] model. Each install carries a
 * stable cohort key, so a learner keeps the same scheduler across all reviews and
 * never has a card's history re-interpreted mid-stream.
 */
object VocabularySrsRollout {
    /** Percent of installs (0–100) that use FSRS for vocabulary review. Raise deliberately. */
    const val FSRS_ROLLOUT_PERCENT = 0

    private const val PREFS_NAME = "vocab_srs_rollout"
    private const val KEY_COHORT = "cohort_key"
    private const val DAY_MS = 86_400_000L

    fun usesFsrs(cohortKey: String, rolloutPercent: Int = FSRS_ROLLOUT_PERCENT): Boolean {
        if (cohortKey.isBlank() || rolloutPercent <= 0) return false
        if (rolloutPercent >= 100) return true
        return bucket(cohortKey) < rolloutPercent
    }

    /** String.hashCode is specified by the JVM, so the bucket is stable across launches. */
    internal fun bucket(cohortKey: String): Int = (cohortKey.hashCode() and Int.MAX_VALUE) % 100

    /** Returns this install's cohort key, creating and persisting one on first use. */
    fun cohortKey(context: Context): String {
        val prefs = context.applicationContext.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
        prefs.getString(KEY_COHORT, null)?.takeIf { it.isNotBlank() }?.let { return it }
        val fresh = UUID.randomUUID().toString()
        prefs.edit().putString(KEY_COHORT, fresh).commit()
        return fresh
    }

    /**
     * FSRS transition for a vocabulary review, mapped onto the same card-state fields the
     * legacy model uses so the existing table and DAO need no schema change.
     */
    fun nextState(
        prev: SrsCardStateEntity?,
        quality: Int,
        nowMs: Long,
        targetRetention: Float
    ): CustomSrsNextSchedule {
        val grade = quality.coerceIn(1, 4)
        // Rows without lastReviewedAt (written before that column existed) are treated as
        // reviewed on their due date, matching the legacy retrievability rule.
        val lastReviewedMs = when {
            prev == null -> nowMs
            prev.lastReviewedAt > 0L -> prev.lastReviewedAt
            else -> prev.nextReviewAt - (prev.stabilityDays.coerceAtLeast(0.1f) * DAY_MS).toLong()
        }
        val elapsedDays = (nowMs - lastReviewedMs).coerceAtLeast(0L).toFloat() / DAY_MS
        val schedule = FsrsScheduler.next(
            previousStability = prev?.stabilityDays,
            previousDifficulty = prev?.difficulty,
            grade = grade,
            elapsedDays = elapsedDays,
            targetRetention = targetRetention
        )
        return CustomSrsNextSchedule(
            stabilityDays = schedule.stabilityDays,
            difficulty = schedule.difficulty,
            retrievabilityNow = schedule.retrievability,
            optimalIntervalDays = schedule.intervalDays,
            lapses = (prev?.lapses ?: 0) + if (grade == 1) 1 else 0
        )
    }
}
