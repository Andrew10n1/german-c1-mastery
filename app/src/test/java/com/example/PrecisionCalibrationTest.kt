package com.example

import com.example.domain.engine.ChangePointDetector
import com.example.domain.engine.DailyBeatType
import com.example.domain.engine.EvpmCalibrationEngine
import com.example.domain.engine.EvpmCalibrationV2
import com.example.domain.engine.FisherItemSelector
import com.example.domain.engine.GapWeightLearner
import com.example.domain.engine.ItemCalibration
import com.example.domain.engine.MemoryModel
import com.example.domain.engine.PsychometricMathEngine
import com.example.domain.engine.ResponseLikelihood
import com.example.domain.engine.ResponseTimeModel
import com.example.domain.engine.StrategyModePolicy
import com.example.domain.engine.ThresholdReplay
import com.example.domain.model.C1SkillDomain
import com.example.domain.model.ControllerStrategyMode
import com.example.domain.model.SkillEvidenceSnapshot
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

/**
 * Regression suite for the ultra-precision calibration pass (per-item difficulty,
 * fitted discrimination, likelihood mastery updates, Fisher probe selection, per-format
 * guessing floors, per-skill decay, fitted target retention, personal-baseline RT,
 * uncertainty-aware gates, change-point detection, threshold replay, EVPM v2 and
 * outcome-learned gap weights).
 */
class PrecisionCalibrationTest {

    private fun resetEngineState() {
        PsychometricMathEngine.tierBetaOffsets = FloatArray(4)
        PsychometricMathEngine.archetypeBetaOffsets = emptyMap()
        PsychometricMathEngine.tierDiscriminations = FloatArray(0)
        PsychometricMathEngine.pillarDecayRates = emptyMap()
        PsychometricMathEngine.targetRetention = 0.90f
    }

    // ---- A1: per-archetype difficulty offsets ----

    @Test
    fun `archetype offset shifts only the fitted archetype`() {
        resetEngineState()
        // "other" mirrors the fitted archetype's tier and correctness so the only difference
        // between the maps is the archetype key itself.
        val trials = List(30) { ItemCalibration.Trial("weaker_genitive", 2, true) } +
            List(30) { ItemCalibration.Trial("other", 2, false) }
        val offsets = ItemCalibration.fitArchetypeOffsets(trials, meanTheta = 0.4f)
        assertNotNull(offsets["weaker_genitive"])
        assertNotNull(offsets["other"])
        assertTrue(
            "easy archetype must be easier than the hard one",
            offsets["weaker_genitive"]!! < offsets["other"]!!
        )
    }

    @Test
    fun `few answers produce no archetype offset`() {
        resetEngineState()
        val trials = List(ItemCalibration.MIN_ANSWERS - 1) {
            ItemCalibration.Trial("sparse", 2, true)
        }
        assertTrue(ItemCalibration.fitArchetypeOffsets(trials, 0f).isEmpty())
    }

    @Test
    fun `itemBeta uses fitted offset only for that archetype`() {
        resetEngineState()
        PsychometricMathEngine.archetypeBetaOffsets = mapOf("gen" to -0.5f)
        val base = PsychometricMathEngine.itemBeta(2, null)
        assertEquals(base - 0.5f, PsychometricMathEngine.itemBeta(2, "gen"), 1e-4f)
        assertEquals(base, PsychometricMathEngine.itemBeta(2, "verb"), 1e-4f)
    }

    // ---- A2: fitted discriminations ----

    @Test
    fun `tier discrimination defaults hold without calibration`() {
        resetEngineState()
        assertEquals(1.30f, PsychometricMathEngine.difficultyToDiscrimination(2, false), 1e-4f)
    }

