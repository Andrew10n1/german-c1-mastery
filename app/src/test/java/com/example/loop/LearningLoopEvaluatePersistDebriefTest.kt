package com.example.loop

import android.app.Application
import android.content.Context
import android.os.Looper
import androidx.room.Room
import androidx.test.core.app.ApplicationProvider
import com.example.TestDns
import com.example.ai.GeminiC1Service
import com.example.data.curriculum.C1CurriculumRepository
import com.example.data.local.AppDatabase
import com.example.domain.engine.DiagnosticController
import com.example.domain.model.C1QuizItem
import com.example.ui.MainViewModel
import kotlinx.coroutines.async
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.runBlocking
import kotlinx.coroutines.withTimeout
import kotlinx.coroutines.yield
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Assert.fail
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith
import com.example.SonareRobolectricTestRunner
import org.robolectric.Shadows.shadowOf
import org.robolectric.annotation.Config

/**
 * Lane B learning-loop proof, stages Evaluate, Persist and Debrief (2 Dec 2026, Instinct).
 * Each test drives the real controller against an in-memory Room database. Nothing is
 * mocked: answers go in through recordQuizAnswer, the session is closed through
 * concludeDailyStintAndAdapt, and the assertions read what the learner and the coach get.
 */
@RunWith(SonareRobolectricTestRunner::class)
@Config(sdk = [35])
class LearningLoopEvaluatePersistDebriefTest {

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

    private fun items(count: Int, skip: Int = 0): List<C1QuizItem> =
        curriculum.getAllQuizItems().distinctBy { it.id }.drop(skip).take(count)

    private fun wrongIndex(item: C1QuizItem): Int = (item.correctIndex + 1) % item.options.size

    private suspend fun answer(item: C1QuizItem, correct: Boolean) {
        val index = if (correct) item.correctIndex else wrongIndex(item)
        controller.recordQuizAnswer(item, index, isCorrect = correct, responseTimeMs = 4_000L)
    }

    // ---------------------------------------------------------------- Evaluate

    @Test
    fun evaluate_accuracyAndScoreFollowTheAnswersGiven() = runBlocking {
        controller.ensureInitialized()
        val start = System.currentTimeMillis()
        Thread.sleep(5)
        val quiz = items(4)
        answer(quiz[0], true)
        answer(quiz[1], false)
        answer(quiz[2], false)
        answer(quiz[3], false)

        val summary = controller.concludeDailyStintAndAdapt(
            completedSectorsCount = 4, nextStintOffset = 1,
            sessionStartedAtMs = start, plannedDurationMinutes = 25
        )
        assertEquals(25, summary.sessionAccuracyPercent)
        assertEquals(4, summary.scoredAssessmentCount)
        assertEquals(25, summary.averageScorePercent)
        assertEquals(4, summary.completedSectorsCount)
    }

    @Test
    fun evaluate_answersFromBeforeTheSessionAreNotCounted() = runBlocking {
        controller.ensureInitialized()
        val earlier = items(2)
        answer(earlier[0], false)
        answer(earlier[1], false)
        Thread.sleep(5)
        val start = System.currentTimeMillis()
        Thread.sleep(5)
        answer(items(1, skip = 2).single(), true)

        val summary = controller.concludeDailyStintAndAdapt(
            completedSectorsCount = 1, nextStintOffset = 1,
            sessionStartedAtMs = start, plannedDurationMinutes = 10
        )
        assertEquals(100, summary.sessionAccuracyPercent)
        assertEquals(1, summary.scoredAssessmentCount)
    }

    @Test
    fun evaluate_elapsedMinutesAreMeasuredNotAssumed() = runBlocking {
        controller.ensureInitialized()
        val start = System.currentTimeMillis() - 12 * 60_000L - 5_000L
        answer(items(1).single(), true)

        val summary = controller.concludeDailyStintAndAdapt(
            completedSectorsCount = 1, nextStintOffset = 1,
            sessionStartedAtMs = start, plannedDurationMinutes = 25
        )
        assertEquals(12, summary.elapsedDurationMinutes)
        assertEquals(25, summary.plannedDurationMinutes)
        val calibration = db.diagnosticDao().getControllerDecisionRecords()
            .single { it.decisionType == "SESSION_DURATION_CALIBRATION" }
        assertEquals("12/25", calibration.selectedAction)
    }

