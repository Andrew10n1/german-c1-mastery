package com.example

import android.content.Context
import androidx.room.Room
import androidx.test.core.app.ApplicationProvider
import com.example.ai.AdaptiveGeminiJsonClient
import com.example.ai.GeminiC1Service
import com.example.data.local.AppDatabase
import com.example.data.local.LearningObservationEntity
import com.example.data.local.OfflineAssessmentQueueEntity
import com.example.data.local.SrsCardStateEntity
import com.example.data.resource.GermanLearningResourceDiscovery
import com.example.data.resource.GermanResourceFormat
import com.example.domain.engine.AdaptiveRemediationPlanner
import com.example.domain.engine.DailyBeatType
import com.example.domain.engine.DiagnosticController
import com.example.domain.engine.ReviewedDailyRepair
import com.example.domain.engine.SessionLength
import com.example.domain.engine.SessionResumePlanner
import com.example.domain.model.C1Pillar
import com.example.domain.model.C1QuizItem
import com.example.domain.model.C1SkillDomain
import com.example.domain.model.ErrorArchetype
import com.example.domain.model.VisualDiagramType
import com.example.domain.model.AdaptiveProductionAssessment
import com.example.domain.model.WritingDiagnosticResult
import com.example.domain.model.WritingFeedbackCategory
import com.example.domain.model.WritingOriginalValidity
import com.example.data.curriculum.C1CurriculumRepository
import kotlinx.coroutines.test.runTest
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith
import com.example.SonareRobolectricTestRunner
import org.robolectric.annotation.Config
import com.example.domain.engine.persistAdaptiveTaskDrills
import com.example.domain.engine.reviewedRepairChoice
import com.example.domain.engine.submitReviewedRepairChoice

@RunWith(SonareRobolectricTestRunner::class)
@Config(sdk = [35])
class AdaptiveLearningLoopTest {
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

    @Test fun `original wording comparisons do not persist any diagnostic result`() = runTest {
        controller.ensureInitialized()
        val ctx = ApplicationProvider.getApplicationContext<Context>()
        val item = C1CurriculumRepository(ctx).getRealClozeProbes().first()
        val dao = db.diagnosticDao()
        assertTrue(item.originalWordingOnly)
        val rows = dao.getAllPillarMasteryOnce()
        val config = dao.getControllerConfigOnce()
        val alternative = (item.correctIndex + 1) % item.options.size
        assertFalse(controller.recordQuizAnswer(item, alternative, false, 1500L))
        assertFalse(controller.recordQuizAnswer(item, item.correctIndex, true, 1500L))
        assertEquals(rows, dao.getAllPillarMasteryOnce())
        assertEquals(config, dao.getControllerConfigOnce())
        assertTrue(dao.getRecentLearningObservations(10).isEmpty())
        assertTrue(dao.getMistakeLedgerOnce().isEmpty())
    }

    @Test fun `reviewed repair stores just the first observed operation after a restored retry`() = runTest {
        controller.ensureInitialized()
        val dao = db.diagnosticDao()
        val skill = C1SkillDomain.PRAGMATICS
        val now = System.currentTimeMillis()
        val seed = LearningObservationEntity(
            observationId = "review-prag-fixture-1", sessionId = null, taskType = "REGISTER_FIXTURE",
            itemVersion = "fixture-a", pillarId = C1Pillar.RHETORIK.id, scorePercent = 30,
            dimensionsJson = "{}", rawEvidenceJson = "{}", evaluatorVersion = "test-only", confidence = 0.9f,
            isValid = true, validityReason = null, promptId = null, recordingUri = null, createdAt = now, skillId = skill.id
        )
        val plan = requireNotNull(AdaptiveRemediationPlanner.createPlan(AdaptiveRemediationPlanner.summarize(
            listOf(seed, seed.copy(observationId = "review-prag-fixture-2", itemVersion = "fixture-b"))
        )))
        val task = controller.createAdaptiveLearningTask(plan, null)
        val ctx = ApplicationProvider.getApplicationContext<Context>()
        val base = C1CurriculumRepository(ctx).getAllQuizItems().first()
        val question = base.copy(id = "reviewed-repair-text-fixture", pillar = C1Pillar.RHETORIK,
            remediationTaskId = task.taskId, remediationStage = task.stage, remediationCycle = task.cycleNumber,
            assessedSkillId = skill.id, spokenAudioText = null, repairReview = com.example.domain.model.RepairProbeReview(
                "test-only", com.example.domain.model.RepairProbeOperation.MEETING_REGISTER))
        val wrong = (question.correctIndex + 1) % question.options.size
        val before = dao.getAllPillarMasteryOnce()
        assertNull(controller.reviewedRepairChoice(question))
        assertNull(controller.submitReviewedRepairChoice(question.copy(repairReview = null), wrong, 25L, true, task.dueAt))
        assertEquals(wrong, controller.submitReviewedRepairChoice(question, wrong, 25L, true, task.dueAt))
        val restored = DiagnosticController(dao, C1CurriculumRepository(ctx), geminiService = GeminiC1Service())
        assertEquals(wrong, restored.reviewedRepairChoice(question))
        assertEquals(wrong, restored.submitReviewedRepairChoice(question, question.correctIndex, 30L, true, task.dueAt + 100L))
        val observed = dao.getValidObservationsForTask(com.example.domain.engine.ReviewedDailyRepair.OBSERVATION_TYPE).single()
        assertEquals(skill.id, observed.skillId)
        assertEquals(0, observed.scorePercent)
        assertNull(observed.pillarId)
        assertEquals(before, dao.getAllPillarMasteryOnce())
        assertEquals(1, dao.getAdaptiveTaskEvidence(task.taskId, task.stage, task.cycleNumber).size)
        assertEquals(task.stage, dao.getAdaptiveLearningTask(task.taskId)?.stage)
    }

