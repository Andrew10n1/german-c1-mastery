package com.example.ui.screens

import androidx.compose.ui.test.assertTextContains
import androidx.compose.ui.test.hasSetTextAction
import androidx.activity.ComponentActivity
import androidx.compose.ui.test.junit4.createAndroidComposeRule
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollTo
import androidx.compose.ui.test.performTextInput
import com.example.ui.theme.GermanC1Theme
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [35])
class DiktatScreenTest {

    @get:Rule
    val compose = createAndroidComposeRule<ComponentActivity>()

    private fun setDiktatContent(reference: String) {
        compose.setContent {
            GermanC1Theme {
                DiktatScreen(reference = reference, onBack = {})
            }
        }
    }

    private fun typeAnswer(answer: String) {
        // Scroll first: the input sits below the tall serif header on small
        // displays, and touch injection needs the node in the viewport.
        compose.onNodeWithTag("diktat-input").performScrollTo()
        // Type into the actual editable node wherever it sits in the tree.
        compose.onNode(hasSetTextAction()).performTextInput(answer)
        // If typing did not land, fail HERE with a clear signal instead of
        // later at the result assertions.
        compose.onNode(hasSetTextAction()).assertTextContains(answer)
    }

    @Test
    fun perfectAnswerShowsPerfectAndNoSolution() {
        setDiktatContent("Der Zug fährt ab.")
        typeAnswer("der zug fährt ab")
        compose.onNodeWithTag("diktat-check").performScrollTo().performClick()
        compose.onNodeWithText("Perfekt.").performScrollTo().assertExists()
        compose.onNodeWithTag("diktat-solution").assertDoesNotExist()
    }

    @Test
    fun wrongAnswerShowsPercentageAndSolution() {
        setDiktatContent("Die Miete steigt.")
        typeAnswer("Die Miete sinkt")
        compose.onNodeWithTag("diktat-check").performScrollTo().performClick()
        compose.onNodeWithText("66 % richtig").performScrollTo().assertExists()
        compose.onNodeWithText("Lösung: Die Miete steigt.").assertExists()
    }

    @Test
    fun retryClearsTheResult() {
        setDiktatContent("Der Zug fährt ab.")
        typeAnswer("falsch")
        compose.onNodeWithTag("diktat-check").performScrollTo().performClick()
        compose.onNodeWithTag("diktat-retry").performScrollTo().performClick()
        compose.onNodeWithTag("diktat-solution").assertDoesNotExist()
    }
}
