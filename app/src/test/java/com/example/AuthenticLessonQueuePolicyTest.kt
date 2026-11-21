package com.example

import com.example.domain.engine.AuthenticLessonQueuePolicy
import com.example.domain.engine.DailyBeatType
import com.example.domain.engine.DailySessionBeat
import com.example.domain.model.C1Pillar
import org.junit.Assert.*
import org.junit.Test

class AuthenticLessonQueuePolicyTest {
    private fun beat(id: String, score: Float, minutes: Int, ordinal: Int? = null) = DailySessionBeat(
        id, 0, DailyBeatType.SPONTANEOUS_SPEAKING, id, "Test", minutes, C1Pillar.RHETORIK,
        evPerMinute = score, authenticLessonId = ordinal?.let { "lesson" },
        authenticLessonStageId = ordinal?.let { "stage_$it" }, authenticLessonStageOrdinal = ordinal
    )
    private val lesson = listOf(beat("listen", 20f, 8, 0), beat("react", 20f, 7, 1), beat("precision", 20f, 5, 2))

    @Test fun connectedUnitKeepsItsOrder() {
        val selected = AuthenticLessonQueuePolicy.select(listOf(beat("other", 22f, 4)), lesson.reversed(), 25, 5, false)
        assertEquals(listOf("listen", "react", "precision"), selected!!.map { it.id })
    }
    @Test fun shortModeSelectsExactlyOneCompleteNextStage() {
        val selected = AuthenticLessonQueuePolicy.select(emptyList(), lesson, 8, 2, false)
        assertEquals(listOf("listen"), selected!!.map { it.id })
        assertEquals(8, selected.sumOf { it.estimatedMinutes })
        assertTrue(selected.first().title.startsWith("Kurzlektion"))
    }
    @Test fun tooShortBudgetDoesNotTruncateTask() {
        assertNull(AuthenticLessonQueuePolicy.select(emptyList(), lesson, 5, 2, false))
    }
    @Test fun acuteRepairOverridesLesson() {
        assertNull(AuthenticLessonQueuePolicy.select(emptyList(), lesson, 25, 5, true))
    }
    @Test fun wholeUnitLosesToHigherValueAlternative() {
        assertNull(AuthenticLessonQueuePolicy.select(listOf(beat("urgent", 100f, 4)), lesson, 25, 5, false))
    }
}
