package com.example.domain.engine

import com.example.data.local.LearningObservationEntity
import com.example.domain.model.C1SkillDomain
import kotlin.math.exp
import kotlin.math.roundToInt

/**
 * Lightweight per-skill mastery tracker (approved 2026-12-03, Instinct; layer 2 of
 * the scheduling decision: FSRS decides REVIEW timing, this tracker NEVER does -
 * it only drives the progress display and the daily plan).
 *
 * A time-aware exponential moving average over scored observations per skill.
 * Window averages (see [LearnerEvidenceEngine]) are blind to ordering inside the
 * window: a learner who rebounded last week and one who collapsed last week can
 * show the same 7-day average. The EMA weights by recency, so the displayed
 * mastery follows where the learner is NOW, and a short half-life reacts to
 * slumps within days instead of weeks.
 */
object SkillMasteryTracker {

    private const val DAY_MS = 86_400_000L
    private const val LN2 = 0.6931471805599453

    /** EMA half-life for the mastery estimate, in days. */
    const val HALF_LIFE_DAYS = 5.0

    /** Faster EMA used only for the trend comparison. */
    private const val TREND_HALF_LIFE_DAYS = 1.5

    /** Mastery points between fast and slow EMA before a trend is declared. */
    private const val TREND_THRESHOLD_POINTS = 3.0

    /** Confidence denominator: effective observations for ~67% confidence. */
    private const val CONFIDENCE_OBS_SCALE = 4.0

    enum class Trend { IMPROVING, STABLE, DECLINING }

    data class SkillMastery(
        val skill: C1SkillDomain,
        /** Time-decayed mastery estimate, 0-100. Null with no valid observations. */
        val mastery: Int?,
        /** 0..1, grows with the effective (decay-weighted) observation count. */
        val confidence: Double,
        /** Number of valid scored observations behind the estimate. */
        val observations: Int,
        val trend: Trend,
        /** createdAt of the newest scored observation, null when none. */
        val lastObservedAt: Long?
    )

    /**
     * Fold all valid scored observations into one mastery value per skill.
     * Observations are processed oldest-first; alpha grows with the gap since the
     * previous observation so irregularly spaced practice still decays correctly.
     */
    fun update(
        observations: List<LearningObservationEntity>,
        nowMillis: Long,
        halfLifeDays: Double = HALF_LIFE_DAYS
    ): Map<C1SkillDomain, SkillMastery> {
        val valid = observations
            .filter { it.isValid && it.scorePercent != null }
            .sortedBy { it.createdAt }
        val result = LinkedHashMap<C1SkillDomain, SkillMastery>()
        for (skill in C1SkillDomain.entries) {
            val obs = valid.filter { LearnerEvidenceEngine.skillOf(it) == skill }
            if (obs.isEmpty()) continue
            var ema = obs.first().scorePercent!!.toDouble()
            var trendEma = ema
            var prevAt = obs.first().createdAt
            var effectiveN = 1.0
            for (i in 1 until obs.size) {
                val o = obs[i]
                val gapDays = ((o.createdAt - prevAt).coerceAtLeast(0L)).toDouble() / DAY_MS
                val alpha = 1.0 - exp(-LN2 * gapDays / halfLifeDays)
                val trendAlpha = 1.0 - exp(-LN2 * gapDays / TREND_HALF_LIFE_DAYS)
                val score = o.scorePercent!!.toDouble()
                ema = alpha * score + (1 - alpha) * ema
                trendEma = trendAlpha * score + (1 - trendAlpha) * trendEma
                // Decay the accumulated evidence by the same recency weight, then add this obs.
                effectiveN = effectiveN * (1 - alpha) + 1.0
                prevAt = o.createdAt
            }
            // Stale evidence decays toward the present as well.
            val staleDays = ((nowMillis - prevAt).coerceAtLeast(0L)).toDouble() / DAY_MS
            val staleFactor = exp(-LN2 * staleDays / halfLifeDays)
            val confidence = ((effectiveN * staleFactor) / ((effectiveN * staleFactor) + CONFIDENCE_OBS_SCALE))
                .coerceIn(0.0, 1.0)
            val trend = when {
                obs.size < 2 -> Trend.STABLE
                trendEma - ema > TREND_THRESHOLD_POINTS -> Trend.IMPROVING
                ema - trendEma > TREND_THRESHOLD_POINTS -> Trend.DECLINING
                else -> Trend.STABLE
            }
            result[skill] = SkillMastery(
                skill = skill,
                mastery = ema.roundToInt().coerceIn(0, 100),
                confidence = confidence,
                observations = obs.size,
                trend = trend,
                lastObservedAt = obs.last().createdAt
            )
        }
        return result
    }

    /** 0..1 penalty for the plan's mastery-adjusted priority: weak+confident = high. */
    fun weaknessWeight(mastery: SkillMastery): Double {
        val m = mastery.mastery ?: return 0.0
        return ((100 - m) / 100.0) * mastery.confidence
    }
}
