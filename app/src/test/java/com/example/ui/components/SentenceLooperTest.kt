package com.example.ui.components

import com.example.audio.PublishedTranscriptCue
import com.example.data.settings.PodcastSpeedPrefs
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class SentenceLooperTest {
    private val cues = listOf(
        PublishedTranscriptCue("Eins.", 0L, 4_000L),
        PublishedTranscriptCue("Zwei.", 4_000L, 9_000L),
        PublishedTranscriptCue("Drei.", 9_000L, 15_000L)
    )
    private val segs = SentenceLooper.segments(cues)

    @Test fun plainTextCuesYieldNoSegments() {
        assertTrue(SentenceLooper.segments(listOf(PublishedTranscriptCue("Nur Text."), PublishedTranscriptCue("Noch Text."))).isEmpty())
        assertTrue(SentenceLooper.segments(emptyList()).isEmpty())
    }

    @Test fun endFallsBackToNextStartThenDuration() {
        val c = listOf(PublishedTranscriptCue("A.", 0L), PublishedTranscriptCue("B.", 5_000L))
        assertEquals(listOf(LoopSegment(0, 0, 5_000)), SentenceLooper.segments(c))
        assertEquals(listOf(LoopSegment(0, 0, 5_000), LoopSegment(1, 5_000, 12_000)), SentenceLooper.segments(c, 12_000L))
    }

    @Test fun untimedAndBlankAndNonMonotonicCuesAreSkipped() {
        val c = listOf(
            PublishedTranscriptCue("A.", 1_000L, 2_000L),
            PublishedTranscriptCue("ohne Zeit"),
            PublishedTranscriptCue("  ", 2_000L, 3_000L),
            PublishedTranscriptCue("rückwärts", 500L, 900L),
            PublishedTranscriptCue("B.", 3_000L, 4_000L)
        )
        assertEquals(listOf(0, 4), SentenceLooper.segments(c).map { it.cueIndex })
    }

    @Test fun indexAtFindsContainingSentence() {
        assertEquals(-1, SentenceLooper.indexAt(emptyList(), 100))
        assertEquals(0, SentenceLooper.indexAt(segs, 0))
        assertEquals(0, SentenceLooper.indexAt(segs, 3_999))
        assertEquals(1, SentenceLooper.indexAt(segs, 4_000))
        assertEquals(2, SentenceLooper.indexAt(segs, 99_000))
    }

    @Test fun previousRestartsCurrentThenGoesBack() {
        assertEquals(1, SentenceLooper.previousIndex(segs, 7_000))
        assertEquals(0, SentenceLooper.previousIndex(segs, 4_500))
        assertEquals(0, SentenceLooper.previousIndex(segs, 100))
        assertEquals(-1, SentenceLooper.previousIndex(emptyList(), 100))
    }

    @Test fun nextStopsAtLastSentence() {
        assertEquals(1, SentenceLooper.nextIndex(segs, 100))
        assertEquals(2, SentenceLooper.nextIndex(segs, 5_000))
        assertEquals(-1, SentenceLooper.nextIndex(segs, 10_000))
        assertEquals(-1, SentenceLooper.nextIndex(emptyList(), 0))
    }

    @Test fun decideLoopsRelocksAndIdles() {
        assertEquals(LoopDecision(1, null), SentenceLooper.decide(segs, 1, 6_000))
        assertEquals(LoopDecision(1, 4_000L), SentenceLooper.decide(segs, 1, 9_000))
        assertEquals(LoopDecision(1, 4_000L), SentenceLooper.decide(segs, 1, 9_300))
        // learner dragged forward / backward
        assertEquals(LoopDecision(2, null), SentenceLooper.decide(segs, 1, 12_000))
        assertEquals(LoopDecision(0, null), SentenceLooper.decide(segs, 1, 1_000))
        // no lock yet
        assertEquals(LoopDecision(1, null), SentenceLooper.decide(segs, -1, 5_000))
        assertEquals(LoopDecision(-1, null), SentenceLooper.decide(emptyList(), 0, 5_000))
    }

    @Test fun speedStepsCycleAndSanitize() {
        assertEquals(1.0f, PodcastSpeedPrefs.nextStep(0.75f), 0.001f)
        assertEquals(1.5f, PodcastSpeedPrefs.nextStep(1.25f), 0.001f)
        assertEquals(0.75f, PodcastSpeedPrefs.nextStep(1.5f), 0.001f)
        assertEquals(1.0f, PodcastSpeedPrefs.nextStep(1.45f), 0.001f)
        assertEquals(1.0f, PodcastSpeedPrefs.sanitize(null), 0.001f)
        assertEquals(1.0f, PodcastSpeedPrefs.sanitize(Float.NaN), 0.001f)
        assertEquals(1.5f, PodcastSpeedPrefs.sanitize(3f), 0.001f)
        assertEquals(0.75f, PodcastSpeedPrefs.sanitize(0.1f), 0.001f)
    }
}