    @Test
    fun evaluate_sessionWithoutAnswersClaimsNoScore() = runBlocking {
        controller.ensureInitialized()
        val start = System.currentTimeMillis()
        Thread.sleep(5)

        val summary = controller.concludeDailyStintAndAdapt(
            completedSectorsCount = 0, nextStintOffset = 1,
            sessionStartedAtMs = start, plannedDurationMinutes = 10
        )
        assertNull(summary.sessionAccuracyPercent)
        assertNull(summary.averageScorePercent)
        assertEquals(0, summary.scoredAssessmentCount)
    }

    @Test
    fun evaluate_invalidDurationIsRejectedNotSwallowed() = runBlocking {
        controller.ensureInitialized()
        try {
            controller.concludeDailyStintAndAdapt(
                completedSectorsCount = 1, nextStintOffset = 1,
                sessionStartedAtMs = System.currentTimeMillis(), plannedDurationMinutes = 3
            )
            fail("A 3 minute plan is outside 5..60 and must be rejected")
        } catch (expected: IllegalArgumentException) {
            // The ViewModel test below proves this reaches the learner.
        }
    }

    // ----------------------------------------------------------------- Persist

    @Test
    fun persist_dayMinutesReflectMeasuredSessionTime() = runBlocking {
        controller.ensureInitialized()
        val start = System.currentTimeMillis() - 12 * 60_000L - 5_000L
        answer(items(1).single(), true)

        controller.concludeDailyStintAndAdapt(
            completedSectorsCount = 1, nextStintOffset = 1,
            sessionStartedAtMs = start, plannedDurationMinutes = 25
        )
        val config = checkNotNull(db.diagnosticDao().getControllerConfigOnce())
        assertEquals(12, config.minutesToday)
    }

    @Test
    fun persist_answersAndConclusionLandInTheDatabase() = runBlocking {
        controller.ensureInitialized()
        val dao = db.diagnosticDao()
        val start = System.currentTimeMillis()
        Thread.sleep(5)
        val quiz = items(3)
        quiz.forEach { answer(it, true) }
        controller.concludeDailyStintAndAdapt(
            completedSectorsCount = 3, nextStintOffset = 1,
            sessionStartedAtMs = start, plannedDurationMinutes = 15
        )
        assertEquals(3, dao.getSessionLogsSince(start).size)
        assertEquals(3, dao.getScoredLearningObservationsSince(start).size)
        assertEquals(1, dao.getControllerDecisionRecords().count { it.decisionType == "NEXT_STINT" })
    }

    @Test
    fun persist_failedConclusionReachesTheLearner() {
        val app = ApplicationProvider.getApplicationContext<Application>()
        val viewModel = MainViewModel(app, db, initializeBackgroundTasks = false)
        val looper = shadowOf(Looper.getMainLooper())
        val received = runBlocking {
            val pending = async { withTimeout(10_000) { viewModel.userMessages.first() } }
            yield()
            viewModel.concludeStintAndAdapt(
                completedSectorsCount = 1,
                sessionStartedAtMs = System.currentTimeMillis(),
                plannedDurationMinutes = 3
            )
            val deadline = System.nanoTime() + 10_000_000_000L
            while (!pending.isCompleted) {
                looper.idle()
                check(System.nanoTime() < deadline) { "No failure message reached the learner" }
                yield()
            }
            pending.await()
        }
        assertEquals("Das hat gerade nicht geklappt. Versuch es gleich nochmal.", received)
        assertNull(viewModel.postSessionAdaptation.value)
    }

    // ------------------------------------------------------------------ Debrief

