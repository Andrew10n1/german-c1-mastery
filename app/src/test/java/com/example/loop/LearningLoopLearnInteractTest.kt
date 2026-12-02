package com.example.loop

import android.content.Context
import androidx.room.Room
import androidx.test.core.app.ApplicationProvider
import com.example.TestDns
import com.example.ai.GeminiC1Service
import com.example.data.curriculum.C1CurriculumRepository
import com.example.data.local.AppDatabase
import com.example.domain.engine.CoachDebriefCodec
import com.example.domain.engine.DiagnosticController
import com.example.domain.engine.SessionController
import kotlinx.coroutines.runBlocking
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Assert.fail
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

/**
 * Lane B learning-loop proof, stages Learn and Interact, plus the debrief duration and
 * storage fields (2 Dec 2026, Instinct).
 */
@RunWith(RobolectricTestRunner::class)
@Config(sdk = [35])
class LearningLoopLearnInteractTest {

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

    private val placeholderMarkers = listOf("lorem ipsum", "tbd", "placeholder")

    // ------------------------------------------------------------------- Learn

    @Test
    fun learn_everyQuizItemIsRealAndAnswerable() {
        val offenders = mutableListOf<String>()
        val all = curriculum.getAllQuizItems()
        assertTrue(all.isNotEmpty())
        all.forEach { item ->
            val texts = listOf(item.promptDe, item.explanationDe) + item.options
            val problems = buildList {
                if (item.promptDe.isBlank()) add("blank prompt")
                if (item.explanationDe.isBlank()) add("blank explanation")
                if (item.options.size < 2) add("fewer than 2 options")
                if (item.options.any { it.isBlank() }) add("blank option")
                if (item.options.map { it.trim() }.distinct().size != item.options.size) add("duplicate options")
                if (item.correctIndex !in item.options.indices) add("correctIndex out of range")
                if (texts.any { t -> placeholderMarkers.any { m -> t.contains(m, ignoreCase = true) } }) add("placeholder text")
            }
            if (problems.isNotEmpty()) offenders += "${item.id}: ${problems.joinToString()}"
        }
        assertTrue(
            "${offenders.size} of ${all.size} quiz items are not real/answerable. First: ${offenders.take(10)}",
            offenders.isEmpty()
        )
    }

    @Test
    fun learn_sessionQueueBeatsHaveRealTitlesAndTime() = runBlocking {
        controller.ensureInitialized()
        controller.updateDailyGoal(25)
        val queue = controlState().dailySessionQueue
        assertTrue(queue.isNotEmpty())
        assertEquals("duplicate beat ids", queue.size, queue.map { it.id }.distinct().size)
        queue.forEach { beat ->
            assertTrue("blank title for ${beat.id}", beat.title.isNotBlank())
            assertTrue("no minutes for ${beat.id}", beat.estimatedMinutes > 0)
            assertFalse(
                "placeholder title for ${beat.id}: ${beat.title}",
                placeholderMarkers.any { beat.title.contains(it, ignoreCase = true) }
            )
        }
    }

    // ---------------------------------------------------------------- Interact

    @Test
    fun interact_answerThatDisagreesWithTheKeyIsRejected() = runBlocking {
        controller.ensureInitialized()
        val item = curriculum.getAllQuizItems().first()
        val wrong = (item.correctIndex + 1) % item.options.size
        try {
            controller.recordQuizAnswer(item, wrong, isCorrect = true, responseTimeMs = 3_000L)
            fail("A wrong option reported as correct must be rejected")
        } catch (expected: IllegalArgumentException) {
        }
        assertTrue(db.diagnosticDao().getRecentLogsOnce().isEmpty())
    }

    @Test
    fun interact_outOfRangeOptionIsRejected() = runBlocking {
        controller.ensureInitialized()
        val item = curriculum.getAllQuizItems().first()
        try {
            controller.recordQuizAnswer(item, item.options.size, isCorrect = false, responseTimeMs = 3_000L)
            fail("An option index outside the options must be rejected")
        } catch (expected: IllegalArgumentException) {
        }
    }

