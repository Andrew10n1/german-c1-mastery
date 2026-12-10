package com.example.loop

import android.content.Context
import androidx.room.Room
import androidx.test.core.app.ApplicationProvider
import com.example.TestDns
import com.example.ai.GeminiC1Service
import com.example.data.curriculum.C1CurriculumRepository
import com.example.data.local.AppDatabase
import com.example.domain.engine.DailySessionPlanner
import com.example.domain.engine.DiagnosticController
import com.example.domain.engine.SessionDuration
import com.example.domain.engine.SessionProfile
import kotlinx.coroutines.runBlocking
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith
import com.example.SonareRobolectricTestRunner
import org.robolectric.annotation.Config

/**
 * Lane B learning-loop proof, stages Start and Continue (2 Dec 2026, Instinct).
 */
@RunWith(SonareRobolectricTestRunner::class)
@Config(sdk = [35])
class LearningLoopStartContinueTest {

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

    // ------------------------------------------------------------------- Start

    @Test
    fun start_phaseBudgetsAlwaysSumToTheSelectedDuration() {
        for (duration in SessionDuration.entries) {
            for (profile in SessionProfile.entries) {
                val budgets = DailySessionPlanner.phaseBudgets(profile, duration)
                assertEquals(
                    "${profile.id}/${duration.minutes}",
                    duration.minutes,
                    budgets.values.sum()
                )
            }
        }
    }

    @Test
    fun start_selectedDurationReachesTheControlState() = runBlocking {
        controller.ensureInitialized()
        for (minutes in listOf(15, 25, 45)) {
            controller.updateDailyGoal(minutes)
            assertEquals(minutes, controlState().dailyGoalMinutes)
        }
    }

    @Test
    fun start_outOfRangeDurationIsClampedNotStored() = runBlocking {
        controller.ensureInitialized()
        controller.updateDailyGoal(3)
        assertEquals(5, controlState().dailyGoalMinutes)
        controller.updateDailyGoal(500)
        assertEquals(60, controlState().dailyGoalMinutes)
    }

    @Test
    fun start_longerSessionNeverHasFewerBeatsThanAShorterOne() = runBlocking {
        controller.ensureInitialized()
        controller.updateDailyGoal(15)
        val short = controlState().dailySessionQueue
        controller.updateDailyGoal(45)
        val long = controlState().dailySessionQueue
        assertTrue(short.isNotEmpty())
        assertTrue("short=${short.size} long=${long.size}", long.size >= short.size)
    }

    // ---------------------------------------------------------------- Continue

    @Test
    fun continue_badSessionLowersMasteryAndGoodSessionRaisesIt() = runBlocking {
        val items = curriculum.getAllQuizItems().distinctBy { it.id }.take(6)

        controller.ensureInitialized()
        val baseline = db.diagnosticDao().getAllPillarMasteryOnce().sumOf { it.masteryScore.toDouble() }
        items.forEach {
            controller.recordQuizAnswer(it, (it.correctIndex + 1) % it.options.size, isCorrect = false, responseTimeMs = 4_000L)
        }
        val afterBad = db.diagnosticDao().getAllPillarMasteryOnce().sumOf { it.masteryScore.toDouble() }
        val unresolvedBad = db.diagnosticDao().getMistakeLedgerOnce().count { !it.isResolved }

        // A second learner database: the same items answered correctly.
        val context = ApplicationProvider.getApplicationContext<Context>()
        val goodDb = Room.inMemoryDatabaseBuilder(context, AppDatabase::class.java)
            .allowMainThreadQueries()
            .build()
        val goodController = DiagnosticController(goodDb.diagnosticDao(), curriculum, geminiService = GeminiC1Service())
        goodController.ensureInitialized()
        val reset = goodDb.diagnosticDao().getAllPillarMasteryOnce().sumOf { it.masteryScore.toDouble() }
        items.forEach {
            goodController.recordQuizAnswer(it, it.correctIndex, isCorrect = true, responseTimeMs = 4_000L)
        }
        val afterGood = goodDb.diagnosticDao().getAllPillarMasteryOnce().sumOf { it.masteryScore.toDouble() }
        goodDb.close()

        assertTrue("bad $afterBad vs baseline $baseline", afterBad < baseline)
        assertTrue("good $afterGood vs reset $reset", afterGood > reset)
        assertTrue(unresolvedBad >= 1)
    }
}
