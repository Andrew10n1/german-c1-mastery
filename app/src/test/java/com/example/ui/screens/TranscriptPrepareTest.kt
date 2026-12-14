package com.example.ui.screens

import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.material3.Text
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.test.core.app.ApplicationProvider
import androidx.work.NetworkType
import androidx.work.WorkInfo
import com.example.audio.PodcastEpisodeItem
import com.example.audio.PodcastLocalAsrRepository
import com.example.audio.PublishedTranscript
import com.example.audio.PublishedTranscriptCue
import com.example.audio.TranscriptCache
import com.example.work.PodcastTranscriptWorker
import com.example.work.WhisperPrefetchWorker
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import com.example.SonareRobolectricTestRunner
import org.robolectric.annotation.Config
import java.io.File

@RunWith(SonareRobolectricTestRunner::class)
@Config(sdk = [35])
class TranscriptPrepareTest {
    @get:Rule val compose = createComposeRule()

    private val episode = PodcastEpisodeItem(
        "feed", "Quelle", "Folge 1", "https://example.org/a.mp3", "", "45:00", "", sourceUrl = "https://example.org/page"
    )

    @Test fun oldQueuedWhisperWorkerHasNoModelDownloadConsent() {
        assertFalse(WhisperPrefetchWorker.hasDownloadRequest(androidx.work.Data.EMPTY))
        assertTrue(WhisperPrefetchWorker.hasDownloadRequest(WhisperPrefetchWorker.explicitDownloadInput()))
    }

    @Test fun whisperDownloadRequiresUnmeteredWifiAndIsSeparateFromEpisodeWork() {
        assertFalse(PodcastLocalAsrRepository.permitsModelDownload(wifi = false, unmetered = false))
        assertFalse(PodcastLocalAsrRepository.permitsModelDownload(wifi = false, unmetered = true))
        assertFalse(PodcastLocalAsrRepository.permitsModelDownload(wifi = true, unmetered = false))
        assertTrue(PodcastLocalAsrRepository.permitsModelDownload(wifi = true, unmetered = true))
        assertTrue(PodcastTranscriptWorker.requiredModelError(ready = false)!!.contains("190 MB"))
        assertNull(PodcastTranscriptWorker.requiredModelError(ready = true))
    }

    @Test fun workerConstraintsFollowTheOptions() {
        val wifi = PodcastTranscriptWorker.constraints(wifiOnly = true, chargingOnly = true)
        assertEquals(NetworkType.UNMETERED, wifi.requiredNetworkType)
        assertTrue(wifi.requiresCharging())
        val any = PodcastTranscriptWorker.constraints(wifiOnly = false, chargingOnly = false)
        assertEquals(NetworkType.CONNECTED, any.requiredNetworkType)
        assertFalse(any.requiresCharging())
    }

    @Test fun workerInputRoundTripsTheEpisode() {
        val back = PodcastTranscriptWorker.episodeFromData(PodcastTranscriptWorker.inputData(episode))!!
        assertEquals(episode.audioUrl, back.audioUrl)
        assertEquals(episode.title, back.title)
        assertEquals(episode.sourceUrl, back.sourceUrl)
        assertNull(back.transcriptUrl)
        assertNull(PodcastTranscriptWorker.episodeFromData(androidx.work.Data.EMPTY))
    }

    @Test fun uniqueNamePerEpisode() {
        assertEquals(PodcastTranscriptWorker.uniqueName("a"), PodcastTranscriptWorker.uniqueName("a"))
        assertFalse(PodcastTranscriptWorker.uniqueName("a") == PodcastTranscriptWorker.uniqueName("b"))
    }

