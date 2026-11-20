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
import com.example.domain.model.C1QuizItem
import com.example.domain.model.C1SkillDomain
import com.example.domain.model.ErrorArchetype
import com.example.domain.model.VisualDiagramType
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
                        {"assessmentStatus":"complete","scorePercent":84,"dimensionScores":{"grammar":84,"lexicalRange":83,"coherence":85,"taskAchievement":84},"assessmentConfidence":90,"feedbackDe":"Die Argumentation ist klar und gut belegt.","nextStepDe":"Variiere die Konnektoren im Transfer."}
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
            .filter { it.promptId in prompts.map { prompt -> prompt.promptId } }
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
            AdaptiveRemediationPlanner.createPlan(AdaptiveRemediationPlanner.summarize(listOf(baseline)))
        )
        val task = controller.createAdaptiveLearningTask(plan, null)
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
        """.trimIndent()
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

        val firstSaved = controller.persistAdaptiveTaskDrills(task, firstItems)
        val secondSaved = controller.persistAdaptiveTaskDrills(task, readingItems("reading-v2", passage))
        val contentKey = requireNotNull(firstSaved.first().generatedContentKey)
        val versions = db.diagnosticDao().getGeneratedContentVersions(contentKey)
        assertEquals(2, versions.size)
        assertEquals(listOf(2), versions.filter { it.isActive }.map { it.versionNumber })
        assertTrue(versions.all { it.modelVersion == "gemini-3.8-flash" })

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
        val comparable = db.diagnosticDao().getComparableLearningObservations(
            taskType = "READING_COMPREHENSION",
            itemVersion = "reading-comprehension-c1-v1"
        )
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

        val today = System.currentTimeMillis() / 86_400_000L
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
                assessedSkillId = C1SkillDomain.READING.id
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
