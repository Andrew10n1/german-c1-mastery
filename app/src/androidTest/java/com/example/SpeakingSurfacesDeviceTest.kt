package com.example

import androidx.compose.ui.test.junit4.createAndroidComposeRule
import androidx.compose.ui.test.onAllNodesWithTag
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollTo
import androidx.test.ext.junit.runners.AndroidJUnit4
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith

/**
 * Device smoke for the §16/§19/§20 speaking surfaces (§40): navigates to the
 * Speak destination and asserts the reformulation coach, discussion and
 * simulation cards render in the hierarchy without a crash. Voice INPUT itself
 * cannot be simulated via taps; ASR/voice remains a manual device pass.
 */
@RunWith(AndroidJUnit4::class)
class SpeakingSurfacesDeviceTest {

    @get:Rule
    val composeRule = createAndroidComposeRule<MainActivity>()

    @Test
    fun speakingSurfacesRenderOnDevice() {
        composeRule.waitUntil(timeoutMillis = 30_000) {
            composeRule.onAllNodesWithTag("nav_studio").fetchSemanticsNodes().isNotEmpty()
        }
        // §47.1: Studio is the destination; spontaneous speaking is a sub-surface.
        composeRule.onNodeWithTag("nav_studio").performClick()
        composeRule.waitUntil(timeoutMillis = 30_000) {
            composeRule.onAllNodesWithTag("studio_start_speaking").fetchSemanticsNodes().isNotEmpty()
        }
        // Studio is an editorial hub now: the Sprechen room sits below the fold (7 Dec 2026).
        composeRule.onNodeWithTag("studio_start_speaking").performScrollTo().performClick()
        composeRule.waitForIdle()
        // assertExists (not assertIsDisplayed): cards live in a scrollable column
        // and may be below the fold; existence proves the surface renders.
        composeRule.onNodeWithTag("speak_discussion_card").assertExists()
        composeRule.onNodeWithTag("speak_simulation_card").assertExists()
        composeRule.onNodeWithTag("speak_naturalness_coach").assertExists()
    }
}
