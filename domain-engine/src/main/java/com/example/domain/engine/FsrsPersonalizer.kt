package com.example.domain.engine

import kotlin.math.exp
import kotlin.math.ln

/**
 * On-device FSRS personalisation (7 Dec 2026, Instinct; owner approved 6 Dec
 * 22:42 and asked for a lower start threshold at 22:43). Pure JVM, no network,
 * no I/O: the caller supplies the learner's own review log and persists the result.
 *
 * Staged design (thresholds are the owner-delegated picks):
 *  - under [STAGE1_MIN] reviews: defaults, no fit.
 *  - stage 1 (100+): light fit, 2 parameters (overall initial-stability scale,
 *    stability growth), strongly regularised, blended 35% toward the fit.
 *  - stage 2 (200+): + lapse factor and the hard/easy modifiers, 60% blend.
 *  - stage 3 (400+): + the four initial stabilities separately, 100% of the fit
 *    (still regularised toward defaults).
 * Safety: chronological split (first 70% fit, last 30% held out). The candidate
 * is accepted only if its held-out log-loss beats the CURRENT weights by at least
 * [MIN_GAIN]; otherwise nothing changes. The caller keeps the previous weights
 * for rollback.
 */
object FsrsPersonalizer {
    const val STAGE1_MIN = 100
    const val STAGE2_MIN = 200
    const val STAGE3_MIN = 400
    const val MIN_GAIN = 0.002
    private const val DAY_MS = 86_400_000f

    data class Review(val cardId: String, val timeMs: Long, val grade: Int)

    enum class Stage { NONE, LIGHT, MEDIUM, FULL }

    data class Result(
        val stage: Stage,
        val accepted: Boolean,
        val weights: FsrsWeights,
        val currentHeldOutLoss: Double,
        val candidateHeldOutLoss: Double,
        val reason: String
    )

    fun stageFor(reviewCount: Int): Stage = when {
        reviewCount >= STAGE3_MIN -> Stage.FULL
        reviewCount >= STAGE2_MIN -> Stage.MEDIUM
        reviewCount >= STAGE1_MIN -> Stage.LIGHT
        else -> Stage.NONE
    }

    private fun blend(stage: Stage) = when (stage) {
        Stage.LIGHT -> 0.35
        Stage.MEDIUM -> 0.60
        Stage.FULL -> 1.0
        Stage.NONE -> 0.0
    }

    // Log-multiplier vector -> weights. Index meaning depends on stage.
    private fun toWeights(m: DoubleArray, stage: Stage, base: FsrsWeights): FsrsWeights {
        fun f(v: Float, lm: Double) = (v * exp(lm)).toFloat()
        var w = base
        w = w.copy(growth = f(base.growth, m[1]))
        val scale = m[0]
        if (stage == Stage.FULL) {
            w = w.copy(
                initS1 = f(base.initS1, m[4]), initS2 = f(base.initS2, m[5]),
                initS3 = f(base.initS3, m[6]), initS4 = f(base.initS4, m[7])
            )
        } else {
            w = w.copy(
                initS1 = f(base.initS1, scale), initS2 = f(base.initS2, scale),
                initS3 = f(base.initS3, scale), initS4 = f(base.initS4, scale)
            )
        }
        if (stage != Stage.LIGHT) {
            w = w.copy(
                // 12 Dec 2026: ranges re-based on the FSRS-4.5 parameters (lapseFactor scales the post-lapse
                // stability, default 1; hard w15 0.23, easy w16 2.88).
                lapseFactor = f(base.lapseFactor, m[2]).coerceIn(0.3f, 3.0f),
                hardPenalty = f(base.hardPenalty, m[3] * 0.5).coerceIn(0.05f, 0.95f),
                easyBonus = f(base.easyBonus, m[3] * -0.5).coerceIn(1.1f, 5.0f)
            )
        }
        return w
    }

