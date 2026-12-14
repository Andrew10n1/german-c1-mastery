package com.example

import android.content.ContentValues
import android.graphics.Bitmap
import android.provider.MediaStore
import android.view.Choreographer
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.assertTextContains
import androidx.compose.ui.test.junit4.createAndroidComposeRule
import androidx.compose.ui.test.onAllNodesWithTag
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollTo
import androidx.test.ext.junit.runners.AndroidJUnit4
import androidx.test.platform.app.InstrumentationRegistry
import java.util.concurrent.CountDownLatch
import java.util.concurrent.TimeUnit
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith

/** MainActivity route evidence for the UI handoff; run only on a clean disposable emulator. */
@RunWith(AndroidJUnit4::class)
class SonareUiHandoffDeviceTest {
    @get:Rule val compose = createAndroidComposeRule<MainActivity>()

    private val instrumentation get() = InstrumentationRegistry.getInstrumentation()

    private fun await(tag: String) = compose.waitUntil(30_000) {
        compose.onAllNodesWithTag(tag).fetchSemanticsNodes().isNotEmpty()
    }

    private fun openProfileSettings() {
        await("heute_action_profil")
        compose.onNodeWithTag("heute_action_profil").performScrollTo().performClick()
        await("archive_settings_toggle")
        compose.onNodeWithTag("archive_settings_toggle").performScrollTo().performClick()
    }

    @Test fun studioOpensTheActualShortSpeakingHeader() {
        await("nav_studio")
        compose.onNodeWithTag("nav_studio").performClick()
        await("studio_start_speaking")
        compose.onNodeWithTag("studio_start_speaking").performScrollTo().performClick()
        await("speak_hero_subtitle")
        compose.onNodeWithText("Sag es auf Deutsch.").assertIsDisplayed()
        compose.onNodeWithTag("speak_hero_subtitle").assertIsDisplayed()
            .assertTextContains("Wähle ein Thema, tippe das Mikrofon, sprich frei.")
        capture("ui3-sprechen-header")
        compose.onNodeWithTag("speak_back_btn").performClick()
        await("studio_header")
    }

    @Test fun profileShowsFsrsDetailsOnlyOnRequest() {
        openProfileSettings()
        await("fsrs_status_details_toggle")
        val toggle = compose.onNodeWithTag("fsrs_status_details_toggle")
        toggle.performScrollTo().assertIsDisplayed().assertTextContains("Details")
        compose.onNodeWithTag("fsrs_status_headline").assertExists()
        compose.onNodeWithTag("fsrs_status_reviews").assertExists()
        compose.onNodeWithTag("fsrs_status_active").assertDoesNotExist()
        compose.onNodeWithTag("fsrs_status_last_run").assertDoesNotExist()
        compose.onNodeWithTag("fsrs_status_held_out").assertDoesNotExist()
        capture("ui3-fsrs-collapsed")

        toggle.performClick().assertTextContains("Details ausblenden")
        compose.onNodeWithTag("fsrs_status_active").performScrollTo().assertIsDisplayed()
            .assertTextContains("Aktive Werte", substring = true)
        compose.onNodeWithTag("fsrs_status_last_run").performScrollTo().assertIsDisplayed()
        capture("ui3-fsrs-expanded")

        toggle.performScrollTo().performClick().assertTextContains("Details")
        compose.onNodeWithTag("fsrs_status_active").assertDoesNotExist()
        compose.onNodeWithTag("fsrs_status_last_run").assertDoesNotExist()
        compose.onNodeWithTag("fsrs_status_held_out").assertDoesNotExist()
        capture("ui3-fsrs-recollapsed")
    }

    private fun capture(name: String) {
        compose.waitForIdle()
        val painted = CountDownLatch(1)
        instrumentation.runOnMainSync {
            val frames = Choreographer.getInstance()
            frames.postFrameCallback { frames.postFrameCallback { painted.countDown() } }
        }
        assertTrue("No settled Android frames for $name", painted.await(4, TimeUnit.SECONDS))
        instrumentation.uiAutomation.waitForIdle(250, 3_000)
        val bitmap = requireNotNull(instrumentation.uiAutomation.takeScreenshot())
        try {
            val resolver = instrumentation.targetContext.contentResolver
            val uri = requireNotNull(resolver.insert(MediaStore.Downloads.EXTERNAL_CONTENT_URI, ContentValues().apply {
                put(MediaStore.MediaColumns.DISPLAY_NAME, "$name.png")
                put(MediaStore.MediaColumns.MIME_TYPE, "image/png")
                put(MediaStore.MediaColumns.RELATIVE_PATH, "Download/sonare-ui-handoff-evidence/")
                put(MediaStore.MediaColumns.IS_PENDING, 1)
            }))
            try {
                requireNotNull(resolver.openOutputStream(uri)).use {
                    assertTrue("PNG encoding failed for $name", bitmap.compress(Bitmap.CompressFormat.PNG, 100, it))
                }
                resolver.update(uri, ContentValues().apply { put(MediaStore.MediaColumns.IS_PENDING, 0) }, null, null)
            } catch (error: Throwable) {
                resolver.delete(uri, null, null)
                throw error
            }
        } finally {
            bitmap.recycle()
        }
    }
}
