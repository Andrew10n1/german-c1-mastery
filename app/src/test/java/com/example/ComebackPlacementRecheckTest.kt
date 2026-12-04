package com.example

import android.content.Context
import androidx.room.Room
import androidx.test.core.app.ApplicationProvider
import com.example.ai.GeminiC1Service
import com.example.data.curriculum.C1CurriculumRepository
import com.example.data.local.AppDatabase
import com.example.data.local.DailyActivityEntity
import com.example.domain.engine.DiagnosticController
import com.example.domain.engine.PlacementEngine
import com.example.domain.model.C1Pillar
import kotlinx.coroutines.test.runTest
import org.junit.After
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

/**
 * Comeback hook (4 Dec 2026, Instinct): the placement re-check is only suggested
 * to an already-calibrated learner after a break over ~4 weeks. It is a read-only
 * suggestion and never reopens the first-run gate.
 */
@RunWith(RobolectricTestRunner::class)
@Config(sdk = [35])
class ComebackPlacementRecheckTest {

    private lateinit var db: AppDatabase
    private lateinit var controller: DiagnosticController

    @Before
    fun setUp() {
        val context = ApplicationProvider.getApplicationContext<Context>()
        db = Room.inMemoryDatabaseBuilder(context, AppDatabase::class.java).allowMainThreadQueries().build()
        controller = DiagnosticController(db.diagnosticDao(), C1CurriculumRepository(context), geminiService = GeminiC1Service())
    }

    @After
    fun tearDown() = db.close()

    private suspend fun calibrate() {
        controller.ensureInitialized()
        val answers = C1Pillar.entries.flatMap { p ->
            (1..2).map { PlacementEngine.PlacementAnswer("t-${p.id}-$it", p, 3, true) }
        }
        controller.applyPlacementResult(PlacementEngine.score(answers))
    }

    private suspend fun activeOn(day: Long) =
        db.diagnosticDao().upsertDailyActivity(DailyActivityEntity(day, 1, day * 86_400_000L))

    @Test
    fun `not suggested before the learner is calibrated`() = runTest {
        controller.ensureInitialized()
        activeOn(controller.currentEpochDay() - 60)
        assertFalse(controller.isPlacementRecheckSuggested())
    }

    @Test
    fun `not suggested after a short break`() = runTest {
        calibrate()
        activeOn(controller.currentEpochDay() - 10)
        assertFalse(controller.isPlacementRecheckSuggested())
    }

    @Test
    fun `suggested after a break over four weeks and the first-run gate stays closed`() = runTest {
        calibrate()
        activeOn(controller.currentEpochDay() - 40)
        assertTrue(controller.isPlacementRecheckSuggested())
        assertFalse(controller.isPlacementPending())
    }
}
