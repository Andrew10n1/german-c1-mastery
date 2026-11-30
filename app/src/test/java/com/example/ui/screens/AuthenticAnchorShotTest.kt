package com.example.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.verticalScroll
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.test.assertExists
import androidx.compose.ui.test.onNodeWithTag
import com.example.domain.model.asReadingPassage
import com.example.ui.theme.GermanC1Theme
import com.example.ui.theme.LocalVibePalette
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

/**
 * Visual evidence for the authentic-content-first migration (owner directive,
 * 1 Dec 2026): a unit with a verified anchor renders the anchor card at the
 * head of its reading beat, ahead of the labeled KI-Lerntext.
 *
 * Uses the shared BeatShotTestBase harness (hand-stepped clock, decor-view
 * capture). Gated on BEAT_SCREENSHOTS like every shot test; the screenshots
 * workflow uploads build/screenshots as artifacts.
 *
 * NOT run here: no JDK/SDK in this workspace. CI is the arbiter.
 */
@RunWith(RobolectricTestRunner::class)
@Config(sdk = [35], qualifiers = "w1080h2400")
class AuthenticAnchorShotTest : BeatShotTestBase() {

    @Test
    fun readingBeatWithVerifiedAnchor_leadsWithAnchorCard() {
        val unit = repo.getRepoUnitById("s0-diagnose")!!
        val beat = beat(unit.asReadingPassage(), unit.id)
        lateinit var scope: kotlinx.coroutines.CoroutineScope
        compose.setContent {
            GermanC1Theme {
                scope = rememberCoroutineScope()
                Box(Modifier.fillMaxSize().background(LocalVibePalette.current.canvasBg)) {
                    Column(Modifier.fillMaxSize().verticalScroll(androidx.compose.foundation.ScrollState(0)).testTag("scroller")) {
                        renderVisualLessonBeat(
                            beat = beat, module = null,
                            pillarColor = LocalVibePalette.current.primaryAccent,
                            onComplete = {}
                        )
                    }
                }
            }
        }
        compose.runOnIdle { hostScope = scope }
        settle()
        beat.repoUnit?.let { walkPilotStagesToReading(it.unit) }

        // The verified anchor leads the beat…
        compose.onNodeWithTag("authentic_anchor_card").assertExists()
        compose.onNodeWithTag("authentic_anchor_title").assertExists()
        compose.onNodeWithTag("authentic_anchor_open").assertExists()
        // …and the AI passage below stays explicitly labeled.
        compose.onNodeWithTag("ai_lerntext_label").assertExists()

        shot("authentic_anchor_reading_top")
    }
}
