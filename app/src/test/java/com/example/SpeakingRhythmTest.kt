package com.example

import com.example.domain.engine.SentenceAttemptStore
import com.example.domain.engine.SpeakingRetry
import com.example.domain.engine.SpeechRhythm
import com.example.domain.engine.SpeechRhythm.LoudnessSample
import com.example.domain.engine.SpokenForms
import com.example.ui.screens.RhythmFeedback
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import java.io.File

/** 12 Dec 2026: rhythm against the native voice, reduced forms, word stress, before/after. Pure, no Android. */
class SpeakingRhythmTest {

    /** Builds a trace in 50 ms steps from (duration ms, dB) segments. */
    private fun trace(vararg segs: Pair<Long, Float>): List<LoudnessSample> {
        val out = ArrayList<LoudnessSample>()
        var t = 0L
        for ((ms, db) in segs) {
            var e = 0L
            while (e < ms) { out += LoudnessSample(t, db); t += 50; e += 50 }
        }
        return out
    }

    @Test
    fun pausesInsideSpeechAreCountedButEdgesAndShortGapsAreNot() {
        val r = SpeechRhythm.analyze(trace(300L to 0f, 1200L to 8f, 700L to 0.5f, 900L to 7f, 300L to 1f, 800L to 8f, 1500L to 0f), 10)!!
        assertEquals(1, r.pauseCount) // the 300 ms gap is articulation, the 700 ms one is a pause
        assertTrue(r.longestPauseMs in 700L..800L)
        // Leading and trailing silence are not speaking time.
        assertTrue(r.spanMs in 3800L..4000L)
        assertTrue(r.articulationWpm!! > r.speechWpm!!)
        assertEquals(5.0, r.meanLengthOfRun!!, 0.01)
    }

    @Test
    fun flatOrShortTracesAreNotGuessed() {
        assertNull(SpeechRhythm.analyze(trace(2000L to 3f), 5))
        assertNull(SpeechRhythm.analyze(trace(100L to 0f, 300L to 8f, 100L to 0f), 2))
        assertNull(SpeechRhythm.analyze(emptyList(), 5))
        assertNull(SpeechRhythm.analyze(trace(300L to 0f, 1200L to 8f, 300L to 0f), 0))
    }

    @Test
    fun tempoBandsAgainstTheNativeRecording() {
        assertEquals(SpeechRhythm.TempoBand.ON_PACE, SpeechRhythm.compareToModel(2600, 2400)!!.band)
        assertEquals(SpeechRhythm.TempoBand.A_BIT_SLOWER, SpeechRhythm.compareToModel(3300, 2400)!!.band)
        assertEquals(SpeechRhythm.TempoBand.MUCH_SLOWER, SpeechRhythm.compareToModel(4000, 2400)!!.band)
        assertEquals(SpeechRhythm.TempoBand.FASTER, SpeechRhythm.compareToModel(1500, 2400)!!.band)
        assertEquals("1,7×", SpeechRhythm.compareToModel(4000, 2400)!!.ratioLabel)
        assertNull(SpeechRhythm.compareToModel(2000, 0))
    }

    @Test
    fun tooManyPausesGivesASenseGroupTip() {
        val target = "Als ich gestern nach Hause kam, war niemand da und das Licht war aus."
        val r = SpeechRhythm.analyze(trace(600L to 8f, 600L to 0f, 600L to 8f, 600L to 0f, 600L to 8f, 600L to 0f, 600L to 8f), 14)!!
        assertEquals(3, r.pauseCount)
        val tip = SpeechRhythm.rhythmTip(target, r, SpeechRhythm.compareToModel(r.spanMs, 3000))!!
        assertTrue(tip, tip.contains("Sinngruppen"))
        assertTrue(tip.contains("Als ich gestern nach Hause kam, | war niemand da | und das Licht war aus."))
    }

    @Test
    fun noTipWhenRhythmMatchesTheModel() {
        val r = SpeechRhythm.analyze(trace(500L to 0f, 2400L to 8f, 1000L to 0f), 10)!!  // the recogniser always hears some silence around a take
        assertNull(SpeechRhythm.rhythmTip("Das ist ein kurzer Satz ohne Pause.", r, SpeechRhythm.compareToModel(r.spanMs, 2400)))
    }

