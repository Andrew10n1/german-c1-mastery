package com.example.ui.screens

import androidx.compose.ui.test.assertExists
import androidx.compose.ui.test.onNodeWithText
import com.example.ui.SpontaneousEvalUiState
import com.example.ui.SituationEvalUiState
import com.example.ui.AdaptiveProductionEvalUiState
import com.example.ui.theme.GermanC1Theme
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode

/**
 * Regression for the part7 session-header index fix (26 Nov 2026, Instinct):
 * "TEIL k / n" must follow the active beat's real queue index, not the old
 * minutesToday proxy. Renders the real SessionPlayerScreen at the first,
 * middle and last queue positions of a fresh-profile state.
 */
@RunWith(RobolectricTestRunner::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(sdk = [35], qualifiers = "w390dp-h844dp-xxhdpi")
class SessionPlayerIndexLabelTest : RealContentBase() {

    private fun checkLabelAt(index: Int) = runTestBlock {
        val state = realState(returning = false)
        val total = state.dailySessionQueue.size
        org.junit.Assert.assertTrue("queue must have >= 3 beats for first/middle/last", total >= 3)
        compose.setContent {
            GermanC1Theme {
                SessionPlayerScreen(
                    controlState = state,
                    initialBeatIndex = index,
                    spontaneousEvalState = SpontaneousEvalUiState.Idle,
                    situationEvalState = SituationEvalUiState.Idle,
                    adaptiveProductionEvalState = AdaptiveProductionEvalUiState.Idle,
                    onBeatCompleted = { _, _ -> },
                    onEvaluateSpontaneous = { _, _ -> },
                    onResetSpontaneousEval = {},
                    onRateSrsCard = { _, _ -> },
                    onRecordRepoStep = { _, _ -> },
                    onRecordMediaMission = { _, _ -> },
                    onSubmitQuizProbe = { _, _, _, _ -> },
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
        repeat(3) { settle() }
        compose.onNodeWithText("TEIL ${index + 1} / $total", substring = true).assertExists()
    }

    @Test fun firstBeatShowsFirstStep() = checkLabelAt(0)

    @Test fun middleBeatShowsMiddleStep() = runTestBlock {
        val state = realState(returning = false)
        val mid = state.dailySessionQueue.size / 2
        checkLabelAt(mid, state)
    }

    @Test fun lastBeatShowsLastStep() = runTestBlock {
        val state = realState(returning = false)
        checkLabelAt(state.dailySessionQueue.size - 1, state)
    }

    private fun checkLabelAt(index: Int, state: com.example.domain.engine.MasterControlState) {
        val total = state.dailySessionQueue.size
        compose.setContent {
            GermanC1Theme {
                SessionPlayerScreen(
                    controlState = state,
                    initialBeatIndex = index,
                    spontaneousEvalState = SpontaneousEvalUiState.Idle,
                    situationEvalState = SituationEvalUiState.Idle,
                    adaptiveProductionEvalState = AdaptiveProductionEvalUiState.Idle,
                    onBeatCompleted = { _, _ -> },
                    onEvaluateSpontaneous = { _, _ -> },
                    onResetSpontaneousEval = {},
                    onRateSrsCard = { _, _ -> },
                    onRecordRepoStep = { _, _ -> },
                    onRecordMediaMission = { _, _ -> },
                    onSubmitQuizProbe = { _, _, _, _ -> },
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
        repeat(3) { settle() }
        compose.onNodeWithText("TEIL ${index + 1} / $total", substring = true).assertExists()
    }
}