    private fun activeIdx(stage: Stage): IntArray = when (stage) {
        Stage.LIGHT -> intArrayOf(0, 1)
        Stage.MEDIUM -> intArrayOf(0, 1, 2, 3)
        Stage.FULL -> intArrayOf(1, 2, 3, 4, 5, 6, 7)
        Stage.NONE -> intArrayOf()
    }

    /**
     * Replays the log and returns the mean log-loss of recall predictions
     * (grade >= 2 counts as recalled) over reviews with index >= [scoreFrom].
     * First reviews of a card have no prediction and are skipped.
     */
    fun logLoss(reviews: List<Review>, w: FsrsWeights, scoreFrom: Int = 0): Double {
        val sorted = reviews.sortedBy { it.timeMs }
        val stab = HashMap<String, Float>()
        val diff = HashMap<String, Float>()
        val last = HashMap<String, Long>()
        var sum = 0.0
        var n = 0
        for ((i, r) in sorted.withIndex()) {
            val s = stab[r.cardId]
            val elapsed = if (s == null) 0f else ((r.timeMs - (last[r.cardId] ?: r.timeMs)).coerceAtLeast(0L) / DAY_MS)
            if (s != null && (scoreFrom <= 0 || i >= scoreFrom)) {
                val p = FsrsScheduler.retrievability(s, elapsed).toDouble().coerceIn(0.02, 0.98)
                val y = if (r.grade >= 2) 1.0 else 0.0
                sum += -(y * ln(p) + (1 - y) * ln(1 - p))
                n++
            }
            val nx = FsrsScheduler.next(s, diff[r.cardId], r.grade, elapsed, 0.9f, w)
            stab[r.cardId] = nx.stabilityDays
            diff[r.cardId] = nx.difficulty
            last[r.cardId] = r.timeMs
        }
        return if (n == 0) Double.NaN else sum / n
    }

    fun personalize(reviews: List<Review>, current: FsrsWeights): Result {
        val stage = stageFor(reviews.size)
        if (stage == Stage.NONE) {
            return Result(stage, false, current, Double.NaN, Double.NaN, "under $STAGE1_MIN reviews: defaults kept")
        }
        val sorted = reviews.sortedBy { it.timeMs }
        val split = (sorted.size * 0.7).toInt()
        val idx = activeIdx(stage)
        val lambda = when (stage) { Stage.LIGHT -> 0.05; Stage.MEDIUM -> 0.03; else -> 0.02 }
        val m = DoubleArray(8)
        fun trainLoss(v: DoubleArray): Double {
            val w = toWeights(v, stage, current)
            val l = logLoss(sorted.subList(0, split), w)
            if (l.isNaN()) return Double.MAX_VALUE
            var reg = 0.0
            for (i in idx) reg += v[i] * v[i]
            return l + lambda * reg
        }
        var best = trainLoss(m)
        var step = 0.4
        repeat(5) {
            for (i in idx) {
                for (dir in doubleArrayOf(1.0, -1.0)) {
                    val t = m.copyOf()
                    t[i] = (t[i] + dir * step).coerceIn(-1.2, 1.2)
                    val l = trainLoss(t)
                    if (l < best - 1e-9) { best = l; t.copyInto(m) }
                }
            }
            step *= 0.5
        }
        // Blend toward defaults in log space.
        val a = blend(stage)
        val mb = DoubleArray(8) { m[it] * a }
        val candidate = toWeights(mb, stage, current)
        val curLoss = logLoss(sorted, current, split)
        val candLoss = logLoss(sorted, candidate, split)
        if (curLoss.isNaN() || candLoss.isNaN()) {
            return Result(stage, false, current, curLoss, candLoss, "held-out set has no scoreable reviews")
        }
        val ok = candLoss < curLoss - MIN_GAIN
        return Result(
            stage, ok, if (ok) candidate else current, curLoss, candLoss,
            if (ok) "accepted: held-out log-loss ${"%.4f".format(curLoss)} -> ${"%.4f".format(candLoss)}"
            else "rejected: no held-out gain of $MIN_GAIN (cur ${"%.4f".format(curLoss)}, cand ${"%.4f".format(candLoss)})"
        )
    }
}
