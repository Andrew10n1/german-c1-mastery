package com.example

import com.example.domain.engine.*
import com.example.domain.model.C1Pillar
import org.junit.Assert.*
import org.junit.Test

class AuthenticLessonQueueEditorTest {
    private fun beat(id: String, type: DailyBeatType, ordinal: Int? = null) = DailySessionBeat(
        id, 0, type, id, "Test", 5, C1Pillar.RHETORIK,
        authenticLessonId = ordinal?.let { "lesson" },
        authenticLessonStageId = ordinal?.let { "stage_$it" }, authenticLessonStageOrdinal = ordinal
    )
    @Test fun typeEditsCannotDropReorderOrReplaceSelectedStages() {
        val unit = listOf(beat("a", DailyBeatType.SPONTANEOUS_SPEAKING, 0),
            beat("b", DailyBeatType.SPONTANEOUS_SPEAKING, 1))
        val ordinary = beat("other", DailyBeatType.SPONTANEOUS_SPEAKING)
        assertEquals(unit, SessionQueueEditor.resolve(listOf(DailyBeatType.SPONTANEOUS_SPEAKING), unit + ordinary, unit))
    }
    @Test fun dormantLessonStagesCannotBeAddedAsIndependentTypes() {
        val ordinary = beat("other", DailyBeatType.SPONTANEOUS_SPEAKING)
        val dormant = beat("lesson", DailyBeatType.SPONTANEOUS_SPEAKING, 1)
        val result = SessionQueueEditor.resolve(listOf(DailyBeatType.SPONTANEOUS_SPEAKING), listOf(ordinary, dormant), listOf(ordinary))
        assertEquals(listOf("other"), result.map { it.id })
    }
}