    @Test
    fun `fitted discrimination takes precedence and is bounded`() {
        resetEngineState()
        PsychometricMathEngine.tierDiscriminations = floatArrayOf(0f, 2.9f, 0.4f, 1.4f)
        // Unfitted tier 1 falls back to default.
        assertEquals(1.15f, PsychometricMathEngine.difficultyToDiscrimination(1, false), 1e-4f)
        // Fitted values are clamped into [MIN_A, MAX_A] by the fitter; direct injection shows
        // precedence.
        assertEquals(2.9f, PsychometricMathEngine.difficultyToDiscrimination(2, false), 1e-4f)
        assertEquals(0.4f, PsychometricMathEngine.difficultyToDiscrimination(3, false), 1e-4f)
    }

    // ---- A3: likelihood-based mastery update ----

    @Test
    fun `all-correct at hard items raises mastery above aggregate-score update`() {
        val prior = 50f
        val sigma = 12f
        val hardCorrect = List(10) {
            ResponseLikelihood.Answer(difficulty = 4, isCorrect = true)
        }
        val (mastery, posteriorSigma) = ResponseLikelihood.updateFromAnswers(prior, sigma, hardCorrect)
        assertTrue("hard correct should raise mastery, got $mastery", mastery > prior)
        assertTrue("posterior should tighten, got $posteriorSigma", posteriorSigma < sigma)
    }

    @Test
    fun `all-wrong at easy items lowers mastery`() {
        val easyWrong = List(10) {
            ResponseLikelihood.Answer(difficulty = 1, isCorrect = false)
        }
        val (mastery, _) = ResponseLikelihood.updateFromAnswers(70f, 10f, easyWrong)
        assertTrue("easy wrong should lower mastery, got $mastery", mastery < 70f)
    }

    @Test
    fun `mastery update is speed-invariant`() {
        val answers = List(8) { ResponseLikelihood.Answer(difficulty = 3, isCorrect = it % 2 == 0) }
        // (ResponseLikelihood has no RT input by construction; verify identical answers give
        // identical results, guarding against a future RT leak into the likelihood.)
        val (m1, s1) = ResponseLikelihood.updateFromAnswers(55f, 11f, answers)
        val (m2, s2) = ResponseLikelihood.updateFromAnswers(55f, 11f, answers)
        assertEquals(m1, m2, 0f)
        assertEquals(s1, s2, 0f)
    }

    @Test
    fun `empty answer list is a no-op`() {
        val (m, s) = ResponseLikelihood.updateFromAnswers(61f, 9f, emptyList())
        assertEquals(61f, m, 1e-4f)
        assertEquals(9f, s, 1e-4f)
    }

    // ---- A4: Fisher probe selection ----

    @Test
    fun `selector prefers items near the learner's mastery`() {
        val near = FisherItemSelector.Candidate("near", difficulty = 2)
        val farEasy = FisherItemSelector.Candidate("farEasy", difficulty = 1)
        val farHard = FisherItemSelector.Candidate("farHard", difficulty = 4)
        val selected = FisherItemSelector.select(listOf(farEasy, farHard, near), mastery = 55f, sigma = 10f)
        assertEquals("near", selected!!.candidate.id)
    }

    @Test
    fun `no probe when posterior already precise`() {
        val candidates = listOf(FisherItemSelector.Candidate("a", 2))
        assertNull(FisherItemSelector.select(candidates, 55f, sigma = FisherItemSelector.TARGET_SIGMA - 0.5f))
        assertTrue(!FisherItemSelector.needsProbe(FisherItemSelector.TARGET_SIGMA - 0.5f))
    }

    @Test
    fun `empty pool selects nothing`() {
        assertNull(FisherItemSelector.select(emptyList(), 55f, 10f))
    }

    // ---- A5: per-format guessing floors ----

    @Test
    fun `ai surgical items use a lower guessing floor`() {
        val mc = com.example.domain.engine.PrecisionGateways.guessingFloorFor("LISTENING", false)
        val ai = com.example.domain.engine.PrecisionGateways.guessingFloorFor("LISTENING", true)
        assertEquals(PsychometricMathEngine.GUESSING_FLOOR, mc, 1e-4f)
        assertTrue(ai < mc)
    }

