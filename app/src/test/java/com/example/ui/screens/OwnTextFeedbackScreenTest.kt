package com.example.ui.screens

import androidx.activity.ComponentActivity
import androidx.compose.ui.semantics.SemanticsActions
import androidx.compose.ui.test.assertIsNotEnabled
import androidx.compose.ui.test.junit4.createAndroidComposeRule
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.performSemanticsAction
import com.example.HangWatchdogRule
import com.example.OwnTextMistake
import com.example.WeakSpot
import com.example.domain.errorjournal.MistakeCategory
import com.example.ui.theme.GermanC1Theme
import org.junit.Assert.assertEquals
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import com.example.SonareRobolectricTestRunner
import org.robolectric.annotation.Config
import java.io.File

/** 8 Dec 2026: own-text feedback screen; network, key store and journal are replaced by lambdas. */
// Unquarantined 10 Dec 2026: the original hypothesis (ImmersiveBackdrop animates) was wrong - the
// backdrop is static; the fork poison is infinite transitions in ImmersiveEffects from OTHER tests in
// the fork. Those now render static under Robolectric (runningUnderRobolectric).
@RunWith(SonareRobolectricTestRunner::class)
@Config(sdk = [35])
class OwnTextFeedbackScreenTest {
    @get:Rule(order = 0) val watchdog = HangWatchdogRule(60)
    @get:Rule(order = 1) val compose = createAndroidComposeRule<ComponentActivity>()

    private val text = "Heute möchte ich über meine Reise nach Berlin schreiben. Die Stadt hat mir sehr gut gefallen, obwohl das Wetter schlecht war. " +
        "Außerdem habe ich viele nette Menschen kennengelernt. Ich bin mit dem Zug gefahren, deshalb war die Reise entspannt. " +
        "Am zweiten Tag habe ich das Museum besucht und danach in einem kleinen Café gegessen. Leider habe ich mein Handy verloren."

    private fun crit(k: String) = """{"key":"$k","estimate":"solide","comment":"Das ist ein klarer Kommentar.","quotes":["obwohl das Wetter schlecht war"]}"""
    private val good = """{"criteria":[${listOf("aufgabenerfuellung", "kohaerenz", "wortschatz", "grammatik").joinToString(",") { crit(it) }}],""" +
        """"mistakes":[{"quote":"in einem kleinen Café gegessen","correction":"in einem kleinen Café zu Mittag gegessen","category":"WORD_CHOICE","explanation":"Genauer."}]}"""

    private fun dir() = File(System.getProperty("java.io.tmpdir"), "otfs_" + System.nanoTime())

    private fun show(
        initial: String = text, key: Boolean = true, ai: (suspend (String) -> String)? = { good },
        journal: (OwnTextMistake) -> Unit = {}, dir: File = dir(),
        reject: (OwnTextMistake) -> Unit = {}, drill: (() -> Unit)? = null,
    ) {
        compose.setContent {
            GermanC1Theme {
                OwnTextFeedbackScreen(
                    onBack = {}, initialText = initial, aiCall = ai, hasKey = { key },
                    weakSpots = listOf(WeakSpot("dem Museum", "das Museum", MistakeCategory.CASE_ENDING)),
                    onJournal = journal, cacheDir = dir, onReject = reject, onOpenDrill = drill,
                )
            }
        }
        compose.waitForIdle()
    }

    private fun tap(tag: String) {
        compose.onNodeWithTag(tag, useUnmergedTree = true).performSemanticsAction(SemanticsActions.OnClick)
        compose.waitUntil(3_000) { true }
        compose.waitForIdle()
    }

    @Test fun shortTextKeepsCheckDisabled() {
        show(initial = "Zu kurz.")
        compose.onNodeWithTag("own_text_check", useUnmergedTree = true).assertIsNotEnabled()
        compose.onNodeWithTag("own_text_count", useUnmergedTree = true).assertExists()
    }

    @Test fun rulesShowOfflineAndAiIsOnlyOnTap() {
        show()
        tap("own_text_check")
        compose.onNodeWithTag("own_text_rule_0", useUnmergedTree = true).assertExists()
        compose.onNodeWithTag("own_text_ai_start", useUnmergedTree = true).assertExists()
        compose.onNodeWithTag("own_text_criterion_grammatik", useUnmergedTree = true).assertDoesNotExist()
    }

