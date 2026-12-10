package com.example

import android.app.Application
import android.content.Context
import android.os.Looper
import androidx.compose.runtime.snapshots.Snapshot
import androidx.compose.ui.graphics.Color
import androidx.lifecycle.ViewModelStore
import androidx.lifecycle.viewModelScope
import androidx.room.Room
import androidx.test.core.app.ApplicationProvider
import com.example.audio.PodcastFeedSpec
import com.example.audio.PodcastRssClient
import com.example.audio.WavPcmEncoder
import com.example.data.curriculum.C1CurriculumRepository
import com.example.data.local.AiGeneratedQuizEntity
import com.example.data.local.PillarMasteryEntity
import com.example.data.local.AiGeneratedSlideEntity
import com.example.data.local.AiGeneratedVocabEntity
import com.example.data.local.AppDatabase
import com.example.data.local.LearningObservationEntity
import com.example.data.local.SrsCardStateEntity
import com.example.data.resource.GermanLearningResourceDiscovery
import com.example.data.resource.GermanResourceFormat
import com.example.data.resource.ResourceFeed
import com.example.domain.engine.AdaptiveRemediationPlanner
import com.example.domain.engine.AutomaticityClassification
import com.example.domain.engine.CommanderOverrideConfig
import com.example.domain.engine.DailyBeatType
import com.example.domain.engine.DiagnosticController
import com.example.domain.engine.DirectiveActionType
import com.example.domain.engine.PsychometricMathEngine
import com.example.domain.model.C1Pillar
import com.example.domain.model.C1SkillDomain
import com.example.domain.model.CognitiveLoadLevel
import com.example.domain.model.ContextTrack
import com.example.audio.CloudPhonemeResult
import com.example.audio.GeminiLiveVoiceController
import com.example.audio.GermanPhonemeAnalyzer
import com.example.audio.GermanPhonemeCategory
import com.example.audio.GermanSpeechRecognizerController
import com.example.audio.LiveConnectionState
import com.example.audio.LiveRoleplayPersona
import com.example.audio.PcmVoiceActivityDetector
import com.example.audio.PhonemeAlignmentEvent
import com.example.audio.PhonemeStatus
import com.example.audio.SpeechDurationSource
import com.example.domain.model.ControllerStrategyMode
import com.example.domain.model.ErrorArchetype
import com.example.domain.model.PersonalizationErrorCategory11
import com.example.domain.model.SpontaneousCoachingEvaluation
import com.example.domain.model.VisualDiagramType
import com.example.ui.MainViewModel
import com.example.ui.theme.contentColorOnAccent
import com.example.ui.theme.VibeVisualStyle
import com.example.ui.theme.appVibePalette
import com.example.ai.GeminiC1Service
import kotlinx.coroutines.Job
import kotlinx.coroutines.test.runTest
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNotEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith
import com.example.SonareRobolectricTestRunner
import org.robolectric.Shadows.shadowOf
import org.robolectric.annotation.Config

@RunWith(SonareRobolectricTestRunner::class)
@Config(sdk = [35])
class ExampleRobolectricTest {

    private lateinit var db: AppDatabase
    private lateinit var controller: DiagnosticController
    private lateinit var curriculum: C1CurriculumRepository
    private val viewModelStore = ViewModelStore()
    private var nextViewModelId = 0
    private val viewModelJobs = mutableListOf<Job>()

    private fun createMainViewModel(application: Application): MainViewModel {
        val viewModel = MainViewModel(application, db, initializeBackgroundTasks = false)
        viewModelStore.put("main-view-model-${nextViewModelId++}", viewModel)
        viewModelJobs += checkNotNull(viewModel.viewModelScope.coroutineContext[Job])
        return viewModel
    }

    private fun awaitViewModelJobs() {
        val mainLooper = shadowOf(Looper.getMainLooper())
        val deadline = System.nanoTime() + 10_000_000_000L
        while (viewModelJobs.any { !it.isCompleted }) {
            mainLooper.idle()
            check(System.nanoTime() < deadline) {
                val unfinishedJobs = viewModelJobs.filterNot { it.isCompleted }
                "MainViewModel jobs did not finish: ${unfinishedJobs.joinToString { describeJob(it) }}"
            }
            Thread.yield()
        }
    }

    private fun describeJob(job: Job): String =
        "$job children=[${job.children.joinToString { describeJob(it) }}]"

