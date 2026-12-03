package com.example

import com.example.domain.engine.ItemCalibration
import com.example.domain.engine.PsychometricMathEngine
import org.junit.Assert.assertArrayEquals
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

/**
 * 2 Dec 2026, Instinct, lane G (level calibration).
 *
 * Pins the fitting guards in `ItemCalibration` (per-archetype difficulty
 * offsets and fitted per-tier discriminations), which feeds
 * `PsychometricMathEngine.archetypeBetaOffsets` / `tierDiscriminations`:
 *
 *  - an archetype with fewer than MIN_ANSWERS trials gets no offset, so a
 *    handful of answers cannot move an item's difficulty
 *  - offsets stay bounded to [-MAX_OFFSET, MAX_OFFSET] for degenerate logs
 *  - higher observed accuracy on an archetype lowers its fitted offset
 *  - discrimination fitting needs MIN_DISCRIMINATION_ANSWERS per tier and at
 *    least three archetypes with 3+ answers each; fitted values stay inside
 *    the documented [0.7, 2.5] band (MIN_A/MAX_A are private constants)
 *  - a tier whose archetype accuracies spread wide fits a lower
 *    discrimination than a tight tier at the same answer count
 *  - both fitters are pure (D-32 regression, 29 Nov 2026): they neither read
 *    nor write the shared volatile engine state
 *
 * Pure JVM, no Robolectric; CI is the compile/test proof.
 */
class ItemCalibrationFittingTest {

    private fun trials(
        archetype: String,
        difficulty: Int,
        n: Int,
        correctEvery: Int // every k-th trial is wrong; 0 = all correct
    ): List<ItemCalibration.Trial> = (1..n).map {
        ItemCalibration.Trial(archetype, difficulty, correctEvery == 0 || it % correctEvery != 0)
    }

    @Test
    fun archetypeBelowMinAnswersGetsNoOffset() {
        val result = ItemCalibration.fitArchetypeOffsets(
            trials = trials("konjunktiv-ii", 2, ItemCalibration.MIN_ANSWERS - 1, correctEvery = 2),
            meanTheta = 0f
        )
        assertFalse(result.containsKey("konjunktiv-ii"))
    }

    @Test
    fun offsetsStayBoundedForDegenerateLogs() {
        val result = ItemCalibration.fitArchetypeOffsets(
            trials = trials("always-wrong", 1, 400, correctEvery = 1) +
                trials("always-right", 4, 400, correctEvery = 0),
            meanTheta = 0f
        )
        assertEquals(2, result.size)
        result.values.forEach { offset ->
            assertTrue(offset <= ItemCalibration.MAX_OFFSET)
            assertTrue(offset >= -ItemCalibration.MAX_OFFSET)
        }
    }

    @Test
    fun higherAccuracyLowersTheFittedOffset() {
        val result = ItemCalibration.fitArchetypeOffsets(
            trials = trials("strong", 2, 200, correctEvery = 10) + // 90% correct
                trials("weak", 2, 200, correctEvery = 1),          // 0% correct
            meanTheta = 0f
        )
        assertTrue(result.getValue("strong") < result.getValue("weak"))
    }

    @Test
    fun discriminationNeedsEnoughAnswersAndArchetypes() {
        // 19 answers in tier 2: below MIN_DISCRIMINATION_ANSWERS.
        val tooFew = ItemCalibration.fitDiscriminations(
            trials = trials("a", 2, 19, correctEvery = 2),
            meanTheta = 0f
        )
        assertArrayEquals(FloatArray(4), tooFew, 0f)

        // Enough answers but only two archetypes with 3+ each: not identifiable.
        val tooNarrow = ItemCalibration.fitDiscriminations(
            trials = trials("a", 2, 15, correctEvery = 2) + trials("b", 2, 15, correctEvery = 3),
            meanTheta = 0f
        )
        assertArrayEquals(FloatArray(4), tooNarrow, 0f)
    }

    @Test
    fun wideAccuracySpreadFitsLowerDiscriminationThanTightSpread() {
        fun archetypeWithAccuracy(name: String, accuracyPercent: Int) =
            (1..20).map {
                ItemCalibration.Trial(name, 2, it * 100 / 20 <= accuracyPercent)
            }
        val wide = ItemCalibration.fitDiscriminations(
            trials = archetypeWithAccuracy("w1", 100) + archetypeWithAccuracy("w2", 50) +
                archetypeWithAccuracy("w3", 0),
            meanTheta = 0f
        )
        val tight = ItemCalibration.fitDiscriminations(
            trials = archetypeWithAccuracy("t1", 55) + archetypeWithAccuracy("t2", 50) +
                archetypeWithAccuracy("t3", 45),
            meanTheta = 0f
        )
        assertTrue(wide[1] > 0f)
        assertTrue(tight[1] > 0f)
        assertTrue("spread tier should fit lower discrimination", wide[1] < tight[1])
        // Documented band [0.7, 2.5] (private MIN_A/MAX_A).
        assertTrue(wide[1] >= 0.7f && wide[1] <= 2.5f)
        assertTrue(tight[1] >= 0.7f && tight[1] <= 2.5f)
    }

    @Test
    fun fittersDoNotReadOrWriteSharedEngineState() {
        val savedBetas = PsychometricMathEngine.tierBetaOffsets
        val savedArchetypes = PsychometricMathEngine.archetypeBetaOffsets
        val savedDiscriminations = PsychometricMathEngine.tierDiscriminations
        try {
            PsychometricMathEngine.tierBetaOffsets = floatArrayOf(0.31f, -0.22f, 0.15f, -0.05f)
            PsychometricMathEngine.archetypeBetaOffsets = mapOf("strong" to 0.4f, "weak" to -0.4f)
            PsychometricMathEngine.tierDiscriminations = floatArrayOf(0.9f, 1.1f, 1.3f, 1.5f)

            val log = trials("strong", 2, 200, correctEvery = 10) +
                trials("weak", 2, 200, correctEvery = 1)
            val offsetsWithSentinels = ItemCalibration.fitArchetypeOffsets(log, meanTheta = 0.3f)
            val discWithSentinels = ItemCalibration.fitDiscriminations(
                trials("a", 2, 20, correctEvery = 2) + trials("b", 2, 20, correctEvery = 3) +
                    trials("c", 2, 20, correctEvery = 4),
                meanTheta = 0.3f
            )

            PsychometricMathEngine.tierBetaOffsets = FloatArray(4)
            PsychometricMathEngine.archetypeBetaOffsets = emptyMap()
            PsychometricMathEngine.tierDiscriminations = FloatArray(0)
            val offsetsClean = ItemCalibration.fitArchetypeOffsets(log, meanTheta = 0.3f)
            val discClean = ItemCalibration.fitDiscriminations(
                trials("a", 2, 20, correctEvery = 2) + trials("b", 2, 20, correctEvery = 3) +
                    trials("c", 2, 20, correctEvery = 4),
                meanTheta = 0.3f
            )

            assertEquals(offsetsClean, offsetsWithSentinels)
            assertArrayEquals(discClean, discWithSentinels, 1e-6f)
            assertArrayEquals(FloatArray(4), PsychometricMathEngine.tierBetaOffsets, 0f)
            assertEquals(emptyMap<String, Float>(), PsychometricMathEngine.archetypeBetaOffsets)
            assertEquals(0, PsychometricMathEngine.tierDiscriminations.size)
        } finally {
            PsychometricMathEngine.tierBetaOffsets = savedBetas
            PsychometricMathEngine.archetypeBetaOffsets = savedArchetypes
            PsychometricMathEngine.tierDiscriminations = savedDiscriminations
        }
    }
}
