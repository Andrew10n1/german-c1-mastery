package com.example.ui.components.visuallearning

import androidx.activity.ComponentActivity
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.assertTextEquals
import androidx.compose.ui.test.junit4.createAndroidComposeRule
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import com.example.ui.theme.GermanC1Theme
import com.example.ui.theme.LocalReducedMotion
import org.junit.Before
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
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
@RunWith(RobolectricTestRunner::class)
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

    @Test
    fun mascotTyping_showsFullCodeInstantlyUnderReducedMotion() {
        compose.setContent {
            CompositionLocalProvider(LocalReducedMotion provides true) {
                GermanC1Theme { MascotTyping() }
            }
        }
        compose.mainClock.advanceTimeBy(100)
        compose.waitForIdle()

        // No loop under reduced motion: the whole line is there on
        // frame one, and the mascot sits still.
        compose.onNodeWithTag("mascot_typing_code").assertIsDisplayed()
            .assertTextEquals("fun main() { }")
        compose.onNodeWithTag("mascot_typing").assertIsDisplayed()
    }

    @Test
    fun mascotTyping_completesTheLineWhenReducedMotionTurnsOnMidType() {
        // N-B-02: the typing effect lived inside an `if (!reducedMotion)`, so
        // turning reduced motion on cancelled the loop and froze the line
        // half-typed. The effect is hoisted now and pins the full line.
        val reducedMotion = androidx.compose.runtime.mutableStateOf(false)
        compose.setContent {
            CompositionLocalProvider(LocalReducedMotion provides reducedMotion.value) {
                GermanC1Theme { MascotTyping() }
            }
        }

        compose.mainClock.advanceTimeBy(300)
        compose.onNodeWithText("fun main() { }", substring = false).assertDoesNotExist()

        compose.runOnUiThread { reducedMotion.value = true }
        compose.mainClock.advanceTimeBy(100)
        compose.waitForIdle()

        compose.onNodeWithTag("mascot_typing_code").assertIsDisplayed()
            .assertTextEquals("fun main() { }")
    }
}
