package com.example

import androidx.compose.ui.test.hasClickAction
import androidx.compose.ui.test.hasAnyDescendant
import androidx.compose.ui.test.hasText
import androidx.compose.ui.test.junit4.createAndroidComposeRule
import androidx.compose.ui.test.onAllNodesWithTag
import androidx.compose.ui.test.onFirst
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollTo
import androidx.test.ext.junit.runners.AndroidJUnit4
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith

/**
 * Device proof for the Sprechen Teil 1 Vortrag wiring (9 Dec 2026, Instinct):
 * Speak home -> Teil 1 Vortrag entry -> topic picker lists the bank's topics ->
 * first topic opens its prep page (stimulus, points, Redemittel, ideas reveal).
 * Proves the c1_sprechen_teil1_vortrag.json asset ships in the APK, parses
 * on-device and renders through the new route. Voice recording itself stays a
 * manual device pass, same as the other speaking surfaces.
 */
@RunWith(AndroidJUnit4::class)
class Sprechen1VortragDeviceTest {

    @get:Rule
    val composeRule = createAndroidComposeRule<MainActivity>()

    @Test
    fun sprechen1VortragRendersOnDevice() {
        composeRule.waitUntil(timeoutMillis = 30_000) {
            composeRule.onAllNodesWithTag("nav_studio").fetchSemanticsNodes().isNotEmpty()
        }
        composeRule.onNodeWithTag("nav_studio").performClick()
        composeRule.waitUntil(timeoutMillis = 30_000) {
            composeRule.onAllNodesWithTag("studio_start_speaking").fetchSemanticsNodes().isNotEmpty()
        }
        composeRule.onNodeWithTag("studio_start_speaking").performScrollTo().performClick()
        composeRule.waitUntil(timeoutMillis = 30_000) {
            composeRule.onAllNodesWithTag("speak_vortrag_btn").fetchSemanticsNodes().isNotEmpty()
        }
        composeRule.onNodeWithTag("speak_vortrag_btn").performScrollTo().performClick()
        // Picker loads the bank from assets on IO; the first topic of the bank is "Ehrenamtliche Arbeit".
        composeRule.waitUntil(timeoutMillis = 30_000) {
            composeRule.onAllNodesWithTag("s1v_list").fetchSemanticsNodes().isNotEmpty()
        }
        composeRule.onNode(
            hasAnyDescendant(hasText("Ehrenamtliche Arbeit")) and hasClickAction(),
            useUnmergedTree = true
        ).performClick()
        composeRule.waitUntil(timeoutMillis = 30_000) {
            composeRule.onAllNodesWithTag("s1v_stimulus").fetchSemanticsNodes().isNotEmpty()
        }
        composeRule.onNodeWithTag("s1v_prep").assertExists()
        composeRule.onNodeWithTag("s1v_reveal").performScrollTo().performClick()
        composeRule.onAllNodesWithTag("s1v_ideas").onFirst().assertExists()
        // s1_vortrag_01 (Ehrenamtliche Arbeit) carries a full model Vortrag.
        composeRule.onNodeWithTag("s1v_model_reveal").performScrollTo().performClick()
        composeRule.onNodeWithTag("s1v_model").assertExists()
        composeRule.onNodeWithTag("s1v_authorship").assertExists()
    }
}