    @Test
    fun debrief_carriesTheSessionIdentityAndRealScores() = runBlocking {
        controller.ensureInitialized()
        val start = System.currentTimeMillis()
        Thread.sleep(5)
        items(3).forEach { answer(it, false) }

        val debrief = checkNotNull(
            controller.concludeDailyStintAndAdapt(
                completedSectorsCount = 3, nextStintOffset = 1,
                sessionStartedAtMs = start, plannedDurationMinutes = 15
            ).coachDebrief
        )
        assertEquals("session-$start", debrief.sessionId)
        assertTrue(debrief.assessedSkills.isNotEmpty())
        assertTrue(debrief.skillScores.isNotEmpty())
        assertTrue(debrief.skillScores.values.all { it == 0 })
    }

    @Test
    fun debrief_correctAnswersAreScoredAsCorrect() = runBlocking {
        controller.ensureInitialized()
        val start = System.currentTimeMillis()
        Thread.sleep(5)
        items(3).forEach { answer(it, true) }

        val debrief = checkNotNull(
            controller.concludeDailyStintAndAdapt(
                completedSectorsCount = 3, nextStintOffset = 1,
                sessionStartedAtMs = start, plannedDurationMinutes = 15
            ).coachDebrief
        )
        assertTrue(debrief.skillScores.isNotEmpty())
        assertTrue(debrief.skillScores.values.all { it == 100 })
    }

    @Test
    fun debrief_keepsTheEarlierAssessedAnswerWithoutCountingTimeAway() = runBlocking {
        controller.ensureInitialized()
        val originalAssessmentStart = System.currentTimeMillis() - 120L * 60_000L
        controller.recordVisualSlideProgress(
            com.example.domain.model.C1Pillar.RHETORIK, 0, true, checkpointScope = "daily_restarted",
            assessedSkill = com.example.domain.model.C1SkillDomain.PRAGMATICS
        )
        Thread.sleep(10)
        val reopenedAt = System.currentTimeMillis()
        val summary = controller.concludeDailyStintAndAdapt(
            completedSectorsCount = 1, nextStintOffset = 1, sessionStartedAtMs = reopenedAt,
            plannedDurationMinutes = 15, assessmentWindowStartMs = originalAssessmentStart
        )
        assertEquals(1, summary.scoredAssessmentCount)
        assertEquals(100, summary.averageScorePercent)
        val debrief = checkNotNull(summary.coachDebrief)
        assertEquals("session-$originalAssessmentStart", debrief.sessionId)
        assertEquals(1, debrief.scoredTaskCount)
        assertEquals(listOf(com.example.domain.model.C1SkillDomain.PRAGMATICS), debrief.assessedSkills)
        assertTrue(debrief.feedback.strength.startsWith("Eine bewertete Aufgabe:"))
        assertEquals(0, summary.elapsedDurationMinutes)
    }

    @Test
    fun debrief_withoutEvidenceInventsNoSkillAssessment() = runBlocking {
        controller.ensureInitialized()
        val start = System.currentTimeMillis()
        Thread.sleep(5)
        val debrief = checkNotNull(
            controller.concludeDailyStintAndAdapt(
                completedSectorsCount = 0, nextStintOffset = 1,
                sessionStartedAtMs = start, plannedDurationMinutes = 10
            ).coachDebrief
        )
        assertTrue(debrief.assessedSkills.isEmpty())
        assertTrue(debrief.skillScores.isEmpty())
    }

    // ----------------------------------------------------------------- Continue

    @Test
    fun continue_wrongAnswersLeaveUnresolvedMistakesAndAPlan() = runBlocking {
        controller.ensureInitialized()
        val start = System.currentTimeMillis()
        Thread.sleep(5)
        items(4).forEach { answer(it, false) }

        val summary = controller.concludeDailyStintAndAdapt(
            completedSectorsCount = 4, nextStintOffset = 1,
            sessionStartedAtMs = start, plannedDurationMinutes = 15
        )
        assertTrue(summary.unresolvedMistakesCount >= 1)
        assertTrue(summary.nextStintPreviewTitles.isNotEmpty())
        assertNotNull(summary.coachDebrief)
        assertTrue(summary.coachDebrief!!.nextSessionSummaryDe.isNotBlank())
    }
}