    @Test fun uiStateMapping() {
        assertEquals(PrepareUi.Idle(null), prepareUiOf(null, null, null, null, null, false))
        assertEquals(PrepareUi.Idle(0.4f), prepareUiOf(WorkInfo.State.CANCELLED, null, null, null, 0.4f, true))
        assertEquals(PrepareUi.Waiting, prepareUiOf(WorkInfo.State.ENQUEUED, null, null, null, null, false))
        assertEquals(PrepareUi.Running("TRANSCRIBING", 0.25f), prepareUiOf(WorkInfo.State.RUNNING, "TRANSCRIBING", 0.25f, null, null, false))
        assertEquals(PrepareUi.Running("AUDIO_DOWNLOAD", null), prepareUiOf(WorkInfo.State.RUNNING, "AUDIO_DOWNLOAD", -1f, null, null, false))
        // A stale SUCCEEDED from an earlier session must not auto-open (and so never auto-start) anything.
        assertEquals(PrepareUi.Idle(null), prepareUiOf(WorkInfo.State.SUCCEEDED, null, null, null, null, false))
        assertEquals(PrepareUi.Done, prepareUiOf(WorkInfo.State.SUCCEEDED, null, null, null, null, true))
        assertTrue(prepareUiOf(WorkInfo.State.FAILED, null, null, "Kein Platz", null, true) is PrepareUi.Failed)
        assertEquals("Transkribiert: 25 %", prepareStatusDe(PrepareUi.Running("TRANSCRIBING", 0.25f)))
        assertTrue(prepareStatusDe(PrepareUi.Idle(0.5f))!!.contains("50 %"))
    }

    @Test fun sectionShowsExplicitButtonAndOptionsAndNeverStartsByItself() {
        compose.setContent { TranscriptPrepareSection(episode, enabled = true, onFinished = {}) }
        compose.onNodeWithTag("podcast_transcript_prepare").assertIsDisplayed()
        compose.onNodeWithTag("podcast_transcript_wifi_only", useUnmergedTree = true).assertIsDisplayed()
        compose.onNodeWithTag("podcast_transcript_charging_only", useUnmergedTree = true).assertIsDisplayed()
        compose.onNodeWithTag("podcast_transcript_prepare_start", useUnmergedTree = true).assertIsDisplayed()
        // Nothing was enqueued by merely composing: no progress, no cancel.
        compose.onNodeWithTag("podcast_transcript_prepare_cancel").assertDoesNotExist()
        compose.onNodeWithTag("podcast_transcript_prepare_progress").assertDoesNotExist()
    }

    @Test fun machineTranscriptGetsNoExerciseOrWordSlotButPublisherOneDoes() {
        val cues = listOf(PublishedTranscriptCue("Heute sprechen wir darüber, wie Forschung den Körper versteht.", 0L, 4_000L))
        val machine = PublishedTranscript("https://example.org/a", cues, "AI_GENERATED", PodcastLocalAsrRepository.NOTICE_DE)
        compose.setContent {
            podcastTranscriptExtras { _, _ -> }(machine)
            androidx.compose.foundation.layout.Box(Modifier.testTag("marker")) { Text("x") }
        }
        compose.onNodeWithTag("podcast_transcript_words").assertDoesNotExist()
        compose.onNodeWithTag("podcast_transcript_exercises").assertDoesNotExist()
        compose.onNodeWithTag("marker").assertIsDisplayed()
    }

    @Test fun finishedTranscriptIsReusedFromDiskAsLabelledMachineText() {
        val app = ApplicationProvider.getApplicationContext<android.content.Context>()
        val root = File(app.filesDir, "podcast-local-asr").apply { mkdirs() }
        val cues = listOf(PublishedTranscriptCue("Guten Tag", 0, 1000))
        assertTrue(TranscriptCache(root, PodcastLocalAsrRepository.ENGINE_VERSION).put(episode.audioUrl, cues))
        val repo = PodcastLocalAsrRepository(app)
        val cached = repo.cached(episode)
        assertNotNull(cached)
        assertEquals("AI_GENERATED", cached!!.provenance)
        assertEquals(PodcastLocalAsrRepository.NOTICE_DE, cached.noticeDe)
        assertEquals(cues, cached.cues)
        assertNull(repo.resumableFraction(episode.audioUrl))
    }
}
