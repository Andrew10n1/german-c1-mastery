package com.example.domain.engine

import com.example.domain.model.C1SkillDomain

/**
 * AI Coach Debrief (owner spec 24 Nov 2026, MASTER-SPEC §7.15–7.20).
 *
 * Turns actual session evidence into a concise, honest debrief with six elements and
 * a visible "Mein Plan für dich". This is pure domain logic: no AI call, no Compose.
 * It never invents a skill assessment — if a skill has no observation, it is absent.
 */

/** One observed piece of evidence from today's session. */
data class CoachObservation(
    val skill: C1SkillDomain,
    val scorePercent: Int?,
    val isValid: Boolean = true,
    val noteDe: String = "",
    /** True when this is a recurring issue across sessions, not a one-off. */
    val recurring: Boolean = false
)

/** The six required feedback elements. */
data class CoachFeedback(
    val strength: String,
    val weakness: String?,
    val pattern: String,
    val correction: String?,
    val retention: String?,
    val action: String
)

/** One explicit plan item the coach will change next session. */
data class CoachPlanItem(
    val kind: CoachPlanKind,
    val headlineDe: String,
    val detailDe: String
)

enum class CoachPlanKind {
    MORE_SPONTANEITY, RETRAIN_EXPRESSIONS, DEEPEN_LISTENING, SKIP_MASTERED,
    MORE_WRITING, MORE_SPEAKING, EASIER_LISTENING, HARDER_CONTENT, TOPIC_CHANGE, SHORTER_SESSION, TARGETED_SKILL_PRACTICE
}

data class LearnerResponse(
    val accepted: Boolean,
    val requestedChanges: List<String> = emptyList(),
    val disagreementDe: String? = null
)

data class CoachDebrief(
    val sessionTitleDe: String,
    /** Stable identity of the completed session this debrief belongs to (e.g. "session-<startedAtMs>"). Used to attach learner answers to exactly one debrief; never the title, which repeats across sessions. Empty only for legacy records decoded from storage. */
    val sessionId: String = "",
    val durationMinutes: Int,
    val feedback: CoachFeedback,
    val plan: List<CoachPlanItem>,
    val assessedSkills: List<C1SkillDomain>,
    /** Real per-skill score from today's observations (best evidence per skill, percent). */
    val skillScores: Map<C1SkillDomain, Int> = emptyMap(),
    val nextSessionSummaryDe: String
)

object CoachDebriefEngine {

