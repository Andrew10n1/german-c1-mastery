package com.example

import com.example.domain.engine.ProgressSeries
import com.example.domain.engine.RetellDelivery
import com.example.domain.engine.SpeakingAttemptStore
import com.example.domain.engine.SpeakingProgress
import com.example.domain.engine.WordAlignment

import com.example.domain.engine.SpeakingProgress.Dimension
import com.example.domain.engine.SpeakingProgress.Kind
import java.io.File
import java.util.TimeZone
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class SpeakingProgressTest {
    private val utc = TimeZone.getTimeZone("UTC")
    private val day = ProgressSeries.DAY_MS
    private val now = 20_795L * day + 12 * 3_600_000L
    private fun att(daysAgo: Int, acc: Double, k: String = "k$daysAgo-$acc") =
        SpeakingProgress.Attempt(now - daysAgo * day, Kind.SHADOWING, k, mapOf(Dimension.ACCURACY to acc))

    @Test fun shadowingDimensions() {
        val r = WordAlignment.alignOrdered("Die Regierung hat gestern eine Entscheidung getroffen.", "die regierung hat gestern eine entscheidung getroffen",
            unclearTargets = setOf("hat"))
        val a = SpeakingProgress.fromShadowing(now, "x", r)!!
        assertEquals(100.0, a.values[Dimension.ACCURACY]!!, 0.01)
        assertNull(a.values[Dimension.PRONUNCIATION])
    }

    @Test fun legacyRecognizerRatiosNeverBecomePronunciationTrend() {
        val old = (1..3).map { n -> att(n * 8, 90.0).let { it.copy(values = it.values + (Dimension.PRONUNCIATION to 100.0)) } }
        val pronunciation = SpeakingProgress.summarize(old, now, utc).dimensions.first { it.dimension == Dimension.PRONUNCIATION }
        assertEquals(0, pronunciation.attempts)
        assertEquals(ProgressSeries.State.NO_DATA, pronunciation.series.state)
        assertNull(pronunciation.recentMean)
        val folder = kotlin.io.path.createTempDirectory("legacy-speaking").toFile()
        try {
            java.io.File(folder, "speaking_attempts.tsv").writeText("old\t$now\tS\t90.0\t100.0\t-\t-\t-\n")
            val persisted = SpeakingAttemptStore(folder).load().single()
            assertEquals(90.0, persisted.values[Dimension.ACCURACY]!!, 0.0)
            assertNull(persisted.values[Dimension.PRONUNCIATION])
        } finally { folder.deleteRecursively() }
    }

    @Test fun shadowingNothingRecognisedIsNotAnAttempt() {
        assertNull(SpeakingProgress.fromShadowing(now, "x", WordAlignment.alignOrdered("Die Regierung hat entschieden.", "")))
    }

    @Test fun retellMeasures() {
        val spoken = "also die regierung hat gestern eine wichtige entscheidung getroffen und die regierung hat das erklärt"
        val rep = WordAlignment.coverUnordered(listOf("Regierung", "Entscheidung", "Haushalt"), spoken)
        val d = RetellDelivery.analyze(listOf(RetellDelivery.Take(spoken, 10f, listOf("also"))), spoken)
        val a = SpeakingProgress.fromRetell(now, "r", rep, d, spoken)!!
        assertEquals(200.0 / 3, a.values[Dimension.ACCURACY]!!, 0.01)
        assertEquals(d.wordsPerMinute!!.toDouble(), a.values[Dimension.TEMPO]!!, 0.0)
        assertEquals(100.0 / d.words, a.values[Dimension.FILLERS]!!, 0.01)
        assertEquals(WordAlignment.words(spoken).toSet().size.toDouble(), a.values[Dimension.RANGE]!!, 0.0)
        assertNull(a.values[Dimension.PRONUNCIATION])
    }

    @Test fun retellTooShortIsNotAnAttempt() {
        val d = RetellDelivery.analyze(emptyList(), "nur drei Wörter")
        assertNull(SpeakingProgress.fromRetell(now, "r", WordAlignment.coverUnordered(listOf("Wörter"), "nur drei Wörter"), d, "nur drei Wörter"))
    }

    @Test fun underThreeAttemptsIsNotEnough() {
        val s = SpeakingProgress.summarize(listOf(att(1, 50.0), att(9, 60.0)), now, utc)
        assertTrue(!s.enough)
        assertEquals(ProgressSeries.State.NOT_ENOUGH, s.dimensions.first { it.dimension == Dimension.ACCURACY }.series.state)
        assertEquals(ProgressSeries.State.NO_DATA, s.dimensions.first { it.dimension == Dimension.TEMPO }.series.state)
    }

    @Test fun threeAttemptsInOneWeekDrawNoLine() {
        val s = SpeakingProgress.series(listOf(att(0, 50.0), att(0, 60.0, "b"), att(0, 70.0, "c")), Dimension.ACCURACY, now, utc)
        assertEquals(ProgressSeries.State.NOT_ENOUGH, s.state)
    }

    @Test fun weeklyMeanAndGaps() {
        val list = listOf(att(0, 40.0), att(1, 60.0, "b"), att(15, 80.0), att(40, 10.0))
        val s = SpeakingProgress.series(list, Dimension.ACCURACY, now, utc)
        assertEquals(ProgressSeries.State.OK, s.state)
        assertEquals(12, s.points.size)
        assertEquals(50.0, s.points.last().value!!, 0.01)
        assertEquals(2, s.points.last().sample)
        assertEquals(80.0, s.points[s.points.size - 3].value!!, 0.01)
        assertNull(s.points[s.points.size - 2].value) // gap, not interpolated
    }

    @Test fun trendCompares28DayWindows() {
        val recent = listOf(att(1, 80.0), att(5, 80.0, "b"), att(10, 80.0, "c"))
        val prior = listOf(att(30, 60.0), att(35, 60.0, "b"), att(40, 60.0, "c"))
        val t = SpeakingProgress.summarize(recent + prior, now, utc).dimensions.first { it.dimension == Dimension.ACCURACY }
        assertEquals(80.0, t.recentMean!!, 0.01)
        assertEquals(20.0, t.delta!!, 0.01)
        assertEquals(SpeakingProgress.Direction.UP, t.direction)
        val flat = SpeakingProgress.summarize(recent + prior.map { it.copy(values = mapOf(Dimension.ACCURACY to 78.0)) }, now, utc).dimensions.first { it.dimension == Dimension.ACCURACY }
        assertEquals(SpeakingProgress.Direction.FLAT, flat.direction)
        val noPrior = SpeakingProgress.summarize(recent, now, utc).dimensions.first { it.dimension == Dimension.ACCURACY }
        assertNull(noPrior.direction)
    }

    @Test fun storeRoundTripDedupeAndMalformedLines() {
        val dir = File.createTempFile("spk", "dir").let { it.delete(); it.mkdirs(); it }
        val store = SpeakingAttemptStore(dir)
        val a = SpeakingProgress.Attempt(1000, Kind.RETELL, "retell-1", mapOf(Dimension.TEMPO to 120.0, Dimension.FILLERS to 2.5))
        store.append(a); store.append(a)
        store.append(SpeakingProgress.Attempt(500, Kind.SHADOWING, "s-1", mapOf(Dimension.ACCURACY to 90.0)))
        store.append(SpeakingProgress.Attempt(600, Kind.SHADOWING, "empty", emptyMap()))
        File(dir, "speaking_attempts.tsv").appendText("garbage\nk\tnope\tS\t-\t-\t-\t-\t-\n")
        val loaded = store.load()
        assertEquals(2, loaded.size)
        assertEquals("s-1", loaded[0].key)
        assertEquals(a, loaded[1])
        assertNotNull(loaded[1].values[Dimension.TEMPO])
        assertTrue(SpeakingAttemptStore(File(dir, "none")).load().isEmpty())
    }
}
