package com.example

import com.example.domain.engine.ExerciseFeedback
import com.example.domain.engine.ExerciseFeedback.Rating
import com.example.domain.engine.ExerciseFeedbackStore
import com.example.domain.engine.LevelCalibration
import com.example.domain.engine.TextLevelEstimator.Band
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

/** Pure tests for the one-tap exercise feedback (8 Dec 2026). UNRUN: no JDK/SDK in the authoring sandbox. */
class ExerciseFeedbackTest {
    @After fun tearDown() = ExerciseFeedbackStore.clear()

    @Test fun tagsAreTheFourDocumentedOnes() {
        assertEquals(listOf("easy", "fit", "hard", "unclear"), Rating.entries.map { it.tag })
        assertEquals(listOf("Zu leicht", "Passend", "Zu schwer", "Unklar"), Rating.entries.map { it.labelDe })
    }

    @Test fun countsPerBandAndOnlyUnclearFlagsTheItem() {
        var s = ExerciseFeedback.Stats()
        s = ExerciseFeedback.record(s, "ax_1", Band.C1_1, Rating.EASY)
        s = ExerciseFeedback.record(s, "ax_2", Band.C1_1, Rating.HARD)
        s = ExerciseFeedback.record(s, "ax_3", Band.B2, Rating.FIT)
        assertEquals(ExerciseFeedback.Tally(easy = 1, hard = 1), s.byBand[Band.C1_1])
        assertEquals(ExerciseFeedback.Tally(fit = 1), s.byBand[Band.B2])
        assertTrue(s.flagged.isEmpty())
        s = ExerciseFeedback.record(s, "ax_4", Band.C2, Rating.UNCLEAR)
        assertEquals(setOf("ax_4"), s.flagged)
    }

    @Test fun nullBandKeepsOnlyTheFlag() {
        val s = ExerciseFeedback.record(ExerciseFeedback.Stats(), "ax_9", null, Rating.UNCLEAR)
        assertTrue(s.byBand.isEmpty())
        assertEquals(setOf("ax_9"), s.flagged)
    }

    @Test fun easyAndHardNudgeTheBandRateFitAndUnclearDoNot() {
        val base = LevelCalibration.Stats(mapOf(Band.C1_1 to LevelCalibration.Counter(10, 7)))
        assertEquals(LevelCalibration.Counter(11, 8), ExerciseFeedback.nudge(base, Band.C1_1, Rating.EASY).byBand[Band.C1_1])
        assertEquals(LevelCalibration.Counter(11, 7), ExerciseFeedback.nudge(base, Band.C1_1, Rating.HARD).byBand[Band.C1_1])
        assertEquals(base, ExerciseFeedback.nudge(base, Band.C1_1, Rating.FIT))
        assertEquals(base, ExerciseFeedback.nudge(base, Band.C1_1, Rating.UNCLEAR))
        assertNull(ExerciseFeedback.calibrationSignal(Rating.FIT))
    }

    @Test fun flaggedListIsFifoCappedAndDeduplicated() {
        var s = ExerciseFeedback.Stats()
        for (i in 0 until ExerciseFeedback.MAX_FLAGGED + 5) s = ExerciseFeedback.record(s, "id$i", null, Rating.UNCLEAR)
        assertEquals(ExerciseFeedback.MAX_FLAGGED, s.flagged.size)
        assertFalse("id0" in s.flagged)
        assertTrue("id${ExerciseFeedback.MAX_FLAGGED + 4}" in s.flagged)
        val again = ExerciseFeedback.record(s, "id10", null, Rating.UNCLEAR)
        assertEquals(s.flagged.size, again.flagged.size)
        assertEquals("id10", again.flagged.last())
    }

    @Test fun encodingRoundTripsAndSkipsMalformedParts() {
        val s = ExerciseFeedback.record(ExerciseFeedback.record(ExerciseFeedback.Stats(), "a", Band.B2, Rating.EASY), "b", Band.C2, Rating.UNCLEAR)
        assertEquals(s.byBand, ExerciseFeedback.decodeTallies(ExerciseFeedback.encodeTallies(s)))
        assertEquals(s.flagged, ExerciseFeedback.decodeFlagged(ExerciseFeedback.encodeFlagged(s.flagged)))
        val decoded = ExerciseFeedback.decodeTallies("B2:1:2:3:4;X:1:1:1:1;C2:1:2;C1_1:-1:0:0:0;C1_2:a:b:c:d")
        assertEquals(mapOf(Band.B2 to ExerciseFeedback.Tally(1, 2, 3, 4)), decoded)
        assertTrue(ExerciseFeedback.decodeTallies(null).isEmpty())
        assertTrue(ExerciseFeedback.decodeFlagged("").isEmpty())
    }

    @Test fun storeAnswersIsFlaggedByItemId() {
        assertFalse(ExerciseFeedbackStore.isFlagged("ax_1"))
        ExerciseFeedbackStore.markFlagged("ax_1")
        assertTrue(ExerciseFeedbackStore.isFlagged("ax_1"))
        assertEquals(1, ExerciseFeedbackStore.flaggedCount())
        ExerciseFeedbackStore.replaceFlagged(setOf("ax_2"))
        assertFalse(ExerciseFeedbackStore.isFlagged("ax_1"))
        assertTrue(ExerciseFeedbackStore.isFlagged("ax_2"))
    }
}
