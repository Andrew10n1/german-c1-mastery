package com.example.ui.ds

import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import com.example.ui.theme.GermanC1Theme
import org.junit.Assert.assertEquals
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

/**
 * GAP-1 back control (29 Nov 2026, UNRUN — no JDK/SDK in this workspace;
 * Codemagic/CI is the arbiter): DsBackAction renders chevron + label as
 * one left-aligned row with one touch target, keeps its testTag, and
 * fires onClick when the row — not just the chevron — is tapped.
 */
@RunWith(RobolectricTestRunner::class)
@Config(sdk = [35])
class DsBackActionTest {
    @get:Rule
    val compose = createComposeRule()

    @Test
    fun backAction_rendersLabel_keepsTestTag_andFiresOnRowTap() {
        var clicks = 0
        compose.setContent {
            GermanC1Theme {
                DsBackAction(
                    text = "Zurück",
                    onClick = { clicks++ },
                    testTag = "profile_back_btn"
                )
            }
        }

        compose.onNodeWithText("Zurück").assertIsDisplayed()
        compose.onNodeWithTag("profile_back_btn").assertExists()
        compose.onNodeWithContentDescription("Zurück").assertExists()

        // The whole row is the touch target: tapping the label fires it.
        compose.onNodeWithText("Zurück").performClick()
        assertEquals(1, clicks)
    }
}
