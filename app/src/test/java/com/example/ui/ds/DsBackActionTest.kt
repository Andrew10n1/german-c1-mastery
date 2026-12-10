package com.example.ui.ds

import androidx.compose.ui.test.assertIsDisplayed
import androidx.activity.ComponentActivity
import androidx.compose.ui.test.junit4.createAndroidComposeRule
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import com.example.ui.theme.GermanC1Theme
import org.junit.Assert.assertEquals
import org.junit.Before
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import com.example.SonareRobolectricTestRunner
import org.robolectric.annotation.Config

/**
 * GAP-1 back control (29 Nov 2026, UNRUN — no JDK/SDK in this workspace;
 * Codemagic/CI is the arbiter): DsBackAction renders chevron + label as
 * one left-aligned row with one touch target, keeps its testTag, and
 * fires onClick when the row — not just the chevron — is tapped.
 */
@RunWith(SonareRobolectricTestRunner::class)
@Config(sdk = [35])
class DsBackActionTest {
    @get:Rule
    val compose = createAndroidComposeRule<ComponentActivity>()

    @Before
    fun freezeClock() {
        // Infinite ambient animations (aurora wash, shimmer, hero drift) never
        // idle under an auto-advancing clock: waitForIdle spun ~5.9M attempts
        // until Espresso's 60s master idling policy threw AppNotIdleException
        // (2 Dec 2026 CI run). Freeze the clock like the other UI suites.
        compose.mainClock.autoAdvance = false
    }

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