    @Test
    fun reductionsFollowEverydaySpeech() {
        val s = "Hast du etwas gegessen? Ich weiß nicht, ob es auf dem Platz noch etwas Zeit gibt."
        val written = SpokenForms.reductions(s).map { it.written.lowercase() }
        assertTrue(written.contains("hast du"))
        assertTrue(written.contains("ich weiß nicht"))
        assertTrue(written.contains("auf dem"))
        assertEquals("Haste was gegessen? Weiß nich, ob es auf'm Platz noch etwas Zeit gibt.", SpokenForms.everydayVersion(s))
        assertEquals("Das ist etwas besser.", SpokenForms.everydayVersion("Das ist etwas besser.") ?: "Das ist etwas besser.")
        assertNull(SpokenForms.everydayVersion("Der Bericht liegt vor."))
        assertEquals("gell", SpokenForms.reductions("Das passt so, nicht wahr?").first().spoken)
    }

    @Test
    fun stressIsMarkedOnlyWhereTheRuleIsReliable() {
        val marks = SpokenForms.stressMarks("Der Student will Biologie studieren, weil die Polizei die Bäckerei und den Tourismus kontrolliert.").map { it.marked }
        assertEquals(listOf("StuDENT", "BioloGIE", "stuDIEren", "BäckeREI", "TouRISmus"), marks)
        assertEquals(listOf("InformaTION", "QualiTÄT"), SpokenForms.stressMarks("Die Information über die Qualität.").map { it.marked })
        assertTrue(SpokenForms.stressMarks("Am Abend in der Gegend war es still.").isEmpty())
    }

    @Test
    fun beforeAfterShowsDirection() {
        val before = SpeakingRetry.Snapshot(60, 1.7, 4, listOf("trotzdem", "Entscheidung"), 1L)
        val after = SpeakingRetry.Snapshot(85, 1.2, 1, listOf("Entscheidung"), 2L)
        val c = SpeakingRetry.compare(before, after)
        assertEquals(3, c.improvedCount)
        assertEquals(0, c.worseCount)
        assertEquals(listOf("trotzdem"), c.nowRight)
        assertTrue(c.newlyMissed.isEmpty())
        val worse = SpeakingRetry.compare(after, before)
        assertEquals(3, worse.worseCount)
        // Missing tempo on either side drops that row instead of inventing one.
        assertEquals(2, SpeakingRetry.compare(before.copy(tempoRatio = null), after).lines.size)
    }

    @Test
    fun lastAttemptSurvivesPerSentence() {
        val dir = File(System.getProperty("java.io.tmpdir"), "sentence_attempts_${System.nanoTime()}")
        val store = SentenceAttemptStore(dir)
        val key = SpeakingRetry.sentenceKey("Das ist ein Test.")
        assertEquals(key, SpeakingRetry.sentenceKey("  das ist EIN test "))
        assertNull(store.load(key))
        store.save(key, SpeakingRetry.Snapshot(70, null, 2, listOf("Test"), 5L))
        store.save(key, SpeakingRetry.Snapshot(90, 1.1, 0, emptyList(), 6L))
        val loaded = SentenceAttemptStore(dir).load(key)!!
        assertEquals(90, loaded.heardPercent)
        assertEquals(1.1, loaded.tempoRatio!!, 0.0001)
        assertTrue(loaded.missed.isEmpty())
        dir.deleteRecursively()
    }

    @Test
    fun rhythmFeedbackLabelsTheComparison() {
        val t = trace(500L to 0f, 1200L to 8f, 700L to 0f, 1200L to 8f, 1000L to 0f)
        val prev = SpeakingRetry.Snapshot(50, 2.0, 3, listOf("Haus"), 1L)
        val (f, snap) = RhythmFeedback.build("Wir haben das Haus gesehen.", 5, t, 2000L, prev, false, 80, emptyList(), 2L)
        assertNotNull(f.rhythm)
        assertEquals("Letztes Mal", f.retryLabelDe)
        assertEquals(listOf("Haus"), f.retry!!.nowRight)
        assertEquals(80, snap.heardPercent)
        assertNotNull(snap.tempoRatio)
        assertTrue(f.reductions.any { it.spoken == "ham" })
        val (first, _) = RhythmFeedback.build("Wir haben das Haus gesehen.", 5, emptyList(), 2000L, null, false, 80, emptyList(), 2L)
        assertNull(first.rhythm)
        assertNull(first.retry)
        assertFalse(first.reductions.isEmpty())
    }
}