    /** DataStore preferences hydrate asynchronously; idle the main looper until [predicate] holds. */
    private fun awaitCommanderConfig(
        flow: kotlinx.coroutines.flow.StateFlow<CommanderOverrideConfig>,
        predicate: (CommanderOverrideConfig) -> Boolean
    ): CommanderOverrideConfig {
        val mainLooper = shadowOf(Looper.getMainLooper())
        val deadline = System.nanoTime() + 10_000_000_000L
        while (!predicate(flow.value)) {
            mainLooper.idle()
            check(System.nanoTime() < deadline) {
                "Commander config did not hydrate from DataStore (last=${flow.value})"
            }
            Thread.yield()
        }
        return flow.value
    }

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
        viewModelStore.clear()
        viewModelJobs.forEach(Job::cancel)
        awaitViewModelJobs()
        DiagnosticController.epochDayProvider = { java.time.LocalDate.now().toEpochDay() }
        db.close()
    }

    private fun ShortArray.toPcm16Bytes(): ByteArray =
        ByteArray(size * 2).also { bytes ->
            forEachIndexed { index, sample ->
                bytes[index * 2] = (sample.toInt() and 0xFF).toByte()
                bytes[index * 2 + 1] = (sample.toInt() shr 8).toByte()
            }
        }

    @Test
    fun `authentic repo curriculum book bridges visual decks and situations are loaded`() {
        val context = ApplicationProvider.getApplicationContext<Context>()
        val appName = context.getString(R.string.app_name)
        assertEquals("Sonare", appName)

        // Seven communicative stages, with original units and new lessons.
        assertEquals(7, curriculum.getStages().size)
        val repoUnits = curriculum.getAllRepoUnits()
        assertEquals(46, repoUnits.size)

        // Verify Aspekte neu C1 & Sicher! C1 Textbook Bridges + Imprint Visual Decks
        assertEquals(28, repoUnits.count { it.bookBridge != null })
        assertTrue(repoUnits.any { it.bookBridge?.bookReference?.contains("Aspekte neu C1") == true })
        assertTrue(repoUnits.any { it.bookBridge?.bookReference?.contains("Sicher! C1") == true })
        assertTrue(repoUnits.all { it.visualDeck != null })
        val visualDecks = repoUnits.mapNotNull { it.visualDeck }
        assertEquals(46, visualDecks.size)
        assertTrue(visualDecks.map { it.motionSpec.style }.distinct().size > 1)
        assertTrue(visualDecks.all { deck ->
            deck.motionSpec.revealOrder.size == deck.steps.size &&
                deck.motionSpec.highlightSequence.size == deck.steps.size &&
                deck.motionSpec.revealOrder.sorted() == deck.steps.indices.toList()
        })

        // Verify 4 Context Tracks + Interactive Situations-Training Datasets
        assertTrue(repoUnits.first().contexts.containsKey(ContextTrack.ENGINEERING))
        assertTrue(repoUnits.first().contexts.containsKey(ContextTrack.COACHING))
        assertEquals(10, curriculum.getConversations().size)
        assertEquals(15, curriculum.getMediations().size)
        assertEquals(6, curriculum.getFootballScenarios().size)

        // Merged Vocab & Quiz Pools (365-Day Expansion)
        assertTrue(curriculum.getAllVocabCards().size >= 160)
        assertTrue(curriculum.getAllQuizItems().size >= 120)
        // Content grows over time; guard the floor and audit consistency, not an exact count.
        assertTrue(curriculum.getMediaImmersionMissions().size >= 16)
        val audit = curriculum.getYearAuditReport()
        assertEquals(
            curriculum.getPersonalizedLibrary().exercises.size + curriculum.getAllGeneratedExercises().size,
            audit.totalMultiSpeakerScenarios
        )
        assertEquals(
            curriculum.getMediaImmersionMissions().size + curriculum.getAuthenticListeningMissions().size,
            audit.totalLiveMediaMissions
        )
        assertEquals(4, audit.goetheExamMatrix.size)
    }

    @Test
    fun `diagnostic controller orchestrates repo units context tracks and zero initial assessment`() = runTest {
        controller.ensureInitialized()
        val dao = db.diagnosticDao()
        val baseline = controller.buildMasterControlState(
            pillars = dao.getAllPillarMasteryOnce(),
            errorPatterns = dao.getErrorPatternsOnce(),
            srsStates = emptyList(),
            recentLogs = dao.getRecentLogsOnce(),
            configEntity = dao.getControllerConfigOnce(),
            unitProgress = dao.getRepoUnitProgressOnce()
        )

        controller.updateContextTrack(ContextTrack.ENGINEERING)
        controller.recordRepoUnitStep("s1-explain", "VISUAL")
        controller.recordRepoUnitStep("s1-explain", "PUZZLE")

        val state = controller.buildMasterControlState(
            pillars = dao.getAllPillarMasteryOnce(),
            errorPatterns = dao.getErrorPatternsOnce(),
            srsStates = emptyList(),
            recentLogs = dao.getRecentLogsOnce(),
            configEntity = dao.getControllerConfigOnce(),
            unitProgress = dao.getRepoUnitProgressOnce()
        )

        assertEquals(ContextTrack.ENGINEERING, state.selectedContextTrack)
        assertEquals(7, state.stagesRoadmap.size)
        assertEquals(46, state.prioritizedRepoUnits.size)
        assertEquals(6, state.prioritizedRepoUnits.count { it.isParetoVital20 })

        val updatedSyntaxUnit = state.prioritizedRepoUnits.first { it.unit.id == "s1-explain" }
        assertTrue(updatedSyntaxUnit.visualDone)
        assertTrue(updatedSyntaxUnit.puzzleDone)
        assertEquals(2, updatedSyntaxUnit.completedStepsCount)

        // Placement (26 Nov): a fresh profile is NOT calibrated — the measured
        // placement quiz sets the flag (DiagnosticController.applyPlacementResult).
        assertFalse(state.calibrated)
        assertEquals(ControllerStrategyMode.PARETO_80_20, state.strategyMode)
        assertNotEquals(DirectiveActionType.RUN_CALIBRATION_SWEEP, state.directive.actionType)
        assertEquals(DirectiveActionType.LAUNCH_REPO_UNIT, state.directive.actionType)
        assertEquals(baseline.functionalC1ReadinessPercent, state.functionalC1ReadinessPercent)
        assertEquals(baseline.examReadinessPercent, state.examReadinessPercent)
        assertNull(state.precisionTelemetry.medianResponseSeconds)
        assertNull(state.precisionTelemetry.automaticityIndexPercent)
        assertEquals(CognitiveLoadLevel.UNKNOWN, state.cognitiveLoad)

        val nextItem = controller.selectNextAdaptiveItem(
            pool = curriculum.getAllQuizItems(),
            state = state,
            alreadyAskedIds = emptySet(),
            recentConsecutiveErrors = 0,
            calibrationMode = false,
            coveredPillarsInSession = emptySet()
        )
        assertNotNull(nextItem)

        val targetItem = nextItem!!
        val beforeMastery = state.pillarSnapshots.first { it.pillar == targetItem.pillar }.mastery
        controller.recordQuizAnswer(
            item = targetItem,
            selectedIndex = targetItem.correctIndex,
            isCorrect = true,
            responseTimeMs = 3800L,
            markCalibrated = true
        )

        val calibratedState = controller.buildMasterControlState(
            pillars = dao.getAllPillarMasteryOnce(),
            errorPatterns = dao.getErrorPatternsOnce(),
            srsStates = emptyList(),
            recentLogs = dao.getRecentLogsOnce(),
            configEntity = dao.getControllerConfigOnce(),
            unitProgress = dao.getRepoUnitProgressOnce()
        )
        val afterMastery = calibratedState.pillarSnapshots.first { it.pillar == targetItem.pillar }.mastery
        assertTrue(afterMastery > beforeMastery)
        assertTrue(calibratedState.calibrated)
    }

    @Test
    fun `diagnostic controller tracks mistakes fixes them and prunes low roi content`() = runTest {
        controller.ensureInitialized()
        val dao = db.diagnosticDao()
        val sampleQuiz = curriculum.getAllQuizItems().first { it.difficulty >= 3 }
        val wrongIndex = (sampleQuiz.correctIndex + 1) % sampleQuiz.options.size

        controller.recordQuizAnswer(
            item = sampleQuiz,
            selectedIndex = wrongIndex,
            isCorrect = false,
            responseTimeMs = 9200L,
            markCalibrated = true
        )

        val afterMistake = dao.getMistakeLedgerOnce()
        assertEquals(1, afterMistake.size)
        assertFalse(afterMistake.first().isResolved)

        val stateWithMistake = controller.buildMasterControlState(
            pillars = dao.getAllPillarMasteryOnce(),
            errorPatterns = dao.getErrorPatternsOnce(),
            srsStates = emptyList(),
            recentLogs = dao.getRecentLogsOnce(),
            configEntity = dao.getControllerConfigOnce(),
            mistakes = afterMistake
        )
        val repairPick = controller.selectNextAdaptiveItem(
            pool = curriculum.getAllQuizItems(),
            state = stateWithMistake,
            alreadyAskedIds = emptySet(),
            recentConsecutiveErrors = 0,
            calibrationMode = false,
            coveredPillarsInSession = emptySet(),
            mistakeRepairMode = true
        )
        assertEquals(sampleQuiz.id, repairPick?.id)

        controller.recordQuizAnswer(
            item = sampleQuiz,
            selectedIndex = sampleQuiz.correctIndex,
            isCorrect = true,
            responseTimeMs = 4500L
        )
        val afterRepair = dao.getMistakeLedgerOnce()
        assertTrue(afterRepair.first().isResolved)

        // Seed mastery above the prune threshold on a pillar with difficulty-1 items,
        // so the 80/20 sweep has a legitimate low-ROI candidate to prune.
        val trivialPillar = curriculum.getAllQuizItems().first { it.difficulty == 1 }.pillar
        dao.upsertPillarMastery(
            PillarMasteryEntity(
                pillarId = trivialPillar.id,
                masteryScore = 60f,
                confidenceSigma = 18f,
                attemptsCount = 12,
                correctCount = 10,
                recentStreak = 4,
                visualSlidesCompleted = 2,
                lastPracticedAt = System.currentTimeMillis()
            )
        )

        val initialPoolSize = controller.getActiveQuizPool().size
        val prunedCount = controller.runParetoPruneSweep()
        assertTrue("Expected low-ROI items to be pruned", prunedCount > 0)
        val prunedPoolSize = controller.getActiveQuizPool().size
        assertEquals(initialPoolSize - prunedCount, prunedPoolSize)

        val firstPruned = dao.getPrunedContentOnce().first()
        controller.restorePrunedItem(firstPruned.contentId)
        assertEquals(prunedPoolSize + 1, controller.getActiveQuizPool().size)
    }

    @Test
    fun `diagnostic controller dynamically merges ai synthesized slides vocab and probes`() = runTest {
        controller.ensureInitialized()
        val dao = db.diagnosticDao()
        val now = System.currentTimeMillis()

        dao.insertAiSlide(
            AiGeneratedSlideEntity(
                id = "ai_slide_test_1",
                pillarId = C1Pillar.NOMINALISIERUNG.id,
                headline = "AI Genitiv-Transformation",
                subheadline = "Synthesized for your 80/20 gap",
                diagramTypeName = VisualDiagramType.NOMINAL_TRANSFORM_FLOW.name,
                formulaBefore = "weil die Kosten steigen",
                formulaAfter = "infolge steigender Kosten",
                highlightRule = "infolge + Genitiv",
                keyInsight = "Replaces causal Nebensatz with high-density C1 Nominalstil.",
                microExampleDe = "Infolge steigender Energiekosten wurden Maßnahmen ergriffen.",
                microExampleGloss = "Due to rising energy costs, measures were taken.",
                commonTrap = "Avoid Dativ after infolge in formal C1 exams.",
                createdAt = now
            )
        )
        dao.insertAiVocab(
            AiGeneratedVocabEntity(
                id = "ai_vocab_test_1",
                pillarId = C1Pillar.NOMEN_VERB.id,
                expression = "in Betracht ziehen (+ Akk.)",
                grammarTag = "Nomen-Verb-Gefüge",
                register = "Wissenschaftssprache",
                meaningEn = "to take into consideration",
                exampleDe = "Man sollte alternative Ansätze in Betracht ziehen.",
                trapWarning = "Never say 'in Betrachtung nehmen'.",
                visualHint = "[in Betracht] -> [ziehen]",
                diagramTypeName = VisualDiagramType.COLLOCATION_NETWORK.name,
                createdAt = now
            )
        )
        dao.insertAllAiQuiz(
            listOf(
                AiGeneratedQuizEntity(
                    id = "ai_quiz_test_1",
                    pillarId = C1Pillar.NOMINALISIERUNG.id,
                    difficulty = 3,
                    archetypeId = ErrorArchetype.CASE_GOVERNMENT.id,
                    promptDe = "Wählen Sie die korrekte C1-Form:",
                    contextSnippet = "___ wachsender Kritik hält der Vorstand am Kurs fest.",
                    option0 = "Ungeachtet",
                    option1 = "Wegen dem",
                    option2 = "Trotz dass",
                    option3 = "Weil",
                    correctIndex = 0,
                    explanationDe = "'ungeachtet' verlangt den Genitiv.",
                    explanationEn = "'ungeachtet' governs the genitive case.",
                    trapNote = "'trotz dass' ist ungrammatisch.",
                    createdAt = now
                )
            )
        )

        val state = controller.buildMasterControlState(
            pillars = dao.getAllPillarMasteryOnce(),
            errorPatterns = dao.getErrorPatternsOnce(),
            srsStates = emptyList(),
            recentLogs = dao.getRecentLogsOnce(),
            configEntity = dao.getControllerConfigOnce(),
            aiSlides = dao.getAiSlidesOnce(),
            aiVocab = dao.getAiVocabOnce(),
            aiQuiz = dao.getAiQuizOnce()
        )

        assertEquals(3, state.paretoSummary.aiAddedContentCount)
        val nomMod = state.orderedModules.first { it.module.pillar == C1Pillar.NOMINALISIERUNG }
        assertTrue(nomMod.module.slides.any { it.id == "ai_slide_test_1" && it.isAiSynthesized })
        assertTrue(state.orderedSrsCards.any { it.card.id == "ai_vocab_test_1" && it.card.isAiGenerated })
        assertTrue(controller.getActiveQuizPool().any { it.id == "ai_quiz_test_1" && it.isAiGenerated })
    }

    @Test
    fun `viewed beat via generic continue records no practice evidence`() = runTest {
        // Owner directive P0.1a (6 Dec 2026): the bottom "Weiter" continue passes
        // VISUAL_COMPLETE with no learner response; it must stay Viewed and write
        // nothing to progress, mastery or daily-activity stores.
        controller.ensureInitialized()
        val dao = db.diagnosticDao()
        val sampleEx = curriculum.getPersonalizedLibrary().exercises.first()

        val completionsBefore = dao.getAllPillarMasteryOnce().associate { it.pillarId to it.activityCompletionCount }

        controller.recordPersonalizedBeat(sampleEx.id, "VISUAL_COMPLETE")

        assertNull(dao.getRepoUnitProgressById(sampleEx.id))
        assertEquals(completionsBefore, dao.getAllPillarMasteryOnce().associate { it.pillarId to it.activityCompletionCount })

        // A real renderer completion (a current DailyBeatType name, as passed by
        // VisualSessionBeat via beat.beatType.name) still records practice evidence.
        controller.recordPersonalizedBeat(sampleEx.id, "TEXTBOOK_VISUAL_BLUEPRINT")
        assertNotNull(dao.getRepoUnitProgressById(sampleEx.id))
    }

    @Test
    fun `personalized visual library loads exercises and scenario families without duplicates and tracks dual readiness`() = runTest {
        controller.ensureInitialized()
        val dao = db.diagnosticDao()

        val lib = curriculum.getPersonalizedLibrary()
        assertTrue(lib.scenarioFamilies.size >= 10)
        assertTrue(lib.exercises.size >= 42)
        assertEquals(0, lib.validationReport.duplicatesDetected)
        assertEquals(lib.exercises.size, lib.validationReport.totalExercises)
        assertTrue(lib.validationReport.missingAudioAssets.size >= 42)

        // Disclose synthetic speech without promising a specific unavailable engine.
        assertTrue(lib.exercises.all { it.audioRequirements.ttsDisclosure.isNotBlank() })
        assertTrue(lib.exercises.all { it.audioRequirements.ttsDisclosure.contains("synthet", ignoreCase = true) })
        assertTrue(lib.exercises.all { it.comprehensionTasks.isNotEmpty() })
        assertTrue(lib.exercises.all { it.acceptableAlternatives.size >= 2 })
        assertTrue(lib.exercises.all { it.connectedSpeechReductions.isNotEmpty() })

        // Verify contextual sentence-frame cards were merged into SRS vocabulary without isolated word lists
        assertTrue(curriculum.getAllVocabCards().any { it.id.startsWith("pf_voc_") })
        assertTrue(curriculum.getAllVocabCards().any { it.id.startsWith("yr_voc_") })

        val sampleEx = lib.exercises.first()
        controller.recordPersonalizedBeat(sampleEx.id, "BLIND_LISTEN")
        controller.recordSpontaneousCoachingEval(
            exercise = sampleEx,
            userReply = "Das steht zweimal auf dem Bon, schauen Sie bitte kurz.",
            eval = SpontaneousCoachingEvaluation(
                meaningCommunicatedWell = true,
                meaningFeedbackDe = "Verständlich und höflich formuliert.",
                naturalnessPercent = 74,
                primaryErrorCategory = PersonalizationErrorCategory11.NATURALNESS,
                detectedTranslationArtifactDe = "Leicht wörtliche Struktur.",
                registerAnalysisDe = "Alltagstauglich, mit Modalpartikel noch idiomatischer.",
                naturalAlternatives = sampleEx.acceptableAlternatives.map { it.text },
                targetedRepetitionPromptDe = "Nutzen Sie 'wohl' oder 'glaube ich' zur sanften Abtönung.",
                liveTransferChallengeDe = sampleEx.transferTask,
                dimensionScores = mapOf(
                    "grammar" to 84,
                    "lexicalRange" to 80,
                    "coherence" to 82,
                    "communication" to 86,
                    "naturalness" to 74
                )
            ).also { assertEquals(81, it.overallScorePercent) }
        )

        val state = controller.buildMasterControlState(
            pillars = dao.getAllPillarMasteryOnce(),
            errorPatterns = dao.getErrorPatternsOnce(),
            srsStates = emptyList(),
            recentLogs = dao.getRecentLogsOnce(),
            configEntity = dao.getControllerConfigOnce(),
            mistakes = dao.getMistakeLedgerOnce(),
            unitProgress = dao.getRepoUnitProgressOnce()
        )

        assertEquals(lib.exercises.size, state.prioritizedPersonalizedExercises.size)
        assertTrue(state.hasFunctionalReadinessEvidence)
        assertTrue(state.functionalC1ReadinessPercent in 20..99)
        assertFalse(state.hasExamReadinessEvidence)
        assertEquals(0, state.examReadinessPercent)

        val trackedEx = state.prioritizedPersonalizedExercises.first { it.exercise.id == sampleEx.id }
        assertTrue(trackedEx.blindListeningDone)
        assertTrue(trackedEx.spontaneousSpeakingDone)
        assertTrue(state.unresolvedMistakes.any { it.mistakeKey.startsWith("pf_${sampleEx.id}") })
    }

    @Test
    fun `daily session queue embeds visual beats and scales automatically with engine session length`() = runTest {
        controller.ensureInitialized()
        val dao = db.diagnosticDao()

        suspend fun loadStateWithGoal(minutes: Int, stintOffset: Int = 0) = run {
            controller.updateDailyGoal(minutes)
            controller.buildMasterControlState(
                pillars = dao.getAllPillarMasteryOnce(),
                errorPatterns = dao.getErrorPatternsOnce(),
                srsStates = emptyList(),
                recentLogs = dao.getRecentLogsOnce(),
                configEntity = dao.getControllerConfigOnce(),
                mistakes = dao.getMistakeLedgerOnce(),
                unitProgress = dao.getRepoUnitProgressOnce(),
                stintOffset = stintOffset
            )
        }

        val quickStint = loadStateWithGoal(5)
        assertEquals(5, quickStint.dailyGoalMinutes)
        assertEquals(2, quickStint.dailySessionQueue.size)

        val standardStint = loadStateWithGoal(15)
        assertEquals(15, standardStint.dailyGoalMinutes)
        assertEquals(4, standardStint.dailySessionQueue.size)

        val enduranceStint = loadStateWithGoal(35, stintOffset = 0)
        assertEquals(35, enduranceStint.dailyGoalMinutes)
        assertEquals(6, enduranceStint.dailySessionQueue.size)

        val nextLapStint = loadStateWithGoal(35, stintOffset = 1)
        assertEquals(6, nextLapStint.dailySessionQueue.size)
        assertTrue(nextLapStint.dailySessionQueue.first().id != enduranceStint.dailySessionQueue.first().id)
    }

    @Test
    fun `3pl response time custom srs and evpm content reorder decisively`() = runTest {
        controller.ensureInitialized()
        val dao = db.diagnosticDao()

        // 1. Verify 3PL + response-time evidence distinguishes fast and long correct responses.
        val fastPosterior = PsychometricMathEngine.computeBayesian3PlUpdate(
            priorMastery = 55f,
            priorSigma = 20f,
            currentTier = 2,
            recentStreak = 1,
            itemDifficulty = 3,
            isAiSurgical = false,
            isCorrect = true,
            responseTimeMs = 4_200L
        )
        val slowTranslatedPosterior = PsychometricMathEngine.computeBayesian3PlUpdate(
            priorMastery = 55f,
            priorSigma = 20f,
            currentTier = 2,
            recentStreak = 1,
            itemDifficulty = 3,
            isAiSurgical = false,
            isCorrect = true,
            responseTimeMs = 16_500L
        )
        assertEquals(AutomaticityClassification.FAST_CORRECT_RESPONSE, fastPosterior.automaticity)
        assertEquals(AutomaticityClassification.LONG_RESPONSE_TIME, slowTranslatedPosterior.automaticity)
        // Correctness and speed are decoupled: a slow correct answer is the same accuracy
        // evidence as a fast one. Speed only changes confidence and the fluency signal.
        assertEquals(
            "Slow correct answers must build the same accuracy mastery as fast ones",
            fastPosterior.updatedMastery,
            slowTranslatedPosterior.updatedMastery
        )
        assertTrue(
            "Speed still sharpens confidence",
            fastPosterior.updatedSigma < slowTranslatedPosterior.updatedSigma
        )
        assertEquals(1, fastPosterior.fluencySignal)
        assertEquals(-1, slowTranslatedPosterior.fluencySignal)

        // 2. Verify the local power-law scheduler's retention at its stability parameter.
        val now = System.currentTimeMillis()
        val sampleStateAtStability = SrsCardStateEntity(
            cardId = "test_custom_srs",
            stabilityDays = 10f,
            difficulty = 5f,
            repetitions = 3,
            lapses = 0,
            nextReviewAt = now, // elapsed == 10d == stabilityDays
            lastQuality = 3
        )
        val rAtStability = PsychometricMathEngine.computeCustomSrsRetrievability(sampleStateAtStability, now)
        assertEquals(0.90f, rAtStability, 0.01f)

        // 3. Verify slow >15s responses trigger Translation Risk & modify Spontaneous Speaking constraint
        val probes = curriculum.getAllQuizItems().take(3)
        probes.forEachIndexed { idx, q ->
            controller.recordQuizAnswer(
                item = q,
                selectedIndex = q.correctIndex,
                isCorrect = true,
                responseTimeMs = 15_800L,
                markCalibrated = idx == probes.lastIndex
            )
        }

        val stateWithTranslationRisk = controller.buildMasterControlState(
            pillars = dao.getAllPillarMasteryOnce(),
            errorPatterns = dao.getErrorPatternsOnce(),
            srsStates = dao.getAllSrsStatesOnce(),
            recentLogs = dao.getRecentLogsOnce(),
            configEntity = dao.getControllerConfigOnce(),
            mistakes = dao.getMistakeLedgerOnce(),
            unitProgress = dao.getRepoUnitProgressOnce()
        )
        assertTrue(stateWithTranslationRisk.precisionTelemetry.translationRiskDetected)
        assertTrue(stateWithTranslationRisk.dailySessionQueue.all { it.adaptation != null && it.evPerMinute > 0f })

        // The Discover beat is also a speaking activity; select the actual
        // spontaneous-response beat by its adaptation, not merely its type.
        val speakBeat = stateWithTranslationRisk.dailySessionQueue.firstOrNull {
            it.adaptation?.adaptationBadge == "AUTO-MOD: ANTI-ÜBERSETZUNG"
        }
        assertNotNull("Translation-risk response beat must be present", speakBeat)

        // 4. Verify logging an active mistake decisively reorders Sector 1 to Surgical Repair
        val hardItem = curriculum.getAllQuizItems().first { it.difficulty >= 3 }
        controller.recordQuizAnswer(
            item = hardItem,
            selectedIndex = (hardItem.correctIndex + 1) % hardItem.options.size,
            isCorrect = false,
            responseTimeMs = 6_000L
        )

        val stateAfterMistake = controller.buildMasterControlState(
            pillars = dao.getAllPillarMasteryOnce(),
            errorPatterns = dao.getErrorPatternsOnce(),
            srsStates = dao.getAllSrsStatesOnce(),
            recentLogs = dao.getRecentLogsOnce(),
            configEntity = dao.getControllerConfigOnce(),
            mistakes = dao.getMistakeLedgerOnce(),
            unitProgress = dao.getRepoUnitProgressOnce()
        )
        // Once a mistake is open the Discover prediction is intentionally omitted;
        // the decisive requirement is that surgical repair leads the queue.
        val repairBeat = stateAfterMistake.dailySessionQueue.firstOrNull {
            it.beatType == DailyBeatType.ADAPTIVE_PROBE_BURST
        }
        assertNotNull("Surgical repair beat must be present after a logged mistake; queue=" + stateAfterMistake.dailySessionQueue.map { "${it.id}:${it.beatType}:${it.sessionPhase}" } + " available=" + stateAfterMistake.availableSessionBeats.map { "${it.id}:${it.beatType}" } + " headline=" + stateAfterMistake.dailySessionQueue.size + " mistakes=" + dao.getMistakeLedgerOnce().size, repairBeat)
        assertEquals(
            "Urgent repair must be lifted to Sector 1",
            0,
            stateAfterMistake.dailySessionQueue.indexOf(repairBeat)
        )
        assertEquals("AUTO-MOD: MINIMALPAAR-REPARATUR", repairBeat?.adaptation?.adaptationBadge)
    }

    @Test
    fun `third consecutive correct quiz answer promotes one tier`() = runTest {
        controller.ensureInitialized()
        val dao = db.diagnosticDao()
        // Three distinct templates: repeated answers to the same item are deduplicated
        // by quizTemplateVersion and would not persist a fresh mastery update.
        val items = curriculum.getAllQuizItems()
            .filter { it.difficulty == 3 }
            .groupBy { it.pillar.id }
            .values.first { it.size >= 3 }
            .take(3)
        val pillarId = items.first().pillar.id
        dao.upsertPillarMastery(
            PillarMasteryEntity(
                pillarId = pillarId,
                masteryScore = 99f,
                confidenceSigma = 4.5f,
                attemptsCount = 10,
                correctCount = 10,
                recentStreak = 0,
                targetDifficultyTier = 2,
                visualSlidesCompleted = 0,
                lastPracticedAt = System.currentTimeMillis()
            )
        )
        suspend fun tier() = dao.getAllPillarMasteryOnce().first { it.pillarId == pillarId }.targetDifficultyTier

        repeat(2) { attempt ->
            val item = items[attempt]
            controller.recordQuizAnswer(
                item = item,
                selectedIndex = item.correctIndex,
                isCorrect = true,
                responseTimeMs = 4_000L
            )
            assertEquals("streak ${attempt + 1} must not promote", 2, tier())
        }
        val third = items[2]
        controller.recordQuizAnswer(
            item = third,
            selectedIndex = third.correctIndex,
            isCorrect = true,
            responseTimeMs = 4_000L
        )
        assertEquals("the third consecutive correct answer must promote exactly one tier", 3, tier())
    }

    @Test
    fun `wav pcm encoder podcast rss parser and post session active adaptation work reliably`() = runTest {
        // WeeklyRhythm weights the session queue by weekday (Sunday = retention/vocab,
        // Saturday = immersion/listening). Pin the engine clock to a Saturday so the
        // media-immersion queue assertion below is deterministic on any CI day.
        DiagnosticController.epochDayProvider = { 20778L } // 2026-11-21, a Saturday

        // 1. WavPcmEncoder RIFF/WAVE header verification
        val pcm = byteArrayOf(10, 20, 30, 40, 50, 60)
        val wav = WavPcmEncoder.wrapPcm16MonoToWav(pcm, sampleRate = 24_000)
        assertEquals(44 + pcm.size, wav.size)
        assertEquals('R'.code.toByte(), wav[0])
        assertEquals('I'.code.toByte(), wav[1])
        assertEquals('F'.code.toByte(), wav[2])
        assertEquals('F'.code.toByte(), wav[3])
        assertEquals('W'.code.toByte(), wav[8])
        assertEquals('A'.code.toByte(), wav[9])
        assertEquals('V'.code.toByte(), wav[10])
        assertEquals('E'.code.toByte(), wav[11])
        assertEquals(24_000, WavPcmEncoder.extractSampleRateFromMime("audio/L16;rate=24000"))

        // 2. PodcastRssClient XML enclosure parsing
        val sampleRss = """
            <?xml version="1.0" encoding="UTF-8"?>
            <rss version="2.0">
              <channel>
                <title>auto motor und sport moove</title>
                <item>
                  <title>AMG E-Performance Hybrid Analyse</title>
                  <pubDate>Tue, 18 Nov 2025 08:00:00 +0100</pubDate>
                  <enclosure url="https://cdn.example.de/amg_hybrid.mp3" type="audio/mpeg" length="123456"/>
                </item>
              </channel>
            </rss>
        """.trimIndent()
        val feed = PodcastFeedSpec("ams_moove", "ams moove", "Automotive", "https://example.de/rss", "https://example.de")
        val episodes = PodcastRssClient.parseRssXml(sampleRss, feed)
        assertEquals(1, episodes.size)
        assertEquals("AMG E-Performance Hybrid Analyse", episodes.first().title)
        assertEquals("https://cdn.example.de/amg_hybrid.mp3", episodes.first().audioUrl)

        // 3. Stint media immersion emission + Active Post-Session Controller Adaptation
        controller.ensureInitialized()
        val dao = db.diagnosticDao()
        val sessionStartedAtMs = System.currentTimeMillis()
        controller.updateDailyGoal(25)
        val qItem = curriculum.getAllQuizItems().first()
        controller.recordQuizAnswer(qItem, qItem.correctIndex, isCorrect = true, responseTimeMs = 15_200L)
        controller.recordMediaMissionCompleted("mm_ams_01", quizCorrect = true)

        val state25 = controller.buildMasterControlState(
            pillars = dao.getAllPillarMasteryOnce(),
            errorPatterns = dao.getErrorPatternsOnce(),
            srsStates = dao.getAllSrsStatesOnce(),
            recentLogs = dao.getRecentLogsOnce(),
            configEntity = dao.getControllerConfigOnce(),
            mistakes = dao.getMistakeLedgerOnce(),
            unitProgress = dao.getRepoUnitProgressOnce()
        )
        // Assert against availableSessionBeats, not the 5-slot dailySessionQueue: when a
        // remediation plan is active, the guaranteed remediation slot displaces the media
        // beat from the queue by design (evidence: debug run 5d1f36a). The mission's
        // guarantee is that media becomes playable, not that it outranks remediation.
        assertTrue(
            state25.availableSessionBeats.any { it.beatType == DailyBeatType.NATIVE_MEDIA_IMMERSION }
        )

        val adaptation = controller.concludeDailyStintAndAdapt(
            completedSectorsCount = 5,
            nextStintOffset = 1,
            sessionStartedAtMs = sessionStartedAtMs,
            plannedDurationMinutes = 25
        )
        assertEquals(5, adaptation.completedSectorsCount)
        assertEquals(100, adaptation.sessionAccuracyPercent)
        assertTrue(adaptation.nextStintPreviewTitles.isNotEmpty())
        assertTrue(adaptation.adjustedPillarsSummary.isNotEmpty())
        assertEquals(25, adaptation.plannedDurationMinutes)
        assertTrue(adaptation.scoredAssessmentCount > 0)
        assertEquals(100, adaptation.averageScorePercent)
        assertTrue(adaptation.primaryAdaptationReasonDe.contains("bewertete Ergebnisse"))
        assertTrue(adaptation.weakestPillarLabel.isNotBlank())
        assertTrue(adaptation.strongestPillarLabel.isNotBlank())
        assertTrue(adaptation.automaticityVerdictDe.isNotBlank())
        assertTrue(adaptation.controllerDecisionHeadlineDe.isNotBlank())
        assertTrue(adaptation.nextStintPreviewTitles.isNotEmpty())
        val nextStintDecision = dao.getControllerDecisionRecords().single {
            it.decisionType == "NEXT_STINT"
        }
        assertTrue(nextStintDecision.selectedAction.isNotBlank())
        assertTrue(nextStintDecision.rationale.contains("bewertete Ergebnisse"))
        assertTrue(org.json.JSONArray(nextStintDecision.evidenceObservationIdsJson).length() > 0)
        // §7.9 duration calibration (record-only): conclude must persist the
        // observed elapsed time against the planned estimate in the
        // controller-decision ledger. The session started moments before
        // conclude ran, so elapsed rounds to 0 against the 25-min plan.
        val calibration = dao.getControllerDecisionRecords().single {
            it.decisionType == "SESSION_DURATION_CALIBRATION"
        }
        assertEquals("0/25", calibration.selectedAction)
        val calibrationJson = org.json.JSONObject(calibration.metadataJson)
        assertEquals(25, calibrationJson.getInt("plannedDurationMinutes"))
        assertEquals(0, calibrationJson.getInt("elapsedDurationMinutes"))
    }

    @Test
    fun `single signature design provides dark editorial palette with contrast`() {
        val palette = appVibePalette()

        assertTrue(palette.isDark)
        assertEquals(Color(0xFF07091C), palette.canvasBg)
        // Ember replaced Antique Gold as the single accent (3 Dec 2026, owner direction).
        assertEquals(Color(0xFF9D8CFF), palette.primaryAccent)
        assertEquals(Color(0xFF090B0F), contentColorOnAccent(palette.primaryAccent))
        assertEquals(Color(0xFFF2F3FF), palette.textPrimary)
        assertEquals(Color(0xFFF2F3FF), palette.imprintStageText)
        assertEquals(VibeVisualStyle.SIGNATURE, palette.visualStyle)
        assertTrue(palette.heroDrawableRes != 0)
    }

    @Test
    fun `commander overrides, visible decision feed, and 28-unit roadmap prioritization work end to end`() = runTest {
        controller.ensureInitialized()
        val dao = db.diagnosticDao()

        // 1. Verify Autopilot visible decision feed
        val autoState = controller.buildMasterControlState(
            pillars = dao.getAllPillarMasteryOnce(),
            errorPatterns = dao.getErrorPatternsOnce(),
            srsStates = dao.getAllSrsStatesOnce(),
            recentLogs = dao.getRecentLogsOnce(),
            configEntity = dao.getControllerConfigOnce(),
            mistakes = dao.getMistakeLedgerOnce(),
            unitProgress = dao.getRepoUnitProgressOnce()
        )
        assertEquals(5, autoState.decisionFeed.size)
        assertTrue(autoState.decisionFeed.any { it.titleDe == "Lebenswelt-Rotation" })
        assertFalse(autoState.decisionFeed.first().isOverride)
        assertEquals(46, autoState.prioritizedRepoUnits.size)
        assertEquals(7, autoState.stagesRoadmap.size)

        // 2. Verify Commander override pinning Konjunktiv + restricting sector types + scaling audio speed
        controller.updateDailyGoal(25)
        val cmdOverride = CommanderOverrideConfig(
            commanderEnabled = true,
            pinnedFocusPillar = C1Pillar.KONJUNKTIV,
            enabledBeatTypes = setOf(
                DailyBeatType.BLIND_LISTENING_SCENE,
                DailyBeatType.LIVE_TACTICAL_TRANSFER
            ),
            audioSpeedBias = 0.90f,
            difficultyOffset = 1
        )
        val cmdState = controller.buildMasterControlState(
            pillars = dao.getAllPillarMasteryOnce(),
            errorPatterns = dao.getErrorPatternsOnce(),
            srsStates = dao.getAllSrsStatesOnce(),
            recentLogs = dao.getRecentLogsOnce(),
            configEntity = dao.getControllerConfigOnce(),
            mistakes = dao.getMistakeLedgerOnce(),
            unitProgress = dao.getRepoUnitProgressOnce(),
            commanderOverride = cmdOverride
        )
        assertTrue(cmdState.commanderConfig.commanderEnabled)
        assertTrue(cmdState.decisionFeed.first().isOverride)
        assertTrue(cmdState.dailySessionQueue.isNotEmpty())
        assertTrue(
            cmdState.dailySessionQueue.all {
                it.beatType == DailyBeatType.BLIND_LISTENING_SCENE ||
                    it.beatType == DailyBeatType.LIVE_TACTICAL_TRANSFER
            }
        )
        assertTrue(cmdState.dailySessionQueue.any { it.targetPillar == C1Pillar.KONJUNKTIV })

        // 3. Verify MainViewModel Commander persistence across recreations
        val app = ApplicationProvider.getApplicationContext<Application>()
        app.getSharedPreferences("german_c1_commander_prefs", Context.MODE_PRIVATE).edit().clear().commit()
        val vm = createMainViewModel(app)
        vm.pinFocusPillarInCommander(C1Pillar.RHETORIK)
        vm.setCommanderAudioSpeed(1.15f)
        vm.setCommanderDifficultyOffset(-1)

        val vmRestored = createMainViewModel(app)
        val restoredField = MainViewModel::class.java.getDeclaredField("_commanderConfig").apply {
            isAccessible = true
        }
        @Suppress("UNCHECKED_CAST")
        val restoredFlow = restoredField.get(vmRestored) as kotlinx.coroutines.flow.StateFlow<CommanderOverrideConfig>
        // DataStore hydration is asynchronous: wait until all persisted overrides are emitted.
        val restored = awaitCommanderConfig(restoredFlow) {
            it.commanderEnabled &&
                it.pinnedFocusPillar == C1Pillar.RHETORIK &&
                kotlin.math.abs(it.audioSpeedBias - 1.15f) < 0.01f &&
                it.difficultyOffset == -1
        }
        assertTrue(restored.commanderEnabled)
        assertEquals(C1Pillar.RHETORIK, restored.pinnedFocusPillar)
        assertEquals(1.15f, restored.audioSpeedBias, 0.01f)
        assertEquals(-1, restored.difficultyOffset)

        vmRestored.resetCommanderToAutopilot()
        assertFalse(restoredFlow.value.commanderEnabled)
        assertEquals(null, restoredFlow.value.pinnedFocusPillar)
    }

    @Test
    fun `german prosody analyzer computes wpm filler count and C1 speech flow score correctly`() {
        val context = ApplicationProvider.getApplicationContext<Context>()
        // 5 Dec 2026: GermanSpeechRecognizerController holds Compose
        // mutableStateOf fields, so constructing and driving it in the global
        // snapshot leaves later compose tests in the same fork never idle
        // (AppNotIdleException at setContent in DaylightLearningTest and
        // DiktatScreenTest; same mechanism as the 2 Dec SpeechPipelineE2eTest
        // fix). Controller use runs inside Snapshot.withMutableSnapshot.
        val controller = Snapshot.withMutableSnapshot { GermanSpeechRecognizerController(context) }

        // 1. Fluent C1 Nominalstil sentence without fillers in ~5 seconds (13 words -> ~156 WPM)
        val fluentC1Speech = "Infolge thermischer Belastungsspitzen am Wechselrichter empfiehlt das Ingenieursteam eine temporäre Spitzenleistungsbegrenzung zwecks Gewährleistung."
        Snapshot.withMutableSnapshot { controller.analyzeProsody(fluentC1Speech, customDurationSec = 6.0f) }

        val metricsFluent = controller.prosodyMetrics
        assertNotNull(metricsFluent)
        assertEquals(0, metricsFluent!!.fillerWordCount)
        assertTrue(metricsFluent.detectedFillers.isEmpty())
        assertTrue("WPM should be in fluent range", metricsFluent.wordsPerMinute in 100..160)
        assertTrue("Measured duration should produce a flow score", metricsFluent.flowScorePercent != null)
        assertTrue("Flow score should be high without fillers", metricsFluent.flowScorePercent!! >= 85)

        // 2. Hesitation markers are counted; legitimate discourse particles are not.
        val fillerSpeech = "Also, wir müssen ähm halt eigentlich das Auto drosseln, weil ähm der Motor kocht."
        Snapshot.withMutableSnapshot { controller.analyzeProsody(fillerSpeech, customDurationSec = 7.0f) }

        val metricsFiller = controller.prosodyMetrics
        assertNotNull(metricsFiller)
        assertEquals(2, metricsFiller!!.fillerWordCount)
        assertTrue(metricsFiller.detectedFillers.contains("ähm"))
        assertFalse(metricsFiller.detectedFillers.contains("also"))
        assertFalse(metricsFiller.detectedFillers.contains("halt"))
        assertFalse(metricsFiller.detectedFillers.contains("eigentlich"))
        assertTrue(
            "Flow score should be penalized for fillers",
            metricsFiller.flowScorePercent!! < metricsFluent.flowScorePercent!!
        )

        Snapshot.withMutableSnapshot {
            controller.analyzeProsody("Das war sehr, sehr präzise. Also, wir setzen den Vorschlag um.", customDurationSec = 5f)
        }
        assertTrue(
            "Legitimate intensification and discourse markers are not hesitation fillers",
            requireNotNull(controller.prosodyMetrics).detectedFillers.isEmpty()
        )

        Snapshot.withMutableSnapshot {
            controller.analyzeProsody("Also, also, wir sollten den Ablauf prüfen.", customDurationSec = 4f)
        }
        assertEquals(listOf("also"), requireNotNull(controller.prosodyMetrics).detectedFillers)
    }

    @Test
    fun `pcm voice activity detection uses onset hysteresis pre-roll and silence hangover`() {
        val detector = PcmVoiceActivityDetector()
        val silence = ShortArray(640).toPcm16Bytes()
        val speech = ShortArray(640) { 1_200 }.toPcm16Bytes()

        repeat(4) { detector.process(silence) }
        assertFalse(detector.process(speech).speechStarted)
        val onset = detector.process(speech)
        assertTrue(onset.speechStarted)
        assertTrue(onset.isSpeech)
        assertEquals(3, onset.captureFrames.size)
        assertEquals(1_280, onset.voicedSamples)

        repeat(9) {
            val active = detector.process(silence)
            assertTrue(active.isSpeech)
            assertFalse(active.speechEnded)
            assertEquals(0, active.voicedSamples)
        }
        val ended = detector.process(silence)
        assertTrue(ended.speechEnded)
        assertFalse(ended.isSpeech)
    }

    @Test
    fun `prosody estimates duration without presenting estimated speed as measured`() {
        val context = ApplicationProvider.getApplicationContext<Context>()
        val controller = Snapshot.withMutableSnapshot { GermanSpeechRecognizerController(context) }
        Snapshot.withMutableSnapshot {
            controller.analyzeProsody("Eine kurze spontane Antwort ohne Sprachgrenzen.")
        }

        val metrics = requireNotNull(controller.prosodyMetrics)
        assertEquals(SpeechDurationSource.ESTIMATED_FROM_TRANSCRIPT, metrics.durationSource)
        assertNull(metrics.durationSeconds)
        assertNotNull(metrics.estimatedDurationSeconds)
        assertEquals(0, metrics.wordsPerMinute)
        assertNull(metrics.flowScorePercent)
    }

    @Test
    fun `adaptive remediation plans use valid scored skill evidence only`() {
        val unscored = LearningObservationEntity(
            observationId = "completion-only",
            sessionId = "session",
            taskType = "VISUAL_LESSON",
            itemVersion = "unit-1",
            pillarId = C1Pillar.SATZGEFUEGE.id,
            scorePercent = null,
            dimensionsJson = "{}",
            rawEvidenceJson = "{}",
            evaluatorVersion = "none",
            confidence = 0.9f,
            isValid = false,
            validityReason = "Activity completion is not assessment evidence.",
            promptId = null,
            recordingUri = null,
            createdAt = 1L
        )
        assertTrue(
            AdaptiveRemediationPlanner.summarize(listOf(unscored))
                .all { it.assessmentCount == 0 }
        )
        val baselinePlan = requireNotNull(
            AdaptiveRemediationPlanner.createPlan(AdaptiveRemediationPlanner.summarize(listOf(unscored)))
        )
        assertEquals(C1SkillDomain.READING, baselinePlan.skill)
        assertEquals(0, baselinePlan.evidenceCount)

        val scored = unscored.copy(
            observationId = "writing-assessment",
            taskType = "WRITING",
            pillarId = null,
            scorePercent = 58,
            isValid = true,
            validityReason = null,
            skillId = C1SkillDomain.WRITING.id,
            createdAt = 2L
        )
        assertNull(
            AdaptiveRemediationPlanner.createPlan(
                AdaptiveRemediationPlanner.summarize(listOf(unscored, scored))
            )
        )
        val plan = requireNotNull(
            AdaptiveRemediationPlanner.createPlan(
                AdaptiveRemediationPlanner.summarize(
                    listOf(
                        unscored,
                        scored,
                        scored.copy(
                            observationId = "writing-assessment-2",
                            itemVersion = "writing-v2",
                            createdAt = 3L
                        )
                    )
                )
            )
        )
        assertEquals(C1SkillDomain.WRITING, plan.skill)
        assertEquals(C1Pillar.RHETORIK, plan.targetPillar)
        assertTrue(plan.taskConstraintDe.isNotBlank())
        assertTrue(plan.successCriteriaDe.contains("80%"))
        assertTrue(AdaptiveRemediationPlanner.shouldRetry(plan, attemptsUsed = 1, scorePercent = 70))
        assertFalse(AdaptiveRemediationPlanner.shouldRetry(plan, attemptsUsed = 2, scorePercent = 70))
    }


    @Test
    fun `german phoneme analyzer does not score transcript alone and merges aligned cloud evaluation`() {
        // 1. Analyze German phrase with key trouble spots & explicit substitution traps ('isch', 'konnen')
        val sampleWithTraps = "Ich sprechen über Prüfung für Standpunkt fertig vernünftig Nacht konnen isch"
        val report = GermanPhonemeAnalyzer.analyzeTranscriptAndAudio(
            transcript = sampleWithTraps,
            targetReference = "Ich spreche über Prüfung für Standpunkt fertig vernünftig Nacht können ich",
            durationSecOverride = 4.2f
        )

        assertNull(report.overallAccuracyPercent)
        assertEquals(5, report.categoryScores.size)
        assertTrue(report.wordBreakdown.any { it.category == GermanPhonemeCategory.ICH_ACH_CH })
        assertTrue(report.wordBreakdown.any { it.category == GermanPhonemeCategory.UMLAUT_ROUNDING })
        assertTrue(report.wordBreakdown.any { it.category == GermanPhonemeCategory.INITIAL_SP_ST_CLUSTERS })

        // Target guidance is sourced from the reference; the transcript alone yields no phoneme score.
        val konnenItem = report.wordBreakdown.firstOrNull { it.word.equals("können", ignoreCase = true) }
        assertNotNull(konnenItem)
        assertEquals(PhonemeStatus.UNASSESSED, konnenItem!!.status)
        assertNull(konnenItem.scorePercent)

        // Verify Ach-Laut [x] detection in "Nacht", [ʃt] in "Standpunkt", and '-ig' [ɪç] in "fertig"
        val nachtItem = report.wordBreakdown.firstOrNull { it.word.equals("Nacht", ignoreCase = true) }
        assertEquals("[x]", nachtItem?.ipaSymbol)
        val standpunktItem = report.wordBreakdown.firstOrNull { it.word.equals("Standpunkt", ignoreCase = true) }
        assertEquals("[ʃt]", standpunktItem?.ipaSymbol)
        val fertigItem = report.wordBreakdown.firstOrNull { it.word.equals("fertig", ignoreCase = true) }
        assertEquals("[ɪç]", fertigItem?.ipaSymbol)

        // 2. Verify Cloud Phoneme Merge overrides flagged words & enriches tip
        val cloud = CloudPhonemeResult(
            overallPronunciationPercent = 82,
            flaggedWords = listOf("Prüfung"),
            categoryScores = mapOf(
                GermanPhonemeCategory.UMLAUT_ROUNDING.id to 71,
                GermanPhonemeCategory.ICH_ACH_CH.id to 88
            ),
            actionableTipDe = "Lippen bei 'Prüfung' stärker runden.",
            alignmentEvents = listOf(
                PhonemeAlignmentEvent(
                    word = "Prüfung",
                    phoneme = "ü",
                    expectedIpa = "[y:]",
                    observedSound = "[ʏ] with reduced rounding",
                    observation = "The vowel is fronted but the lips remain insufficiently rounded.",
                    startMs = 1_200,
                    endMs = 1_480,
                    scorePercent = 62,
                    confidence = 0.91f,
                    errorLabel = "Lippen stärker runden."
                )
            ),
            confidence = 0.91f
        )
        val merged = GermanPhonemeAnalyzer.mergeWithCloudEvaluation(report, cloud)
        assertTrue(merged.hasCloudAudioAssessment)
        assertEquals("Lippen bei 'Prüfung' stärker runden.", merged.geminiAudioFeedbackDe)
        val pruefungMerged = merged.wordBreakdown.first { it.word == "Prüfung" }
        assertEquals(PhonemeStatus.FOCUS, pruefungMerged.status)
    }

    @Test
    fun `acoustic dsp telemetry computes valid rms zcr and dynamic stress range from pcm16`() {
        val sampleRate = 16_000
        val totalSamples = sampleRate * 1 // 1 second
        val pcm = ByteArray(totalSamples * 2)
        for (i in 0 until totalSamples) {
            // Envelope alternating loud stressed syllables and soft syllables
            val envelope = if ((i / 3200) % 2 == 0) 14000.0 else 3000.0
            val sample = (kotlin.math.sin(2.0 * Math.PI * 440.0 * i / sampleRate) * envelope).toInt()
                .coerceIn(-32768, 32767)
            pcm[i * 2] = (sample and 0xFF).toByte()
            pcm[i * 2 + 1] = ((sample shr 8) and 0xFF).toByte()
        }

        val summary = GermanPhonemeAnalyzer.computeAcousticTelemetry(
            pcm16Mono = pcm,
            sampleRate = sampleRate,
            wordCount = 3
        )
        assertTrue("Duration should be ~1.0s", requireNotNull(summary.durationSec) in 0.9f..1.1f)
        assertTrue("RMS should be meaningful > 0.05", requireNotNull(summary.energyRms) > 0.05f)
        assertTrue("ZCR for 440Hz at 16kHz should be ~0.055", requireNotNull(summary.fricativeSharpnessRatio) in 0.02f..0.15f)
        assertTrue("Syllable amplitude step should produce > 8 dB dynamic range", requireNotNull(summary.stressDynamicRangeDb) > 8.0f)
        assertTrue("WPM should be calculated cleanly", requireNotNull(summary.estimatedWpm) in 100..220)
    }

    @Test
    fun `live roleplay personas and gemini live voice controller initialize and switch cleanly`() = runTest {
        assertEquals(4, LiveRoleplayPersona.entries.size)
        assertTrue(LiveRoleplayPersona.entries.all { it.voiceName.isNotBlank() && it.systemPromptDe.isNotBlank() })

        val context = ApplicationProvider.getApplicationContext<Context>()
        val controller = GeminiLiveVoiceController(context = context, scope = this)
        assertEquals(LiveConnectionState.IDLE, controller.connectionState)
        assertEquals(LiveRoleplayPersona.MERCEDES_RD, controller.activePersona)

        controller.selectPersona(LiveRoleplayPersona.PORSCHE_WEISSACH)
        assertEquals(LiveRoleplayPersona.PORSCHE_WEISSACH, controller.activePersona)

        controller.selectPersona(LiveRoleplayPersona.BVB_PRESS)
        assertEquals(LiveRoleplayPersona.BVB_PRESS, controller.activePersona)
        controller.release()
    }

    @Test
    fun `fresh user starts from zero metrics climbs on first activity and resets cleanly`() = runTest {
        val dao = db.diagnosticDao()
        controller.ensureInitialized()

        val initialState = controller.buildMasterControlState(
            pillars = dao.getAllPillarMasteryOnce(),
            errorPatterns = dao.getErrorPatternsOnce(),
            srsStates = dao.getAllSrsStatesOnce(),
            recentLogs = dao.getRecentLogsOnce(),
            configEntity = dao.getControllerConfigOnce(),
            mistakes = dao.getMistakeLedgerOnce(),
            unitProgress = dao.getRepoUnitProgressOnce()
        )
        assertEquals(0, initialState.minutesToday)
        assertEquals(0, initialState.streakDays)
        assertEquals(0, initialState.totalXp)
        assertEquals(ContextTrack.GENERAL, initialState.selectedContextTrack)
        assertTrue(initialState.prioritizedRepoUnits.all { it.masteryPercent == 0 })

        // First completed quiz probe increments Day-1 streak to 1 and adds XP/minutes
        val firstItem = curriculum.getAllQuizItems().first()
        controller.recordQuizAnswer(firstItem, firstItem.correctIndex, isCorrect = true, responseTimeMs = 4000L)

        val afterFirstState = controller.buildMasterControlState(
            pillars = dao.getAllPillarMasteryOnce(),
            errorPatterns = dao.getErrorPatternsOnce(),
            srsStates = dao.getAllSrsStatesOnce(),
            recentLogs = dao.getRecentLogsOnce(),
            configEntity = dao.getControllerConfigOnce(),
            mistakes = dao.getMistakeLedgerOnce(),
            unitProgress = dao.getRepoUnitProgressOnce()
        )
        assertEquals(1, afterFirstState.streakDays)
        assertTrue(afterFirstState.totalXp > 0)
        assertTrue(afterFirstState.minutesToday > 0)

        // Full reset returns user cleanly to 0
        controller.resetDiagnosticTelemetry()
        val resetState = controller.buildMasterControlState(
            pillars = dao.getAllPillarMasteryOnce(),
            errorPatterns = dao.getErrorPatternsOnce(),
            srsStates = dao.getAllSrsStatesOnce(),
            recentLogs = dao.getRecentLogsOnce(),
            configEntity = dao.getControllerConfigOnce(),
            mistakes = dao.getMistakeLedgerOnce(),
            unitProgress = dao.getRepoUnitProgressOnce()
        )
        assertEquals(0, resetState.minutesToday)
        assertEquals(0, resetState.streakDays)
        assertEquals(0, resetState.totalXp)
        assertTrue(resetState.prioritizedRepoUnits.all { it.masteryPercent == 0 })

        // Onboarding preference starts false for fresh user and flips on complete
        val app = ApplicationProvider.getApplicationContext<Application>()
        app.getSharedPreferences("german_c1_onboarding_prefs", Context.MODE_PRIVATE).edit().clear().commit()
        val vm = createMainViewModel(app)
        assertFalse(vm.onboardingCompleted.value)
        vm.completeOnboarding(null, 20)
        assertTrue(vm.onboardingCompleted.value)
    }

    @Test
    fun `controller auto rotates context tracks across stints unless manually pinned`() = runTest {
        val dao = db.diagnosticDao()
        controller.ensureInitialized()

        suspend fun snapshotAt(offset: Int) = controller.buildMasterControlState(
            pillars = dao.getAllPillarMasteryOnce(),
            errorPatterns = dao.getErrorPatternsOnce(),
            srsStates = dao.getAllSrsStatesOnce(),
            recentLogs = dao.getRecentLogsOnce(),
            configEntity = dao.getControllerConfigOnce(),
            stintOffset = offset
        )

        val stint0 = snapshotAt(0)
        val stint1 = snapshotAt(1)
        val stint2 = snapshotAt(2)
        val stint3 = snapshotAt(3)

        assertTrue(stint0.isAutoRotateTrack)
        assertEquals(ContextTrack.GENERAL, stint0.selectedContextTrack)
        assertEquals(ContextTrack.ENGINEERING, stint1.selectedContextTrack)
        assertEquals(ContextTrack.SOCIAL, stint2.selectedContextTrack)
        assertEquals(ContextTrack.COACHING, stint3.selectedContextTrack)
        assertTrue(stint1.precisionTelemetry.reorderedSectorsReason.contains("Auto-Rotation"))

        // Manual pin holds selected track across stint offsets
        controller.updateContextTrack(ContextTrack.SOCIAL)
        val pinned0 = snapshotAt(0)
        val pinned1 = snapshotAt(1)
        assertFalse(pinned0.isAutoRotateTrack)
        assertEquals(ContextTrack.SOCIAL, pinned0.selectedContextTrack)
        assertEquals(ContextTrack.SOCIAL, pinned1.selectedContextTrack)

        // Setting null restores autonomous rotation
        controller.updateContextTrack(null)
        val restored3 = snapshotAt(3)
        assertTrue(restored3.isAutoRotateTrack)
        assertEquals(ContextTrack.COACHING, restored3.selectedContextTrack)
    }

    @Test
    fun `resource feed parser accepts only https links on curated hosts`() {
        val feed = ResourceFeed(
            id = "test",
            name = "Test publisher",
            feedUrl = "https://news.example.de/feed",
            allowedHosts = setOf("news.example.de"),
            format = GermanResourceFormat.ARTICLE,
            relatedSkills = setOf(C1SkillDomain.READING),
            accessNoteDe = "Testzugang"
        )
        val xml = """
            <rss xmlns:content="http://purl.org/rss/1.0/modules/content/"><channel>
                <item><title>Argumentation im Alltag</title><link>https://news.example.de/argument</link>
                    <description>Ein kurzer Artikel zu Argumentationsmustern.</description>
                    <content:encoded><![CDATA[<article><p>Der vollständige Feedtext enthält zusätzliche Belege.</p></article>]]></content:encoded>
                </item>
                <item><title>Untrusted</title><link>https://evil.example/redirect</link></item>
                <item><title>Insecure</title><link>http://news.example.de/plain</link></item>
            </channel></rss>
        """.trimIndent()

        val resources = GermanLearningResourceDiscovery.parseFeed(xml, feed)

        assertEquals(1, resources.size)
        assertEquals("Argumentation im Alltag", resources.single().title)
        assertEquals("https://news.example.de/argument", resources.single().url)
        assertEquals(C1SkillDomain.READING, resources.single().relatedSkills.single())
        assertTrue(requireNotNull(resources.single().sourceTextContextDe).contains("zusätzliche Belege"))
    }

    @Test
    fun `adaptive remediation advances to delayed transfer only after three scored probes`() = runTest {
        controller.ensureInitialized()
        val base = LearningObservationEntity(
            observationId = "weak-writing",
            sessionId = "session",
            taskType = "WRITING",
            itemVersion = "prompt-v1",
            pillarId = null,
            scorePercent = 58,
            dimensionsJson = "{}",
            rawEvidenceJson = "{}",
            evaluatorVersion = "test",
            confidence = 0.8f,
            isValid = true,
            validityReason = null,
            promptId = null,
            recordingUri = null,
            createdAt = 10L,
            skillId = C1SkillDomain.WRITING.id
        )
        val plan = requireNotNull(
            AdaptiveRemediationPlanner.createPlan(
                AdaptiveRemediationPlanner.summarize(
                    listOf(
                        base,
                        base.copy(
                            observationId = "weak-writing-2",
                            itemVersion = "prompt-v2",
                            createdAt = base.createdAt + 1
                        )
                    )
                )
            )
        )
        val task = controller.createAdaptiveLearningTask(plan, null)
        val template = curriculum.getAllQuizItems().first()

        repeat(3) { index ->
            val item = template.copy(
                id = "adaptive-${index + 1}",
                isAiGenerated = true,
                remediationTaskId = task.taskId,
                remediationStage = task.stage,
                remediationCycle = task.cycleNumber,
                assessedSkillId = task.skillId
            )
            controller.recordQuizAnswer(
                item = item,
                selectedIndex = item.correctIndex,
                isCorrect = true,
                responseTimeMs = 1_500L,
                isLastInBurst = index == 2
            )
        }

        val advanced = requireNotNull(db.diagnosticDao().getAdaptiveLearningTask(task.taskId))
        assertEquals("DELAYED_TRANSFER", advanced.stage)
        assertEquals("DELAYED_TRANSFER", advanced.interventionType)
        assertEquals(1, advanced.cycleNumber)
        assertTrue(advanced.dueAt > System.currentTimeMillis())
        assertEquals(
            3,
            db.diagnosticDao().getAdaptiveTaskEvidence(task.taskId, "REMEDIATE", 0).size
        )

        val dueTransferTask = advanced.copy(dueAt = System.currentTimeMillis())
        db.diagnosticDao().upsertAdaptiveLearningTask(dueTransferTask)
        controller.recordQuizAnswer(
            item = template.copy(
                id = "adaptive-delayed-transfer",
                remediationTaskId = dueTransferTask.taskId,
                remediationStage = dueTransferTask.stage,
                remediationCycle = dueTransferTask.cycleNumber,
                assessedSkillId = dueTransferTask.skillId
            ),
            selectedIndex = template.correctIndex,
            isCorrect = true,
            responseTimeMs = 2_500L
        )
        val transferObservation = db.diagnosticDao()
            .getValidObservationsForTask("DELAYED_TRANSFER")
            .single()
        assertEquals(C1SkillDomain.TRANSFER.id, transferObservation.skillId)
        assertEquals(100, transferObservation.scorePercent)
    }

    @Test
    fun `failed adaptive cycles change intervention after the allowed retry`() = runTest {
        controller.ensureInitialized()
        val weakEvidence = LearningObservationEntity(
            observationId = "weak-writing-retry",
            sessionId = "session",
            taskType = "WRITING",
            itemVersion = "prompt-v1",
            pillarId = null,
            scorePercent = 58,
            dimensionsJson = "{}",
            rawEvidenceJson = "{}",
            evaluatorVersion = "test",
            confidence = 0.8f,
            isValid = true,
            validityReason = null,
            promptId = null,
            recordingUri = null,
            createdAt = 10L,
            skillId = C1SkillDomain.WRITING.id
        )
        val plan = requireNotNull(
            AdaptiveRemediationPlanner.createPlan(
                AdaptiveRemediationPlanner.summarize(
                    listOf(
                        weakEvidence,
                        weakEvidence.copy(
                            observationId = "weak-writing-retry-2",
                            itemVersion = "prompt-v2",
                            createdAt = weakEvidence.createdAt + 1
                        )
                    )
                )
            )
        )
        val task = controller.createAdaptiveLearningTask(plan, null)
        val template = curriculum.getAllQuizItems().first()

        repeat(2) { cycle ->
            repeat(3) { probe ->
                val item = template.copy(
                    id = "adaptive-fail-$cycle-$probe",
                    isAiGenerated = true,
                    remediationTaskId = task.taskId,
                    remediationStage = "REMEDIATE",
                    remediationCycle = cycle,
                    assessedSkillId = task.skillId
                )
                val wrongIndex = (item.correctIndex + 1) % item.options.size
                controller.recordQuizAnswer(
                    item = item,
                    selectedIndex = wrongIndex,
                    isCorrect = false,
                    responseTimeMs = 1_500L,
                    isLastInBurst = probe == 2
                )
            }
        }

        val retried = requireNotNull(db.diagnosticDao().getAdaptiveLearningTask(task.taskId))
        assertEquals("REMEDIATE", retried.stage)
        assertEquals(2, retried.cycleNumber)
        assertEquals("AUTHENTIC_CONTEXT", retried.interventionType)
        assertEquals(0, retried.attemptedCount)
        val outcomeDecision = db.diagnosticDao().getControllerDecisionRecords().last {
            it.decisionType == "ADAPTIVE_OUTCOME"
        }
        assertTrue(outcomeDecision.selectedAction.startsWith("REMEDIATE:AUTHENTIC_CONTEXT"))
        assertTrue(org.json.JSONArray(outcomeDecision.evidenceObservationIdsJson).length() >= 3)
    }
}
