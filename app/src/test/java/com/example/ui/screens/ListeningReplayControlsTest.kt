package com.example.ui.screens

import androidx.activity.ComponentActivity
import androidx.compose.ui.test.junit4.createAndroidComposeRule
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.performClick
import androidx.test.core.app.ApplicationProvider
import com.example.HangWatchdogRule
import com.example.audio.HybridC1AudioController
import com.example.data.settings.PodcastSpeedPrefs
import com.example.data.settings.podcastDataStore
import kotlinx.coroutines.runBlocking
import com.example.ui.components.visuallearning.ListeningReplayControls
import com.example.ui.theme.GermanC1Theme
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.cancel
import org.junit.Assert.assertEquals
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import com.example.SonareRobolectricTestRunner
import org.robolectric.annotation.Config

/** 9 Dec 2026: session player uses the shared speed steps and says honestly that it has no sentence loop. */
@RunWith(SonareRobolectricTestRunner::class)
@Config(sdk = [35], qualifiers = "w411dp-h891dp-xxhdpi")
class ListeningReplayControlsTest {
    @get:Rule(order = 0) val watchdog = HangWatchdogRule(60)
    @get:Rule(order = 1) val compose = createAndroidComposeRule<ComponentActivity>()

    @Test fun speedChipsUseSharedStepsAndApplyToTheController() {
        // The scope must not outlive the test: a leaked Main.immediate scope can poison the fork's
        // main looper so the NEXT test in the fork hangs at setContent (AppNotIdle on CI).
        val scope = CoroutineScope(SupervisorJob() + Dispatchers.Main.immediate)
        val controller = HybridC1AudioController(
            ApplicationProvider.getApplicationContext(), scope
        )
        val dataStore = ApplicationProvider.getApplicationContext<android.content.Context>().podcastDataStore
        try {
        // Isolation (full-CI shard failure 15 Dec 2026): the card applies the persisted podcast
        // speed from a LaunchedEffect, and on a loaded shard that read can resolve AFTER the click
        // below and clobber it with whatever an earlier test in this fork left in the shared store.
        // Seed a known step, wait until the card has actually applied it (proving the effect has
        // settled), and only then click. The assertion itself is unchanged.
        runBlocking { PodcastSpeedPrefs.write(dataStore, 0.75f) }
        compose.setContent { GermanC1Theme { ListeningReplayControls(audioController = controller) } }
        compose.waitUntil(timeoutMillis = 10_000) {
            kotlin.math.abs(controller.playbackSpeed - 0.75f) < 0.01f
        }
        for (tag in listOf("0_75", "1", "1_25", "1_5")) {
            compose.onNodeWithTag("listening_replay_speed_$tag", useUnmergedTree = true).assertExists()
        }
        compose.onNodeWithTag("listening_replay_speed_1_25", useUnmergedTree = true).performClick()
        compose.waitForIdle()
        assertEquals(1.25f, controller.playbackSpeed, 0.001f)
        } finally {
            runBlocking { PodcastSpeedPrefs.write(dataStore, 1.0f) }
            controller.release()
            scope.cancel()
        }
    }

    // Unquarantined 10 Dec 2026: the AppNotIdle hang is addressed at the source - infinite
    // transitions in ImmersiveEffects now render static under Robolectric (runningUnderRobolectric).
    @Test fun sentenceLoopIsHonestlyUnavailable() {
        compose.setContent { GermanC1Theme { ListeningReplayControls(audioController = null) } }
        compose.onNodeWithTag("listening_replay_loop_unavailable", useUnmergedTree = true).assertExists()
    }
}