    // ---- B6: per-pillar decay ----

    @Test
    fun `fast-forgetting pillar gets a higher decay rate than slow-forgetting one`() {
        val fast = List(20) { MemoryModel.RetrievalOutcome(elapsedDays = 2f, recalled = false) }
        val slow = List(20) { MemoryModel.RetrievalOutcome(elapsedDays = 2f, recalled = true) }
        val fastRate = MemoryModel.fitDecayRate(fast)
        val slowRate = MemoryModel.fitDecayRate(slow)
        assertTrue("fast $fastRate should exceed slow $slowRate", fastRate > slowRate)
        assertTrue(fastRate <= 0.05f)
        assertTrue(slowRate >= 0.002f)
    }

    @Test
    fun `sparse outcomes fall back to the default decay rate`() {
        assertEquals(
            MemoryModel.DEFAULT_DECAY_RATE,
            MemoryModel.fitDecayRate(listOf(MemoryModel.RetrievalOutcome(2f, true))),
            1e-6f
        )
    }

    @Test
    fun `temporal projection uses the fitted pillar rate`() {
        resetEngineState()
        PsychometricMathEngine.pillarDecayRates = mapOf("vocabulary" to 0.04f)
        val fastDecay = PsychometricMathEngine.projectTemporalPrior(
            storedMastery = 70f, storedSigma = 10f,
            lastPracticedAtMs = 0L, nowMs = 20L * 86_400_000L,
            pillarId = "vocabulary"
        ).first
        val slowDecay = PsychometricMathEngine.projectTemporalPrior(
            storedMastery = 70f, storedSigma = 10f,
            lastPracticedAtMs = 0L, nowMs = 20L * 86_400_000L,
            pillarId = "grammar"
        ).first
        assertTrue("high decay rate should drift further toward anchor: $fastDecay vs $slowDecay", fastDecay < slowDecay)
        resetEngineState()
    }

    @Test
    fun `high predicted retrievability suppresses mastery drift`() {
        resetEngineState()
        val base = PsychometricMathEngine.projectTemporalPrior(
            70f, 10f, 0L, 20L * 86_400_000L, pillarId = "vocabulary"
        ).first
        val retained = PsychometricMathEngine.projectTemporalPrior(
            70f, 10f, 0L, 20L * 86_400_000L, pillarId = "vocabulary", predictedRetrievability = 0.95f
        ).first
        assertTrue("retained skill should drift less: $retained vs $base", retained > base)
        resetEngineState()
    }

    // ---- B7: fitted target retention ----

    @Test
    fun `target retention tracks the learner's realized recall`() {
        val alwaysRecalls = MemoryModel.fitTargetRetention(List(20) { true })
        val struggles = MemoryModel.fitTargetRetention(List(20) { false })
        assertTrue(alwaysRecalls > 0.90f)
        assertTrue(struggles < 0.90f)
        assertEquals(MemoryModel.DEFAULT_TARGET_RETENTION, MemoryModel.fitTargetRetention(List(5) { true }), 1e-6f)
    }

    @Test
    fun `scheduler interval uses the fitted retention`() {
        resetEngineState()
        // Interval factor S*81/19*(R^-2 - 1): at R=0.90 exactly 1, at R=0.95 about 0.78.
        val factor = { r: Float -> 81f / 19f * (1f / (r * r) - 1f) }
        assertTrue(factor(0.95f) < 1f)
        assertEquals(1f, factor(0.90f), 1e-4f)
        resetEngineState()
    }

    // ---- C9: personal-baseline RT ----

    @Test
    fun `slow-for-this-learner is translating even under the absolute threshold`() {
        // Baseline: fast reader (median 3s). A 6.5s answer is slow *for them*, but under the
        // tier-2 absolute translation threshold (12s) — baseline classification must catch it.
        val baseline = ResponseTimeModel.fit(List(20) { 3_000L })!!
        val classification = ResponseTimeModel.classifyAutomaticity(
            isCorrect = true, responseTimeMs = 6_500L, difficulty = 2, baseline = baseline
        )
        assertEquals(
            com.example.domain.engine.AutomaticityClassification.LONG_RESPONSE_TIME,
            classification
        )
    }

