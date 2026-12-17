package com.example.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.ui.Modifier
import androidx.compose.ui.semantics.SemanticsActions
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performSemanticsAction
import androidx.room.Room
import com.example.data.curriculum.C1CurriculumRepository
import com.example.data.local.AppDatabase
import com.example.data.local.ControllerConfigEntity
import com.example.domain.engine.DiagnosticController
import com.example.domain.engine.MasterControlState
import com.example.ui.AdaptiveProductionEvalUiState
import com.example.ui.SituationEvalUiState
import com.example.ui.SpontaneousEvalUiState
import com.example.ui.theme.GermanC1Theme
import com.example.ui.theme.LocalVibePalette
import com.example.ai.GeminiC1Service
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import com.example.SonareRobolectricTestRunner
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode

/**
 * Redesign proof with REAL controller state (no stubs), 26 Nov 2026, Instinct.
 * Three classes, one per width, following the class-per-qualifier convention:
 * RealContentShotTest (390dp), RealContentNarrowShotTest (320dp), RealContentWideShotTest (840dp).
 *
 * CTA proof levels: (1) the start button invokes onStartSession with the selected minutes
 * (callback wiring); (2) SessionPlayerScreen renders real content for the same state
 * (the destination works). Real NavHost navigation between them is NOT covered here.
 */
abstract class RealContentBase : BeatShotTestBase() {
    protected suspend fun realState(returning: Boolean): MasterControlState {
        val db = Room.inMemoryDatabaseBuilder(context, AppDatabase::class.java)
            .allowMainThreadQueries().build()
        if (returning) {
            db.diagnosticDao().upsertControllerConfig(
                ControllerConfigEntity(
                    strategyModeId = "PARETO_80_20", dailyGoalMinutes = 30, minutesToday = 12,
                    streakDays = 3, totalXp = 450,
                    lastActiveEpochDay = java.time.LocalDate.now().toEpochDay() - 1,
                    diagnosticCalibrated = true
                )
            )
        }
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
        return state
    }

    protected fun showHome(state: MasterControlState, onStart: (Int?) -> Unit = {}) {
        compose.setContent {
            GermanC1Theme {
                Box(Modifier.fillMaxSize().background(LocalVibePalette.current.canvasBg)) {
                    CoachHomeScreen(controlState = state, learningObservations = emptyList(), onStartSession = onStart)
                }
            }
        }
        settle()
    }

    protected fun checkHome(tag: String, returning: Boolean) = runTestBlock {
        val state = realState(returning)
        assertTrue("queue must not be empty", state.dailySessionQueue.isNotEmpty())
        showHome(state)
        // 2 Dec 2026 (redesign, owner refs 1 Dec): home is the Heute cover;
        // the goal ring and journey path were deliberately removed from home
        // ("goal progress lives in Fortschritt"). The redesign's home surface:
        // cover CTA + duration choice.
        compose.onNodeWithTag("start_session_btn").assertIsDisplayed()
        // 7 Dec 2026 (UX slice B2): the chooser lives in a bottom sheet now; the cover carries its trigger chip.
        compose.onNodeWithTag("heute_duration_chip").assertExists()
        shot("redesign_home_real_$tag")
    }

    protected fun runTestBlock(block: suspend () -> Unit) = runTest { block() }

    /** Fresh profile: CTA is enabled, fires the callback with the selected minutes, and the session player renders content. */
    protected fun checkFreshStartPath(tag: String) = runTestBlock {
        val state = realState(returning = false)
        assertTrue(state.dailySessionQueue.isNotEmpty())
        val started = mutableListOf<Int?>()
        showHome(state) { started.add(it) }
        compose.onNodeWithTag("start_session_btn")
            .performSemanticsAction(SemanticsActions.OnClick)
        compose.runOnIdle { assertEquals(1, started.size) }
        compose.runOnIdle { assertTrue(started.first()?.let { it in listOf(15, 25, 35, 45, 60) } == true) }
    }
}

@RunWith(SonareRobolectricTestRunner::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(sdk = [35], qualifiers = "w390dp-h844dp-xxhdpi")
class RealContentShotTest : RealContentBase() {
    @Test fun homeFresh() = checkHome("fresh_390", returning = false)
    @Test fun homeReturning() = checkHome("returning_390", returning = true)
    @Test fun freshStartButtonFiresCallback() = checkFreshStartPath("fresh_390")

    @Test fun freshStartDestinationRendersRealSession() = runTestBlock {
        val state = realState(returning = false)
        compose.setContent {
            GermanC1Theme {
                SessionPlayerScreen(
                    controlState = state,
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
        compose.onNodeWithText("keine Aufgaben", substring = true).assertDoesNotExist()
        compose.onNodeWithText("Die Sitzung wird vorbereitet", substring = true).assertDoesNotExist()
        shot("redesign_session_player_fresh_390")
    }
}

@RunWith(SonareRobolectricTestRunner::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(sdk = [35], qualifiers = "w320dp-h640dp-xxhdpi")
class RealContentNarrowShotTest : RealContentBase() {
    @Test fun homeReturningNarrow() = checkHome("returning_narrow_320", returning = true)
    @Test fun homeFreshNarrow() = checkHome("fresh_narrow_320", returning = false)

    // Audit B2 (3 Dec 2026, Instinct, lane I): at 320dp the CTA label ellipsized
    // ("Jetzt eintauchen · 15 …"). The label must lay out without visual overflow.
    @Test fun homeFreshNarrowCtaLabelFits() = runTestBlock {
        val state = realState(returning = false)
        showHome(state)
        val layouts = mutableListOf<androidx.compose.ui.text.TextLayoutResult>()
        compose.onNodeWithText("Jetzt eintauchen", substring = true)
            .performSemanticsAction(SemanticsActions.GetTextLayoutResult) { action -> action(layouts) }
        assertTrue("CTA label must expose a text layout", layouts.isNotEmpty())
        layouts.forEach {
            System.err.println("CTA-DIAG lines=${it.lineCount} size=${it.size} overflow=${it.hasVisualOverflow} " +
                "multi=${it.multiParagraph.maxIntrinsicWidth} text=${it.layoutInput.text.text} " +
                "constraints=${it.layoutInput.constraints} maxLines=${it.layoutInput.maxLines} " +
                "lastLineBottom=${it.getLineBottom(it.lineCount - 1)} fontSize=${it.layoutInput.style.fontSize}")
        }
        assertTrue(
            "CTA label must not visually overflow at 320dp",
            layouts.none { it.lineCount > 1 || it.multiParagraph.maxIntrinsicWidth > it.layoutInput.constraints.maxWidth }
        )
    }
}

@RunWith(SonareRobolectricTestRunner::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(sdk = [35], qualifiers = "w840dp-h900dp-xhdpi")
class RealContentWideShotTest : RealContentBase() {
    @Test fun homeReturningWide() = checkHome("returning_wide_840", returning = true)
    @Test fun homeFreshWide() = checkHome("fresh_wide_840", returning = false)
}

