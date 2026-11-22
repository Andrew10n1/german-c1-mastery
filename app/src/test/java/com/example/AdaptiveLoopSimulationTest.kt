package com.example

import com.example.domain.engine.IrtCalibration
import com.example.domain.engine.PsychometricMathEngine
import com.example.domain.engine.SkillGapPlanner
import com.example.domain.engine.StrategyModePolicy
import com.example.domain.model.C1SkillDomain
import com.example.domain.model.ControllerStrategyMode
import com.example.domain.model.SkillEvidenceSnapshot
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import java.util.Random

/**
 * Robolectric-free simulations of the controller's pure decision pieces over many sessions.
 * They check behaviour (does a weak skill get trained, does the mode stay stable, does the
 * calibration move the right way), not exact numbers.
 */
class AdaptiveLoopSimulationTest {

    private val day = 86_400_000L

    private class Learner(val skill: MutableMap<C1SkillDomain, Double>, val n: MutableMap<C1SkillDomain, Int>)

    private fun snapshots(l: Learner, now: Long) = l.skill.map { (s, v) ->
        SkillEvidenceSnapshot(s, l.n.getValue(s), if (l.n.getValue(s) == 0) null else v.toInt(),
            v.toInt(), null, null, now, null, null, null)
    }

    @Test
    fun weakListeningIsTrainedFirstAndCatchesUp() {
        val rnd = Random(7)
        val learner = Learner(
            skill = mutableMapOf(
                C1SkillDomain.LISTENING to 38.0, C1SkillDomain.READING to 78.0,
                C1SkillDomain.SPEAKING to 74.0, C1SkillDomain.WRITING to 76.0
            ),
            n = mutableMapOf(
                C1SkillDomain.LISTENING to 6, C1SkillDomain.READING to 6,
                C1SkillDomain.SPEAKING to 6, C1SkillDomain.WRITING to 6
            )
        )
        val trained = mutableListOf<C1SkillDomain>()
        var now = 0L
        repeat(30) {
            now += day
            val top = SkillGapPlanner.gaps(snapshots(learner, now), now).firstOrNull()?.skill ?: return@repeat
            trained += top
            // Practising a skill raises it (diminishing returns) and adds evidence.
            val v = learner.skill.getValue(top)
            learner.skill[top] = v + (100 - v) * 0.06 + rnd.nextGaussian()
            learner.n[top] = learner.n.getValue(top) + 1
        }
        assertEquals("Weak listening must be chosen first", C1SkillDomain.LISTENING, trained.first())
        assertTrue("Every steered session goes to the weak skill: $trained", trained.all { it == C1SkillDomain.LISTENING })
        assertTrue("Listening catches up to near the target", learner.skill.getValue(C1SkillDomain.LISTENING) > 68.0)
        assertTrue("Steering stops once no skill is meaningfully behind (no endless drilling)", trained.size < 30)
    }

    private fun naiveMode(unresolved: Int, sessionAcc: Float): ControllerStrategyMode =
        if (unresolved >= 2 || sessionAcc < 0.62f) ControllerStrategyMode.INTENSIVE_REPAIR
        else ControllerStrategyMode.PARETO_80_20

    @Test
    fun strategyModeIsFarMoreStableThanTheOldSessionRule() {
        var newFlips = 0
        var oldFlips = 0
        for (seed in 1..60) {
            val rnd = Random(seed.toLong())
            var mode = ControllerStrategyMode.PARETO_80_20
            var oldMode = ControllerStrategyMode.PARETO_80_20
            val window = ArrayDeque<Boolean>()
            var unresolved = 1
            // True ability ~70% correct with session-to-session noise (12 answers per session);
            // open mistakes drift slowly between 0 and 2.
            repeat(60) {
                val sessionAnswers = List(12) { rnd.nextDouble() < 0.70 }
                sessionAnswers.forEach { window.addLast(it); if (window.size > 30) window.removeFirst() }
                if (rnd.nextDouble() < 0.3) unresolved = (unresolved + if (rnd.nextBoolean()) 1 else -1).coerceIn(0, 2)
                val sessionAcc = sessionAnswers.count { it }.toFloat() / sessionAnswers.size

                val old = naiveMode(unresolved, sessionAcc)
                if (old != oldMode) oldFlips++
                oldMode = old

                val next = StrategyModePolicy.next(
                    mode, unresolved, window.count { it }.toFloat() / window.size, window.size, 66f
                )
                if (next != mode) newFlips++
                mode = next
            }
        }
        assertTrue("old=$oldFlips new=$newFlips", newFlips * 3 <= oldFlips)
    }

    @Test
    fun genuineDeclineStillTriggersRepairAndRecoveryLeavesIt() {
        var mode = ControllerStrategyMode.PARETO_80_20
        mode = StrategyModePolicy.next(mode, 1, 0.50f, 30, 60f)
        assertEquals(ControllerStrategyMode.INTENSIVE_REPAIR, mode)
        mode = StrategyModePolicy.next(mode, 1, 0.66f, 30, 60f)
        assertEquals("66% is not yet recovered", ControllerStrategyMode.INTENSIVE_REPAIR, mode)
        mode = StrategyModePolicy.next(mode, 0, 0.78f, 30, 62f)
        assertEquals(ControllerStrategyMode.PARETO_80_20, mode)
    }

    @Test
    fun calibrationMovesTierDifficultyTowardTheLearnersTruth() {
        // The bank's tier 3 is much easier than the default scale assumes; the other tiers match it.
        val rnd = Random(3)
        val theta = 0.0f
        val trueBeta = mapOf(1 to -1.15f, 2 to -0.25f, 3 to -0.60f, 4 to 1.40f)
        val answers = mutableListOf<Pair<Int, Boolean>>()
        repeat(2000) {
            val tier = 1 + rnd.nextInt(4)
            val p = PsychometricMathEngine.GUESSING_FLOOR + (1 - PsychometricMathEngine.GUESSING_FLOOR) /
                (1 + Math.exp(-PsychometricMathEngine.difficultyToDiscrimination(tier, false) * (theta - trueBeta.getValue(tier)).toDouble())).toFloat()
            answers += tier to (rnd.nextFloat() < p)
        }
        PsychometricMathEngine.tierBetaOffsets = FloatArray(4)
        val offsets = IrtCalibration.fitTierOffsets(answers, theta)
        assertTrue("tier 3 should become easier: ${offsets.toList()}", offsets[2] < -0.1f)
        assertTrue(
            "tiers 1-2 match the default scale and move little: ${offsets.toList()}",
            kotlin.math.abs(offsets[0]) < 0.45f && kotlin.math.abs(offsets[1]) < 0.45f
        )
    }
}
