package com.example.domain.engine

import kotlin.math.abs
import kotlin.math.exp
import kotlin.math.ln

/** One vocabulary review: which card, when, and the 1..4 grade (1 = Again). */
data class ReviewEvent(val cardId: String, val epochMs: Long, val grade: Int)

data class FsrsFitResult(
    val params: FsrsParams,
    /** True when the fitted params replace the defaults. False means defaults were kept. */
    val accepted: Boolean,
    val reason: String,
    val reviewCount: Int,
    val predictionCount: Int,
    val holdoutLogLossDefault: Double?,
    val holdoutLogLossFitted: Double?
)

/**
 * Derivative-free per-learner fit of the [FsrsParams] weights on the learner's own review log.
 * Pure JVM, deterministic, bounded work (see [maxEvaluations]), suitable for a background job.
 *
 * Guards (learning-lane report: about 2,000 reviews per learner for a reliable fit):
 *  - fewer than [MIN_REVIEWS] reviews: keep the defaults;
 *  - the last [HOLDOUT_SHARE] of predictions (by time) is never used for fitting; the fit is only
 *    accepted if it beats the defaults on that holdout by [MIN_HOLDOUT_GAIN] log-loss;
 *  - every weight stays within a factor of [BOUND_FACTOR] of its default;
 *  - a small ridge pull toward the defaults in log space.
 * The target retention is NOT fitted (SHSVL: it is a workload dial, keep 0.90).
 */
object FsrsFitter {
    const val MIN_REVIEWS = 2_000
    const val HOLDOUT_SHARE = 0.2
    const val MIN_HOLDOUT_GAIN = 0.002
    const val BOUND_FACTOR = 4.0
    private const val RIDGE = 0.002
    private const val DAY_MS = 86_400_000f
    private val STEPS = doubleArrayOf(0.35, 0.18, 0.09, 0.04)

    private data class Prediction(val retrievability: Float, val recalled: Boolean, val atMs: Long)

    /** Replays all cards under [params]; returns one prediction per non-first review. */
    private fun replay(byCard: Collection<List<ReviewEvent>>, params: FsrsParams): List<Prediction> {
        val out = ArrayList<Prediction>(1024)
        for (events in byCard) {
            var s: Float? = null
            var d: Float? = null
            var lastMs = 0L
            for (e in events) {
                val g = e.grade.coerceIn(1, 4)
                if (s != null) {
                    val elapsed = ((e.epochMs - lastMs).coerceAtLeast(0L)) / DAY_MS
                    out += Prediction(FsrsScheduler.retrievability(s, elapsed), g >= 2, e.epochMs)
                }
                val elapsedDays = if (s == null) 0f else ((e.epochMs - lastMs).coerceAtLeast(0L)) / DAY_MS
                val n = FsrsScheduler.next(s, d, g, elapsedDays, 0.9f, params)
                s = n.stabilityDays
                d = n.difficulty
                lastMs = e.epochMs
            }
        }
        return out
    }

    private fun logLoss(p: List<Prediction>): Double {
        if (p.isEmpty()) return Double.NaN
        var sum = 0.0
        for (x in p) {
            val r = x.retrievability.toDouble().coerceIn(0.001, 0.999)
            sum += if (x.recalled) -ln(r) else -ln(1 - r)
        }
        return sum / p.size
    }

    private fun group(events: List<ReviewEvent>): List<List<ReviewEvent>> =
        events.groupBy { it.cardId }.values.map { it.sortedBy { e -> e.epochMs } }

    private fun regularised(v: DoubleArray, base: DoubleArray, loss: Double): Double {
        var pen = 0.0
        for (i in v.indices) { val z = ln(v[i] / base[i]); pen += z * z }
        return loss + RIDGE * pen
    }

    /** Mean log-loss of [params] over the whole log (lower is better). NaN without predictions. */
    fun logLossOf(events: List<ReviewEvent>, params: FsrsParams): Double =
        logLoss(replay(group(events), params))

    fun fit(events: List<ReviewEvent>, maxEvaluations: Int = 400): FsrsFitResult {
        val defaults = FsrsParams.DEFAULT
        val byCard = group(events)
        if (events.size < MIN_REVIEWS) {
            return FsrsFitResult(defaults, false, "only ${events.size} reviews, need $MIN_REVIEWS", events.size, 0, null, null)
        }
        val base = defaults.toVector().map { it.toDouble() }.toDoubleArray()
        val allPred = replay(byCard, defaults)
        if (allPred.size < 200) {
            return FsrsFitResult(defaults, false, "too few repeat reviews (${allPred.size})", events.size, allPred.size, null, null)
        }
        val cutoffMs = allPred.map { it.atMs }.sorted()[((allPred.size) * (1 - HOLDOUT_SHARE)).toInt().coerceAtMost(allPred.size - 1)]

        fun trainLoss(v: DoubleArray): Double {
            val params = FsrsParams.fromVector(FloatArray(v.size) { v[it].toFloat() })
            val train = replay(byCard, params).filter { it.atMs < cutoffMs }
            return regularised(v, base, logLoss(train))
        }

        val lo = DoubleArray(base.size) { base[it] / BOUND_FACTOR }
        val hi = DoubleArray(base.size) { base[it] * BOUND_FACTOR }
        var cur = base.copyOf()
        var curLoss = trainLoss(cur)
        var evals = 1
        outer@ for (step in STEPS) {
            var improved = true
            var sweeps = 0
            while (improved && sweeps < 3) {
                improved = false; sweeps++
                for (i in cur.indices) {
                    for (dir in doubleArrayOf(1.0, -1.0)) {
                        if (evals >= maxEvaluations) break@outer
                        val cand = cur.copyOf()
                        cand[i] = (cand[i] * exp(dir * step)).coerceIn(lo[i], hi[i])
                        if (abs(cand[i] - cur[i]) < 1e-9) continue
                        val l = trainLoss(cand); evals++
                        if (l < curLoss - 1e-6) { cur = cand; curLoss = l; improved = true; break }
                    }
                }
            }
        }

        val fitted = FsrsParams.fromVector(FloatArray(cur.size) { cur[it].toFloat() })
        val holdDefault = logLoss(allPred.filter { it.atMs >= cutoffMs })
        val holdFitted = logLoss(replay(byCard, fitted).filter { it.atMs >= cutoffMs })
        val ok = holdFitted.isFinite() && holdDefault - holdFitted >= MIN_HOLDOUT_GAIN
        return FsrsFitResult(
            if (ok) fitted else defaults, ok,
            if (ok) "holdout log-loss ${"%.4f".format(holdDefault)} -> ${"%.4f".format(holdFitted)}"
            else "holdout gain below $MIN_HOLDOUT_GAIN, kept defaults",
            events.size, allPred.size, holdDefault, holdFitted
        )
    }
}
