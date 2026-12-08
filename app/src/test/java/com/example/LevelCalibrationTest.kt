package com.example

import com.example.domain.engine.LevelCalibration
import com.example.domain.engine.LevelCalibration.Hint
import com.example.domain.engine.LevelCalibration.Stats
import com.example.domain.engine.TextLevelEstimator.Band
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

/** Pure tests for the learner-relative level hint (8 Dec 2026). Written, not run in the authoring sandbox. */
class LevelCalibrationTest {
    private fun stats(vararg v: Triple<Band, Int, Int>) =
        Stats(v.associate { (b, n, k) -> b to LevelCalibration.Counter(n, k) })

    @Test fun belowMinimumSampleShowsNothing() {
        val s = stats(Triple(Band.C1_1, 14, 14))
        assertNull(LevelCalibration.hint(s, Band.C1_1))
        assertNull(LevelCalibration.comfortBand(s))
        assertNull(LevelCalibration.hint(Stats(), Band.B2))
    }

    @Test fun ownBandRateDecidesOnceEnoughAnswersInThatBand() {
        val s = stats(Triple(Band.C1_1, 10, 10), Triple(Band.C1_2, 6, 2), Triple(Band.B2, 5, 4))
        assertEquals(Hint.EASIER, LevelCalibration.hint(s, Band.C1_1))
        assertEquals(Hint.HARDER, LevelCalibration.hint(s, Band.C1_2))
        assertEquals(Hint.FITTING, LevelCalibration.hint(s, Band.B2)) // 0.8: between the thresholds
    }

    @Test fun bandWithoutOwnDataIsPlacedAgainstTheComfortBand() {
        val s = stats(Triple(Band.B2, 8, 8), Triple(Band.C1_1, 8, 6)) // comfort = C1_1 (0.75)
        assertEquals(Band.C1_1, LevelCalibration.comfortBand(s))
        assertEquals(Hint.HARDER, LevelCalibration.hint(s, Band.C2))
        assertEquals(Hint.HARDER, LevelCalibration.hint(s, Band.C1_2))
        assertEquals(Hint.EASIER, LevelCalibration.hint(stats(Triple(Band.C1_1, 8, 8), Triple(Band.C1_2, 8, 6)), Band.B2))
    }

    @Test fun comfortFallsBackToShiftedMeanWhenNoBandHasEnoughData() {
        // 3 answers in each of 5 bands is not possible with 4 bands; use 4+4+4+4 = 16, each under MIN_PER_BAND.
        val weak = stats(Triple(Band.B2, 4, 1), Triple(Band.C1_1, 4, 1), Triple(Band.C1_2, 4, 1), Triple(Band.C2, 4, 1))
        // mean ordinal 1.5 rounds to 2, overall 0.25 < HARD_RATE shifts down one: C1_1.
        assertEquals(Band.C1_1, LevelCalibration.comfortBand(weak))
    }

    @Test fun recordCountsAndDecaysRecentAnswers() {
        var s = Stats()
        repeat(LevelCalibration.DECAY_AT - 1) { s = LevelCalibration.record(s, Band.B2, true) }
        assertEquals(LevelCalibration.DECAY_AT - 1, s.byBand.getValue(Band.B2).answered)
        s = LevelCalibration.record(s, Band.B2, false)
        val c = s.byBand.getValue(Band.B2)
        assertEquals(LevelCalibration.DECAY_AT / 2, c.answered)
        assertTrue(c.correct <= c.answered)
        assertTrue(s.byBand[Band.C1_1] == null)
    }

    @Test fun encodeDecodeRoundTripAndMalformedInput() {
        val s = stats(Triple(Band.B2, 10, 9), Triple(Band.C1_2, 8, 5))
        assertEquals(s, LevelCalibration.decode(LevelCalibration.encode(s)))
        assertEquals(Stats(), LevelCalibration.decode(null))
        assertEquals(Stats(), LevelCalibration.decode("garbage;B2:x:1;B2:3:9;NOPE:1:1;B2:-1:0"))
        assertEquals(stats(Triple(Band.C1_1, 2, 1)), LevelCalibration.decode("junk;C1_1:2:1"))
    }

    @Test fun orderByFitSortsByDistanceEasierFirstUnknownLastAndIsStable() {
        val items = listOf("c2", "unknown", "b2", "c11a", "c12", "c11b")
        val bands = mapOf("c2" to Band.C2, "b2" to Band.B2, "c11a" to Band.C1_1, "c11b" to Band.C1_1, "c12" to Band.C1_2)
        val out = LevelCalibration.orderByFit(items, Band.C1_1) { bands[it] }
        assertEquals(listOf("c11a", "c11b", "b2", "c12", "c2", "unknown"), out)
    }

    @Test fun orderByFitWithoutComfortLeavesOrderUnchanged() {
        val items = listOf("a", "b", "c")
        assertEquals(items, LevelCalibration.orderByFit(items, null) { Band.C2 })
    }

    @Test fun reversibleBecauseTheSourceListIsNeverMutated() {
        val items = listOf("x", "y")
        LevelCalibration.orderByFit(items, Band.B2) { if (it == "x") Band.C2 else Band.B2 }
        assertEquals(listOf("x", "y"), items)
    }
}
