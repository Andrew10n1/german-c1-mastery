package com.example.domain.engine

import com.example.domain.model.C1SkillDomain

/**
 * Turns the learner's answer to the AI Coach Debrief (§7.19) into concrete changes
 * for the next daily session: skill re-weighting for the stint optimizer, a session
 * length delta and difficulty requests. Pure logic — persistence stores the raw
 * request (see CoachFeedbackStore), the controller applies the adjustments.
 */
data class CoachFeedbackRequest(
    val recordedAtMs: Long,
    val accepted: Boolean,
    val requestedChanges: List<String> = emptyList(),
    val disagreementDe: String? = null,
    /** Identity of the session whose debrief this answer belongs to (CoachDebrief.sessionId), so a saved answer is never shown under the wrong debrief. Titles repeat across sessions; the session id does not. */
    val sessionId: String? = null
) {
    /** True when the learner agreed with the plan (no changes requested). */
    fun isPlainAccept(): Boolean = accepted && requestedChanges.isEmpty() && disagreementDe.isNullOrBlank()

    /** True only when this answer was given to exactly [debrief], not to an earlier one. */
    fun answers(debrief: CoachDebrief): Boolean =
        !sessionId.isNullOrBlank() && sessionId == debrief.sessionId

    fun encode(): String = listOf(
        FORMAT_VERSION.toString(),
        recordedAtMs.toString(),
        if (accepted) "1" else "0",
        requestedChanges.joinToString(LIST_SEP) { sanitize(it) },
        sanitize(disagreementDe.orEmpty()),
        sanitize(sessionId.orEmpty())
    ).joinToString(FIELD_SEP)

    private fun sanitize(text: String) =
        text.replace(FIELD_SEP, " ").replace(LIST_SEP, " ").replace(RECORD_SEP, " ")

    companion object {
        private const val FORMAT_VERSION = 1
        private const val FIELD_SEP = "|"
        private const val LIST_SEP = ";"
        private const val RECORD_SEP = "~"

        fun decode(raw: String?): CoachFeedbackRequest? {
            if (raw.isNullOrBlank()) return null
            val parts = raw.split(FIELD_SEP)
            if (parts.size < 4) return null
            val at = parts[1].toLongOrNull() ?: return null
            return CoachFeedbackRequest(
                recordedAtMs = at,
                accepted = parts[2] == "1",
                requestedChanges = parts[3].split(LIST_SEP).filter { it.isNotBlank() },
                disagreementDe = parts.getOrNull(4)?.takeIf { it.isNotBlank() },
                sessionId = parts.getOrNull(5)?.takeIf { it.isNotBlank() }
            )
        }

        fun encodeAll(requests: List<CoachFeedbackRequest>): String =
            requests.joinToString(RECORD_SEP) { it.encode() }

        fun decodeAll(raw: String?): List<CoachFeedbackRequest> =
            raw?.split(RECORD_SEP)?.mapNotNull { decode(it) }.orEmpty()
    }
}

