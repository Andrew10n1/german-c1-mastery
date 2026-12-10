package com.example

import android.content.Context
import androidx.room.Room
import androidx.test.core.app.ApplicationProvider
import com.example.ai.AdaptiveGeminiJsonClient
import com.example.ai.GeminiC1Service
import com.example.data.local.AppDatabase
import com.example.data.local.LearningObservationEntity
import com.example.data.curriculum.C1CurriculumRepository
import com.example.domain.engine.AdaptiveRemediationPlanner
import com.example.domain.engine.DiagnosticController
import com.example.domain.model.C1Pillar
import com.example.domain.model.C1SkillDomain
import com.example.domain.model.ContextTrack
import kotlinx.coroutines.test.runTest
import org.json.JSONArray
import org.json.JSONObject
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith
import com.example.SonareRobolectricTestRunner
import org.robolectric.annotation.Config

/**
 * Persisted learn -> practice -> feedback -> delayed retention -> review coverage.
 * Uses the real Room DAO, planner, controller, rubric parser and stage transitions.
 * The injected provider is deterministic and does not claim to test a remote model.
 */
@RunWith(SonareRobolectricTestRunner::class)
@Config(sdk = [35])
class AdaptiveLearningTrackLoopIntegrationTest {
    private lateinit var db: AppDatabase
    private lateinit var controller: DiagnosticController

    @Before
    fun setUp() {
        val context = ApplicationProvider.getApplicationContext<Context>()
        db = Room.inMemoryDatabaseBuilder(context, AppDatabase::class.java)
            .allowMainThreadQueries()
            .build()
        controller = DiagnosticController(db.diagnosticDao(), C1CurriculumRepository(context), geminiService = GeminiC1Service())
    }

    @After
    fun tearDown() {
        db.close()
    }

