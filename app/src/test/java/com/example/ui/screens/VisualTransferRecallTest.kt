package com.example.ui.screens

import androidx.activity.ComponentActivity
import androidx.compose.ui.test.assertIsEnabled
import androidx.compose.ui.test.assertIsNotEnabled
import androidx.compose.ui.test.junit4.createAndroidComposeRule
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performTextInput
import com.example.HangWatchdogRule
import com.example.ui.theme.GermanC1Theme
import org.junit.Assert.assertEquals
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import com.example.SonareRobolectricTestRunner
import org.robolectric.annotation.Config

/** Behaviour of the delayed-transfer recall: input, reveal, self-check, completion. */
@RunWith(SonareRobolectricTestRunner::class)
@Config(sdk = [33], qualifiers = "w411dp-h891dp-xxhdpi")
class VisualTransferRecallTest {
    @get:Rule(order = 0) val watchdog = HangWatchdogRule()
    @get:Rule(order = 1) val compose = createAndroidComposeRule<ComponentActivity>()

    private var completed = 0
    private val checks = mutableListOf<Boolean>()

    private fun show(model: String?) {
        compose.setContent {
            GermanC1Theme {
                VisualTransferRecall(
                    key = "t1",
                    promptDe = "Erkläre die Struktur.",
                    modelAnswerDe = model,
                    onSelfCheck = { checks += it },
                    onComplete = { completed++ }
                )
            }
        }
    }

    @Test
    fun `reveal is disabled until the learner typed a response and nothing completes`() {
        show("Musterlösung")
        compose.onNodeWithTag("transfer_reveal_btn").assertIsNotEnabled()
        assertEquals(0, completed)
        compose.onNodeWithTag("transfer_input").performTextInput("Meine Antwort")
        compose.onNodeWithTag("transfer_reveal_btn").assertIsEnabled()
        assertEquals(0, completed)
    }

    @Test
    fun `reveal shows the model answer and self-check completes with the chosen mark`() {
        show("Musterlösung")
        compose.onNodeWithTag("transfer_input").performTextInput("Meine Antwort")
        compose.onNodeWithTag("transfer_reveal_btn").performClick()
        compose.onNodeWithTag("transfer_model_answer").assertExists()
        assertEquals(0, completed)
        compose.onNodeWithTag("transfer_check_unsure").performClick()
        assertEquals(listOf(false), checks)
        assertEquals(1, completed)
    }

    @Test
    fun `sitzt reports true`() {
        show("Musterlösung")
        compose.onNodeWithTag("transfer_input").performTextInput("x")
        compose.onNodeWithTag("transfer_reveal_btn").performClick()
        compose.onNodeWithTag("transfer_check_ok").performClick()
        assertEquals(listOf(true), checks)
        assertEquals(1, completed)
    }

    @Test
    fun `without a model answer Fertig completes after input and no self-check fires`() {
        show(null)
        compose.onNodeWithTag("transfer_reveal_btn").assertIsNotEnabled()
        compose.onNodeWithTag("transfer_input").performTextInput("Antwort")
        compose.onNodeWithTag("transfer_reveal_btn").performClick()
        assertEquals(1, completed)
        assertEquals(emptyList<Boolean>(), checks)
    }
}
