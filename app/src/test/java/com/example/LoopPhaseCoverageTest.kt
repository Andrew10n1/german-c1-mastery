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
 * Discover→…→Adapt loop coverage (traceability row: loop connects every feature):
 * every session phase of the §7.9 loop must be reachable from at least one daily
 * beat type, and the mapping must be total over all beat types.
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
    fun everyLoopPhaseIsReachableFromAtLeastOneBeat() {
        val reachable = allBeatTypes
            .map { StintSequenceOptimizer.naturalPhase(beat(it)) }
            .toSet()
        val missing = SessionPhase.entries - reachable
        assertTrue(
            "Loop phases with no producing beat: $missing",
            missing.isEmpty()
        )
    }

    @Test
    fun loopOpensWithDiscoverAndCoversProduceRefineRetain() {
        val byPhase = allBeatTypes.associate {
            StintSequenceOptimizer.naturalPhase(beat(it)) to it
        }
        assertEquals(DailyBeatType.NATIVE_MEDIA_IMMERSION, byPhase.getValue(SessionPhase.DISCOVER))
        assertTrue(byPhase.containsKey(SessionPhase.PRODUCE))
        assertTrue(byPhase.containsKey(SessionPhase.REFINE))
        assertTrue(byPhase.containsKey(SessionPhase.RETAIN))
        // Transfer stages exist both as live tactical and delayed transfer beats.
        assertTrue(allBeatTypes.contains(DailyBeatType.LIVE_TACTICAL_TRANSFER))
        assertTrue(allBeatTypes.contains(DailyBeatType.DELAYED_TRANSFER))
    }
}
