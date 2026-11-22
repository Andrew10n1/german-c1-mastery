package com.example

import com.example.domain.engine.IrtCalibration
import com.example.domain.engine.PsychometricMathEngine
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class IrtCalibrationTest {
    @Test fun guessingFloorMatchesFourOptionChance() {
        assertEquals(0.25f, PsychometricMathEngine.GUESSING_FLOOR, 0f)
    }

    @Test fun tooFewAnswersLeaveTheScaleUntouched() {
        val offsets = IrtCalibration.fitTierOffsets(List(5) { 3 to true }, 0f)
        assertTrue(offsets.all { it == 0f })
    }

    @Test fun easierThanExpectedTierGetsEasierAndHardTierGetsHarder() {
        // Tier 3 answered 95% correct at average ability -> easier than the default; tier 4 at 30% -> harder.
        val answers = List(100) { 3 to (it < 95) } + List(100) { 4 to (it < 30) }
        val offsets = IrtCalibration.fitTierOffsets(answers, 0f)
        assertTrue(offsets[2] < 0f)
        assertTrue(offsets[3] > 0f)
        assertTrue(offsets.all { kotlin.math.abs(it) <= IrtCalibration.MAX_OFFSET })
        assertEquals(0f, offsets[0], 0f)
    }

    @Test fun fittingDoesNotLeaveGlobalStateChanged() {
        PsychometricMathEngine.tierBetaOffsets = FloatArray(4)
        IrtCalibration.fitTierOffsets(List(100) { 2 to true }, 0f)
        assertTrue(PsychometricMathEngine.tierBetaOffsets.all { it == 0f })
    }
}
