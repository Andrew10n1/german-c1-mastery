package com.example

import android.content.Context
import androidx.room.Room
import androidx.test.core.app.ApplicationProvider
import com.example.ai.GeminiC1Service
import com.example.data.curriculum.C1CurriculumRepository
import com.example.data.local.AppDatabase
import com.example.domain.engine.DiagnosticController
import com.example.data.curriculum.PlacementBankLoader
import com.example.domain.engine.PlacementCat
import com.example.domain.engine.PlacementEngine
import com.example.domain.model.C1Pillar
import kotlinx.coroutines.test.runTest
import org.json.JSONObject
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith
import com.example.SonareRobolectricTestRunner
import org.robolectric.annotation.Config

/**
 * Placement -> level-calibration wiring (master-spec section 41: the retained
 * diagnostic establishes the baseline; the profile starts from measured evidence).
 *
 * PlacementEngine.score has pure unit tests; this suite pins the path that actually
 * changes the learner's starting level: the scored placement lands in the pillar
 * mastery table through [DiagnosticController.applyPlacementResult] and flips the
 * calibrated flag only when every pillar carried the minimum evidence.
 */
@RunWith(SonareRobolectricTestRunner::class)
@Config(sdk = [35])
class PlacementApplicationTest {

    private lateinit var db: AppDatabase
    private lateinit var controller: DiagnosticController

    @Before
    fun setUp() {
        val context = ApplicationProvider.getApplicationContext<Context>()
        db = Room.inMemoryDatabaseBuilder(context, AppDatabase::class.java)
            .allowMainThreadQueries()
            .build()
        controller = DiagnosticController(db.diagnosticDao(), C1CurriculumRepository(context), geminiService = GeminiC1Service())
    }

    @After
    fun tearDown() {
        db.close()
    }

    private fun answersFor(pillars: Set<C1Pillar>, tier: Int, correct: Boolean): List<PlacementEngine.PlacementAnswer> =
        pillars.flatMap { pillar ->
            // PlacementEngine's calibration minimum is 2 answers per pillar.
            (1..2).map { n ->
                PlacementEngine.PlacementAnswer(
                    itemId = "test-${pillar.id}-$n",
                    pillar = pillar,
                    difficultyTier = tier,
                    correct = correct
                )
            }
        }

    @Test
    fun `placement is pending on a fresh install and after seeding`() = runTest {
        assertTrue("no config row must read as placement pending", controller.isPlacementPending())
        controller.ensureInitialized()
        assertTrue("seeded priors are not a measurement, placement stays pending", controller.isPlacementPending())
    }

    @Test
    fun `full placement writes measured mastery and clears the pending gate`() = runTest {
        controller.ensureInitialized()
        val result = PlacementEngine.score(answersFor(C1Pillar.entries.toSet(), tier = 3, correct = true))
        assertTrue("two answers per pillar must satisfy the calibration minimum", result.calibrated)

        controller.applyPlacementResult(result)

        assertFalse(controller.isPlacementPending())
        val pillars = db.diagnosticDao().getAllPillarMasteryOnce().associateBy { it.pillarId }
        assertEquals(C1Pillar.entries.size, pillars.size)
        val nominal = pillars.getValue(C1Pillar.NOMINALISIERUNG.id)
        val placed = result.placedPillars.first { it.pillar == C1Pillar.NOMINALISIERUNG }
        assertEquals(placed.masteryScore, nominal.masteryScore, 0.001f)
        assertEquals(placed.confidenceSigma, nominal.confidenceSigma, 0.001f)
        assertEquals(placed.targetDifficultyTier, nominal.targetDifficultyTier)
        assertTrue(
            "all-correct placement must start above the Day-1 prior (48), was ${nominal.masteryScore}",
            nominal.masteryScore > 48f
        )
    }

