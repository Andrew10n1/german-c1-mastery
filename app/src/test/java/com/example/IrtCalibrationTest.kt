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

    @Test fun fittingIgnoresPreviouslyFittedGlobals() {
        // D-32: the fitter must be a pure function of its inputs. The old code
        // zeroed the shared globals during the fit (restoring them in `finally`),
        // so a concurrent reader saw zeroed offsets mid-fit; these assertions
        // pin the new contract. (The race window itself is not deterministically
        // reproducible in a unit test — the protection is structural: the
        // fitter no longer writes any global.)
        val answers = List(100) { 3 to (it < 95) } + List(100) { 4 to (it < 30) }
        PsychometricMathEngine.tierBetaOffsets = floatArrayOf(0.5f, -0.4f, 0.3f, -0.2f)
        PsychometricMathEngine.tierDiscriminations = floatArrayOf(2.0f, 2.0f, 2.0f, 2.0f)
        PsychometricMathEngine.archetypeBetaOffsets = mapOf("other" to 0.5f)
        try {
            val fitted = IrtCalibration.fitTierOffsets(answers, 0f)
            assertTrue(
                "fit must not mutate the shared tier offsets",
                PsychometricMathEngine.tierBetaOffsets.contentEquals(floatArrayOf(0.5f, -0.4f, 0.3f, -0.2f))
            )
            assertTrue(
                "fit must not mutate the shared discriminations",
                PsychometricMathEngine.tierDiscriminations.contentEquals(floatArrayOf(2.0f, 2.0f, 2.0f, 2.0f))
            )
            assertTrue(
                "explicit zero offsets must read the tier defaults even with fitted globals installed",
                PsychometricMathEngine.difficultyToBeta(2, FloatArray(4)) == -0.25f
            )
            PsychometricMathEngine.tierBetaOffsets = FloatArray(4)
            PsychometricMathEngine.tierDiscriminations = FloatArray(0)
            PsychometricMathEngine.archetypeBetaOffsets = emptyMap()
            val refitted = IrtCalibration.fitTierOffsets(answers, 0f)
            assertTrue(
                "fit must depend only on the answers, not on previously fitted globals",
                fitted.contentEquals(refitted)
            )
        } finally {
            PsychometricMathEngine.tierBetaOffsets = FloatArray(4)
            PsychometricMathEngine.tierDiscriminations = FloatArray(0)
            PsychometricMathEngine.archetypeBetaOffsets = emptyMap()
        }
    }
}
