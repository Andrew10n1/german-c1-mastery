package com.example.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.ui.Modifier
import androidx.compose.ui.test.onAllNodesWithTag
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.performClick
import com.example.domain.engine.CoachDebrief
import com.example.domain.engine.CoachFeedback
import com.example.domain.engine.CoachPlanItem
import com.example.domain.engine.CoachPlanKind
import com.example.domain.model.C1SkillDomain
import com.example.ui.AdaptiveProductionEvalUiState
import com.example.ui.SituationEvalUiState
import com.example.ui.SpontaneousEvalUiState
import com.example.ui.theme.GermanC1Theme
import com.example.ui.theme.LocalVibePalette
import org.junit.Test
import org.junit.runner.RunWith
import com.example.SonareRobolectricTestRunner
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode

/**
 * Render proof for lane A (3 Dec 2026, Instinct): the combined end screen with full data and
 * the in-session header with the step rail. Screenshots land in build/screenshots.
 */
/** The full debrief fixture both viewport heights shoot (3 Dec 2026, Instinct). */
internal fun laneADebriefFixture() = CoachDebrief(
            sessionTitleDe = "Session vom Donnerstag",
            sessionId = "session-1",
            durationMinutes = 20,
            elapsedDurationMinutes = 17,
            plannedDurationMinutes = 20,
            feedback = CoachFeedback(
                strength = "Du liest Argumentationstexte jetzt deutlich schneller.",
                weakness = "Konjunktiv II im Hören",
                pattern = "Nominalisierungen klingen noch schriftlich",
                correction = "Statt „weil die Daten schwanken“ besser: „infolge schwankender Messdaten“.",
                retention = "„Rückgrat“ und „Einschränkung“ morgen wiederholen",
                action = "Hör zuerst zwei kurze Dialoge im Konjunktiv II, dann schreib drei Sätze dazu."
            ),
            plan = listOf(
                CoachPlanItem(CoachPlanKind.MORE_SPEAKING, "Mehr Sprechen", "Dialoge zuerst"),
                CoachPlanItem(CoachPlanKind.SHORTER_SESSION, "Kürzere Sessions", "12 Minuten Ziel")
            ),
            assessedSkills = listOf(C1SkillDomain.READING, C1SkillDomain.GRAMMAR, C1SkillDomain.LISTENING),
            skillScores = mapOf(C1SkillDomain.READING to 86, C1SkillDomain.GRAMMAR to 71, C1SkillDomain.LISTENING to 58),
            nextSessionSummaryDe = "Fokus Hören und Konjunktiv II"
        )

@RunWith(SonareRobolectricTestRunner::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(sdk = [35], qualifiers = "w390dp-h844dp-xxhdpi")
class LaneAShotTest : RealContentBase() {

    @Test
    fun combinedEndScreenWithData() {
        val debrief = laneADebriefFixture()
        compose.setContent {
            GermanC1Theme {
                Box(Modifier.fillMaxSize().background(LocalVibePalette.current.canvasBg)) {
                    CoachDebriefScreen(
                        debrief = debrief,
                        onAccept = {}, onAdjust = {}, onDisagree = {}, onClose = {},
                        stepsDone = 4
                    )
                }
            }
        }
        settle()
        shot("lane_a_debrief_full")
    }

    @Test
    fun sessionHeaderStepRail() = runTestBlock {
        val state = realState(returning = false)
        compose.setContent {
            GermanC1Theme {
                SessionPlayerScreen(
                    controlState = state,
                    initialBeatIndex = 0,
                    restoredCompletedBeatIds = emptySet(),
                    spontaneousEvalState = SpontaneousEvalUiState.Idle,
                    situationEvalState = SituationEvalUiState.Idle,
                    adaptiveProductionEvalState = AdaptiveProductionEvalUiState.Idle,
                    onBeatCompleted = { _, _ -> },
                    onEvaluateSpontaneous = { _, _ -> },
                    onResetSpontaneousEval = {},
                    onRateSrsCard = { _, _ -> },
                    onRecordRepoStep = { _, _ -> },
                    onRecordMediaMission = { _, _ -> },
                    onSubmitQuizProbe = { _, _, _, _ -> null },
                    onEvaluateSituationReply = { _, _, _, _, _ -> },
                    onEvaluateAdaptiveProduction = { _, _, _ -> },
                    onResetAdaptiveProductionEval = {},
                    onResetSituationEval = {},
                    onConcludeStint = { _, _, _ -> },
                    onAdvanceStintCycle = {},
                    onOpenEngineSettings = {},
                    onExitToHome = {}
                )
            }
        }
        settle()
        if (compose.onAllNodesWithTag("session_cover_begin").fetchSemanticsNodes().isNotEmpty()) {
            compose.onNodeWithTag("session_cover_begin").performClick()
            settle()
        }
        shot("lane_a_session_header_rail")
    }
}

/**
 * Tall viewport (3 Dec 2026, Instinct): the whole debrief without scrolling -
 * performScrollTo hangs under the frozen shot clock, so the lower sections
 * (readings as cards, plan, response, docked Weiter) are proven in one tall frame.
 */
@RunWith(SonareRobolectricTestRunner::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(sdk = [35], qualifiers = "w390dp-h2600dp-xxhdpi")
class LaneADebriefTallShotTest : RealContentBase() {

    @Test
    fun combinedEndScreenTall() {
        val debrief = laneADebriefFixture()
        compose.setContent {
            GermanC1Theme {
                Box(Modifier.fillMaxSize().background(LocalVibePalette.current.canvasBg)) {
                    CoachDebriefScreen(
                        debrief = debrief,
                        onAccept = {}, onAdjust = {}, onDisagree = {}, onClose = {},
                        stepsDone = 4
                    )
                }
            }
        }
        settle()
        shot("lane_a_debrief_tall")
    }
}