    @Test
    fun `partial placement keeps the pending gate and priors for unanswered pillars`() = runTest {
        controller.ensureInitialized()
        val answered = setOf(C1Pillar.NOMINALISIERUNG, C1Pillar.KONJUNKTIV)
        val result = PlacementEngine.score(answersFor(answered, tier = 4, correct = true))
        assertFalse("six untouched pillars cannot count as calibrated", result.calibrated)

        controller.applyPlacementResult(result)

        assertTrue("uncalibrated placement must not open the gate", controller.isPlacementPending())
        val pillars = db.diagnosticDao().getAllPillarMasteryOnce().associateBy { it.pillarId }
        assertTrue(
            "answered pillar moves",
            pillars.getValue(C1Pillar.KONJUNKTIV.id).masteryScore > 54f
        )
        assertEquals(
            "unanswered pillar keeps its Day-1 prior",
            45f, pillars.getValue(C1Pillar.SATZGEFUEGE.id).masteryScore, 0.001f
        )
    }

    @Test
    fun `weak placement starts below strong placement on the same wiring`() = runTest {
        controller.ensureInitialized()
        val strong = PlacementEngine.score(answersFor(C1Pillar.entries.toSet(), tier = 4, correct = true))
        val weak = PlacementEngine.score(answersFor(C1Pillar.entries.toSet(), tier = 2, correct = false))

        controller.applyPlacementResult(weak)
        val weakMastery = db.diagnosticDao().getAllPillarMasteryOnce()
            .associateBy { it.pillarId }.getValue(C1Pillar.RHETORIK.id).masteryScore
        controller.applyPlacementResult(strong)
        val strongMastery = db.diagnosticDao().getAllPillarMasteryOnce()
            .associateBy { it.pillarId }.getValue(C1Pillar.RHETORIK.id).masteryScore

        assertTrue("weak placement must pull below the prior", weakMastery < 49f)
        assertTrue("strong placement must land above weak placement", strongMastery > weakMastery)
    }

    @Test
    fun `retaking placement keeps the practice history`() = runTest {
        controller.ensureInitialized()
        val dao = db.diagnosticDao()
        val prior = dao.getAllPillarMasteryOnce().first { it.pillarId == C1Pillar.KONJUNKTIV.id }
        dao.upsertPillarMastery(
            prior.copy(attemptsCount = 40, correctCount = 31, recentStreak = 4, visualSlidesCompleted = 9, activityCompletionCount = 12)
        )
        controller.applyPlacementResult(PlacementEngine.score(answersFor(C1Pillar.entries.toSet(), tier = 3, correct = true)))
        val after = dao.getAllPillarMasteryOnce().first { it.pillarId == C1Pillar.KONJUNKTIV.id }
        assertEquals(40, after.attemptsCount)
        assertEquals(31, after.correctCount)
        assertEquals(4, after.recentStreak)
        assertEquals(9, after.visualSlidesCompleted)
        assertEquals(12, after.activityCompletionCount)
    }

    @Test
    fun `adaptive placement result lands in the pillar table like the fixed form did`() = runTest {
        controller.ensureInitialized()
        val bank = PlacementBankLoader.parse(
            JSONObject(context().assets.open("c1_placement_bank.json").bufferedReader().use { it.readText() })
                .getJSONArray("placementItems")
        )
        // A learner who answers every item at or below difficulty 0.3 correctly and the rest wrongly.
        var state = PlacementCat.State(seed = 17)
        while (true) {
            val item = PlacementCat.nextItem(bank, state) ?: break
            val right = PlacementCat.params(item).b <= 0.3
            val pick = if (right) item.correctIndex else (item.correctIndex + 1) % item.options.size
            state = state.with(PlacementCat.Response(item.id, pick))
        }
        val result = PlacementCat.result(bank, state)
        assertTrue("adaptive run must give every pillar its minimum evidence", result.calibrated)

        controller.applyPlacementResult(result)

        assertFalse(controller.isPlacementPending())
        val pillars = db.diagnosticDao().getAllPillarMasteryOnce().associateBy { it.pillarId }
        for (placed in result.placedPillars) {
            val row = pillars.getValue(placed.pillar.id)
            assertEquals(placed.masteryScore, row.masteryScore, 0.001f)
            assertEquals(placed.confidenceSigma, row.confidenceSigma, 0.001f)
            assertEquals(placed.targetDifficultyTier, row.targetDifficultyTier)
        }
    }

