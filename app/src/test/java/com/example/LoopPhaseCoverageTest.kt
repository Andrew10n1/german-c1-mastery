package com.example

import com.example.domain.engine.DailyBeatType
import com.example.domain.engine.DailySessionBeat
import com.example.domain.engine.SessionPhase
import com.example.domain.engine.StintSequenceOptimizer
import com.example.domain.model.C1Pillar
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

/**
 * Phase mapping contract: every beat type maps to the activity it actually renders.
 * The current set has no dedicated DISCOVER activity; tests must expose that gap
 * rather than mislabeling a media-listening activity as discovery.
 */
class LoopPhaseCoverageTest {

    private fun beat(type: DailyBeatType) = DailySessionBeat(
        id = "beat-${type.name}",
        sectorNumber = 1,
        beatType = type,
        title = type.name,
        controllerReason = "test",
        estimatedMinutes = 10,
        targetPillar = C1Pillar.RHETORIK
    )

    private val allBeatTypes = DailyBeatType.entries

    @Test
    fun mappingIsTotalOverAllBeatTypes() {
        allBeatTypes.forEach { type ->
            val phase = StintSequenceOptimizer.naturalPhase(beat(type))
            assertTrue(
                "naturalPhase must return a phase for $type",
                SessionPhase.entries.contains(phase)
            )
        }
    }

    @Test
    fun mediaImmersionIsListeningAndNotDiscovery() {
        assertEquals(
            SessionPhase.LISTEN,
            StintSequenceOptimizer.naturalPhase(beat(DailyBeatType.NATIVE_MEDIA_IMMERSION))
        )
        val reachable = allBeatTypes.map { StintSequenceOptimizer.naturalPhase(beat(it)) }.toSet()
        assertTrue("A dedicated discovery activity is still missing", SessionPhase.DISCOVER !in reachable)
    }

    @Test
    fun remainingPhasesMapToTheirActualActivityTypes() {
        val byPhase = allBeatTypes.groupBy { StintSequenceOptimizer.naturalPhase(beat(it)) }
        assertTrue(byPhase.containsKey(SessionPhase.INPUT))
        assertTrue(byPhase.containsKey(SessionPhase.LANGUAGE))
        assertTrue(byPhase.containsKey(SessionPhase.LISTEN))
        assertTrue(byPhase.containsKey(SessionPhase.PRODUCE))
        assertTrue(byPhase.containsKey(SessionPhase.REFINE))
        assertTrue(byPhase.containsKey(SessionPhase.RETAIN))
        assertTrue(byPhase.getValue(SessionPhase.PRODUCE).contains(DailyBeatType.SPONTANEOUS_SPEAKING))
        assertTrue(byPhase.getValue(SessionPhase.REFINE).contains(DailyBeatType.LIVE_TACTICAL_TRANSFER))
        assertTrue(byPhase.getValue(SessionPhase.RETAIN).contains(DailyBeatType.ADAPTIVE_PROBE_BURST))
    }
}
