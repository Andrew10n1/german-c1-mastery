package com.example

import com.example.domain.engine.C1DifficultyProfile
import com.example.domain.engine.C1DifficultyProfiler
import com.example.domain.engine.WritingRevisionLoop
import org.junit.Assert.assertEquals
import org.junit.Test

/**
 * Pure-JVM coverage of the difficulty profiles (doc 1 §9 P2): evidence
 * thresholds, the honest no-evidence default and profile-driven loop
 * targets.
 */
class C1DifficultyProfilesTest {

    @Test
    fun `without enough evidence the profile is CORE and never a guess`() {
        assertEquals(C1DifficultyProfile.CORE, C1DifficultyProfiler.select(0, null))
        assertEquals(C1DifficultyProfile.CORE, C1DifficultyProfiler.select(2, 40))
        assertEquals(C1DifficultyProfile.CORE, C1DifficultyProfiler.select(2, 95))
    }

    @Test
    fun `low recent average selects BRIDGE`() {
        assertEquals(C1DifficultyProfile.BRIDGE, C1DifficultyProfiler.select(5, 58))
        assertEquals(C1DifficultyProfile.BRIDGE, C1DifficultyProfiler.select(3, 64))
    }

    @Test
    fun `strong recent average selects STRETCH`() {
        assertEquals(C1DifficultyProfile.STRETCH, C1DifficultyProfiler.select(4, 90))
        assertEquals(C1DifficultyProfile.STRETCH, C1DifficultyProfiler.select(3, 85))
    }

    @Test
    fun `mid recent average stays CORE`() {
        assertEquals(C1DifficultyProfile.CORE, C1DifficultyProfiler.select(6, 72))
        assertEquals(C1DifficultyProfile.CORE, C1DifficultyProfiler.select(3, 84))
        assertEquals(C1DifficultyProfile.CORE, C1DifficultyProfiler.select(3, 65))
    }

    @Test
    fun `loop targets follow the profile while the rubric stays untouched`() {
        val bridge = WritingRevisionLoop.forProfile(C1DifficultyProfile.BRIDGE)
        val core = WritingRevisionLoop.forProfile(C1DifficultyProfile.CORE)
        val stretch = WritingRevisionLoop.forProfile(C1DifficultyProfile.STRETCH)

        assertEquals(70, bridge.targetScorePercent)
        assertEquals(60, bridge.dimensionFloorPercent)
        assertEquals(80, core.targetScorePercent)
        assertEquals(70, core.dimensionFloorPercent)
        assertEquals(85, stretch.targetScorePercent)
        assertEquals(78, stretch.dimensionFloorPercent)
    }

    @Test
    fun `profiles resolve by id for persistence`() {
        assertEquals(C1DifficultyProfile.BRIDGE, C1DifficultyProfile.fromId("bridge"))
        assertEquals(null, C1DifficultyProfile.fromId("c2"))
    }
}