    @Test
    fun `zero and constrained placement preserve unmeasured rows and restored check-in writes once`() = runTest {
        controller.ensureInitialized()
        val dao = db.diagnosticDao()
        val existing = dao.getAllPillarMasteryOnce().associateBy { it.pillarId }
        val kept = existing.getValue(C1Pillar.RHETORIK.id).copy(
            masteryScore = 72f, confidenceSigma = 8f, targetDifficultyTier = 4,
            attemptsCount = 23, correctCount = 16, recentStreak = 2,
            visualSlidesCompleted = 6, lastPracticedAt = 91L, activityCompletionCount = 12
        )
        val measured = existing.getValue(C1Pillar.KONJUNKTIV.id).copy(masteryScore = 31f, lastPracticedAt = 73L)
        dao.upsertPillarMastery(kept)
        dao.upsertPillarMastery(measured)
        val config = requireNotNull(dao.getControllerConfigOnce()).copy(diagnosticCalibrated = true)
        dao.upsertControllerConfig(config)
        val dir = java.nio.file.Files.createTempDirectory("placement-evidence").toFile()
        try {
            val levels = com.example.domain.engine.LevelHistoryStore(dir)
            val skills = com.example.domain.engine.CheckInSkillStore(dir)
            levels.append(10L, 0.0, 0.7, "B2.2", true)
            val start = PlacementCat.State(seed = 75L)
            val retired = PlacementEngine.PlacementItem(
                "retired-original-word", C1Pillar.ADJEKTIV_NOMEN, 4, "Fixture", listOf("a", "b"), 0, "Fixture",
                excludeFromAssessment = true
            )
            val legacy = start.with(PlacementCat.Response(retired.id, 0))
            val retiredOnly = PlacementCat.assessedState(listOf(retired), legacy)
            assertEquals(start, retiredOnly)
            val noSignal = PlacementCat.result(PlacementCat.assessedBank(listOf(retired)), retiredOnly)
            val before = dao.getAllPillarMasteryOnce()
            val noSignalNote = controller.completePlacementMeasurement(retiredOnly, noSignal, true, dir, 20L)
            assertTrue(requireNotNull(noSignalNote).contains("Keine Grammatikbereiche"))
            assertEquals(before, dao.getAllPillarMasteryOnce())
            assertEquals(config, dao.getControllerConfigOnce())
            assertEquals(listOf(10L), levels.load().map { it.timeMs })
            assertTrue(skills.load().isEmpty())
            assertTrue(dao.getControllerDecisionRecords().isEmpty())

            val item = PlacementEngine.PlacementItem(
                "single-fixture", C1Pillar.KONJUNKTIV, 2, "Fixture", listOf("a", "b"), 0, "Fixture"
            )
            // A genuinely completed constrained bank, not user abandonment of the normal bank.
            val truncatedBank = listOf(item)
            val completed = start.with(PlacementCat.Response(requireNotNull(PlacementCat.nextItem(truncatedBank, start)).id, 0))
            assertEquals(null, PlacementCat.nextItem(truncatedBank, completed))
            val partial = PlacementCat.result(truncatedBank, completed)
            assertEquals(listOf(C1Pillar.KONJUNKTIV), partial.measuredPillars.map { it.pillar })
            assertFalse(partial.calibrated)
            controller.completePlacementMeasurement(completed, partial, false, dir, 30L)
            val afterInitial = dao.getAllPillarMasteryOnce().associateBy { it.pillarId }
            assertEquals(before.associateBy { it.pillarId } - measured.pillarId, afterInitial - measured.pillarId)
            assertEquals(measured.lastPracticedAt, afterInitial.getValue(measured.pillarId).lastPracticedAt)
            assertEquals(config, dao.getControllerConfigOnce())
            assertFalse(controller.isPlacementPending())
            assertEquals(listOf(10L, 30L), levels.load().map { it.timeMs })
            assertEquals(listOf("GRAMMATIK"), skills.load().map { it.skill })

            val checkState = completed.copy(seed = 76L, responses = listOf(PlacementCat.Response(item.id, 1)))
            val later = PlacementCat.result(truncatedBank, checkState)
            val note = controller.completePlacementMeasurement(checkState, later, true, dir, 40L)
            val afterCheckIn = dao.getAllPillarMasteryOnce().associateBy { it.pillarId }
            assertTrue(afterCheckIn.getValue(measured.pillarId).masteryScore != afterInitial.getValue(measured.pillarId).masteryScore)
            assertEquals(kept, afterCheckIn.getValue(kept.pillarId))
            assertEquals(measured.lastPracticedAt, afterCheckIn.getValue(measured.pillarId).lastPracticedAt)

            val legacyMixed = checkState.copy(responses = listOf(PlacementCat.Response(retired.id, 0)) + checkState.responses)
            val restored = PlacementCat.assessedState(truncatedBank + retired,
                requireNotNull(PlacementCat.State.decode(legacyMixed.encode())))
            assertEquals(checkState, restored)
            val reopened = DiagnosticController(dao, C1CurriculumRepository(context()), geminiService = GeminiC1Service())
            val repeated = reopened.completePlacementMeasurement(restored, PlacementCat.result(truncatedBank, restored), true, dir, 90L)
            assertEquals(note, repeated)
            assertEquals(afterCheckIn, dao.getAllPillarMasteryOnce().associateBy { it.pillarId })
            assertEquals(listOf(10L, 30L, 40L), levels.load().map { it.timeMs })
            assertEquals(listOf(30L, 40L), skills.load().map { it.timeMs })
            assertEquals(2, dao.getControllerDecisionRecords().count { it.decisionType == "PLACEMENT_COMPLETION" })
        } finally {
            dir.deleteRecursively()
        }
    }

