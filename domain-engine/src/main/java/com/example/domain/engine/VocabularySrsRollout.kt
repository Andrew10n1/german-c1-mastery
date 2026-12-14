package com.example.domain.engine

import android.content.Context
import com.example.data.local.SrsCardStateEntity
import com.example.domain.model.C1SkillDomain
import java.security.MessageDigest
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
     * Short-session recall floor (4 Dec 2026, Instinct; SHSVL floor sweep,
     * model-only, real FSRS code, robust in all 12 time/memory cells, worst
     * case -0.5 with CI spanning 0; covered by the owner's low-time approval
     * 23:29; threshold updated to 25 min per release spec v1 item 3, 4 Dec 2026):
     * for sessions under 25 minutes, rank scheduled cards by recall
     * probability and defer cards below this recall floor to the end.
     * NULL = off; the sweep's 0.7 is the default, still a config parameter.
     */
    val shortSessionRecallFloor: Float? = 0.7f,
    /** FSRS weights (7 Dec 2026): defaults, or fitted by [FsrsPersonalizer] from the learner's own log. */
    val weights: FsrsWeights = FsrsWeights.DEFAULT,
    /** Called after each vocabulary review so the personalisation log can grow (null = off). */
    val reviewObserver: ((cardId: String, timeMs: Long, grade: Int) -> Unit)? = null,
    /** Planner score weights (10 Dec 2026): defaults, or tuned by [PlannerWeightTuner] from the learner's outcomes. */
    val plannerWeights: PlannerWeights = PlannerWeights.DEFAULT,
    /** Called with the features of every plan the planner builds, so the outcome loop can log it (null = off). */
    val planObserver: ((timeMs: Long, features: Map<C1SkillDomain, SkillFeatures>) -> Unit)? = null,
    /** Card ids suspended as leeches (10 Dec 2026, [LeechStore]); they stay out of the due queue and the vocabulary pool. */
    val suspendedCardIds: () -> Set<String> = { emptySet() },
    /** Grammar patterns due now in the pattern FSRS queue (12 Dec 2026, [GrammarDueQueue]); the daily probe serves them first. */
    val dueGrammarPatternIds: () -> Set<String> = { emptySet() },
    /** Called after each answered probe that trains a grammar pattern, so the pattern's FSRS card is reviewed (null = off). */
    val grammarPatternObserver: ((patternId: String, correct: Boolean, timeMs: Long) -> Unit)? = null,
    /** Measured difficulty per item group (12 Dec 2026, [ItemDifficultyCalibrator]); empty = hand-set tiers. */
    val itemDifficultyGroups: () -> Map<String, ItemDifficultyCalibrator.GroupState> = { emptyMap() },
    /** Called with each scored quiz answer: group key, the model's expected P(correct), and the outcome (null = off). */
    val itemAnswerObserver: ((groupKey: String, expectedCorrect: Float, correct: Boolean) -> Unit)? = null,
    /** Native-speed clips the planner may schedule as the "Echtes Tempo" step (14 Dec 2026); empty = the step is off. */
    val tempoClips: () -> List<TempoClipCandidate> = { emptyList() }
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

    /**
     * Stable, collision-resistant card id for content-addressed SRS cards
     * (e.g. pronunciation lines). String.hashCode is stable but NOT injective:
     * two different lines could share one card and corrupt each other's
     * schedule (5 Dec 2026 audit). Pure JVM, unit-testable.
     */
    fun contentAddressedCardId(prefix: String, content: String): String {
        val digest = MessageDigest.getInstance("SHA-256").digest(content.toByteArray(Charsets.UTF_8))
        return prefix + digest.joinToString("") { "%02x".format(it) }.take(24)
    }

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
        targetRetention: Float,
        weights: FsrsWeights = FsrsWeights.DEFAULT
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
            targetRetention = targetRetention,
            weights = weights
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
