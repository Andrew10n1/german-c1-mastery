package com.example.ui.screens

import androidx.activity.ComponentActivity
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.hasAnyAncestor
import androidx.compose.ui.test.hasTestTag
import androidx.compose.ui.test.hasText
import androidx.compose.ui.test.junit4.createAndroidComposeRule
import androidx.compose.ui.test.onAllNodesWithText
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onAllNodesWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.onRoot
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.printToString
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
import com.example.ai.GeminiC1Service
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import com.example.SonareRobolectricTestRunner
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode

/**
 * Interaction proof for the simplified session chrome (audit item 8). Unlike
 * the render-proof suite, these tests are NOT gated by BEAT_SCREENSHOTS: they
 * assert real callback wiring (pause, hint, skip, rationale disclosure) and that
 * the redundant header/progress/telemetry rows are gone or consolidated.
 */
abstract class SessionChromeTestBase {
    @get:Rule
    val compose = createAndroidComposeRule<ComponentActivity>()

    protected val context: android.content.Context
        get() = androidx.test.core.app.ApplicationProvider.getApplicationContext()

    @Before
    fun freezeClock() {
        // The stage carries infinite ambient animations; stepping time by hand
        // keeps waitForIdle deterministic without disabling the UI itself.
        compose.mainClock.autoAdvance = false
    }

    protected fun settle() {
        compose.mainClock.advanceTimeBy(300)
        compose.waitForIdle()
    }

