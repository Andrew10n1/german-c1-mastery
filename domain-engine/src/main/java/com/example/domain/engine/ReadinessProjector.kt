package com.example.domain.engine

import com.example.domain.model.C1Pillar
import com.example.domain.model.C1SkillDomain
import com.example.domain.model.SkillEvidenceSnapshot
import kotlin.math.roundToInt

data class ReadinessProjection(
    val functionalReadiness: Int,
    val hasFunctionalReadinessEvidence: Boolean,
    val readiness: Int,
    val hasExamReadinessEvidence: Boolean,
    /** C1 readiness gated by the weakest evidenced skill (never an average). 0 when no skill has evidence. */
    val gatedReadiness: Int = 0,
    /** The skill that sets [gatedReadiness]; null without evidence. */
    val gatingSkill: C1SkillDomain? = null,
    /** Skills with no assessment yet. While any is missing the gated score is a ceiling, not a result. */
    val skillsWithoutEvidence: List<C1SkillDomain> = emptyList()
)

fun projectReadiness(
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

    val gateSkills = listOf(
        C1SkillDomain.READING, C1SkillDomain.LISTENING, C1SkillDomain.WRITING, C1SkillDomain.SPEAKING
    )
    val perSkill = gateSkills.mapNotNull { skill ->
        val rows = skillEvidence.filter { it.skill == skill && it.assessmentCount > 0 }
            .mapNotNull { it.averageScorePercent }
        if (rows.isEmpty()) null else skill to rows.map { it.toFloat() }.average().roundToInt().coerceIn(0, 100)
    }
    val weakest = perSkill.minByOrNull { it.second }

    return ReadinessProjection(
        gatedReadiness = weakest?.second ?: 0,
        gatingSkill = weakest?.first,
        skillsWithoutEvidence = gateSkills.filter { g -> perSkill.none { it.first == g } },
        functionalReadiness = functionalReadiness,
        hasFunctionalReadinessEvidence = hasFunctionalReadinessEvidence,
        readiness = readiness,
        hasExamReadinessEvidence = hasExamReadinessEvidence
    )
}
