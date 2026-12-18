package com.example.ui.screens

import android.graphics.Bitmap
import androidx.compose.ui.graphics.asAndroidBitmap
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.captureToImage
import androidx.compose.ui.test.junit4.createAndroidComposeRule
import androidx.compose.ui.test.onAllNodesWithTag
import androidx.compose.ui.test.onAllNodesWithText
import androidx.compose.ui.test.performScrollTo
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.onRoot
import androidx.compose.ui.test.performClick
import androidx.test.ext.junit.runners.AndroidJUnit4
import androidx.test.platform.app.InstrumentationRegistry
import com.example.MainActivity
import com.example.ui.theme.staticFramesRequestedByTestRunner
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith

/** Actual MainActivity/dock routes. Use only on a pristine, deny-egress instrumentation guest. */
@RunWith(AndroidJUnit4::class)
class EditorialCityMainJourneyDeviceTest {
    @get:Rule val compose = createAndroidComposeRule<MainActivity>()

    @Test fun dockStaysFixedAcrossRealRoomsAndProfileUsesTheSameCity() {
        val beforeStatic = staticFramesRequestedByTestRunner
        val tags = listOf("nav_session", "nav_explore", "nav_studio", "nav_library")
        val dir = InstrumentationRegistry.getInstrumentation().targetContext.cacheDir.resolve("sonare-city-room-witness")
        check(dir.isDirectory || dir.mkdirs())
        fun dockBounds() = tags.map { compose.onNodeWithTag(it).assertIsDisplayed().fetchSemanticsNode().boundsInRoot }
        fun frame(name: String): Bitmap {
            val shot = compose.onRoot().captureToImage().asAndroidBitmap()
            dir.resolve("$name.png").outputStream().use { assertTrue(shot.compress(Bitmap.CompressFormat.PNG, 100, it)) }
            return shot
        }
        // Use first-run UI, not hidden preference injection. Fresh guests genuinely show these routes.
        fun has(tag: String) = compose.onAllNodesWithTag(tag).fetchSemanticsNodes().isNotEmpty()
        compose.waitUntil(30_000) { has("nav_session") || has("sonare_welcome_start") || has("flow_skip") }
        if (has("sonare_welcome_start")) {
            compose.onNodeWithTag("sonare_welcome_start").performScrollTo().performClick()
            compose.waitUntil(20_000) { has("nav_session") || has("flow_skip") }
        }
        if (has("flow_skip")) compose.onNodeWithTag("flow_skip").performClick()
        compose.waitUntil(20_000) { has("nav_session") }
        compose.mainClock.autoAdvance = false
        staticFramesRequestedByTestRunner = false
        try {
            val fixed = dockBounds()
            val today = frame("00-heute")
            compose.onNodeWithTag("nav_explore").performClick()
            compose.mainClock.advanceTimeBy(168)
            assertEquals(fixed, dockBounds())
            val moving = frame("01-heute-entdecken-mid")
            assertFalse(today.sameAs(moving))
            compose.mainClock.advanceTimeBy(620)
            compose.onNodeWithTag("explore_search_toggle").assertIsDisplayed()
            assertEquals(fixed, dockBounds())
            val explore = frame("02-entdecken")
            assertFalse(moving.sameAs(explore))
            compose.onNodeWithTag("nav_studio").performClick()
            compose.mainClock.advanceTimeBy(172)
            frame("03-entdecken-studio-mid")
            compose.mainClock.advanceTimeBy(620)
            compose.onNodeWithTag("studio_header").assertIsDisplayed()
            assertEquals(fixed, dockBounds())
            frame("04-studio")
            compose.onNodeWithTag("studio_tool_profile").performClick()
            compose.mainClock.advanceTimeBy(600)
            compose.onNodeWithText("Dein Profil.").assertIsDisplayed()
            compose.onNodeWithTag("sonare_city_world_window").assertIsDisplayed()
            frame("05-profil")
            val settings = compose.onNodeWithTag("archive_settings_toggle")
            settings.performScrollTo()
            settings.performClick()
            compose.mainClock.advanceTimeBy(380)
            assertTrue(compose.onAllNodesWithText("Optionaler Lernkontext").fetchSemanticsNodes().isNotEmpty())
            compose.onNodeWithText("Optionaler Lernkontext").performScrollTo().assertIsDisplayed()
            frame("05b-profil-settings-open")
            settings.performScrollTo()
            settings.performClick()
            compose.mainClock.advanceTimeBy(380)
            assertTrue(compose.onAllNodesWithText("Optionaler Lernkontext").fetchSemanticsNodes().isEmpty())
            compose.onNodeWithTag("nav_library").performClick()
            compose.mainClock.advanceTimeBy(650)
            compose.onNodeWithText("Fundstücke").assertIsDisplayed()
            assertEquals(fixed, dockBounds())
            frame("06-bibliothek")
            println("SONARE_CITY_MAIN_WITNESS=PASS dock=fixed roots=4 ordinary_profile_settings=open_close")
        } finally {
            staticFramesRequestedByTestRunner = beforeStatic
            compose.mainClock.autoAdvance = true
        }
    }
}
