package com.example.simlab

import com.example.domain.engine.PlacementEngine
import com.example.domain.model.C1Pillar
import org.junit.Assert.assertTrue
import org.junit.Test
import java.io.File
import kotlin.math.exp
import kotlin.math.sqrt
import kotlin.random.Random

/**
 * Accuracy of the REAL PlacementEngine.score against simulated true pillar mastery.
 * MODEL-ONLY: response model P(correct)=0.25+0.75*logistic((mastery-20*tier)/12) is an assumption; tier band = 20*tier matches the engine's own scale.
 */
class PlacementSimTest {
    private val loc = java.util.Locale.ROOT
    private val out get() = File(System.getProperty("shsvl.out") ?: "build/shsvl").apply { mkdirs() }

    @Test fun placementAccuracy() {
        val sb = StringBuilder("items_per_pillar,tier_policy,true_mastery_band,n,mean_estimate,bias,rmse,rank_corr_with_truth,share_calibrated\n")
        val rnd = Random(5150)
        for (n in listOf(2, 3, 4, 6)) for (policy in listOf("fixed_tier3", "random_1to5", "adaptive_nearest")) {
            val rows = ArrayList<Triple<Double, Double, Boolean>>() // true, est, calibrated
            repeat(1500) {
                val truth = 20.0 + 75.0 * rnd.nextDouble()
                val answers = ArrayList<PlacementEngine.PlacementAnswer>()
                for (pillar in C1Pillar.entries) {
                    // each pillar gets its own true mastery near the learner's overall level
                    val pm = (truth + 8 * (rnd.nextDouble() * 2 - 1)).coerceIn(15.0, 98.0)
                    var estGuess = 50.0
                    for (i in 0 until n) {
                        val tier = when (policy) { "fixed_tier3" -> 3; "random_1to5" -> 1 + rnd.nextInt(5); else -> (estGuess / 20.0).toInt().coerceIn(1, 5) }
                        val p = 0.25 + 0.75 / (1.0 + exp(-(pm - 20.0 * tier) / 12.0))
                        val ok = rnd.nextDouble() < p
                        answers.add(PlacementEngine.PlacementAnswer("i", pillar, tier, ok))
                        estGuess += if (ok) 8.0 else -8.0
                    }
                }
                val r = PlacementEngine.score(answers)
                // compare pillar-level: use mean of true pillar masteries is unknown here, so compare overall to learner truth
                rows.add(Triple(truth, r.overallGrammarMastery.toDouble(), r.calibrated))
            }
            fun rep(label: String, sel: List<Triple<Double, Double, Boolean>>) {
                val bias = sel.map { it.second - it.first }.average()
                val rmse = sqrt(sel.map { (it.second - it.first) * (it.second - it.first) }.average())
                val mt = sel.map { it.first }.average(); val me = sel.map { it.second }.average()
                val cov = sel.sumOf { (it.first - mt) * (it.second - me) }
                val corr = cov / sqrt(sel.sumOf { (it.first - mt) * (it.first - mt) } * sel.sumOf { (it.second - me) * (it.second - me) })
                sb.append("$n,$policy,$label,${sel.size},%.1f,%.1f,%.1f,%.3f,%.2f\n".format(loc, me, bias, rmse, corr, sel.count { it.third }.toDouble() / sel.size))
            }
            rep("ALL(20-95)", rows)
            rep("low(20-45)", rows.filter { it.first < 45 })
            rep("mid(45-70)", rows.filter { it.first in 45.0..70.0 })
            rep("high(70-95)", rows.filter { it.first > 70 })
        }
        File(out, "placement_accuracy.csv").writeText(sb.toString()); println(sb)
        assertTrue(sb.lines().size > 20)
    }

    /** Prototype only (not production code): grid posterior mean with a normal prior. */
    private fun eap(ans: List<Pair<Int, Boolean>>, scale: Double): Double {
        var num = 0.0; var den = 0.0
        var m = 15.0
        while (m <= 98.0) {
            var lp = -0.5 * ((m - 50.0) / 22.0) * ((m - 50.0) / 22.0)
            for ((t, ok) in ans) { val p = 0.25 + 0.75 / (1.0 + exp(-(m - 20.0 * t) / scale)); lp += Math.log(if (ok) p else 1 - p) }
            val w = exp(lp); num += w * m; den += w; m += 1.0
        }
        return num / den
    }

    @Test fun placementPrototypeEap() {
        val sb = StringBuilder("design,estimator_scale_assumed,true_band,n,bias,rmse,rank_corr\n")
        val rnd = Random(77)
        val designs = mapOf("bank_like_tiers2to4_x2.4items" to listOf(2, 3, 4, 3), "widened_tiers1to5_x4" to listOf(1, 2, 3, 4, 5).let { listOf(2, 3, 4, 5) }, "widened_tiers1to5_x6" to listOf(1, 2, 3, 4, 5, 3))
        for ((name, tiers) in designs) for (scale in listOf(12.0, 20.0)) {
            val rows = ArrayList<Pair<Double, Double>>()
            repeat(1500) {
                val truth = 20.0 + 75.0 * rnd.nextDouble(); var sum = 0.0
                for (pillar in C1Pillar.entries) {
                    val pm = (truth + 8 * (rnd.nextDouble() * 2 - 1)).coerceIn(15.0, 98.0)
                    val ans = tiers.map { t -> t to (rnd.nextDouble() < 0.25 + 0.75 / (1.0 + exp(-(pm - 20.0 * t) / 12.0))) }
                    sum += eap(ans, scale)
                }
                rows.add(truth to sum / C1Pillar.entries.size)
            }
            fun rep(label: String, sel: List<Pair<Double, Double>>) {
                val bias = sel.map { it.second - it.first }.average(); val rmse = sqrt(sel.map { (it.second - it.first) * (it.second - it.first) }.average())
                val mt = sel.map { it.first }.average(); val me = sel.map { it.second }.average()
                val corr = sel.sumOf { (it.first - mt) * (it.second - me) } / sqrt(sel.sumOf { (it.first - mt) * (it.first - mt) } * sel.sumOf { (it.second - me) * (it.second - me) })
                sb.append("$name,$scale,$label,${sel.size},%.1f,%.1f,%.3f\n".format(loc, bias, rmse, corr))
            }
            rep("ALL", rows); rep("low(20-45)", rows.filter { it.first < 45 }); rep("mid(45-70)", rows.filter { it.first in 45.0..70.0 }); rep("high(70-95)", rows.filter { it.first > 70 })
        }
        File(out, "placement_prototype_eap.csv").writeText(sb.toString()); println(sb)
        assertTrue(sb.lines().size > 10)
    }
}
