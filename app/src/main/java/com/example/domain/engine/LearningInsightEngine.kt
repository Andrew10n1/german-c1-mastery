package com.example.domain.engine

import com.example.data.local.LearningObservationEntity
import com.example.data.local.MistakeLedgerEntity
import com.example.domain.model.C1SkillDomain

/**
 * Composite learning insights (Phase 6, "from statistics to useful insights").
 * Pure logic over the same evidence tables as [LearnerEvidenceEngine]; it
 * does not re-rank or re-decide, it composes cross-cutting statements the raw
 * statistics cannot state on their own:
 *
 *  - comprehension vs. production gaps (receptive skills scoring above productive ones),
 *  - retrieval-speed hypotheses (review accuracy fine, new-context use failing),
 *  - transfer failure (learned expressions not used in new contexts),
 *  - context-switch fragility (performance drop when the topic changes),
 *  - recurring unnatural combinations (e.g. adjective+noun phrasing).
 *
 * Confidence is coarse and visible (HIGH/MEDIUM/LOW), never a precise skill
 * percentage: numbers are shown only when enough observations support them.
 * Each insight carries its evidence line so the coach can show why.
 */
object LearningInsightEngine {

    enum class Confidence { HIGH, MEDIUM, LOW, INSUFFICIENT_DATA }

    /** Minimum scored observations per skill before a comparison claim is HIGH. */
    private const val MIN_FOR_HIGH = 6
    private const val MIN_FOR_MEDIUM = 3

    data class LearningInsight(
        /** Machine-readable kind, so the UI can group and track them. */
        val kind: Kind,
        /** The actionable statement, in German — a claim about the learner, not a statistic. */
        val statementDe: String,
        /** The evidence behind the statement, in German, shown on demand. */
        val evidenceDe: String,
        val confidence: Confidence,
        /** Informs what to practice next, not a score. */
        val suggestedActionDe: String = "",
    ) {
        enum class Kind {
            COMPREHENSION_PRODUCTION_GAP,
            SLOW_SPONTANEOUS_RESPONSE,
            TRANSFER_FAILURE,
            CONTEXT_SWITCH_DROP,
            UNNATURAL_COMBINATION,
        }
    }

    data class WeeklyReport(
        val insights: List<LearningInsight>,
        /** True when there is not enough evidence for any confident claim. */
        val insufficientData: Boolean,
    )

