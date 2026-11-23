package com.example

import androidx.room.Room
import androidx.test.ext.junit.runners.AndroidJUnit4
import androidx.test.platform.app.InstrumentationRegistry
import com.example.data.local.AdaptiveLearningTaskEntity
import com.example.data.local.AdaptiveTaskEvidenceEntity
import com.example.data.local.AdaptiveTaskPromptEntity
import com.example.data.local.AppDatabase
import kotlinx.coroutines.runBlocking
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith

/**
 * Seeded end-to-end check of the weakness-review route at the data layer:
 * a PENDING adaptive review task (a weakness follow-up) with recorded evidence
 * and prompts must surface through the same DAO queries the UI route uses,
 * must yield its prompts in order, and must leave the due queue once completed.
 *
 * Scope limit: this exercises the persistence + query path the review route is
 * built on. It does not drive the Compose UI; the on-screen walk stays open for
 * the seeded device route.
 */
@RunWith(AndroidJUnit4::class)
class WeaknessReviewRouteInstrumentedTest {

    @Test
    fun seededWeaknessReviewTaskSurfacesAndClears() = runBlocking {
        val context = InstrumentationRegistry.getInstrumentation().targetContext
        val db = Room.inMemoryDatabaseBuilder(context, AppDatabase::class.java)
            .allowMainThreadQueries()
            .build()
        try {
            val dao = database_Dao(db)
            val now = System.currentTimeMillis()
            val task = AdaptiveLearningTaskEntity(
                taskId = "task-weakness-1",
                planId = "plan-1",
                skillId = "skill-artikel",
                targetPillarId = "GRAMMAR",
                evidenceCount = 2,
                evidenceSummaryDe = "Zwei Fehler bei Artikelwahl.",
                objectiveDe = "Artikel sicher bestimmen.",
                scaffoldingLevel = 1,
                taskConstraintDe = "Nur bestimmte Artikel.",
                successCriteriaDe = "Mindestens 80 Prozent korrekt.",
                minimumScorePercent = 80,
                maxAttempts = 3,
                retryRuleDe = "Bei Fehler erneut versuchen.",
                delayedTransferTaskDe = "Transferaufgabe nach 24 Stunden.",
                transferDelayHours = 24,
                interventionType = "REVIEW",
                stage = "REVIEW",
                cycleNumber = 1,
                attemptedCount = 0,
                correctCount = 0,
                dueAt = now - 60_000L,
                status = "PENDING",
                sourceResourceTitle = null,
                sourceResourceUrl = null,
                sourceResourceSummary = null,
                createdAt = now - 3_600_000L,
                updatedAt = now - 3_600_000L
            )
            dao.upsertAdaptiveLearningTask(task)
            dao.upsertAdaptiveTaskEvidence(
                AdaptiveTaskEvidenceEntity(
                    taskId = task.taskId, stage = task.stage, cycleNumber = task.cycleNumber,
                    itemId = "item-1", isCorrect = false, scorePercent = 40, observedAt = now - 3_500_000L
                )
            )
            dao.upsertAdaptiveTaskPrompts(
                listOf(
                    AdaptiveTaskPromptEntity(
                        taskId = task.taskId, stage = task.stage, cycleNumber = task.cycleNumber,
                        promptIndex = 0, promptId = "p1", skillId = task.skillId,
                        titleDe = "Artikel bestimmen", contextDe = "Kontext A",
                        instructionDe = "Waehlen Sie den Artikel.", targetObjectiveDe = task.objectiveDe,
                        sourceResourceTitle = null, sourceResourceUrl = null, createdAt = now - 3_400_000L
                    ),
                    AdaptiveTaskPromptEntity(
                        taskId = task.taskId, stage = task.stage, cycleNumber = task.cycleNumber,
                        promptIndex = 1, promptId = "p2", skillId = task.skillId,
                        titleDe = "Artikel bestimmen", contextDe = "Kontext B",
                        instructionDe = "Waehlen Sie den Artikel.", targetObjectiveDe = task.objectiveDe,
                        sourceResourceTitle = null, sourceResourceUrl = null, createdAt = now - 3_300_000L
                    )
                )
            )

            // The weakness-review route surfaces due pending tasks.
            val due = dao.getDueAdaptiveLearningTasks(now)
            assertEquals(1, due.size)
            assertEquals(task.taskId, due.first().taskId)
            assertEquals(task.taskId, dao.getPendingAdaptiveTaskForSkill(task.skillId)?.taskId)

            // Its prompts come back in order, with the recorded evidence attached.
            val prompts = dao.getAdaptiveTaskPrompts(task.taskId, task.stage, task.cycleNumber)
            assertEquals(listOf("p1", "p2"), prompts.map { it.promptId })
            val evidence = dao.getAdaptiveTaskEvidence(task.taskId, task.stage, task.cycleNumber)
            assertEquals(1, evidence.size)
            assertEquals(false, evidence.first().isCorrect)

            // After completion the task leaves the due queue.
            dao.setAdaptiveTaskStatus(task.taskId, "COMPLETED", now)
            assertTrue(dao.getDueAdaptiveLearningTasks(now).isEmpty())
        } finally {
            db.close()
        }
    }

    private fun database_Dao(db: AppDatabase) = db.diagnosticDao()
}
