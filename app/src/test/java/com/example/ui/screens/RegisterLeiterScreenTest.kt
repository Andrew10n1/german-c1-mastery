package com.example.ui.screens

import androidx.compose.ui.test.assertCountEquals
import androidx.activity.ComponentActivity
import androidx.compose.ui.test.junit4.createAndroidComposeRule
import androidx.compose.ui.test.onAllNodesWithText
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollTo
import com.example.domain.registerladder.RegisterLadder
import com.example.ui.theme.GermanC1Theme
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [35])
class RegisterLeiterScreenTest {

    @get:Rule
    val compose = createAndroidComposeRule<ComponentActivity>()

    @Test
    fun browseModeShowsLaddersWithAllRungs() {
        compose.setContent {
            GermanC1Theme {
                RegisterLeiterScreen(onBack = {})
            }
        }
        compose.onNodeWithText("TO QUIT A JOB").assertExists()
        compose.onNodeWithText("hinschmeißen").assertExists()
        compose.onNodeWithText("kündigen").assertExists()
        compose.onNodeWithText("das Arbeitsverhältnis beenden").assertExists()
        // One level label per ladder entry (12+ ladders), never exactly one.
        compose.onAllNodesWithText("Umgangssprachlich").assertCountEquals(RegisterLadder.entries.size)
        compose.onAllNodesWithText("Formell").assertCountEquals(RegisterLadder.entries.size)
    }

    @Test
    fun quizFlowAnswersAndAdvances() {
        compose.setContent {
            GermanC1Theme {
                RegisterLeiterScreen(onBack = {})
            }
        }
        compose.onNodeWithTag("register-start-quiz").performScrollTo().performClick()
        // First question: first full-spread entry (kuendigen), target FORMAL.
        compose.onNodeWithText("„to quit a job“ · Formell?", substring = true).assertExists()
        compose.onNodeWithTag("register-option-das Arbeitsverhältnis beenden").performClick()
        compose.onNodeWithText("Richtig.").assertExists()
        compose.onNodeWithTag("register-next").performClick()
        compose.onNodeWithText("FRAGE 2 VON 12").assertExists()
    }

    @Test
    fun wrongPickShowsTheFittingAnswer() {
        compose.setContent {
            GermanC1Theme {
                RegisterLeiterScreen(onBack = {})
            }
        }
        compose.onNodeWithTag("register-start-quiz").performScrollTo().performClick()
        compose.onNodeWithTag("register-option-hinschmeißen").performClick()
        compose.onNodeWithText("Passend wäre: das Arbeitsverhältnis beenden").assertExists()
    }
}