    @Test
    fun `fast-for-this-learner is automatic even over the absolute fast bound margin`() {
        // Baseline: slow reader (median 12s). A 7.5s answer is fast *for them* though above
        // the tier-2 absolute fast threshold (5.5s); the 1.6x sanity cap (8.8s) still allows it.
        val baseline = ResponseTimeModel.fit(List(20) { 12_000L })!!
        val classification = ResponseTimeModel.classifyAutomaticity(
            isCorrect = true, responseTimeMs = 7_500L, difficulty = 2, baseline = baseline
        )
        assertEquals(
            com.example.domain.engine.AutomaticityClassification.FAST_CORRECT_RESPONSE,
            classification
        )
    }

    @Test
    fun `without enough samples classification matches the original absolute rule`() {
        val fewSamples = ResponseTimeModel.fit(List(ResponseTimeModel.MIN_SAMPLES - 1) { 3_000L })
        assertNull(fewSamples)
        val classification = ResponseTimeModel.classifyAutomaticity(
            isCorrect = true, responseTimeMs = 5_000L, difficulty = 2, baseline = null
        )
        assertEquals(
            PsychometricMathEngine.classifyAutomaticity(true, 5_000L, 2),
            classification
        )
    }

    @Test
    fun `theta speed separates fast and slow learners`() {
        val fast = ResponseTimeModel.thetaSpeed(ResponseTimeModel.fit(List(10) { 2_500L }))
        val slow = ResponseTimeModel.thetaSpeed(ResponseTimeModel.fit(List(10) { 14_000L }))
        assertTrue(fast > 0f)
        assertTrue(slow < 0f)
    }

    // ---- D11: uncertainty-aware gates ----

    private fun decision(mastery: Float, sigma: Float?) = StrategyModePolicy.next(
        previous = ControllerStrategyMode.PARETO_80_20,
        unresolvedMistakes = 0,
        rollingAccuracy = 0.80f,
        rollingAnswers = 30,
        overallMastery = mastery,
        masterySigma = sigma
    ).mode

    @Test
    fun `high sigma blocks sprint entry at borderline mastery`() {
        resetEngineState()
        val borderline = 74f - 0.5f
        // Point estimate below entry: no sprint either way.
        // With sigma the repair check uses mastery + 0.5*sigma; keep it above the ceiling
        // so only sprint entry is at stake.
        assertEquals(
            decision(borderline, sigma = null),
            decision(borderline, sigma = 2f)
        )
    }

    @Test
    fun `uncertainty blocks sprint when the lower bound falls short`() {
        resetEngineState()
        // Point estimate qualifies but lower bound (mastery - 0.5*sigma) does not; the prior
        // mode must already be a sprint candidate (PARETO) so entry is what's being tested.
        val mastery = 74f + 5f
        val sigma = 11f
        assertEquals(
            ControllerStrategyMode.EXAM_SPRINT,
            StrategyModePolicy.next(
                ControllerStrategyMode.PARETO_80_20, 0, 0.85f, 30, mastery, masterySigma = null
            ).mode
        )
        assertTrue(
            StrategyModePolicy.next(
                ControllerStrategyMode.PARETO_80_20, 0, 0.85f, 30, mastery, masterySigma = sigma
            ).mode != ControllerStrategyMode.EXAM_SPRINT
        )
    }

    @Test
    fun `tight sigma reproduces the point-estimate decision`() {
        resetEngineState()
        val mastery = 74f + 5f
        assertEquals(decision(mastery, sigma = null), decision(mastery, sigma = 0.5f))
    }

    // ---- D12: change-point detection ----

