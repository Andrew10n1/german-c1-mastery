package com.example

import com.example.domain.engine.ContentTrustGate
import com.example.domain.model.AuthenticListeningMission
import com.example.domain.model.C1QuizItem
import com.example.domain.model.C1ReadingPassage
import com.example.domain.model.C1Pillar
import com.example.domain.model.ContextTrack
import com.example.domain.model.ReadingComprehensionTask
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

/**
 * Content trust gate: unprovenanced content must never reach the selection path.
 * Fails closed — missing verification, blank source, foreign audio host or missing
 * transcript drops the item.
 */
class ContentTrustGateTest {

    private fun passage(
        id: String = "p1",
        source: String = "Deutschlandfunk: Prozess der Woche",
        cefr: String = "C1",
        text: String = "Ausführlicher C1-Text …",
        tasks: Int = 2
    ) = C1ReadingPassage(
        id = id, domain = "Gesellschaft", textType = "Kommentar", cefrLevel = cefr,
        wordCount = 320, source = source, title = "Titel", text = text,
        comprehensionTasks = (0 until tasks).map {
            ReadingComprehensionTask("MC", "Frage $it", listOf("a", "b"), 0, "Erklärung")
        }
    )

    private fun mission(
        id: String = "m1",
        audioUrl: String = "https://podcast-mp3.dradio.de/episode.mp3",
        verified: Boolean = true,
        transcript: String = "Transkript …",
        start: Int = 0,
        end: Int = 300,
        feedId: String = "feed",
        transcriptOrigin: String = "PUBLISHER"
    ) = AuthenticListeningMission(
        id = id, title = "Titel", sourceName = "DLF", sourceType = "Radio",
        authenticityVerified = verified, podcastFeedId = feedId, externalUrl = "https://example.org",
        audioUrl = audioUrl, segmentStartSec = start, segmentEndSec = end,
        contextTrack = ContextTrack.GENERAL, mappedPillar = C1Pillar.RHETORIK,
        difficulty = "C1", goetheExamPartTag = "Hören",
        listeningMissionDe = "Mission", keyCollocationsToCatch = emptyList(),
        spokenFeaturesNoteDe = "Note", comprehensionProbes = emptyList<C1QuizItem>(),
        speakingReactionPromptDe = "Sprechen", writingTransferPromptDe = "Schreiben",
        transcriptDe = transcript, transcriptEn = "Transcript",
        transcriptOrigin = transcriptOrigin, publishedAt = 0L
    )

    @Test
    fun `trusted content passes unchanged`() {
        val report = ContentTrustGate.gate(listOf(passage()), listOf(mission()))
        assertEquals(1, report.passedReading.size)
        assertEquals(1, report.passedListening.size)
        assertEquals(0, report.droppedReading + report.droppedListening)
    }

    @Test
    fun `explicitly AI generated reading passages never enter authentic reading pool`() {
        val report = ContentTrustGate.gate(
            listOf(
                passage(id = "publisher", source = "Deutschlandfunk: Prozess der Woche"),
                passage(id = "ai", source = "KI-generierter Übungstext"),
                passage(id = "fiction", source = "Fiktiver C1-Übungskontext")
            ),
            emptyList()
        )
        assertEquals(listOf("publisher"), report.passedReading.map { it.id })
        assertEquals(2, report.droppedReading)
        assertTrue(report.dropReasons.any { it.contains("ai") && it.contains("synthetic source label") })
    }

    @Test
    fun `unverified or foreign-host audio is dropped`() {
        val report = ContentTrustGate.gate(
            emptyList(),
            listOf(
                mission(id = "ok"),
                mission(id = "unverified", verified = false),
                mission(id = "foreign", audioUrl = "https://random-cdn.example.net/a.mp3"),
                mission(id = "no-transcript", transcript = ""),
                mission(id = "bad-segment", start = 400, end = 300)
            )
        )
        assertEquals(listOf("ok"), report.passedListening.map { it.id })
        assertEquals(4, report.droppedListening)
        assertTrue(report.dropReasons.any { it.startsWith("listening:unverified") })
    }


    @Test
    fun `audio URLs must use HTTPS and an exact trusted host`() {
        val report = ContentTrustGate.gate(
            emptyList(),
            listOf(
                mission(id = "http", audioUrl = "http://podcast-mp3.dradio.de/episode.mp3"),
                mission(id = "ftp", audioUrl = "ftp://podcast-mp3.dradio.de/episode.mp3"),
                mission(id = "suffix", audioUrl = "https://podcast-mp3.dradio.de.attacker.example/episode.mp3"),
                mission(id = "userinfo", audioUrl = "https://podcast-mp3.dradio.de@attacker.example/episode.mp3"),
                mission(id = "malformed", audioUrl = "https://[invalid/episode.mp3"),
                mission(id = "uppercase", audioUrl = "https://PODCAST-MP3.DRADIO.DE/episode.mp3"),
                mission(id = "root-dot", audioUrl = "https://podcast-mp3.dradio.de./episode.mp3"),
                mission(id = "default-port", audioUrl = "https://podcast-mp3.dradio.de:443/episode.mp3")
            )
        )

        assertEquals(
            listOf("uppercase", "root-dot", "default-port"),
            report.passedListening.map { it.id }
        )
        assertEquals(5, report.droppedListening)
    }

