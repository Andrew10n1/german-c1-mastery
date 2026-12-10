package com.example.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.ui.Modifier
import androidx.compose.ui.test.onFirst
import androidx.compose.ui.test.onAllNodesWithText
import androidx.compose.ui.test.performClick
import com.example.ui.theme.GermanC1Theme
import com.example.ui.theme.LocalVibePalette
import org.junit.Test
import org.junit.runner.RunWith
import com.example.SonareRobolectricTestRunner
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode

/**
 * Render proof for the Schreiben Teil 2 Übung and Sprechen Teil 2 Partner screens (5 Dec 2026,
 * Instinct). Uses the bundled lane S data through the real loaders (not hand-written fixtures);
 * the content is machine-written and not human-reviewed. PNGs land in app/build/screenshots/.
 */
@RunWith(SonareRobolectricTestRunner::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(sdk = [35], qualifiers = "w411dp-h891dp-xxhdpi")
class Teil2ShotTest : BeatShotTestBase() {

    private fun show(content: @androidx.compose.runtime.Composable () -> Unit) {
        compose.setContent {
            GermanC1Theme {
                Box(Modifier.fillMaxSize().background(LocalVibePalette.current.canvasBg)) { content() }
            }
        }
    }

    /** Loaders run on Dispatchers.IO; with the hand-stepped clock, alternate stepping and real sleeping. */
    private fun waitForText(sub: String) {
        repeat(80) {
            compose.mainClock.advanceTimeBy(200)
            if (compose.onAllNodesWithText(sub, substring = true).fetchSemanticsNodes().isNotEmpty()) return
            Thread.sleep(100)
        }
        error("text not shown: $sub")
    }

    @Test
    fun schreiben2() {
        show { Schreiben2TrainingRoute(onBack = {}) }
        waitForText("Lücken")
        shot("teil2_schreiben_picker")
        compose.onAllNodesWithText("Lücken", substring = true).onFirst().performClick()
        compose.mainClock.advanceTimeBy(400)
        shot("teil2_schreiben_task")
    }

    @Test
    fun sprechen2() {
        show { Sprechen2PartnerRoute(onBack = {}) }
        waitForText("Gesprächszüge")
        shot("teil2_sprechen_picker")
        compose.onAllNodesWithText("Gesprächszüge", substring = true).onFirst().performClick()
        compose.mainClock.advanceTimeBy(400)
        shot("teil2_sprechen_task")
    }
}
