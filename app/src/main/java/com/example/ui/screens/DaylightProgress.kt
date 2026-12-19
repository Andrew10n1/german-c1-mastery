package com.example.ui.screens

import com.example.data.local.LearningObservationEntity
import com.example.ui.ds.DaylightSkill
import java.time.Instant
import java.time.LocalDate
import java.time.ZoneId

/**
 * Today's session steps and 30-day skill coverage, derived from the app's own learning
 * observations (one row per evaluated task, with taskType and createdAt). No new storage:
 * the records already exist. Pure functions so they can be unit-tested.
 * UNCOMPILED unless CI is green (2 Dec 2026, Instinct).
 */
object DaylightProgress {
    /** Maps a stored taskType to the skill it trains. Vocabulary-only tasks map to null. */
    fun skillOf(taskType: String): DaylightSkill? {
        val t = taskType.uppercase()
        return when {
            t.contains("SPEAK") -> DaylightSkill.SPRECHEN
            t.startsWith("WRITING") -> DaylightSkill.SCHREIBEN
            t.startsWith("LISTEN") || t == "MEDIA" || t == "MEDIA_COMPREHENSION" ||
                t == "MEDIA_FREE_RESPONSE" || t == "MEDIA_JOURNALISM" -> DaylightSkill.HOEREN
            t.startsWith("READING") || t == "EXPOSURE" || t.startsWith("AUTHENTIC") -> DaylightSkill.LESEN
            else -> null
        }
    }

    private fun dayOf(createdAt: Long, zone: ZoneId): LocalDate =
        Instant.ofEpochMilli(createdAt).atZone(zone).toLocalDate()

    /** Skills with at least one valid observation today. */
    fun doneToday(
        observations: List<LearningObservationEntity>,
        today: LocalDate,
        zone: ZoneId = ZoneId.systemDefault()
    ): Set<DaylightSkill> = observations.asSequence()
        .filter { it.isValid && dayOf(it.createdAt, zone) == today }
        .mapNotNull { skillOf(it.taskType) }
        .toSet()

    /** Share of the last 30 days (today included) on which each skill was practised, 0f..1f. */
    fun coverage30(
        observations: List<LearningObservationEntity>,
        today: LocalDate,
        zone: ZoneId = ZoneId.systemDefault()
    ): Map<DaylightSkill, Float> {
        val first = today.minusDays(29)
        val days = HashMap<DaylightSkill, MutableSet<LocalDate>>()
        for (o in observations) {
            if (!o.isValid) continue
            val skill = skillOf(o.taskType) ?: continue
            val d = dayOf(o.createdAt, zone)
            if (d.isBefore(first) || d.isAfter(today)) continue
            days.getOrPut(skill) { HashSet() }.add(d)
        }
        return DaylightSkill.entries.associateWith { (days[it]?.size ?: 0) / 30f }
    }

    /** Reports observed practice without turning coverage into the actual session plan. */
    internal fun practiceEvidenceLine(done: Set<DaylightSkill>): String {
        val labels = DaylightSkill.entries.filter { it in done }.map { it.labelDe }
        return if (labels.isEmpty()) "Heute ist noch keine Übung erfasst." else labels.joinToString(", ")
    }

    /** "Lesen erledigt. Als Nächstes: Hören." and its edge cases. */
    fun sessionLine(done: Set<DaylightSkill>): String {
        val order = DaylightSkill.entries
        val next = order.firstOrNull { it !in done }
        val last = order.lastOrNull { it in done }
        return when {
            next == null -> "Alles erledigt. Das Licht ruht bis morgen."
            last == null -> "Als Nächstes: ${next.labelDe}."
            else -> "${last.labelDe} erledigt. Als Nächstes: ${next.labelDe}."
        }
    }
}
