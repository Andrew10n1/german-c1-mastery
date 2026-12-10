package com.example.loop

import android.content.Context
import androidx.room.Room
import androidx.test.core.app.ApplicationProvider
import com.example.TestDns
import com.example.ai.GeminiC1Service
import com.example.data.curriculum.C1CurriculumRepository
import com.example.data.local.AppDatabase
import com.example.domain.engine.DiagnosticController
import com.example.domain.engine.PlacementEngine
import com.example.domain.model.C1Pillar
import kotlinx.coroutines.runBlocking
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Assert.fail
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith
import com.example.SonareRobolectricTestRunner
import org.robolectric.annotation.Config

/**
 * Lane K (3 Dec 2026, Instinct): adaptive queue composition proof.
 *
 * The spec's promise is that the controller adapts the NEXT session to what just
 * happened. Lane B proved the queue is structurally sound and that mistakes land
 * in state; this suite proves the composition itself reacts: a bad session puts
 * mistake-repair into the next queue, a good session leaves the queue on the
 * planned track, and a weak placement steers the queue toward the weak pillar.
 */
@RunWith(SonareRobolectricTestRunner::class)
@Config(sdk = [35])
class AdaptiveQueueCompositionTest {

    private lateinit var db: AppDatabase
    private lateinit var controller: DiagnosticController
    private lateinit var curriculum: C1CurriculumRepository

    @Before
    fun setUp() {
        TestDns.install()
        val context = ApplicationProvider.getApplicationContext<Context>()
        db = Room.inMemoryDatabaseBuilder(context, AppDatabase::class.java)
            .allowMainThreadQueries()
            .build()
        curriculum = C1CurriculumRepository(context)
        controller = DiagnosticController(db.diagnosticDao(), curriculum, geminiService = GeminiC1Service())
    }

    @After
    fun tearDown() {
        db.close()
    }

    private suspend fun controlState() = controller.buildMasterControlState(
        pillars = db.diagnosticDao().getAllPillarMasteryOnce(),
        errorPatterns = db.diagnosticDao().getErrorPatternsOnce(),
        srsStates = db.diagnosticDao().getAllSrsStatesOnce(),
        recentLogs = db.diagnosticDao().getRecentLogsOnce(),
        configEntity = db.diagnosticDao().getControllerConfigOnce(),
        mistakes = db.diagnosticDao().getMistakeLedgerOnce(),
        unitProgress = db.diagnosticDao().getRepoUnitProgressOnce()
    )

    /** Same watchdog pattern as LearningLoopQueueTest: a stuck queue build fails with a stack trace. */
    private fun <T> withWatchdog(timeoutMs: Long = 60_000L, block: suspend () -> T): T {
        var result: Result<T>? = null
        val worker = Thread { result = runCatching { runBlocking { block() } } }
        worker.isDaemon = true
        worker.start()
        worker.join(timeoutMs)
        if (worker.isAlive) {
            val trace = worker.stackTrace.take(60).joinToString("\n") { "    at $it" }
            worker.interrupt()
            fail("Hung for more than $timeoutMs ms. Worker stack:\n$trace")
        }
        return result!!.getOrThrow()
    }

    @Test
    fun badSession_nextQueueCarriesRepairForTheMistakes() = withWatchdog {
        controller.ensureInitialized()
        controller.updateDailyGoal(25)
        val baselineIds = controlState().dailySessionQueue.map { it.id }

        val items = curriculum.getAllQuizItems().distinctBy { it.id }.take(4)
        items.forEach {
            controller.recordQuizAnswer(
                it, (it.correctIndex + 1) % it.options.size, isCorrect = false, responseTimeMs = 4_000L
            )
        }

        val after = controlState()
        assertTrue("wrong answers must open mistakes", after.unresolvedMistakes.isNotEmpty())
        val allBeats = after.dailySessionQueue + after.availableSessionBeats
        val repairBeats = allBeats.filter { it.id.startsWith("beat_probe_repair") }
        assertTrue(
            "a mistake-repair beat must be offered after a bad session; beats: ${allBeats.map { it.id }}",
            repairBeats.isNotEmpty()
        )
        val mistakePillarIds = after.unresolvedMistakes.map { it.pillarId }.toSet()
        val mistakeItemIds = after.unresolvedMistakes.map { it.sourceItemId }.toSet()
        assertTrue(
            "the repair beat must target the mistaken pillar or the mistaken items",
            repairBeats.any { beat ->
                beat.targetPillar.id in mistakePillarIds ||
                    beat.quizProbes.any { probe -> probe.id in mistakeItemIds }
            }
        )
        assertNotEquals(
            "the next queue must not be the pre-mistake queue",
            baselineIds, after.dailySessionQueue.map { it.id }
        )
    }

    @Test
    fun goodSession_nextQueueKeepsThePlannedTrackWithoutRepair() = withWatchdog {
        controller.ensureInitialized()
        controller.updateDailyGoal(25)

        val items = curriculum.getAllQuizItems().distinctBy { it.id }.take(4)
        items.forEach {
            controller.recordQuizAnswer(it, it.correctIndex, isCorrect = true, responseTimeMs = 4_000L)
        }

        val after = controlState()
        assertTrue("a clean session must not open mistakes", after.unresolvedMistakes.isEmpty())
        val allBeats = after.dailySessionQueue + after.availableSessionBeats
        assertTrue(
            "no repair beat may appear after a good session",
            allBeats.none { it.id.startsWith("beat_probe_repair") }
        )
        assertTrue("queue must stay populated", after.dailySessionQueue.isNotEmpty())
    }

