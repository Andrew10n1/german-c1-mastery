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
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.junit4.createAndroidComposeRule
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.semantics.SemanticsActions
import androidx.compose.ui.test.performSemanticsAction
import androidx.test.core.app.ApplicationProvider
import com.example.data.curriculum.C1CurriculumRepository
import com.example.domain.model.GrammarRole
import com.example.domain.model.VisualDiagramType
import com.example.ui.theme.GermanC1Theme
import com.example.ui.theme.LocalVibePalette
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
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
@Config(sdk = [35])
class ReusableLessonRolesTest {
    @get:Rule
    val compose = createAndroidComposeRule<ComponentActivity>()

    private fun funinoDeck() =
        C1CurriculumRepository(ApplicationProvider.getApplicationContext())
            .getRepoUnitById("s4-argument")!!
            .visualDeck!!

    @androidx.compose.ui.test.ExperimentalTestApi
    @org.junit.Before
    fun freezeClock() {
        // 2 Dec 2026 (Instinct): reduced-motion removed app-wide; every
        // DsScreen's AmbientVibeBackdrop now always pumps its drift, so the
        // clock is frozen and advanced by hand or the test never idles.
        compose.mainClock.autoAdvance = false
    }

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
        repeat(deck.steps.size) {
            compose.onNodeWithTag("visual_next_idea").performSemanticsAction(SemanticsActions.OnClick)
            compose.mainClock.advanceTimeBy(300)
            compose.waitForIdle()
        }
        compose.onNodeWithTag("visual_comparison_0").performSemanticsAction(SemanticsActions.OnClick)
        compose.mainClock.advanceTimeBy(300)
        compose.waitForIdle()
        compose.onNodeWithTag("visual_to_recall").performSemanticsAction(SemanticsActions.OnClick)
        compose.mainClock.advanceTimeBy(300)
        compose.waitForIdle()

        // Second production call site for SentenceBuilder
        compose.onNodeWithTag("visual_toggle_inline_puzzle").performSemanticsAction(SemanticsActions.OnClick)
        compose.waitForIdle()
        compose.onNodeWithText("SATZKLAMMER SNAP-PUZZLE").assertExists()

        // Second production call path for SentenceTransformation inside LessonSummaryVisual
        compose.onNodeWithTag("summary_toggle_surgery").performSemanticsAction(SemanticsActions.OnClick)
        compose.waitForIdle()
        compose.onNodeWithText(deck.surgery.diagnosis, substring = true).assertExists()
    }
}

