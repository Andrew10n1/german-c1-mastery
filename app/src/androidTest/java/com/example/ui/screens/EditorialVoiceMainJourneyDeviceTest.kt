package com.example.ui.screens

import android.graphics.Bitmap
import androidx.compose.ui.graphics.asAndroidBitmap
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.captureToImage
import androidx.compose.ui.test.junit4.createAndroidComposeRule
import androidx.compose.ui.test.onAllNodesWithTag
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onRoot
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollTo
import androidx.test.ext.junit.runners.AndroidJUnit4
import androidx.test.platform.app.InstrumentationRegistry
import com.example.MainActivity
import com.example.ui.theme.staticFramesRequestedByTestRunner
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith

/** Real Speaking room and offline presentation preparation; no mic action or voice service. */
@RunWith(AndroidJUnit4::class)
class EditorialVoiceMainJourneyDeviceTest {
    @get:Rule val compose = createAndroidComposeRule<MainActivity>()

    @Test fun openSpeakingPresentationPreparationAndReturnWithoutRecording() {
        fun has(tag: String) = compose.onAllNodesWithTag(tag).fetchSemanticsNodes().isNotEmpty()
        fun await(tag: String) = compose.waitUntil(20_000) { has(tag) }
        compose.waitUntil(30_000) { has("nav_session") || has("sonare_welcome_start") || has("flow_skip") }
        if (has("sonare_welcome_start")) {
            compose.onNodeWithTag("sonare_welcome_start").performScrollTo().performClick()
            compose.waitUntil(20_000) { has("nav_session") || has("flow_skip") }
        }
        if (has("flow_skip")) compose.onNodeWithTag("flow_skip").performClick()
        await("nav_studio")
        val restore = staticFramesRequestedByTestRunner
        val dir = InstrumentationRegistry.getInstrumentation().targetContext.cacheDir.resolve("sonare-speaking-room-witness")
        check(dir.isDirectory || dir.mkdirs())
        fun shot(name: String) {
            val image = compose.onRoot().captureToImage().asAndroidBitmap()
            dir.resolve("$name.png").outputStream().use { assertTrue(image.compress(Bitmap.CompressFormat.PNG,100,it)) }
        }
        compose.onNodeWithTag("nav_studio").performClick()
        await("studio_start_speaking")
        compose.onNodeWithTag("studio_start_speaking").performScrollTo().performClick()
        await("speak_vortrag_btn")
        compose.mainClock.autoAdvance = false
        staticFramesRequestedByTestRunner = false
        try {
            compose.onNodeWithTag("speak_vortrag_btn").performScrollTo().assertIsDisplayed()
            shot("01-speaking-before")
            compose.onNodeWithTag("speak_vortrag_btn").performClick()
            compose.mainClock.advanceTimeBy(120)
            compose.onNodeWithTag("s1v_back_btn").assertIsDisplayed()
            shot("02-presentation-camera-mid")
            compose.mainClock.advanceTimeBy(510)
            compose.waitUntil(20_000) {
                compose.mainClock.advanceTimeBy(32)
                has("s1v_list")
            }
            // The first actual local prompt row is used, never an assessment or record action.
            val topics = compose.onAllNodesWithTag("skill_picker_entry")
            topics[0].performScrollTo().performClick()
            compose.mainClock.advanceTimeBy(120)
            compose.onNodeWithTag("s1v_stimulus").assertIsDisplayed()
            shot("03-prep-mid")
            compose.mainClock.advanceTimeBy(500)
            shot("04-prep")
            compose.onNodeWithTag("s1v_back_btn").performClick()
            compose.mainClock.advanceTimeBy(530)
            compose.onNodeWithTag("s1v_back_btn").performClick()
            compose.mainClock.advanceTimeBy(530)
            compose.onNodeWithTag("speak_vortrag_btn").assertIsDisplayed()
            println("SONARE_VOICE_ROOM_WITNESS=PASS presentation=real return=hub recording=not_requested")
        } finally {
            staticFramesRequestedByTestRunner = restore
            compose.mainClock.autoAdvance = true
        }
    }
}