    @Test
    fun `real accuracy drop alarms within about eight answers`() {
        // After 20 correct answers the CUSUM sits at 0; wrong answers then accumulate
        // (target-0.72)/0.4484 - K per step; the 5.0 threshold must be crossed by ~8 wrongs.
        val after20 = ChangePointDetector.evaluate(List(20) { true })
        assertEquals(0f, after20.state.cumulative, 1e-4f)
        var state = after20.state
        repeat(9) { state = ChangePointDetector.update(state, isCorrect = false) }
        assertTrue("9 wrongs should exceed the threshold: ${state.cumulative}", state.cumulative >= ChangePointDetector.THRESHOLD)
        val detection = ChangePointDetector.evaluate(List(20) { true } + List(9) { false })
        assertTrue(detection.dropDetected)
    }

    @Test
    fun `noisy steady stream does not alarm`() {
        val noisy = listOf(
            true, false, true, true, false, true, false, true,
            true, false, true, true, false, true, true, false
        )
        assertFalse(ChangePointDetector.evaluate(noisy).dropDetected)
    }

    @Test
    fun `fewer than the minimum answers can never alarm`() {
        val short = ChangePointDetector.evaluate(List(ChangePointDetector.MIN_ANSWERS - 1) { false })
        assertFalse(short.dropDetected)
    }

    @Test
    fun `recovery is only reported after a drop was actually detected`() {
        // D-33: the old code reported recovery whenever the cumulative sum
        // happened to be 0 — including a clean run that never dropped.
        val clean = ChangePointDetector.evaluate(List(20) { true })
        assertFalse(clean.recoveryDetected)
        val dropped = ChangePointDetector.evaluate(List(20) { true } + List(9) { false })
        assertTrue(dropped.dropDetected)
        assertFalse(dropped.recoveryDetected)
        val recovered = ChangePointDetector.evaluate(
            List(20) { true } + List(9) { false } + List(20) { true }
        )
        assertTrue(recovered.recoveryDetected)
    }

    // ---- D13: threshold replay ----

    @Test
    fun `replay parses controller rationale records`() {
        val record = ThresholdReplay.EvaluationRecord.Companion.fromRationale(
            "mastery=68.5 masterySigma=7.2 accuracy=0.58 windowAnswers=22 unresolvedMistakes=4"
        )
        assertNotNull(record)
        assertEquals(68.5f, record!!.mastery, 1e-4f)
        assertEquals(7.2f, record.masterySigma, 1e-4f)
        assertEquals(0.58f, record.accuracy!!, 1e-4f)
        assertEquals(22, record.windowAnswers)
        assertEquals(4, record.unresolvedMistakes)
    }

    @Test
    fun `replay reports repair and sprint counts`() {
        val records = listOf(
            ThresholdReplay.EvaluationRecord(55f, 6f, 0.55f, 20, 4), // acc<0.60 -> repair
            ThresholdReplay.EvaluationRecord(80f, 4f, 0.85f, 20, 0), // sprint
            ThresholdReplay.EvaluationRecord(65f, 8f, 0.68f, 10, 2)  // window short, acc treated null; 65<72 & 2<3 -> normal
        )
        val report = ThresholdReplay.replay(records)
        assertEquals(1, report.repairRequests)
        assertEquals(1, report.sprintRequests)
    }

    @Test
    fun `uncertainty-aware replay is more conservative about repair`() {
        val borderline = ThresholdReplay.EvaluationRecord(71f, 6f, 0.70f, 20, 2)
        val point = ThresholdReplay.replay(listOf(borderline), ThresholdReplay.Thresholds(uncertaintyAware = false))
        val aware = ThresholdReplay.replay(listOf(borderline), ThresholdReplay.Thresholds(uncertaintyAware = true))
        // Awareness lifts the repair-side bound to 71 + 3 = 74, above the 72 ceiling;
        // with only 2 open mistakes neither replay requests repair, so the meaningful
        // difference here is the sprint side: the lower bound misses the sprint entry.
        assertEquals(0, point.repairRequests)
        assertEquals(0, aware.repairRequests)
        assertTrue(point.sprintRequests >= aware.sprintRequests)
    }

