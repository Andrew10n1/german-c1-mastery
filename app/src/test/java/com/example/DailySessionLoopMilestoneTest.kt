package com.example

import android.content.Context
import androidx.room.Room
import androidx.test.core.app.ApplicationProvider
import com.example.data.curriculum.C1CurriculumRepository
import com.example.data.local.AppDatabase
import com.example.domain.engine.DiagnosticController
import com.example.domain.model.C1Pillar
import com.example.ai.GeminiC1Service
import kotlinx.coroutines.test.runTest
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith
import com.example.SonareRobolectricTestRunner
import org.robolectric.annotation.Config
import java.io.File

/**
 * Milestone guard for the complete daily loop: finishing an exercise (a scored quiz
 * answer) must advance the pillar's attempt counter, and that counter must rotate
 * which grammar module of the pillar the next session serves — across restarts too,
 * because the counter lives in Room.
 */
@RunWith(SonareRobolectricTestRunner::class)
@Config(sdk = [35])
class DailySessionLoopMilestoneTest {
    private lateinit var db: AppDatabase
    private lateinit var controller: DiagnosticController
    private lateinit var repo: C1CurriculumRepository

    @Before
    fun setUp() {
        val context = ApplicationProvider.getApplicationContext<Context>()
        db = Room.inMemoryDatabaseBuilder(context, AppDatabase::class.java)
            .allowMainThreadQueries()
            .build()
        repo = C1CurriculumRepository(context)
        controller = DiagnosticController(db.diagnosticDao(), repo, geminiService = GeminiC1Service())
    }

    @After
    fun tearDown() {
        db.close()
    }

    @Test
    fun `daily grammar replay keeps the first score and only a new stint can score it again`() = runTest {
        val pillar = C1Pillar.RHETORIK
        val dao = db.diagnosticDao()
        controller.recordVisualSlideProgress(pillar, 0, true, checkpointScope = "daily_first_probe")
        val original = dao.getValidObservationsForTask("VISUAL_CHECKPOINT").single()
        assertEquals(100, original.scorePercent)
        val activityAfterFirst = dao.getControllerConfigOnce()

        val reopened = DiagnosticController(dao, repo, geminiService = GeminiC1Service())
        reopened.recordVisualSlideProgress(pillar, 0, false, checkpointScope = "daily_first_probe")
        assertEquals(listOf(original), dao.getValidObservationsForTask("VISUAL_CHECKPOINT"))
        assertEquals(activityAfterFirst, dao.getControllerConfigOnce())

        reopened.recordVisualSlideProgress(pillar, 0, false, checkpointScope = "daily_next_probe")
        val both = dao.getValidObservationsForTask("VISUAL_CHECKPOINT")
        assertEquals(2, both.size)
        assertEquals(setOf(0, 100), both.map { it.scorePercent }.toSet())
    }

    private suspend fun moduleForPillar(pillar: C1Pillar): String {
        val state = controller.buildMasterControlState(
            pillars = db.diagnosticDao().getAllPillarMasteryOnce(),
            errorPatterns = db.diagnosticDao().getErrorPatternsOnce(),
            srsStates = db.diagnosticDao().getAllSrsStatesOnce(),
            recentLogs = db.diagnosticDao().getRecentLogsOnce(),
            configEntity = db.diagnosticDao().getControllerConfigOnce(),
            mistakes = db.diagnosticDao().getMistakeLedgerOnce(),
            unitProgress = db.diagnosticDao().getRepoUnitProgressOnce(),
            learningObservations = db.diagnosticDao().getRecentLearningObservations(100),
            savedWords = db.savedVocabularyDao().getAllOnce()
        )
        val module = state.orderedModules.first { it.module.pillar == pillar }
        return module.module.id
    }

    private suspend fun answerQuiz(pillar: C1Pillar, itemIndex: Int = 0, isCorrect: Boolean = true) {
        val item = repo.getAllQuizItems().filter { it.pillar == pillar }[itemIndex]
        controller.recordQuizAnswer(
            item = item,
            selectedIndex = if (isCorrect) item.correctIndex else (item.correctIndex + 1) % item.options.size,
            isCorrect = isCorrect,
            responseTimeMs = 8_000L
        )
    }

