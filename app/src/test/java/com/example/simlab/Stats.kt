package com.example.simlab

import java.util.Random

data class PairedResult(val metric: String, val arm: Arm, val baseline: Arm, val meanDiff: Double,
                        val ciLow: Double, val ciHigh: Double, val shareBaselineBetter: Double, val n: Int)

object Stats {
    /** Paired difference (baseline minus arm) with seeded percentile bootstrap over learners. Learners are NOT independent humans: they are seeded draws from one assumed population. */
    fun paired(metric: String, baseline: Arm, arm: Arm, base: List<Double>, other: List<Double>, seed: Long = 1L, boots: Int = 2000): PairedResult {
        require(base.size == other.size && base.isNotEmpty())
        val d = base.indices.map { base[it] - other[it] }
        val rnd = Random(seed)
        val means = DoubleArray(boots) { var s = 0.0; repeat(d.size) { s += d[rnd.nextInt(d.size)] }; s / d.size }
        means.sort()
        val share = d.count { it > 0 }.toDouble() / d.size
        return PairedResult(metric, arm, baseline, d.average(), means[(boots * 0.025).toInt()], means[(boots * 0.975).toInt() - 1], share, d.size)
    }
}

object Report {
    fun csv(outcomes: List<LearnerOutcome>): String =
        "arm,learner_id,immediate_true_recall,immediate_test,delayed_test,est_mae,est_bias,reviews,active_days,quit,introduced\n" +
            outcomes.joinToString("\n") {
                listOf(it.arm, it.learnerId, f(it.immediateTrueRecall), f(it.immediateTestScore), f(it.delayedTestScore),
                    it.estimationMae?.let(::f) ?: "", it.estimationBias?.let(::f) ?: "", it.reviews, it.activeDays, it.quit, it.introducedItems).joinToString(",")
            }
    private fun f(x: Double) = "%.4f".format(java.util.Locale.ROOT, x)
}
