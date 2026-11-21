package com.example

import androidx.test.core.app.ApplicationProvider
import android.content.Context
import com.example.audio.*
import kotlinx.coroutines.runBlocking
import org.junit.Assert.*
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import java.io.File

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [35])
class LocalPodcastAsrContractTest {
    private fun episode(url: String = "https://example.org/episode.mp3") = PodcastEpisodeItem(
        "test", "Publisher", "Episode", url, "", "2:00", "Description is not transcript")

    @Test fun cacheKeyIsStableAndSpecificToAudioUrlAndEngine() {
        val key = PodcastLocalAsrRepository.cacheKey("https://example.org/one.mp3")
        assertEquals(64, key.length)
        assertEquals(key, PodcastLocalAsrRepository.cacheKey("https://example.org/one.mp3"))
        assertNotEquals(key, PodcastLocalAsrRepository.cacheKey("https://example.org/two.mp3"))
        assertTrue(PodcastLocalAsrRepository.ENGINE_VERSION.contains("small-q5_1"))
        assertTrue(PodcastLocalAsrRepository.MODEL_LABEL_DE.contains("190 MB"))
    }
    @Test fun availableDoesNotTreatDescriptionAsTranscriptOrCreateAsr() = runBlocking {
        val repo = PodcastLocalAsrRepository(ApplicationProvider.getApplicationContext())
        assertNull(repo.cached(episode()))
        assertTrue(repo.loadAvailable(episode()).isFailure)
        assertFalse(repo.modelReady)
    }
    @Test fun corruptCacheIsIgnoredWithoutInventingText() {
        val app = ApplicationProvider.getApplicationContext<Context>()
        val root = File(app.filesDir, "podcast-local-asr").apply { mkdirs() }
        File(root, "${PodcastLocalAsrRepository.cacheKey(episode().audioUrl)}.json").writeText("not json")
        assertNull(PodcastLocalAsrRepository(app).cached(episode()))
    }
    @Test fun generatedAndPublisherNoticesStayDistinct() {
        val generated = PublishedTranscript("https://example.org/audio", listOf(PublishedTranscriptCue("Guten Tag", 0, 1000)), "AI_GENERATED", PodcastLocalAsrRepository.NOTICE_DE)
        assertTrue(generated.noticeDe.contains("KI-generiertes"))
        assertTrue(generated.noticeDe.contains("lokal"))
        val published = PublishedTranscript("https://example.org/captions.vtt", generated.cues)
        assertNotEquals(generated.provenance, published.provenance)
        assertFalse(published.noticeDe.contains("KI-generiertes"))
    }
}
