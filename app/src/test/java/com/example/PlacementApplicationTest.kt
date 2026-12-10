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

    private fun context(): Context = ApplicationProvider.getApplicationContext()
}
