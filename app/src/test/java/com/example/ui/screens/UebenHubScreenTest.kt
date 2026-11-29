package com.example.ui.screens

import androidx.activity.ComponentActivity
import androidx.compose.ui.test.assertDoesNotExist
import androidx.compose.ui.test.assertExists
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.junit4.createAndroidComposeRule
import androidx.compose.ui.test.junit4.ComposeContentTestRule
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollTo
import com.example.domain.model.C1Pillar
import com.example.domain.model.C1QuizItem
import com.example.domain.model.ErrorArchetype
import com.example.domain.model.SlideCheckpoint
import com.example.domain.model.VisualDiagramType
import com.example.domain.model.VisualLessonModule
import com.example.domain.model.VisualSlide
import com.example.ui.theme.GermanC1Theme
import org.junit.Assert.assertEquals
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [35])
class UebenHubScreenTest {
    @get:Rule
    val composeRule = createAndroidComposeRule<ComponentActivity>()

    @Test
    fun everyPracticeCardCallsItsDestinationAndBackHandler() {
        val destinations = mutableListOf<String>()
        setHub(
            onSpontaneousSpeaking = { destinations += "speaking" },
            onListening = { destinations += "listening" },
            onReading = { destinations += "reading" },
            onDialogue = { destinations += "dialogue" },
            onWriting = { destinations += "writing" },
            onGrammar = { destinations += "grammar" },
            onBack = { destinations += "back" }
        )

        listOf(
            "uben_spontaneous_speaking" to "speaking",
            "uben_listening" to "listening",
            "uben_reading" to "reading",
            "uben_dialogue" to "dialogue",
            "uben_writing" to "writing",
            "uben_grammar" to "grammar"
        ).forEach { (tag, destination) ->
            composeRule.onNodeWithTag(tag).performScrollTo().performClick()
            assertEquals(destination, destinations.last())
        }

        composeRule.onNodeWithText("Zurück zu Heute").performScrollTo().performClick()
        assertEquals("back", destinations.last())
    }

    @Test
    fun moduleCheckListIsHiddenWithoutModules() {
        setHub()

        composeRule.onNodeWithTag("uben_module_check_list").assertDoesNotExist()
    }

    @Test
    fun moduleCheckListShowsAtMostFourModules() {
        val modules = (1..5).map { module("module_$it", "Modul $it") }
        setHub(modules = modules)

        (1..4).forEach { index ->
            composeRule.onNodeWithTag("uben_module_module_$index").assertExists()
        }
        composeRule.onNodeWithTag("uben_module_module_5").assertDoesNotExist()
    }

    @Test
    fun moduleWithoutTasksShowsHonestEmptyStateAndCanBeClosed() {
        setHub(modules = listOf(module("empty_module", "Leeres Modul")))

        composeRule.onNodeWithTag("uben_module_empty_module")
            .performScrollTo()
            .performClick()
        composeRule.onNodeWithText("Für dieses Modul liegen noch keine Prüfaufgaben vor.")
            .assertIsDisplayed()

        composeRule.onNodeWithText("Check beenden").performScrollTo().performClick()
        composeRule.onNodeWithTag("module_check_card").assertDoesNotExist()
    }

