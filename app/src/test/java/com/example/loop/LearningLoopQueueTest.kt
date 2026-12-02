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
 * Lane B learning-loop proof, queue-based Learn and Interact checks (split into its own class so a slow or stuck queue build is isolated) (2 Dec 2026, Instinct).
 */
@RunWith(RobolectricTestRunner::class)
@Config(sdk = [35])
class LearningLoopQueueTest {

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
}
