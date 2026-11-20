package com.example

import android.content.Context
import androidx.room.Room
import androidx.test.core.app.ApplicationProvider
import com.example.ai.AdaptiveGeminiJsonClient
import com.example.ai.GeminiC1Service
import com.example.data.local.AppDatabase
import com.example.data.local.LearningObservationEntity
import com.example.data.resource.GermanLearningResourceDiscovery
import com.example.data.resource.GermanResourceFormat
import com.example.domain.engine.AdaptiveRemediationPlanner
import com.example.domain.engine.DailyBeatType
import com.example.domain.engine.DiagnosticController
import com.example.domain.model.C1Pillar
import com.example.domain.model.C1SkillDomain
import com.example.data.curriculum.C1CurriculumRepository
import kotlinx.coroutines.test.runTest
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36])
class AdaptiveLearningLoopTest {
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
            AdaptiveRemediationPlanner.summarize(listOf(observation))
        )
        assertNotNull(plan)
        plan!!

        val feedXml = """
            <rss><channel>
              <item><title>Bildungspolitik und soziale Teilhabe</title>
                <link>https://www.zeit.de/gesellschaft/2025-01/bildung</link>
                <description>Eine Reportage über Bildung, soziale Teilhabe und Chancengleichheit.</description>
              </item>
              <item><title>Nicht erlaubte Fremdquelle</title>
                <link>https://zeit.de.example.com/gesellschaft/artikel</link>
                <description>Dieser Link darf nicht in die Auswahl gelangen.</description>
              </item>
              <item><title>Unsichere HTTP-Quelle</title>
                <link>http://www.zeit.de/gesellschaft/unsicher</link>
                <description>Dieser Link darf nicht in die Auswahl gelangen.</description>
              </item>
            </channel></rss>
        """.trimIndent()
        val discovery = GermanLearningResourceDiscovery.discoverFromMockFeedResponses(
            plan = plan,
            feedXmlById = mapOf("zeit" to feedXml),
            interestTopics = setOf("Bildung")
        ).getOrThrow()
        assertTrue(discovery.feedFailures.isEmpty())
        val source = discovery.resources.single {
            it.title == "Bildungspolitik und soziale Teilhabe"
        }
        assertEquals(GermanResourceFormat.VISUAL_MAGAZINE, source.format)
        assertTrue(source.relatedSkills.contains(C1SkillDomain.WRITING))
        assertTrue(source.url.startsWith("https://www.zeit.de/"))
        assertFalse(discovery.resources.any { it.title.contains("Nicht erlaubte") || it.title.contains("Unsichere") })

        val dao = db.diagnosticDao()
        controller.ensureInitialized()
        dao.upsertLearningObservation(observation)
        val task = controller.createAdaptiveLearningTask(plan, source)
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
                        {"assessmentStatus":"complete","scorePercent":84,"dimensionScores":{"grammar":84,"lexicalRange":83,"coherence":85,"taskAchievement":84},"assessmentConfidence":90,"feedbackDe":"Die Argumentation ist klar und gut belegt.","nextStepDe":"Variiere die Konnektoren im Transfer."}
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
        assertEquals(3, prompts.size)
        assertTrue(generatedRequests.first().contains(source.title))
        assertTrue(generatedRequests.first().contains(source.url))
        assertTrue(generatedRequests.first().contains("do not claim"))
        assertTrue(generatedRequests.first().contains("full article/video"))

        controller.persistAdaptiveTaskProductionPrompts(task, prompts)
        val storedPrompts = dao.getAdaptiveTaskPrompts(task.taskId, task.stage, task.cycleNumber)
        assertEquals(3, storedPrompts.size)
        assertEquals(source.title, storedPrompts.first().sourceResourceTitle)
        assertEquals(source.url, storedPrompts.first().sourceResourceUrl)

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
        assertEquals(DailyBeatType.ADAPTIVE_PRODUCTION, state.dailySessionQueue.first().beatType)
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
            .filter { it.itemVersion.startsWith(task.taskId) }
        assertEquals(3, persistedResults.size)
        assertTrue(persistedResults.all { it.evaluatorVersion.contains("gemini-3.8-flash") })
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
            AdaptiveRemediationPlanner.createPlan(AdaptiveRemediationPlanner.summarize(listOf(observation)))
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
}
