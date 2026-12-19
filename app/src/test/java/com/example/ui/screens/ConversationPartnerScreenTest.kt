package com.example.ui.screens

import androidx.activity.ComponentActivity
import androidx.compose.ui.test.assertIsEnabled
import androidx.compose.ui.test.assertTextContains
import androidx.compose.ui.semantics.SemanticsActions
import androidx.compose.ui.test.performSemanticsAction
import androidx.compose.ui.test.junit4.createAndroidComposeRule
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollTo
import androidx.compose.ui.test.performTextInput
import com.example.ConversationPartner
import com.example.PartnerBackend
import com.example.PartnerFailure
import com.example.domain.errorjournal.MistakeCategory
import com.example.ui.theme.GermanC1Theme
import org.junit.Assert.assertEquals
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import com.example.SonareRobolectricTestRunner
import org.robolectric.annotation.Config
import java.io.IOException
import java.net.UnknownHostException
import java.util.concurrent.atomic.AtomicReference
import kotlin.coroutines.Continuation
import kotlin.coroutines.resume
import kotlin.coroutines.suspendCoroutine

/** 8 Dec 2026: Gesprächspartner (KI) failure states are honest, keep the learner's text, and never retry on their own. */
@RunWith(SonareRobolectricTestRunner::class)
@Config(sdk = [35], application = android.app.Application::class, qualifiers = "w411dp-h891dp-xxhdpi")
class ConversationPartnerScreenTest {
    @get:Rule
    val compose = createAndroidComposeRule<ComponentActivity>()

    private var calls = 0
    private val journal = mutableListOf<List<String>>()

    private val sessions = mutableListOf<com.example.PartnerSessionResult>()
    private val spoken = mutableListOf<String>()

    private fun show(hasKey: Boolean = true, backend: PartnerBackend) {
        compose.setContent {
            GermanC1Theme {
                ConversationPartnerScreen(
                    onBack = {},
                    backend = { calls++; backend.ask(it) },
                    hasKey = { hasKey },
                    onJournal = { cat, wrong, right, _ -> journal += listOf(cat.name, wrong, right) },
                    speakReply = { spoken += it },
                    onSessionEnd = { sessions += it },
                )
            }
        }
    }

    private fun startAndSend(text: String, scenarioId: String = "wohnung") {
        compose.onNodeWithTag("kipartner_scenario_$scenarioId", useUnmergedTree = true).performScrollTo().performClick()
        compose.onNodeWithTag("kipartner_input").performScrollTo().performTextInput(text)
        compose.onNodeWithTag("kipartner_send").performScrollTo().performClick()
        compose.waitForIdle()
    }

    private fun assertErrorShown(failure: PartnerFailure) {
        // The backend runs asynchronously; wait for the error node instead of racing waitForIdle.
        compose.waitUntil(5_000) {
            compose.onAllNodes(androidx.compose.ui.test.hasTestTag("kipartner_error"), useUnmergedTree = true).fetchSemanticsNodes().isNotEmpty()
        }
        compose.onNodeWithTag("kipartner_error", useUnmergedTree = true).assertExists()
        compose.onNodeWithText(failure.messageDe, useUnmergedTree = true).assertExists()
    }

    @Test
    fun scenarioListShowsKiLabellingNoteAndAllCards() {
        show(backend = { "" })
        compose.onNodeWithTag("kipartner_note", useUnmergedTree = true).assertExists()
        ConversationPartner.scenarios.forEach { compose.onNodeWithTag("kipartner_scenario_${it.id}", useUnmergedTree = true).assertExists() }
    }

    @Test
    fun noKeySendsNothing() {
        show(hasKey = false, backend = { "{}" })
        startAndSend("Guten Tag")
        assertErrorShown(PartnerFailure.NO_KEY)
        assertEquals(0, calls)
    }

    @Test
    fun offlineKeepsTextAndCallsOnce() {
        show(backend = { throw IOException("AI unavailable", UnknownHostException("x")) })
        startAndSend("Guten Tag")
        assertErrorShown(PartnerFailure.OFFLINE)
        compose.onNodeWithTag("kipartner_send").assertIsEnabled()
        compose.onNodeWithTag("kipartner_turn_0", useUnmergedTree = true).assertDoesNotExist()
        assertEquals(1, calls)
    }

    @Test
    fun limitShowsItsOwnLineAndCallsOnce() {
        show(backend = { throw IOException("HTTP 429 quota exceeded") })
        startAndSend("Guten Tag")
        assertErrorShown(PartnerFailure.LIMIT)
        assertEquals(1, calls)
    }

    @Test
    fun badReplyIsDiscarded() {
        show(backend = { "das ist kein json" })
        startAndSend("Guten Tag")
        assertErrorShown(PartnerFailure.BAD_REPLY)
        compose.onNodeWithTag("kipartner_turn_1", useUnmergedTree = true).assertDoesNotExist()
        assertEquals(1, calls)
    }

