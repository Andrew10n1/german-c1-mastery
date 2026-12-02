package com.example

import androidx.compose.ui.test.junit4.createAndroidComposeRule
import androidx.compose.ui.test.onAllNodesWithTag
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.performClick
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
        // §47.1: Üben hub is the destination; spontaneous speaking is a sub-surface.
        composeRule.onNodeWithTag("nav_studio").performClick()
        composeRule.waitUntil(timeoutMillis = 30_000) {
            composeRule.onAllNodesWithTag("uben_spontaneous_speaking").fetchSemanticsNodes().isNotEmpty()
        }
        composeRule.onNodeWithTag("uben_spontaneous_speaking").performClick()
        composeRule.waitForIdle()
        // assertExists (not assertIsDisplayed): cards live in a scrollable column
        // and may be below the fold; existence proves the surface renders.
        composeRule.onNodeWithTag("speak_discussion_card").assertExists()
        composeRule.onNodeWithTag("speak_simulation_card").assertExists()
        composeRule.onNodeWithTag("speak_naturalness_coach").assertExists()
    }
}
