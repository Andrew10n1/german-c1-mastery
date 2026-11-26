package com.example

import com.example.domain.engine.DailyBeatType
import com.example.domain.engine.DailySessionBeat
import com.example.domain.engine.SessionActivityDurationEstimator
import com.example.domain.engine.SessionPhase
import com.example.domain.model.C1Pillar
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class SessionActivityDurationEstimatorTest {
    private fun beat(minutes: Int, seconds: Int? = null) = DailySessionBeat(
        id = "duration-$minutes-$seconds",
        sectorNumber = 1,
        beatType = DailyBeatType.ADAPTIVE_PRODUCTION,
        title = "Duration check",
        controllerReason = "test",
        estimatedMinutes = minutes,
        targetPillar = C1Pillar.NOMEN_VERB,
        sessionPhase = SessionPhase.PRODUCE,
        playableDurationSeconds = seconds
    )

    @Test fun contentSecondsOverrideRoundedDisplayMinutes() {
        val activity = beat(minutes = 5, seconds = 74)
        assertEquals(74, SessionActivityDurationEstimator.estimateSeconds(activity))
        assertEquals(2, SessionActivityDurationEstimator.ceilMinutes(74))
    }

    @Test fun legacyActivitiesKeepTheirAuthoredEstimateUntilTheyHaveContentMetadata() {
        val activity = beat(minutes = 7)
        assertEquals(7 * 60, SessionActivityDurationEstimator.estimateSeconds(activity))
    }

    @Test fun totalSessionTimeUsesSecondsRatherThanAddingRoundedStageMinutes() {
        val activities = listOf(beat(2, 61), beat(2, 62), beat(2, 63))
        assertEquals(186, SessionActivityDurationEstimator.totalSeconds(activities))
        assertEquals(4, SessionActivityDurationEstimator.ceilMinutes(
            SessionActivityDurationEstimator.totalSeconds(activities)
        ))
        assertTrue(SessionActivityDurationEstimator.totalSeconds(activities) < activities.sumOf { it.estimatedMinutes } * 60)
    }
}
