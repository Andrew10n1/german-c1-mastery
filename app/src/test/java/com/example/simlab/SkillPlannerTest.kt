package com.example.simlab

import com.example.domain.engine.DailySessionPlanner
import com.example.domain.engine.PlannerInput
import com.example.domain.engine.SessionDuration
import com.example.domain.engine.SessionPhase
import com.example.domain.engine.SessionProfile
import com.example.domain.model.C1SkillDomain
import org.junit.Assert.assertTrue
import org.junit.Test
import java.io.File
import kotlin.math.exp
import kotlin.random.Random

/**
 * Per-skill study: the REAL DailySessionPlanner (primarySkill, profileForSkill, phaseBudgets) drives time per phase for
 * simulated learners. MODEL-ONLY assumptions (not data): phase-to-skill mapping, saturating dose-response per skill per day
 * (time constant 8 min), transfer 0.15 between related skills, skill decay 0.15 percent per day, noisy evidence.
 */
class SkillPlannerTest {
    private val loc = java.util.Locale.ROOT
    private val out get() = File(System.getProperty("shsvl.out") ?: "build/shsvl").apply { mkdirs() }
    private val SK = listOf(C1SkillDomain.LISTENING, C1SkillDomain.READING, C1SkillDomain.SPEAKING, C1SkillDomain.WRITING, C1SkillDomain.GRAMMAR, C1SkillDomain.VOCABULARY)
    private val TRANSFER = mapOf(
        C1SkillDomain.READING to C1SkillDomain.VOCABULARY, C1SkillDomain.VOCABULARY to C1SkillDomain.READING,
        C1SkillDomain.LISTENING to C1SkillDomain.SPEAKING, C1SkillDomain.SPEAKING to C1SkillDomain.LISTENING,
        C1SkillDomain.WRITING to C1SkillDomain.GRAMMAR, C1SkillDomain.GRAMMAR to C1SkillDomain.WRITING)

    enum class PArm { FIXED_BALANCED, WEEKDAY_ROTATION, ADAPTIVE_REAL, ADAPTIVE_CAP3, ADAPTIVE_ORACLE, RELATIVE_WEAKNESS, RELATIVE_CAP3 }

    /** Phase minutes -> skill minutes (assumption). */
    private fun skillMinutes(b: Map<SessionPhase, Int>, profile: SessionProfile): Map<C1SkillDomain, Double> {
        val m = SK.associateWith { 0.0 }.toMutableMap()
        fun add(s: C1SkillDomain, v: Double) { m[s] = m.getValue(s) + v }
        val prodSpeak = when (profile) { SessionProfile.SPEAKING -> 0.8; SessionProfile.WRITING -> 0.2; else -> 0.5 }
        for ((ph, min) in b) { val x = min.toDouble(); when (ph) {
            SessionPhase.DISCOVER -> { add(C1SkillDomain.READING, x / 2); add(C1SkillDomain.LISTENING, x / 2) }
            SessionPhase.INPUT -> add(C1SkillDomain.READING, x)
            SessionPhase.LANGUAGE -> { add(C1SkillDomain.GRAMMAR, x / 2); add(C1SkillDomain.VOCABULARY, x / 2) }
            SessionPhase.LISTEN -> add(C1SkillDomain.LISTENING, x)
            SessionPhase.PRODUCE -> { add(C1SkillDomain.SPEAKING, x * prodSpeak); add(C1SkillDomain.WRITING, x * (1 - prodSpeak)) }
            SessionPhase.REFINE -> { add(C1SkillDomain.WRITING, x / 2); add(C1SkillDomain.GRAMMAR, x / 2) }
            SessionPhase.RETAIN -> add(C1SkillDomain.VOCABULARY, x)
        } }
        return m
    }

    class Res(val mean: Double, val min: Double)