    @Test
    fun successShowsKiLabelCorrectionAndSummaryJournal() {
        show(backend = {
            """{"reply":"Gerne, kommen Sie herein.","correction":{"corrected":"Ich habe die Wohnung gesehen.","changes":[{"original":"die Wohnung gesehe","corrected":"die Wohnung gesehen","category":"SPELLING"}]}}"""
        })
        startAndSend("Ich habe die Wohnung gesehe.")
        // The backend answers asynchronously; wait for the reply instead of racing waitForIdle.
        compose.waitUntil(5_000) { compose.onAllNodes(androidx.compose.ui.test.hasTestTag("kipartner_ai_label_1"), useUnmergedTree = true).fetchSemanticsNodes().isNotEmpty() }
        compose.onNodeWithTag("kipartner_ai_label_1", useUnmergedTree = true).assertExists()
        compose.onNodeWithTag("kipartner_correction_0", useUnmergedTree = true).assertExists()
        assertEquals(listOf("Gerne, kommen Sie herein."), spoken)
        compose.onNodeWithTag("kipartner_finish").performScrollTo().performClick()
        compose.onNodeWithTag("kipartner_summary", useUnmergedTree = true).assertExists()
        compose.waitForIdle()
        // 12 Dec 2026: ending the conversation journals every validated correction once; the button only confirms it.
        compose.onNodeWithTag("kipartner_journal_0").performScrollTo().performClick()
        compose.waitForIdle()
        assertEquals(listOf(listOf(MistakeCategory.SPELLING.name, "die Wohnung gesehe", "die Wohnung gesehen")), journal)
        assertEquals(1, sessions.size)
        assertEquals(null, sessions.single().scorePercent) // one checked turn is too few to score
        assertEquals(1, calls)
    }

    @Test
    fun naturalVersionShowsApartAndIsJournaledAtTheEnd() {
        show(backend = {
            """{"reply":"Haha, echt jetzt?","correction":{"corrected":"Ich bin sehr müde von der Arbeit.","changes":[],"natural":"Ich bin total platt von der Arbeit.","why":"Im Alltag sagt man eher platt."}}"""
        })
        startAndSend("Ich bin sehr müde von der Arbeit.", scenarioId = "feierabend")
        compose.waitUntil(5_000) { compose.onAllNodes(androidx.compose.ui.test.hasTestTag("kipartner_ai_label_1"), useUnmergedTree = true).fetchSemanticsNodes().isNotEmpty() }
        compose.onNodeWithTag("kipartner_natural_turn_0", useUnmergedTree = true).assertExists()
        compose.onNodeWithText("Ich bin total platt von der Arbeit.", useUnmergedTree = true).assertExists()
        compose.onNodeWithTag("kipartner_finish").performScrollTo().performClick()
        compose.waitForIdle()
        compose.onNodeWithTag("kipartner_natural_0", useUnmergedTree = true).assertExists()
        compose.onNodeWithTag("kipartner_journal_note", useUnmergedTree = true).assertExists()
        assertEquals(listOf(listOf(MistakeCategory.WORD_CHOICE.name, "Ich bin sehr müde von der Arbeit.", "Ich bin total platt von der Arbeit.")), journal)
        assertEquals(1, sessions.size)
    }

    @Test
    fun scenarioListShowsEverydayShelvesFirst() {
        show(backend = { "" })
        compose.onNodeWithTag("kipartner_group_arbeit", useUnmergedTree = true).assertExists()
        compose.onNodeWithTag("kipartner_group_fussball", useUnmergedTree = true).assertExists()
        compose.onNodeWithTag("kipartner_group_alltag", useUnmergedTree = true).assertExists()
        compose.onNodeWithTag("kipartner_scenario_werk_pause", useUnmergedTree = true).assertExists()
    }

    @Test
    fun cancelledResponseCannotWriteIntoAnotherScenario() {
        val oldReply = AtomicReference<Continuation<String>?>(null)
        show(backend = { suspendCoroutine { oldReply.set(it) } })
        startAndSend("Guten Tag")
        compose.waitUntil(5_000) { oldReply.get() != null }
        compose.onNodeWithTag("kipartner_back").performClick()
        compose.onNodeWithTag("kipartner_scenario_feierabend", useUnmergedTree = true).performScrollTo().performClick()
        val input = compose.onNodeWithTag("kipartner_input").performScrollTo()
        input.performTextInput("Der neue Entwurf")
        compose.runOnIdle { oldReply.getAndSet(null)!!.resume("""{"reply":"Die alte Antwort"}""") }
        compose.waitForIdle()
        input.assertTextContains("Der neue Entwurf")
        compose.onNodeWithTag("kipartner_turn_0", useUnmergedTree = true).assertDoesNotExist()
        compose.onNodeWithTag("kipartner_busy", useUnmergedTree = true).assertDoesNotExist()
        compose.onNodeWithTag("kipartner_send").assertIsEnabled()
        assertEquals(1, calls)
        assertEquals(emptyList<String>(), spoken)
        assertEquals(emptyList<List<String>>(), journal)
        assertEquals(0, sessions.size)
    }

    @Test
    fun correctionOffShowsNoAssessmentAndReturnsToScenarios() {
        show(backend = { """{"reply":"So machen wir's.","correction":null}""" })
        compose.onNodeWithTag("kipartner_scenario_wohnung", useUnmergedTree = true).performScrollTo().performClick()
        compose.onNodeWithTag("kipartner_correction_toggle").performScrollTo().performSemanticsAction(SemanticsActions.OnClick)
        compose.onNodeWithTag("kipartner_input").performScrollTo().performTextInput("Guten Tag")
        compose.onNodeWithTag("kipartner_send").performScrollTo().performClick()
        compose.waitUntil(5_000) { compose.onAllNodes(androidx.compose.ui.test.hasTestTag("kipartner_ai_label_1"), useUnmergedTree = true).fetchSemanticsNodes().isNotEmpty() }
        compose.onNodeWithTag("kipartner_finish").performScrollTo().performClick()
        compose.onNodeWithTag("kipartner_summary_empty").assertTextContains("Dieses Gespräch wurde nicht bewertet.", substring = true)
        assertEquals(null, sessions.single().scorePercent)
        assertEquals(0, journal.size)
        compose.onNodeWithTag("kipartner_back").performClick()
        compose.onNodeWithTag("kipartner_note").assertExists()
        assertEquals(1, sessions.size)
    }

}