    @Test fun `cold restore replays only stage advancement after the atomic repair receipt boundary`() = runTest {
        controller.ensureInitialized()
        val dao = db.diagnosticDao()
        val ctx = ApplicationProvider.getApplicationContext<Context>()
        val skill = C1SkillDomain.PRAGMATICS
        val seed = LearningObservationEntity(
            observationId = "cut-fixture-1", sessionId = null, taskType = "REGISTER_FIXTURE", itemVersion = "fixture-a",
            pillarId = C1Pillar.RHETORIK.id, scorePercent = 35, dimensionsJson = "{}", rawEvidenceJson = "{}",
            evaluatorVersion = "fixture-only", confidence = 0.9f, isValid = true, validityReason = null,
            promptId = null, recordingUri = null, createdAt = 123L, skillId = skill.id
        )
        val plan = requireNotNull(AdaptiveRemediationPlanner.createPlan(AdaptiveRemediationPlanner.summarize(
            listOf(seed, seed.copy(observationId = "cut-fixture-2", itemVersion = "fixture-b"))
        )))
        val task = controller.createAdaptiveLearningTask(plan, null)
        val base = C1CurriculumRepository(ctx).getAllQuizItems().first()
        val questions = (1..3).map { index -> base.copy(id = "receipt-cut-fixture-$index", promptDe = "Fixture $index",
            pillar = C1Pillar.RHETORIK, remediationTaskId = task.taskId, remediationStage = task.stage,
            remediationCycle = task.cycleNumber, assessedSkillId = skill.id, spokenAudioText = null,
            repairReview = com.example.domain.model.RepairProbeReview("fixture-only", com.example.domain.model.RepairProbeOperation.MEETING_REGISTER)) }
        assertEquals(3, com.example.domain.engine.ReviewedDailyRepair.select(task, questions).size)
        questions.take(2).forEach { item ->
            assertEquals(item.correctIndex, controller.submitReviewedRepairChoice(item, item.correctIndex, 100L, false, task.dueAt))
        }
        val last = questions.last()
        val lastId = ReviewedDailyRepair.observationId(last)
        val firstBeat = ReviewedDailyRepair.BEAT_PREFIX + ReviewedDailyRepair.observationId(questions.first())
        assertNull(controller.reviewedRepairChoice(last))
        val firstChoiceAt = task.dueAt + 1L
        // Cut immediately after the application's Room receipt+evidence transaction, before its stage write.
        dao.commitReviewedRepairFirstChoice(seed.copy(
            observationId = lastId, taskType = com.example.domain.engine.ReviewedDailyRepair.OBSERVATION_TYPE,
            itemVersion = "MEETING_REGISTER:fixture-only", pillarId = null, scorePercent = 100,
            rawEvidenceJson = org.json.JSONObject(mapOf("itemId" to last.id, "selectedIndex" to last.correctIndex,
                "lastInBurst" to true, "remediationTaskId" to task.taskId,
                "sessionScope" to org.json.JSONObject(mapOf("dayKey" to "2026-12-17", "stintOffset" to 2,
                    "sessionLengthId" to SessionLength.STANDARD.id, "beatId" to firstBeat)))).toString(),
            evaluatorVersion = "reviewed-first-choice-v1", confidence = 0.55f, createdAt = firstChoiceAt, promptId = last.id
        ), com.example.data.local.AdaptiveTaskEvidenceEntity(task.taskId, task.stage, task.cycleNumber,
            last.id, true, 100, firstChoiceAt))
        val receiptRows = dao.getValidObservationsForTask(ReviewedDailyRepair.OBSERVATION_TYPE)
        val stored = SessionResumePlanner.StoredProgress(20_804L, "prior|$firstBeat|next", setOf("prior"))
        val selected = SessionResumePlanner.reviewedRepairReceipt(stored, emptyList(), receiptRows,
            "2026-12-17", 20_804L, 2, SessionLength.STANDARD)
        assertEquals(ReviewedDailyRepair.Recovery(lastId, firstBeat, firstChoiceAt), selected)
        assertEquals(setOf("prior"), stored.completedBeatIds)
        assertNull(SessionResumePlanner.reviewedRepairReceipt(stored, emptyList(), receiptRows,
            "2026-12-17", 20_804L, 0, SessionLength.STANDARD))
        assertNull(SessionResumePlanner.reviewedRepairReceipt(stored, emptyList(), receiptRows,
            "2026-12-17", 20_804L, 2, SessionLength.LONG))
        assertNull(SessionResumePlanner.reviewedRepairReceipt(stored, emptyList(), receiptRows,
            "2026-12-18", 20_805L, 2, SessionLength.STANDARD))
        assertNull(SessionResumePlanner.reviewedRepairReceipt(stored.copy(skippedBeatIds = setOf(firstBeat)),
            emptyList(), receiptRows, "2026-12-17", 20_804L, 2, SessionLength.STANDARD))
        assertNull(SessionResumePlanner.reviewedRepairReceipt(stored.copy(queueSignature = "prior|next"),
            emptyList(), receiptRows, "2026-12-17", 20_804L, 2, SessionLength.STANDARD))
        assertEquals(task.stage, dao.getAdaptiveLearningTask(task.taskId)?.stage)
        assertEquals(3, dao.getAdaptiveTaskEvidence(task.taskId, task.stage, task.cycleNumber).size)
        assertEquals(receiptRows, dao.getValidObservationsForTask(ReviewedDailyRepair.OBSERVATION_TYPE))
        val collision = com.example.data.local.ControllerDecisionRecordEntity(
            "fixture-collision", "TEST_ONLY", "NOT_A_TRANSITION", "Fixture forces the decision insert to fail.",
            "[]", "fixture", firstChoiceAt
        )
        dao.insertControllerDecisionRecord(collision)
        val failed = runCatching { dao.commitAdaptiveTaskTransition(task, task.copy(cycleNumber = task.cycleNumber + 1), collision) }
        assertTrue(failed.isFailure)
        assertEquals(task, dao.getAdaptiveLearningTask(task.taskId))
        val reopened = DiagnosticController(dao, C1CurriculumRepository(ctx), geminiService = GeminiC1Service())
        assertEquals(last.correctIndex, reopened.reviewedRepairChoice(last))
        val advanced = requireNotNull(dao.getAdaptiveLearningTask(task.taskId))
        assertEquals(com.example.domain.engine.ADAPTIVE_STAGE_TRANSFER, advanced.stage)
        assertEquals(task.cycleNumber + 1, advanced.cycleNumber)
        assertEquals(firstChoiceAt + task.transferDelayHours * 60L * 60 * 1000, advanced.dueAt)
        assertEquals(last.correctIndex, reopened.reviewedRepairChoice(last))
        assertEquals(advanced, dao.getAdaptiveLearningTask(task.taskId))
        val observed = dao.getValidObservationsForTask(com.example.domain.engine.ReviewedDailyRepair.OBSERVATION_TYPE)
        assertEquals(3, observed.size)
        val outcome = dao.getControllerDecisionRecords().single { it.decisionType == "ADAPTIVE_OUTCOME" }
        val evidenceIds = org.json.JSONArray(outcome.evidenceObservationIdsJson)
        assertEquals(observed.map { it.observationId }.toSet(), (0 until evidenceIds.length()).map { evidenceIds.getString(it) }.toSet())
        // A resumed writer that started from the old stage cannot replace the new explanation.
        assertFalse(dao.commitAdaptiveTaskTransition(task, advanced, outcome.copy(decisionId = "duplicate-outcome")))
        assertEquals(1, dao.getControllerDecisionRecords().count { it.decisionType == "ADAPTIVE_OUTCOME" })
    }

