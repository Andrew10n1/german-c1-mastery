package com.example.ui.screens

import androidx.activity.ComponentActivity
import androidx.compose.foundation.layout.Column
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.SemanticsProperties
import androidx.compose.ui.test.SemanticsMatcher
import androidx.compose.ui.test.assert
import androidx.compose.ui.test.assertContentDescriptionEquals
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.junit4.createAndroidComposeRule
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import com.example.domain.engine.ShadowingCue
import com.example.domain.engine.ShadowingCueAttempt
import com.example.domain.engine.ShadowingSessionEngine
import com.example.ui.theme.GermanC1Theme
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import com.example.SonareRobolectricTestRunner
import org.robolectric.annotation.Config

/** Nachsprechen result components (7 Dec 2026): spoken names, honest notes, no crash on haptics. */
@RunWith(SonareRobolectricTestRunner::class)
@Config(sdk = [35], qualifiers = "w360dp-h780dp-xxhdpi")
class ShadowingResultUiTest {
    @get:Rule
    val compose = createAndroidComposeRule<ComponentActivity>()

    private val sentence = "Der Brief kam am Montag, kurz vor dem Mittag."
    private val spoken = "der brief am montag kurz vor dem"

    private fun result() = ShadowingSessionEngine.scoreCue(
        ShadowingCue("c", sentence, "x.mp3", "LibriVox"),
        ShadowingCueAttempt("c", spoken)
    )

    @Test fun micMeterNamesItsLevel() {
        compose.setContent { GermanC1Theme { MicLevelMeter(level = 0.5f, listening = true) } }
        compose.onNodeWithTag("hoerbuch_shadowing_meter").assertContentDescriptionEquals("Mikrofonpegel")
        compose.onNodeWithTag("hoerbuch_shadowing_meter").assert(
            SemanticsMatcher.expectValue(SemanticsProperties.StateDescription, "Pegel gut")
        )
    }

    @Test fun idleMeterSaysReady() {
        compose.setContent { GermanC1Theme { MicLevelMeter(level = 0.9f, listening = false) } }
        compose.onNodeWithTag("hoerbuch_shadowing_meter").assert(
            SemanticsMatcher.expectValue(SemanticsProperties.StateDescription, "Mikrofon bereit")
        )
    }

    @Test fun ringIsReadAsAPercentage() {
        compose.setContent { GermanC1Theme { ScoreRing(83, "Textabdeckung", "ring") } }
        compose.onNodeWithTag("ring").assertContentDescriptionEquals("Textabdeckung 83 Prozent")
    }

    @Test fun markedSentenceIsSpokenWithItsMissedWords() {
        val words = ShadowingResultLogic.markWords(sentence, spoken)
        compose.setContent { GermanC1Theme { MarkedSentenceText(words, Modifier.testTag("marked")) } }
        compose.onNodeWithTag("marked").assertContentDescriptionEquals(
            "$sentence. 7 von 9 Wörtern erkannt. Nicht erkannt: kam, Mittag."
        )
    }

    @Test fun resultCardKeepsTheModelEstimateNoteAndShowsTheLegend() {
        val r = result()
        val words = ShadowingResultLogic.markWords(sentence, spoken)
        compose.setContent { GermanC1Theme { Column { ShadowingResultCard(r, words) } } }
        compose.onNodeWithTag("hoerbuch_shadowing_result").assertIsDisplayed()
        compose.onNodeWithText(r.acousticNoteDe).assertExists()
        compose.onNodeWithText("nicht erkannt").assertExists()
        compose.onNodeWithTag("hoerbuch_shadowing_ring")
            .assertContentDescriptionEquals("Textabdeckung ${r.coverage.coveragePercent} Prozent")
    }

    @Test fun summaryCardKeepsItsHeadlineAndMeanLine() {
        compose.setContent { GermanC1Theme { ShadowingSummaryCard(92, 5, 5, listOf("Mittag"), "Hinweis") } }
        compose.onNodeWithTag("hoerbuch_shadowing_summary").assertExists()
        compose.onNodeWithText("Textabdeckung im Schnitt: 92 %").assertExists()
        compose.onNodeWithText("5 von 5 Sätzen verglichen").assertExists()
    }

    @Test fun hapticsNeverCrash() {
        compose.setContent { GermanC1Theme { MicLevelMeter(0.2f, false) } }
        compose.runOnIdle {
            val view = compose.activity.window.decorView
            performResultHaptic(view, ResultHaptic.CONFIRM)
            performResultHaptic(view, ResultHaptic.TICK)
        }
    }
}