    @Test
    fun moduleCheckRoutesCheckpointAndQuizAnswersAndFinishes() {
        val checkpoint = SlideCheckpoint(
            prompt = "Was zeigt das Beispiel?",
            options = listOf("Distanz schafft neue Perspektiven.", "Die Zeitform bleibt gleich."),
            correctIndex = 0,
            feedback = "Der Konjunktiv kann Distanz ausdrücken."
        )
        val quiz = quizItem()
        val checkpointAnswers = mutableListOf<Triple<C1Pillar, Int, Boolean>>()
        val quizAnswers = mutableListOf<Pair<String, Int>>()
        setHub(
            modules = listOf(module("module_check", "Konjunktiv", checkpoint)),
            quizPool = listOf(quiz),
            onQuizAnswer = { item, answerIndex -> quizAnswers += item.id to answerIndex },
            onCheckpointAnswer = { pillar, slideIndex, correct ->
                checkpointAnswers += Triple(pillar, slideIndex, correct)
            }
        )

        composeRule.onNodeWithTag("uben_module_module_check")
            .performScrollTo()
            .performClick()
        composeRule.onNodeWithTag("module_check_card").assertIsDisplayed()
        composeRule.onNodeWithText("AUFGABE 1/2").assertIsDisplayed()
        composeRule.onNodeWithText(checkpoint.prompt).performScrollTo().assertIsDisplayed()
        composeRule.onNodeWithText(checkpoint.options[0]).performScrollTo().performClick()
        assertEquals(listOf(Triple(C1Pillar.KONJUNKTIV, 0, true)), checkpointAnswers)

        composeRule.onNodeWithText("Nächste Aufgabe").performScrollTo().performClick()
        composeRule.onNodeWithText("AUFGABE 2/2").assertIsDisplayed()
        composeRule.onNodeWithText(quiz.promptDe).performScrollTo().assertIsDisplayed()
        composeRule.onNodeWithText(quiz.options[1]).performScrollTo().performClick()
        assertEquals(listOf(quiz.id to 1), quizAnswers)

        composeRule.onNodeWithText("Auswerten").performScrollTo().performClick()
        composeRule.onNodeWithText("100% der Aufgaben beim ersten Versuch richtig.")
            .assertIsDisplayed()
        composeRule.onNodeWithText("Fertig").performScrollTo().performClick()
        composeRule.onNodeWithTag("module_check_card").assertDoesNotExist()
    }

    private fun setHub(
        onSpontaneousSpeaking: () -> Unit = {},
        onListening: () -> Unit = {},
        onReading: () -> Unit = {},
        onWriting: () -> Unit = {},
        onGrammar: () -> Unit = {},
        onDialogue: () -> Unit = {},
        onStartDrill: () -> Unit = {},
        onBack: () -> Unit = {},
        modules: List<VisualLessonModule> = emptyList(),
        quizPool: List<C1QuizItem> = emptyList(),
        onQuizAnswer: (C1QuizItem, Int) -> Unit = { _, _ -> },
        onCheckpointAnswer: (C1Pillar, Int, Boolean) -> Unit = { _, _, _ -> }
    ) {
        composeRule.setContent {
            GermanC1Theme {
                UebenHubScreen(
                    onSpontaneousSpeaking = onSpontaneousSpeaking,
                    onListening = onListening,
                    onReading = onReading,
                    onWriting = onWriting,
                    onGrammar = onGrammar,
                    onDialogue = onDialogue,
                    onStartDrill = onStartDrill,
                    onBack = onBack,
                    modules = modules,
                    quizPool = quizPool,
                    onQuizAnswer = onQuizAnswer,
                    onCheckpointAnswer = onCheckpointAnswer
                )
            }
        }
        composeRule.waitForIdle()
    }

    private fun module(
        id: String,
        title: String,
        checkpoint: SlideCheckpoint? = null
    ) = VisualLessonModule(
        id = id,
        pillar = C1Pillar.KONJUNKTIV,
        title = title,
        germanSubtitle = "",
        estimatedMinutes = 5,
        keyVisualDiagram = VisualDiagramType.KONJUNKTIV_SPECTRUM,
        slides = checkpoint?.let {
            listOf(
                VisualSlide(
                    id = "${id}_slide",
                    pillar = C1Pillar.KONJUNKTIV,
                    slideIndex = 0,
                    totalSlides = 1,
                    headline = "",
                    subheadline = "",
                    diagramType = VisualDiagramType.KONJUNKTIV_SPECTRUM,
                    formulaBefore = "",
                    formulaAfter = "",
                    highlightRule = "",
                    keyInsight = "",
                    microExampleDe = "",
                    microExampleGloss = "",
                    commonTrap = "",
                    checkpoint = it
                )
            )
        }.orEmpty()
    )

    private fun quizItem() = C1QuizItem(
        id = "quiz_module_check",
        pillar = C1Pillar.KONJUNKTIV,
        difficulty = 2,
        archetype = ErrorArchetype.CASE_GOVERNMENT,
        promptDe = "Welche Aussage passt?",
        contextSnippet = "Beispielkontext",
        options = listOf("Die Zeitform wird geändert.", "Der Konjunktiv schafft Distanz."),
        correctIndex = 1,
        visualDiagram = VisualDiagramType.KONJUNKTIV_SPECTRUM,
        explanationDe = "Der Konjunktiv kann Distanz ausdrücken.",
        explanationEn = "The subjunctive can express distance.",
        trapNote = "Nicht mit der Zeitform verwechseln."
    )
}