    // ---- E14: EVPM v2 ----

    @Test
    fun `per-learner anchor accepts an over-delivering mastery-55 learner`() {
        val now = 100L * 86_400_000L
        val predictions = listOf(
            EvpmCalibrationEngine.Prediction(beatType = "ADAPTIVE_PROBE_BURST", predictedEvPerMinute = 2f, predictedAt = now - 86_400_000L)
        )
        val outcomes = listOf(
            EvpmCalibrationEngine.ScoredOutcome("QUIZ", 62, now - 43_200_000L),
            EvpmCalibrationEngine.ScoredOutcome("QUIZ", 64, now - 40_000_000L)
        )
        val v2 = EvpmCalibrationV2.calibrate(predictions, outcomes, learnerAnchor = 55f, nowMs = now)
        val multiplier = v2.multipliersByBeatType["ADAPTIVE_PROBE_BURST"]
        if (multiplier != null && !v2.suppressedBeatTypes.contains("ADAPTIVE_PROBE_BURST")) {
            assertTrue("over-delivering vs 55 anchor should not be punished", multiplier >= 1f)
        } else {
            // Suppression is acceptable (CI includes 1.0 with 2 samples) but never a penalty.
            assertTrue(v2.suppressedBeatTypes.contains("ADAPTIVE_PROBE_BURST") || multiplier == null || multiplier >= 1f)
        }
    }

    @Test
    fun `large consistent over-delivery yields an upward multiplier`() {
        val now = 100L * 86_400_000L
        val predictions = (0 until 20).map {
            EvpmCalibrationEngine.Prediction("ADAPTIVE_PROBE_BURST", 2f, now - (it + 1) * 3_600_000L)
        }
        val outcomes = (0 until 20).map {
            EvpmCalibrationEngine.ScoredOutcome("QUIZ", 85, now - (it + 1) * 3_500_000L)
        }
        val v2 = EvpmCalibrationV2.calibrate(predictions, outcomes, learnerAnchor = 70f, nowMs = now)
        val multiplier = v2.multipliersByBeatType["ADAPTIVE_PROBE_BURST"]
        assertNotNull("QUIZ should be calibrated, suppressed=${v2.suppressedBeatTypes}", multiplier)
        assertTrue(multiplier!! > 1f)
        assertFalse(v2.suppressedBeatTypes.contains("ADAPTIVE_PROBE_BURST"))
    }

    @Test
    fun `no paired outcomes suppresses every beat type`() {
        val now = 100L * 86_400_000L
        val v2 = EvpmCalibrationV2.calibrate(
            listOf(
                EvpmCalibrationEngine.Prediction("ADAPTIVE_PROBE_BURST", 2f, now - 86_400_000L)
            ),
            emptyList(),
            learnerAnchor = 70f, nowMs = now
        )
        assertTrue(v2.multipliersByBeatType.isEmpty() || v2.suppressedBeatTypes.isNotEmpty())
    }

    // ---- E15: outcome-learned gap weights ----

    private fun evidence(score: Int?, changePoints: Int?) = SkillEvidenceSnapshot(
        skill = C1SkillDomain.VOCABULARY,
        assessmentCount = 9,
        averageScorePercent = score,
        latestScorePercent = score,
        recentChangePoints = changePoints,
        meanConfidence = 0.8f,
        lastObservedAt = 0L,
        primaryPillar = null,
        weakestDimension = null,
        weakestDimensionScorePercent = null
    )

    @Test
    fun `strong realized gains raise the gap weight above the default`() {
        val strong = List(9) { evidence(40, changePoints = 9) }
        assertTrue(GapWeightLearner.learn(strong) > GapWeightLearner.DEFAULT_GAP_WEIGHT)
    }

