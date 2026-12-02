package com.example.ui.screens

import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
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
    val compose = createComposeRule()

    @Test
    fun perfectAnswerShowsPerfectAndNoSolution() {
        compose.setContent {
            GermanC1Theme {
                DiktatScreen(reference = "Der Zug fährt ab.", onBack = {})
            }
        }
        compose.onNodeWithTag("diktat-input").performTextInput("der zug fährt ab")
        compose.onNodeWithTag("diktat-check").performClick()
        compose.onNodeWithText("Perfekt.").assertExists()
        compose.onNodeWithTag("diktat-solution").assertDoesNotExist()
    }

    @Test
    fun wrongAnswerShowsPercentageAndSolution() {
        compose.setContent {
            GermanC1Theme {
                DiktatScreen(reference = "Die Miete steigt.", onBack = {})
            }
        }
        compose.onNodeWithTag("diktat-input").performTextInput("Die Miete sinkt")
        compose.onNodeWithTag("diktat-check").performClick()
        compose.onNodeWithText("66 % richtig").assertExists()
        compose.onNodeWithText("Lösung: Die Miete steigt.").assertExists()
    }

    @Test
    fun retryClearsTheResult() {
        compose.setContent {
            GermanC1Theme {
                DiktatScreen(reference = "Der Zug fährt ab.", onBack = {})
            }
        }
        compose.onNodeWithTag("diktat-input").performTextInput("falsch")
        compose.onNodeWithTag("diktat-check").performClick()
        compose.onNodeWithTag("diktat-retry").performClick()
        compose.onNodeWithTag("diktat-solution").assertDoesNotExist()
    }
}
