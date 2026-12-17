package com.example.ui.components

import androidx.activity.ComponentActivity
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Text
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.snapshots.Snapshot
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.SemanticsProperties
import androidx.compose.ui.semantics.getOrNull
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.junit4.createAndroidComposeRule
import androidx.compose.ui.test.onAllNodesWithTag
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onRoot
import androidx.compose.ui.test.printToString
import androidx.compose.ui.test.onAllNodesWithText
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.semantics.SemanticsActions
import androidx.compose.ui.test.performSemanticsAction
import androidx.compose.ui.test.performScrollTo
import androidx.compose.ui.test.performClick
import androidx.compose.ui.unit.dp
import androidx.test.core.app.ApplicationProvider
import com.example.data.curriculum.C1CurriculumRepository
import com.example.domain.model.GrammarRole
import com.example.domain.model.VisualDiagramType
import com.example.ui.theme.GermanC1Theme
import com.example.ui.theme.LocalVibePalette
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import com.example.SonareRobolectricTestRunner
import org.robolectric.annotation.Config
import androidx.compose.runtime.getValue
import androidx.compose.runtime.setValue

/**
 * Verifies the 7 named reusable lesson component roles (checklist item #10):
 * ConceptVisual, SentenceBuilder, SentenceTransformation, GrammarHighlight (+ GrammarRoleLegend),
 * InteractiveExercise, ReadingContext, and LessonSummaryVisual.
 */
@RunWith(SonareRobolectricTestRunner::class)
// Tall window: the deck's controls sit below the fold of the default 470 px screen.
@Config(sdk = [35], qualifiers = "w390dp-h2200dp")
class ReusableLessonRolesTest {
    @get:Rule
    val compose = createAndroidComposeRule<ComponentActivity>()

    @Before
    fun freezeClock() {
        // ConceptVisual's NominalTransformDiagram pulses forever (reduced motion
        // was removed app-wide on 2 Dec), so an auto-advancing clock never idles.
        // Frames are pumped explicitly instead.
        compose.mainClock.autoAdvance = false
    }

    /**
     * The clock is frozen so ambient animations never idle; frames therefore have
     * to be delivered by hand. A fixed number of frames is load dependent (it
     * passes alone and fails inside the full suite), so pump until the node is
     * there, bounded.
     *
     * The press goes through the node's OnClick semantics action rather than an
     * injected tap: a tap is hit-tested against the last laid-out frame, so one
     * that lands while the deck is still settling - or on a control the tall test
     * window leaves past the fold - is dropped and the stage never advances.
     */
    private fun clickWhenReady(tag: String) {
        advanceUntil(tag) { compose.onAllNodesWithTag(tag).fetchSemanticsNodes().isNotEmpty() }
        click(tag)
        repeat(3) {
            compose.mainClock.advanceTimeByFrame()
            compose.waitForIdle()
        }
        compose.mainClock.advanceTimeBy(300)
        compose.waitForIdle()
    }

    /**
     * Invokes the control's own click action instead of injecting a pointer
     * event, so the press cannot miss: hit-testing happens against coordinates
     * from the previous frame, and a settling deck can move the control out from
     * under them.
     */
    private fun click(tag: String) {
        compose.onNodeWithTag(tag).performSemanticsAction(SemanticsActions.OnClick)
        // With mainClock frozen, nothing dispatches frames, so the recomposer's
        // snapshot observer is never notified: the write lands but the screen
        // never recomposes (seen as 60 clicks with a rendered counter still at 0
        // in the full suite). Flush the notification, then let frames run.
        Snapshot.sendApplyNotifications()
        compose.waitForIdle()
    }

    /**
     * Clicks [tag] until [ready] holds, pumping frames between attempts.
     *
     * A click issued straight after a stage change is dropped because the
     * composition is only settled once a frame has been delivered and its
     * semantics read. So: settle, click, pump, and stop as soon as the wanted
     * state is on screen. Bounded, so a regression still fails with the node
     * dump instead of looping.
     */
    private fun clickUntil(tag: String, what: String, ready: () -> Boolean, maxAttempts: Int = 60) {
        var attempts = 0
        while (!ready() && attempts < maxAttempts) {
            compose.mainClock.advanceTimeByFrame()
            compose.waitForIdle()
            if (compose.onAllNodesWithTag(tag).fetchSemanticsNodes().isNotEmpty()) click(tag)
            attempts++
            repeat(10) {
                compose.mainClock.advanceTimeByFrame()
                compose.waitForIdle()
            }
            compose.mainClock.advanceTimeBy(120)
            compose.waitForIdle()
        }
        if (ready()) return
        throw AssertionError(
            "$what never appeared after $attempts clicks on $tag\n" +
                compose.onRoot(useUnmergedTree = true).printToString(maxDepth = 20).take(4000)
        )
    }

    private fun advanceUntil(stage: String, exists: () -> Boolean) {
        repeat(240) {
            if (exists()) return
            compose.mainClock.advanceTimeByFrame()
            compose.waitForIdle()
        }
        throw AssertionError(
            "Node never appeared after 240 frames: $stage\n" +
                compose.onRoot(useUnmergedTree = true).printToString(maxDepth = 20).take(2000)
        )
    }

