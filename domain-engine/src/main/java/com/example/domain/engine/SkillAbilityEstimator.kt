package com.example.domain.engine

import com.example.domain.model.C1SkillDomain
import kotlin.math.abs
import kotlin.math.exp
import kotlin.math.pow
import kotlin.math.sqrt

/**
 * Per-skill ability estimate with an honest uncertainty (12 Dec 2026, engine audit follow-up).
 *
 * Before this, a skill's level was the plain mean of its last 8 scores: an AI rubric score counted the same as an
 * objectively marked answer, a result from two months ago the same as yesterday's, and the plan could not tell a
 * measured weakness from noise. The estimator is a precision-weighted Bayesian mean:
 *  - every observation is weighted by how trustworthy its marking is ([reliabilityOf]), the evaluator's own
 *    confidence, and recency (half-life [HALF_LIFE_DAYS] days);
 *  - a weak prior ([PRIOR_MEAN], weight [PRIOR_WEIGHT]) keeps one lucky or unlucky result from deciding a level;
 *  - the standard error uses the weighted spread of the learner's own results and the Kish effective sample size,
 *    so five consistent results give a narrow range and five scattered ones a wide range.
 * [SkillAbility.probabilityBelow] is what the planner uses: target a skill in proportion to how sure we are that it
 * is below target, and measure skills we are unsure about. Pure JVM, no Android.
 */
object SkillAbilityEstimator {
    const val HALF_LIFE_DAYS = 21.0
    const val PRIOR_MEAN = 60.0
    const val PRIOR_WEIGHT = 1.5
    const val PRIOR_SD = 20.0
    /** No skill is assumed to be measured more precisely than this per observation. */
    const val MIN_SD = 8.0
    private const val DAY_MS = 86_400_000.0

    /** One scored result. [scorePercent] 0..100, [confidence] the evaluator's own 0..1. */
    data class Observation(
        val skill: C1SkillDomain,
        val scorePercent: Int,
        val confidence: Float,
        val createdAt: Long,
        val taskType: String,
        val evaluatorVersion: String
    )

    /**
     * How far a result can be trusted as a measurement. Objective answer checks are 1.0; model-graded free production
     * (writing, speaking rubrics) 0.6, since the score itself is a model's judgement; self-ratings 0.35.
     */
    fun reliabilityOf(taskType: String, evaluatorVersion: String): Double {
        val t = taskType.uppercase()
        val e = evaluatorVersion.lowercase()
        return when {
            "SELF" in t || "self" in e -> 0.35
            "gemini" in e || "llm" in e || e.startsWith("ai") || "rubric" in e -> 0.6
            else -> 1.0
        }
    }

    fun estimate(observations: List<Observation>, nowMs: Long): Map<C1SkillDomain, SkillAbility> =
        observations.groupBy { it.skill }.mapValues { (skill, obs) -> estimateOne(skill, obs, nowMs) }

    fun estimateOne(skill: C1SkillDomain, obs: List<Observation>, nowMs: Long): SkillAbility {
        val weighted = obs.map { o ->
            val ageDays = ((nowMs - o.createdAt).coerceAtLeast(0L)) / DAY_MS
            val recency = 0.5.pow(ageDays / HALF_LIFE_DAYS)
            val w = reliabilityOf(o.taskType, o.evaluatorVersion) * o.confidence.toDouble().coerceIn(0.2, 1.0) * recency
            o.scorePercent.coerceIn(0, 100).toDouble() to w
        }
        val sumW = weighted.sumOf { it.second }
        // 12 Dec 2026: the prior centre comes from the learner's own earlier diagnosis where one exists (LearnerPriors).
        val priorMean = LearnerPriors.priorMean(skill)
        val mean = (PRIOR_WEIGHT * priorMean + weighted.sumOf { it.first * it.second }) / (PRIOR_WEIGHT + sumW)
        val spread = (weighted.sumOf { it.second * (it.first - mean).pow(2) } + PRIOR_WEIGHT * PRIOR_SD.pow(2)) /
            (sumW + PRIOR_WEIGHT)
        val sd = sqrt(spread).coerceAtLeast(MIN_SD)
        val sumW2 = weighted.sumOf { it.second * it.second }
        val effectiveN = (if (sumW2 > 0.0) sumW * sumW / sumW2 else 0.0) + PRIOR_WEIGHT
        val se = sd / sqrt(effectiveN)
        return SkillAbility(skill, mean, se, obs.size, effectiveN, obs.maxOfOrNull { it.createdAt })
    }

    /**
     * Whether today's new real material should lean to listening (podcast and video transcripts) rather than reading
     * (12 Dec 2026). The weekday rhythm still decides when there is no evidence; with estimates for both skills, the one
     * more likely to be below [target] wins, so over the weeks new content follows the learner's measured need.
     */
    fun prefersListening(
        abilities: Map<C1SkillDomain, SkillAbility>,
        weekdayFocusIsListening: Boolean,
        target: Double = 72.0,
        margin: Double = 0.1
    ): Boolean {
        val listening = abilities[C1SkillDomain.LISTENING]?.probabilityBelow(target)
        val reading = abilities[C1SkillDomain.READING]?.probabilityBelow(target)
        return when {
            listening == null && reading == null -> weekdayFocusIsListening
            listening == null -> weekdayFocusIsListening && reading!! < 0.5 // measure listening on its day unless reading is weak
            reading == null -> weekdayFocusIsListening || listening >= 0.5
            listening > reading + margin -> true
            reading > listening + margin -> false
            else -> weekdayFocusIsListening
        }
    }

    /** Standard normal CDF (Abramowitz-Stegun 7.1.26, |error| < 1.5e-7). */
    fun normalCdf(z: Double): Double {
        val t = 1.0 / (1.0 + 0.3275911 * abs(z) / sqrt(2.0))
        val y = 1.0 - (((((1.061405429 * t - 1.453152027) * t) + 1.421413741) * t - 0.284496736) * t + 0.254829592) *
            t * exp(-z * z / 2.0)
        return if (z >= 0) 0.5 * (1.0 + y) else 0.5 * (1.0 - y)
    }
}

/** A skill's estimated score (0..100 scale) and its standard error. */
data class SkillAbility(
    val skill: C1SkillDomain,
    val mean: Double,
    val standardError: Double,
    val observationCount: Int,
    val effectiveN: Double,
    val lastObservedAt: Long?
) {
    /** 80 % credible range. */
    val low: Double get() = (mean - 1.2816 * standardError).coerceIn(0.0, 100.0)
    val high: Double get() = (mean + 1.2816 * standardError).coerceIn(0.0, 100.0)

    fun probabilityBelow(target: Double): Double =
        SkillAbilityEstimator.normalCdf((target - mean) / standardError.coerceAtLeast(1e-6))
}
