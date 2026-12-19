package com.example.ui.screens

import com.example.data.local.LearningObservationEntity
import com.example.ui.ds.DaylightSkill
import java.time.LocalDate
import java.time.ZoneId
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class DaylightProgressTest {
    private val zone = ZoneId.of("Europe/Berlin")
    private val today = LocalDate.of(2026, 12, 2)

    private fun obs(type: String, day: LocalDate, valid: Boolean = true) = LearningObservationEntity(
        observationId = "$type-$day-$valid",
        sessionId = null,
        taskType = type,
        itemVersion = "v1",
        pillarId = null,
        scorePercent = 80,
        dimensionsJson = "{}",
        rawEvidenceJson = "{}",
        evaluatorVersion = "t",
        confidence = 1f,
        isValid = valid,
        validityReason = null,
        promptId = null,
        recordingUri = null,
        createdAt = day.atTime(12, 0).atZone(zone).toInstant().toEpochMilli()
    )

    @Test
    fun skillMapping() {
        assertEquals(DaylightSkill.SPRECHEN, DaylightProgress.skillOf("SPONTANEOUS_SPEAKING"))
        assertEquals(DaylightSkill.SCHREIBEN, DaylightProgress.skillOf("WRITING_REVISION"))
        assertEquals(DaylightSkill.HOEREN, DaylightProgress.skillOf("MEDIA_COMPREHENSION"))
        assertEquals(DaylightSkill.LESEN, DaylightProgress.skillOf("READING_CARD"))
        assertEquals(DaylightSkill.LESEN, DaylightProgress.skillOf("AUTHENTIC_LESSON_STAGE"))
        assertNull(DaylightProgress.skillOf("MEDIATION"))
        assertNull(DaylightProgress.skillOf("VOCABULARY_RECALL"))
        assertNull(DaylightProgress.skillOf("SRS_RECALL"))
    }

    @Test
    fun doneTodayIgnoresInvalidAndYesterday() {
        val list = listOf(
            obs("READING_CARD", today),
            obs("WRITING", today, valid = false),
            obs("SPONTANEOUS_SPEAKING", today.minusDays(1))
        )
        assertEquals(setOf(DaylightSkill.LESEN), DaylightProgress.doneToday(list, today, zone))
    }

    @Test
    fun coverageWindowEdges() {
        val list = listOf(
            obs("READING_CARD", today.minusDays(29)),
            obs("READING_CARD", today.minusDays(30)),
            obs("READING_CARD", today.minusDays(29)),
            obs("MEDIA_COMPREHENSION", today)
        )
        val c = DaylightProgress.coverage30(list, today, zone)
        assertEquals(1 / 30f, c.getValue(DaylightSkill.LESEN), 0.0001f)
        assertEquals(1 / 30f, c.getValue(DaylightSkill.HOEREN), 0.0001f)
        assertEquals(0f, c.getValue(DaylightSkill.SPRECHEN), 0f)
    }

    @Test
    fun progressSummaryReportsOnlyObservedPractice() {
        assertEquals("Heute ist noch keine Übung erfasst.", DaylightProgress.practiceEvidenceLine(emptySet()))
        assertEquals(DaylightSkill.SPRECHEN.labelDe, DaylightProgress.practiceEvidenceLine(setOf(DaylightSkill.SPRECHEN)))
        assertEquals(DaylightSkill.entries.joinToString(", ") { it.labelDe },
            DaylightProgress.practiceEvidenceLine(DaylightSkill.entries.toSet()))
    }

    @Test
    fun sessionLineStates() {
        assertEquals("Als Nächstes: Lesen.", DaylightProgress.sessionLine(emptySet()))
        assertEquals(
            "Lesen erledigt. Als Nächstes: Hören.",
            DaylightProgress.sessionLine(setOf(DaylightSkill.LESEN))
        )
        assertTrue(DaylightProgress.sessionLine(DaylightSkill.entries.toSet()).startsWith("Alles erledigt"))
    }
}
