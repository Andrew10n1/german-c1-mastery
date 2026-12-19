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
import androidx.test.ext.junit.runners.AndroidJUnit4
import androidx.test.platform.app.InstrumentationRegistry
import com.example.MainActivity
import com.example.ui.theme.staticFramesRequestedByTestRunner
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith

/** Clean guest only. Actual public first-open controls, no hidden preferences or real user data. */
@RunWith(AndroidJUnit4::class)
class EditorialFirstOpenDeviceTest {
    @get:Rule val compose = createAndroidComposeRule<MainActivity>()

    @Test fun firstOpenCarriesTheSceneIntoTheSameAppAfterSkippingChoices() {
        fun shown(tag: String) = compose.onAllNodesWithTag(tag).fetchSemanticsNodes().isNotEmpty()
        compose.waitUntil(30_000) { shown("sonare_welcome_start") }
        val dir = InstrumentationRegistry.getInstrumentation().targetContext.cacheDir.resolve("sonare-first-open-witness")
        check(dir.isDirectory || dir.mkdirs())
        fun frame(name: String) {
            val image = compose.onRoot().captureToImage().asAndroidBitmap()
            dir.resolve("$name.png").outputStream().use { assertTrue(image.compress(Bitmap.CompressFormat.PNG, 100, it)) }
        }
        val restore = staticFramesRequestedByTestRunner
        compose.mainClock.autoAdvance = false
        staticFramesRequestedByTestRunner = false
        try {
            val enter = compose.onNodeWithTag("sonare_welcome_start").assertIsDisplayed()
            frame("01-launch-before")
            enter.performClick()
            compose.mainClock.advanceTimeBy(168)
            val skip = compose.onNodeWithTag("flow_skip").assertIsDisplayed()
            val pinned = skip.fetchSemanticsNode().boundsInRoot
            frame("02-entry-mid")
            compose.mainClock.advanceTimeBy(580)
            compose.onNodeWithTag("flow_start").assertIsDisplayed().performClick()
            compose.mainClock.advanceTimeBy(160)
            compose.onNodeWithTag("objektiv_picker").assertIsDisplayed()
            assertEquals(pinned, skip.fetchSemanticsNode().boundsInRoot)
            compose.onNodeWithTag("flow_back").assertIsDisplayed().performClick()
            compose.mainClock.advanceTimeBy(160)
            compose.onNodeWithTag("flow_start").assertIsDisplayed().performClick()
            compose.mainClock.advanceTimeBy(430)
            compose.onNodeWithTag("objektiv_picker").assertIsDisplayed()
            assertEquals(pinned, skip.fetchSemanticsNode().boundsInRoot)
            frame("03-choices")
            skip.performClick()
            compose.mainClock.advanceTimeBy(170)
            frame("04-today-mid")
            compose.mainClock.advanceTimeBy(680)
            compose.onNodeWithTag("nav_session").assertIsDisplayed()
            compose.onNodeWithTag("nav_studio").assertIsDisplayed()
            frame("05-today-settled")
            println("SONARE_FIRST_OPEN_WITNESS=PASS choice_skip=fixed today=real goal=unchanged_by_test")
        } finally {
            staticFramesRequestedByTestRunner = restore
            compose.mainClock.autoAdvance = true
        }
    }
}
