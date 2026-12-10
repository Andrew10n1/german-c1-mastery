package com.example.ui.components.visuallearning

import androidx.activity.ComponentActivity
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.assertTextEquals
import androidx.compose.ui.test.junit4.createAndroidComposeRule
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import com.example.ui.theme.GermanC1Theme
import org.junit.Before
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import com.example.SonareRobolectricTestRunner
import org.robolectric.annotation.Config

/**
 * Render tests for the typing mascot (`MascotTyping.kt`).
 * Pattern follows `GrammarDiagramsTest`: Robolectric,
 * `createAndroidComposeRule`, content inside `GermanC1Theme`.
 *
 * The typing loop is infinite, so the clock is frozen
 * (`mainClock.autoAdvance = false`) and advanced by hand — the
 * same treatment as the Phase 0 infinite-animation fix. With the
 * clock frozen, `waitForIdle()` is only used where no loop runs
 * (the reduced-motion test); the other tests assert straight after
 * `setContent` / `advanceTimeBy`.
 */
@RunWith(SonareRobolectricTestRunner::class)
@Config(sdk = [35])
class MascotTypingTest {

    @get:Rule
    val compose = createAndroidComposeRule<ComponentActivity>()

    @Before
    fun freezeClock() {
        compose.mainClock.autoAdvance = false
    }

    @Test
    fun mascotTyping_rendersCharacterAndTerminal() {
        compose.setContent {
            GermanC1Theme { MascotTyping() }
        }

        // The clock is frozen, so the first frame only lands after a manual
        // advance; without it the nodes exist but were never measured.
        compose.mainClock.advanceTimeBy(100)
        compose.onNodeWithTag("mascot_typing").assertIsDisplayed()
        compose.onNodeWithTag("mascot_typing_code").assertIsDisplayed()
    }

    @Test
    fun mascotTyping_typesCharactersOverTime() {
        compose.setContent {
            GermanC1Theme { MascotTyping() }
        }

        // First keystroke lands immediately; the rest type at 90 ms.
        // After 450 ms six characters are typed ("fun ma").
        compose.mainClock.advanceTimeBy(550)
        compose.onNodeWithText("fun ma", substring = true).assertIsDisplayed()
        // The full line is not there yet.
        compose.onNodeWithText("fun main() { }", substring = false).assertDoesNotExist()
    }

    @Test
    fun mascotTyping_hidesTerminalWhenAsked() {
        compose.setContent {
            GermanC1Theme { MascotTyping(showTerminal = false) }
        }

        // Just the fox: the mascot node exists, the code node does not.
        compose.onNodeWithTag("mascot_typing").assertIsDisplayed()
        compose.onNodeWithTag("mascot_typing_code").assertDoesNotExist()
    }




}