    private fun run(arm: PArm, p: LearnerProfile, days: Int, fixedMinutes: Int?, forceAttend: Boolean, seed: Long, inputUplift: Double = 1.0, prodUplift: Double = 1.0): Res {
        val r = Random(seed * 7919 + p.id)
        val level = SK.associateWith { (0.35 + 0.14 * (r.nextDouble() + r.nextDouble() - 1.0) * 1.7 + (if (r.nextDouble() < 0.25) -0.15 else 0.0)).coerceIn(0.05, 0.9) }.toMutableMap()
        val est = level.toMutableMap(); var obsDays = 0
        var overrideDays = 0
        for (d in 0 until days) {
            if (d % 7 == 0) overrideDays = 0
            val dow = d % 7 + 1 // Calendar: SUNDAY=1
            val weekly = SessionProfile.forWeekday(dow)
            // evidence update (every day the learner is active)
            val active = forceAttend || r.nextDouble() < p.attendance
            if (active) {
                for (s in SK) est[s] = if (obsDays == 0) (level.getValue(s) + 0.10 * (r.nextDouble() * 2 - 1)) else 0.7 * est.getValue(s) + 0.3 * (level.getValue(s) + 0.10 * (r.nextDouble() * 2 - 1) * 1.7)
                obsDays++
                val minutes = (fixedMinutes ?: p.capacityMinutes.toInt()).coerceIn(1, 60)
                val basis = if (arm == PArm.ADAPTIVE_ORACLE) level else est
                val rel = arm == PArm.RELATIVE_WEAKNESS || arm == PArm.RELATIVE_CAP3
                val lo = basis.values.min(); val hi = basis.values.max()
                val input = PlannerInput(duration = SessionDuration.fromMinutes(minutes), targetMinutes = minutes, weeklyProfile = weekly,
                    weaknessScores = SK.associateWith { if (rel) (if (hi - lo < 1e-6) 0f else ((hi - basis.getValue(it)) / (hi - lo)).toFloat()) else (1f - basis.getValue(it).toFloat()).coerceIn(0f, 1f) },
                    weaknessEvidenceCounts = SK.associateWith { minOf(obsDays, 3) })
                val profile = when (arm) {
                    PArm.FIXED_BALANCED -> SessionProfile.BALANCED
                    PArm.WEEKDAY_ROTATION -> weekly
                    PArm.ADAPTIVE_REAL, PArm.ADAPTIVE_ORACLE, PArm.RELATIVE_WEAKNESS -> DailySessionPlanner.profileForSkill(DailySessionPlanner.primarySkill(input), weekly)
                    PArm.ADAPTIVE_CAP3, PArm.RELATIVE_CAP3 -> {
                        val adaptive = DailySessionPlanner.profileForSkill(DailySessionPlanner.primarySkill(input), weekly)
                        if (adaptive != weekly && overrideDays < 3) { overrideDays++; adaptive } else weekly
                    }
                }
                val bud = DailySessionPlanner.phaseBudgets(profile, input.duration, minutes)
                val sm = skillMinutes(bud, profile)
                val gains = SK.associateWith { s -> (if (s == C1SkillDomain.READING || s == C1SkillDomain.LISTENING) inputUplift else if (s == C1SkillDomain.SPEAKING || s == C1SkillDomain.WRITING) prodUplift else 1.0) * 0.02 * (1 - level.getValue(s)) * (1 - exp(-sm.getValue(s) / 8.0)) }
                for (s in SK) level[s] = level.getValue(s) + gains.getValue(s)
                for ((s, t) in TRANSFER) level[t] = level.getValue(t) + 0.15 * gains.getValue(s) * (1 - level.getValue(t))
            }
            for (s in SK) level[s] = level.getValue(s) * (1 - 0.0015)
        }
        return Res(level.values.average(), level.values.min())
    }

    private fun fmt(x: Double) = "%.4f".format(loc, x)

    @Test fun armsAndDoseResponse() {
        val ps = (0 until 200).map { LearnerProfile.generate(it, 5150L) }
        val sb = StringBuilder("study,arm_or_minutes,metric,mean,diff_vs_fixed_balanced,ci_low,ci_high\n")
        for (days in listOf(30, 90)) {
            val res = PArm.entries.associateWith { a -> ps.map { run(a, it, days, null, false, 11) } }
            val base = res.getValue(PArm.FIXED_BALANCED)
            for (a in PArm.entries) for (metric in listOf("mean", "min")) {
                val v = res.getValue(a).map { if (metric == "mean") it.mean else it.min }
                val b = base.map { if (metric == "mean") it.mean else it.min }
                val c = Stats.paired(metric, Arm.FULL, Arm.FULL, v, b)
                sb.append("arms_${days}d,$a,$metric,${fmt(v.average())},${fmt(c.meanDiff)},${fmt(c.ciLow)},${fmt(c.ciHigh)}\n")
            }
        }
        for (m in listOf(10, 15, 20, 25, 35, 45, 60)) for (a in listOf(PArm.FIXED_BALANCED, PArm.ADAPTIVE_REAL, PArm.RELATIVE_WEAKNESS)) {
            val v = ps.map { run(a, it, 60, m, true, 11) }
            sb.append("dose_60d_always_active,${a}_$m,mean,${fmt(v.map { it.mean }.average())},,,\n")
            sb.append("dose_60d_always_active,${a}_$m,min,${fmt(v.map { it.min }.average())},,,\n")
        }
        File(out, "skill_planner_study.csv").writeText(sb.toString()); println(sb)
        assertTrue(sb.lines().size > 40)
    }

    @Test fun efficiencyUplifts() {
        val ps = (0 until 200).map { LearnerProfile.generate(it, 5150L) }
        val sb = StringBuilder("planner,input_uplift,production_uplift,days,mean_skill,min_skill,diff_mean_vs_1.0,diff_min_vs_1.0\n")
        for (a in listOf(PArm.ADAPTIVE_REAL, PArm.RELATIVE_WEAKNESS)) for (days in listOf(90)) {
            val base = ps.map { run(a, it, days, null, false, 11) }
            for ((iu, pu) in listOf(1.0 to 1.0, 1.05 to 1.0, 1.10 to 1.0, 1.20 to 1.0, 1.0 to 1.10, 1.0 to 1.20, 1.10 to 1.10, 1.20 to 1.20)) {
                val v = ps.map { run(a, it, days, null, false, 11, iu, pu) }
                val dm = Stats.paired("m", Arm.FULL, Arm.FULL, v.map { it.mean }, base.map { it.mean })
                val dn = Stats.paired("n", Arm.FULL, Arm.FULL, v.map { it.min }, base.map { it.min })
                sb.append("$a,$iu,$pu,$days,${fmt(v.map { it.mean }.average())},${fmt(v.map { it.min }.average())},${fmt(dm.meanDiff)},${fmt(dn.meanDiff)}\n")
            }
        }
        File(out, "skill_efficiency_uplifts.csv").writeText(sb.toString()); println(sb)
        assertTrue(sb.lines().size > 10)
    }
}