    private fun funinoDeck() =
        C1CurriculumRepository(ApplicationProvider.getApplicationContext())
            .getRepoUnitById("s4-argument")!!
            .visualDeck!!

    @androidx.compose.ui.test.ExperimentalTestApi
    @Test fun scopedRationaleIsHiddenBeforeSubmitThenBroughtIntoTheScrollViewport() {
        compose.setContent {
            GermanC1Theme {
                Column(Modifier.height(180.dp).verticalScroll(rememberScrollState())) {
                    var chosen by remember { mutableStateOf<Int?>(null) }
                    InteractiveExercise(prompt = "Welche Gesprächsreaktion passt hier?", options = listOf("A", "B", "C", "D"),
                        correctIndex = 0, selectedIndex = chosen, onSelect = { chosen = it },
                        optionTestTagPrefix = "fixture_answer_", explanation = "Der Einwand wird anerkannt, bevor die Person weiterspricht.",
                        revealExplanationOnAnswer = true)
                }
            }
        }
        compose.mainClock.advanceTimeBy(500)
        compose.onNodeWithTag("interactive_exercise_rationale").assertDoesNotExist()
        compose.onNodeWithTag("fixture_answer_0").performScrollTo().performClick()
        compose.mainClock.advanceTimeBy(1500)
        compose.waitForIdle()
        compose.onNodeWithTag("interactive_exercise_rationale").assertIsDisplayed()
        compose.onNodeWithText("Der Einwand wird anerkannt", substring = true).assertIsDisplayed()
    }

    @Test
    fun allSevenNamedLessonRolesRenderAndRespond() {
        val deck = funinoDeck()
        var selectedOption: Int? by mutableStateOf(null)
        var tappedWord: String? = null
        var solvedCount = 0

        // ConceptVisual's NominalTransformDiagram runs an infinite 1300 ms pulse
        // (VisualInfographics.kt), so an auto-advancing clock never idles and
        // waitForIdle would spin. Reduced motion was removed app-wide on 2 Dec, so
        // the ambient animation cannot be switched off from a test: the clock is
        // frozen instead (see freezeClock) and frames are pumped by hand. Scroll
        // animations are therefore never awaited here - nodes are driven by their
        // semantics actions.
        compose.setContent {
            GermanC1Theme {
                
            val accent = LocalVibePalette.current.primaryAccent
            Column(modifier = Modifier.verticalScroll(rememberScrollState())) {
                // 1. ConceptVisual (both diagram overloads)
                ConceptVisual(
                    diagramType = deck.diagramType,
                    modelTitle = deck.modelTitle,
                    visualHook = deck.visualHook,
                    nodes = deck.steps.first().nodes,
                    highlightIndex = 0,
                    motionSpec = deck.motionSpec,
                    accent = accent,
                    modifier = Modifier.testTag("role_concept_mental")
                )
                ConceptVisual(
                    diagramType = VisualDiagramType.NOMINAL_TRANSFORM_FLOW,
                    formulaBefore = "Man trainiert viel",
                    formulaAfter = "Intensives Training führt zu Erfolg",
                    highlightRule = "Nominalisierung",
                    modifier = Modifier.testTag("role_concept_infographic")
                )

                // 2. SentenceBuilder
                SentenceBuilder(
                    puzzle = deck.clausePuzzle,
                    onSolved = { solvedCount++ },
                    modifier = Modifier.testTag("role_sentence_builder")
                )

                // 3. SentenceTransformation
                SentenceTransformation(
                    surgery = deck.surgery,
                    modifier = Modifier.testTag("role_sentence_transformation")
                )

                // 4. GrammarHighlight + GrammarRoleLegend
                GrammarHighlight(
                    text = "Obwohl das Modell klein beginnt, wächst die Übersicht.",
                    highlightPhrase = "Obwohl",
                    modifier = Modifier.testTag("role_grammar_highlight")
                )
                GrammarRoleLegend(
                    roles = listOf(GrammarRole.KONNEKTOR, GrammarRole.PRAEDIKAT),
                    modifier = Modifier.testTag("role_grammar_legend")
                )

                // 5. InteractiveExercise
                var choice by remember { mutableStateOf<Int?>(null) }
                InteractiveExercise(
                    prompt = "Welche Struktur leitet eine Einräumung ein?",
                    options = listOf("Obwohl + Endstellung", "Deshalb + Hauptsatz"),
                    correctIndex = 0,
                    selectedIndex = choice,
                    explanation = "Konzessives Satzgefüge setzt obwohl + Verbendstellung.",
                    optionTestTagPrefix = "role_exercise_opt_",
                    onSelect = {
                        choice = it
                        selectedOption = it
                    },
                    modifier = Modifier.testTag("role_interactive_exercise")
                )

                // 6. ReadingContext
                ReadingContext(
                    kicker = "LESEKONTEXT",
                    title = "FUNino im Jugendbereich",
                    bodyParagraphs = listOf("Kleinfeldspiele erhöhen Ballkontakte."),
                    highlightedWords = listOf("Ballkontakte"),
                    onWordTapped = { word, _ -> tappedWord = word },
                    textTestTag = "role_reading_text",
                    modifier = Modifier.testTag("role_reading_context"),
                    footerExtra = { Text("Glossar-Anker") }
                )

                // 7. LessonSummaryVisual
                LessonSummaryVisual(
                    deck = deck,
                    accent = accent,
                    modifier = Modifier.testTag("role_lesson_summary"),
                    visualTestTag = "role_lesson_summary_visual"
                )
            }
            
            }
        }
        compose.mainClock.advanceTimeBy(1000)
        compose.waitForIdle()

        repeat(3) {
            compose.mainClock.advanceTimeBy(200)
            compose.waitForIdle()
        }
        compose.onNodeWithTag("role_concept_mental").assertIsDisplayed()
        compose.onNodeWithTag("role_concept_infographic").assertExists()
        compose.onNodeWithTag("role_sentence_builder").assertExists()
        compose.onNodeWithTag("role_sentence_transformation").assertExists()
        compose.onNodeWithTag("role_grammar_highlight").assertExists()
        compose.onNodeWithTag("role_grammar_legend").assertExists()
        compose.onNodeWithTag("role_interactive_exercise").assertExists()
        compose.onNodeWithTag("role_reading_context").assertExists()
        compose.onNodeWithTag("role_lesson_summary").assertExists()
        compose.onNodeWithTag("role_lesson_summary_visual").assertExists()
        compose.onNodeWithText("Glossar-Anker").assertExists()

        // Interact with InteractiveExercise
        click("role_exercise_opt_0")
        compose.mainClock.advanceTimeBy(300)
        compose.waitForIdle()
        assertEquals(0, selectedOption)
        compose.onNodeWithText("Richtig · Konzessives Satzgefüge setzt obwohl + Verbendstellung.").assertExists()
        assertTrue(tappedWord == null)
    }

