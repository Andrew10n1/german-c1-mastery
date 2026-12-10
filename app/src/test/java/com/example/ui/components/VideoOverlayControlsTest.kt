package com.example.ui.components

import androidx.activity.ComponentActivity
import androidx.compose.runtime.mutableStateOf
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.junit4.createAndroidComposeRule
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import com.example.domain.engine.VideoPlayerState
import com.example.ui.theme.GermanC1Theme
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import com.example.SonareRobolectricTestRunner
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode

/**
 * Robolectric render/interaction tests for the on-frame video overlay
 * (prep 02). The overlay is a pure function of VideoPlayerState + lambdas,
 * so it renders here without an ExoPlayer. Tap-to-toggle and the 3 s
 * auto-hide live in VideoStage around a real player and are covered by the
 * device test (VideoNativePlaybackDeviceTest) instead. CI is the arbiter:
 * ExoPlayer-free rendering is the design goal, but no run was possible here.
 */
@RunWith(SonareRobolectricTestRunner::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(sdk = [35])
class VideoOverlayControlsTest {

    @get:Rule
    val compose = createAndroidComposeRule<ComponentActivity>()

    private var toggled = false
    private var speedCycled = false
    private var retried = false
    private var fullscreened = false

    private fun render(state: VideoPlayerState, playing: Boolean = true) {
        toggled = false
        speedCycled = false
        retried = false
        fullscreened = false
        compose.setContent {
            GermanC1Theme {
                VideoOverlayControls(
                    state = state,
                    playing = playing,
                    onSeek = {},
                    onTogglePlay = { toggled = true },
                    onCycleSpeed = { speedCycled = true },
                    onRetry = { retried = true },
                    onFullscreen = { fullscreened = true },
                    onControlsInteracted = {}
                )
            }
        }
    }

    private fun playingState() = VideoPlayerState.forSource("s").copy(
        isPlaying = true, positionMs = 30_000, durationMs = 120_000
    )

    @Test
    fun overlayShowsSeekTimeSpeedAndFullscreen() {
        render(playingState())
        compose.onNodeWithTag("video_play_pause").assertIsDisplayed()
        compose.onNodeWithTag("video_seek").assertIsDisplayed()
        compose.onNodeWithText("0:30 / 2:00").assertIsDisplayed()
        compose.onNodeWithTag("video_speed").assertIsDisplayed()
        compose.onNodeWithText("1×").assertIsDisplayed()
        compose.onNodeWithTag("video_fullscreen").assertIsDisplayed()
    }

    @Test
    fun pauseIconShowsWhilePlaying_playIconWhilePaused() {
        // One setContent per test (the rule throws on a second); flip a state
        // instead of re-rendering.
        val state = mutableStateOf(playingState())
        compose.setContent {
            GermanC1Theme {
                VideoOverlayControls(
                    state = state.value,
                    playing = state.value.isPlaying,
                    onSeek = {},
                    onTogglePlay = { toggled = true },
                    onCycleSpeed = { speedCycled = true },
                    onRetry = { retried = true },
                    onFullscreen = { fullscreened = true },
                    onControlsInteracted = {}
                )
            }
        }
        compose.onNodeWithContentDescription("Pause").assertIsDisplayed()
        compose.runOnIdle { state.value = playingState().copy(isPlaying = false) }
        compose.waitForIdle()
        compose.onNodeWithContentDescription("Abspielen").assertIsDisplayed()
    }

    @Test
    fun bottomZoneHiddenBeforeFirstPlay() {
        render(playingState().copy(isPlaying = false, positionMs = 0), playing = false)
        compose.onNodeWithTag("video_play_pause").assertIsDisplayed()
        compose.onNodeWithTag("video_seek").assertDoesNotExist()
        compose.onNodeWithTag("video_elapsed").assertDoesNotExist()
    }

    @Test
    fun controlClicksReachTheirCallbacks() {
        render(playingState())
        compose.onNodeWithTag("video_play_pause").performClick()
        assertTrue(toggled)
        compose.onNodeWithTag("video_speed").performClick()
        assertTrue(speedCycled)
        compose.onNodeWithTag("video_fullscreen").performClick()
        assertTrue(fullscreened)
    }

    @Test
    fun retryAppearsOnError() {
        render(playingState().copy(isPlaying = false, errorMessage = "Wiedergabe fehlgeschlagen."))
        compose.onNodeWithTag("video_retry").assertIsDisplayed()
        compose.onNodeWithTag("video_retry").performClick()
        assertTrue(retried)
    }
}