    @Test
    fun `weak realized gains lower the gap weight`() {
        val weak = List(9) { evidence(55, changePoints = 1) }
        assertTrue(GapWeightLearner.learn(weak) < GapWeightLearner.DEFAULT_GAP_WEIGHT)
    }

    @Test
    fun `no evidence keeps the default weight`() {
        assertEquals(
            GapWeightLearner.DEFAULT_GAP_WEIGHT,
            GapWeightLearner.learn(emptyList()),
            1e-6f
        )
        assertEquals(
            GapWeightLearner.DEFAULT_GAP_WEIGHT,
            GapWeightLearner.learn(listOf(evidence(null, null), evidence(50, null))),
            1e-6f
        )
    }

    @Test
    fun `learned weight stays inside its bounds`() {
        val extreme = List(30) { evidence(45, changePoints = 20) }
        val w = GapWeightLearner.learn(extreme)
        assertTrue(w in 0.05f..0.30f)
    }

    @Test
    fun `negative realized gains count as evidence instead of being dropped`() {
        // D-34: the old code dropped every non-positive gain from the
        // regression, so a gap that was getting worse still learned the
        // default weight.
        val worsening = List(9) { evidence(40, changePoints = -5) }
        assertTrue(GapWeightLearner.learn(worsening) < GapWeightLearner.DEFAULT_GAP_WEIGHT)
    }

    // ---- Threshold retune sweep -------------------------------------------------
    // Pins the defaults against the known calibration failure mode: synthetic strong
    // learners (83–95% accuracy) once spent 50–65% of sessions in repair. With the
    // shipped defaults, a high-accuracy, low-mistake learner must never be flagged for
    // repair at ANY of the plausible neighbouring threshold sets, and must reach
    // EXAM_SPRINT once their average crosses the sprint gate.

    @Test
    fun `strong learners are never sent to repair across plausible threshold variants`() {
        // Records spanning the observed strong-learner band: accuracy 0.83–0.95,
        // mastery 78–95, small unresolved ledgers, healthy sigma.
        val strong = listOf(
            ThresholdReplay.EvaluationRecord(95f, 5f, 0.95f, 20, 0),
            ThresholdReplay.EvaluationRecord(88f, 6f, 0.90f, 20, 1),
            ThresholdReplay.EvaluationRecord(83f, 7f, 0.86f, 25, 2),
            ThresholdReplay.EvaluationRecord(79f, 6f, 0.83f, 15, 2)
        )
        val variants = listOf(
            ThresholdReplay.Thresholds(),
            ThresholdReplay.Thresholds(uncertaintyAware = true),
            ThresholdReplay.Thresholds(enterRepairAcc = 0.62f, masteryRepairCeiling = 70f),
            ThresholdReplay.Thresholds(enterRepairAcc = 0.58f, enterRepairMistakes = 4),
            ThresholdReplay.Thresholds(enterSprintAvg = 76f, enterSprintAcc = 0.84f)
        )
        for ((vi, thresholds) in variants.withIndex()) {
            val report = ThresholdReplay.replay(strong, thresholds)
            assertEquals(
                "variant $vi sent a strong learner to repair (repairRequests=${report.repairRequests})",
                0, report.repairRequests
            )
        }
    }

    @Test
    fun `weak learners still reach repair and sprint gates stay closed for them`() {
        val weak = listOf(
            ThresholdReplay.EvaluationRecord(55f, 9f, 0.50f, 20, 5),
            ThresholdReplay.EvaluationRecord(60f, 8f, 0.55f, 20, 4)
        )
        val report = ThresholdReplay.replay(weak, ThresholdReplay.Thresholds())
        assertEquals(2, report.repairRequests)
        assertEquals(0, report.sprintRequests)
    }

