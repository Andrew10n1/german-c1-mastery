package com.example

import com.example.domain.engine.IrtCalibration
import com.example.domain.engine.PsychometricMathEngine
import org.junit.Assert.assertArrayEquals
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

/**
 * 2 Dec 2026, Instinct, lane G (level calibration).
 *
 * Pins the fitting guards in `IrtCalibration.fitTierOffsets`, which fits
 * per-tier difficulty offsets from the learner's answer log and feeds
 * `PsychometricMathEngine.tierBetaOffsets`:
 *
 *  - a tier with fewer than MIN_ANSWERS answers keeps a zero offset, so a
 *    handful of answers cannot move the difficulty scale
 *  - offsets are always bounded to [-MAX_OFFSET, MAX_OFFSET], even for
 *    degenerate answer logs (all correct / all wrong)
 *  - higher observed accuracy at a tier lowers that tier's fitted offset
 *  - the fit is pure (regression pin for D-32, 29 Nov 2026): it must not
 *    read or write the shared volatile engine state, so a concurrent plan
 *    build never sees zeroed offsets mid-fit
 *
 * Pure JVM, no Robolectric; CI is the compile/test proof.
 */
class IrtCalibrationFittingTest {

    private fun answers(tier: Int, n: Int, correct: Boolean): List<Pair<Int, Boolean>> =
        (1..n).map { tier to correct }

    @Test
    fun tiersBelowMinAnswersKeepZeroOffset() {
        val result = IrtCalibration.fitTierOffsets(
            answers = answers(tier = 2, n = IrtCalibration.MIN_ANSWERS - 1, correct = false),
            meanTheta = 0f
        )
        assertArrayEquals(FloatArray(4), result, 0f)
    }

    @Test
    fun offsetsStayBoundedForDegenerateLogs() {
        val allWrong = IrtCalibration.fitTierOffsets(
            answers = answers(tier = 1, n = 500, correct = false) + answers(tier = 3, n = 500, correct = false),
            meanTheta = 0f
        )
        val allRight = IrtCalibration.fitTierOffsets(
            answers = answers(tier = 2, n = 500, correct = true) + answers(tier = 4, n = 500, correct = true),
            meanTheta = 0f
        )
        (allWrong + allRight).forEach { offset ->
            assertTrue("offset above bound", offset <= IrtCalibration.MAX_OFFSET)
            assertTrue("offset below bound", offset >= -IrtCalibration.MAX_OFFSET)
        }
    }

    @Test
    fun higherAccuracyLowersTheFittedOffset() {
        val strong = IrtCalibration.fitTierOffsets(
            answers = (1..200).map { 2 to (it % 10 != 0) }, // 90% correct
            meanTheta = 0f
        )
        val weak = IrtCalibration.fitTierOffsets(
            answers = (1..200).map { 2 to (it % 10 == 0) }, // 10% correct
            meanTheta = 0f
        )
        assertTrue(
            "strong tier evidence should fit a lower difficulty offset than weak evidence",
            strong[1] < weak[1]
        )
    }

    @Test
    fun fitDoesNotReadOrWriteSharedEngineState() {
        val sentinelOffsets = floatArrayOf(0.31f, -0.22f, 0.15f, -0.05f)
        val sentinelDiscriminations = floatArrayOf(0.9f, 1.1f, 1.3f, 1.5f)
        val savedOffsets = PsychometricMathEngine.tierBetaOffsets
        val savedDiscriminations = PsychometricMathEngine.tierDiscriminations
        try {
            PsychometricMathEngine.tierBetaOffsets = sentinelOffsets.copyOf()
            PsychometricMathEngine.tierDiscriminations = sentinelDiscriminations.copyOf()

            val log = answers(tier = 1, n = 60, correct = true) + answers(tier = 4, n = 60, correct = false)
            val withSentinels = IrtCalibration.fitTierOffsets(log, meanTheta = 0.4f)

            // The fit must be identical to one computed against clean state,
            // and the shared state must be untouched afterwards.
            PsychometricMathEngine.tierBetaOffsets = FloatArray(4)
            PsychometricMathEngine.tierDiscriminations = FloatArray(0)
            val withCleanState = IrtCalibration.fitTierOffsets(log, meanTheta = 0.4f)

            assertArrayEquals(withCleanState, withSentinels, 1e-6f)
            assertArrayEquals(FloatArray(4), PsychometricMathEngine.tierBetaOffsets, 0f)
            assertEquals(0, PsychometricMathEngine.tierDiscriminations.size)
        } finally {
            PsychometricMathEngine.tierBetaOffsets = savedOffsets
            PsychometricMathEngine.tierDiscriminations = savedDiscriminations
        }
    }
}
