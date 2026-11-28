package com.example.domain.engine

import com.example.data.local.MistakeLedgerEntity
import com.example.domain.model.AuthenticListeningMission
import com.example.domain.model.C1Pillar
import com.example.domain.model.C1QuizItem
import com.example.domain.model.C1ReadingPassage
import com.example.domain.model.ClauseSnapPuzzle
import com.example.domain.model.CognitiveLoadLevel
import com.example.domain.model.ContextTrack
import com.example.domain.model.ControllerStrategyMode
import com.example.domain.model.EmbeddedMicroCheck
import com.example.domain.model.ErrorArchetype
import com.example.domain.model.MentalDiagramArchetype
import com.example.domain.model.PrioritizedRepoUnit
import com.example.domain.model.ReadingComprehensionTask
import com.example.domain.model.RepoCurriculumUnit
import com.example.domain.model.RepoUnitContent
import com.example.domain.model.SentenceSurgeryItem
import com.example.domain.model.UnitVisualDeck
import com.example.domain.model.UnitVisualMotionSpec
import com.example.domain.model.UnitVisualMotionStyle
import com.example.domain.model.VisualDiagramType
import com.example.domain.model.VisualStepCard
import com.example.domain.model.WritingPromptSpec
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

/**
 * Visual-beat selection tests (worker 3, master visual execution).
 *
 * Claim under test: the session generator does not merely label a beat
 * VISUAL_* in the player — it stamps an explicit [VisualSupportKind] onto
 * a beat exactly when the beat's payload carries the data that visual
 * needs, and stamps nothing when it does not.
 *
 * Fixtures mirror SourceConnectedSessionIntegrationTest (same trusted
 * audio host, same eligibility rules from AuthenticLessonEngine).
 * NOT run here: no JDK/SDK in this workspace. CI is the arbiter.
 */
class VisualBeatSelectionTest {

    private fun snapshot(pillar: C1Pillar, mastery: Float = 0.75f) = PillarDiagnosticSnapshot(
        pillar = pillar, mastery = mastery, confidenceSigma = 8f, roiScore = 50f,
        roiSharePercent = 16, targetDifficultyTier = 2, isParetoVital20 = false,
        urgencyScore = 30f, statusTag = PillarStatusTag.DEVELOPING,
        attemptsCount = 4, accuracyPercent = (mastery * 100).toInt(),
        visualSlidesCompleted = 0, unresolvedMistakesCount = 0,
        aiSlidesAddedCount = 0, calibrationSweep = null
    )

    private fun passage(id: String, title: String, source: String) = C1ReadingPassage(
        id = id, domain = source, textType = "Kommentar", cefrLevel = "C1",
        wordCount = 420, source = source, title = title,
        text = "Ausführlicher Text zu $title mit genügend Inhalt für eine C1-Lektüre und Verstehen.",
        comprehensionTasks = listOf(
            ReadingComprehensionTask("MC", "Was ist die Hauptaussage?", listOf("A", "B", "C", "D"), 0, "Erklärung")
        )
    )

    private fun quiz(id: String, pillar: C1Pillar, difficulty: Int = 2) = C1QuizItem(
        id = id, pillar = pillar, difficulty = difficulty, promptDe = "Frage $id",
        contextSnippet = "Kontext", options = listOf("a", "b", "c", "d"), correctIndex = 0,
        explanationDe = "Erklärung", explanationEn = "Explanation", trapNote = "Falle",
        archetype = ErrorArchetype.MOOD_MODALITY, visualDiagram = VisualDiagramType.KONJUNKTIV_SPECTRUM
    )

    private fun listening(id: String, title: String) = AuthenticListeningMission(
        id = id, title = title, sourceName = "DLF", sourceType = "Radio",
        authenticityVerified = true, podcastFeedId = "feed_klima",
        externalUrl = "https://example.org", audioUrl = "https://podcast-mp3.dradio.de/podcast.mp3",
        segmentStartSec = 0, segmentEndSec = 300, contextTrack = ContextTrack.GENERAL,
        mappedPillar = C1Pillar.RHETORIK, difficulty = "C1", goetheExamPartTag = "Hören",
        listeningMissionDe = "Mission", keyCollocationsToCatch = listOf("Energiewende", "Klimaschutz"),
        spokenFeaturesNoteDe = "Note", comprehensionProbes = listOf(quiz("q-probe", C1Pillar.RHETORIK)),
        speakingReactionPromptDe = "Sprechen", writingTransferPromptDe = "Schreiben",
        transcriptDe = "Klimaschutz und Energiewende prägen die Debatte. ".repeat(20),
        transcriptEn = "Real transcript", transcriptOrigin = "PUBLISHER", publishedAt = 0L
    )

