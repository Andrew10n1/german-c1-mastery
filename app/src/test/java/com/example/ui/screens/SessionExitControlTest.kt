package com.example.ui.screens

import androidx.activity.ComponentActivity
import androidx.compose.ui.test.hasContentDescription
import androidx.compose.ui.test.hasText
import androidx.compose.ui.test.junit4.createAndroidComposeRule
import androidx.compose.ui.test.onAllNodesWithText
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onAllNodesWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.room.Room
import com.example.data.curriculum.C1CurriculumRepository
import com.example.data.local.AppDatabase
import com.example.domain.engine.DiagnosticController
import com.example.domain.engine.MasterControlState
import com.example.ui.AdaptiveProductionEvalUiState
import com.example.ui.SituationEvalUiState
import com.example.ui.SpontaneousEvalUiState
import com.example.ui.theme.GermanC1Theme
import com.example.ai.GeminiC1Service
import kotlinx.coroutines.runBlocking
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import com.example.SonareRobolectricTestRunner
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode

/**
 * The session is immersive, so the only way out used to be the system back gesture.
 * These tests pin the visible exit control in the session chrome: named for screen
 * readers, a 44 dp target (WCAG 2.2 AA 2.5.8), and a confirmation step before an
 * active stint is left: the first tap asks, Weitermachen stays, Verlassen exits
 * exactly once. The narrow case guards the header restructure — eyebrow, exit,
 * phase title and phase counter must all still render at 320 dp.
 *
 * Deliberately standalone (not RealContentBase): that base gates every subclass
 * behind the BEAT_SCREENSHOTS env var, which would skip these behaviour tests in CI.
 */
abstract class SessionChromeBase {
    @get:Rule
    val compose = createAndroidComposeRule<ComponentActivity>()

    private val exitLabel = "Sitzung verlassen"

    private fun realState(): MasterControlState = runBlocking {
        val context = compose.activity.applicationContext
        val db = Room.inMemoryDatabaseBuilder(context, AppDatabase::class.java)
            .allowMainThreadQueries().build()
        val controller = DiagnosticController(db.diagnosticDao(), C1CurriculumRepository(context), geminiService = GeminiC1Service())
        val state = controller.buildMasterControlState(
            pillars = db.diagnosticDao().getAllPillarMasteryOnce(),
            errorPatterns = db.diagnosticDao().getErrorPatternsOnce(),
            srsStates = db.diagnosticDao().getAllSrsStatesOnce(),
            recentLogs = db.diagnosticDao().getRecentLogsOnce(),
            configEntity = db.diagnosticDao().getControllerConfigOnce(),
            mistakes = db.diagnosticDao().getMistakeLedgerOnce(),
            unitProgress = db.diagnosticDao().getRepoUnitProgressOnce(),
            learningObservations = db.diagnosticDao().getRecentLearningObservations(100),
            savedWords = db.savedVocabularyDao().getAllOnce()
        )
        db.close()
        state
    }

    private fun renderSession(onExit: () -> Unit) {
        val state = realState()
        compose.mainClock.autoAdvance = false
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
                    onExitToHome = onExit
                )
            }
        }
        settle()
        // The session opens on a cover (SessionCover); the chrome under test exists after "Beginnen".
        if (compose.onAllNodesWithTag("session_cover_begin").fetchSemanticsNodes().isNotEmpty()) {
            compose.onNodeWithTag("session_cover_begin").performClick()
            settle()
        }
    }

    private fun settle() {
        repeat(3) {
            compose.mainClock.advanceTimeBy(500)
            compose.waitForIdle()
        }
    }

    @Test
    fun exitControlIsNamedAndMeetsFortyFourDp() {
        renderSession {}

        val node = compose.onNode(hasContentDescription(exitLabel)).fetchSemanticsNode()
        val density = compose.density.density
        val bounds = node.touchBoundsInRoot
        assertTrue(
            "exit target ${bounds.width / density} x ${bounds.height / density} dp is under 44 dp",
            bounds.width >= 44f * density - 0.5f && bounds.height >= 44f * density - 0.5f
        )
    }

    @Test
    fun tappingExitOpensConfirmationWithoutExiting() {
        var exits = 0
        renderSession { exits += 1 }

        compose.onNode(hasContentDescription(exitLabel)).performClick()
        settle()

        compose.onNodeWithTag("session_exit_dialog").assertExists()
        assertEquals("exit must not fire before confirmation", 0, exits)
        compose.onNodeWithTag("session_header").assertExists()
    }

    @Test
    fun cancellingExitConfirmationKeepsTheSessionActive() {
        var exits = 0
        renderSession { exits += 1 }

        compose.onNode(hasContentDescription(exitLabel)).performClick()
        settle()
        compose.onNodeWithTag("session_exit_stay").performClick()
        settle()

        compose.onNodeWithTag("session_exit_dialog").assertDoesNotExist()
        assertEquals("cancelled exit must not fire the callback", 0, exits)
        compose.onNodeWithTag("session_header").assertExists()
        compose.onNode(hasContentDescription(exitLabel)).assertExists()
    }

    @Test
    fun confirmingExitLeavesTheSessionExactlyOnce() {
        var exits = 0
        renderSession { exits += 1 }

        compose.onNode(hasContentDescription(exitLabel)).performClick()
        settle()
        compose.onNodeWithTag("session_exit_leave").performClick()
        settle()

        assertEquals("exit callback must fire exactly once", 1, exits)
    }

    @Test
    fun headerKeepsMetaLineRibbonAndExit() {
        renderSession {}

        compose.onNodeWithTag("session_header").assertExists()
        compose.onNode(hasContentDescription(exitLabel)).assertExists()
        val meta = compose.onAllNodes(hasText("SCHRITT", substring = true)).fetchSemanticsNodes()
        assertTrue("session meta line (SCHRITT n VON m) missing", meta.isNotEmpty())
        compose.onNodeWithTag("session_phase_indicator").assertExists()
    }
}

@RunWith(SonareRobolectricTestRunner::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(sdk = [35], qualifiers = "w390dp-h844dp-xxhdpi")
class SessionExitControlTest : SessionChromeBase()

@RunWith(SonareRobolectricTestRunner::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(sdk = [35], qualifiers = "w320dp-h640dp-xxhdpi")
class SessionExitControlNarrowTest : SessionChromeBase()

@RunWith(SonareRobolectricTestRunner::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(sdk = [35], qualifiers = "w1024dp-h720dp-xhdpi")
class SessionExitControlWideTest : SessionChromeBase()

@RunWith(SonareRobolectricTestRunner::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(sdk = [35], qualifiers = "w1280dp-h800dp-xhdpi")
class SessionExitControlDesktopTest : SessionChromeBase()

