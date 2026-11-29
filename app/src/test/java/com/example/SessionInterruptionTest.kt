package com.example

import com.example.domain.engine.DailyBeatType
import com.example.domain.engine.DailySessionBeat
import com.example.domain.engine.SessionController
import com.example.domain.engine.SessionPhase
import com.example.domain.model.C1Pillar
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

/**
 * Interruption handling (traceability row: session survives navigation/interruption).
 * Simulates a process kill mid-stint: a new SessionController is rebuilt from persisted
 * state (restored completed beat ids + beat index) and must resume without losing or
 * double-counting progress.
 */
class SessionInterruptionTest {

    private fun beat(index: Int) = DailySessionBeat(
        id = "beat-$index",
        sectorNumber = 1,
        beatType = DailyBeatType.entries[index % DailyBeatType.entries.size],
        title = "Beat $index",
        controllerReason = "test",
        estimatedMinutes = 10,
        targetPillar = C1Pillar.RHETORIK
    )

    private fun queue(size: Int) = (0 until size).map(::beat)

    @Test
    fun restoresSkippedBeatsWithoutMasteryCompletion() {
        val beats = queue(4)
        val skippedIds = setOf("beat-0", "beat-2")
        val resumed = SessionController(
            queue = beats,
            initialBeatIndex = 0,
            restoredCompletedBeatIds = setOf("beat-1"),
            restoredSkippedBeatIds = skippedIds
        )
        assertEquals(1, resumed.completedCount)
        assertEquals(4, resumed.totalCount)
        assertEquals("beat-3", resumed.activeBeat?.id)
        assertTrue(resumed.isStintCompleted.not())
    }

    @Test
    fun allSkippedBeatsEndNavigationWithoutCompletionCredit() {
        val beats = queue(3)
        val resumed = SessionController(
            queue = beats,
            restoredSkippedBeatIds = beats.map { it.id }.toSet()
        )
        assertEquals(0, resumed.completedCount)
        assertNull(resumed.activeBeat)
        assertTrue(resumed.isStintCompleted)
    }

    @Test
    fun completedIdsTakePrecedenceOverRestoredSkippedIds() {
        val beats = queue(3)
        val resumed = SessionController(
            queue = beats,
            initialBeatIndex = 0,
            restoredCompletedBeatIds = setOf("beat-1"),
            restoredSkippedBeatIds = setOf("beat-1", "beat-2")
        )
        assertEquals(1, resumed.completedCount)
        assertEquals("beat-0", resumed.activeBeat?.id)
        resumed.skipBeat()
        // Every beat is now completed or skipped, so the stint is finished:
        assertNull(resumed.activeBeat)
        assertTrue(resumed.isStintCompleted)
    }

    @Test
    fun resumesAfterInterruptionWithoutRepeatingCompletedBeats() {
        val beats = queue(5)
        val first = SessionController(beats)
        first.completeBeat(beats[0])
        first.completeBeat(beats[1])

        // Process killed here; persisted state: completed ids {beat-0, beat-1}, next index 2.
        val resumed = SessionController(
            queue = beats,
            initialBeatIndex = 2,
            restoredCompletedBeatIds = setOf("beat-0", "beat-1")
        )

        assertEquals(2, resumed.completedCount)
        assertEquals("beat-2", resumed.activeBeat?.id)
    }


    @Test
    fun resumesInsideTheSevenStageJourneyWithoutRepeatingCompletedPhases() {
        val beats = SessionPhase.LOOP.mapIndexed { index, phase ->
            beat(index).copy(
                sessionPhase = phase,
                authenticLessonId = "lesson-seven-stage",
                authenticLessonStageId = "lesson-seven-stage-stage-$index",
                authenticLessonStageOrdinal = index,
                playableDurationSeconds = 45
            )
        }
        val first = SessionController(beats)
        beats.take(4).forEach(first::completeBeat)

        // Persisted progress after a process interruption: Discover through Listen are done.
        val resumed = SessionController(
            queue = beats,
            initialBeatIndex = 4,
            restoredCompletedBeatIds = beats.take(4).map { it.id }.toSet()
        )

        assertEquals(4, resumed.completedCount)
        assertEquals("beat-4", resumed.activeBeat?.id)
        assertEquals(SessionPhase.PRODUCE, resumed.activeBeat?.sessionPhase)
        assertEquals(
            SessionPhase.LOOP.drop(4),
            beats.drop(4).mapNotNull { it.sessionPhase }
        )
    }

    @Test
    fun freshResumeHonoursInitialBeatIndex() {
        // D-35: a fresh resume at index 2 (no stored progress) used to
        // restart from beat-0 — initialBeatIndex was never read.
        val beats = queue(5)
        val resumed = SessionController(queue = beats, initialBeatIndex = 2)
        assertEquals(0, resumed.completedCount)
        assertEquals("beat-2", resumed.activeBeat?.id)
        assertEquals(setOf("beat-0", "beat-1"), resumed.skippedBeatIds)
        assertTrue(resumed.isStintCompleted.not())
    }

    @Test
    fun duplicateBeatIdsDoNotBlockCompletion() {
        // D-36: with a duplicate id the resolved-set size could never
        // equal the list size, so isStintCompleted stayed false while
        // activeBeat was already null.
        val beats = listOf(beat(0), beat(1), beat(1))
        val controller = SessionController(queue = beats)
        controller.completeBeat(beats[0])
        controller.skipBeat()
        assertNull(controller.activeBeat)
        assertTrue(controller.isStintCompleted)
    }

    @Test
    fun restoredIdsOutsideTheQueueAreIgnored() {
        val resumed = SessionController(
            queue = queue(3),
            initialBeatIndex = 0,
            restoredCompletedBeatIds = setOf("beat-0", "stale-beat-9")
        )

        assertEquals(1, resumed.completedCount)
        assertEquals(3, resumed.totalCount)
    }

    @Test
    fun completedStintStaysCompletedAfterRestore() {
        val beats = queue(2)
        val first = SessionController(beats)
        first.completeBeat(beats[0])
        first.completeBeat(beats[1])
        assertTrue(first.isStintCompleted)

        val resumed = SessionController(
            queue = beats,
            initialBeatIndex = beats.size,
            restoredCompletedBeatIds = beats.map { it.id }.toSet()
        )

        assertTrue(resumed.isStintCompleted)
        assertNull(resumed.activeBeat)
    }
}
