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

/** Whether the learner's form is wrong, or correct German that a native speaker would not say. */
enum class MistakeKind {
    ERROR,
    UNNATURAL,
}

/**
 * The full correction of one slip in the learner's own text (12 Dec 2026, owner's record format): his sentence, the
 * corrected sentence, the most natural version and why. [aiMade] marks a model-made correction; the UI labels it.
 */
data class MistakeCorrection(
    /** The learner's own sentence, verbatim. */
    val sentence: String,
    /** The same sentence with only the slip fixed. */
    val correctSentence: String,
    /** How a native speaker would naturally say it; blank when the corrected sentence already is natural. */
    val naturalSentence: String = "",
    /** Why: the rule or the usage behind the correction. */
    val whyDe: String = "",
    val kind: MistakeKind = MistakeKind.ERROR,
    val aiMade: Boolean = false,
)

/** A new mistake observation before it is merged into the journal. */
data class MistakeObservation(
    val category: MistakeCategory,
    val skill: MistakeSkill,
    val wrongForm: String,
    val correctForm: String,
    /** Optional sentence/context the mistake appeared in (from real session content). */
    val context: String = "",
    val observedAtEpochSec: Long,
    /** Full correction of the learner's own production; such a record is mastered only by production in new contexts. */
    val correction: MistakeCorrection? = null,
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
    /** Correction of the learner's own production (writing/speaking), when the source gave one. */
    val correction: MistakeCorrection? = null,
    /**
     * Distinct practice contexts (own sentence, real sentences, new own sentences) in which the learner has produced the
     * correct form since the last slip. A record with a [correction] is mastered at [MASTERY_CONTEXTS] of them.
     */
    val masteryContexts: List<String> = emptyList(),
    /** When the learner last practised this record in the Fehler-Drill (0 = never). */
    val lastPracticedEpochSec: Long = 0,
) {
    /** Own-production mistakes need correct production in several contexts; a recognition pick does not count. */
    val requiresProduction: Boolean get() = correction != null
}

/** Ranked journal row for the notebook surface. */
data class JournalDigestEntry(
    val record: MistakeRecord,
    /** Higher = work on this first. Combines frequency, cross-skill spread and recency. */
    val priority: Double,
    val crossSkill: Boolean,
)

const val MASTERY_STREAK: Int = 3

/** Distinct contexts of correct production that master an own-production mistake (owner rule, 12 Dec 2026). */
const val MASTERY_CONTEXTS: Int = 3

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
                correction = observation.correction,
            )
        } else {
            current.copy(
                occurrences = current.occurrences + 1,
                skills = current.skills + observation.skill,
                lastSeenEpochSec = maxOf(current.lastSeenEpochSec, observation.observedAtEpochSec),
                exampleContext = if (observation.context.isNotBlank()) observation.context else current.exampleContext,
                // A fresh mistake resets the mastery streak and the contexts.
                consecutiveCorrect = 0,
                mastered = false,
                masteryContexts = emptyList(),
                // The newest sentence is the one to fix next.
                correction = observation.correction ?: current.correction,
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
            if (record.key != key || record.requiresProduction) record
            else {
                val streak = record.consecutiveCorrect + 1
                record.copy(consecutiveCorrect = streak, mastered = streak >= MASTERY_STREAK)
            }
        }

    /**
     * The learner produced the correct form in practice context [contextId] (Fehler-Drill). The same context counts once;
     * an own-production record is mastered after [MASTERY_CONTEXTS] distinct contexts, any other after [MASTERY_STREAK].
     */
    fun markProduced(existing: List<MistakeRecord>, key: String, contextId: String, nowEpochSec: Long): List<MistakeRecord> =
        existing.map { record ->
            if (record.key != key) record
            else if (contextId in record.masteryContexts) record.copy(lastPracticedEpochSec = nowEpochSec)
            else {
                val contexts = record.masteryContexts + contextId
                val streak = record.consecutiveCorrect + 1
                record.copy(
                    consecutiveCorrect = streak,
                    masteryContexts = contexts,
                    lastPracticedEpochSec = nowEpochSec,
                    mastered = if (record.requiresProduction) contexts.size >= MASTERY_CONTEXTS else streak >= MASTERY_STREAK,
                )
            }
        }

    /** A wrong answer in the Fehler-Drill: the slip happened again, so the contexts start over. */
    fun markMissed(existing: List<MistakeRecord>, key: String, nowEpochSec: Long): List<MistakeRecord> =
        existing.map { record ->
            if (record.key != key) record
            else record.copy(
                consecutiveCorrect = 0, masteryContexts = emptyList(), mastered = false,
                lastPracticedEpochSec = nowEpochSec,
            )
        }

    /** The learner says the model's correction is wrong: the record leaves the journal. */
    fun remove(existing: List<MistakeRecord>, key: String): List<MistakeRecord> = existing.filterNot { it.key == key }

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