    @Test
    fun `resource discovery to native writing assessment schedules delayed transfer`() = runTest {
        val observation = LearningObservationEntity(
            observationId = "human-writing-baseline",
            sessionId = null,
            taskType = "WRITING",
            itemVersion = "human-benchmark-v1",
            pillarId = C1Pillar.RHETORIK.id,
            scorePercent = 45,
            dimensionsJson = """{"grammar":50,"coherence":40}""",
            rawEvidenceJson = """{"source":"test fixture"}""",
            evaluatorVersion = "human-rater-v1",
            confidence = 0.95f,
            isValid = true,
            validityReason = null,
            promptId = null,
            recordingUri = null,
            createdAt = System.currentTimeMillis(),
            skillId = C1SkillDomain.WRITING.id
        )
        val plan = AdaptiveRemediationPlanner.createPlan(
            AdaptiveRemediationPlanner.summarize(
                listOf(
                    observation,
                    observation.copy(
                        observationId = "human-writing-baseline-2",
                        itemVersion = "human-benchmark-v2",
                        createdAt = observation.createdAt + 1
                    )
                )
            )
        )
        assertNotNull(plan)
        plan!!

        val feedXml = """
            <rss><channel>
              <item><title>Bildungspolitik und soziale Teilhabe</title>
                <link>https://www.quarks.de/gesellschaft/2025-01/bildung</link>
                <description>Eine Reportage über Bildung, soziale Teilhabe und Chancengleichheit.</description>
              </item>
              <item><title>Nicht erlaubte Fremdquelle</title>
                <link>https://quarks.de.example.com/gesellschaft/artikel</link>
                <description>Dieser Link darf nicht in die Auswahl gelangen.</description>
              </item>
              <item><title>Unsichere HTTP-Quelle</title>
                <link>http://www.quarks.de/gesellschaft/unsicher</link>
                <description>Dieser Link darf nicht in die Auswahl gelangen.</description>
              </item>
            </channel></rss>
        """.trimIndent()
        val discovery = GermanLearningResourceDiscovery.discoverFromMockFeedResponses(
            plan = plan,
            feedXmlById = mapOf("quarks" to feedXml),
            interestTopics = setOf("Bildung")
        ).getOrThrow()
        assertTrue(discovery.feedFailures.isEmpty())
        val source = discovery.resources.single {
            it.title == "Bildungspolitik und soziale Teilhabe"
        }

        assertEquals(GermanResourceFormat.VISUAL_MAGAZINE, source.format)
        assertTrue(source.relatedSkills.contains(C1SkillDomain.READING))
        assertTrue(source.url.startsWith("https://www.quarks.de/"))
        assertFalse(discovery.resources.any { it.title.contains("Nicht erlaubte") || it.title.contains("Unsichere") })

        val dao = db.diagnosticDao()
        controller.ensureInitialized()
        dao.upsertLearningObservation(observation)
        val task = controller.createAdaptiveLearningTask(plan, source)
        val sourceWithFullText = source.copy(
            sourceTextContextDe = "Der vollständige Feedtext enthält überprüfbare zusätzliche Belege."
        )
        val generatedRequests = mutableListOf<String>()
        val gemini = GeminiC1Service(
            AdaptiveGeminiJsonClient { request ->
                generatedRequests += request
                when {
                    request.contains("Create exactly three new") -> """
                        {"prompts":[
                          {"titleDe":"These präzisieren","contextDe":"Eine Debatte über Bildung.","instructionDe":"Formuliere deine These und begründe sie mit einem Beleg.","targetObjectiveDe":"Eine klare These mit einem passenden Beleg verbinden."},
                          {"titleDe":"Ein Gegenargument einordnen","contextDe":"Eine andere Perspektive auf Bildung.","instructionDe":"Würdige ein Gegenargument und entkräfte es differenziert.","targetObjectiveDe":"Ein Gegenargument sprachlich differenziert einordnen."},
                          {"titleDe":"Transfer: Stadtplanung","contextDe":"Eine Sitzung des Stadtrats.","instructionDe":"Übertrage die Argumentationsstrategie auf eine neue kommunale Frage.","targetObjectiveDe":"Die Argumentationsstrategie in einem neuen Kontext selbstständig nutzen."}
                        ]}
                    """.trimIndent()
                    request.contains("Independently quality-check") ->
                        """{"approved":true,"issues":[]}"""
                    else -> """
                        {"assessmentStatus":"complete","scorePercent":84,"dimensionScores":{"grammar":84,"lexicalRange":83,"coherence":85,"taskAchievement":84,"naturalness":84},"assessmentConfidence":90,"feedbackDe":"Die Argumentation ist klar und gut belegt.","nextStepDe":"Variiere die Konnektoren im Transfer."}
                    """.trimIndent()
                }
            }
        )
        val prompts = gemini.generateAdaptiveProductionPrompts(
            task = task,
            plan = plan,
            diagnosticBriefing = "Schreibkompetenz ist noch nicht stabil belegt.",
            sourceResource = sourceWithFullText
        ).getOrThrow()
        assertEquals(3, prompts.size)
        assertTrue(generatedRequests.first().contains(source.title))
        assertTrue(generatedRequests.first().contains(source.url))
        assertTrue(generatedRequests.first().contains("do not claim"))
        assertTrue(generatedRequests.first().contains("überprüfbare zusätzliche Belege"))

        controller.persistAdaptiveTaskProductionPrompts(task, prompts)
        val storedPrompts = dao.getAdaptiveTaskPrompts(task.taskId, task.stage, task.cycleNumber)
        assertEquals(3, storedPrompts.size)
        assertEquals(source.title, storedPrompts.first().sourceResourceTitle)
        assertEquals(source.url, storedPrompts.first().sourceResourceUrl)
        val promptVersion = dao.getGeneratedContentVersions(
            "adaptive-production:${task.taskId}:${task.stage}:${task.cycleNumber}:0"
        ).single()
        assertEquals("gemini-3.8-flash", promptVersion.modelVersion)
        assertEquals("adaptive-production-v2", promptVersion.promptVersion)
        assertEquals("APPROVED", promptVersion.qualityStatus)

        val state = controller.buildMasterControlState(
            pillars = dao.getAllPillarMasteryOnce(),
            errorPatterns = dao.getErrorPatternsOnce(),
            srsStates = dao.getAllSrsStatesOnce(),
            recentLogs = dao.getRecentLogsOnce(),
            configEntity = dao.getControllerConfigOnce(),
            learningObservations = dao.getRecentLearningObservations(200),
            adaptiveTasks = listOf(task),
            adaptiveTaskPrompts = storedPrompts
        )
        // The source-grounded Discover beat now leads the connected loop;
        // the assessed production beat must still be present in the queue.
        assertTrue(
            "Assessed adaptive production must be delivered",
            state.dailySessionQueue.any { it.beatType == DailyBeatType.ADAPTIVE_PRODUCTION }
        )
        assertEquals(3, state.activeAdaptiveProductionPrompts.size)
        assertFalse(state.dailySessionQueue.any { it.beatType == DailyBeatType.ADAPTIVE_PROBE_BURST })

        prompts.forEach { prompt ->
            val assessment = gemini.evaluateAdaptiveProductionResponse(
                plan = plan,
                prompt = prompt,
                response = "Eine fundierte Bildungspolitik stärkt die Chancengleichheit, indem sie ...",
                diagnosticBriefing = "Schreibkompetenz ist noch nicht stabil belegt."
            ).getOrThrow()
            controller.recordAdaptiveProductionAssessment(
                task = task,
                prompt = prompt,
                response = "Eine fundierte Bildungspolitik stärkt die Chancengleichheit, indem sie ...",
                assessment = assessment
            )
        }

        val updatedTask = dao.getAdaptiveLearningTask(task.taskId)
        assertNotNull(updatedTask)
        assertEquals("DELAYED_TRANSFER", updatedTask?.stage)
        assertTrue(updatedTask!!.dueAt > System.currentTimeMillis() + 23 * 60 * 60 * 1_000L)
        val evidence = dao.getAdaptiveTaskEvidence(task.taskId, task.stage, task.cycleNumber)
        assertEquals(3, evidence.size)
        assertTrue(evidence.all { it.scorePercent == 84 })
        val persistedResults = dao.getValidObservationsForTask("WRITING")
            .filter { it.promptId in prompts.map { prompt -> prompt.promptId } }
        assertEquals(3, persistedResults.size)
        assertTrue(persistedResults.all { it.evaluatorVersion.contains("gemini-3.8-flash") })

        val transferTask = requireNotNull(dao.getAdaptiveLearningTask(task.taskId))
        val transferAssessment = AdaptiveProductionAssessment(
            scorePercent = 84,
            dimensionScores = mapOf(
                "grammar" to 84,
                "lexicalRange" to 84,
                "coherence" to 84,
                "taskAchievement" to 84
            ),
            feedbackDe = "Die Antwort erfüllt die Aufgabe.",
            nextStepDe = "Weiter variieren.",
            confidence = 0.9f,
            evaluatorVersion = "fixture-rubric-v1"
        )
        val earlyAssessmentError = runCatching {
            controller.recordAdaptiveProductionAssessment(
                task = transferTask,
                prompt = prompts.first(),
                response = "Eine fundierte Antwort.",
                assessment = transferAssessment
            )
        }.exceptionOrNull()
        assertTrue(earlyAssessmentError?.message?.contains("not due") == true)

        val dueTransferTask = transferTask.copy(dueAt = System.currentTimeMillis() - 1)
        dao.upsertAdaptiveLearningTask(dueTransferTask)
        val repeatedContextError = runCatching {
            controller.persistAdaptiveTaskProductionPrompts(dueTransferTask, prompts)
        }.exceptionOrNull()
        assertTrue(repeatedContextError?.message?.contains("new context and instruction") == true)

        val transferPrompts = prompts.map { prompt ->
            if (prompt.promptIndex == 2) {
                prompt.copy(
                    promptId = "${task.taskId}_DELAYED_TRANSFER_${dueTransferTask.cycleNumber}_2",
                    titleDe = "Neue Transfer-Situation",
                    contextDe = "Eine andere Organisation muss unter Zeitdruck Prioritäten setzen.",
                    instructionDe = "Übertragen Sie die Argumentationsstrategie auf die neue Organisation und begründen Sie die Prioritäten."
                )
            } else {
                prompt.copy(
                    promptId = "${task.taskId}_DELAYED_TRANSFER_${dueTransferTask.cycleNumber}_${prompt.promptIndex}"
                )
            }
        }
        controller.persistAdaptiveTaskProductionPrompts(dueTransferTask, transferPrompts)
        controller.recordAdaptiveProductionAssessment(
            task = dueTransferTask,
            prompt = transferPrompts.last(),
            response = "Die Organisation sollte zunächst die dringendsten Aufgaben priorisieren.",
            assessment = transferAssessment
        )
        val transferEvidence = dao.getValidObservationsForTask("DELAYED_TRANSFER")
        assertEquals(1, transferEvidence.size)
        assertEquals(C1SkillDomain.TRANSFER.id, transferEvidence.single().skillId)
    }