    /** Build a debrief from today's evidence. Empty/invalid evidence yields honest "no data" text. */
    fun build(
        sessionTitleDe: String,
        durationMinutes: Int,
        observations: List<CoachObservation>,
        unresolvedExpressions: List<String> = emptyList(),
        nextSessionTitles: List<String> = emptyList(),
        sessionId: String = ""
    ): CoachDebrief {
        val valid = observations.filter { it.isValid && it.scorePercent != null }
        val assessed = valid.map { it.skill }.distinct()
        if (valid.isEmpty()) {
            return CoachDebrief(
                sessionTitleDe = sessionTitleDe,
                sessionId = sessionId,
                durationMinutes = durationMinutes,
                feedback = CoachFeedback(
                    strength = "Du warst heute dabei – das zählt.",
                    weakness = null,
                    pattern = "Für eine genaue Einschätzung brauche ich noch bewertete Antworten von dir.",
                    correction = null,
                    retention = null,
                    action = "In der nächsten Session sammle ich erste echte Bewertungen."
                ),
                plan = listOf(
                    CoachPlanItem(CoachPlanKind.MORE_SPEAKING, "Mehr Gelegenheit zum Sprechen", "Damit ich deine Stärken und Baustellen konkreter sehe.")
                ),
                assessedSkills = emptyList(),
                skillScores = emptyMap(),
                nextSessionSummaryDe = "Die nächste Session wird auf neue Evidenz aufbauen."
            )
        }

        val observationsBySkill = valid.groupBy { it.skill }
        val aggregated = observationsBySkill.map { (skill, items) ->
            val average = items.mapNotNull { it.scorePercent }.average().toInt()
            val note = items.lastOrNull { it.noteDe.isNotBlank() }?.noteDe.orEmpty()
            CoachObservation(
                skill = skill,
                scorePercent = average,
                noteDe = note,
                recurring = items.any { it.recurring }
            )
        }
        val best = aggregated.maxByOrNull { it.scorePercent!! }!!
        val stableEvidence = aggregated.filter { item ->
            val source = observationsBySkill[item.skill].orEmpty()
            source.size >= 2 || source.any { it.recurring }
        }
        val worst = stableEvidence.minByOrNull { it.scorePercent!! }
        val recurringAcrossSessions = stableEvidence.filter {
            it.recurring && it.scorePercent!! < 70
        }
        val repeatedToday = stableEvidence.filter {
            !it.recurring && it.scorePercent!! < 70
        }

        // A single task can describe today's performance, but it must not be
        // promoted to a persistent skill weakness or mastery decision.
        val strength = "Heute stärkste beobachtete Leistung: ${best.skill.labelDe}: ${best.noteDe.ifBlank { "solide Leistung" }} (${best.scorePercent}%)."
        val weakness = worst?.takeIf {
            it.scorePercent!! < 70 || it.scorePercent!! < best.scorePercent!! - 5
        }?.let {
            "${it.skill.labelDe}: ${it.noteDe.ifBlank { "hier gibt es Luft nach oben" }} (${it.scorePercent}%, mehrfach belegt)."
        }
        val pattern = when {
            recurringAcrossSessions.isNotEmpty() ->
                "Über mehrere Sessions wiederkehrend: ${recurringAcrossSessions.map { it.skill.labelDe }.distinct().joinToString(", ")}."
            repeatedToday.isNotEmpty() ->
                "Heute mehrfach beobachtet: ${repeatedToday.map { it.skill.labelDe }.distinct().joinToString(", ")}. Noch kein sessionübergreifender Trend."
            else ->
                "Bisher nur Einzelbeobachtungen. Daraus leite ich noch keine dauerhafte Stärke oder Schwäche ab."
        }
        val correction = valid.firstOrNull { it.noteDe.isNotBlank() }?.noteDe
        val retention = unresolvedExpressions.takeIf { it.isNotEmpty() }?.let {
            "Zum Wiederholen: ${it.take(3).joinToString(", ")}."
        }

        // Build the visible plan only from repeated/cross-session evidence.
        val plan = mutableListOf<CoachPlanItem>()
        worst?.let { weak ->
            when (weak.skill) {
                C1SkillDomain.LISTENING -> plan += CoachPlanItem(
                    CoachPlanKind.DEEPEN_LISTENING, "Hörverstehen gezielt vertiefen",
                    "Kürzeren Audioausschnitt mit natürlichem Tempo wählen und erst nach einem Versuch das Transkript zeigen."
                )
                C1SkillDomain.SPEAKING -> plan += CoachPlanItem(
                    CoachPlanKind.MORE_SPONTANEITY, "Mehr spontane Reaktionen",
                    "Weniger vorbereitete Fragen, häufiger unerwartete Gesprächssituationen."
                )
                C1SkillDomain.WRITING -> plan += CoachPlanItem(
                    CoachPlanKind.MORE_WRITING, "Schreibkompetenz gezielt vertiefen",
                    "Eine neue Schreibaufgabe mit demselben belegten Schwerpunkt bearbeiten und anschließend überarbeiten."
                )
                else -> plan += CoachPlanItem(
                    CoachPlanKind.TARGETED_SKILL_PRACTICE,
                    "${weak.skill.labelDe} gezielt üben",
                    "Wiederholte Beobachtungen zeigen hier einen Schwerpunkt. Die nächste Aufgabe soll genau diese Fähigkeit prüfen, ohne andere Skills daraus abzuleiten."
                )
            }
        }
        if (unresolvedExpressions.isNotEmpty()) {
            plan += CoachPlanItem(
                CoachPlanKind.RETRAIN_EXPRESSIONS, "${unresolvedExpressions.size} Ausdrücke erneut trainieren",
                "Diese Wendungen waren heute unsicher oder konnten nicht aktiv abgerufen werden."
            )
        }
        val bestSkillEvidenceCount = observationsBySkill[best.skill].orEmpty().size
        if (bestSkillEvidenceCount >= 2 && best.scorePercent!! >= 80) {
            plan += CoachPlanItem(
                CoachPlanKind.SKIP_MASTERED, "${best.skill.labelDe} nicht unnötig wiederholen",
                "Mehrfach sicher beobachtet – ich reduziere die Wiederholung vorläufig."
            )
        }
        if (plan.isEmpty() && stableEvidence.isNotEmpty() && worst == null) {
            plan += CoachPlanItem(
                CoachPlanKind.HARDER_CONTENT, "Schwierigkeit beibehalten",
                "Die vorliegenden wiederholten Beobachtungen zeigen keinen belastbaren Grund für eine gezielte Korrektur."
            )
        }

        val action = plan.firstOrNull()?.headlineDe ?: "Weitere Evidenz sammeln"
        val next = if (nextSessionTitles.isNotEmpty()) {
            "Als Nächstes: ${nextSessionTitles.first()}"
        } else if (plan.isEmpty()) {
            "Die nächste Session sammelt weitere Belege, bevor ich dein Skillprofil dauerhaft anpasse."
        } else {
            "Die nächste Session wird nach diesem Plan aufgebaut."
        }

        return CoachDebrief(
            sessionTitleDe = sessionTitleDe,
            sessionId = sessionId,
            durationMinutes = durationMinutes,
            feedback = CoachFeedback(strength, weakness, pattern, correction, retention, action),
            plan = plan,
            assessedSkills = assessed,
            skillScores = observationsBySkill.mapValues { (_, items) ->
                items.mapNotNull { it.scorePercent }.average().toInt()
            },
            nextSessionSummaryDe = next
        )
    }

