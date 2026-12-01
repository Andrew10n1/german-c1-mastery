package com.example.domain.engine

import com.example.domain.model.C1Pillar
import com.example.domain.model.C1SkillDomain
import com.example.domain.model.SkillEvidenceSnapshot
import kotlin.math.roundToInt

internal data class ReadinessProjection(
    val functionalReadiness: Int,
    val hasFunctionalReadinessEvidence: Boolean,
    val readiness: Int,
    val hasExamReadinessEvidence: Boolean
)

internal fun projectReadiness(
    skillEvidence: List<SkillEvidenceSnapshot>,
    pillarSnapMap: Map<C1Pillar, PillarDiagnosticSnapshot>
): ReadinessProjection {
        val functionalSkillScores = skillEvidence
            .filter {
                it.skill in setOf(C1SkillDomain.LISTENING, C1SkillDomain.SPEAKING, C1SkillDomain.PRAGMATICS) &&
                    it.assessmentCount > 0
            }
            .mapNotNull { it.averageScorePercent }
            .map { it.toFloat() }
        val functionalPillarScores = listOf(C1Pillar.MODALPARTIKELN, C1Pillar.SATZGEFUEGE, C1Pillar.NOMEN_VERB)
            .mapNotNull { pillar ->
                pillarSnapMap[pillar]?.takeIf { it.attemptsCount > 0 }?.mastery
            }
        val functionalEvidenceScores = functionalSkillScores.ifEmpty { functionalPillarScores }
        val hasFunctionalReadinessEvidence = functionalEvidenceScores.isNotEmpty()
        val functionalReadiness = (functionalEvidenceScores.takeIf { it.isNotEmpty() }?.average() ?: 0.0)
            .roundToInt().coerceIn(0, 100)

        val examSkillScores = skillEvidence
            .filter {
                it.skill in setOf(C1SkillDomain.GRAMMAR, C1SkillDomain.VOCABULARY, C1SkillDomain.READING, C1SkillDomain.WRITING) &&
                    it.assessmentCount > 0
            }
            .mapNotNull { it.averageScorePercent }
            .map { it.toFloat() }
        val examPillarScores = listOf(C1Pillar.NOMINALISIERUNG, C1Pillar.KONJUNKTIV, C1Pillar.RHETORIK)
            .mapNotNull { pillar ->
                pillarSnapMap[pillar]?.takeIf { it.attemptsCount > 0 }?.mastery
            }
        val examEvidenceScores = examSkillScores.ifEmpty { examPillarScores }
        val hasExamReadinessEvidence = examEvidenceScores.isNotEmpty()
        val readiness = (examEvidenceScores.takeIf { it.isNotEmpty() }?.average() ?: 0.0)
            .roundToInt().coerceIn(0, 100)

    return ReadinessProjection(
        functionalReadiness = functionalReadiness,
        hasFunctionalReadinessEvidence = hasFunctionalReadinessEvidence,
        readiness = readiness,
        hasExamReadinessEvidence = hasExamReadinessEvidence
    )
}
