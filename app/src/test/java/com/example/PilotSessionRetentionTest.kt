package com.example

import android.content.Context
import androidx.room.Room
import androidx.test.core.app.ApplicationProvider
import com.example.data.curriculum.C1CurriculumRepository
import com.example.data.local.AppDatabase
import com.example.data.local.RepoUnitProgressEntity
import com.example.domain.engine.AdaptiveRemediationPlanner
import com.example.domain.engine.DiagnosticController
import com.example.domain.engine.PilotSessionRetention
import com.example.domain.model.C1SkillDomain
import kotlinx.coroutines.launch
import kotlinx.coroutines.joinAll
import kotlinx.coroutines.test.runTest
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

/**
 * Retention items 22-23 for the staged pilot unit flow:
 * section progress persists across an app restart, and media-quiz mistakes become
 * skill evidence that drives the selection of future practice.
 */
@RunWith(RobolectricTestRunner::class)
@Config(sdk = [35])
class PilotSessionRetentionTest {
    private lateinit var db: AppDatabase
    private lateinit var controller: DiagnosticController

    @Before
    fun setUp() {
        val context = ApplicationProvider.getApplicationContext<Context>()
        db = Room.inMemoryDatabaseBuilder(context, AppDatabase::class.java)
            .allowMainThreadQueries()
            .build()
        controller = DiagnosticController(db.diagnosticDao(), C1CurriculumRepository(context))
    }

    @After
    fun tearDown() {
        db.close()
    }

    @Test
    fun `section checkpoints persist and resume stage survives a fresh controller`() = runTest {
        controller.recordPilotSectionCheckpoint("unit_a", 1)
        controller.recordPilotSectionCheckpoint("unit_a", 2)
        controller.recordPilotSectionCheckpoint("unit_a", 3)

        // Simulate an app restart: a brand-new controller over the same database.
        val afterRestart = DiagnosticController(
            db.diagnosticDao(),
            C1CurriculumRepository(ApplicationProvider.getApplicationContext())
        )
        assertEquals(3, afterRestart.getPilotResumeStage("unit_a"))
        // A unit the learner never started resumes from the default entry point.
        assertNull(afterRestart.getPilotResumeStage("unit_b"))
    }

    @Test
    fun `no checkpoints yields null resume stage`() = runTest {
        assertNull(controller.getPilotResumeStage("unit_never_started"))
    }

    @Test
    fun `finishing recall reports the flow as finished`() = runTest {
        for (stage in 1..PilotSessionRetention.STAGE_FINISHED) {
            controller.recordPilotSectionCheckpoint("unit_a", stage)
        }
        assertEquals(PilotSessionRetention.STAGE_FINISHED, controller.getPilotResumeStage("unit_a"))
    }

    @Test
    fun `re-recording the same stage is idempotent`() = runTest {
        controller.recordPilotSectionCheckpoint("unit_a", 2)
        controller.recordPilotSectionCheckpoint("unit_a", 2)
        val rows = db.diagnosticDao().getAllObservationsForTask(PilotSessionRetention.TASK_TYPE_PILOT_SECTION)
        assertEquals(1, rows.size)
        assertEquals(2, controller.getPilotResumeStage("unit_a"))
    }

    @Test
    fun `checkpoints never pollute scored skill evidence`() = runTest {
        controller.recordPilotSectionCheckpoint("unit_a", 4)
        val checkpoints = db.diagnosticDao().getAllObservationsForTask(PilotSessionRetention.TASK_TYPE_PILOT_SECTION)
        assertEquals(1, checkpoints.size)
        assertTrue(checkpoints.all { !it.isValid && it.scorePercent == null })
        val evidence = AdaptiveRemediationPlanner.summarize(checkpoints)
        assertTrue(evidence.all { it.assessmentCount == 0 })
    }

    @Test
    fun `media quiz mistakes become listening evidence that drives future practice`() = runTest {
        controller.recordPilotMediaQuizResult(
            unitId = "unit_a",
            mediaKind = PilotSessionRetention.MEDIA_KIND_LISTENING,
            firstChoiceCorrect = mapOf(0 to true, 1 to false),
            totalQuestions = 2
        )
        controller.recordPilotMediaQuizResult(
            unitId = "unit_a",
            mediaKind = PilotSessionRetention.MEDIA_KIND_VIDEO,
            firstChoiceCorrect = mapOf(0 to false, 1 to false),
            totalQuestions = 2
        )

        val rows = db.diagnosticDao().getValidObservationsForTask("MEDIA_COMPREHENSION")
        assertEquals(2, rows.size)
        assertTrue(rows.all { it.skillId == C1SkillDomain.LISTENING.id })
        // Same-millisecond writes make createdAt ordering unreliable; compare order-insensitively.
        assertEquals(listOf(0, 50), rows.map { it.scorePercent ?: -1 }.sorted())

        // The same planner the session controller already consults must now see the
        // weak listening evidence and select listening practice for a future session.
        val evidence = AdaptiveRemediationPlanner.summarize(rows)
        val listening = evidence.first { it.skill == C1SkillDomain.LISTENING }
        assertEquals(2, listening.assessmentCount)
        assertEquals(25, listening.averageScorePercent)

        val plan = AdaptiveRemediationPlanner.createPlan(evidence)
        assertNotNull(plan)
        assertEquals(C1SkillDomain.LISTENING, plan!!.skill)
    }

