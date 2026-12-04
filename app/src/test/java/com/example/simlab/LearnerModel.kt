package com.example.simlab

import java.util.Random
import kotlin.math.exp
import kotlin.math.ln
import kotlin.math.max
import kotlin.math.min
import kotlin.math.pow
import kotlin.math.sqrt

/** The 12 behavioural archetypes. A learner is a probabilistic MIXTURE of them, not one script. */
enum class Archetype {
    CONSISTENT, PROCRASTINATOR, PERFECTIONIST, FAST_COMPLETER, ANXIOUS_SPEAKER, PASSIVE,
    INDEPENDENT, STRUGGLING, OVERCONFIDENT, FORGETFUL, GOAL_ORIENTED, EASILY_FRUSTRATED
}

/** Splittable seed: child streams are independent of arm so arms see matched randomness. */
fun childSeed(seed: Long, vararg keys: Any): Long {
    var h = seed xor 0x5DEECE66DL
    for (k in keys) h = (h * 1_000_003L) xor k.toString().hashCode().toLong()
    return h
}

fun Random.gauss(mean: Double, sd: Double) = mean + sd * nextGaussian()
fun Random.lognormal(median: Double, sigma: Double) = median * exp(sigma * nextGaussian())
fun Random.beta(a: Double, b: Double): Double {
    fun gamma(k: Double): Double {
        // Marsaglia-Tsang for k >= 1, boost for k < 1.
        if (k < 1.0) return gamma(k + 1.0) * nextDouble().pow(1.0 / k)
        val d = k - 1.0 / 3.0; val c = 1.0 / sqrt(9.0 * d)
        while (true) {
            var x: Double; var v: Double
            do { x = nextGaussian(); v = 1.0 + c * x } while (v <= 0.0)
            v = v * v * v
            val u = nextDouble()
            if (ln(u) < 0.5 * x * x + d - d * v + d * ln(v)) return d * v
        }
    }
    val x = gamma(a); val y = gamma(b)
    return x / (x + y)
}

/** Static identity of a virtual learner. Stable across arms (matched profiles). */
data class LearnerProfile(
    val id: Int,
    val seed: Long,
    val archetypeWeights: Map<Archetype, Double>,
    val capacityMinutes: Double,
    val attendance: Double,
    val memoryRate: Double,      // multiplies true memory tau; >1 = better memory
    val motivation0: Double,
    val frustrationSensitivity: Double,
    val overconfidence: Double,  // 0..1, probability scale of grading a failure as Hard
    val srsShare: Double,        // share of study time spent on vocabulary review
    val wakeHour: Double = 7.5,  // chronotype: awake window used to decide whether a reminder is seen
    val sleepHour: Double = 23.0
) {
    companion object {
        fun generate(id: Int, popSeed: Long): LearnerProfile {
            val r = Random(childSeed(popSeed, "profile", id))
            val raw = Archetype.entries.map { r.beta(0.6, 2.4) }
            val sum = raw.sum()
            val w = Archetype.entries.zip(raw.map { it / sum }).toMap()
            fun a(x: Archetype) = w.getValue(x)
            val capacity = r.lognormal(28.0, 0.5).coerceIn(8.0, 90.0) *
                (1.0 + 0.8 * (a(Archetype.GOAL_ORIENTED) + a(Archetype.CONSISTENT)) - 0.8 * a(Archetype.PASSIVE))
            val attendance = (r.beta(5.0, 2.0) + 0.5 * (a(Archetype.CONSISTENT) - a(Archetype.PROCRASTINATOR))).coerceIn(0.15, 0.99)
            val memory = r.lognormal(1.0, 0.35) * (1.0 - 0.6 * a(Archetype.FORGETFUL)) * (1.0 - 0.4 * a(Archetype.STRUGGLING))
            val motivation = r.gauss(0.55, 0.15).coerceIn(0.1, 0.95)
            return LearnerProfile(
                id, childSeed(popSeed, "learner", id), w,
                capacity.coerceIn(8.0, 120.0), attendance, memory.coerceIn(0.2, 4.0), motivation,
                (0.4 + 2.0 * a(Archetype.EASILY_FRUSTRATED) + a(Archetype.PERFECTIONIST)).coerceIn(0.2, 3.0),
                (a(Archetype.OVERCONFIDENT) * 3.0 + 0.05).coerceIn(0.0, 0.35),
                0.35,
                r.gauss(7.5, 1.0).coerceIn(5.0, 10.0), r.gauss(23.0, 1.2).coerceIn(20.5, 26.0)
            )
        }
    }
}

/**
 * Ground-truth memory trace for one vocabulary item. This is the SIMULATED TRUTH. It is never shown
 * to Sonare. Different functional form from Sonare's power-law scheduler (exponential forgetting,
 * spacing-dependent growth) on purpose.
 */
class TrueTrace(val tau0: Double) {
    companion object {
        /** Truth-model knobs (robustness study). Defaults = registry values. */
        @JvmStatic var failFactor = 0.4
        @JvmStatic var gainSlope = 1.6
    }
    var tau = 0.0            // days; 0 = never learned
    var lastDay = Double.NaN
    var introduced = false
    fun pRecall(nowDay: Double, guess: Double): Double {
        if (!introduced || tau <= 0.0) return guess
        val dt = max(0.0, nowDay - lastDay)
        return guess + (1.0 - guess) * exp(-dt / tau)
    }
    /** One study exposure with retrieval attempt. [learnable] false = negative control (no encoding). */
    fun study(nowDay: Double, success: Boolean, pBefore: Double, learnable: Boolean) {
        if (learnable) {
            tau = if (!introduced) tau0
            else if (success) tau * (1.0 + gainSlope * max(0.0, 1.15 - pBefore))
            else max(tau0 / 2.0, tau * failFactor)
        }
        introduced = true
        lastDay = nowDay
    }
}

/** Dynamic psychological state, changes probabilistically during the run. */
class Dynamics(val p: LearnerProfile) {
    var motivation = p.motivation0
    var frustration = 0.0
    var quit = false
    var quitDay = -1
    fun afterSession(day: Int, successRate: Double, rnd: Random) {
        // Frustration rises when success is below the comfortable zone, falls when above.
        val delta = (0.78 - successRate) * 0.5 * p.frustrationSensitivity
        frustration = (frustration * 0.8 + delta).coerceIn(0.0, 1.0)
        motivation = (motivation + rnd.gauss(0.0, 0.02) - 0.02 * frustration + 0.01 * (successRate - 0.7)).coerceIn(0.02, 0.98)
        val hazard = 0.004 * exp(-5.0 * (motivation - 0.5)) + 0.01 * frustration
        if (rnd.nextDouble() < hazard.coerceIn(0.0, 0.5)) { quit = true; quitDay = day }
    }
    fun skipsDay(rnd: Random, lift: Double = 0.0) = rnd.nextDouble() > ((p.attendance * (0.7 + 0.6 * motivation).coerceIn(0.2, 1.1)) + lift).coerceIn(0.02, 0.99)
}
