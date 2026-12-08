package com.example.data.resource

import com.example.audio.PodcastEpisodeItem
import com.example.domain.engine.DailyBeatType
import com.example.domain.engine.DailySessionBeat
import com.example.domain.engine.RealVideoAttachment
import com.example.domain.model.C1Pillar
import com.example.domain.model.C1SkillDomain
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test

/** Real media in the daily session (8 Dec 2026): pool selection and offline degradation. UNRUN: no JDK/SDK here. */
class LiveVideoPoolTest {

    private val permitted = "https://tagesschau-progressive.ard-mcdn.de/2026/12/08/clip.mp4"
    private val permitted2 = "https://podfileszdf-a.akamaihd.net/zdf/clip2.mp4"

    private fun video(url: String, id: String = url) =
        RealVideoAttachment(id, "Titel $id", "tagesschau", "https://www.tagesschau.de/x", url)

    @Before fun setUp() = LiveVideoPool.clear()

    @After fun tearDown() = LiveVideoPool.clear()

    @Test fun emptyPoolOffersNothingSoTheSessionIsUnchangedOffline() {
        assertNull(LiveVideoPool.attachmentFor(setOf(C1SkillDomain.LISTENING), 3))
    }

    @Test fun offersVideoOnlyOnListeningFocusDays() {
        LiveVideoPool.update(listOf(video(permitted)))
        assertNotNull(LiveVideoPool.attachmentFor(setOf(C1SkillDomain.LISTENING, C1SkillDomain.TRANSFER), 0))
        assertNull(LiveVideoPool.attachmentFor(setOf(C1SkillDomain.READING, C1SkillDomain.VOCABULARY), 0))
        assertNull(LiveVideoPool.attachmentFor(emptySet(), 0))
    }

    @Test fun rejectsUrlsTheVideoPolicyDoesNotPermit() {
        LiveVideoPool.update(
            listOf(
                video("http://tagesschau-progressive.ard-mcdn.de/clip.mp4"),
                video("https://evil.example.com/clip.mp4"),
                video("https://www.zdf.de/nachrichten/heute-journal.html")
            )
        )
        assertTrue(LiveVideoPool.snapshot().isEmpty())
    }

    @Test fun updateWithNothingUsableKeepsThePreviousPool() {
        LiveVideoPool.update(listOf(video(permitted)))
        LiveVideoPool.update(listOf(video("https://evil.example.com/clip.mp4")))
        assertEquals(listOf(permitted), LiveVideoPool.snapshot().map { it.videoUrl })
    }

    @Test fun rotationIsDeterministicAndHandlesNegativeValues() {
        LiveVideoPool.update(listOf(video(permitted), video(permitted2)))
        val focus = setOf(C1SkillDomain.LISTENING)
        assertEquals(LiveVideoPool.attachmentFor(focus, 4), LiveVideoPool.attachmentFor(focus, 4))
        assertEquals(permitted, LiveVideoPool.attachmentFor(focus, 0)?.videoUrl)
        assertEquals(permitted2, LiveVideoPool.attachmentFor(focus, 1)?.videoUrl)
        assertNotNull(LiveVideoPool.attachmentFor(focus, -3))
    }

    @Test fun updateFromEpisodesKeepsOnlyVideoEpisodesAndCarriesSourceCredit() {
        fun ep(n: Int, url: String?) = PodcastEpisodeItem(
            feedId = "video_tagesschau_100s", sourceName = "tagesschau in 100 Sekunden", title = "Folge $n",
            audioUrl = "", pubDate = "", durationLabel = "—", summaryDe = "", videoUrl = url
        )
        LiveVideoPool.updateFromEpisodes(listOf(ep(1, null), ep(2, permitted), ep(3, permitted2)), "https://www.tagesschau.de/feed")
        val pool = LiveVideoPool.snapshot()
        assertEquals(listOf("Folge 2", "Folge 3"), pool.map { it.title })
        assertTrue(pool.all { it.sourceName == "tagesschau in 100 Sekunden" && it.pageUrl == "https://www.tagesschau.de/feed" })
    }

    @Test fun beatsDefaultToNoVideo() {
        val beat = DailySessionBeat(
            id = "b", sectorNumber = 0, beatType = DailyBeatType.NATIVE_MEDIA_IMMERSION, title = "t",
            controllerReason = "r", estimatedMinutes = 8, targetPillar = C1Pillar.RHETORIK
        )
        assertNull(beat.realVideo)
    }
}
