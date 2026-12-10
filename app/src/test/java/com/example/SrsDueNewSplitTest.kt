package com.example

import android.content.Context
import androidx.room.Room
import androidx.test.core.app.ApplicationProvider
import com.example.data.curriculum.C1CurriculumRepository
import com.example.data.local.AppDatabase
import com.example.data.local.SrsCardStateEntity
import com.example.domain.engine.DiagnosticController
import com.example.domain.engine.MasterControlState
import com.example.ai.GeminiC1Service
import kotlinx.coroutines.test.runTest
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith
import com.example.SonareRobolectricTestRunner
import org.robolectric.annotation.Config

/**
 * Regression for the due/new display split (26 Nov 2026, Instinct):
 * dueSrsCount keeps queue semantics (includes first-time introductions),
 * while reviewDueSrsCount (has SRS state, due now) and newSrsCount (never
 * studied) split it for display. A fresh profile must not look overdue.
 */
@RunWith(SonareRobolectricTestRunner::class)
@Config(sdk = [35])
class SrsDueNewSplitTest {
    private lateinit var db: AppDatabase
    private lateinit var controller: DiagnosticController

    @Before
    fun setUp() {
        val context = ApplicationProvider.getApplicationContext<Context>()
        db = Room.inMemoryDatabaseBuilder(context, AppDatabase::class.java)
            .allowMainThreadQueries()
            .build()
        controller = DiagnosticController(
            db.diagnosticDao(),
            C1CurriculumRepository(context),
            savedVocabularyDao = db.savedVocabularyDao(),
            geminiService = GeminiC1Service()
        )
    }

    @After
    fun tearDown() {
        db.close()
    }

    private suspend fun buildState(): MasterControlState {
        return controller.buildMasterControlState(
            pillars = db.diagnosticDao().getAllPillarMasteryOnce(),
            errorPatterns = db.diagnosticDao().getErrorPatternsOnce(),
            srsStates = db.diagnosticDao().getAllSrsStatesOnce(),
            recentLogs = db.diagnosticDao().getRecentLogsOnce(),
            configEntity = db.diagnosticDao().getControllerConfigOnce(),
            savedWords = db.savedVocabularyDao().getAllOnce()
        )
    }

    private suspend fun seedAndBuild(): MasterControlState {
        // Seeds config and pillar mastery on a fresh database.
        controller.recordPilotSectionCheckpoint("unit_seed", 1)
        return buildState()
    }

    @Test
    fun `fresh profile counts everything as new, nothing as overdue`() = runTest {
        val state = seedAndBuild()
        assertTrue("fresh profile should offer introductions", state.dueSrsCount > 0)
        assertEquals(0, state.reviewDueSrsCount)
        assertEquals(state.dueSrsCount, state.newSrsCount)
    }

    @Test
    fun `due reviewed card is counted separately from new introductions`() = runTest {
        val fresh = seedAndBuild()
        val target = fresh.orderedSrsCards.first().card.id
        val now = System.currentTimeMillis()
        db.diagnosticDao().upsertSrsState(
            SrsCardStateEntity(
                cardId = target,
                stabilityDays = 1f,
                difficulty = 5f,
                repetitions = 2,
                lapses = 0,
                nextReviewAt = now - 60_000L,
                lastQuality = 4,
                lastReviewedAt = now - 86_400_000L
            )
        )
        val state = buildState()
        assertEquals(1, state.reviewDueSrsCount)
        assertEquals(fresh.newSrsCount - 1, state.newSrsCount)
        assertEquals(fresh.dueSrsCount, state.dueSrsCount)
    }

    @Test
    fun `scheduled card not yet due is excluded from both counts`() = runTest {
        val fresh = seedAndBuild()
        val target = fresh.orderedSrsCards.first().card.id
        val now = System.currentTimeMillis()
        db.diagnosticDao().upsertSrsState(
            SrsCardStateEntity(
                cardId = target,
                stabilityDays = 365f,
                difficulty = 2f,
                repetitions = 5,
                lapses = 0,
                nextReviewAt = now + 86_400_000L * 30,
                lastQuality = 5,
                lastReviewedAt = now
            )
        )
        val state = buildState()
        assertEquals(0, state.reviewDueSrsCount)
        assertEquals(fresh.newSrsCount - 1, state.newSrsCount)
        assertEquals(fresh.dueSrsCount - 1, state.dueSrsCount)
    }
}