    private fun writingPrompt() = WritingPromptSpec(
        id = "w_homeoffice", goethePart = "Schreiben Teil 1", topic = "Homeoffice",
        promptDe = "Schreiben Sie eine Stellungnahme zum Homeoffice.",
        requiredRegister = "formell", minWords = 150,
        targetCollocations = listOf("angesichts der Lage"),
        trapCollocations = emptyList(), modelResponse = "Mustertext",
        rubricVersion = "c1-assessment-rubric-v2",
        contextTrack = ContextTrack.GENERAL, difficulty = "C1"
    )

    private fun grammarRichUnit(): PrioritizedRepoUnit {
        val deck = UnitVisualDeck(
            unitId = "unit_grammatik", modelTitle = "Konjunktiv II — Spektrum",
            diagramType = MentalDiagramArchetype.SPECTRUM, visualHook = "Vom Wunsch zur Distanz.",
            steps = listOf(VisualStepCard("s1", "Erkennen", "Form erkennen.", listOf("würde"), 0)),
            contextTransforms = emptyMap(),
            microCheck = EmbeddedMicroCheck("Was drückt „würde“ aus?", listOf("Wunsch", "Fakt"), 0, "Wunsch / Irrealis."),
            clausePuzzle = ClauseSnapPuzzle("Baue den Satz.", listOf("Ich", "würde"), listOf("Ich", "würde"), "Verb an zweiter Stelle."),
            surgery = SentenceSurgeryItem("Vorher/Nachher", "Ich will das.", "Direkt.", "Ich würde das bevorzugen.", listOf("Konjunktiv II statt Indikativ.")),
            motionSpec = UnitVisualMotionSpec(UnitVisualMotionStyle.FLOW, 500, 1000, 500, 100, listOf(0), listOf(0))
        )
        val unit = RepoCurriculumUnit(
            id = "unit_grammatik", stage = 4, stageTitle = "Argumentieren", title = "Konjunktiv II im Diskurs",
            objectives = listOf("Konjunktiv II sicher steuern."),
            contexts = mapOf(ContextTrack.GENERAL to "Diskussion im Seminar."),
            prerequisites = emptyList(), mappedPillar = C1Pillar.KONJUNKTIV,
            content = RepoUnitContent(
                reading = "Lesetext.", listening = "Hörtext.",
                expressions = listOf("Ich würde …"), grammar = "Konjunktiv II.",
                question = "Frage?", options = listOf("a", "b"), correctOption = 0,
                explanation = "Erklärung.", controlledPrompt = "Formuliere höflich um.",
                controlledModel = "Ich würde …", speaking = "Diskutiere.",
                interaction = "Reagiere.", writing = "Schreibe eine Stellungnahme.",
                transfer = "Übertrage.", feedback = "Rückmeldung."
            ),
            visualDeck = deck, bookBridge = null, listeningEpisode = null, video = null, subjectTrack = null
        )
        return PrioritizedRepoUnit(
            unit = unit, masteryPercent = 40, roiScore = 80f, isParetoVital20 = true,
            targetDifficultyTier = 2, visualDone = false, puzzleDone = false,
            bookDone = false, situationDone = false, completedStepsCount = 0, statusBadge = "Vital"
        )
    }

    private fun plan(
        goalMinutes: Int = 35,
        reading: List<C1ReadingPassage> = listOf(passage("rp_tech", "KI in der Medizin", "Technologie")),
        missions: List<AuthenticListeningMission> = emptyList(),
        lessonBeats: List<DailySessionBeat> = emptyList(),
        repoUnits: List<PrioritizedRepoUnit> = emptyList(),
        writingPrompts: List<WritingPromptSpec> = emptyList(),
        quizPool: List<C1QuizItem> = listOf(quiz("q1", C1Pillar.KONJUNKTIV))
    ) = StintSequenceOptimizer.buildOptimalStint(
        dailyGoalMinutes = goalMinutes,
        calibrated = true,
        snapshots = C1Pillar.entries.map { snapshot(it) },
        unresolvedMistakes = emptyList<MistakeLedgerEntity>(),
        dominantError = null,
        cognitiveLoad = CognitiveLoadLevel.OPTIMAL,
        translationRiskDetected = false,
        strategyMode = ControllerStrategyMode.BALANCED_GROWTH,
        prioritizedPersonalized = emptyList(),
        prioritizedRepoUnits = repoUnits,
        orderedSrs = emptyList(),
        activeQuizPool = quizPool,
        footballList = emptyList(),
        mediationList = emptyList(),
        selectedTrack = ContextTrack.GENERAL,
        stintOffset = 0,
        declaredInterestTopics = emptySet(),
        authenticLessonBeats = lessonBeats,
        readingPassages = reading,
        authenticListeningMissions = missions,
        writingPrompts = writingPrompts,
        coachAdjustments = CoachAdjustments()
    )

