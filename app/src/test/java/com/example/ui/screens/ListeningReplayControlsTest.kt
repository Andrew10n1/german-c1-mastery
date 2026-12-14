package com.example.ui.screens

import androidx.activity.ComponentActivity
import androidx.compose.ui.test.junit4.createAndroidComposeRule
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.performClick
import androidx.test.core.app.ApplicationProvider
import com.example.HangWatchdogRule
import com.example.audio.HybridC1AudioController
import com.example.ui.components.visuallearning.ListeningReplayControls
import com.example.ui.theme.GermanC1Theme
import kotlinx.coroutines.CompletableDeferred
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
        try {
            val saved = CompletableDeferred<Float>()
            compose.setContent {
                GermanC1Theme { ListeningReplayControls(audioController = controller, readInitialSpeed = { saved.await() }) }
            }
            compose.waitForIdle()
            for (tag in listOf("0_75", "1", "1_25", "1_5")) {
                compose.onNodeWithTag("listening_replay_speed_$tag", useUnmergedTree = true).assertExists()
            }
            compose.onNodeWithTag("listening_replay_speed_1_25", useUnmergedTree = true).performClick()
            saved.complete(1.0f)
            compose.runOnIdle { assertEquals(1.25f, controller.playbackSpeed, 0.001f) }
        } finally {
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
