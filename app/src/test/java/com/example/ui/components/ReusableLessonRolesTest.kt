package com.example.ui.components

import androidx.activity.ComponentActivity
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Text
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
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
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performSemanticsAction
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
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import androidx.compose.runtime.getValue
import androidx.compose.runtime.setValue

/**
 * Verifies the 7 named reusable lesson component roles (checklist item #10):
 * ConceptVisual, SentenceBuilder, SentenceTransformation, GrammarHighlight (+ GrammarRoleLegend),
 * InteractiveExercise, ReadingContext, and LessonSummaryVisual.
 */
@RunWith(RobolectricTestRunner::class)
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
     */
    private fun clickWhenReady(tag: String) {
        advanceUntil(tag) { compose.onAllNodesWithTag(tag).fetchSemanticsNodes().isNotEmpty() }
        compose.onNodeWithTag(tag).performClick()
        repeat(3) {
            compose.mainClock.advanceTimeByFrame()
            compose.waitForIdle()
        }
        compose.mainClock.advanceTimeBy(300)
        compose.waitForIdle()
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
    @Test
    fun allSevenNamedLessonRolesRenderAndRespond() {
        val deck = funinoDeck()
        var selectedOption: Int? by mutableStateOf(null)
        var tappedWord: String? = null
        var solvedCount = 0

        // ConceptVisual's NominalTransformDiagram runs an infinite 1300 ms pulse
        // (VisualInfographics.kt) whenever reduced motion is off, which it is in
        // Robolectric tests (LocalReducedMotion defaults to false) - so provide
        // reduced motion and let the clock AUTO-ADVANCE. The old frozen-clock
        // pattern deadlocked every performScrollTo below (scroll animations are
        // clock-driven and never finish on a frozen clock): waitForIdle spun and
        // ShadowTrace spans OOM'd the fork after 32 min of GC thrash (2 Dec CI).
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
        compose.onNodeWithTag("role_exercise_opt_0").performSemanticsAction(SemanticsActions.OnClick)
        compose.mainClock.advanceTimeBy(300)
        compose.waitForIdle()
        assertEquals(0, selectedOption)
        compose.onNodeWithText("Richtig · Konzessives Satzgefüge setzt obwohl + Verbendstellung.").assertExists()
        assertTrue(tappedWord == null)
    }

    @Test
    fun unitVisualAndSummaryTogglesRenderSentenceBuilderAndSentenceTransformation() {
        val deck = funinoDeck()
        // Same reduced-motion + auto-advancing clock as above.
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
        // Navigate Stage 0 (3 steps) -> Stage 1 -> Stage 2 inside UnitVisualLearningExperience
        // Each click must be followed by a real frame: with the clock frozen the
        // step index only changes on recomposition, and a second click issued
        // before that re-runs the handler with the stale index.
        // Click while the "next idea" control is still on screen and the
        // comparison has not appeared yet: a click issued while the deck is
        // still settling is swallowed, so a fixed click count can land a stage
        // short (this only showed up in the full suite).
        val hasNext = { compose.onAllNodesWithTag("visual_next_idea").fetchSemanticsNodes().isNotEmpty() }
        val hasComparison = { compose.onAllNodesWithTag("visual_comparison_0").fetchSemanticsNodes().isNotEmpty() }
        var clicks = 0
        while (!hasComparison() && hasNext() && clicks < deck.steps.size + 3) {
            compose.onNodeWithTag("visual_next_idea").performClick()
            clicks++
            repeat(30) {
                if (hasComparison()) return@repeat
                compose.mainClock.advanceTimeByFrame()
                compose.waitForIdle()
            }
            compose.mainClock.advanceTimeBy(300)
            compose.waitForIdle()
        }
        advanceUntil("visual_comparison_0", hasComparison)
        // Each stage change needs the previous click to land and frames to be
        // delivered before the next control exists, so wait for it, click, pump.
        // "Zur Abruf" stays disabled until a comparison is chosen, and a tap
        // that lands while the stage is still settling is dropped, so retry the
        // choice until the button is actually enabled.
        val recallEnabled = {
            compose.onAllNodesWithTag("visual_to_recall").fetchSemanticsNodes().any {
                it.config.getOrNull(SemanticsProperties.Disabled) == null
            }
        }
        var choiceAttempts = 0
        while (!recallEnabled() && choiceAttempts < 5) {
            clickWhenReady("visual_comparison_0")
            choiceAttempts++
        }
        advanceUntil(
            "enabled visual_to_recall (attempts=$choiceAttempts, options=" +
                compose.onAllNodesWithTag("visual_comparison_0").fetchSemanticsNodes().size + ")",
            recallEnabled
        )
        clickWhenReady("visual_to_recall")

        // Second production call site for SentenceBuilder
        clickWhenReady("visual_toggle_inline_puzzle")
        advanceUntil("SATZKLAMMER SNAP-PUZZLE") {
            compose.onAllNodesWithText("SATZKLAMMER SNAP-PUZZLE").fetchSemanticsNodes().isNotEmpty()
        }
        compose.onNodeWithText("SATZKLAMMER SNAP-PUZZLE").assertExists()

        // Second production call path for SentenceTransformation inside LessonSummaryVisual
        clickWhenReady("summary_toggle_surgery")
        val diagnosisFragment = deck.surgery.diagnosis.split(" ").first()
        advanceUntil("surgery diagnosis ($diagnosisFragment)") {
            compose.onAllNodesWithText(diagnosisFragment, substring = true)
                .fetchSemanticsNodes().isNotEmpty()
        }
        compose.onNodeWithText(diagnosisFragment, substring = true).assertExists()
    }
}