    @Test
    fun `URL as source or missing tasks or wrong CEFR drops the passage`() {
        val report = ContentTrustGate.gate(
            listOf(
                passage(id = "ok"),
                passage(id = "url-source", source = "https://example.org/article"),
                passage(id = "no-tasks", tasks = 0),
                passage(id = "wrong-cefr", cefr = "A2"),
                passage(id = "empty-text", text = "")
            ),
            emptyList()
        )
        assertEquals(listOf("ok"), report.passedReading.map { it.id })
        assertEquals(4, report.droppedReading)
    }

    @Test
    fun `registered live feed satisfies audio provenance without direct url`() {
        val report = ContentTrustGate.gate(
            emptyList(),
            listOf(mission(id = "feed-only", audioUrl = "", feedId = "tagesschau_100s"))
        )
        assertEquals(listOf("feed-only"), report.passedListening.map { it.id })
        assertEquals(0, report.droppedListening)
    }

    @Test
    fun `unregistered feed id fails closed`() {
        val report = ContentTrustGate.gate(
            emptyList(),
            listOf(mission(id = "unknown-feed", audioUrl = "", feedId = "nicht_registriert"))
        )
        assertTrue(report.passedListening.isEmpty())
        assertEquals(1, report.droppedListening)
    }

    @Test
    fun `unverified mission still fails even with registered feed`() {
        val report = ContentTrustGate.gate(
            emptyList(),
            listOf(mission(id = "unverified", audioUrl = "", verified = false))
        )
        assertTrue(report.passedListening.isEmpty())
        assertEquals(1, report.droppedListening)
    }

    // --- Task 1: synthetic transcript integrity ---

    @Test
    fun `AI_GENERATED transcript cannot pass as authentic episode material`() {
        // Even with verified provenance, a registered feed and a non-blank
        // transcript, a mission whose transcript is declared AI_GENERATED is
        // rejected from the authentic listening pathway.
        val report = ContentTrustGate.gate(
            emptyList(),
            listOf(
                mission(
                    id = "synthetic",
                    audioUrl = "",
                    feedId = "tagesschau_100s",
                    transcript = "KI-generierter, fiktiver Übungskontext …",
                    transcriptOrigin = "AI_GENERATED"
                )
            )
        )
        assertTrue("Synthetic transcript must not enter the authentic pathway", report.passedListening.isEmpty())
        assertEquals(1, report.droppedListening)
        assertTrue(
            "Drop reason must identify the synthetic transcript",
            report.dropReasons.any { it.contains("synthetic transcript") }
        )
    }

    @Test
    fun `NONE origin mission passes without transcript as honest listen-only practice`() {
        // When no authentic transcript exists, the mission is honest about it:
        // transcriptOrigin=NONE and blank transcript, so it remains usable as
        // "listen without transcript" practice rather than being dropped or
        // silently substituted with fabricated content.
        val report = ContentTrustGate.gate(
            emptyList(),
            listOf(
                mission(
                    id = "listen-only",
                    audioUrl = "",
                    feedId = "tagesschau_100s",
                    transcript = "",
                    transcriptOrigin = "NONE"
                )
            )
        )
        assertEquals(listOf("listen-only"), report.passedListening.map { it.id })
        assertEquals(0, report.droppedListening)
    }

    @Test
    fun `PUBLISHER transcript still passes and synthetic is correctly labeled`() {
        val report = ContentTrustGate.gate(
            emptyList(),
            listOf(
                mission(id = "real", transcript = "Echtes Verlagstranskript …", transcriptOrigin = "PUBLISHER"),
                mission(id = "synthetic", transcript = "Fiktiv …", transcriptOrigin = "AI_GENERATED")
            )
        )
        assertEquals(listOf("real"), report.passedListening.map { it.id })
        assertEquals("real", report.passedListening.first().id)
        assertEquals("PUBLISHER", report.passedListening.first().transcriptOrigin)
        assertEquals(1, report.droppedListening)
    }

    @Test
    fun `unknown or missing transcript provenance fails closed`() {
        // A mission with a non-blank transcript but no recognised origin must
        // never pass as authentic. Every accepted mission declares its origin.
        val report = ContentTrustGate.gate(
            emptyList(),
            listOf(
                mission(id = "unknown", transcript = "Irgendein Text …", transcriptOrigin = "UNKNOWN"),
                mission(id = "blank-origin", transcript = "Irgendein Text …", transcriptOrigin = ""),
                mission(id = "typo-origin", transcript = "Irgendein Text …", transcriptOrigin = "PUBLISHERX")
            )
        )
        assertTrue("Unrecognised provenance must be dropped", report.passedListening.isEmpty())
        assertEquals(3, report.droppedListening)
    }

    @Test
    fun `declared transcript origin is preserved so UI can label synthetic content`() {
        // The model carries provenance unchanged; downstream renderers can label
        // AI_GENERATED content as synthetic rather than presenting it as authentic.
        val synthetic = mission(id = "s", transcriptOrigin = "AI_GENERATED")
        val none = mission(id = "n", transcript = "", transcriptOrigin = "NONE")
        val publisher = mission(id = "p", transcriptOrigin = "PUBLISHER")
        assertEquals("AI_GENERATED", synthetic.transcriptOrigin)
        assertEquals("NONE", none.transcriptOrigin)
        assertEquals("PUBLISHER", publisher.transcriptOrigin)
    }
}