    @Test fun aiResultShowsLabelledCorrectionsAndFeedsTheDrillAtOnce() {
        val taken = ArrayList<OwnTextMistake>()
        var opened = 0
        show(journal = { taken += it }, drill = { opened++ })
        tap("own_text_check")
        assertEquals(0, taken.size)
        tap("own_text_ai_start")
        compose.waitUntil(5_000) { compose.onAllNodesWithTagCount("own_text_criterion_grammatik") > 0 }
        compose.onNodeWithTag("own_text_ai_label", useUnmergedTree = true).assertExists()
        compose.onNodeWithTag("own_text_quote_grammatik_0", useUnmergedTree = true).assertExists()
        // The record format: his sentence, the corrected sentence, why, and the model label.
        compose.onNodeWithTag("own_text_mistake_0_sentence", useUnmergedTree = true).assertExists()
        compose.onNodeWithTag("own_text_mistake_0_correct", useUnmergedTree = true).assertExists()
        compose.onNodeWithTag("own_text_mistake_0_why", useUnmergedTree = true).assertExists()
        compose.onNodeWithTag("own_text_mistake_0_ai_label", useUnmergedTree = true).assertExists()
        assertEquals(1, taken.size)
        assertEquals("in einem kleinen Café gegessen", taken[0].quote)
        assertEquals("Am zweiten Tag habe ich das Museum besucht und danach in einem kleinen Café zu Mittag gegessen.", taken[0].correctSentence)
        compose.onNodeWithTag("own_text_journal_0", useUnmergedTree = true).assertIsNotEnabled()
        tap("own_text_open_drill")
        assertEquals(1, opened)
    }

    @Test fun rejectingAModelCorrectionTakesItOutAgain() {
        val rejected = ArrayList<OwnTextMistake>()
        show(reject = { rejected += it })
        tap("own_text_check"); tap("own_text_ai_start")
        compose.waitUntil(5_000) { compose.onAllNodesWithTagCount("own_text_reject_0") > 0 }
        tap("own_text_reject_0")
        assertEquals(1, rejected.size)
        compose.onNodeWithTag("own_text_rejected_0", useUnmergedTree = true).assertExists()
        compose.onNodeWithTag("own_text_mistake_0", useUnmergedTree = true).assertDoesNotExist()
    }

    @Test fun noKeyShowsTheGracefulLine() {
        show(key = false)
        tap("own_text_check"); tap("own_text_ai_start")
        compose.waitUntil(5_000) { compose.onAllNodesWithTagCount("own_text_error") > 0 }
    }

    @Test fun offlineOrMalformedShowsRetryNotMadeUpFeedback() {
        show(ai = { throw java.io.IOException("offline") })
        tap("own_text_check"); tap("own_text_ai_start")
        compose.waitUntil(5_000) { compose.onAllNodesWithTagCount("own_text_error") > 0 }
        compose.onNodeWithTag("own_text_criterion_grammatik", useUnmergedTree = true).assertDoesNotExist()
    }

    @Test fun malformedReplyIsRejected() {
        show(ai = { """{"criteria":[]}""" })
        tap("own_text_check"); tap("own_text_ai_start")
        compose.waitUntil(5_000) { compose.onAllNodesWithTagCount("own_text_error") > 0 }
        compose.onNodeWithTag("own_text_criterion_grammatik", useUnmergedTree = true).assertDoesNotExist()
    }

    @Test fun cachedResultShowsEvenWithNoKeyAndNoNetwork() {
        val d = dir()
        assert(com.example.OwnTextFeedbackCache(d).save(text, good))
        show(key = false, ai = { throw java.io.IOException("limit") }, dir = d)
        tap("own_text_check")
        compose.waitUntil(5_000) { compose.onAllNodesWithTagCount("own_text_criterion_grammatik") > 0 }
        compose.onNodeWithTag("own_text_ai_label", useUnmergedTree = true).assertExists()
    }

    @Test fun successfulCallIsSavedForTheNextVisit() {
        val d = dir()
        show(dir = d)
        tap("own_text_check"); tap("own_text_ai_start")
        compose.waitUntil(5_000) { compose.onAllNodesWithTagCount("own_text_criterion_grammatik") > 0 }
        assertEquals(true, com.example.OwnTextFeedbackCache(d).load(text) != null)
    }

    private fun androidx.compose.ui.test.junit4.AndroidComposeTestRule<*, *>.onAllNodesWithTagCount(tag: String): Int =
        onAllNodes(androidx.compose.ui.test.hasTestTag(tag), useUnmergedTree = true).fetchSemanticsNodes().size
}