    @Test
    fun `passed delayed transfer schedules weekly transfer and weekly pass completes the task`() = runTest {
        val now = System.currentTimeMillis()
        val observation = LearningObservationEntity(
            observationId = "weekly-writing-baseline",
            sessionId = null,
            taskType = "WRITING",
            itemVersion = "human-benchmark-v1",
            pillarId = C1Pillar.RHETORIK.id,
            scorePercent = 45,
            dimensionsJson = """{"grammar":50,"coherence":40}""",
            rawEvidenceJson = """{"source":"test fixture"}""",
            evaluatorVersion = "human-rater-v1",
            confidence = 0.95f,
            isValid = true,
            validityReason = null,
            promptId = null,
            recordingUri = null,
            createdAt = now,
            skillId = C1SkillDomain.WRITING.id
        )
        val plan = AdaptiveRemediationPlanner.createPlan(
            AdaptiveRemediationPlanner.summarize(
                listOf(
                    observation,
                    observation.copy(
                        observationId = "weekly-writing-baseline-2",
                        itemVersion = "human-benchmark-v2",
                        createdAt = observation.createdAt + 1
                    )
                )
            )
        )!!
        val feedXml = """
            <rss><channel>
              <item><title>Bildungspolitik und soziale Teilhabe</title>
                <link>https://www.quarks.de/gesellschaft/2025-01/bildung</link>
                <description>Eine Reportage über Bildung, soziale Teilhabe und Chancengleichheit.</description>
              </item>
            </channel></rss>
        """.trimIndent()
        val discovery = GermanLearningResourceDiscovery.discoverFromMockFeedResponses(
            plan = plan,
            feedXmlById = mapOf("quarks" to feedXml),
            interestTopics = setOf("Bildung")
        ).getOrThrow()
        val source = discovery.resources.single { it.title == "Bildungspolitik und soziale Teilhabe" }
        val dao = db.diagnosticDao()
        controller.ensureInitialized()
        dao.upsertLearningObservation(observation)
        val task = controller.createAdaptiveLearningTask(plan, source)
        val gemini = GeminiC1Service(
            AdaptiveGeminiJsonClient { request ->
                when {
                    request.contains("Create exactly three new") -> """
                        {"prompts":[
                          {"titleDe":"These präzisieren","contextDe":"Eine Debatte über Bildung.","instructionDe":"Formuliere deine These und begründe sie mit einem Beleg.","targetObjectiveDe":"Eine klare These mit einem passenden Beleg verbinden."},
                          {"titleDe":"Ein Gegenargument einordnen","contextDe":"Eine andere Perspektive auf Bildung.","instructionDe":"Würdige ein Gegenargument und entkräfte es differenziert.","targetObjectiveDe":"Ein Gegenargument sprachlich differenziert einordnen."},
                          {"titleDe":"Transfer: Stadtplanung","contextDe":"Eine Sitzung des Stadtrats.","instructionDe":"Übertrage die Argumentationsstrategie auf eine neue kommunale Frage.","targetObjectiveDe":"Die Argumentationsstrategie in einem neuen Kontext selbstständig nutzen."}
                        ]}
                    """.trimIndent()
                    request.contains("Independently quality-check") ->
                        """{"approved":true,"issues":[]}"""
                    else -> """
                        {"assessmentStatus":"complete","scorePercent":84,"dimensionScores":{"grammar":84,"lexicalRange":83,"coherence":85,"taskAchievement":84,"naturalness":84},"assessmentConfidence":90,"feedbackDe":"Die Argumentation ist klar und gut belegt.","nextStepDe":"Variiere die Konnektoren im Transfer."}
                    """.trimIndent()
                }
            }
        )
        val prompts = gemini.generateAdaptiveProductionPrompts(
            task = task,
            plan = plan,
            diagnosticBriefing = "Schreibkompetenz ist noch nicht stabil belegt.",
            sourceResource = source
        ).getOrThrow()
        fun assessment() = AdaptiveProductionAssessment(
            scorePercent = 84,
            dimensionScores = mapOf(
                "grammar" to 84, "lexicalRange" to 83, "coherence" to 85,
                "taskAchievement" to 84, "naturalness" to 84
            ),
            feedbackDe = "Klar begründet.",
            nextStepDe = "Belege präzisieren.",
            confidence = 0.9f,
            evaluatorVersion = "fixture-rubric-v1"
        )

        controller.persistAdaptiveTaskProductionPrompts(task, prompts)
        prompts.forEach { prompt ->
            controller.recordAdaptiveProductionAssessment(
                task = task,
                prompt = prompt,
                response = "Eine fundierte Bildungspolitik stärkt die Chancengleichheit, indem sie ...",
                assessment = assessment()
            )
        }
        val transferTask = dao.getAdaptiveLearningTask(task.taskId)!!
        assertEquals("DELAYED_TRANSFER", transferTask.stage)

        // 24h transfer passes: a week-delayed probe is scheduled, not a completion.
        val dueTransferTask = transferTask.copy(dueAt = System.currentTimeMillis() - 1)
        dao.upsertAdaptiveLearningTask(dueTransferTask)
        val transferPrompts = prompts.map { prompt ->
            prompt.copy(
                promptId = "${task.taskId}_DELAYED_TRANSFER_${dueTransferTask.cycleNumber}_${prompt.promptIndex}",
                titleDe = "Neue Transfer-Situation ${prompt.promptIndex}",
                contextDe = "Eine andere Organisation muss unter Zeitdruck Prioritäten setzen (${prompt.promptIndex}).",
                instructionDe = "Übertrage die Argumentationsstrategie auf die neue Organisation und begründe die Prioritäten (${prompt.promptIndex})."
            )
        }
        controller.persistAdaptiveTaskProductionPrompts(dueTransferTask, transferPrompts)
        transferPrompts.forEach { prompt ->
            controller.recordAdaptiveProductionAssessment(
                task = dueTransferTask,
                prompt = prompt,
                response = "Die Organisation sollte zunächst die dringendsten Aufgaben priorisieren.",
                assessment = assessment()
            )
        }
        val weeklyTask = dao.getAdaptiveLearningTask(task.taskId)!!
        assertEquals("WEEKLY_TRANSFER", weeklyTask.stage)
        assertTrue(weeklyTask.dueAt > System.currentTimeMillis() + 167 * 60 * 60 * 1_000L)
        assertEquals(3, dao.getValidObservationsForTask("DELAYED_TRANSFER").size)

        // Weekly transfer passes: only now does the task complete.
        val dueWeeklyTask = weeklyTask.copy(dueAt = System.currentTimeMillis() - 1)
        dao.upsertAdaptiveLearningTask(dueWeeklyTask)
        val weeklyPrompts = prompts.map { prompt ->
            prompt.copy(
                promptId = "${task.taskId}_WEEKLY_TRANSFER_${dueWeeklyTask.cycleNumber}_${prompt.promptIndex}",
                titleDe = "Wöchentliche Transfer-Situation ${prompt.promptIndex}",
                contextDe = "Eine Woche später: ein neuer Stadtrat entscheidet (${prompt.promptIndex}).",
                instructionDe = "Wende die Strategie eine Woche später selbstständig im neuen Gremium an (${prompt.promptIndex})."
            )
        }
        controller.persistAdaptiveTaskProductionPrompts(dueWeeklyTask, weeklyPrompts)
        weeklyPrompts.forEach { prompt ->
            controller.recordAdaptiveProductionAssessment(
                task = dueWeeklyTask,
                prompt = prompt,
                response = "Die Strategie lässt sich auch eine Woche später selbstständig übertragen.",
                assessment = assessment()
            )
        }
        val completedTask = dao.getAdaptiveLearningTask(task.taskId)!!
        assertEquals("COMPLETED", completedTask.status)
        assertEquals(3, dao.getValidObservationsForTask("WEEKLY_TRANSFER").size)
    }

    @Test
    fun `offline assessment queue preserves responses and tracks retry attempts`() = runTest {
        val dao = db.diagnosticDao()
        val queued = OfflineAssessmentQueueEntity(
            queueId = "task:REPAIR:0:prompt-1",
            taskId = "task",
            stage = "REPAIR",
            cycleNumber = 0,
            promptId = "prompt-1",
            response = "Eine lokal gespeicherte Antwort.",
            createdAt = 1234L
        )

        dao.upsertOfflineAssessmentQueueItem(queued)

        assertEquals(queued, dao.getOfflineAssessmentQueueItem(queued.queueId))
        assertEquals(listOf(queued), dao.getOfflineAssessmentQueue())

        dao.incrementOfflineAssessmentAttempt(queued.queueId)
        assertEquals(1, dao.getOfflineAssessmentQueueItem(queued.queueId)?.attemptsCount)

        dao.deleteOfflineAssessmentQueueItem(queued.queueId)
        assertTrue(dao.getOfflineAssessmentQueue().isEmpty())
    }

    @Test
    fun `offline production retry keeps incomplete assessments unscored and removes valid retry`() = runTest {
        val now = System.currentTimeMillis()
        val baseline = LearningObservationEntity(
            observationId = "offline-writing-1",
            sessionId = null,
            taskType = "WRITING",
            itemVersion = "baseline-1",
            pillarId = C1Pillar.RHETORIK.id,
            scorePercent = 40,
            dimensionsJson = """{"grammar":40,"coherence":40}""",
            rawEvidenceJson = """{"source":"test"}""",
            evaluatorVersion = "fixture",
            confidence = 0.9f,
            isValid = true,
            validityReason = null,
            promptId = null,
            recordingUri = null,
            createdAt = now,
            skillId = C1SkillDomain.WRITING.id
        )
        val plan = requireNotNull(
            AdaptiveRemediationPlanner.createPlan(
                AdaptiveRemediationPlanner.summarize(
                    listOf(
                        baseline,
                        baseline.copy(
                            observationId = "offline-writing-2",
                            itemVersion = "baseline-2",
                            createdAt = now + 1
                        )
                    )
                )
            )
        )
        val task = controller.createAdaptiveLearningTask(plan, resource = null)
        val prompts = (0..2).map { index ->
            com.example.domain.model.AdaptiveProductionPrompt(
                promptId = "offline-prompt-$index",
                promptIndex = index,
                skill = C1SkillDomain.WRITING,
                titleDe = "Schreibaufgabe $index",
                contextDe = "Eine gesellschaftliche Debatte.",
                instructionDe = "Begründe deine Position.",
                targetObjectiveDe = "Eine klare Position formulieren."
            )
        }
        controller.persistAdaptiveTaskProductionPrompts(task, prompts)
        controller.enqueueOfflineProductionResponse(task, prompts.first(), "Eine begründete Antwort.")

        var evaluatorResponse = """{"assessmentStatus":"insufficient_evidence"}"""
        val retryController = DiagnosticController(
            db.diagnosticDao(),
            C1CurriculumRepository(ApplicationProvider.getApplicationContext()),
            GeminiC1Service(AdaptiveGeminiJsonClient { evaluatorResponse })
        )
        val queueId = "${task.taskId}:${task.stage}:${task.cycleNumber}:${prompts.first().promptId}"
        val failedRetry = retryController.retryOfflineProductionAssessment(queueId, "neutral")

        assertTrue(failedRetry.isFailure)
        assertEquals(1, db.diagnosticDao().getOfflineAssessmentQueueItem(queueId)?.attemptsCount)
        assertTrue(db.diagnosticDao().getAdaptiveTaskEvidence(task.taskId, task.stage, task.cycleNumber).isEmpty())
        assertTrue(
            db.diagnosticDao().getValidObservationsForTask("WRITING")
                .none { it.promptId == prompts.first().promptId }
        )

        evaluatorResponse = """
            {"assessmentStatus":"complete","scorePercent":84,
             "dimensionScores":{"grammar":84,"lexicalRange":84,"coherence":84,"taskAchievement":84,"naturalness":84},
             "assessmentConfidence":90,"feedbackDe":"Klar begründet.","nextStepDe":"Belege präzisieren."}
        """.trimIndent()
        val successfulRetry = retryController.retryOfflineProductionAssessment(queueId, "neutral")

        assertTrue(successfulRetry.isSuccess)
        assertNull(db.diagnosticDao().getOfflineAssessmentQueueItem(queueId))
        assertEquals(
            84,
            db.diagnosticDao().getAdaptiveTaskEvidence(task.taskId, task.stage, task.cycleNumber)
                .single().scorePercent
        )
        assertEquals(
            1,
            db.diagnosticDao().getValidObservationsForTask("WRITING")
                .count { it.promptId == prompts.first().promptId }
        )
    }