    @Test
    fun goodVsBadSession_produceDifferentNextQueues() = withWatchdog {
        val context = ApplicationProvider.getApplicationContext<Context>()
        val dbGood = Room.inMemoryDatabaseBuilder(context, AppDatabase::class.java)
            .allowMainThreadQueries().build()
        val dbBad = Room.inMemoryDatabaseBuilder(context, AppDatabase::class.java)
            .allowMainThreadQueries().build()
        try {
            val curriculumGood = C1CurriculumRepository(context)
            val curriculumBad = C1CurriculumRepository(context)
            val good = DiagnosticController(dbGood.diagnosticDao(), curriculumGood, geminiService = GeminiC1Service())
            val bad = DiagnosticController(dbBad.diagnosticDao(), curriculumBad, geminiService = GeminiC1Service())
            good.ensureInitialized()
            bad.ensureInitialized()
            good.updateDailyGoal(25)
            bad.updateDailyGoal(25)

            val itemsGood = curriculumGood.getAllQuizItems().distinctBy { it.id }.take(4)
            val itemsBad = curriculumBad.getAllQuizItems().distinctBy { it.id }.take(4)
            assertEquals("same content pool for both scenarios", itemsGood.map { it.id }, itemsBad.map { it.id })
            itemsGood.forEach {
                good.recordQuizAnswer(it, it.correctIndex, isCorrect = true, responseTimeMs = 4_000L)
            }
            itemsBad.forEach {
                bad.recordQuizAnswer(it, (it.correctIndex + 1) % it.options.size, isCorrect = false, responseTimeMs = 4_000L)
            }

            val goodState = good.buildMasterControlState(
                pillars = dbGood.diagnosticDao().getAllPillarMasteryOnce(),
                errorPatterns = dbGood.diagnosticDao().getErrorPatternsOnce(),
                srsStates = dbGood.diagnosticDao().getAllSrsStatesOnce(),
                recentLogs = dbGood.diagnosticDao().getRecentLogsOnce(),
                configEntity = dbGood.diagnosticDao().getControllerConfigOnce(),
                mistakes = dbGood.diagnosticDao().getMistakeLedgerOnce(),
                unitProgress = dbGood.diagnosticDao().getRepoUnitProgressOnce()
            )
            val badState = bad.buildMasterControlState(
                pillars = dbBad.diagnosticDao().getAllPillarMasteryOnce(),
                errorPatterns = dbBad.diagnosticDao().getErrorPatternsOnce(),
                srsStates = dbBad.diagnosticDao().getAllSrsStatesOnce(),
                recentLogs = dbBad.diagnosticDao().getRecentLogsOnce(),
                configEntity = dbBad.diagnosticDao().getControllerConfigOnce(),
                mistakes = dbBad.diagnosticDao().getMistakeLedgerOnce(),
                unitProgress = dbBad.diagnosticDao().getRepoUnitProgressOnce()
            )

            assertNotEquals(
                "good and bad sessions on identical content must not produce the same next queue",
                goodState.dailySessionQueue.map { it.id },
                badState.dailySessionQueue.map { it.id }
            )
            assertTrue(
                "the bad-session queue must offer repair, the good-session queue must not",
                (badState.dailySessionQueue + badState.availableSessionBeats)
                    .any { it.id.startsWith("beat_probe_repair") } &&
                    (goodState.dailySessionQueue + goodState.availableSessionBeats)
                        .none { it.id.startsWith("beat_probe_repair") }
            )
        } finally {
            dbGood.close()
            dbBad.close()
        }
    }

    @Test
    fun weakPlacement_steersTheNextQueueTowardTheWeakPillar() = withWatchdog {
        controller.ensureInitialized()
        controller.updateDailyGoal(25)
        val weak = C1Pillar.KONJUNKTIV
        val answers = C1Pillar.entries.flatMap { pillar ->
            // PlacementEngine's calibration minimum is 2 answers per pillar; the weak
            // pillar fails at a low tier, the rest pass at a higher tier.
            val correct = pillar != weak
            val tier = if (correct) 4 else 2
            (1..2).map { n ->
                PlacementEngine.PlacementAnswer(
                    itemId = "lanek-${pillar.id}-$n",
                    pillar = pillar,
                    difficultyTier = tier,
                    correct = correct
                )
            }
        }
        val result = PlacementEngine.score(answers)
        assertTrue("full placement must calibrate", result.calibrated)
        controller.applyPlacementResult(result)
        assertFalse(controller.isPlacementPending())

        val state = controlState()
        val weakest = state.pillarSnapshots.minByOrNull { it.mastery }
        assertEquals(
            "the failed pillar must be the weakest snapshot, was ${weakest?.pillar}",
            weak, weakest?.pillar
        )
        assertTrue(
            "the next queue must contain work aimed at the weak pillar",
            state.dailySessionQueue.any { it.targetPillar == weak } ||
                state.availableSessionBeats.any { it.targetPillar == weak }
        )
    }
}
