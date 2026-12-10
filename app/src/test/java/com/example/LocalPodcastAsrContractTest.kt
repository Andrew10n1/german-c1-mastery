package com.example

import androidx.test.core.app.ApplicationProvider
import android.content.Context
import com.example.audio.*
import kotlinx.coroutines.runBlocking
import org.junit.Assert.*
import org.junit.Test
import org.junit.runner.RunWith
import com.example.SonareRobolectricTestRunner
import org.robolectric.annotation.Config
import java.io.File

@RunWith(SonareRobolectricTestRunner::class)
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
    @Test fun pcmChunksHaveBoundedSizeAndContinuousOffsets() {
        val accumulator = PcmChunkAccumulator(chunkSize = 3)
        val chunks = buildList {
            listOf(0f, 1f, 2f, 3f, 4f, 5f, 6f).forEach { sample ->
                accumulator.append(sample)?.let(::add)
            }
            accumulator.finish()?.let(::add)
        }
        assertEquals(listOf(0L, 3L, 6L), chunks.map { it.startSample })
        assertEquals(
            listOf(listOf(0f, 1f, 2f), listOf(3f, 4f, 5f), listOf(6f)),
            chunks.map { it.samples.toList() }
        )
        assertEquals(7L, accumulator.samplesEmitted)
    }
    @Test fun transcriptionTimesStayContinuousAcrossAudioChunks() {
        val shifted = offsetTranscriptionSegments(
            listOf(TranscriptionSegment(start = 0.5, end = 1.0, text = "Weiter")),
            startSample = 32_000
        ).single()
        assertEquals(2.5, shifted.start, 0.001)
        assertEquals(3.0, shifted.end, 0.001)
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