    @Test
    fun `adaptive evaluation rejects missing scored dimensions`() = runTest {
        val observation = LearningObservationEntity(
            observationId = "writing-baseline",
            sessionId = null,
            taskType = "WRITING",
            itemVersion = "baseline",
            pillarId = C1Pillar.RHETORIK.id,
            scorePercent = 50,
            dimensionsJson = "{}",
            rawEvidenceJson = "{}",
            evaluatorVersion = "fixture",
            confidence = 0.9f,
            isValid = true,
            validityReason = null,
            promptId = null,
            recordingUri = null,
            createdAt = System.currentTimeMillis(),
            skillId = C1SkillDomain.WRITING.id
        )
        val plan = requireNotNull(
            AdaptiveRemediationPlanner.createPlan(
                AdaptiveRemediationPlanner.summarize(
                    listOf(
                        observation,
                        observation.copy(
                            observationId = "writing-baseline-2",
                            itemVersion = "baseline-2",
                            createdAt = observation.createdAt + 1
                        )
                    )
                )
            )
        )
        var responseJson =
            """{"assessmentStatus":"complete","scorePercent":90,"dimensionScores":{"grammar":90,"lexicalRange":88,"coherence":91},"assessmentConfidence":90,"feedbackDe":"Gut.","nextStepDe":"Weiterarbeiten."}"""
        val gemini = GeminiC1Service(AdaptiveGeminiJsonClient { responseJson })
        val result = gemini.evaluateAdaptiveProductionResponse(
            plan = plan,
            prompt = com.example.domain.model.AdaptiveProductionPrompt(
                promptId = "writing-test",
                promptIndex = 0,
                skill = C1SkillDomain.WRITING,
                titleDe = "Schreibaufgabe",
                contextDe = "Eine Debatte.",
                instructionDe = "Begründe deine Position.",
                targetObjectiveDe = "Eine klare Position formulieren."
            ),
            response = "Ich vertrete die Auffassung, dass ...",
            diagnosticBriefing = "Schreibe präzise."
        )
        assertTrue(result.isFailure)

        responseJson = """{"assessmentStatus":"insufficient_evidence"}"""
        val incomplete = gemini.evaluateAdaptiveProductionResponse(
            plan = plan,
            prompt = com.example.domain.model.AdaptiveProductionPrompt(
                promptId = "writing-incomplete",
                promptIndex = 0,
                skill = C1SkillDomain.WRITING,
                titleDe = "Schreibaufgabe",
                contextDe = "Eine Debatte.",
                instructionDe = "Begründe deine Position.",
                targetObjectiveDe = "Eine klare Position formulieren."
            ),
            response = "Ich vertrete die Auffassung, dass ...",
            diagnosticBriefing = "Schreibe präzise."
        )
        assertTrue(incomplete.isFailure)
    }

    @Test
    fun `reading remediation records comparable skill evidence and versions generated content`() = runTest {
        val baseline = LearningObservationEntity(
            observationId = "reading-prior",
            sessionId = null,
            taskType = "READING_COMPREHENSION",
            itemVersion = "reading-comprehension-c1-v1",
            pillarId = C1Pillar.RHETORIK.id,
            scorePercent = 48,
            dimensionsJson = """{"inference":42,"argument":54}""",
            rawEvidenceJson = """{"source":"test"}""",
            evaluatorVersion = "fixture-v1",
            confidence = 0.9f,
            isValid = true,
            validityReason = null,
            promptId = null,
            recordingUri = null,
            createdAt = System.currentTimeMillis(),
            skillId = C1SkillDomain.READING.id
        )
        val plan = requireNotNull(
            AdaptiveRemediationPlanner.createPlan(
                AdaptiveRemediationPlanner.summarize(
                    listOf(
                        baseline,
                        baseline.copy(
                            observationId = "reading-baseline-2",
                            itemVersion = "reading-baseline-v2",
                            createdAt = baseline.createdAt + 1
                        )
                    )
                )
            )
        )
        val task = controller.createAdaptiveLearningTask(plan, null)
        val missionSteps = db.diagnosticDao().getReadingMissionSteps(task.taskId)
        assertEquals(8, missionSteps.size)
        assertEquals((1..8).toList(), missionSteps.map { it.stepNumber })
        assertTrue(missionSteps.all { it.status == "PENDING" })
        val passage = """
            Kommunale Bibliotheken werden häufig als Orte des Zugangs zu Wissen beschrieben. Ihre
            Bedeutung erschöpft sich jedoch nicht darin, Bücher bereitzustellen. Wer keinen ruhigen
            Arbeitsplatz oder keine stabile Internetverbindung besitzt, kann dort lernen, recherchieren
            und Unterstützung finden. Gleichzeitig verändert die Digitalisierung die Erwartungen an
            solche Einrichtungen: Neben gedruckten Medien werden Beratung, digitale Werkzeuge und
            Begegnungsräume wichtiger. Daraus folgt nicht, dass die klassische Ausleihe überflüssig
            wäre. Vielmehr hängt die Zukunft der Bibliothek davon ab, verschiedene Nutzungsformen zu
            verbinden und ihre Angebote an den konkreten Bedürfnissen der Bevölkerung auszurichten.
            Eine rein technische Modernisierung reicht dafür ebenso wenig aus wie die bloße Bewahrung
            gewohnter Strukturen. Entscheidend ist, ob die Einrichtung Teilhabe tatsächlich erleichtert.
        """.trimIndent().let { text ->
            // Test-only repeated fixture: exercises length validation, not linguistic/content quality.
            List(6) { text }.joinToString("\n\n")
        }
        val firstItems = readingItems("reading-v1", passage)
        val readingGemini = GeminiC1Service(AdaptiveGeminiJsonClient { error("No network call expected.") })
        readingGemini.validateSharedReadingPassage(firstItems)
        assertTrue(
            runCatching {
                readingGemini.validateSharedReadingPassage(
                    firstItems.mapIndexed { index, item ->
                        if (index == 1) item.copy(contextSnippet = item.contextSnippet + " Ein Zusatzsatz.")
                        else item
                    }
                )
            }.isFailure
        )

        assertTrue(
            runCatching {
                controller.persistAdaptiveTaskDrills(
                    task,
                    firstItems.map { it.copy(qualityGateChecksJson = null) }
                )
            }.isFailure
        )
        assertTrue(db.diagnosticDao().getAiQuizOnce().none { it.remediationTaskId == task.taskId })

        val firstSaved = controller.persistAdaptiveTaskDrills(task, firstItems)
        val secondSaved = controller.persistAdaptiveTaskDrills(task, readingItems("reading-v2", passage))
        val contentKey = requireNotNull(firstSaved.first().generatedContentKey)
        val versions = db.diagnosticDao().getGeneratedContentVersions(contentKey)
        assertEquals(2, versions.size)
        assertEquals(listOf(2), versions.filter { it.isActive }.map { it.versionNumber })
        assertTrue(versions.all { it.modelVersion == "gemini-3.8-flash" })
        val gateResults = db.diagnosticDao().getContentGateResults(contentKey)
        assertEquals(listOf(1, 2), gateResults.map { it.versionNumber })
        assertTrue(gateResults.all {
            it.qualityStatus == "PASS" && it.evaluatorVersion == "gemini-3.8-flash-drill-review-v1"
        })

        assertTrue(
            controller.rejectGeneratedContentVersion(
                versionId = versions.first { it.isActive }.versionId,
                reason = "The generated answer key was incorrect."
            )
        )
        val restored = db.diagnosticDao().getAiQuizOnce()
            .single { it.generatedContentKey == contentKey }
        assertEquals(firstSaved.first().id, restored.id)
        assertEquals(1, db.diagnosticDao().getGeneratedContentVersions(contentKey).single { it.isActive }.versionNumber)

        val scoredItem = firstSaved.first()
        controller.recordQuizAnswer(
            item = scoredItem,
            isCorrect = true,
            responseTimeMs = 8_000L
        )
        // Quiz templates are versioned by content fingerprint now; assert on the
        // comparable reading evidence itself, not a hardcoded version string.
        val comparable = db.diagnosticDao().getValidObservationsForTask("READING_COMPREHENSION")
        assertEquals(1, comparable.size)
        assertEquals(C1SkillDomain.READING.id, comparable.single().skillId)
        assertEquals(100, comparable.single().scorePercent)
        assertEquals("reading-v1-0", firstSaved.first().id)
        assertEquals("reading-v2-0", secondSaved.first().id)
    }