    @Test
    fun `grammar-rich authentic lesson emits a listening-focus visual beat`() {
        val mission = listening("m_klima", "Klima und Energie")
        val lesson = AuthenticLessonEngine.assembleFromMission(mission, epochDay = 0, requestedMinutes = 35)
        val result = plan(missions = listOf(mission), lessonBeats = lesson.beats)
        val listenBeat = result.orderedBeats.firstOrNull { it.sessionPhase == SessionPhase.LISTEN }
        assertTrue("Lesson must reach the ordered queue as a connected journey", result.orderedBeats.isNotEmpty())
        assertEquals("The LISTEN beat must carry the lesson mission", "m_klima", listenBeat?.authenticListeningMission?.id)
        assertEquals(
            "The LISTEN beat must be stamped LISTENING_FOCUS — its mission carries transcript cues",
            VisualSupportKind.LISTENING_FOCUS, listenBeat?.visualSupport
        )
        assertTrue(
            "The lesson's PRODUCE beat must be stamped SPEAKING_SCAFFOLD",
            result.orderedBeats.any { it.sessionPhase == SessionPhase.PRODUCE && it.visualSupport == VisualSupportKind.SPEAKING_SCAFFOLD }
        )
        assertTrue(
            "The lesson's REFINE beat must be stamped ARGUMENT_MAP",
            result.orderedBeats.any { it.sessionPhase == SessionPhase.REFINE && it.visualSupport == VisualSupportKind.ARGUMENT_MAP }
        )
    }

    @Test
    fun `ordinary session with a grammar-rich repo unit emits a grammar-diagram visual beat`() {
        val result = plan(repoUnits = listOf(grammarRichUnit()))
        val unitBeat = result.availableBeats.firstOrNull { it.repoUnit?.unit?.id == "unit_grammatik" }
        assertEquals(
            "A repo-unit beat carrying a visual deck must be stamped GRAMMAR_DIAGRAM",
            VisualSupportKind.GRAMMAR_DIAGRAM, unitBeat?.visualSupport
        )
        assertTrue(
            "The generated session must contain at least one stamped visual beat",
            result.orderedBeats.any { it.visualSupport != null }
        )
    }

    @Test
    fun `writing prompt beat carries an argument map`() {
        val result = plan(writingPrompts = listOf(writingPrompt()))
        assertTrue(
            "A beat carrying a real writing prompt must be stamped ARGUMENT_MAP",
            result.availableBeats.any { it.writingPrompt?.id == "w_homeoffice" && it.visualSupport == VisualSupportKind.ARGUMENT_MAP }
        )
    }

    @Test
    fun `beats without visual data carry no visual support`() {
        val result = plan()
        val probeBeat = result.orderedBeats.firstOrNull { it.beatType == DailyBeatType.ADAPTIVE_PROBE_BURST }
        assertNull("A probe burst with no visual payload must not claim visual support", probeBeat?.visualSupport)
        assertTrue(
            "Without a visual deck no beat may claim GRAMMAR_DIAGRAM",
            result.orderedBeats.none { it.visualSupport == VisualSupportKind.GRAMMAR_DIAGRAM }
        )
    }

    @Test
    fun `a beat carrying a discussion topic is stamped discussion map, not speaking scaffold`() {
        val topic = DiscussionEngine.topics.first()
        val discussionBeat = DailySessionBeat(
            id = "beat_discussion", sectorNumber = 1,
            beatType = DailyBeatType.SPONTANEOUS_SPEAKING,
            title = "Diskussion", controllerReason = "Test",
            estimatedMinutes = 10, targetPillar = C1Pillar.RHETORIK,
            discussionTopic = topic
        )
        assertEquals(
            "A beat carrying a curated discussion topic must be stamped DISCUSSION_MAP",
            VisualSupportKind.DISCUSSION_MAP,
            StintSequenceOptimizer.visualSupportFor(discussionBeat)
        )
        assertNull(
            "The same beat without a topic must not claim DISCUSSION_MAP",
            StintSequenceOptimizer.visualSupportFor(discussionBeat.copy(discussionTopic = null))
        )
    }
}
