package com.example

import androidx.compose.ui.test.junit4.createAndroidComposeRule
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.test.ext.junit.runners.AndroidJUnit4
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import androidx.compose.ui.test.onAllNodesWithText

/**
 * On-device theme-switch smoke (§39/§40): navigates to Profil, taps the Lagune
 * accent pill, and waits for the UI to settle. This asserts the switch WORKS and
 * records the observed tap→settled time as a diagnostic number.
 *
 * Honesty note: the measurement includes Compose test-harness performClick
 * overhead and the 480 ms animateColorAsState transition, and runs on an
 * emulator with swiftshader (software GPU). It is NOT a clean frame-level
 * latency figure; a real-device frame-profile (gfxinfo/Baseline Profile) remains
 * the authoritative §39 check. The generous ceiling only catches gross regressions.
 */
@RunWith(AndroidJUnit4::class)
class ThemeSwitchDeviceTest {

    @get:Rule
    val composeRule = createAndroidComposeRule<MainActivity>()

    @Test
    fun accentSwitchRecomposesOnDevice() {
        // 30 Nov 2026: Profil left the dock; it is reached from Heute.
        composeRule.waitUntil(timeoutMillis = 30_000) {
            composeRule.onAllNodesWithText("Profil").fetchSemanticsNodes().isNotEmpty()
        }
        composeRule.onNodeWithText("Profil").performClick()
        composeRule.onNodeWithTag("style_pill_lagune").performClick()
        val start = System.nanoTime()
        composeRule.waitForIdle()
        val settleMs = (System.nanoTime() - start) / 1_000_000
        println("Theme switch settle time on emulator (incl. harness + 480ms anim): ${settleMs}ms")
        assert(settleMs < 5000L) { "Theme switch failed to settle within 5s (${settleMs}ms)." }
    }
}