    @Test
    fun `upgrade after v1 mixed receipt cannot reblend or record a v3 measurement`() = runTest {
        controller.ensureInitialized()
        val dao = db.diagnosticDao()
        val legit = PlacementEngine.PlacementItem("valid", C1Pillar.KONJUNKTIV, 2,
            "Fixture", listOf("a", "b"), 0, "Fixture")
        val retired = legit.copy(id = "old-cloze", excludeFromAssessment = true)
        val speaking = legit.copy(id = "demo", skill = PlacementEngine.PlacementSkill.SPRECHEN)
        val bank = listOf(legit, retired, speaking)
        val legacyDraft = PlacementCat.State(711L, listOf(PlacementCat.Response(legit.id, 0),
            PlacementCat.Response(speaking.id, 0), PlacementCat.Response(retired.id, 0)))
        val historicState = legacyDraft.copy(responses = legacyDraft.responses.filterNot { it.itemId == speaking.id })
        val historicalHash = java.security.MessageDigest.getInstance("SHA-256")
            .digest(historicState.encode().toByteArray(Charsets.UTF_8)).joinToString("") { "%02x".format(it.toInt() and 0xff) }
        val oldReceipt = com.example.data.local.ControllerDecisionRecordEntity(
            "placement:check-in:$historicalHash", "PLACEMENT_COMPLETION", "check-in", "Already completed",
            "[]", "placement-completion-v1", 12L
        )
        val earlier = dao.getAllPillarMasteryOnce().single { it.pillarId == legit.pillar.id }
        val blendedBeforeCrash = earlier.copy(masteryScore = 54f, lastPracticedAt = 17L)
        dao.commitPlacementCompletion(oldReceipt, listOf(blendedBeforeCrash), false)
        val dir = java.nio.file.Files.createTempDirectory("placement-upgrade-cut").toFile()
        try {
            val levels = com.example.domain.engine.LevelHistoryStore(dir)
            val skills = com.example.domain.engine.CheckInSkillStore(dir)
            levels.append(12L, 0.1, 0.4, "B2", true, oldReceipt.decisionId, "controlled-tasks-v2:GRAMMATIK=2")
            val loaded = requireNotNull(PlacementCat.State.decode(legacyDraft.encode()))
            val oldInput = PlacementCat.preClampReceiptState(bank, loaded)
            val clean = PlacementCat.assessedState(bank, loaded)
            assertEquals(historicState, oldInput)
            assertEquals(listOf(legit.id), clean.responses.map { it.itemId })
            assertTrue(oldInput.encode() != clean.encode())
            val reopened = DiagnosticController(dao, C1CurriculumRepository(context()), geminiService = GeminiC1Service())
            assertEquals(oldReceipt, reopened.priorPlacementCompletion(oldInput, true))
            assertEquals(null, reopened.priorPlacementCompletion(oldInput, false))
            val before = dao.getAllPillarMasteryOnce()
            val config = dao.getControllerConfigOnce()
            val result = PlacementCat.result(PlacementCat.assessedBank(bank), clean)
            assertTrue(result.hasMeasuredEvidence)
            assertEquals("Already completed", reopened.completePlacementMeasurement(clean, result, true, dir, 42L,
                oldAssessedState = oldInput))
            assertEquals(before, dao.getAllPillarMasteryOnce())
            assertEquals(config, dao.getControllerConfigOnce())
            assertEquals(listOf(oldReceipt), dao.getControllerDecisionRecords())
            assertEquals(listOf(12L), levels.load().map { it.timeMs })
            assertEquals(listOf("controlled-tasks-v2:GRAMMATIK=2"), levels.load().map { it.coverageKey })
            assertTrue(skills.load().isEmpty())
        } finally {
            dir.deleteRecursively()
        }
    }