    @Test
    fun `controller schedules a reading baseline without treating missing data as weakness`() {
        val plan = AdaptiveRemediationPlanner.createPlan(AdaptiveRemediationPlanner.summarize(emptyList()))
        assertNotNull(plan)
        assertEquals(C1SkillDomain.READING, plan?.skill)
        assertEquals(0, plan?.evidenceCount)
        assertTrue(plan?.evidenceSummaryDe?.contains("keine bewertete Aufgabe") == true)
    }

    @Test
    fun `isolated score does not trigger remediation but persistent weakness is decision logged`() = runTest {
        controller.ensureInitialized()
        val dao = db.diagnosticDao()
        val first = LearningObservationEntity(
            observationId = "weak-grammar-1",
            sessionId = null,
            taskType = "WRITING",
            itemVersion = "writing-task-1",
            pillarId = C1Pillar.SATZGEFUEGE.id,
            scorePercent = 54,
            dimensionsJson = """{"grammar":54}""",
            rawEvidenceJson = """{"task":"first"}""",
            evaluatorVersion = "fixture-v1",
            confidence = 0.9f,
            isValid = true,
            validityReason = null,
            promptId = null,
            recordingUri = null,
            createdAt = 1L,
            skillId = C1SkillDomain.GRAMMAR.id
        )
        val second = first.copy(
            observationId = "weak-grammar-2",
            itemVersion = "writing-task-2",
            rawEvidenceJson = """{"task":"second"}""",
            createdAt = 2L
        )
        assertNull(
            AdaptiveRemediationPlanner.createPlan(
                AdaptiveRemediationPlanner.summarize(listOf(first))
            )
        )
        val plan = requireNotNull(
            AdaptiveRemediationPlanner.createPlan(
                AdaptiveRemediationPlanner.summarize(listOf(first, second))
            )
        )
        assertEquals(C1SkillDomain.GRAMMAR, plan.skill)
        dao.upsertLearningObservation(first)
        dao.upsertLearningObservation(second)

        val task = controller.createAdaptiveLearningTask(plan, null)
        val decision = dao.getControllerDecisionRecords().single { it.decisionType == "ADAPTIVE_TASK" }
        assertTrue(decision.selectedAction.contains(task.skillId))
        assertTrue(decision.rationale.contains(plan.objectiveDe))
        val evidenceIds = org.json.JSONArray(decision.evidenceObservationIdsJson)
        assertEquals(2, evidenceIds.length())
        assertTrue(
            (0 until evidenceIds.length()).map(evidenceIds::getString)
                .toSet().containsAll(setOf(first.observationId, second.observationId))
        )
    }

    @Test
    fun `writing assessment stores rubric version without turning a valid alternative into a mistake`() = runTest {
        controller.ensureInitialized()
        val transformation = com.example.domain.model.WritingTransformation(
            originalPhrase = "Ich denke, das ist sinnvoll.",
            upgradedPhrase = "Meines Erachtens ist dies sinnvoll.",
            ruleTag = "Register",
            explanation = "Die zweite Formulierung ist formeller.",
            originalValidity = WritingOriginalValidity.VALID,
            category = WritingFeedbackCategory.IMPROVEMENT
        )
        controller.recordWritingDiagnostic(
            WritingDiagnosticResult(
                estimatedLevel = "C1.1",
                c1Score = 78,
                upgradedText = "Meines Erachtens ist dies sinnvoll.",
                diagnosticFeedback = "Die Aussage ist klar.",
                detectedArchetypes = emptyList(),
                transformations = listOf(transformation),
                dimensionScores = mapOf(
                    "grammar" to 78,
                    "lexicalRange" to 76,
                    "coherence" to 80,
                    "taskAchievement" to 78
                ),
                confidence = 0.9f
            )
        )

        val assessment = db.diagnosticDao().getRecentAssessmentResults(5).single()
        assertEquals("c1-assessment-rubric-v2", assessment.rubricVersion)
        assertTrue(assessment.structuredPayload.contains("rubricVersion"))
        assertTrue(db.diagnosticDao().getMistakeLedgerOnce().isEmpty())
        val evidence = db.diagnosticDao().getValidObservationsForTask("WRITING").single()
        assertEquals("c1-assessment-rubric-v2", evidence.itemVersion)
    }

    @Test
    fun `controller exposes pattern diagnoses linked to persisted observation ids`() = runTest {
        controller.ensureInitialized()
        val dao = db.diagnosticDao()
        val template = C1CurriculumRepository(
            ApplicationProvider.getApplicationContext<Context>()
        ).getAllQuizItems().first()
        val mistakenItems = listOf("pattern-item-1", "pattern-item-2").map { id ->
            template.copy(id = id)
        }
        mistakenItems.forEach { item ->
            controller.recordQuizAnswer(
                item = item,
                selectedIndex = (item.correctIndex + 1) % item.options.size,
                isCorrect = false,
                responseTimeMs = 5_000L
            )
        }
        val observations = dao.getRecentLearningObservations(200)
        val state = controller.buildMasterControlState(
            pillars = dao.getAllPillarMasteryOnce(),
            errorPatterns = dao.getErrorPatternsOnce(),
            srsStates = dao.getAllSrsStatesOnce(),
            recentLogs = dao.getRecentLogsOnce(),
            configEntity = dao.getControllerConfigOnce(),
            mistakes = dao.getMistakeLedgerOnce(),
            learningObservations = observations
        )

        val diagnosis = state.errorPatternDiagnoses.single {
            it.archetypeId == template.archetype.id
        }
        assertEquals(2, diagnosis.observationCount)
        val mistakenItemIds = mistakenItems.map { it.id }.toSet()
        val quizObservations = observations.filter {
            org.json.JSONObject(it.rawEvidenceJson).getString("itemId") in mistakenItemIds
        }
        assertEquals(2, quizObservations.size)
        assertTrue(diagnosis.evidenceObservationIds.all { id ->
            quizObservations.any { it.observationId == id }
        })
        val repairProbe = state.dailySessionQueue.first {
            it.beatType == DailyBeatType.ADAPTIVE_PROBE_BURST
        }
        assertTrue(repairProbe.quizProbes.isNotEmpty())
        assertEquals(template.archetype.id, repairProbe.quizProbes.first().archetype.id)
    }

    @Test
    fun `delete all learner data clears personal evidence and restores only neutral priors`() = runTest {
        controller.ensureInitialized()
        val dao = db.diagnosticDao()
        val item = C1CurriculumRepository(
            ApplicationProvider.getApplicationContext<Context>()
        ).getAllQuizItems().first()
        controller.recordQuizAnswer(
            item = item,
            selectedIndex = item.correctIndex,
            isCorrect = true,
            responseTimeMs = 3_000L
        )
        assertTrue(dao.getRecentLearningObservations(10).isNotEmpty())
        assertTrue(dao.getMasteryEvents().isNotEmpty())
        assertTrue(dao.getRecentLogsOnce().isNotEmpty())

        controller.deleteAllLearnerData()

        assertTrue(dao.getRecentLearningObservations(10).isEmpty())
        assertTrue(dao.getMasteryEvents().isEmpty())
        assertTrue(dao.getRecentLogsOnce().isEmpty())
        assertTrue(dao.getControllerDecisionRecords().isEmpty())
        assertTrue(dao.getAllPillarMasteryOnce().isNotEmpty())
        assertEquals("PARETO_80_20", dao.getControllerConfigOnce()?.strategyModeId)
    }

    @Test
    fun `rebuilding the same plan does not log its EVPM predictions again`() = runTest {
        // Bug sweep 12 Dec 2026: every rebuild (each minute, each answer) used to insert one row per beat.
        controller.ensureInitialized()
        val dao = db.diagnosticDao()
        suspend fun build() = controller.buildMasterControlState(
            pillars = dao.getAllPillarMasteryOnce(),
            errorPatterns = dao.getErrorPatternsOnce(),
            srsStates = dao.getAllSrsStatesOnce(),
            recentLogs = dao.getRecentLogsOnce(),
            configEntity = dao.getControllerConfigOnce()
        )
        val first = build()
        val logged = dao.getControllerDecisionRecords().count { it.decisionType == "EVPM_PREDICTION" }
        assertEquals(first.dailySessionQueue.size, logged)
        build()
        build()
        assertEquals(logged, dao.getControllerDecisionRecords().count { it.decisionType == "EVPM_PREDICTION" })
    }