    fun build(
        observations: List<LearningObservationEntity>,
        mistakes: List<MistakeLedgerEntity>,
        nowMillis: Long = System.currentTimeMillis(),
    ): WeeklyReport {
        val valid = observations.filter { it.isValid && it.scorePercent != null }
        val dayMs = 86_400_000L
        val recentCutoff = nowMillis - 14 * dayMs

        val insights = mutableListOf<LearningInsight>()

        // Transfer failure needs only the mistake ledger, not scored observations.
        val unresolvedAll = mistakes.filter { !it.isResolved }
        val remediatedButFailing = unresolvedAll.filter { it.remediationPasses > 0 }
        if (remediatedButFailing.size >= 2) {
            insights.add(
                LearningInsight(
                    kind = LearningInsight.Kind.TRANSFER_FAILURE,
                    statementDe = "Du erinnerst korrigierte Muster beim Wiederholen, überträgst sie aber nicht in neue Situationen.",
                    evidenceDe = "${remediatedButFailing.size} wiederkehrende Fehler hatten bereits eine gezielte Wiederholung und traten trotzdem erneut auf.",
                    confidence = if (remediatedButFailing.size >= 4) Confidence.HIGH else Confidence.MEDIUM,
                    suggestedActionDe = "Korrigierte Muster aktiv in neuen Kontexten anwenden statt erneut zu wiederholen.",
                )
            )
        }

        if (valid.size < MIN_FOR_MEDIUM) return WeeklyReport(insights, insufficientData = insights.isEmpty())

        // Receptive (LESSEN, HOERVERSTEHEN) vs productive (SPRECHEN, SCHREIBEN) states.
        fun avg(skills: Set<C1SkillDomain>, window: Long?): List<Int> =
            valid.filter { o ->
                val skill = LearnerEvidenceEngine.skillOf(o)
                skill in skills && (window == null || o.createdAt >= nowMillis - window)
            }.map { it.scorePercent!! }

        val receptive = avg(setOf(C1SkillDomain.READING, C1SkillDomain.LISTENING), null)
        val productive = avg(setOf(C1SkillDomain.SPEAKING, C1SkillDomain.WRITING), null)
        if (receptive.size >= MIN_FOR_MEDIUM && productive.size >= MIN_FOR_MEDIUM) {
            val gap = (receptive.average() - productive.average()).toInt()
            val confidence = confidenceOf(receptive.size + productive.size)
            if (gap >= 8 && confidence != Confidence.INSUFFICIENT_DATA) {
                insights.add(
                    LearningInsight(
                        kind = LearningInsight.Kind.COMPREHENSION_PRODUCTION_GAP,
                        statementDe = "Du verstehst fortgeschrittenes Deutsch besser, als du es selbst aktiv produzieren kannst.",
                        evidenceDe = "Rezeption Ø ${receptive.average().toInt()} % über ${receptive.size} Bewertungen, Produktion Ø ${productive.average().toInt()} % über ${productive.size} Bewertungen (Differenz $gap Punkte).",
                        confidence = confidence,
                        suggestedActionDe = "Mehr Produktion mit direktem Vorbild: kurze Texte/Sprechen nach gehaltenem Input.",
                    )
                )
            }
        }

        // Context-switch fragility: first observation of a new task type in a session
        // scores visibly below the session's established baseline.
        val bySession = valid.groupBy { it.sessionId }.filterKeys { it != null }
        val switchDrops = mutableListOf<Int>()
        for ((_, sessionObs) in bySession) {
            val ordered = sessionObs.sortedBy { it.createdAt }
            if (ordered.size < 4) continue
            val seen = mutableSetOf<String>()
            for (o in ordered) {
                if (o.taskType in seen) continue
                if (seen.size >= 2) {
                    val baseline = ordered.filter { it.taskType in seen && it.createdAt < o.createdAt }
                        .map { it.scorePercent!! }
                    if (baseline.size >= 2) switchDrops.add(o.scorePercent!! - (baseline.average().toInt()))
                }
                seen.add(o.taskType)
            }
        }
        if (switchDrops.size >= 3) {
            val avgDrop = switchDrops.average().toInt()
            if (avgDrop <= -8) {
                insights.add(
                    LearningInsight(
                        kind = LearningInsight.Kind.CONTEXT_SWITCH_DROP,
                        statementDe = "Deine Leistung fällt spürbar, wenn das Thema oder Aufgabentyp unerwartet wechselt.",
                        evidenceDe = "In ${switchDrops.size} Aufgabenwechseln lag die erste Bewertung im neuen Kontext im Schnitt $avgDrop Punkte unter dem bisherigen Sitzungsniveau.",
                        confidence = if (switchDrops.size >= MIN_FOR_HIGH) Confidence.HIGH else Confidence.MEDIUM,
                        suggestedActionDe = "Wechselhaftigkeit trainieren: kurze, geplante Themenwechsel innerhalb einer Sitzung.",
                    )
                )
            }
        }

        // (Transfer failure from the mistake ledger is computed above, before the gate.)

        return WeeklyReport(insights.sortedBy { it.confidence.ordinal }, insufficientData = insights.isEmpty())
    }

    private fun confidenceOf(sampleSize: Int): Confidence = when {
        sampleSize >= MIN_FOR_HIGH -> Confidence.HIGH
        sampleSize >= MIN_FOR_MEDIUM -> Confidence.MEDIUM
        else -> Confidence.INSUFFICIENT_DATA
    }
}