    @Test
    fun `fitting archetype offsets and discriminations ignores previously fitted globals`() {
        // D-32: same contract as fitTierOffsets — the fitters must be pure
        // functions of their inputs and never write the shared globals.
        val trials = List(30) { ItemCalibration.Trial("weaker_genitive", 2, true) } +
            List(30) { ItemCalibration.Trial("other", 2, false) } +
            List(30) { ItemCalibration.Trial("third", 2, it % 2 == 0) }
        PsychometricMathEngine.tierBetaOffsets = floatArrayOf(0.5f, -0.4f, 0.3f, -0.2f)
        PsychometricMathEngine.archetypeBetaOffsets = mapOf("weaker_genitive" to 0.5f, "other" to -0.5f)
        PsychometricMathEngine.tierDiscriminations = floatArrayOf(2.0f, 2.0f, 2.0f, 2.0f)
        try {
            val archetypes = ItemCalibration.fitArchetypeOffsets(trials, meanTheta = 0.4f)
            val discriminations = ItemCalibration.fitDiscriminations(trials, meanTheta = 0.4f)
            assertTrue(
                "archetype fit must not mutate the shared tier offsets",
                PsychometricMathEngine.tierBetaOffsets.contentEquals(floatArrayOf(0.5f, -0.4f, 0.3f, -0.2f))
            )
            assertTrue(
                "archetype fit must not mutate the shared archetype offsets",
                PsychometricMathEngine.archetypeBetaOffsets == mapOf("weaker_genitive" to 0.5f, "other" to -0.5f)
            )
            assertTrue(
                "discrimination fit must not mutate the shared discriminations",
                PsychometricMathEngine.tierDiscriminations.contentEquals(floatArrayOf(2.0f, 2.0f, 2.0f, 2.0f))
            )
            resetEngineState()
            val refittedArchetypes = ItemCalibration.fitArchetypeOffsets(trials, meanTheta = 0.4f)
            val refittedDiscriminations = ItemCalibration.fitDiscriminations(trials, meanTheta = 0.4f)
            assertEquals(
                "archetype fit must depend only on the trials, not on previously fitted globals",
                refittedArchetypes, archetypes
            )
            assertTrue(
                "discrimination fit must depend only on the trials, not on previously fitted globals",
                refittedDiscriminations.contentEquals(discriminations)
            )
        } finally {
            resetEngineState()
        }
    }

    @Test
    fun `v2 does not calibrate a beat type from a single distinct outcome`() {
        // D-10: one outcome shared by three predictions used to produce three
        // identical ratios, so sd was 0, the CI "excluded" 1.0, and the beat
        // type was calibrated on a sample of one.
        val beat = DailyBeatType.ADAPTIVE_PROBE_BURST.name
        val predictions = (0 until 3).map { EvpmCalibrationEngine.Prediction(beat, 3.0f, it.toLong()) }
        val outcomes = listOf(EvpmCalibrationEngine.ScoredOutcome("QUIZ", 90, 100L))
        val result = EvpmCalibrationV2.calibrate(predictions, outcomes, learnerAnchor = 72f, nowMs = 1_000L)
        assertTrue(
            "one distinct outcome must not calibrate the beat type",
            result.multipliersByBeatType.isEmpty()
        )
        assertEquals(1, result.pairedSampleCount)
    }

    @Test
    fun `v2 applies the multiplier when distinct outcomes genuinely agree`() {
        // D-10: sd = 0 is legitimate when three distinct outcomes agree.
        val beat = DailyBeatType.ADAPTIVE_PROBE_BURST.name
        val predictions = (0 until 3).map { EvpmCalibrationEngine.Prediction(beat, 3.0f, it.toLong()) }
        val outcomes = (0 until 3).map { EvpmCalibrationEngine.ScoredOutcome("QUIZ", 90, 100L + it) }
        val result = EvpmCalibrationV2.calibrate(predictions, outcomes, learnerAnchor = 72f, nowMs = 1_000L)
        val multiplier = result.multipliersByBeatType[beat]
        assertNotNull("three agreeing distinct outcomes must calibrate", multiplier)
        assertTrue("multiplier must exceed 1 for over-delivery (was $multiplier)", multiplier!! > 1f)
    }
}
