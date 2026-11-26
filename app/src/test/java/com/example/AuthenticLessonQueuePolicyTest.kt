package com.example

import com.example.domain.engine.AuthenticLessonQueuePolicy
import com.example.domain.engine.DailyBeatType
import com.example.domain.engine.DailySessionBeat
import com.example.domain.engine.SessionActivityDurationEstimator
import com.example.domain.engine.SessionPhase
import com.example.domain.model.C1Pillar
import org.junit.Assert.*
import org.junit.Test

class AuthenticLessonQueuePolicyTest {
    private fun beat(id: String, score: Float, minutes: Int, ordinal: Int? = null) = DailySessionBeat(
        id = id, sectorNumber = (ordinal ?: 0) + 1, beatType = DailyBeatType.SPONTANEOUS_SPEAKING,
        title = id, controllerReason = "Test", estimatedMinutes = minutes, targetPillar = C1Pillar.RHETORIK,
        evPerMinute = score, authenticLessonId = ordinal?.let { "lesson" },
        authenticLessonStageId = ordinal?.let { "stage_$it" },
        authenticLessonStageOrdinal = ordinal,
        sessionPhase = ordinal?.let { SessionPhase.LOOP[it] },
        playableDurationSeconds = minutes * 60
    )

    private val lesson = SessionPhase.LOOP.mapIndexed { index, phase ->
        beat(phase.id, 20f, 2, index)
    }

    @Test fun completeSevenPhaseJourneyKeepsItsOrderAndAnchorOverUnrelatedRankedCandidates() {
        val selected = AuthenticLessonQueuePolicy.select(
            listOf(beat("higher-evpm", 100f, 4)), lesson.reversed(), 25, 7, false
        )
        assertEquals(SessionPhase.LOOP.map { it.id }, selected!!.map { it.id })
        assertEquals(SessionPhase.LOOP, selected.map { it.sessionPhase })
        assertEquals(7, selected.size)
    }

    @Test fun timeLimitSelectsAnOrderedPrefixOfWholeActivities() {
        val selected = AuthenticLessonQueuePolicy.select(emptyList(), lesson, 8, 7, false)
        assertEquals(4, selected!!.size)
        assertEquals(8 * 60, SessionActivityDurationEstimator.totalSeconds(selected))
        assertTrue(selected.first().title.startsWith("Kurzlektion"))
        assertEquals((0..3).toList(), selected.map { it.authenticLessonStageOrdinal })
    }

    @Test fun noActivityIsCutAndNoActivityIsSelectedWhenTheFirstCannotFit() {
        val oversized = listOf(beat("first", 20f, 8, 0))
        assertNull(AuthenticLessonQueuePolicy.select(emptyList(), oversized, 5, 7, false))
    }

    @Test fun resumedJourneyCanSelectItsRemainingOrderedPhases() {
        val pending = lesson.drop(3)
        val selected = AuthenticLessonQueuePolicy.select(emptyList(), pending, 8, 7, false)
        assertEquals(SessionPhase.LOOP.drop(3), selected!!.map { it.sessionPhase })
    }

    @Test fun acuteRepairOverridesConnectedLesson() {
        assertNull(AuthenticLessonQueuePolicy.select(emptyList(), lesson, 25, 7, true))
    }
}
