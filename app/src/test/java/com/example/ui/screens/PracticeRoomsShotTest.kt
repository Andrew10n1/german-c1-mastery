package com.example.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import com.example.SonareRobolectricTestRunner
import com.example.domain.engine.DailyBeatType
import com.example.domain.engine.DailySessionBeat
import com.example.domain.model.C1Pillar
import com.example.domain.model.ContextTrack
import com.example.domain.model.MediationScenarioItem
import com.example.domain.model.WritingPromptSpec
import com.example.ui.AdaptiveProductionEvalUiState
import com.example.ui.SituationEvalUiState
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
}
