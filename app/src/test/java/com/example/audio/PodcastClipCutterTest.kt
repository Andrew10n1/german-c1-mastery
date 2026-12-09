package com.example.audio

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class PodcastClipCutterTest {
    private val ranks = mapOf("und" to 1, "der" to 2, "ist" to 3, "das" to 4, "nicht" to 5, "wir" to 6, "haben" to 7, "heute" to 300)
    private val rank: (String) -> Int = { ranks[it] ?: Int.MAX_VALUE }

    /** A realistic sentence of ~14 words (about 5 s at 170 wpm). */
    private fun sentence(n: Int) = "Das ist der Satz Nummer $n und wir haben heute darüber ausführlich gesprochen."
    private fun cue(n: Int, startMs: Long, durMs: Long = 5_000L) = PublishedTranscriptCue(sentence(n), startMs, startMs + durMs)

    /** [count] cues of 5 s with [gapMs] between them. */
    private fun run(count: Int, gapMs: Long = 300L, from: Long = 0L, firstNo: Int = 1) =
        (0 until count).map { cue(firstNo + it, from + it * (5_000L + gapMs)) }

    @Test fun cutsContinuousSpeechIntoClipsOfAllowedLength() {
        val clips = PodcastClipCutter.cut(run(60), rank)
        assertTrue(clips.size >= 3)
        clips.forEach {
            assertTrue("duration ${it.durationMs}", it.durationMs in 45_000L..120_500L)
            assertTrue(it.text.trimEnd().endsWith("."))
        }
        assertEquals((1..clips.size).toList(), clips.map { it.index })
        // Non-overlapping and ordered.
        clips.zipWithNext().forEach { (a, b) -> assertTrue(a.endMs <= b.startMs) }
    }

    @Test fun prefersALongPauseAsBoundary() {
        // 16 cues, then a 3 s pause (speaker turn), then 16 more. A clip should end at the pause, not mid-run.
        val first = run(16)
        val second = run(16, from = first.last().endMs!! + 3_000L, firstNo = 17)
        val clips = PodcastClipCutter.cut(first + second, rank)
        assertTrue(clips.any { it.endMs <= first.last().endMs!! + 300L && it.endMs >= first.last().endMs!! })
    }

    @Test fun neverSpansASilenceOrMusicBreak() {
        val a = run(10)
        val b = run(10, from = a.last().endMs!! + 20_000L, firstNo = 11)
        val clips = PodcastClipCutter.cut(a + b, rank)
        val breakStart = a.last().endMs!!
        val breakEnd = b.first().startMs!!
        clips.forEach { assertFalse(it.startMs < breakStart && it.endMs > breakEnd) }
    }

    @Test fun dropsRunsShorterThanTheMinimum() {
        assertTrue(PodcastClipCutter.cut(run(5), rank).isEmpty())
        assertTrue(PodcastClipCutter.cut(emptyList(), rank).isEmpty())
    }

    @Test fun splitsALongMonologueCueAtSentenceEnds() {
        val text = (1..14).joinToString(" ") { sentence(it) }
        val cue = PublishedTranscriptCue(text, 0L, 200_000L)
        val clips = PodcastClipCutter.cut(listOf(cue), rank)
        assertTrue(clips.isNotEmpty())
        clips.forEach { assertTrue(it.durationMs <= 120_500L); assertTrue(it.text.trimEnd().endsWith(".")) }
        // Text stays verbatim: every clip is made of whole sentences of the original.
        clips.forEach { c -> assertTrue(text.contains(c.text.take(40))) }
    }

    @Test fun mergesVeryShortSegmentsIntoNeighbours() {
        val cues = listOf(
            PublishedTranscriptCue("Ja.", 0L, 600L),
            PublishedTranscriptCue("Genau, das ist es.", 700L, 1_200L),
            PublishedTranscriptCue(sentence(1), 1_300L, 6_300L),
        )
        val units = PodcastClipCutter.toUnits(cues, PodcastClipCutter.Config())
        assertEquals(1, units.size)
        assertTrue(units[0].text.startsWith("Ja. Genau"))
        assertEquals(0L, units[0].startMs)
        assertEquals(6_300L, units[0].endMs)
    }

    @Test fun ignoresUntimedAndInvalidCues() {
        val cues = listOf(
            PublishedTranscriptCue("ohne Zeit"), PublishedTranscriptCue("  ", 0L, 100L),
            PublishedTranscriptCue("rückwärts", 500L, 400L), cue(1, 1_000L),
        )
        assertEquals(1, PodcastClipCutter.toUnits(cues, PodcastClipCutter.Config()).size)
    }

    @Test fun scoringRewardsTheSweetSpotAndPenalisesExtremes() {
        val good = PodcastClipCutter.score(wpm = 160, avgSentenceWords = 18f, rareShare = 0.2f)
        assertEquals(100, good)
        assertTrue(PodcastClipCutter.score(60, 18f, 0.2f) < 70)         // slow or music
        assertTrue(PodcastClipCutter.score(160, 3f, 0.2f) < 70)         // fragments
        assertTrue(PodcastClipCutter.score(160, 18f, 0.8f) < 70)        // names / garbage
        assertTrue(PodcastClipCutter.score(160, 18f, 0.2f, repeatedShare = 0.5f) <= 50) // Whisper loop
    }

    @Test fun clipStatsUseTheFrequencyRanks() {
        val clip = PodcastClipCutter.cut(run(12), rank).first()
        assertTrue(clip.wordCount > 100)
        assertTrue(clip.wordsPerMinute in 100..250)
        assertEquals(clip.wordCount.toFloat() / clip.sentenceCount, clip.avgSentenceWords, 0.01f)
        // "Nummer", "ausführlich", "gesprochen", "darüber", "Satz" are unranked: 5 of 12 words per sentence.
        assertEquals(5f / 12f, clip.rareShare, 0.02f)
    }

    @Test fun repeatedLoopsAreDroppedByTheScoreFloor() {
        val loop = (0 until 40).map { PublishedTranscriptCue("Danke für das Zuschauen und bis zum nächsten Mal.", it * 5_300L, it * 5_300L + 5_000L) }
        assertTrue(PodcastClipCutter.cut(loop, rank).isEmpty())
    }
}
