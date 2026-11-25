package com.example

import androidx.test.core.app.ApplicationProvider
import com.example.data.resource.GermanLearningResource
import com.example.data.resource.GermanResourceFormat
import com.example.data.resource.ResourceOrigin
import com.example.data.resource.VideoTranscriptRepository
import com.example.domain.engine.VideoTranscriptIngestion
import org.json.JSONObject
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner

@RunWith(RobolectricTestRunner::class)
class VideoTranscriptIngestionTest {

    private val sampleVtt = """
        WEBVTT

        00:00:01.000 --> 00:00:04.500
        Der Europäische Rat berät über die neuen Handelszölle.

        00:00:04.500 --> 00:00:08.000
        Die Kommission ist nicht sehr zufrieden mit dem Ergebnis.
    """.trimIndent() + "\n"

    private fun entry(
        review: VideoTranscriptIngestion.ReviewState,
        vtt: String? = sampleVtt
    ) = VideoTranscriptIngestion.CuratedVideoEntry(
        videoId = "vid_test",
        titleDe = "Testvideo",
        sourceName = "Test",
        pageUrl = "https://www.zdfheute.de/politik/ausland/test-100.html",
        review = review,
        relatedSkills = setOf(),
        noticeDe = null,
        captionTrackUrl = "https://example.com/captions.vtt",
        transcriptVtt = vtt
    )

    @Test
    fun `reviewed track is served and parsed into timed cues`() {
        val outcome = VideoTranscriptIngestion.serveForStudy(
            entry(VideoTranscriptIngestion.ReviewState.REVIEWED)
        )
        val served = outcome as VideoTranscriptIngestion.StudyOutcome.Served
        assertEquals(2, served.study.transcript.cues.size)
        assertEquals(1000L, served.study.transcript.cues[0].startMs)
        assertTrue(served.study.transcript.cues[0].text.contains("Europäische Rat"))
        assertEquals("REVIEWED_VIDEO_TRANSCRIPT", served.study.provenance)
    }

    @Test
    fun `auto transcript is never served for study`() {
        val outcome = VideoTranscriptIngestion.serveForStudy(
            entry(VideoTranscriptIngestion.ReviewState.AUTO_FETCHED)
        )
        val refused = outcome as VideoTranscriptIngestion.StudyOutcome.NotServed
        assertTrue(refused.review == VideoTranscriptIngestion.ReviewState.AUTO_FETCHED)
    }

    @Test
    fun `metadata-only entry is not served`() {
        val outcome = VideoTranscriptIngestion.serveForStudy(
            entry(VideoTranscriptIngestion.ReviewState.METADATA_ONLY, vtt = null)
        )
        assertTrue(outcome is VideoTranscriptIngestion.StudyOutcome.NotServed)
    }

    @Test
    fun `reviewed entry without track text never falls back to auto content`() {
        val outcome = VideoTranscriptIngestion.serveForStudy(
            entry(VideoTranscriptIngestion.ReviewState.REVIEWED, vtt = null)
        )
        assertTrue(outcome is VideoTranscriptIngestion.StudyOutcome.NotServed)
    }

    @Test
    fun `url matching ignores query, fragment, case and trailing slash`() {
        val entry = entry(VideoTranscriptIngestion.ReviewState.REVIEWED)
        val candidates = listOf(
            "https://www.zdfheute.de/politik/ausland/test-100.html",
            "https://www.zdfheute.de/politik/ausland/test-100.html?amp=1",
            "https://www.zdfheute.de/POLITIK/AUSLAND/test-100.html/#section",
            "https://www.zdfheute.de/politik/ausland/test-100.html/"
        )
        candidates.forEach { url ->
            assertEquals(entry, VideoTranscriptIngestion.matchEntry(listOf(entry), url))
        }
    }

    @Test
    fun `json round-trip keeps review state and skills`() {
        val json = JSONObject(
            """
            {"videoId":"v1","titleDe":"T","sourceName":"S",
             "pageUrl":"https://x.de/a","review":"reviewed_transcript",
             "relatedSkills":["LISTENING","VOCABULARY"]}
            """.trimIndent()
        )
        val parsed = VideoTranscriptIngestion.CuratedVideoEntry.fromJson(json)
        assertEquals(VideoTranscriptIngestion.ReviewState.REVIEWED, parsed.review)
        assertEquals(2, parsed.relatedSkills.size)
    }

    @Test
    fun `asset bank is well-formed and review states are consistent`() {
        val context = ApplicationProvider.getApplicationContext<android.content.Context>()
        val entries = VideoTranscriptRepository.load(context)
        assertTrue("pilot batch expected", entries.size >= 3)
        assertEquals(entries.size, entries.map { it.videoId }.toSet().size)
        entries.forEach { e ->
            assertTrue("pageUrl must be https: ${e.videoId}", e.pageUrl.startsWith("https://"))
            when (e.review) {
                VideoTranscriptIngestion.ReviewState.REVIEWED ->
                    assertTrue("reviewed entry must embed a track: ${e.videoId}",
                        !e.transcriptVtt.isNullOrBlank())
                VideoTranscriptIngestion.ReviewState.AUTO_FETCHED ->
                    assertTrue("auto entry must keep its raw track for review: ${e.videoId}",
                        !e.transcriptVtt.isNullOrBlank())
                VideoTranscriptIngestion.ReviewState.METADATA_ONLY ->
                    assertTrue("metadata-only entry must not embed a track: ${e.videoId}",
                        e.transcriptVtt == null)
            }
        }
    }

    @Test
    fun `repository matches a live feed resource and reports honest outcome`() {
        val context = ApplicationProvider.getApplicationContext<android.content.Context>()
        val entries = VideoTranscriptRepository.load(context)
        val resource = GermanLearningResource(
            id = "res_test",
            title = entries[0].titleDe,
            sourceName = entries[0].sourceName,
            url = entries[0].pageUrl + "?utm_source=rss",
            format = GermanResourceFormat.VIDEO,
            summaryDe = "Zusammenfassung",
            publishedAt = null,
            relatedSkills = entries[0].relatedSkills,
            accessNoteDe = "Frei zugänglich",
            origin = ResourceOrigin.LIVE_FEED
        )
        val outcome = VideoTranscriptRepository.outcomeFor(context, resource)
        val refused = outcome as VideoTranscriptIngestion.StudyOutcome.NotServed
        assertTrue(refused.review == VideoTranscriptIngestion.ReviewState.METADATA_ONLY)
    }
}