    /**
     * Learner response: "Anpassen" recalculates the plan WITHOUT touching evidence.
     * Disagreement marks an expression as "recognized but not retrievable today" rather
     * than as unknown — a temporary retrieval failure, not a knowledge gap.
     */
    fun applyResponse(debrief: CoachDebrief, response: LearnerResponse): CoachDebrief {
        var plan = debrief.plan
        if (response.accepted) return debrief.copy(
            nextSessionSummaryDe = debrief.nextSessionSummaryDe + " (Plan bestätigt)"
        )
        val extra = mutableListOf<CoachPlanItem>()
        response.requestedChanges.forEach { change ->
            when {
                change.contains("sprechen", true) -> extra += CoachPlanItem(CoachPlanKind.MORE_SPEAKING, "Mehr Sprechen", "Wie gewünscht mehr Sprechanteil.")
                change.contains("grammatik", true) -> extra += CoachPlanItem(CoachPlanKind.SKIP_MASTERED, "Weniger Grammatik", "Grammatik vorerst reduzieren.")
                change.contains("schreiben", true) -> extra += CoachPlanItem(CoachPlanKind.MORE_WRITING, "Mehr Schreiben", "Schreibanteil erhöhen.")
                change.contains("einfach", true) -> extra += CoachPlanItem(CoachPlanKind.EASIER_LISTENING, "Leichteres Hören", "Kürzere, langsamere Audioausschnitte.")
                change.contains("schwer", true) || change.contains("challenge", true) -> extra += CoachPlanItem(CoachPlanKind.HARDER_CONTENT, "Anspruchsvoller", "Schwierigkeit erhöhen.")
                change.contains("kurz", true) -> extra += CoachPlanItem(CoachPlanKind.SHORTER_SESSION, "Kürzere Sessions", "Sessiondauer reduzieren.")
                change.contains("thema", true) -> extra += CoachPlanItem(CoachPlanKind.TOPIC_CHANGE, "Anderes Thema", "Thema wechseln.")
            }
        }
        response.disagreementDe?.takeIf { it.isNotBlank() }?.let {
            // Reframe: recognised but not retrievable today, not "unknown".
            plan = plan.filter { it.kind != CoachPlanKind.RETRAIN_EXPRESSIONS } + CoachPlanItem(
                CoachPlanKind.RETRAIN_EXPRESSIONS, "Abruf statt Neulernen",
                "Du kennst den Ausdruck – wir üben nur den Abruf, nicht die Bedeutung."
            )
        }
        return debrief.copy(
            plan = (plan + extra).distinctBy { it.kind },
            nextSessionSummaryDe = "Plan nach deinem Feedback angepasst – deine Lerndaten bleiben erhalten.",
            feedback = debrief.feedback.copy(
                pattern = debrief.feedback.pattern + if (response.disagreementDe != null) " Dein Hinweis wurde berücksichtigt." else ""
            )
        )
    }
}