    @Test
    fun `partially answered media quiz records nothing`() = runTest {
        controller.recordPilotMediaQuizResult(
            unitId = "unit_a",
            mediaKind = PilotSessionRetention.MEDIA_KIND_LISTENING,
            firstChoiceCorrect = mapOf(0 to true),
            totalQuestions = 2
        )
        assertTrue(db.diagnosticDao().getValidObservationsForTask("MEDIA_COMPREHENSION").isEmpty())
    }

    @Test
    fun `reaching a later section backfills unit progress flags`() = runTest {
        // Stage 2 means the deck and puzzle sections (0-1) were completed.
        controller.recordPilotSectionCheckpoint("unit_a", 2)
        val early = requireNotNull(db.diagnosticDao().getRepoUnitProgressById("unit_a"))
        assertTrue(early.visualDone)
        assertTrue(early.puzzleDone)
        assertTrue(!early.bookDone)

        // Finishing the flow also marks the reading/book section done.
        controller.recordPilotSectionCheckpoint("unit_a", PilotSessionRetention.STAGE_FINISHED)
        val finished = requireNotNull(db.diagnosticDao().getRepoUnitProgressById("unit_a"))
        assertTrue(finished.visualDone && finished.puzzleDone && finished.bookDone)
    }

    @Test
    fun `backfill never lowers flags an earlier path already set`() = runTest {
        db.diagnosticDao().upsertRepoUnitProgress(
            RepoUnitProgressEntity(
                unitId = "unit_a",
                masteryScore = 0.5f,
                visualDone = false,
                puzzleDone = false,
                bookDone = false,
                situationDone = true,
                lastPracticedAt = 1L
            )
        )
        controller.recordPilotSectionCheckpoint("unit_a", 2)
        val progress = requireNotNull(db.diagnosticDao().getRepoUnitProgressById("unit_a"))
        assertTrue(progress.situationDone)
        assertTrue(!progress.bookDone)
        assertEquals(0.5f, progress.masteryScore)
    }

    @Test
    fun `first sections write no progress backfill`() = runTest {
        controller.recordPilotSectionCheckpoint("unit_a", 1)
        assertNull(db.diagnosticDao().getRepoUnitProgressById("unit_a"))
    }

    // --- Concurrency and repeat-callback invariants (hardening characterizations) ---
    // These pin the INTENDED post-fix behavior. On unfixed code the repeat-media test
    // fails deterministically (ABORT mastery-event insert) and the two launch-based
    // tests are scheduling-sensitive; with the serialized check-then-write in place
    // all three must pass on every run.

    @Test
    fun `same-day media quiz re-record keeps the first result and does not throw`() = runTest {
        // A learner replaying the same unit's episode the same day must not crash on
        // the deterministic observation/event id. First record of the day stands: a
        // same-day replay is not fresh first-choice evidence.
        controller.recordPilotMediaQuizResult(
            unitId = "unit_a",
            mediaKind = PilotSessionRetention.MEDIA_KIND_LISTENING,
            firstChoiceCorrect = mapOf(0 to true, 1 to false),
            totalQuestions = 2
        )
        controller.recordPilotMediaQuizResult(
            unitId = "unit_a",
            mediaKind = PilotSessionRetention.MEDIA_KIND_LISTENING,
            firstChoiceCorrect = mapOf(0 to false, 1 to false),
            totalQuestions = 2
        )
        val rows = db.diagnosticDao().getValidObservationsForTask("MEDIA_COMPREHENSION")
        assertEquals(1, rows.size)
        assertEquals(50, rows.single().scorePercent)
    }

    @Test
    fun `concurrent duplicate section advances record one checkpoint and do not throw`() = runTest {
        // Fired back-to-back like the UI's fire-and-forget callbacks: both launches
        // must survive, and exactly one checkpoint row may exist for the stage.
        val first = launch { controller.recordPilotSectionCheckpoint("unit_a", 2) }
        val second = launch { controller.recordPilotSectionCheckpoint("unit_a", 2) }
        joinAll(first, second)

        val rows = db.diagnosticDao().getAllObservationsForTask(PilotSessionRetention.TASK_TYPE_PILOT_SECTION)
        assertEquals(1, rows.size)
        assertEquals(2, controller.getPilotResumeStage("unit_a"))
    }

    @Test
    fun `back-to-back section advances never lower progress flags`() = runTest {
        // The stage-5 write must never be overwritten by a stale stage-2
        // read-modify-write: progress flags only ever rise, even under interleaving.
        val advanced = launch { controller.recordPilotSectionCheckpoint("unit_a", 2) }
        val finished = launch { controller.recordPilotSectionCheckpoint("unit_a", 5) }
        joinAll(advanced, finished)

        val progress = requireNotNull(db.diagnosticDao().getRepoUnitProgressById("unit_a"))
        assertTrue(progress.visualDone && progress.puzzleDone && progress.bookDone)
        assertEquals(5, controller.getPilotResumeStage("unit_a"))
    }
}