    @Test
    fun completeLearnPracticeFeedbackRetentionReviewLoopForEveryContextTrack() = runTest {
        val dao = db.diagnosticDao()
        val now = System.currentTimeMillis()
        val baseline = LearningObservationEntity(
            observationId = "track-loop-baseline",
            sessionId = null,
            taskType = "WRITING",
            itemVersion = "track-loop-baseline-v1",
            pillarId = C1Pillar.RHETORIK.id,
            scorePercent = 45,
            dimensionsJson = """{"grammar":45,"coherence":45}""",
            rawEvidenceJson = """{"source":"integration-test-fixture"}""",
            evaluatorVersion = "fixture-human-review-v1",
            confidence = 0.95f,
            isValid = true,
            validityReason = null,
            promptId = null,
            recordingUri = null,
            createdAt = now,
            skillId = C1SkillDomain.WRITING.id
        )
        val basePlan = requireNotNull(
            AdaptiveRemediationPlanner.createPlan(
                AdaptiveRemediationPlanner.summarize(
                    listOf(
                        baseline,
                        baseline.copy(
                            observationId = "track-loop-baseline-2",
                            itemVersion = "track-loop-baseline-v2",
                            createdAt = now + 1
                        )
                    )
                )
            )
        )

        ContextTrack.entries.forEach { track ->
            controller.ensureInitialized()
            val plan = basePlan.copy(planId = "track-loop-" + track.id.lowercase())
            val task = controller.createAdaptiveLearningTask(plan, resource = null)
            val providerRequests = mutableListOf<String>()
            val service = GeminiC1Service(AdaptiveGeminiJsonClient { request ->
                providerRequests += request
                when {
                    request.contains("Create exactly three new") -> {
                        val stage = Regex("Current stage: ([^;]+);")
                            .find(request)?.groupValues?.get(1)
                            ?: error("Prompt request omitted its active stage: " + track.id)
                        val prompts = JSONArray()
                        repeat(3) { index ->
                            prompts.put(
                                JSONObject()
                                    .put("titleDe", track.shortLabel + ": " + stage + " " + (index + 1))
                                    .put("contextDe", track.titleDe + " | " + stage + " | neue Gesprächssituation " + index)
                                    .put(
                                        "instructionDe",
                                        "Formuliere eine differenzierte C1-Antwort für " +
                                            track.shortLabel + " in Situation " + stage + " Nummer " + index + "."
                                    )
                                    .put("targetObjectiveDe", "Begründe deine Position präzise und registergerecht.")
                            )
                        }
                        JSONObject().put("prompts", prompts).toString()
                    }
                    request.contains("Independently quality-check") -> """{"approved":true,"issues":[]}"""
                    request.contains("Evaluate this original German C1") ->
                        JSONObject()
                            .put("assessmentStatus", "complete")
                            .put("scorePercent", 86)
                            .put(
                                "dimensionScores",
                                JSONObject()
                                    .put("grammar", 86)
                                    .put("lexicalRange", 86)
                                    .put("coherence", 86)
                                    .put("taskAchievement", 86)
                                    .put("naturalness", 86)
                            )
                            .put("assessmentConfidence", 90)
                            .put("feedbackDe", "Rückmeldung für " + track.shortLabel + ": klar und differenziert.")
                            .put("nextStepDe", "Übertrage die Argumentation in einen neuen Kontext.")
                            .toString()
                    else -> error("Unexpected adaptive evaluator request for " + track.id)
                }
            })
            val briefing = "Kontexttrack " + track.titleDe + ". " + track.subtitleDe

            suspend fun scoreCurrentStage(
                stageTask: com.example.data.local.AdaptiveLearningTaskEntity
            ): com.example.data.local.AdaptiveLearningTaskEntity {
                val stagePlan = requireNotNull(AdaptiveRemediationPlanner.toPlan(stageTask))
                val prompts = service.generateAdaptiveProductionPrompts(
                    task = stageTask,
                    plan = stagePlan,
                    diagnosticBriefing = briefing,
                    sourceResource = null
                ).getOrThrow()
                assertEquals("Exactly three production prompts for " + track.id, 3, prompts.size)
                assertTrue(
                    "The selected context must reach prompt generation for " + track.id,
                    providerRequests.any { it.contains(track.titleDe) }
                )
                controller.persistAdaptiveTaskProductionPrompts(stageTask, prompts)

                prompts.forEach { prompt ->
                    val response = "Aus meiner Sicht ist eine differenzierte Abwägung erforderlich, " +
                        "weil die Rahmenbedingungen im Bereich " + track.shortLabel + " berücksichtigt werden müssen."
                    val assessment = service.evaluateAdaptiveProductionResponse(
                        plan = stagePlan,
                        prompt = prompt,
                        response = response,
                        diagnosticBriefing = briefing
                    ).getOrThrow()
                    assertTrue(assessment.feedbackDe.contains(track.shortLabel))
                    controller.recordAdaptiveProductionAssessment(
                        task = stageTask,
                        prompt = prompt,
                        response = response,
                        assessment = assessment
                    )
                }

                val saved = requireNotNull(dao.getAdaptiveLearningTask(stageTask.taskId))
                val stageEvidence = dao.getAdaptiveTaskEvidence(stageTask.taskId, stageTask.stage, stageTask.cycleNumber)
                assertEquals("All prompt assessments must persist for " + track.id, 3, stageEvidence.size)
                assertTrue(stageEvidence.all { it.scorePercent == 86 })
                val observationType = when (stageTask.stage) {
                    "DELAYED_TRANSFER" -> "DELAYED_TRANSFER"
                    "WEEKLY_TRANSFER" -> "WEEKLY_TRANSFER"
                    else -> "WRITING"
                }
                val stageObservations = dao.getValidObservationsForTask(observationType)
                    .filter { observation -> observation.promptId in prompts.map { it.promptId } }
                assertEquals("Three feedback observations must persist for " + track.id, 3, stageObservations.size)
                assertTrue(
                    "Evaluator feedback must be stored as evidence for " + track.id,
                    stageObservations.all {
                        JSONObject(it.rawEvidenceJson).optString("feedbackDe").contains(track.shortLabel)
                    }
                )
                return saved
            }

            val afterPractice = scoreCurrentStage(task)
            assertEquals("DELAYED_TRANSFER", afterPractice.stage)
            assertTrue(afterPractice.dueAt > System.currentTimeMillis() + 23 * 60 * 60 * 1_000L)

            val dueTransfer = afterPractice.copy(dueAt = System.currentTimeMillis() - 1L)
            dao.upsertAdaptiveLearningTask(dueTransfer)
            val afterDelayedReview = scoreCurrentStage(dueTransfer)
            assertEquals("WEEKLY_TRANSFER", afterDelayedReview.stage)
            assertTrue(afterDelayedReview.dueAt > System.currentTimeMillis() + 167 * 60 * 60 * 1_000L)

            val dueWeekly = afterDelayedReview.copy(dueAt = System.currentTimeMillis() - 1L)
            dao.upsertAdaptiveLearningTask(dueWeekly)
            val completed = scoreCurrentStage(dueWeekly)
            assertEquals("COMPLETED", completed.status)
            assertEquals("track-loop-" + track.id.lowercase(), completed.taskId)
            assertEquals(3, dao.getValidObservationsForTask("DELAYED_TRANSFER").count {
                it.rawEvidenceJson.contains(track.shortLabel)
            })
            assertEquals(3, dao.getValidObservationsForTask("WEEKLY_TRANSFER").count {
                it.rawEvidenceJson.contains(track.shortLabel)
            })
        }
    }
}
