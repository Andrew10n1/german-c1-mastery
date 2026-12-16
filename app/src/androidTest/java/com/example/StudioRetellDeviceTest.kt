package com.example

import android.Manifest
import android.content.ContentValues
import android.graphics.Bitmap
import android.os.SystemClock
import android.provider.MediaStore
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.hasTestTag
import androidx.compose.ui.test.hasText
import androidx.compose.ui.test.junit4.createAndroidComposeRule
import androidx.compose.ui.test.onAllNodesWithTag
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollTo
import androidx.test.ext.junit.runners.AndroidJUnit4
import androidx.test.platform.app.InstrumentationRegistry
import com.example.data.settings.ContentPrefs
import com.example.data.settings.contentDataStore
import androidx.datastore.preferences.core.edit
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.runBlocking
import kotlinx.coroutines.withTimeout
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import java.io.File

/** Emulator UI, actual microphone/decoder plumbing; not proof of audible audio or intelligible speech. */
@RunWith(AndroidJUnit4::class)
class StudioRetellDeviceTest {
    @get:Rule val compose = createAndroidComposeRule<MainActivity>()

    private fun waitTag(tag: String) = compose.waitUntil(35_000) {
        compose.onAllNodesWithTag(tag).fetchSemanticsNodes().isNotEmpty()
    }

    private fun waitText(tag: String, text: String) = compose.waitUntil(30_000) {
        compose.onAllNodes(hasTestTag(tag) and hasText(text)).fetchSemanticsNodes().isNotEmpty()
    }

    private fun press(tag: String) = compose.onNodeWithTag(tag).performScrollTo().assertIsDisplayed().performClick()

    @Test fun sourceTwoRealTakesReplayCollapsedTextAndCleanup() {
        val app = InstrumentationRegistry.getInstrumentation().targetContext
        val priorConsent = runBlocking { withTimeout(10_000) { app.contentDataStore.data.first()[ContentPrefs.VOICE_RECORDING_CONSENT] } }
        try { exercise() } catch (error: Throwable) {
            runCatching { capture("studio-retell-failure") }
            throw error
        } finally {
            // The probe grants voice-recording consent through the real UI. Restore the prior
            // value so the broad instrumented suite that reuses this emulator still sees its
            // expected consent gate (16 Dec 2026: run 49682796534 timed out downstream without this).
            runBlocking { withTimeout(10_000) {
                app.contentDataStore.edit {
                    if (priorConsent == null) it.remove(ContentPrefs.VOICE_RECORDING_CONSENT)
                    else it[ContentPrefs.VOICE_RECORDING_CONSENT] = priorConsent
                }
            } }
        }
    }

    private fun exercise() {
        val instrumentation = InstrumentationRegistry.getInstrumentation()
        val app = instrumentation.targetContext
        instrumentation.uiAutomation.grantRuntimePermission(app.packageName, Manifest.permission.RECORD_AUDIO)
        // This focused run boots a genuinely fresh emulator, before the broad walk's onboarding.
        // Drive visible controls, not a preference bypass.
        compose.waitUntil(60_000) {
            val dock = compose.onAllNodesWithTag("nav_studio").fetchSemanticsNodes().isNotEmpty()
            if (!dock) {
                for (label in listOf("Sonare öffnen", "Später")) {
                    if (compose.onAllNodes(hasText(label)).fetchSemanticsNodes().isNotEmpty()) {
                        compose.onNodeWithText(label).assertIsDisplayed().performClick()
                        break
                    }
                }
            }
            dock
        }
        compose.onNodeWithTag("nav_studio").performClick()
        waitTag("studio_tool_retell")
        press("studio_tool_retell")
        waitTag("studio_retell_source")
        compose.onNodeWithTag("studio_retell_take_1").assertDoesNotExist()
        compose.onNodeWithTag("studio_retell_text").assertDoesNotExist()
        press("studio_retell_source")
        waitText("studio_retell_source", "Pause")
        // Confirm that the bounded source returns to its replay control without a second click.
        waitText("studio_retell_source", "Stelle anhören")
        if (compose.onAllNodes(hasTestTag("studio_retell_record") and hasText("Sprachaufnahme erlauben")).fetchSemanticsNodes().isNotEmpty()) {
            press("studio_retell_record")
        }
        for (number in 1..2) {
            waitText("studio_retell_record", if (number == 1) "Antwort aufnehmen" else "Neue Antwort aufnehmen")
            press("studio_retell_record")
            waitText("studio_retell_record", "Aufnahme stoppen")
            SystemClock.sleep(2200)
            press("studio_retell_record")
            waitTag("studio_retell_take_$number")
        }
        val folder = File(app.cacheDir, "studio-retell")
        assertEquals(2, folder.listFiles()?.count { it.length() > 0 })
        compose.onNodeWithTag("studio_retell_text").assertDoesNotExist()
        capture("studio-retell-two-takes")
        for (number in 1..2) {
            val tag = "studio_retell_take_$number"
            press(tag)
            waitText(tag, "Versuch $number stoppen")
            waitText(tag, "Versuch $number")
        }
        press("studio_retell_text_toggle")
        waitTag("studio_retell_text")
        press("studio_retell_text_toggle")
        compose.onNodeWithTag("studio_retell_text").assertDoesNotExist()
        compose.onNodeWithTag("studio_retell_error").assertDoesNotExist()
        compose.onNodeWithTag("studio_retell_finish").performClick()
        waitTag("studio_tool_retell")
        compose.waitUntil(10_000) { folder.listFiles().isNullOrEmpty() }
    }

    private fun capture(name: String) {
        val instr = InstrumentationRegistry.getInstrumentation()
        compose.waitForIdle()
        val bitmap = requireNotNull(instr.uiAutomation.takeScreenshot())
        try {
            val resolver = instr.targetContext.contentResolver
            val uri = requireNotNull(resolver.insert(MediaStore.Downloads.EXTERNAL_CONTENT_URI, ContentValues().apply {
                put(MediaStore.MediaColumns.DISPLAY_NAME, "$name.png")
                put(MediaStore.MediaColumns.MIME_TYPE, "image/png")
                put(MediaStore.MediaColumns.RELATIVE_PATH, "Download/sonare-studio-retell-evidence/")
            }))
            requireNotNull(resolver.openOutputStream(uri)).use { assertTrue(bitmap.compress(Bitmap.CompressFormat.PNG, 100, it)) }
        } finally {
            bitmap.recycle()
        }
    }
}