/** Concrete, applied changes the next session inherits from the debrief answer. */
data class CoachAdjustments(
    val skillBonuses: Map<C1SkillDomain, Float> = emptyMap(),
    val goalMinutesDelta: Int = 0,
    val easierDifficulty: Boolean = false,
    val harderDifficulty: Boolean = false,
    val topicChange: Boolean = false
) {
    /** German one-liner naming what actually changes, for the confirmation card. */
    fun summaryDe(currentGoalMinutes: Int): String {
        val parts = mutableListOf<String>()
        skillBonuses[C1SkillDomain.SPEAKING]?.takeIf { it > 0 }?.let { parts += "mehr Sprechen" }
        skillBonuses[C1SkillDomain.WRITING]?.takeIf { it > 0 }?.let { parts += "mehr Schreiben" }
        skillBonuses[C1SkillDomain.GRAMMAR]?.takeIf { it < 0 }?.let { parts += "weniger Grammatik" }
        skillBonuses[C1SkillDomain.LISTENING]?.let { parts += if (it > 0) "mehr Hörverstehen" else "weniger Hören" }
        if (easierDifficulty) parts += "leichtere Inhalte"
        if (harderDifficulty) parts += "anspruchsvollere Inhalte"
        if (topicChange) parts += "neues Thema"
        if (goalMinutesDelta != 0) {
            parts += "${(currentGoalMinutes + goalMinutesDelta).coerceIn(5, 45)} Min statt $currentGoalMinutes Min"
        }
        if (parts.isEmpty()) return "Dein Plan bleibt, wie er ist – du hast zugestimmt."
        return "Nächste Session: " + parts.joinToString(", ") + "."
    }

    companion object {
        fun merge(a: CoachAdjustments, b: CoachAdjustments): CoachAdjustments = CoachAdjustments(
            skillBonuses = mergeSkillBonuses(a.skillBonuses, b.skillBonuses),
            goalMinutesDelta = (a.goalMinutesDelta + b.goalMinutesDelta).coerceIn(-10, 10),
            easierDifficulty = a.easierDifficulty || b.easierDifficulty,
            harderDifficulty = a.harderDifficulty || b.harderDifficulty,
            topicChange = a.topicChange || b.topicChange
        )

        /** Sum two bonus maps; each skill stays inside [-3, 3] so no skill dominates alone. */
        fun mergeSkillBonuses(
            a: Map<C1SkillDomain, Float>,
            b: Map<C1SkillDomain, Float>
        ): Map<C1SkillDomain, Float> =
            (a.keys + b.keys).associateWith { skill ->
                ((a[skill] ?: 0f) + (b[skill] ?: 0f)).coerceIn(-3f, 3f)
            }.filterValues { it != 0f }
    }
}

object CoachFeedbackPolicy {
    /** Requests older than this no longer steer the plan (still visible in history). */
    private const val FRESHNESS_MS = 14L * 24 * 60 * 60 * 1000
    private const val MAX_BONUS = 2.5f

    /**
     * Maps the debrief's adjust options and the learner's free-text disagreement to
     * skill weights. "weniger Grammatik" lowers grammar beats (negative EV bonus);
     * "mehr Sprechen"/"mehr Schreiben" raise them — so the promised change is real.
     */
    fun adjustments(requests: List<CoachFeedbackRequest>, nowMs: Long = System.currentTimeMillis()): CoachAdjustments {
        val fresh = requests.filter { nowMs - it.recordedAtMs in 0..FRESHNESS_MS }
        var adjustments = CoachAdjustments()
        for (request in fresh) {
            val labels = request.requestedChanges.map { it.lowercase() } +
                listOfNotNull(request.disagreementDe?.lowercase())
            for (label in labels) {
                adjustments = CoachAdjustments.merge(adjustments, adjustmentsForLabel(label))
            }
        }
        return adjustments
    }

    private fun adjustmentsForLabel(rawLabel: String): CoachAdjustments {
        val label = rawLabel.trim()
        var bonuses = emptyMap<C1SkillDomain, Float>()
        var delta = 0
        var easier = false
        var harder = false
        var topic = false
        when {
            label.contains("sprech") -> bonuses += C1SkillDomain.SPEAKING to MAX_BONUS
            label.contains("schreib") -> bonuses += C1SkillDomain.WRITING to MAX_BONUS
            label.contains("grammatik") -> bonuses += C1SkillDomain.GRAMMAR to -MAX_BONUS
            label.contains("hör") -> bonuses += C1SkillDomain.LISTENING to 1.5f
            label.contains("kürz") -> delta -= 5
            label.contains("länger") || label.contains("mehr zeit") -> delta += 5
            label.contains("thema") -> topic = true
        }
        // Difficulty words can ride along inside skill labels ("leichteres Hören",
        // "schwerere Inhalte") — they adjust level, not which skills get beats.
        if (label.contains("leichter") || label.contains("einfach")) easier = true
        if (label.contains("schwer") && !label.contains("leichter")) harder = true
        return CoachAdjustments(
            skillBonuses = bonuses,
            goalMinutesDelta = delta,
            easierDifficulty = easier,
            harderDifficulty = harder,
            topicChange = topic
        )
    }
}

