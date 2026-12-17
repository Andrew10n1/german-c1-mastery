package com.example.ui.screens

import com.example.ui.AdaptiveProductionEvalUiState
import com.example.ui.SituationEvalUiState
import com.example.ui.SpontaneousEvalUiState
import com.example.ui.theme.GermanC1Theme
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.performClick
import org.junit.Test
import org.junit.runner.RunWith
import com.example.SonareRobolectricTestRunner
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode

/**
 * Render proof for the session chrome restructure (27 Nov 2026): the exit control
 * moved onto the eyebrow row and the phase title got its own row.
 */
abstract class SessionChromeShotBase : RealContentBase() {
    protected fun capture(name: String, begin: Boolean = false) = runTestBlock {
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
        if (begin) {
            settle()
            compose.onNodeWithTag("session_cover_begin").performClick()
            settle()
        }
        shot(name)
    }
}

@RunWith(SonareRobolectricTestRunner::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(sdk = [35], qualifiers = "w390dp-h844dp-xxhdpi")
class SessionChromeShotTest : SessionChromeShotBase() {
    @Test
    fun sessionChromeWithExitControl() = capture("session_chrome_exit_390")

    @Test
    fun sessionInActivityHeader() = capture("session_in_activity_390", begin = true)
}

@RunWith(SonareRobolectricTestRunner::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(sdk = [35], qualifiers = "w1024dp-h720dp-xhdpi")
class SessionChromeWideShotTest : SessionChromeShotBase() {
    @Test
    fun sessionChromeWideWithExitControl() = capture("session_chrome_exit_1024")
}

@RunWith(SonareRobolectricTestRunner::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(sdk = [35], qualifiers = "w1280dp-h800dp-xhdpi")
class SessionChromeDesktopShotTest : SessionChromeShotBase() {
    @Test
    fun sessionChromeDesktopWithExitControl() = capture("session_chrome_exit_1280")
}