    @Test
    fun unitVisualAndSummaryTogglesRenderSentenceBuilderAndSentenceTransformation() {
        val deck = funinoDeck()
        compose.setContent {
            GermanC1Theme {
                
            val accent = LocalVibePalette.current.primaryAccent
            Column(modifier = Modifier.verticalScroll(rememberScrollState())) {
                UnitVisualLearningExperience(
                    deck = deck,
                    activeContextTrack = com.example.domain.model.ContextTrack.COACHING,
                    accent = accent,
                    onSpeakLine = {},
                    onVisualStoryCompleted = {},
                    onRecallCompleted = {}
                )
                LessonSummaryVisual(
                    deck = deck,
                    accent = accent
                )
            }
            
            }
        }
        compose.mainClock.advanceTimeBy(1000)
        compose.waitForIdle()

        repeat(3) {
            compose.mainClock.advanceTimeBy(200)
            compose.waitForIdle()
        }
        // Navigate Stage 0 (one click per concept step) -> Stage 1 -> Stage 2
        // inside UnitVisualLearningExperience.
        //
        // Every step is a click-then-recompose: with the clock frozen the new
        // stage only exists after frames are pumped, and a click issued before
        // that lands on the stale composition. Under full-suite load a click is
        // also dropped outright, so a fixed click budget lands a stage short.
        // Converge instead: click while the control is there, pump frames, and
        // stop as soon as the wanted state is on screen (bounded, so a real
        // regression still fails with the node dump).
        val hasComparison = { compose.onAllNodesWithTag("visual_comparison_0").fetchSemanticsNodes().isNotEmpty() }
        val recallEnabled = {
            compose.onAllNodesWithTag("visual_to_recall").fetchSemanticsNodes().any {
                it.config.getOrNull(SemanticsProperties.Disabled) == null
            }
        }
        val hasPuzzle = { compose.onAllNodesWithText("SATZKLAMMER SNAP-PUZZLE").fetchSemanticsNodes().isNotEmpty() }
        val diagnosisFragment = deck.surgery.diagnosis.split(" ").first()
        val hasDiagnosis = {
            compose.onAllNodesWithText(diagnosisFragment, substring = true).fetchSemanticsNodes().isNotEmpty()
        }

        clickUntil("visual_next_idea", "comparison stage", hasComparison)
        // "Zum Abruf" stays disabled until a comparison is chosen.
        clickUntil("visual_comparison_0", "enabled visual_to_recall", recallEnabled)
        clickWhenReady("visual_to_recall")

        // Second production call site for SentenceBuilder
        clickUntil("visual_toggle_inline_puzzle", "SATZKLAMMER SNAP-PUZZLE", hasPuzzle)
        compose.onNodeWithText("SATZKLAMMER SNAP-PUZZLE").assertExists()

        // Second production call path for SentenceTransformation inside LessonSummaryVisual
        clickUntil("summary_toggle_surgery", "surgery diagnosis ($diagnosisFragment)", hasDiagnosis)
        compose.onNodeWithText(diagnosisFragment, substring = true).assertExists()
    }
}

