package com.example.domain.engine

import android.content.Context
import com.example.data.local.SrsCardStateEntity
import java.util.UUID

/**
 * Scheduling model switch for vocabulary reviews.
 *
 * 3 Dec 2026, Instinct — owner decision: FSRS with per-learner target retention
 * decides review timing for every install ([FSRS_ROLLOUT_PERCENT] = 100). The
 * learning lane's evidence: the legacy law is materially over-optimistic when a
 * learner forgets faster than the assumed curve, and at equal budget it does not
 * beat random order. The cohort machinery stays so the switch can be staged or
 * reversed deliberately, and each install keeps a stable cohort key so a card's
 * history is never re-interpreted mid-stream.
 */
/** How the install schedules reviews: which engine, and the learner's target retention. */
data class SrsSchedulingConfig(
    val useFsrs: Boolean = false,
    val targetRetention: Float = 0.90f,
    /**
     * Short-session recall floor (3 Dec 2026, Instinct; SHSVL candidate spec,
     * model-only, weak-to-medium evidence): for sessions under 15 minutes, rank
     * scheduled cards by recall probability and defer cards below this recall
     * floor to the end. NULL = OFF (default). The SHSVL lane is sweeping floors
     * above 0.6 next — do not hard-code a value until that sweep lands.
     */
    val shortSessionRecallFloor: Float? = null
)

object VocabularySrsRollout {
    /** Percent of installs (0–100) that use FSRS for vocabulary review. 100 since 3 Dec 2026 (owner decision). */
    const val FSRS_ROLLOUT_PERCENT = 100

    private const val PREFS_NAME = "vocab_srs_rollout"
    private const val KEY_COHORT = "cohort_key"
    private const val DAY_MS = 86_400_000L

    fun usesFsrs(cohortKey: String, rolloutPercent: Int = FSRS_ROLLOUT_PERCENT): Boolean {
        if (cohortKey.isBlank() || rolloutPercent <= 0) return false
        if (rolloutPercent >= 100) return true
        return bucket(cohortKey) < rolloutPercent
    }

    /** String.hashCode is specified by the JVM, so the bucket is stable across launches. */
    fun bucket(cohortKey: String): Int = (cohortKey.hashCode() and Int.MAX_VALUE) % 100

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
