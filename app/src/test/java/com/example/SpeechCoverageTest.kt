package com.example

import com.example.domain.engine.CheckInProgress
import com.example.domain.engine.CheckInSkillStore
import com.example.domain.engine.ProgressSeries
import com.example.domain.engine.SpeechCoverage
import com.example.domain.engine.SpeechCoverage.Change
import com.example.domain.engine.SpeechCoverageStore
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import java.nio.file.Files

/** 14 Dec 2026: speaking-side measure is transcript coverage with a range, and check-in results show ranges, not numbers. */
class SpeechCoverageTest {
    private val day = 86_400_000L
    private val now = 100 * day

    @Test fun disabledCoverageDoesNotPersistEitherSpeakingRoute() {
        val dir = Files.createTempDirectory("speech-coverage-recording").toFile()
        val wasEnabled = FeatureFlags.isEnabled(Feature.SPEECH_COVERAGE)
        try {
            FeatureFlags.override(Feature.SPEECH_COVERAGE, false)
            val routes = listOf("hoerbuch_nachsprechen", "schnell_hoeren")
            routes.forEach { SpeechCoverageRecording.appendIfEnabled(dir, it, 8, 10, now) }
            assertTrue(dir.walk().none { it.name == "speech_coverage.tsv" })
            FeatureFlags.override(Feature.SPEECH_COVERAGE, true)
            routes.forEach { SpeechCoverageRecording.appendIfEnabled(dir, it, 8, 10, now) }
            val store = SpeechCoverageStore(com.example.domain.engine.ListeningTime.progressDir(dir))
            assertEquals(2, store.load().size)
        } finally {
            FeatureFlags.override(Feature.SPEECH_COVERAGE, wasEnabled)
            dir.deleteRecursively()
        }
    }

    @Test fun wilsonIntervalContainsShareAndNarrowsWithWords() {
        val (lo, hi) = SpeechCoverage.wilson(60, 100)!!
        assertTrue(lo < 0.6 && hi > 0.6)
        val (lo2, hi2) = SpeechCoverage.wilson(600, 1000)!!
        assertTrue(hi2 - lo2 < hi - lo)
        assertNull(SpeechCoverage.wilson(0, 0))
    }

    @Test fun tooFewWordsGiveNoPercentage() {
        assertNull(SpeechCoverage.estimate(listOf(SpeechCoverage.Attempt(now, 10, 20))))
        val t = SpeechCoverage.trend(listOf(SpeechCoverage.Attempt(now - day, 10, 20)), now)
        assertNull(t.recent)
        assertTrue(SpeechCoverage.rowText(t)!!.contains("noch zu wenig"))
    }

    @Test fun noAttemptsMeansNoRow() {
        assertNull(SpeechCoverage.rowText(SpeechCoverage.trend(emptyList(), now)))
    }

    @Test fun clearRiseIsMeasurableAndSmallShiftIsNot() {
        val before = listOf(SpeechCoverage.Attempt(now - 40 * day, 200, 500)) // 40 %
        val risen = before + SpeechCoverage.Attempt(now - 2 * day, 400, 500) // 80 %
        val t = SpeechCoverage.trend(risen, now)
        assertEquals(Change.UP, t.change)
        assertTrue(SpeechCoverage.rowText(t)!!.contains("messbar höher"))
        val f = SpeechCoverage.trend(listOf(SpeechCoverage.Attempt(now - 40 * day, 22, 50), SpeechCoverage.Attempt(now - day, 24, 50)), now)
        assertEquals(Change.WITHIN_NOISE, f.change)
        assertTrue(SpeechCoverage.rowText(f)!!.contains("Messgenauigkeit"))
    }

    @Test fun dropIsMeasurableAndNoPreviousMeansNoComparison() {
        val d = SpeechCoverage.trend(
            listOf(SpeechCoverage.Attempt(now - 40 * day, 400, 500), SpeechCoverage.Attempt(now - day, 150, 500)), now
        )
        assertEquals(Change.DOWN, d.change)
        val n = SpeechCoverage.trend(listOf(SpeechCoverage.Attempt(now - day, 40, 60)), now)
        assertEquals(Change.NO_COMPARISON, n.change)
        assertTrue(SpeechCoverage.rowText(n)!!.contains("Noch kein Vergleich"))
    }

    @Test fun rowShowsRangeAndLabel() {
        val txt = SpeechCoverage.rowText(SpeechCoverage.trend(listOf(SpeechCoverage.Attempt(now - day, 60, 100)), now))!!
        assertTrue(txt.startsWith("Verstehen und Nachsprechen: 60 %"))
        assertTrue(Regex("\\d+ bis \\d+ %").containsMatchIn(txt))
        assertTrue(SpeechCoverage.NOTE.contains("keine Ausspracheevidenz"))
    }

    @Test fun storeRoundTripSkipsBadLinesAndIgnoresInvalidAppends() {
        val dir = Files.createTempDirectory("sc").toFile()
        val s = SpeechCoverageStore(dir)
        assertTrue(s.load().isEmpty())
        s.append(5, "a", 3, 4)
        s.append(6, "a", 5, 4)
        s.append(7, "a", 0, 0)
        java.io.File(dir, SpeechCoverageStore.FILE_NAME).appendText("garbage\n1\tx\tq\t2\n")
        assertEquals(listOf(SpeechCoverage.Attempt(5, 3, 4)), s.load())
    }

    @Test fun rangeLinesShowBeforeAndAfterRangesPerSkill() {
        val h = listOf(
            ProgressSeries.LevelMeasurement(1, -0.8, 0.3, "B2.1", true),
            ProgressSeries.LevelMeasurement(2, 0.4, 0.6, "C1.1", true)
        )
        val rows = listOf(
            CheckInSkillStore.Row(1, "HOEREN", -0.8, 0.3, 4), CheckInSkillStore.Row(2, "HOEREN", 0.4, 0.6, 4),
            CheckInSkillStore.Row(2, "GRAMMATIK", 0.0, 0.5, 4),
            CheckInSkillStore.Row(1, "LESEN", 0.0, 0.5, 4)
        )
        val lines = CheckInProgress.rangeLines(h, rows)
        assertEquals(3, lines.size) // Gesamt, Grammatik, Hören; Lesen was not measured by the newest check
        assertTrue(lines[0].startsWith("Gesamt: vorher "))
        assertTrue(lines[0].contains("jetzt"))
        assertTrue(lines.any { it.startsWith("Grammatik und Wortschatz:") && it.contains("noch kein Vergleich") })
        assertTrue(lines.none { it.startsWith("Lesen") })
        assertTrue(lines.any { it.contains(" bis ") })
    }

    @Test fun rangeLinesEmptyWithoutHistory() {
        assertTrue(CheckInProgress.rangeLines(emptyList(), emptyList()).isEmpty())
    }
}
