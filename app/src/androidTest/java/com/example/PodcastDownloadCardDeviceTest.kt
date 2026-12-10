package com.example

import androidx.activity.ComponentActivity
import androidx.compose.runtime.mutableStateOf
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.asAndroidBitmap
import androidx.compose.ui.test.captureToImage
import androidx.compose.ui.test.junit4.createAndroidComposeRule
import androidx.compose.ui.test.onNodeWithTag
import androidx.test.ext.junit.runners.AndroidJUnit4
import com.example.audio.PodcastCatalogueEntry
import com.example.audio.PodcastEpisodeItem
import com.example.audio.PodcastMediaKind
import com.example.audio.PodcastOfflineStore
import com.example.audio.PodcastTranscriptStatus
import com.example.audio.PodcastVerification
import com.example.ui.screens.OfflineDownloadCard
import com.example.ui.theme.GermanC1Theme
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith

/**
 * Emulator pixel check for the "Für unterwegs" download card (10 Dec 2026): renders the
 * card in its two reachable-without-network states on a real Android runtime and asserts
 * the pixels actually change between them. Evidence label: emulator, not physical hardware.
 */
@RunWith(AndroidJUnit4::class)
class PodcastDownloadCardDeviceTest {

    @get:Rule
    val composeRule = createAndroidComposeRule<ComponentActivity>()

    private val entry = PodcastCatalogueEntry(
        id = "e1", showId = "s1", title = "Folge", publisher = "P", language = "de",
        durationSec = 3000, audioBytes = 30_000_000L,
        licenseName = "Alle Rechte vorbehalten", licenseUrl = null,
        attributionDe = "Folge, P. Quelle: https://example.org/folge",
        verification = PodcastVerification.RSS_STREAM,
        verificationNoteDe = "Aus dem RSS-Feed des Anbieters.",
        verifiedOn = null, mediaKind = PodcastMediaKind.AUDIO,
        audioUrl = "https://example.org/folge.mp3", pageUrl = "https://example.org/folge",
        publishedOn = "2026-12-01", topicDe = null,
        transcript = PodcastTranscriptStatus.NONE, transcriptUrl = null, transcriptMimeType = null,
        levelNoteDe = "C1, Einschätzung.", warningDe = null
    )
    private val episode = PodcastEpisodeItem(
        feedId = "s1", sourceName = "Show", title = "Folge", audioUrl = "https://example.org/folge.mp3",
        pubDate = "", durationLabel = "50:00", summaryDe = ""
    )

    private fun pixelsOf(image: ImageBitmap): IntArray {
        val bitmap = image.asAndroidBitmap()
        val pixels = IntArray(bitmap.width * bitmap.height)
        bitmap.getPixels(pixels, 0, bitmap.width, 0, 0, bitmap.width, bitmap.height)
        return pixels
    }

    private fun distinctColors(image: ImageBitmap): Int = pixelsOf(image).toHashSet().size

    @Test
    fun downloadCardPixelStates() {
        val offlineCopy = mutableStateOf<PodcastOfflineStore.OfflineEpisode?>(null)
        composeRule.setContent {
            GermanC1Theme { OfflineDownloadCard(entry, episode, offlineCopy, workState = null, canDownload = true) }
        }
        composeRule.waitForIdle()

        // State 1: not downloaded - Wi-Fi cost note + download button, no badge.
        composeRule.onNodeWithTag("podcast_offline_cost").assertExists()
        composeRule.onNodeWithTag("podcast_offline_ready").assertDoesNotExist()
        val idle = composeRule.onNodeWithTag("podcast_offline_card").captureToImage()
        assertTrue("card renders blank", distinctColors(idle) > 8)

        // State 2: downloaded - badge + delete button.
        composeRule.runOnIdle {
            offlineCopy.value = PodcastOfflineStore.OfflineEpisode(
                key = "k1", audioUrl = episode.audioUrl, title = episode.title,
                sourceName = episode.sourceName, bytes = 30_000_000L, downloadedAtEpochSec = 1L
            )
        }
        composeRule.waitForIdle()
        composeRule.onNodeWithTag("podcast_offline_ready").assertExists()
        composeRule.onNodeWithTag("podcast_offline_delete").assertExists()
        composeRule.onNodeWithTag("podcast_offline_cost").assertDoesNotExist()
        val ready = composeRule.onNodeWithTag("podcast_offline_card").captureToImage()
        assertTrue("downloaded card renders blank", distinctColors(ready) > 8)

        assertTrue("card pixels did not change between states",
            !pixelsOf(idle).contentEquals(pixelsOf(ready)))
    }
}