    @Test
    fun `previously missing grammar topics have distinct checkpointed modules`() {
        val modules = repo.getModulesForPillar(C1Pillar.SATZGEFUEGE)
        val adjective = modules.firstOrNull { it.id == "mod_adjektiv" }
        val prepositionalVerbs = modules.firstOrNull { it.id == "mod_verben_praepositionen" }
            ?: error("Verben mit Präpositionen needs its own module")

        assertTrue("Adjektivdeklination needs its own module", adjective != null)
        assertTrue(prepositionalVerbs.slides.size >= 3)
        assertTrue(prepositionalVerbs.slides.all { it.checkpoint != null })
    }

    @Test
    fun `completing exercises rotates the grammar module served for a pillar`() = runTest {
        val pillar = C1Pillar.SATZGEFUEGE
        val modules = repo.getModulesForPillar(pillar)
        assertTrue("test needs a pillar with several modules", modules.size > 1)

        val ids = mutableListOf<String>()
        // Walk past a full cycle so wrap-around is exercised, not just the first step.
        // Each answer uses a different item, as a real session would (repeat answers of
        // an already-seen template are not counted as new mastery evidence).
        repeat(modules.size) { step ->
            ids += moduleForPillar(pillar)
            answerQuiz(pillar, itemIndex = step)
        }
        assertEquals(
            "each completed exercise must advance to the next module of the pillar",
            modules.map { it.id },
            ids
        )
        // After a full cycle the first module is served again.
        assertEquals(modules.first().id, moduleForPillar(pillar))
    }

    @Test
    fun `rotation position survives a cold database reopen`() = runTest {
        val context = ApplicationProvider.getApplicationContext<Context>()
        val pillar = C1Pillar.SATZGEFUEGE
        val modules = repo.getModulesForPillar(pillar)
        val dbFile = File.createTempFile("rotation_cold_restart_", ".db").apply { delete() }
        try {
            val firstDb = Room.databaseBuilder(context, AppDatabase::class.java, dbFile.absolutePath)
                .allowMainThreadQueries()
                .build()
            val firstController = DiagnosticController(firstDb.diagnosticDao(), repo, geminiService = GeminiC1Service())
            val item = repo.getAllQuizItems().first { it.pillar == pillar }
            firstController.recordQuizAnswer(
                item = item,
                isCorrect = true,
                responseTimeMs = 8_000L
            )
            firstDb.close()

            val reopenedDb = Room.databaseBuilder(context, AppDatabase::class.java, dbFile.absolutePath)
                .allowMainThreadQueries()
                .build()
            try {
                val reopenedController = DiagnosticController(reopenedDb.diagnosticDao(), repo, geminiService = GeminiC1Service())
                val state = reopenedController.buildMasterControlState(
                    pillars = reopenedDb.diagnosticDao().getAllPillarMasteryOnce(),
                    errorPatterns = reopenedDb.diagnosticDao().getErrorPatternsOnce(),
                    srsStates = reopenedDb.diagnosticDao().getAllSrsStatesOnce(),
                    recentLogs = reopenedDb.diagnosticDao().getRecentLogsOnce(),
                    configEntity = reopenedDb.diagnosticDao().getControllerConfigOnce(),
                    mistakes = reopenedDb.diagnosticDao().getMistakeLedgerOnce(),
                    unitProgress = reopenedDb.diagnosticDao().getRepoUnitProgressOnce(),
                    learningObservations = reopenedDb.diagnosticDao().getRecentLearningObservations(100),
                    savedWords = reopenedDb.savedVocabularyDao().getAllOnce()
                )
                val served = state.orderedModules.first { it.module.pillar == pillar }.module.id
                assertEquals(
                    "the restarted app must continue the rotation where it left off, not restart at the first module",
                    modules[1 % modules.size].id,
                    served
                )
                assertTrue(served != modules.first().id || modules.size == 1)
            } finally {
                reopenedDb.close()
            }
        } finally {
            dbFile.delete()
            File("${dbFile.absolutePath}-wal").delete()
            File("${dbFile.absolutePath}-shm").delete()
        }
    }

