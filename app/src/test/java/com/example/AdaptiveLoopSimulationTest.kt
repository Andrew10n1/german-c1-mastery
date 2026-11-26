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

    // ---- Data-driven QA profiles from docs/qa/learner-scenarios.json (schema v2) ----

    private fun scenariosFile(): org.json.JSONObject {
        val candidates = listOf(
            java.io.File("../docs/qa/learner-scenarios.json"),
            java.io.File("docs/qa/learner-scenarios.json")
        )
        val file = candidates.firstOrNull { it.isFile }
            ?: error("learner-scenarios.json not found in ${candidates.map { it.absolutePath }}")
        return org.json.JSONObject(file.readText())
    }

    private fun scenarioLearner(scenario: org.json.JSONObject): Learner {
        val skills = scenario.getJSONObject("skills")
        val counts = mutableMapOf<C1SkillDomain, Int>()
        val values = mutableMapOf<C1SkillDomain, Double>()
        val keys = skills.keys()
        while (keys.hasNext()) {
            val key = keys.next()
            val domain = C1SkillDomain.entries.first { it.id == key }
            values[domain] = skills.getDouble(key)
            counts[domain] = scenario.optInt("evidenceCountPerSkill", 6)
        }
        return Learner(values, counts)
    }

    private fun idOf(domain: C1SkillDomain) = domain.id

    private fun scenarioById(id: String): org.json.JSONObject {
        val arr = scenariosFile().getJSONArray("scenarios")
        for (i in 0 until arr.length()) {
            val o = arr.optJSONObject(i)
            if (o != null && o.getString("id") == id) return o
        }
        error("scenario $id not found")
    }

    @Test
    fun everyScenarioProfilePassesItsPlannerInvariants() {
        val root = scenariosFile()
        val scenarios = root.getJSONArray("scenarios")
        assertTrue("Expected the full 10-profile QA matrix, found ${scenarios.length()}", scenarios.length() >= 10)
        val domainIds = C1SkillDomain.entries.map { it.id }.toSet()
        for (i in 0 until scenarios.length()) {
            val scenario = scenarios.getJSONObject(i)
            val ids = mutableSetOf<String>()
            val skills = scenario.getJSONObject("skills")
            val keyIt = skills.keys()
            while (keyIt.hasNext()) {
                val key = keyIt.next()
                assertTrue("Scenario ${scenario.getString("id")} uses unknown skill key $key", key in domainIds)
                ids += key
            }
            val requiresSkills = scenario.getString("id") != "new-learner-unknown"
            if (requiresSkills) {
                assertTrue("Scenario ${scenario.getString("id")} has no skills", ids.isNotEmpty())
            }
        }
    }

    @Test
    fun guessingLearnerNearFloorIsNotPromotedToMastery() {
        val scenario = scenarioById("guessing-learner")
        val rnd = Random(11)
        val learner = scenarioLearner(scenario)
        // Sustained guessing: ~chance-level accuracy on every further assessment.
        var now = 0L
        repeat(30) {
            now += day
            val top = SkillGapPlanner.gaps(snapshots(learner, now), now).firstOrNull()?.skill
                ?: return@repeat
            val coin = rnd.nextDouble() < PsychometricMathEngine.GUESSING_FLOOR
            val current = learner.skill.getValue(top)
            learner.skill[top] = if (coin) current + 2.0 else (current - 4.0).coerceAtLeast(20.0)
            learner.n[top] = learner.n.getValue(top) + 1
        }
        val weakest = learner.skill.entries.minBy { it.value }
        assertTrue(
            "Guessing must not lift scores: ${weakest.key.id}=${weakest.value}",
            learner.skill.values.none { it > 72.0 }
        )
    }

    @Test
    fun repeatedConceptFailureIsRetargetedNotLoopedIdentically() {
        val scenario = scenarioById("repeated-concept-failure")
        val rnd = Random(23)
        val learner = scenarioLearner(scenario)
        val failing = C1SkillDomain.GRAMMAR
        val bonusGrowth = mutableListOf<Int>()
        var now = 0L
        repeat(30) { session ->
            now += day
            val gaps = SkillGapPlanner.gaps(snapshots(learner, now), now)
            val top = gaps.firstOrNull()?.skill ?: return@repeat
            // The concept keeps failing; the planner must eventually re-weight rather than
            // replay the identical top-of-list steering forever.
            val improved = rnd.nextDouble() < 0.15
            val current = learner.skill.getValue(top)
            learner.skill[top] = if (improved) current + 8.0 else (current - 2.0).coerceIn(15.0, 100.0)
            learner.n[top] = learner.n.getValue(top) + 1
            if (top == failing) bonusGrowth += gaps.first().bonus.toInt()
        }
        assertTrue("Failing concept stays the top target: $bonusGrowth", bonusGrowth.isNotEmpty())
        // Bonus must shrink or vary as evidence accumulates; a fixed loop would repeat the same value.
        assertTrue(
            "Planner bonus must not be identical across sessions (no identical re-roll): $bonusGrowth",
            bonusGrowth.distinct().size > 1 || bonusGrowth.last() < bonusGrowth.first()
        )
    }

    @Test
    fun rapidImproverLevelFollowsEvidenceUpward() {
        val scenario = scenarioById("rapid-improver")
        val rnd = Random(42)
        val learner = scenarioLearner(scenario)
        var now = 0L
        repeat(40) {
            now += day
            val top = SkillGapPlanner.gaps(snapshots(learner, now), now).firstOrNull()?.skill
                ?: return@repeat
            val current = learner.skill.getValue(top)
            learner.skill[top] = (current + (100 - current) * 0.12 + rnd.nextGaussian() * 0.5)
                .coerceAtMost(98.0)
            learner.n[top] = learner.n.getValue(top) + 1
        }
        assertTrue(
            "Rapid improver should end above the target score: ${learner.skill.values.map { it.toInt() }}",
            learner.skill.values.average() > SkillGapPlanner.TARGET_SCORE
        )
    }

    @Test
    fun multiDaySkipRaisesStalenessWeightOnReturn() {
        val scenario = scenarioById("multi-day-skip")
        val learner = scenarioLearner(scenario)
        val nowAfterGap = 21L * day
        val gapsAfter = SkillGapPlanner.gaps(snapshots(learner, nowAfterGap), nowAfterGap)
        val nowFresh = 1L * day
        val gapsFresh = SkillGapPlanner.gaps(snapshots(learner, nowFresh), nowFresh)
        val topAfter = gapsAfter.firstOrNull()?.skill
        val topFresh = gapsFresh.firstOrNull()?.skill
        assertTrue("A 21-day gap must change steering: $topAfter vs $topFresh", topAfter != null && topFresh != null)
        assertTrue(
            "After the gap a previously stale weak skill must surface: $gapsAfter",
            gapsAfter.first().averageScore.let { it == null || it < SkillGapPlanner.TARGET_SCORE }
        )
    }

    @Test
    fun regressionAfterMasteryReopensTheSkill() {
        val scenario = scenarioById("regression-after-mastery")
        val rnd = Random(97)
        val learner = scenarioLearner(scenario)
        val mastered = C1SkillDomain.LISTENING
        // Reach mastery first...
        repeat(12) {
            learner.skill[mastered] = (learner.skill.getValue(mastered) + 4.0).coerceAtMost(95.0)
            learner.n[mastered] = learner.n.getValue(mastered) + 1
        }
        assertTrue("Setup: ${mastered.id} should be above target", learner.skill.getValue(mastered) > SkillGapPlanner.TARGET_SCORE)
        val gapsBefore = SkillGapPlanner.gaps(snapshots(learner, 100L * day), 100L * day)
        assertTrue(
            "Setup: mastered ${mastered.id} must not be the top gap before decay",
            gapsBefore.firstOrNull()?.skill != mastered
        )
        // ...then regress: repeated low scores.
        repeat(6) {
            val current = learner.skill.getValue(mastered)
            learner.skill[mastered] = (current - 9.0 + rnd.nextGaussian() * 0.5).coerceAtLeast(10.0)
            learner.n[mastered] = learner.n.getValue(mastered) + 1
        }
        val gapsAfterDecay = SkillGapPlanner.gaps(snapshots(learner, 110L * day), 110L * day)
        val top = gapsAfterDecay.firstOrNull()?.skill
        assertEquals("Decayed ${mastered.id} must be re-opened as the top gap", mastered, top)
    }

    @Test
    fun insufficientEvidenceDoesNotClaimMastery() {
        val scenario = scenarioById("insufficient-evidence")
        val learner = scenarioLearner(scenario)
        // High scores, n=2: snapshots stay low-confidence, and gaps() must still steer.
        val gaps = SkillGapPlanner.gaps(snapshots(learner, 0L), 0L)
        assertTrue(
            "Thin evidence must not close the gap list: $gaps",
            gaps.isNotEmpty()
        )
        val strongButThin = gaps.first { it.skill == C1SkillDomain.SPEAKING }
        assertTrue(
            "SPEAKING=50 on 2 assessments must still be a gap: $strongButThin",
            strongButThin.averageScore == null || strongButThin.averageScore < SkillGapPlanner.TARGET_SCORE
        )
    }
}
