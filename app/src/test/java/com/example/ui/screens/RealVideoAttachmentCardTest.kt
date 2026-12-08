package com.example.ui.screens

import androidx.activity.ComponentActivity
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.junit4.createAndroidComposeRule
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.test.ext.junit.runners.AndroidJUnit4
import com.example.domain.engine.RealVideoAttachment
import com.example.ui.theme.GermanC1Theme
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.annotation.Config

/**
 * The session's video card is collapsed and credited by default: no player (so no network or decode) until the learner asks.
 * The expand click is deliberately not tested here (ExoPlayer under Robolectric); it is an emulator item.
 * UNRUN: no JDK/SDK in this environment.
 */
@RunWith(AndroidJUnit4::class)
@Config(sdk = [34])
class RealVideoAttachmentCardTest {

    @get:Rule
    val compose = createAndroidComposeRule<ComponentActivity>()

    @Test fun collapsedByDefaultShowsCreditAndToggleButNoPlayer() {
        compose.setContent {
            GermanC1Theme {
                RealVideoAttachmentCard(
                    RealVideoAttachment("v1", "Nachrichten in 100 Sekunden", "tagesschau", "https://www.tagesschau.de/x", "https://tagesschau-progressive.ard-mcdn.de/a.mp4")
                )
            }
        }
        compose.onNodeWithTag("session_real_video").assertIsDisplayed()
        compose.onNodeWithText("Originalvideo einblenden").assertIsDisplayed()
        compose.onNodeWithText("Quelle: tagesschau", substring = true).assertIsDisplayed()
        compose.onNodeWithTag("session_real_video_player").assertDoesNotExist()
    }
}