    @Test
    fun `real quiz outcomes survive restart and change the next remediation plan`() = runTest {
        val context = ApplicationProvider.getApplicationContext<Context>()
        val pillar = C1Pillar.SATZGEFUEGE
        val dbFile = File.createTempFile("learning-loop-cold-restart_", ".db").apply { delete() }
        try {
            val firstDb = Room.databaseBuilder(context, AppDatabase::class.java, dbFile.absolutePath)
                .allowMainThreadQueries()
                .build()
            val firstController = DiagnosticController(firstDb.diagnosticDao(), repo, geminiService = GeminiC1Service())
            val before = firstController.buildMasterControlState(
                pillars = firstDb.diagnosticDao().getAllPillarMasteryOnce(),
                errorPatterns = firstDb.diagnosticDao().getErrorPatternsOnce(),
                srsStates = firstDb.diagnosticDao().getAllSrsStatesOnce(),
                recentLogs = firstDb.diagnosticDao().getRecentLogsOnce(),
                configEntity = firstDb.diagnosticDao().getControllerConfigOnce(),
                mistakes = firstDb.diagnosticDao().getMistakeLedgerOnce(),
                unitProgress = firstDb.diagnosticDao().getRepoUnitProgressOnce(),
                learningObservations = firstDb.diagnosticDao().getRecentLearningObservations(100),
                savedWords = firstDb.savedVocabularyDao().getAllOnce()
            )
            val initialPlanSkill = before.remediationPlan?.skill
            assertTrue("baseline plan should have no scored evidence", before.remediationPlan?.evidenceCount == 0)

            val quizItems = repo.getAllQuizItems().filter { it.pillar == pillar }.take(2)
            assertEquals("two distinct real quiz items are needed for stable adaptation", 2, quizItems.size)
            quizItems.forEach { item ->
                val wrongIndex = (item.correctIndex + 1) % item.options.size
                firstController.recordQuizAnswer(
                    item = item,
                    selectedIndex = wrongIndex,
                    isCorrect = false,
                    responseTimeMs = 8_000L
                )
            }
            val firstSessionEvidence = firstDb.diagnosticDao().getRecentLearningObservations(100)
            assertEquals(2, firstSessionEvidence.size)
            assertTrue(firstSessionEvidence.all { it.isValid && it.scorePercent == 0 })
            firstDb.close()

            val restoredDb = Room.databaseBuilder(context, AppDatabase::class.java, dbFile.absolutePath)
                .allowMainThreadQueries()
                .build()
            try {
                val restoredController = DiagnosticController(restoredDb.diagnosticDao(), repo, geminiService = GeminiC1Service())
                val restoredEvidence = restoredDb.diagnosticDao().getRecentLearningObservations(100)
                assertEquals("real activity outcomes must be restored from Room", 2, restoredEvidence.size)
                assertTrue(restoredEvidence.all { it.scorePercent == 0 && it.pillarId == pillar.id })

                val after = restoredController.buildMasterControlState(
                    pillars = restoredDb.diagnosticDao().getAllPillarMasteryOnce(),
                    errorPatterns = restoredDb.diagnosticDao().getErrorPatternsOnce(),
                    srsStates = restoredDb.diagnosticDao().getAllSrsStatesOnce(),
                    recentLogs = restoredDb.diagnosticDao().getRecentLogsOnce(),
                    configEntity = restoredDb.diagnosticDao().getControllerConfigOnce(),
                    mistakes = restoredDb.diagnosticDao().getMistakeLedgerOnce(),
                    unitProgress = restoredDb.diagnosticDao().getRepoUnitProgressOnce(),
                    learningObservations = restoredEvidence,
                    savedWords = restoredDb.savedVocabularyDao().getAllOnce()
                )

                val grammarEvidence = after.skillEvidence.single { it.skill == com.example.domain.model.C1SkillDomain.GRAMMAR }
                assertEquals(2, grammarEvidence.assessmentCount)
                assertEquals(0, grammarEvidence.averageScorePercent)
                assertNotNull("replanning must consume the persisted weak outcomes", after.remediationPlan)
                assertEquals(com.example.domain.model.C1SkillDomain.GRAMMAR, after.remediationPlan?.skill)
                assertEquals(2, after.remediationPlan?.evidenceCount)
                assertTrue(
                    "persisted quiz evidence must change the baseline next plan",
                    initialPlanSkill != after.remediationPlan?.skill
                )
            } finally {
                restoredDb.close()
            }
        } finally {
            dbFile.delete()
            File("${dbFile.absolutePath}-wal").delete()
            File("${dbFile.absolutePath}-shm").delete()
        }
    }
}
