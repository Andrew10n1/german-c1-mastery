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
import com.example.SonareRobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(SonareRobolectricTestRunner::class)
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
        // First page only: one level label per visible ladder.
        compose.onAllNodesWithText("Umgangssprachlich").assertCountEquals(REGISTER_PAGE_SIZE)
        compose.onAllNodesWithText("Formell").assertCountEquals(REGISTER_PAGE_SIZE)
        compose.onNodeWithTag("register-show-more").performScrollTo().performClick()
        compose.onAllNodesWithText("Umgangssprachlich").assertCountEquals(
            minOf(REGISTER_PAGE_SIZE * 2, RegisterLadder.entries.size)
        )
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

    @Test
    fun machineReviewNoteIsVisibleInBrowseAndQuiz() {
        compose.setContent {
            GermanC1Theme {
                RegisterLeiterScreen(onBack = {})
            }
        }
        compose.onNodeWithTag("register-review-note").performScrollTo().assertExists()
        compose.onNodeWithText("maschinell", substring = true).assertExists()
        compose.onNodeWithTag("register-start-quiz").performScrollTo().performClick()
        compose.onNodeWithTag("register-review-note").performScrollTo().assertExists()
    }
}
