package com.example

import android.content.ContentValues
import android.graphics.Bitmap
import android.provider.MediaStore
import android.view.Choreographer
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.junit4.createAndroidComposeRule
import androidx.compose.ui.test.onAllNodesWithTag
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollTo
import androidx.test.ext.junit.runners.AndroidJUnit4
import androidx.test.platform.app.InstrumentationRegistry
import com.example.audio.NativeSpeedClipsLoader
import java.util.concurrent.CountDownLatch
import java.util.concurrent.TimeUnit
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith

/** Read-only route study against the current product. Do not change account or recording permissions. */
@RunWith(AndroidJUnit4::class)
class SonareAudioJourneyStudyTest {
    @get:Rule val compose = createAndroidComposeRule<MainActivity>()

    private val instrumentation get() = InstrumentationRegistry.getInstrumentation()

    private fun await(tag: String) {
        try {
            compose.waitUntil(30_000) { compose.onAllNodesWithTag(tag).fetchSemanticsNodes().isNotEmpty() }
        } catch (error: androidx.compose.ui.test.ComposeTimeoutException) {
            runCatching { capture("blocked-$tag") }
            throw AssertionError("Route did not expose $tag", error)
        }
    }

    @Test fun fromHeuteToRealSourceListeningAndBack() {
        await("heute_quick_tempo")
        capture("01-heute-entry")
        compose.onNodeWithTag("heute_quick_tempo").performScrollTo().assertIsDisplayed().performClick()
        val library = NativeSpeedClipsLoader.load(instrumentation.targetContext).getOrThrow()
        val top = NativeSpeedClipsLoader.byTempo(library.clips).first()
        val tag = "schnell_hoeren_clip_${top.id}"
        await(tag)
        capture("02-listening-catalogue")
        compose.onNodeWithTag(tag).assertIsDisplayed().performClick()
        await("schnell_hoeren_line")
        capture("03-listen-cue-first-viewport")
        compose.onNodeWithTag("schnell_hoeren_original").performScrollTo().assertIsDisplayed()
        capture("04-listen-controls")
        compose.activityRule.scenario.onActivity { it.onBackPressedDispatcher.onBackPressed() }
        capture("05-listen-back")
    }

    @Test fun fromHeuteToSourcedSpeakingChoicesAndFirstReply() {
        await("nav_studio")
        compose.onNodeWithTag("nav_studio").performClick()
        await("studio_start_speaking")
        capture("06-studio-first-viewport")
        compose.onNodeWithTag("studio_start_speaking").performScrollTo().assertIsDisplayed().performClick()
        await("speak_lebenstage_btn")
        capture("07-sprechen-first-viewport")
        compose.onNodeWithTag("speak_bundestag_btn").performScrollTo().assertIsDisplayed()
        capture("08-speaking-source-choices")
        compose.onNodeWithTag("speak_bundestag_btn").performClick()
        await("bundestag-text")
        capture("09-bundestag-first-viewport")
        compose.activityRule.scenario.onActivity { it.onBackPressedDispatcher.onBackPressed() }
        await("speak_lebenstage_btn")
        compose.onNodeWithTag("speak_lebenstage_btn").performScrollTo().performClick()
        await("lebenstag_day_schicht")
        capture("10-lebenstage-first-viewport")
        compose.onNodeWithTag("lebenstag_day_schicht").performScrollTo().performClick()
        await("lebenstag_task_text")
        capture("11-scene-first-viewport")
        compose.onNodeWithTag("lebenstag_task_text").performScrollTo().assertIsDisplayed()
        capture("12-scene-reply-entry")
        compose.activityRule.scenario.onActivity { it.onBackPressedDispatcher.onBackPressed() }
        capture("13-speaking-back")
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
        android.os.SystemClock.sleep(400)
        val bitmap = requireNotNull(instrumentation.uiAutomation.takeScreenshot())
        try {
            val resolver = instrumentation.targetContext.contentResolver
            val uri = requireNotNull(resolver.insert(MediaStore.Downloads.EXTERNAL_CONTENT_URI, ContentValues().apply {
                put(MediaStore.MediaColumns.DISPLAY_NAME, "$name.png")
                put(MediaStore.MediaColumns.MIME_TYPE, "image/png")
                put(MediaStore.MediaColumns.RELATIVE_PATH, "Download/sonare-audio-journey-study/")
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
