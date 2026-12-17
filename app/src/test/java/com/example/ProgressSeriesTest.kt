package com.example

import com.example.domain.engine.FsrsPersonalizer
import com.example.domain.engine.LevelHistoryStore
import com.example.domain.engine.ListeningRecorder
import com.example.domain.engine.ListeningTimeStore
import com.example.domain.engine.ProgressSeries

import java.io.File
import java.util.TimeZone
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class ProgressSeriesTest {
    private val utc: TimeZone = TimeZone.getTimeZone("UTC")
    private val day = ProgressSeries.DAY_MS
    // 2026-12-08 is a Tuesday, epoch day 20795. The Monday of that week is 20794.
    private val now = 20_795L * day + 12 * 3_600_000L

    private fun review(card: String, daysAgo: Int, grade: Int) =
        FsrsPersonalizer.Review(card, now - daysAgo * day, grade)

    @Test fun weekStartIsMonday() {
        assertEquals(4L, ProgressSeries.weekStart(4))
        assertEquals(4L, ProgressSeries.weekStart(10))
        assertEquals(11L, ProgressSeries.weekStart(11))
        assertEquals(-3L, ProgressSeries.weekStart(0)) // Thursday 1970-01-01
        assertEquals(20_794L, ProgressSeries.weekStart(20_795))
        assertEquals(listOf(20_780L, 20_787L, 20_794L), ProgressSeries.weekStarts(now, utc, 3))
    }

    @Test fun bandLabelUsesPlacementCutPoints() {
        assertEquals("C1.1", ProgressSeries.bandLabelFor(0.4))
        assertEquals("B2.1", ProgressSeries.bandLabelFor(-0.8))
    }

    @Test fun retentionNoDataAndFirstReviewDoesNotCount() {
        assertEquals(ProgressSeries.State.NO_DATA, ProgressSeries.retention(emptyList(), now, utc).series.state)
        val onlyFirsts = (1..30).map { review("c$it", 1, 3) }
        val r = ProgressSeries.retention(onlyFirsts, now, utc)
        assertEquals(ProgressSeries.State.NO_DATA, r.series.state)
        assertEquals(0, r.last30.recalls)
    }

    @Test fun retentionWindowsAndWeeklyPoints() {
        val reviews = ArrayList<FsrsPersonalizer.Review>()
        // 30 cards: first review 40 days ago (not counted), recall yesterday (24 good, 6 again)
        for (i in 1..30) {
            reviews += review("c$i", 40, 3)
            reviews += review("c$i", 1, if (i <= 24) 3 else 1)
        }
        // 10 cards: first review 80 days ago, recall 45 days ago (5 good, 5 again)
        for (i in 31..40) {
            reviews += review("c$i", 80, 3)
            reviews += review("c$i", 45, if (i <= 35) 3 else 1)
        }
        val r = ProgressSeries.retention(reviews, now, utc)
        assertEquals(ProgressSeries.State.OK, r.series.state)
        assertEquals(30, r.last30.recalls)
        assertEquals(0.8, r.last30.share!!, 1e-9)
        assertEquals(40, r.last90.recalls)
        assertEquals(29 / 40.0, r.last90.share!!, 1e-9)
        val last = r.series.points.last()
        assertEquals(0.8, last.value!!, 1e-9)
        assertEquals(30, last.sample)
        assertEquals(12, r.series.points.size)
        assertNull(r.series.points.first().value) // no recalls that week: a gap, not a zero
    }

    @Test fun retentionUnderMinimumsIsNotEnough() {
        val reviews = (1..4).flatMap { listOf(review("c$it", 20, 3), review("c$it", 1, 3)) }
        val r = ProgressSeries.retention(reviews, now, utc)
        assertEquals(ProgressSeries.State.NOT_ENOUGH, r.series.state)
        assertNull(r.last30.share)
        assertTrue(r.series.noteDe.startsWith("Zu wenig Daten"))
    }

    @Test fun listeningStatesAndGapsBeforeFirstDay() {
        assertEquals(ProgressSeries.State.NO_DATA, ProgressSeries.listening(emptyList(), now, utc).state)
        val tiny = ProgressSeries.listening(listOf(ProgressSeries.DayAmount(20_795, 120)), now, utc)
        assertEquals(ProgressSeries.State.NOT_ENOUGH, tiny.state)

        val days = listOf(
            ProgressSeries.DayAmount(20_790, 600),
            ProgressSeries.DayAmount(20_794, 1800),
            ProgressSeries.DayAmount(20_795, 600)
        )
        val s = ProgressSeries.listening(days, now, utc, weeks = 4)
        assertEquals(ProgressSeries.State.OK, s.state)
        assertEquals(listOf<Double?>(null, null, 10.0, 40.0), s.points.map { it.value })
        // weeks after tracking started with no playback are real zeros
        val s2 = ProgressSeries.listening(
            listOf(ProgressSeries.DayAmount(20_776, 900), ProgressSeries.DayAmount(20_795, 900)), now, utc, weeks = 4
        )
        assertEquals(listOf<Double?>(15.0, 0.0, 0.0, 15.0), s2.points.map { it.value })
    }

    @Test fun levelNeverInventsPointsAndNeedsTwoWeeks() {
        assertEquals(ProgressSeries.State.NO_DATA, ProgressSeries.level(emptyList(), now, utc).state)
        val one = listOf(ProgressSeries.LevelMeasurement(now, 0.3, 0.2, "C1.1", true, "same-mix"))
        val s1 = ProgressSeries.level(one, now, utc)
        assertEquals(ProgressSeries.State.NOT_ENOUGH, s1.state)
        assertEquals(1, s1.points.count { it.value != null })

        val uncalibrated = one + ProgressSeries.LevelMeasurement(now - 8 * day, -0.5, 0.5, "B2.1", false)
        assertEquals(ProgressSeries.State.NOT_ENOUGH, ProgressSeries.level(uncalibrated, now, utc).state)

        val two = one + ProgressSeries.LevelMeasurement(now - 15 * day, -0.1, 0.3, "B2.2", true, "same-mix")
        val s2 = ProgressSeries.level(two, now, utc)
        assertEquals(ProgressSeries.State.OK, s2.state)
        assertEquals(2, s2.points.count { it.value != null })
        assertEquals(0.3, s2.points.last().value!!, 1e-9)
        assertTrue(s2.noteDe.contains("Schätzung"))
    }

    @Test fun lastMeasurementOfAWeekWins() {
        val m = listOf(
            ProgressSeries.LevelMeasurement(now - 1 * day, 0.1, 0.2, "B2.2", true, "same-mix"),
            ProgressSeries.LevelMeasurement(now, 0.5, 0.2, "C1.1", true, "same-mix"),
            ProgressSeries.LevelMeasurement(now - 10 * day, -0.3, 0.2, "B2.2", true, "same-mix")
        )
        val s = ProgressSeries.level(m, now, utc)
        assertEquals(0.5, s.points.last().value!!, 1e-9)
        assertEquals(2, s.points.last().sample)
    }

    // ---- stores and recorder

    private fun tmp() = File.createTempFile("prog", "dir").let { it.delete(); it.mkdirs(); it }

    @Test fun listeningStoreAppendsSumsAndSurvivesGarbage() {
        val dir = tmp()
        val s = ListeningTimeStore(dir)
        assertTrue(s.load().isEmpty())
        s.add(10, 60); s.add(10, 30); s.add(11, 5); s.add(12, 0)
        File(dir, "listening_seconds.tsv").appendText("garbage\n1\t\nx\t5\n")
        assertEquals(listOf(ProgressSeries.DayAmount(10, 90), ProgressSeries.DayAmount(11, 5)), s.load())
    }

    @Test fun listeningStoreCompactsWithoutChangingTotals() {
        val dir = tmp()
        val s = ListeningTimeStore(dir)
        repeat(8000) { s.add(7, 123_456) }
        assertEquals(listOf(ProgressSeries.DayAmount(7, 8000L * 123_456)), s.load())
        assertTrue(File(dir, "listening_seconds.tsv").length() < 64 * 1024)
    }

    @Test fun levelStoreRoundTripsAndRejectsNonFinite() {
        val s = LevelHistoryStore(tmp())
        assertTrue(s.load().isEmpty())
        s.append(2000, 0.25, 0.3, "C1.1", true)
        s.append(1000, -0.5, 0.4, "B2.2", false)
        s.append(3000, Double.NaN, 0.4, "x", true)
        val l = s.load()
        assertEquals(listOf(1000L, 2000L), l.map { it.timeMs })
        assertEquals("C1.1", l[1].bandLabelDe)
        assertTrue(l[1].calibrated)
        assertTrue(!l[0].calibrated)
    }

    @Test fun recorderCountsOnlyRunningTimeAndCapsMissedStops() {
        var t = 0L
        val got = ArrayList<Pair<Long, Long>>()
        val r = ListeningRecorder({ d, s -> got += d to s }, { t }, { TimeZone.getTimeZone("UTC") })
        r.onPlayingChanged("a", false) // stop without start: nothing
        t = 1_000; r.onPlayingChanged("a", true)
        t = 1_500; r.onPlayingChanged("a", true) // duplicate start keeps the first
        t = 91_000; r.onPlayingChanged("a", false)
        assertEquals(listOf(0L to 90L), got)
        t = 100_000; r.onPlayingChanged("b", true)
        t = 100_200; r.onPlayingChanged("b", false) // under half a second: nothing
        assertEquals(1, got.size)
        t = 0; r.onPlayingChanged("c", true)
        t = 10L * 3_600_000; r.onPlayingChanged("c", false)
        assertEquals(ListeningRecorder.MAX_STRETCH_MS / 1000, got.last().second)
    }
}
