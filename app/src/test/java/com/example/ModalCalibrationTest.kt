package com.example

import com.example.domain.engine.LevelCalibration
import com.example.domain.engine.ModalCalibration
import com.example.domain.engine.ModalCalibration.Modality
import com.example.domain.engine.TextLevelEstimator.Band
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Test

/** 10 Dec 2026 (20/10 item 4): listening and speaking results feed the level calibration, reading-only data keeps working. */
class ModalCalibrationTest {
    private fun fill(s: ModalCalibration.Stats, m: Modality, band: Band, correct: Int, wrong: Int): ModalCalibration.Stats {
        var out = s
        repeat(correct) { out = ModalCalibration.record(out, m, band, true) }
        repeat(wrong) { out = ModalCalibration.record(out, m, band, false) }
        return out
    }

    @Test fun legacyReadingOnlyStringDecodesAsReadingAndEncodesToTheNewForm() {
        val legacy = LevelCalibration.encode(LevelCalibration.Stats(mapOf(Band.B2 to LevelCalibration.Counter(10, 9))))
        val decoded = ModalCalibration.decode(legacy)
        assertEquals(10, decoded.of(Modality.READING).total)
        assertEquals(0, decoded.of(Modality.LISTENING).total)
        assertEquals("R=B2:10:9", ModalCalibration.encode(decoded))
        assertEquals(decoded, ModalCalibration.decode(ModalCalibration.encode(decoded)))
    }

    @Test fun eachModalityKeepsItsOwnHint() {
        var s = ModalCalibration.Stats()
        s = fill(s, Modality.READING, Band.C1_1, correct = 18, wrong = 2) // reading is easy at C1.1
        s = fill(s, Modality.LISTENING, Band.C1_1, correct = 5, wrong = 11) // listening is hard at C1.1
        assertEquals(LevelCalibration.Hint.EASIER, ModalCalibration.hint(s, Modality.READING, Band.C1_1))
        assertEquals(LevelCalibration.Hint.HARDER, ModalCalibration.hint(s, Modality.LISTENING, Band.C1_1))
    }

    @Test fun thinModalityFallsBackToPooledEvidenceAndNothingWhenEverythingIsThin() {
        assertNull(ModalCalibration.hint(ModalCalibration.Stats(), Modality.SPEAKING, Band.C1_1))
        var s = fill(ModalCalibration.Stats(), Modality.READING, Band.C1_1, correct = 18, wrong = 2)
        s = fill(s, Modality.SPEAKING, Band.C1_1, correct = 2, wrong = 0) // too few of its own
        assertNotNull(ModalCalibration.hint(s, Modality.SPEAKING, Band.C1_1))
    }

    @Test fun malformedPartsAreSkipped() {
        val s = ModalCalibration.decode("X=B2:1:1|L=garbage|S=C1_2:4:3|R")
        assertEquals(4, s.of(Modality.SPEAKING).total)
        assertEquals(0, s.of(Modality.LISTENING).total)
    }

    @Test fun missionAndPromptLevelLabelsMapToBands() {
        assertEquals(Band.C1_1, ModalCalibration.bandOfLabel("C1.1"))
        assertEquals(Band.C1_2, ModalCalibration.bandOfLabel(" c1.2 "))
        assertEquals(Band.B2, ModalCalibration.bandOfLabel("B2+ -> C1"))
        assertNull(ModalCalibration.bandOfLabel(null))
        assertNull(ModalCalibration.bandOfLabel("A2"))
    }

    @Test fun speakingSuccessUsesThePassMark() {
        assertEquals(true, ModalCalibration.speakingSuccess(70))
        assertEquals(false, ModalCalibration.speakingSuccess(69))
    }
}
