package com.example.domain.engine

import com.example.data.local.MistakeLedgerEntity
import com.example.data.local.PrunedContentEntity
import com.example.domain.model.AdaptiveRemediationPlan
import com.example.domain.model.ContextTrack
import com.example.domain.model.SkillEvidenceSnapshot
import kotlin.math.roundToInt

internal fun buildControllerDecisionFeed(
    commanderEnabled: Boolean,
    decisionHeadlineDe: String,
    topBeatEvPerMinute: Float?,
    finalPrecisionTelemetry: EnginePrecisionTelemetry,
    dueCount: Int,
    unresolvedMistakes: List<MistakeLedgerEntity>,
    prunedItems: List<PrunedContentEntity>,
    minutesSaved: Int,
    isAutoRotateTrack: Boolean,
    selectedTrack: ContextTrack
): List<ControllerDecisionEvent> {
    return buildList {
                add(
                    ControllerDecisionEvent(
                        titleDe = if (commanderEnabled) "Commander-Steuerung aktiv" else "Sektor-1 Sieger (EV/min)",
                        detailDe = decisionHeadlineDe,
                        metricBadge = "${topBeatEvPerMinute?.roundToInt() ?: 18} EV/m",
                        isOverride = commanderEnabled
                    )
                )
                add(
                    ControllerDecisionEvent(
                        titleDe = "Antwortzeit-Evidenz",
                        detailDe = finalPrecisionTelemetry.medianResponseSeconds?.let { median ->
                            if (finalPrecisionTelemetry.translationRiskDetected) {
                                "Median ${median}s; lange Antwortzeiten erkannt. Übersetzung ist nur eine mögliche Erklärung."
                            } else {
                                "Median ${median}s aus bewerteten Quizantworten."
                            }
                        } ?: "Noch keine bewerteten Quizantworten für eine Antwortzeit-Auswertung.",
                        metricBadge = finalPrecisionTelemetry.automaticityIndexPercent?.let { "$it% RT-Index" } ?: "Keine Daten"
                    )
                )
                add(
                    ControllerDecisionEvent(
                        titleDe = "Lokaler SRS-Gedächtnisanker",
                        detailDe = finalPrecisionTelemetry.meanRetrievabilityPercent?.let {
                            "$dueCount Satzrahmen unter 90%-Abruf-Schwelle (Ø $it% R)."
                        } ?: "Noch keine SRS-Karten bewertet.",
                        metricBadge = "$dueCount fällig"
                    )
                )
                add(
                    ControllerDecisionEvent(
                        titleDe = "Fehlerspeicher & 80/20 Filter",
                        detailDe = if (unresolvedMistakes.isNotEmpty()) {
                            "${unresolvedMistakes.size} aktive Fehler priorisiert · ${prunedItems.size} leichte Items gefiltert."
                        } else {
                            "0 akute Fehler · ${prunedItems.size} leichte Items entfernt (${minutesSaved}m gespart)."
                        },
                        metricBadge = if (unresolvedMistakes.isNotEmpty()) "${unresolvedMistakes.size} Repair" else "${minutesSaved}m+"
                    )
                )
                add(
                    ControllerDecisionEvent(
                        titleDe = "Lebenswelt-Rotation",
                        detailDe = if (isAutoRotateTrack) {
                            "Auto-Rotation aktiv: aktuell ${selectedTrack.shortLabel} — rotiert automatisch pro Session zwischen Alltag, AMG/911, Esslingen & BVB."
                        } else {
                            "Manuell fixiert auf ${selectedTrack.shortLabel} (jederzeit auf Auto zurückstellbar)."
                        },
                        metricBadge = if (isAutoRotateTrack) "AUTO" else "PIN"
                    )
                )
            }
}

internal fun buildDiagnosticBriefing(
    functionalReadiness: Int,
    readiness: Int,
    cefrLevel: String,
    finalPrecisionTelemetry: EnginePrecisionTelemetry,
    selectedTrack: ContextTrack,
    isAutoRotateTrack: Boolean,
    unresolvedMistakes: List<MistakeLedgerEntity>,
    skillEvidence: List<SkillEvidenceSnapshot>,
    remediationPlan: AdaptiveRemediationPlan?,
    prunedItems: List<PrunedContentEntity>,
    minutesSaved: Int
): String {
    return buildString {
                append("Functional C1: $functionalReadiness% | Goethe Exam C1: $readiness% ($cefrLevel). ")
                append("Posterior precision: ${finalPrecisionTelemetry.diagnosticPrecisionPercent}% | ")
                append("Response-time index: ${finalPrecisionTelemetry.automaticityIndexPercent?.let { "$it% (median ${finalPrecisionTelemetry.medianResponseSeconds}s)" } ?: "not available"}. ")
                if (finalPrecisionTelemetry.translationRiskDetected) {
                    append("Long response time observed (>12.5s; translation is only a possibility) -> Prioritize rapid German sentence-frame practice. ")
                }
                val trackModeTag = if (isAutoRotateTrack) "Auto-Rotation" else "Manual Lock"
                append("Track [$trackModeTag]: ${selectedTrack.titleDe} (Mercedes-AMG Powertrain / Porsche 911 / BVB 09 & SV 1845 Esslingen). ")
                if (unresolvedMistakes.isNotEmpty()) {
                    append("Active Mistakes (${unresolvedMistakes.size}): ")
                    append(unresolvedMistakes.take(3).joinToString("; ") { "'${it.wrongChoice}' -> '${it.correctForm}'" })
                    append(". ")
                }
                append("Skill evidence: ")
                append(skillEvidence.joinToString("; ") { item ->
                    "${item.skill.id}=${item.averageScorePercent?.let { "$it% (${item.assessmentCount})" } ?: "no scored evidence"}"
                })
                remediationPlan?.let { plan ->
                    append(". Remediation objective [${plan.skill.id}]: ${plan.objectiveDe}; ")
                    append("constraint=${plan.taskConstraintDe}; success=${plan.successCriteriaDe}; ")
                    append("retry=${plan.retryRuleDe}; delayed transfer=${plan.delayedTransferTaskDe}. ")
                }
                append("Pruned Low-ROI Items: ${prunedItems.size} (${minutesSaved}m saved).")
            }
}