/**
 * Encodes a [CoachDebrief] as a single flat string for DataStore storage (no
 * serialization library in this project). Round-trip covered by tests.
 */
object CoachDebriefCodec {
    private const val FIELD_SEP = "|"
    private const val LIST_SEP = ";"

    fun encode(d: CoachDebrief): String = listOf(
        field(d.sessionTitleDe),
        d.durationMinutes.toString(),
        field(d.feedback.strength),
        field(d.feedback.weakness.orEmpty()),
        field(d.feedback.pattern),
        field(d.feedback.correction.orEmpty()),
        field(d.feedback.retention.orEmpty()),
        field(d.feedback.action),
        d.plan.joinToString(LIST_SEP) { "${it.kind.name}$LIST_SEP${sanitize(it.headlineDe)}$LIST_SEP${sanitize(it.detailDe)}" },
        d.assessedSkills.joinToString(LIST_SEP) { it.id },
        field(d.nextSessionSummaryDe),
        sanitize(d.sessionId),
        d.elapsedDurationMinutes?.toString().orEmpty(),
        d.plannedDurationMinutes?.toString().orEmpty(),
        // Lane B (2 Dec 2026, Instinct): per-skill scores used to be dropped on save,
        // so a reloaded debrief lost its evidence.
        d.skillScores.entries.joinToString(LIST_SEP) { "${it.key.id}:${it.value}" },
        d.scoredTaskCount?.toString().orEmpty()
    ).joinToString(FIELD_SEP)

    fun decode(raw: String?): CoachDebrief? {
        if (raw.isNullOrBlank()) return null
        val f = raw.split(FIELD_SEP)
        if (f.size < 11) return null
        val duration = f[1].toIntOrNull() ?: return null
        val plan = f[8].split(LIST_SEP).chunked(3).mapNotNull { item ->
            if (item.size < 3) return@mapNotNull null
            val kind = CoachPlanKind.entries.firstOrNull { it.name == item[0] } ?: return@mapNotNull null
            CoachPlanItem(kind, item[1], item[2])
        }
        val skills = f[9].split(LIST_SEP).mapNotNull { C1SkillDomain.fromId(it) }
        return CoachDebrief(
            sessionTitleDe = f[0],
            durationMinutes = duration,
            feedback = CoachFeedback(
                strength = f[2],
                weakness = f[3].ifBlank { null },
                pattern = f[4],
                correction = f[5].ifBlank { null },
                retention = f[6].ifBlank { null },
                action = f[7]
            ),
            plan = plan,
            assessedSkills = skills,
            nextSessionSummaryDe = f[10],
            sessionId = f.getOrNull(11).orEmpty(),
            elapsedDurationMinutes = f.getOrNull(12)?.toIntOrNull(),
            plannedDurationMinutes = f.getOrNull(13)?.toIntOrNull(),
            scoredTaskCount = f.getOrNull(15)?.toIntOrNull(),
            skillScores = f.getOrNull(14).orEmpty().split(LIST_SEP).mapNotNull { entry ->
                val parts = entry.split(":")
                val skill = C1SkillDomain.fromId(parts.getOrNull(0)) ?: return@mapNotNull null
                val score = parts.getOrNull(1)?.toIntOrNull() ?: return@mapNotNull null
                skill to score
            }.toMap()
        )
    }

    // A free-text field that contains the field separator shifts every later field on
    // decode (5 Dec 2026 audit: only plan and session id were sanitized before).
    private fun field(text: String) = text.replace(FIELD_SEP, " ")

    private fun sanitize(text: String) =
        text.replace(FIELD_SEP, " ").replace(LIST_SEP, " ")
}
