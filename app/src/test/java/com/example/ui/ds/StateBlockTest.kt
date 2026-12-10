package com.example.ui.ds

import androidx.activity.ComponentActivity
import androidx.compose.ui.semantics.SemanticsProperties
import androidx.compose.ui.test.SemanticsMatcher
import androidx.compose.ui.test.assert
import androidx.compose.ui.test.assertContentDescriptionEquals
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.assertTextEquals
import androidx.compose.ui.test.junit4.createAndroidComposeRule
import androidx.compose.ui.test.onAllNodesWithTag
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.performClick
import com.example.ui.theme.GermanC1Theme
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import com.example.SonareRobolectricTestRunner
import org.robolectric.annotation.Config

/**
 * Contract of the shared [StateBlock] (7 Dec 2026, foundation slice A3): default German copy, the retry and
 * action buttons, the skeleton option, headings and scrollability. Unmerged-tree queries throughout; the
 * clock is hand-stepped because the spinner and skeletons run infinite animations.
 */
@RunWith(SonareRobolectricTestRunner::class)
@Config(sdk = [35])
class StateBlockTest {
    @get:Rule
    val compose = createAndroidComposeRule<ComponentActivity>()

    @Before
    fun freezeClock() {
        compose.mainClock.autoAdvance = false
    }

    private fun settle() {
        compose.mainClock.advanceTimeBy(500)
        compose.waitForIdle()
    }

    private fun exists(tag: String) =
        compose.onAllNodesWithTag(tag, useUnmergedTree = true).fetchSemanticsNodes().isNotEmpty()

    @Test
    fun loadingShowsASpinnerAndTheDefaultLabel() {
        compose.setContent { GermanC1Theme { StateBlock(StateBlockVariant.Loading, tag = "sb") } }
        settle()
        assertTrue(exists("sb_progress"))
        compose.onNodeWithTag("sb_label", useUnmergedTree = true).assertTextEquals("Lädt …")
        assertTrue(!exists("sb_skeleton"))
    }

    @Test
    fun loadingWithACustomLabelAndWithoutOne() {
        compose.setContent {
            GermanC1Theme {
                StateBlock(StateBlockVariant.Loading, label = "Hörbuch wird geladen …", tag = "sb_a")
            }
        }
        settle()
        compose.onNodeWithTag("sb_a_label", useUnmergedTree = true).assertTextEquals("Hörbuch wird geladen …")
    }

    @Test
    fun loadingWithNullLabelShowsOnlyTheSpinner() {
        compose.setContent { GermanC1Theme { StateBlock(StateBlockVariant.Loading, label = null, tag = "sb") } }
        settle()
        assertTrue(exists("sb_progress"))
        assertTrue(!exists("sb_label"))
    }

    @Test
    fun loadingSkeletonReplacesTheSpinnerAndStillAnnouncesTheLabel() {
        compose.setContent { GermanC1Theme { StateBlock(StateBlockVariant.Loading, skeleton = true, tag = "sb") } }
        settle()
        assertTrue(exists("sb_skeleton"))
        assertTrue(!exists("sb_progress"))
        compose.onNodeWithTag("sb_skeleton", useUnmergedTree = true).assertContentDescriptionEquals("Lädt …")
    }

    @Test
    fun emptyShowsDefaultTitleAsHeadingAndNoRetry() {
        compose.setContent { GermanC1Theme { StateBlock(StateBlockVariant.Empty, tag = "sb") } }
        settle()
        compose.onNodeWithTag("sb_title", useUnmergedTree = true)
            .assertTextEquals("Noch nichts hier")
            .assert(SemanticsMatcher.keyIsDefined(SemanticsProperties.Heading))
        assertTrue(!exists("sb_retry"))
        assertTrue(!exists("sb_action"))
        assertTrue(!exists("sb_body"))
    }

    @Test
    fun emptyActionFiresOnlyWhenBothTextAndCallbackAreGiven() {
        var actions = 0
        compose.setContent {
            GermanC1Theme {
                StateBlock(
                    StateBlockVariant.Empty, title = "Keine Texte", body = "Ändere den Filter.",
                    actionText = "Filter zurücksetzen", onAction = { actions++ }, tag = "sb"
                )
            }
        }
        settle()
        compose.onNodeWithTag("sb_body", useUnmergedTree = true).assertTextEquals("Ändere den Filter.")
        compose.onNodeWithTag("sb_action").performClick()
        assertEquals(1, actions)
    }

    @Test
    fun emptyIgnoresAnActionTextWithoutACallback() {
        compose.setContent { GermanC1Theme { StateBlock(StateBlockVariant.Empty, actionText = "Los", tag = "sb") } }
        settle()
        assertTrue(!exists("sb_action"))
    }

    @Test
    fun errorShowsDefaultCopyAndRetryCallsBack() {
        var retries = 0
        compose.setContent {
            GermanC1Theme { StateBlock(StateBlockVariant.Error, onRetry = { retries++ }, tag = "sb") }
        }
        settle()
        compose.onNodeWithTag("sb_title", useUnmergedTree = true).assertTextEquals("Das hat nicht geklappt")
        compose.onNodeWithTag("sb_body", useUnmergedTree = true)
            .assertTextEquals("Prüfe deine Verbindung und versuche es noch einmal.")
        compose.onNodeWithTag("sb_retry").performClick()
        assertEquals(1, retries)
        compose.onNodeWithTag("sb_retry", useUnmergedTree = true).assertIsDisplayed()
    }

    @Test
    fun errorRetryButtonUsesTheGermanDefaultLabel() {
        compose.setContent { GermanC1Theme { StateBlock(StateBlockVariant.Error, onRetry = {}, tag = "sb") } }
        settle()
        val texts = compose.onNodeWithTag("sb_retry").fetchSemanticsNode().config[SemanticsProperties.Text]
        assertEquals("Erneut versuchen", texts.joinToString("") { it.text })
    }

    @Test
    fun errorWithoutACallbackShowsNoRetryButton() {
        compose.setContent { GermanC1Theme { StateBlock(StateBlockVariant.Error, tag = "sb") } }
        settle()
        assertTrue(!exists("sb_retry"))
        assertTrue(exists("sb_title"))
    }

    @Test
    fun theBlockScrollsVertically() {
        compose.setContent { GermanC1Theme { StateBlock(StateBlockVariant.Error, onRetry = {}, tag = "sb") } }
        settle()
        val scrollable = compose.onAllNodes(
            SemanticsMatcher.keyIsDefined(SemanticsProperties.VerticalScrollAxisRange),
            useUnmergedTree = true
        ).fetchSemanticsNodes()
        assertTrue("expected a vertically scrollable node", scrollable.isNotEmpty())
    }
}
