package com.example.ui.screens

import androidx.activity.ComponentActivity
import androidx.compose.ui.semantics.SemanticsProperties
import androidx.compose.ui.test.junit4.createAndroidComposeRule
import androidx.compose.ui.test.onAllNodesWithTag
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollTo
import androidx.compose.ui.test.performTextReplacement
import com.example.ConversationPartner
import com.example.PartnerBackend
import com.example.SonareRobolectricTestRunner
import com.example.ui.theme.GermanC1Theme
import java.util.concurrent.atomic.AtomicInteger
import kotlinx.coroutines.awaitCancellation
import org.junit.Assert.assertEquals
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.annotation.Config

@RunWith(SonareRobolectricTestRunner::class)
@Config(sdk = [35], qualifiers = "w411dp-h891dp-xxhdpi")
class ConversationPartnerContinuityTest {
    @get:Rule val compose = createAndroidComposeRule<ComponentActivity>()

    private fun show(backend: PartnerBackend) {
        compose.setContent {
            GermanC1Theme {
                ConversationPartnerScreen(onBack = {}, backend = backend, hasKey = { true },
                    onJournal = { _, _, _, _ -> })
            }
        }
        val scenario = ConversationPartner.scenarios.first()
        compose.onNodeWithTag("kipartner_scenario_${scenario.id}").performScrollTo().performClick()
    }

    private fun type(text: String) {
        compose.onNodeWithTag("kipartner_input").performScrollTo().performTextReplacement(text)
    }

    private fun assertDraft(text: String) {
        val input = compose.onNodeWithTag("kipartner_input").fetchSemanticsNode()
        assertEquals(text, input.config[SemanticsProperties.EditableText].text)
    }

    @Test fun stopRetainsDraftAndRetryAddsOnlyOneReply() {
        val calls = AtomicInteger()
        show(PartnerBackend {
            if (calls.incrementAndGet() == 1) awaitCancellation()
            """{"reply":"Danke für deinen Vorschlag.","correction":null}"""
        })
        type("Ich habe einen Vorschlag.")
        compose.onNodeWithTag("kipartner_send").performScrollTo().performClick()
        compose.waitUntil(timeoutMillis = 5_000) { calls.get() == 1 }
        compose.onNodeWithTag("kipartner_stop_request").performScrollTo().performClick()
        compose.onNodeWithTag("kipartner_request_stopped").assertExists()
        compose.onNodeWithTag("kipartner_turn_0").assertDoesNotExist()
        assertDraft("Ich habe einen Vorschlag.")
        compose.onNodeWithTag("kipartner_send").performScrollTo().performClick()
        compose.waitUntil(timeoutMillis = 5_000) {
            compose.onAllNodesWithTag("kipartner_turn_1").fetchSemanticsNodes().size == 1
        }
        compose.onNodeWithTag("kipartner_turn_2").assertDoesNotExist()
        assertDraft("")
        assertEquals(2, calls.get())
    }

    @Test fun backDoesNotDiscardAnUnsentMessageWithoutConfirmation() {
        val calls = AtomicInteger()
        show(PartnerBackend { calls.incrementAndGet(); error("Unexpected call") })
        type("Nur ein Entwurf.")
        compose.runOnIdle { compose.activity.onBackPressedDispatcher.onBackPressed() }
        compose.onNodeWithTag("kipartner_leave_sheet").assertExists()
        compose.onNodeWithTag("kipartner_leave_stay").performClick()
        assertDraft("Nur ein Entwurf.")
        assertEquals(0, calls.get())
    }
}
