package com.example.ui.screens

import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import com.example.ui.SpontaneousEvalUiState
import com.example.ui.SituationEvalUiState
import com.example.ui.AdaptiveProductionEvalUiState
import com.example.ui.theme.GermanC1Theme
import org.junit.Test
import org.junit.runner.RunWith
import com.example.SonareRobolectricTestRunner
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode

/**
 * Regression for the part7 session-header index fix (26 Nov 2026, Instinct):
 * "TEIL k / n" must follow the active beat's real queue index, not the old
 * minutesToday proxy. Renders the real SessionPlayerScreen at the first,
 * middle and last queue positions of a fresh-profile state.
 */
@RunWith(SonareRobolectricTestRunner::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(sdk = [35], qualifiers = "w390dp-h844dp-xxhdpi")
class SessionPlayerIndexLabelTest : RealContentBase() {

    private fun checkLabelAt(indexParam: Int) = runTestBlock {
        val state = realState(returning = false)
        val total = state.dailySessionQueue.size
        org.junit.Assert.assertTrue("queue must have >= 3 beats for first/middle/last", total >= 3)
        val index = if (indexParam == -1) total / 2 else if (indexParam == -2) total - 1 else indexParam
        // Position the session via the real resume path: SessionController marks the
        // first `index` beats completed, so the active beat is queue[index].
        // (initialBeatIndex is currently accepted but unused by SessionController.)
        val restored = state.dailySessionQueue.take(index).map { it.id }.toSet()
        compose.setContent {
            GermanC1Theme {
                SessionPlayerScreen(
                    controlState = state,
                    initialBeatIndex = 0,
                    restoredCompletedBeatIds = restored,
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
        repeat(3) { settle() }
        // (3 Dec 2026, Instinct, lane I) A fresh start opens on the editorial
        // SessionCover (29 Nov 2026, innovation run) with the header hidden;
        // the 26 Nov regression predates it. Dismiss via "Beginnen" like a
        // real first beat, then the header shows. Resume positions skip the
        // cover already.
        if (compose.onAllNodes(androidx.compose.ui.test.hasTestTag("session_cover")).fetchSemanticsNodes().isNotEmpty()) {
            compose.onNodeWithTag("session_cover_begin").performClick()
            repeat(3) { settle() }
        }
        compose.onNodeWithText("SCHRITT ${index + 1} VON $total", substring = true).assertExists()
    }

    @Test fun firstBeatShowsFirstStep() = checkLabelAt(0)

    @Test fun middleBeatShowsMiddleStep() = checkLabelAt(-1)

    @Test fun lastBeatShowsLastStep() = checkLabelAt(-2)
}