    @Test
    fun interact_assistedAnswerEarnsNoScore() = runBlocking {
        controller.ensureInitialized()
        val start = System.currentTimeMillis()
        Thread.sleep(5)
        val item = curriculum.getAllQuizItems().first()
        controller.recordQuizAnswer(item, item.correctIndex, isCorrect = true, responseTimeMs = 3_000L, isAssisted = true)
        assertTrue(db.diagnosticDao().getScoredLearningObservationsSince(start).isEmpty())
        assertTrue(db.diagnosticDao().getSessionLogsSince(start).isEmpty())
    }

    @Test
    fun interact_sessionControllerWalksTheRealQueue() = runBlocking {
        controller.ensureInitialized()
        controller.updateDailyGoal(25)
        val queue = controlState().dailySessionQueue
        assertTrue(queue.size >= 2)
        val session = SessionController(queue)
        assertEquals(queue.first().id, session.activeBeat?.id)

        session.completeBeat(queue.first())
        assertEquals(1, session.completedCount)
        assertEquals(queue[1].id, session.activeBeat?.id)

        val skipped = session.skipBeat()
        assertEquals(queue[1].id, skipped?.id)
        assertEquals("a skip is not a completion", 1, session.completedCount)
        assertTrue(session.skippedBeatIds.contains(queue[1].id))

        queue.drop(2).forEach { session.completeBeat(it) }
        assertEquals(queue.size - 1, session.completedCount)
        assertTrue(session.isStintCompleted)
        assertNull(session.activeBeat)
    }

    // -------------------------------------------- Debrief durations and storage

    @Test
    fun debrief_carriesPlannedAndMeasuredMinutes() = runBlocking {
        controller.ensureInitialized()
        val start = System.currentTimeMillis() - 7 * 60_000L - 5_000L
        val item = curriculum.getAllQuizItems().first()
        controller.recordQuizAnswer(item, item.correctIndex, isCorrect = true, responseTimeMs = 3_000L)
        val debrief = checkNotNull(
            controller.concludeDailyStintAndAdapt(
                completedSectorsCount = 1, nextStintOffset = 1,
                sessionStartedAtMs = start, plannedDurationMinutes = 25
            ).coachDebrief
        )
        assertEquals(7, debrief.elapsedDurationMinutes)
        assertEquals(25, debrief.plannedDurationMinutes)
        assertEquals(25, debrief.durationMinutes)
    }

    @Test
    fun debrief_savedAndReloadedKeepsScoresAndMinutes() = runBlocking {
        controller.ensureInitialized()
        val start = System.currentTimeMillis() - 4 * 60_000L - 5_000L
        val item = curriculum.getAllQuizItems().first()
        controller.recordQuizAnswer(item, item.correctIndex, isCorrect = true, responseTimeMs = 3_000L)
        val original = checkNotNull(
            controller.concludeDailyStintAndAdapt(
                completedSectorsCount = 1, nextStintOffset = 1,
                sessionStartedAtMs = start, plannedDurationMinutes = 15
            ).coachDebrief
        )
        assertTrue(original.skillScores.isNotEmpty())
        val reloaded = checkNotNull(CoachDebriefCodec.decode(CoachDebriefCodec.encode(original)))
        assertEquals(original.skillScores, reloaded.skillScores)
        assertEquals(original.sessionId, reloaded.sessionId)
        assertEquals(original.elapsedDurationMinutes, reloaded.elapsedDurationMinutes)
        assertEquals(original.plannedDurationMinutes, reloaded.plannedDurationMinutes)
        assertNotNull(reloaded.assessedSkills)
    }

    @Test
    fun debrief_oldStoredRecordsStillDecode() {
        val old = "Session · X|25|stark|schwach|Muster|Korrektur|Retention|Aktion||READING|Weiter|session-1"
        val decoded = checkNotNull(CoachDebriefCodec.decode(old))
        assertNull(decoded.elapsedDurationMinutes)
        assertNull(decoded.plannedDurationMinutes)
        assertTrue(decoded.skillScores.isEmpty())
        assertEquals(25, decoded.durationMinutes)
    }
}
