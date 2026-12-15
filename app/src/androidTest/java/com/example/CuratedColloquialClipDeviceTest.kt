package com.example

import android.os.SystemClock
import android.view.ViewGroup
import androidx.compose.ui.platform.ComposeView
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.assertTextContains
import androidx.compose.ui.test.hasTestTag
import androidx.compose.ui.test.hasText
import androidx.compose.ui.test.junit4.createAndroidComposeRule
import androidx.compose.ui.test.onAllNodesWithTag
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollTo
import androidx.test.ext.junit.runners.AndroidJUnit4
import androidx.test.platform.app.InstrumentationRegistry
import com.example.audio.HoerenUmgangClipsLoader
import com.example.audio.PodcastCatalogueLoader
import com.example.ui.screens.PodcastsScreen
import com.example.ui.theme.GermanC1Theme
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith

/** Live evidence on the real catalogue detail route. Decoder progress, not an audibility claim. */
@RunWith(AndroidJUnit4::class)
class CuratedColloquialClipDeviceTest {
    @get:Rule val compose = createAndroidComposeRule<MainActivity>()

    private fun waitFor(tag: String, timeout: Long = 35_000) = compose.waitUntil(timeout) {
        compose.onAllNodesWithTag(tag).fetchSemanticsNodes().isNotEmpty()
    }

    @Test fun publisherStreamSeeksUnlocksExercisesAndStopsAtTheWindowEnd() {
        val context = InstrumentationRegistry.getInstrumentation().targetContext
        val clip = HoerenUmgangClipsLoader.load(context).getOrThrow().clips.single { it.id == "huc_esl_antje_01" }
        val catalogue = PodcastCatalogueLoader.load(context).getOrThrow()
        require(clip.matches(requireNotNull(catalogue.entry(clip.catalogueEntryId))))
        compose.activity.runOnUiThread {
            val view = compose.activity.findViewById<ViewGroup>(android.R.id.content).getChildAt(0) as ComposeView
            view.setContent {
                GermanC1Theme { PodcastsScreen(onBack = {}, catalogue = catalogue, initialEntryId = clip.catalogueEntryId) }
            }
        }
        val play = "huc_clip_${clip.id}_play"
        val first = clip.mc.first()
        val answer = "huc_q_${first.id}_opt_${first.correctIndex}"
        waitFor(play)
        compose.onNodeWithTag(answer).assertDoesNotExist()
        val started = SystemClock.elapsedRealtime()
        compose.onNodeWithTag(play).performScrollTo().assertIsDisplayed().performClick()
        // Must cross start before the source could have reached it by playing from the start of the full episode.
        waitFor(answer, (clip.startSec - 8).toLong() * 1_000)
        val unlocked = SystemClock.elapsedRealtime()
        assertTrue(unlocked - started < clip.startSec * 1_000L)
        compose.onNodeWithTag(answer).performScrollTo().assertIsDisplayed().performClick()
        compose.onNodeWithTag("huc_q_${first.id}_feedback").assertTextContains("Richtig.", substring = true)
        val replay = hasTestTag(play) and hasText("Ausschnitt nochmal hören")
        compose.waitUntil((clip.durationSec + 35).toLong() * 1_000) {
            compose.onAllNodes(replay).fetchSemanticsNodes().isNotEmpty()
        }
        val elapsed = SystemClock.elapsedRealtime() - unlocked
        assertTrue("Replay must return only around the end of the excerpt, not just after start", elapsed >= (clip.durationSec - 20) * 1_000L)
        compose.onNodeWithTag("huc_clip_${clip.id}_error").assertDoesNotExist()
    }
}
