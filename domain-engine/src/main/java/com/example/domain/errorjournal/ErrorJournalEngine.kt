package com.example.domain.errorjournal

/**
 * Fehler-Journal (personal mistake notebook) — Lane H new feature, 2 Dec 2026 (Instinct).
 *
 * Collects the learner's recurring mistakes across all skills (writing feedback,
 * speaking analysis, quiz answers, reconstruction attempts) into one durable,
 * skill-agnostic journal. Pure domain logic: callers persist [MistakeRecord]
 * lists and hand them back in; this engine never stores state itself.
 *
 * Design rules (repo conventions): no fabricated content, no UI copy here —
 * surfaces render their own wording from these neutral data types.
 */

enum class MistakeCategory {
    GRAMMAR,
    GENDER_ARTICLE,
    CASE_ENDING,
    WORD_ORDER,
    WORD_CHOICE,
    SPELLING,
    REGISTER,
    PRONUNCIATION,
}

/** Which skill surface produced the observation. */
enum class MistakeSkill {
    WRITING,
    SPEAKING,
    READING,
    LISTENING,
    QUIZ,
}

/** A new mistake observation before it is merged into the journal. */
data class MistakeObservation(
    val category: MistakeCategory,
    val skill: MistakeSkill,
    val wrongForm: String,
    val correctForm: String,
    /** Optional sentence/context the mistake appeared in (from real session content). */
    val context: String = "",
    val observedAtEpochSec: Long,
)

/** One durable journal entry: the same mistake, merged across sightings. */
data class MistakeRecord(
    /** Stable identity: derived from category + normalized wrong/correct forms. */
    val key: String,
    val category: MistakeCategory,
    val wrongForm: String,
    val correctForm: String,
    val exampleContext: String,
    val occurrences: Int,
    /** Distinct skills this mistake was observed in. */
    val skills: Set<MistakeSkill>,
    val firstSeenEpochSec: Long,
    val lastSeenEpochSec: Long,
    /** Consecutive correct productions of [correctForm] since the last mistake. */
    val consecutiveCorrect: Int = 0,
    /** True once the learner produced the correct form [MASTERY_STREAK] times in a row. */
    val mastered: Boolean = false,
)

/** Ranked journal row for the notebook surface. */
data class JournalDigestEntry(
    val record: MistakeRecord,
    /** Higher = work on this first. Combines frequency, cross-skill spread and recency. */
    val priority: Double,
    val crossSkill: Boolean,
)

const val MASTERY_STREAK: Int = 3

object ErrorJournalEngine {

    /**
     * Stable merge key: category + case-insensitive, whitespace-collapsed forms.
     * Umlauts and ß are preserved (they are meaning-bearing in German), only
     * case and spacing are normalized.
     */
    fun keyOf(category: MistakeCategory, wrongForm: String, correctForm: String): String {
        fun norm(s: String) = s.trim().lowercase().replace(Regex("\\s+"), " ")
        return "${category.name}:${norm(wrongForm)}->${norm(correctForm)}"
    }

    /** Record a new mistake sighting, merging with an existing record when present. */
    fun record(existing: List<MistakeRecord>, observation: MistakeObservation): List<MistakeRecord> {
        val key = keyOf(observation.category, observation.wrongForm, observation.correctForm)
        val current = existing.firstOrNull { it.key == key }
        val merged = if (current == null) {
            MistakeRecord(
                key = key,
                category = observation.category,
                wrongForm = observation.wrongForm.trim(),
                correctForm = observation.correctForm.trim(),
                exampleContext = observation.context,
                occurrences = 1,
                skills = setOf(observation.skill),
                firstSeenEpochSec = observation.observedAtEpochSec,
                lastSeenEpochSec = observation.observedAtEpochSec,
            )
        } else {
            current.copy(
                occurrences = current.occurrences + 1,
                skills = current.skills + observation.skill,
                lastSeenEpochSec = maxOf(current.lastSeenEpochSec, observation.observedAtEpochSec),
                exampleContext = if (observation.context.isNotBlank()) observation.context else current.exampleContext,
                // A fresh mistake resets the mastery streak.
                consecutiveCorrect = 0,
                mastered = false,
            )
        }
        return (existing.filterNot { it.key == key } + merged)
    }

    /**
     * Mark that the learner produced the correct form for a journaled mistake.
     * After [MASTERY_STREAK] consecutive correct productions the record is
     * mastered and leaves the active digest (it stays in the journal).
     * Unknown keys are ignored so callers can apply feedback blindly.
     */
    fun markCorrect(existing: List<MistakeRecord>, key: String): List<MistakeRecord> =
        existing.map { record ->
            if (record.key != key) record
            else {
                val streak = record.consecutiveCorrect + 1
                record.copy(consecutiveCorrect = streak, mastered = streak >= MASTERY_STREAK)
            }
        }

    /** Active (not yet mastered) mistakes seen at least [minOccurrences] times. */
    fun recurring(records: List<MistakeRecord>, minOccurrences: Int = 2): List<MistakeRecord> =
        records.filter { !it.mastered && it.occurrences >= minOccurrences }

    /**
     * Priority score: frequency × cross-skill spread × recency decay.
     * Recency halves every 7 days since last seen, so a mistake from today
     * outranks an equally frequent one from last month.
     */
    fun priorityOf(record: MistakeRecord, nowEpochSec: Long): Double {
        if (record.mastered) return 0.0
        val ageDays = ((nowEpochSec - record.lastSeenEpochSec).coerceAtLeast(0L)) / 86_400.0
        val recency = Math.pow(0.5, ageDays / 7.0)
        val spread = 1.0 + 0.25 * (record.skills.size - 1)
        return record.occurrences * spread * recency
    }

    /**
     * The notebook digest: active mistakes ranked by priority, highest first.
     * Ties break by most recent sighting, then by key for determinism.
     */
    fun digest(records: List<MistakeRecord>, nowEpochSec: Long, limit: Int = 10): List<JournalDigestEntry> =
        records
            .filter { !it.mastered }
            .map { JournalDigestEntry(it, priorityOf(it, nowEpochSec), it.skills.size > 1) }
            .sortedWith(
                compareByDescending<JournalDigestEntry> { it.priority }
                    .thenByDescending { it.record.lastSeenEpochSec }
                    .thenBy { it.record.key }
            )
            .take(limit)

    /** Journal-wide counters for a progress surface. */
    fun stats(records: List<MistakeRecord>): JournalStats = JournalStats(
        total = records.size,
        active = records.count { !it.mastered },
        mastered = records.count { it.mastered },
        crossSkill = records.count { !it.mastered && it.skills.size > 1 },
    )
}

data class JournalStats(
    val total: Int,
    val active: Int,
    val mastered: Int,
    val crossSkill: Int,
)