    @Test
    fun `weekly activity history is persisted from real app activity`() = runTest {
        controller.ensureInitialized()
        val dao = db.diagnosticDao()
        val config = requireNotNull(dao.getControllerConfigOnce()).copy(streakDays = 5)
        val withoutHistory = controller.buildMasterControlState(
            pillars = dao.getAllPillarMasteryOnce(),
            errorPatterns = dao.getErrorPatternsOnce(),
            srsStates = dao.getAllSrsStatesOnce(),
            recentLogs = dao.getRecentLogsOnce(),
            configEntity = config
        )
        assertFalse(withoutHistory.recentStudyDaysActive.any { it })

        val item = C1CurriculumRepository(
            ApplicationProvider.getApplicationContext<Context>()
        ).getAllQuizItems().first()
        controller.recordQuizAnswer(
            item = item,
            selectedIndex = item.correctIndex,
            isCorrect = true,
            responseTimeMs = 5_000L
        )

        // Use the app's local-time epoch-day convention (UTC-division flakes
        // across day boundaries for non-UTC time zones).
        val now = System.currentTimeMillis()
        val today = (now + java.util.TimeZone.getDefault().getOffset(now)) / 86_400_000L
        val activity = requireNotNull(dao.getDailyActivity(today))
        assertEquals(1, activity.activityCount)

        val state = controller.buildMasterControlState(
            pillars = dao.getAllPillarMasteryOnce(),
            errorPatterns = dao.getErrorPatternsOnce(),
            srsStates = dao.getAllSrsStatesOnce(),
            recentLogs = dao.getRecentLogsOnce(),
            configEntity = dao.getControllerConfigOnce(),
            dailyActivity = listOf(activity)
        )
        assertTrue(state.recentStudyDaysActive.last())
        assertEquals(1, state.recentStudyDaysActive.count { it })
    }

    @Test
    fun `exposure and assisted practice are audited without mastery while recognition updates it`() = runTest {
        controller.ensureInitialized()
        val dao = db.diagnosticDao()
        val initial = requireNotNull(
            dao.getAllPillarMasteryOnce().firstOrNull { it.pillarId == C1Pillar.SATZGEFUEGE.id }
        )
        repeat(50) { index ->
            controller.recordLearningObservation(
                observationId = "exposure-$index",
                taskType = "EXPOSURE",
                itemVersion = "unit-$index",
                pillar = C1Pillar.SATZGEFUEGE,
                scorePercent = null,
                dimensionsJson = "{}",
                rawEvidenceJson = """{"event":"exposure"}""",
                evaluatorVersion = "test",
                confidence = 0f,
                isValid = false,
                validityReason = "Exposure is not scored.",
                skillDomain = C1SkillDomain.GRAMMAR
            )
        }
        repeat(50) { index ->
            controller.recordLearningObservation(
                observationId = "assisted-$index",
                taskType = "QUIZ",
                itemVersion = "quiz-$index",
                pillar = C1Pillar.SATZGEFUEGE,
                scorePercent = 100,
                dimensionsJson = """{"assisted":true,"correct":true}""",
                rawEvidenceJson = """{"event":"assisted-practice"}""",
                evaluatorVersion = "test",
                confidence = 0.9f,
                isValid = true,
                skillDomain = C1SkillDomain.GRAMMAR
            )
        }
        val afterPractice = requireNotNull(
            dao.getAllPillarMasteryOnce().firstOrNull { it.pillarId == C1Pillar.SATZGEFUEGE.id }
        )
        assertEquals(initial.masteryScore, afterPractice.masteryScore, 0.001f)
        assertEquals(initial.confidenceSigma, afterPractice.confidenceSigma, 0.001f)

        repeat(50) { index ->
            controller.recordLearningObservation(
                observationId = "recognition-$index",
                taskType = "RECOGNITION",
                itemVersion = "recognition-$index",
                pillar = C1Pillar.SATZGEFUEGE,
                scorePercent = 100,
                dimensionsJson = """{"assisted":false,"correct":true}""",
                rawEvidenceJson = """{"event":"independent-recognition"}""",
                evaluatorVersion = "test",
                confidence = 0.9f,
                isValid = true,
                skillDomain = C1SkillDomain.GRAMMAR
            )
        }

        val afterRecognition = requireNotNull(
            dao.getAllPillarMasteryOnce().firstOrNull { it.pillarId == C1Pillar.SATZGEFUEGE.id }
        )
        assertTrue(afterRecognition.masteryScore > initial.masteryScore)
        assertTrue(afterRecognition.confidenceSigma < initial.confidenceSigma)
        assertEquals(50, dao.countMasteryEvents("EXPOSURE"))
        assertEquals(50, dao.countMasteryEvents("PRACTICE"))
        assertEquals(50, dao.countMasteryEvents("RECOGNITION"))
        assertEquals(
            50,
            AdaptiveRemediationPlanner.summarize(dao.getRecentLearningObservations(200))
                .first { it.skill == C1SkillDomain.GRAMMAR }
                .assessmentCount
        )
    }

    @Test
    fun `low confidence results have less influence on the next diagnostic activity`() = runTest {
        controller.ensureInitialized()
        val now = System.currentTimeMillis()
        fun writingObservation(id: String, score: Int, confidence: Float, createdAt: Long) =
            LearningObservationEntity(
                observationId = id,
                sessionId = null,
                taskType = "WRITING",
                itemVersion = id,
                pillarId = C1Pillar.RHETORIK.id,
                scorePercent = score,
                dimensionsJson = """{"coherence":$score}""",
                rawEvidenceJson = "{}",
                evaluatorVersion = "test",
                confidence = confidence,
                isValid = true,
                validityReason = null,
                promptId = id,
                recordingUri = null,
                createdAt = createdAt,
                skillId = C1SkillDomain.WRITING.id
            )

        val observations = listOf(
            writingObservation("reliable-writing", 100, 0.9f, now),
            writingObservation("uncertain-writing", 0, 0.1f, now + 1)
        )
        val evidence = AdaptiveRemediationPlanner.summarize(observations)
            .single { it.skill == C1SkillDomain.WRITING }
        assertEquals(90, evidence.averageScorePercent ?: -1)
        assertNull(AdaptiveRemediationPlanner.createPlan(listOf(evidence)))

        val dao = db.diagnosticDao()
        val state = controller.buildMasterControlState(
            pillars = dao.getAllPillarMasteryOnce(),
            errorPatterns = dao.getErrorPatternsOnce(),
            srsStates = dao.getAllSrsStatesOnce(),
            recentLogs = dao.getRecentLogsOnce(),
            configEntity = dao.getControllerConfigOnce(),
            learningObservations = observations
        )
        assertNull(state.remediationPlan)
    }

    @Test
    fun `weak scored evidence changes the generated next activity`() = runTest {
        controller.ensureInitialized()
        val now = System.currentTimeMillis()
        val observations = (0..1).map { index ->
            LearningObservationEntity(
                observationId = "weak-writing-$index",
                sessionId = null,
                taskType = "WRITING",
                itemVersion = "writing-$index",
                pillarId = C1Pillar.RHETORIK.id,
                scorePercent = 45 + index * 5,
                dimensionsJson = """{"coherence":45}""",
                rawEvidenceJson = "{}",
                evaluatorVersion = "test",
                confidence = 0.9f,
                isValid = true,
                validityReason = null,
                promptId = "writing-$index",
                recordingUri = null,
                createdAt = now + index,
                skillId = C1SkillDomain.WRITING.id
            )
        }
        val dao = db.diagnosticDao()
        val state = controller.buildMasterControlState(
            pillars = dao.getAllPillarMasteryOnce(),
            errorPatterns = dao.getErrorPatternsOnce(),
            srsStates = dao.getAllSrsStatesOnce(),
            recentLogs = dao.getRecentLogsOnce(),
            configEntity = dao.getControllerConfigOnce(),
            learningObservations = observations
        )

        assertEquals(C1SkillDomain.WRITING, state.remediationPlan?.skill)
        assertTrue(state.dailySessionQueue.any {
            it.beatType == DailyBeatType.ADAPTIVE_PROBE_BURST &&
                it.remediationPlan?.skill == C1SkillDomain.WRITING
        })
    }

    @Test
    fun `repeated correct answers on an identical easy template add dampened mastery credit`() = runTest {
        controller.ensureInitialized()
        val dao = db.diagnosticDao()
        val template = C1CurriculumRepository(
            ApplicationProvider.getApplicationContext<Context>()
        ).getAllQuizItems().first().copy(difficulty = 1, id = "easy-template-first")
        controller.recordQuizAnswer(
            item = template,
            isCorrect = true,
            responseTimeMs = 2_500L
        )
        val masteryAfterFirst = requireNotNull(
            dao.getAllPillarMasteryOnce().first { it.pillarId == template.pillar.id }
        )
        assertTrue(masteryAfterFirst.masteryScore < 83f)
        assertTrue(dao.getPrunedContentOnce().none { it.contentId == template.id })

        controller.recordQuizAnswer(
            item = template.copy(
                id = "easy-template-duplicate",
                options = template.options.reversed(),
                correctIndex = template.options.lastIndex - template.correctIndex
            ),
            isCorrect = true,
            responseTimeMs = 2_500L
        )
        val masteryAfterDuplicate = requireNotNull(
            dao.getAllPillarMasteryOnce().first { it.pillarId == template.pillar.id }
        )
        // Option (a) (3 Dec 2026, owner decision): a repeated correct answer on a known
        // template no longer discards the evidence; mastery moves up by
        // REPEATED_TEMPLATE_MASTERY_CREDIT (25%) of the gap to the fresh posterior.
        val freshJump = masteryAfterFirst.masteryScore - 52f
        val repeatedIncrement = masteryAfterDuplicate.masteryScore - masteryAfterFirst.masteryScore
        assertTrue(
            "repeated correct answer should add a little credit, was $repeatedIncrement",
            repeatedIncrement > 0.001f
        )
        assertTrue(
            "repeated credit must stay dampened below the fresh-template jump ($freshJump), was $repeatedIncrement",
            repeatedIncrement < freshJump
        )
        assertEquals(masteryAfterFirst.attemptsCount + 1, masteryAfterDuplicate.attemptsCount)

        val observations = dao.getRecentLearningObservations(200)
            .filter { it.itemVersion.contains("#template=") }
        assertEquals(2, observations.size)
        assertEquals(
            1,
            AdaptiveRemediationPlanner.summarize(observations)
                .single { it.assessmentCount == 1 }
                .assessmentCount
        )
    }

