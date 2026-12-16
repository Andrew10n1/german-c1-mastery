package com.example.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.performScrollTo
import androidx.compose.ui.test.performTextReplacement
import com.example.SonareRobolectricTestRunner
import com.example.domain.engine.DailyBeatType
import com.example.domain.engine.DailySessionBeat
import com.example.domain.model.C1Pillar
import com.example.domain.model.ContextTrack
import com.example.domain.model.MediationScenarioItem
import com.example.domain.model.WritingPromptSpec
import com.example.ui.AdaptiveProductionEvalUiState
import com.example.ui.SituationEvalUiState
import com.example.data.curriculum.*
import com.example.domain.model.WritingDiagnosticResult
import com.example.domain.model.PersonalizedExercise
import com.example.domain.model.AudioDeliverySpec
import com.example.domain.model.UnderstandableBaseline
import com.example.domain.model.VisualSceneType
import com.example.ui.WritingEvalUiState
import com.example.ui.WritingSubmissionRequest
import com.example.ui.theme.GermanC1Theme
import com.example.ui.theme.LocalVibePalette
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode

/** Render proof for the redesigned practice rooms: writing room and mediation (Situation) room. */
@RunWith(SonareRobolectricTestRunner::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(sdk = [35], qualifiers = "w390dp-h844dp-xxhdpi")
class PracticeRoomsShotTest : BeatShotTestBase() {

    private val writing = WritingPromptSpec(
        id = "w1", goethePart = "T1", topic = "Gleitzeitregelung und Mitarbeiterzufriedenheit",
        promptDe = "Verfassen Sie eine Stellungnahme zur geplanten Einführung flexibler Arbeitszeiten.",
        requiredRegister = "formell", minWords = 150, targetCollocations = emptyList(), trapCollocations = emptyList(),
        modelResponse = "", rubricVersion = "v1", contextTrack = ContextTrack.entries.first(), difficulty = "C1"
    )
    private val med = MediationScenarioItem(
        id = "m1", title = "Betriebsvereinbarung für Kollegen zusammenfassen", mediationType = "summary",
        sourceMaterial = "Die Geschäftsleitung plant, die Kernarbeitszeit ab Januar zu streichen.",
        recipientContext = "Eine neue Kollegin ohne Vorkenntnisse.", criticalPitfallsToAvoid = listOf("Details zu Löhnen"),
        targetReformulationModel = ""
    )

    private fun show(beat: DailySessionBeat, content: @androidx.compose.runtime.Composable () -> Unit) {
        compose.setContent {
            GermanC1Theme {
                Box(Modifier.fillMaxSize().background(LocalVibePalette.current.canvasBg).verticalScroll(rememberScrollState())) { content() }
            }
        }
    }

    private fun beat(type: DailyBeatType, w: WritingPromptSpec? = null, m: MediationScenarioItem? = null) = DailySessionBeat(
        id = "p1", sectorNumber = 1, beatType = type, title = "Raum", controllerReason = "", estimatedMinutes = 6,
        targetPillar = C1Pillar.RHETORIK, writingPrompt = w, mediationScenario = m
    )

    @Test fun writingRoomEmpty() {
        val b = beat(DailyBeatType.ADAPTIVE_PRODUCTION, w = writing)
        show(b) {
            renderVisualProductionBeat(b, AdaptiveProductionEvalUiState.Idle, Color(0xFFB9A5FF), { _, _, _ -> }, {}, {})
        }
        shot("rooms_writing_empty")
    }

    @Test fun situationRoomLoading() {
        val b = beat(DailyBeatType.SPONTANEOUS_SPEAKING, m = med)
        show(b) {
            renderVisualSituationBeat(b, SituationEvalUiState.Loading, Color(0xFFB9A5FF), { _, _, _, _, _ -> }, {}, {})
        }
        shot("rooms_situation_loading")
    }

    private val work = HoerbuchWork("w1", "Brennendes Geheimnis", "Stefan Zweig", 1911, "Erzählprosa", "https://librivox.org/x/", "https://www.gutenberg.org/ebooks/24173", "")
    private val clip = HoerbuchClip(
        "c1", "w1", "Der Partner", "Julia Niedermaier", 61.0, "clips/missing.mp3", 0.9, 30, 22.0, 0.4,
        listOf(
            HoerbuchSentence("Der erste Satz des Kapitels beginnt hier und ist lang genug.", 0, 4000, 0),
            HoerbuchSentence("Der zweite Satz folgt direkt danach, ebenfalls mit Länge.", 4200, 8000, 0),
            HoerbuchSentence("Und ein dritter Satz schließt den Ausschnitt langsam ab.", 8200, 12000, 0)
        )
    )
    private val lib = HoerbuchLibrary(listOf(work), listOf(clip), HoerbuchLabels("Freiwillige von LibriVox", "Projekt Gutenberg", "automatisch zugeordnet", ""))

    private fun screen(name: String, content: @androidx.compose.runtime.Composable () -> Unit) {
        compose.setContent { GermanC1Theme { Box(Modifier.fillMaxSize().background(LocalVibePalette.current.canvasBg)) { content() } } }
        shot(name)
    }

    @Test fun diktatRoom() = screen("rooms_diktat") { HoerbuchDiktatScreen(onBack = {}, library = lib) }
    @Test fun shadowingRoom() = screen("rooms_shadowing") { HoerbuchShadowingScreen(onBack = {}, library = lib) }
    @Test fun retellRoom() = screen("rooms_retell") { HoerbuchRetellScreen(onBack = {}, library = lib) }

    @Test fun writingFeedback() {
        val b = beat(DailyBeatType.ADAPTIVE_PRODUCTION, w = writing)
        val res = WritingDiagnosticResult("C1", 72, "", "Dein Text ist klar gegliedert. Achte auf Nominalstil und Satzverbindungen im zweiten Absatz.", emptyList(), emptyList(), mapOf("Kohäsion" to 60, "Wortschatz" to 75), 0.8f)
        val draft = "Flexible Arbeitszeiten können die Mitarbeitenden entlasten."
        val task = writing.topic + "\nAufgabe: " + writing.promptDe +
            "\nRegister: " + writing.requiredRegister + "\nMindestens " + writing.minWords + " Wörter."
        show(b) {
            renderVisualProductionBeat(b, AdaptiveProductionEvalUiState.Idle, Color(0xFFB9A5FF), { _, _, _ -> }, {}, {},
                writingEvalState = WritingEvalUiState.Success(WritingSubmissionRequest(writing.id, task, draft), res, 1))
        }
        compose.onNodeWithTag("writing-draft-editor").performScrollTo().performTextReplacement(draft)
        shot("rooms_writing_feedback")
    }

    @Test fun spontaneousSpeakingRoom() {
        val ex = PersonalizedExercise(
            id = "e1", scenarioFamilyId = "f", title = "Statusupdate", skill = "SPEAKING", subskill = "", context = "Büro",
            subRegister = "formell", difficulty = "C1", visualSceneType = VisualSceneType.values().first(),
            learningObjective = "Ein kurzes Statusupdate im Team geben", germanInput = "", audioRequirements = AudioDeliverySpec("", 1, "", "", ""),
            speakers = emptyList(), transcriptTurns = emptyList(), transcript = "", connectedSpeechReductions = emptyList(),
            vocabulary = emptyList(), usefulExpressions = emptyList(), grammarPatterns = listOf("Nominalstil", "Konjunktiv II"),
            comprehensionTasks = emptyList(), speakingTask = "Berichte in drei Sätzen, wie weit das Projekt ist und was noch fehlt.",
            interactionTask = "", expectedResponseCharacteristics = emptyList(), understandableBaseline = UnderstandableBaseline("", ""),
            acceptableAlternatives = emptyList(), errorClassifications = emptyList(), correctionGuidance = "", transferTask = "",
            delayedRetrievalTarget = "", reviewSchedule = ""
        )
        val b = DailySessionBeat(id = "s1", sectorNumber = 1, beatType = DailyBeatType.SPONTANEOUS_SPEAKING, title = "Raum",
            controllerReason = "", estimatedMinutes = 6, targetPillar = C1Pillar.RHETORIK, personalizedExercise = ex)
        show(b) { renderVisualProductionBeat(b, AdaptiveProductionEvalUiState.Idle, Color(0xFFB9A5FF), { _, _, _ -> }, {}, {}) }
        shot("rooms_spontaneous")
    }
}
