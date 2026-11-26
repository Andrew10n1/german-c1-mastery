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
 * Default beat-type mapping contract. The article lesson's pre-reading prediction
 * beat assigns DISCOVER explicitly; the generic DailyBeatType mapping still has
 * no DISCOVER type and must never mislabel authentic media listening as discovery.
 * The global seven-stage composer is not yet guaranteed across session paths.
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
        assertTrue("The default beat-type map has no dedicated Discover type; article lessons assign it explicitly", SessionPhase.DISCOVER !in reachable)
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