    @Test
    fun `SRS emits retention evidence only when a recall follows a 48 hour gap`() = runTest {
        controller.ensureInitialized()
        val dao = db.diagnosticDao()
        val cards = C1CurriculumRepository(
            ApplicationProvider.getApplicationContext<Context>()
        ).getAllVocabCards().take(2)
        assertEquals(2, cards.size)
        val now = System.currentTimeMillis()
        cards.forEachIndexed { index, card ->
            dao.upsertSrsState(
                SrsCardStateEntity(
                    cardId = card.id,
                    stabilityDays = 5f,
                    difficulty = 5f,
                    repetitions = 3,
                    lapses = 0,
                    nextReviewAt = now,
                    lastQuality = 3,
                    lastReviewedAt = now - (if (index == 0) 47L else 49L) * 60L * 60L * 1000L
                )
            )
            controller.recordSrsReview(card, quality = 3)
        }

        val regular = dao.getValidObservationsForTask("SRS_RECALL")
        val delayed = dao.getValidObservationsForTask("DELAYED_RECALL")
        assertEquals(1, regular.size)
        assertEquals(C1SkillDomain.VOCABULARY.id, regular.single().skillId)
        assertEquals(1, delayed.size)
        assertEquals(C1SkillDomain.RETENTION.id, delayed.single().skillId)
        assertEquals(1, dao.countMasteryEvents("DELAYED_RECALL"))
    }

    @Test
    fun `SRS self-ratings are recorded as evidence but never move pillar mastery`() = runTest {
        controller.ensureInitialized()
        val dao = db.diagnosticDao()
        val cards = C1CurriculumRepository(
            ApplicationProvider.getApplicationContext<Context>()
        ).getAllVocabCards().take(2)
        assertEquals(2, cards.size)
        val now = System.currentTimeMillis()
        val pillarIds = cards.map { it.pillar.id }.distinct()
        val initial = pillarIds.associateWith { pillarId ->
            requireNotNull(dao.getAllPillarMasteryOnce().firstOrNull { it.pillarId == pillarId })
        }
        // First card: 49-hour gap, so the strong self-rating (quality 4 -> 95)
        // classifies DELAYED_RECALL, the mastery-contributing path before this fix.
        // Second card: no prior SRS state, so the same rating classifies SRS_RECALL.
        dao.upsertSrsState(
            SrsCardStateEntity(
                cardId = cards[0].id,
                stabilityDays = 5f,
                difficulty = 5f,
                repetitions = 3,
                lapses = 0,
                nextReviewAt = now,
                lastQuality = 3,
                lastReviewedAt = now - 49L * 60L * 60L * 1000L
            )
        )
        cards.forEach { card -> controller.recordSrsReview(card, quality = 4) }
        pillarIds.forEach { pillarId ->
            val after = requireNotNull(
                dao.getAllPillarMasteryOnce().firstOrNull { it.pillarId == pillarId }
            )
            val before = requireNotNull(initial[pillarId])
            assertEquals(before.masteryScore, after.masteryScore, 0.001f)
            assertEquals(before.attemptsCount, after.attemptsCount)
            assertEquals(before.correctCount, after.correctCount)
        }
        // Evidence is still recorded; only the pillar update is skipped.
        assertEquals(1, dao.countMasteryEvents("DELAYED_RECALL"))
        assertEquals(1, dao.getValidObservationsForTask("DELAYED_RECALL").size)
        assertEquals(1, dao.getValidObservationsForTask("SRS_RECALL").size)
    }

    private fun readingItems(prefix: String, passage: String): List<C1QuizItem> {
        val questions = listOf(
            "Welche Hauptfunktion der Bibliothek wird neben der Ausleihe hervorgehoben?",
            "Welcher Zusammenhang besteht zwischen Digitalisierung und den Angeboten?",
            "Welche Schlussfolgerung lässt sich aus dem Text ziehen?"
        )
        return questions.mapIndexed { index, question ->
            C1QuizItem(
                id = "$prefix-$index",
                pillar = C1Pillar.RHETORIK,
                difficulty = 3,
                archetype = ErrorArchetype.REGISTER_COLLOCATION,
                promptDe = question,
                contextSnippet = passage,
                options = listOf("Option A", "Option B", "Option C", "Option D"),
                correctIndex = 0,
                visualDiagram = VisualDiagramType.NOMINAL_TRANSFORM_FLOW,
                explanationDe = "Die Antwort folgt aus dem Text.",
                explanationEn = "The answer follows from the passage.",
                trapNote = "",
                isAiGenerated = true,
                assessedSkillId = C1SkillDomain.READING.id,
                qualityGateChecksJson = """{"structure":true,"required_fields":true,"exactly_four_options":true,"non_empty_options":true,"distinct_options":true,"correct_index_range":true,"difficulty_range":true,"length_limits":true,"grammar_correct":true,"idiomatic_german":true,"naturalness":true,"register_appropriate":true,"c1_relevant":true,"plausible_distractors":true,"explanation_quality":true,"answer_index_consistency":true,"difficulty_suitability":true,"c1_relevance_heuristic":true,"duplicate_detection":true,"basic_naturalness":true,"educational_value":true,"answer_validity_deterministic":true}""",
                qualityGateEvaluatorVersion = "gemini-3.8-flash-drill-review-v1"
            )
        }
    }

    @Test
    fun `remediation targets the weakest scored assessment dimension`() {
        val observations = listOf(
            LearningObservationEntity(
                observationId = "writing-dimensions-1",
                sessionId = null,
                taskType = "WRITING",
                itemVersion = "writing-v1",
                pillarId = C1Pillar.RHETORIK.id,
                scorePercent = 72,
                dimensionsJson = """{"grammar":84,"coherence":42,"correct":false}""",
                rawEvidenceJson = "{}",
                evaluatorVersion = "fixture-v1",
                confidence = 0.9f,
                isValid = true,
                validityReason = null,
                promptId = null,
                recordingUri = null,
                createdAt = 1L,
                skillId = C1SkillDomain.WRITING.id
            ),
            LearningObservationEntity(
                observationId = "writing-dimensions-2",
                sessionId = null,
                taskType = "WRITING",
                itemVersion = "writing-v2",
                pillarId = C1Pillar.RHETORIK.id,
                scorePercent = 74,
                dimensionsJson = """{"grammar":80,"coherence":50}""",
                rawEvidenceJson = "{}",
                evaluatorVersion = "fixture-v1",
                confidence = 0.9f,
                isValid = true,
                validityReason = null,
                promptId = null,
                recordingUri = null,
                createdAt = 2L,
                skillId = C1SkillDomain.WRITING.id
            )
        )

        val evidence = AdaptiveRemediationPlanner.summarize(observations)
            .single { it.skill == C1SkillDomain.WRITING }
        val plan = requireNotNull(AdaptiveRemediationPlanner.createPlan(listOf(evidence)))

        assertEquals("coherence", evidence.weakestDimension)
        assertEquals(46, evidence.weakestDimensionScorePercent)
        assertTrue(plan.objectiveDe.contains("coherence (46%)"))
        assertTrue(plan.taskConstraintDe.contains("coherence (46%)"))
    }

    @Test
    fun `curriculum completion does not create learner skill evidence`() = runTest {
        controller.ensureInitialized()
        val dao = db.diagnosticDao()
        val unit = C1CurriculumRepository(
            ApplicationProvider.getApplicationContext<Context>()
        ).getAllRepoUnits().first()

        controller.recordRepoUnitStep(unit.id, "VISUAL")

        val state = controller.buildMasterControlState(
            pillars = dao.getAllPillarMasteryOnce(),
            errorPatterns = dao.getErrorPatternsOnce(),
            srsStates = dao.getAllSrsStatesOnce(),
            recentLogs = dao.getRecentLogsOnce(),
            configEntity = dao.getControllerConfigOnce(),
            mistakes = dao.getMistakeLedgerOnce(),
            unitProgress = dao.getRepoUnitProgressOnce(),
            learningObservations = dao.getRecentLearningObservations(200)
        )
        val updatedUnit = state.prioritizedRepoUnits.single { it.unit.id == unit.id }

        assertEquals(1, updatedUnit.completedStepsCount)
        assertFalse(updatedUnit.hasScoredEvidence)
        assertEquals(0, updatedUnit.masteryPercent)
        assertFalse(state.hasScoredSkillEvidence)
        assertEquals("Noch nicht eingestuft", state.cefrLevel)
    }
}