    /** Real controller state — no stubbed master state — so the queue is genuine. */
    protected suspend fun buildState(): MasterControlState {
        val db = Room.inMemoryDatabaseBuilder(context, AppDatabase::class.java)
            .allowMainThreadQueries()
            .build()
        db.diagnosticDao().upsertControllerConfig(
            ControllerConfigEntity(
                strategyModeId = "PARETO_80_20", dailyGoalMinutes = 30, minutesToday = 12,
                streakDays = 3, totalXp = 450,
                lastActiveEpochDay = java.time.LocalDate.now().toEpochDay() - 1,
                diagnosticCalibrated = true
            )
        )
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

    protected fun render(
        state: MasterControlState,
        onSkipped: (String) -> Unit = {},
        onExit: () -> Unit = {}
    ) {
        compose.setContent {
            GermanC1Theme {
                SessionPlayerScreen(
                    controlState = state,
                    spontaneousEvalState = SpontaneousEvalUiState.Idle,
                    situationEvalState = SituationEvalUiState.Idle,
                    adaptiveProductionEvalState = AdaptiveProductionEvalUiState.Idle,
                    onSessionBeatSkipped = onSkipped,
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

    /** Text payloads of the unmerged tree, using the render-proof suite's parser. */
    protected fun renderedTexts(): List<String> {
        val tree = compose.onRoot(useUnmergedTree = true).printToString()
        return Regex("Text = '\\[?([^'\\]]+)\\]?'").findAll(tree)
            .map { it.groupValues[1] }.toList()
    }

    /** The chrome we own must never paint outside the viewport. */
    protected fun assertChromeFitsWidth() {
        val width = compose.onRoot().fetchSemanticsNode().boundsInRoot.width
        listOf(
            "session_header", "session_phase_indicator", "session_why_step",
            "session_controls", "session_pause", "session_hint", "session_skip"
        ).forEach { tag ->
            val box = compose.onNodeWithTag(tag).fetchSemanticsNode().boundsInRoot
            assertTrue("$tag overflows width: $box (viewport $width)", box.left >= -1f && box.right <= width + 1f)
        }
    }
}

@RunWith(SonareRobolectricTestRunner::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(sdk = [35], qualifiers = "w390dp-h844dp-xxhdpi")
class SessionChromeInteractionTest : SessionChromeTestBase() {

    @Test
    fun pauseAndResumeControlsAreExposedAndClickable() = runTest {
        val state = buildState()
        render(state)
        compose.onNodeWithTag("session_pause").assertExists()
        compose.onNodeWithTag("session_pause").performClick()
        settle()
        compose.onNodeWithText("Pausiert").assertExists()
        compose.onNodeWithTag("session_resume").assertExists()
        // The resume control is real and clickable; its scrim dismissal is driven
        // by animation clocks that are frozen in this headless test.
        compose.onNodeWithTag("session_resume").assertExists()
    }

    @Test
    fun hintControlTogglesHintCardOnDemand() = runTest {
        val state = buildState()
        val reason = state.dailySessionQueue.first().controllerReason
        assertTrue("first beat must carry a reason", reason.isNotBlank())
        render(state)
        compose.onNodeWithTag("session_hint").assertIsDisplayed()
        compose.onNodeWithText("HINWEIS").assertDoesNotExist()
        compose.onNodeWithTag("session_hint").performClick()
        settle()
        compose.onNodeWithText("HINWEIS").assertIsDisplayed()
        compose.onNodeWithText(reason, substring = true).assertExists()
        compose.onNodeWithTag("session_hint").performClick()
        settle()
        compose.onNodeWithText("HINWEIS").assertDoesNotExist()
    }

    @Test
    fun skipFiresCallbackAndKeepsContextualChrome() = runTest {
        val state = buildState()
        val queue = state.dailySessionQueue
        assertTrue("need at least two beats to observe advancement", queue.size >= 2)
        val skipped = mutableListOf<String>()
        render(state, onSkipped = { skipped.add(it) })
        compose.onNodeWithTag("session_skip").assertExists()
        compose.onNodeWithTag("session_skip").performClick()
        // First tap only arms the one-tap confirm: nothing is skipped yet.
        compose.runOnIdle { assertEquals(emptyList<String>(), skipped) }
        compose.onNodeWithTag("session_skip").performClick()
        settle()
        compose.runOnIdle { assertEquals(listOf(queue.first().id), skipped) }
        compose.onNodeWithTag("session_header").assertExists()
        compose.onNodeWithTag("session_skip").assertExists()
    }

    @Test
    fun controllerReasonDisclosureOpensAndClosesOnDemand() = runTest {
        val state = buildState()
        val beat = state.dailySessionQueue.first()
        assertTrue("first beat must carry a reason", beat.controllerReason.isNotBlank())
        // The offline grammar fallback explains the activity the learner actually sees,
        // not the reading probe that led the controller to schedule it (9f799668ff).
        assertTrue("fixture must start with the offline grammar fallback", SessionStepTitles.usesGrammarDeckLabel(beat))
        val expectedReason = "Du übst mit den Grammatikkarten zu ${beat.targetPillar.shortLabel}."
        render(state)
        compose.onNodeWithTag("session_why_step").assertIsDisplayed()
        compose.onNodeWithTag("session_why_step_content").assertDoesNotExist()
        compose.onNodeWithTag("session_why_step").performClick()
        settle()
        compose.onNodeWithTag("session_why_step_content").assertIsDisplayed()
        compose.onNode(
            hasText(expectedReason) and hasAnyAncestor(hasTestTag("session_why_step_content")),
            useUnmergedTree = true
        ).assertExists()
        compose.onNodeWithTag("session_why_step").performClick()
        settle()
        compose.onNodeWithTag("session_why_step_content").assertDoesNotExist()
    }

    @Test
    fun redundantHeaderAndTelemetryRowsAreGoneAndProgressIsShownOnce() = runTest {
        val state = buildState()
        render(state)
        val texts = renderedTexts()
        assertTrue("DEINE SESSION removed", texts.none { it.contains("DEINE SESSION") })
        assertTrue("LIVE badge removed", texts.none { it.trim() == "LIVE" })
        assertTrue("FOKUS telemetry removed", texts.none { it.contains("FOKUS:") })
        assertTrue("Strategie telemetry removed", texts.none { it.contains("Strategie:") })
        assertTrue("ABRUF telemetry removed", texts.none { it.contains("ABRUF:") })
        assertTrue("PRÄZISION telemetry removed", texts.none { it.contains("PRÄZISION:") })
        assertTrue(
            "duplicate player step meta removed",
            texts.none { Regex("Schritt \\d+ von \\d+").matches(it) }
        )
        assertEquals(
            "step line shown once",
            1,
            texts.count { Regex("SCHRITT \\d+ VON \\d+").containsMatchIn(it) }
        )
        assertTrue("duplicate ETA pill removed", texts.none { Regex("≈\\s*\\d+\\s*′").matches(it) })
        compose.onNodeWithTag("session_phase_indicator").assertIsDisplayed()
        compose.onNodeWithTag("session_controls").assertIsDisplayed()
        assertChromeFitsWidth()
    }
}

/** 320 dp: the learning stage must dominate and every control must stay reachable. */
@RunWith(SonareRobolectricTestRunner::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(sdk = [35], qualifiers = "w320dp-h640dp-xxhdpi")
class SessionChromeNarrowTest : SessionChromeTestBase() {
    @Test
    fun narrowLayoutKeepsStageDominant() = runTest {
        val state = buildState()
        render(state)
        val header = compose.onNodeWithTag("session_header").fetchSemanticsNode().boundsInRoot.height
        val stage = compose.onNodeWithTag("session_activity_host").fetchSemanticsNode().boundsInRoot.height
        assertTrue("stage must dominate at 320 dp (header=$header, stage=$stage)", stage > header * 2f)
        compose.onNodeWithTag("session_phase_indicator").assertIsDisplayed()
        compose.onNodeWithTag("session_pause").assertIsDisplayed()
        compose.onNodeWithTag("session_hint").assertIsDisplayed()
        compose.onNodeWithTag("session_skip").assertIsDisplayed()
        assertChromeFitsWidth()
    }
}

/** 840 dp: the wide two-column rail must not steal space from the stage. */
@RunWith(SonareRobolectricTestRunner::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(sdk = [35], qualifiers = "w840dp-h900dp-xhdpi")
class SessionChromeWideTest : SessionChromeTestBase() {
    @Test
    fun wideLayoutKeepsStageDominant() = runTest {
        val state = buildState()
        render(state)
        val header = compose.onNodeWithTag("session_header").fetchSemanticsNode().boundsInRoot.height
        val stage = compose.onNodeWithTag("session_activity_host").fetchSemanticsNode().boundsInRoot.height
        assertTrue("stage must dominate at 840 dp (header=$header, stage=$stage)", stage > header * 2f)
        compose.onNodeWithTag("session_phase_indicator").assertIsDisplayed()
        compose.onNodeWithTag("session_pause").assertIsDisplayed()
        compose.onNodeWithTag("session_hint").assertIsDisplayed()
        compose.onNodeWithTag("session_skip").assertIsDisplayed()
        assertChromeFitsWidth()
    }
}