    @Test
    fun `upgrade preserves v2 receipt for a completed mixed dictation check in`() = runTest {
        controller.ensureInitialized()
        val dao = db.diagnosticDao()
        val legit = PlacementEngine.PlacementItem("valid", C1Pillar.KONJUNKTIV, 2,
            "Fixture", listOf("a", "b"), 0, "Fixture")
        val cloze = legit.copy(id = "old-cloze", excludeFromAssessment = true)
        val diktat = legit.copy(id = "old-diktat", skill = PlacementEngine.PlacementSkill.HOEREN,
            audioAsset = "clip.mp3", excludeFromAssessment = true)
        val bank = listOf(legit, cloze, diktat)
        val draft = PlacementCat.State(711L, bank.map { PlacementCat.Response(it.id, 0) })
        val v2 = draft.copy(responses = listOf(draft.responses[0], draft.responses[2]))
        assertEquals(v2, PlacementCat.preDictationHoldReceiptState(bank, draft))
        val hash = java.security.MessageDigest.getInstance("SHA-256")
            .digest(v2.encode().toByteArray(Charsets.UTF_8)).joinToString("") { "%02x".format(it.toInt() and 0xff) }
        val receipt = com.example.data.local.ControllerDecisionRecordEntity(
            "placement:check-in:$hash", "PLACEMENT_COMPLETION", "check-in", "Already completed before dictation hold",
            "[]", "placement-completion-v2", 12L
        )
        dao.commitPlacementCompletion(receipt, emptyList(), false)
        val dir = java.nio.file.Files.createTempDirectory("placement-dictation-cut").toFile()
        try {
            val levels = com.example.domain.engine.LevelHistoryStore(dir)
            levels.append(12L, 0.1, 0.4, "B2", true, receipt.decisionId, "controlled-tasks-v3:HOEREN=1")
            val clean = PlacementCat.assessedState(bank, draft)
            assertEquals(listOf(legit.id), clean.responses.map { it.itemId })
            val reopened = DiagnosticController(dao, C1CurriculumRepository(context()), geminiService = GeminiC1Service())
            val current = dao.getAllPillarMasteryOnce()
            val result = PlacementCat.result(PlacementCat.assessedBank(bank), clean)
            assertEquals(null, reopened.priorPlacementCompletion(v2, true))
            assertEquals(null, reopened.priorPlacementCompletion(v2, false, "placement-completion-v2"))
            assertEquals("Already completed before dictation hold", reopened.completePlacementMeasurement(
                clean, result, true, dir, 42L, oldAssessedState = PlacementCat.preClampReceiptState(bank, draft),
                preDictationHoldState = v2))
            assertEquals(current, dao.getAllPillarMasteryOnce())
            assertEquals(listOf(receipt), dao.getControllerDecisionRecords())
            assertEquals(listOf("controlled-tasks-v3:HOEREN=1"), levels.load().map { it.coverageKey })
        } finally {
            dir.deleteRecursively()
        }
    }

    private fun context(): Context = ApplicationProvider.getApplicationContext()
}
