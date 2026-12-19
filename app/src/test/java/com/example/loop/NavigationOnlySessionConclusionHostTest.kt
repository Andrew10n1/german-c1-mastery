package com.example.loop

import android.app.Application
import android.content.Context
import androidx.room.Room
import androidx.test.core.app.ApplicationProvider
import com.example.SonareRobolectricTestRunner
import com.example.data.curriculum.C1CurriculumRepository
import com.example.data.local.AppDatabase
import com.example.data.local.ControllerConfigEntity
import com.example.domain.engine.DiagnosticController
import com.example.domain.engine.GeminiCoachingPort
import com.example.domain.model.C1Pillar
import com.example.domain.model.C1SkillDomain
import com.example.domain.model.ControllerStrategyMode
import java.lang.reflect.Proxy
import kotlinx.coroutines.runBlocking
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.annotation.Config

@RunWith(SonareRobolectricTestRunner::class)
@Config(sdk = [35], application = Application::class)
class NavigationOnlySessionConclusionHostTest {
    private fun openDb(): AppDatabase = Room.inMemoryDatabaseBuilder(
        ApplicationProvider.getApplicationContext<Context>(), AppDatabase::class.java
    ).allowMainThreadQueries().build()

    private fun controller(db: AppDatabase): DiagnosticController {
        val port = Proxy.newProxyInstance(GeminiCoachingPort::class.java.classLoader, arrayOf(GeminiCoachingPort::class.java)) { _, method, _ ->
            error("Session conclusion must be local; unexpected AI call ${method.name}")
        } as GeminiCoachingPort
        return DiagnosticController(db.diagnosticDao(), C1CurriculumRepository(ApplicationProvider.getApplicationContext()),
            port)
    }

    private suspend fun withDb(body: suspend (AppDatabase) -> Unit) {
        val db = openDb()
        try { body(db) } finally { db.close() }
    }

    @Test fun navigationOnlyPreservesActivityAndDoesNotCreateACoachReview() = runBlocking {
        withDb { db ->
            val engine = controller(db)
            val today = engine.currentEpochDay()
            val dao = db.diagnosticDao()
            val yesterday = ControllerConfigEntity(strategyModeId = ControllerStrategyMode.PARETO_80_20.id,
                dailyGoalMinutes = 20, minutesToday = 15, streakDays = 4, totalXp = 770,
                lastActiveEpochDay = today - 1, diagnosticCalibrated = false)
            dao.upsertControllerConfig(yesterday)
            val before = dao.getControllerDecisionRecords()
            val closed = engine.concludeDailyStintAndAdapt(completedSectorsCount = 0, nextStintOffset = 1,
                sessionStartedAtMs = System.currentTimeMillis() - 15 * 60_000L, plannedDurationMinutes = 20)
            assertEquals(yesterday, dao.getControllerConfigOnce())
            assertNull(dao.getDailyActivity(today))
            assertEquals(before, dao.getControllerDecisionRecords())
            assertTrue(dao.getAllPillarMasteryOnce().isEmpty())
            assertEquals(0, closed.completedSectorsCount)
            assertEquals(0, closed.scoredAssessmentCount)
            assertEquals(15, closed.elapsedDurationMinutes)
            assertNull(closed.coachDebrief)
            assertNull(closed.sessionAccuracyPercent)
        }
    }

    @Test fun aRealEarlierAssessmentFromTheRestoredSessionStillCountsAfterSkippingTheBeat() = runBlocking {
        withDb { db ->
            val engine = controller(db)
            val today = engine.currentEpochDay()
            val dao = db.diagnosticDao()
            val opened = System.currentTimeMillis() - 120_000L
            engine.recordVisualSlideProgress(C1Pillar.RHETORIK, 0, true,
                checkpointScope = "navigation-close-fixture", assessedSkill = C1SkillDomain.PRAGMATICS)
            val closed = engine.concludeDailyStintAndAdapt(completedSectorsCount = 0, nextStintOffset = 1,
                sessionStartedAtMs = System.currentTimeMillis(), plannedDurationMinutes = 20,
                assessmentWindowStartMs = opened)
            assertEquals(0, closed.completedSectorsCount)
            assertEquals(1, closed.scoredAssessmentCount)
            assertEquals(100, closed.averageScorePercent)
            assertEquals(1, closed.coachDebrief?.scoredTaskCount)
            assertNotNull(dao.getDailyActivity(today))
            assertEquals(1, dao.getScoredLearningObservationsSince(opened).size)
        }
    }

    @Test fun aCompletedUnscoredTaskRetainsTheExistingConcludePath() = runBlocking {
        withDb { db ->
            val engine = controller(db)
            val today = engine.currentEpochDay()
            val dao = db.diagnosticDao()
            val closed = engine.concludeDailyStintAndAdapt(completedSectorsCount = 1, nextStintOffset = 1,
                sessionStartedAtMs = System.currentTimeMillis() - 180_000L, plannedDurationMinutes = 20)
            assertEquals(1, closed.completedSectorsCount)
            assertEquals(0, closed.scoredAssessmentCount)
            assertNotNull(closed.coachDebrief)
            assertEquals(3, dao.getControllerConfigOnce()?.minutesToday)
            assertNotNull(dao.getDailyActivity(today))
        }
    }
}
