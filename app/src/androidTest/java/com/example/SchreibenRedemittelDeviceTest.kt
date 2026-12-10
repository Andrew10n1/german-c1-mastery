package com.example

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
 * Device proof for the Schreiben Redemittel wiring (9 Dec 2026, Instinct):
 * Studio -> Schreibaufgaben -> Leserbrief tile -> task view shows the
 * collapsible per-format Redemittel section from c1_schreiben_redemittel.json,
 * and opening it renders the phase phrases. Proves the asset ships in the APK,
 * parses on-device and renders through SchreibenAufgabenScreen.
 */
@RunWith(AndroidJUnit4::class)
class SchreibenRedemittelDeviceTest {

    @get:Rule
    val composeRule = createAndroidComposeRule<MainActivity>()

    @Test
    fun schreibenRedemittelRendersOnDevice() {
        composeRule.waitUntil(timeoutMillis = 30_000) {
            composeRule.onAllNodesWithTag("nav_studio").fetchSemanticsNodes().isNotEmpty()
        }
        composeRule.onNodeWithTag("nav_studio").performClick()
        composeRule.waitUntil(timeoutMillis = 30_000) {
            composeRule.onAllNodesWithTag("studio_tool_schreiben").fetchSemanticsNodes().isNotEmpty()
        }
        composeRule.onNodeWithTag("studio_tool_schreiben").performScrollTo().performClick()
        composeRule.waitUntil(timeoutMillis = 30_000) {
            composeRule.onAllNodesWithTag("schreiben_filter_LESERBRIEF").fetchSemanticsNodes().isNotEmpty()
        }
        composeRule.onNodeWithTag("schreiben_filter_LESERBRIEF").performClick()
        composeRule.waitUntil(timeoutMillis = 30_000) {
            composeRule.onAllNodesWithTag("schreiben_redemittel").fetchSemanticsNodes().isNotEmpty()
        }
        composeRule.onNodeWithTag("schreiben_redemittel").performScrollTo().performClick()
        // Leserbrief phases: bezug, standpunkt, vorschlag, schluss.
        composeRule.onAllNodesWithTag("schreiben_redemittel_bezug").onFirst().assertExists()
        composeRule.onAllNodesWithTag("schreiben_redemittel_schluss").onFirst().assertExists()
    }
}
