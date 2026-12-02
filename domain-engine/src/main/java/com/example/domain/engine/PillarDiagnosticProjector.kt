package com.example.domain.engine

import com.example.data.local.AiGeneratedSlideEntity
import com.example.data.local.MistakeLedgerEntity
import com.example.data.local.PillarMasteryEntity
import com.example.domain.model.C1Pillar
import com.example.domain.model.C1SkillDomain
import com.example.domain.model.ContextTrack
import com.example.domain.model.ControllerStrategyMode
import com.example.domain.model.SkillEvidenceSnapshot
import kotlin.math.max
import kotlin.math.pow
import kotlin.math.roundToInt

data class PillarDiagnosticProjection(
    val snapshots: List<PillarDiagnosticSnapshot>,
    val vitalLeveragePercent: Int,
    val overallIndex: Float,
    val cefrLevel: String,
    val hasScoredSkillEvidence: Boolean,
    // 2 Dec 2026 (Instinct, audit G6): counts behind the evidence floor for any shown percentage.
    val scoredAssessmentCount: Int = 0,
    val scoredSkillCount: Int = 0
)

fun projectPillarDiagnostics(
    pillars: List<PillarMasteryEntity>,
    pillarMap: Map<String, PillarMasteryEntity>,
    mistakesByPillar: Map<String, List<MistakeLedgerEntity>>,
    aiSlidesByPillar: Map<String, List<AiGeneratedSlideEntity>>,
    now: Long,
    curriculum: CurriculumGateway,
    selectedTrack: ContextTrack,
    strategyMode: ControllerStrategyMode,
    skillEvidence: List<SkillEvidenceSnapshot>
): PillarDiagnosticProjection {
        // Step 1: Kalman Temporal Projection + Bayesian Pareto 80/20 Marginal ROI per Pillar
        data class RawPillarCalc(
            val pillar: C1Pillar,
            val mastery: Float,
            val sigma: Float,
            val tier: Int,
            val roiRaw: Float,
            val urgency: Float,
            val attempts: Int,
            val accuracy: Int,
            val slidesDone: Int,
            val unresolvedCount: Int,
            val aiSlidesCount: Int,
            val calibrationSweep: CalibrationSweep
        )

        val rawCalcs = C1Pillar.entries.map { pillar ->
            val entity = pillarMap[pillar.id]
            val rawMastery = entity?.masteryScore ?: 52f
            val rawSigma = entity?.confidenceSigma ?: 22f
            val lastAt = entity?.lastPracticedAt ?: now
            val (mastery, sigma) = PsychometricMathEngine.projectTemporalPrior(rawMastery, rawSigma, lastAt, now)

            val tier = PsychometricMathEngine.selectDifficultyTier(
                mastery = mastery,
                sigma = sigma,
                currentTier = entity?.targetDifficultyTier ?: 2
            )
                .coerceIn(1, 4)
            val attempts = entity?.attemptsCount ?: 0
            val correct = entity?.correctCount ?: 0
            val slidesDone = entity?.visualSlidesCompleted ?: 0
            val unresolvedCount = mistakesByPillar[pillar.id]?.size ?: 0
            val aiSlidesCount = aiSlidesByPillar[pillar.id]?.size ?: 0
            val daysSince = ((now - lastAt).coerceAtLeast(0L) / 86_400_000f).coerceIn(0f, 14f)

            val baseModule = curriculum.getModuleForPillar(pillar)
            val estMinutes = baseModule.estimatedMinutes.coerceAtLeast(3).toFloat()

            // Context-Track Relevance Multiplier (aligns pillar ROI with active AMG/911, BVB, or Esslingen focus)
            val trackAffinity = when (selectedTrack) {
                ContextTrack.ENGINEERING -> when (pillar) {
                    C1Pillar.NOMINALISIERUNG, C1Pillar.NOMEN_VERB, C1Pillar.KONJUNKTIV -> 1.18f
                    else -> 1.0f
                }
                ContextTrack.COACHING -> when (pillar) {
                    C1Pillar.MODALPARTIKELN, C1Pillar.SATZGEFUEGE, C1Pillar.RHETORIK -> 1.18f
                    else -> 1.0f
                }
                ContextTrack.SOCIAL -> when (pillar) {
                    C1Pillar.MODALPARTIKELN, C1Pillar.SATZGEFUEGE -> 1.20f
                    else -> 1.0f
                }
                ContextTrack.UNIVERSITY -> when (pillar) {
                    C1Pillar.NOMINALISIERUNG, C1Pillar.KONJUNKTIV, C1Pillar.SATZGEFUEGE -> 1.18f
                    else -> 1.0f
                }
                ContextTrack.WORKPLACE -> when (pillar) {
                    C1Pillar.NOMINALISIERUNG, C1Pillar.KONJUNKTIV, C1Pillar.RHETORIK -> 1.18f
                    else -> 1.0f
                }
                ContextTrack.GENERAL -> 1.0f
            }

            val headroom = (100f - mastery).coerceAtLeast(4f).pow(1.14f)
            // Upper Confidence Bound (UCB) exploration bonus from Bayesian posterior uncertainty sigma
            val infoMultiplier = 1f + (sigma / 34f)
            val mistakeMultiplier = 1f + (unresolvedCount * 0.34f)
            val roiRaw = ((pillar.examWeight * 100f * headroom * infoMultiplier * mistakeMultiplier * trackAffinity) / (estMinutes * 18f))

            val urgency = headroom * strategyMode.remediationWeight +
                sigma * 0.92f +
                pillar.examWeight * 45f +
                unresolvedCount * 19f +
                daysSince * 2.2f

            val accuracy = if (attempts > 0) ((correct.toFloat() / attempts) * 100f).roundToInt() else mastery.roundToInt()

            // 3-Point Calibration Sweep: Estimate ability at three difficulty points for IRT calibration
            val calibrationPoints = listOf(
                CalibrationPoint(1, PsychometricMathEngine.predictedSuccess(mastery, sigma, 1, false)),
                CalibrationPoint(2, PsychometricMathEngine.predictedSuccess(mastery, sigma, 2, false)),
                CalibrationPoint(3, PsychometricMathEngine.predictedSuccess(mastery, sigma, 3, false))
            )
            val calibrationSweep = CalibrationSweep(
                pillar = pillar,
                points = calibrationPoints,
                estimatedTheta = PsychometricMathEngine.masteryToTheta(mastery),
                thetaUncertainty = sigma / 22f,
                infoAtTheta = PsychometricMathEngine.fisherInformation3Pl(
                    PsychometricMathEngine.masteryToTheta(mastery),
                    PsychometricMathEngine.difficultyToDiscrimination(tier, false),
                    PsychometricMathEngine.difficultyToBeta(tier)
                ),
                needsCalibration = sigma > 18.5f && attempts < 5
            )

            RawPillarCalc(
                pillar, mastery, sigma, tier, roiRaw, urgency,
                attempts, accuracy, slidesDone, unresolvedCount, aiSlidesCount,
                calibrationSweep = calibrationSweep
            )
        }.sortedByDescending {
            if (strategyMode == ControllerStrategyMode.PARETO_80_20) it.roiRaw else it.urgency
        }

        val totalRoiSum = rawCalcs.sumOf { it.roiRaw.toDouble() }.toFloat().coerceAtLeast(1f)
        val vitalPillarIds = rawCalcs.take(2).map { it.pillar.id }.toSet()

        val snapshots = rawCalcs.map { raw ->
            val sharePct = ((raw.roiRaw / totalRoiSum) * 100f).roundToInt().coerceIn(1, 95)
            val isVital = raw.pillar.id in vitalPillarIds
            val status = when {
                isVital && raw.mastery < 82f -> PillarStatusTag.VITAL_80_20
                raw.sigma > 18.5f && raw.attempts < 3 -> PillarStatusTag.CALIBRATING
                raw.mastery < 60f || raw.unresolvedCount >= 2 -> PillarStatusTag.CRITICAL_GAP
                raw.mastery >= 83f && raw.sigma <= 12f -> PillarStatusTag.MASTERED
                else -> PillarStatusTag.DEVELOPING
            }
            PillarDiagnosticSnapshot(
                pillar = raw.pillar,
                mastery = raw.mastery,
                confidenceSigma = raw.sigma,
                targetDifficultyTier = raw.tier,
                roiScore = raw.roiRaw,
                roiSharePercent = sharePct,
                isParetoVital20 = isVital,
                urgencyScore = raw.urgency,
                statusTag = status,
                attemptsCount = raw.attempts,
                accuracyPercent = raw.accuracy,
                visualSlidesCompleted = raw.slidesDone,
                unresolvedMistakesCount = raw.unresolvedCount,
                aiSlidesAddedCount = raw.aiSlidesCount,
                calibrationSweep = raw.calibrationSweep
            )
        }

        val vitalShareRaw = snapshots.take(2).sumOf { it.roiSharePercent }
        val vitalLeveragePercent = max(vitalShareRaw, snapshots.take(3).sumOf { it.roiSharePercent }.coerceAtMost(86))

        val observedSkillScores = skillEvidence
            .filter { it.skill != C1SkillDomain.TRANSFER && it.assessmentCount > 0 }
            .mapNotNull { it.averageScorePercent }
        val observedPillars = snapshots.filter { it.attemptsCount > 0 }
        val hasScoredSkillEvidence = observedSkillScores.isNotEmpty() || observedPillars.isNotEmpty()
        val overallIndex = when {
            observedSkillScores.isNotEmpty() -> observedSkillScores.average().toFloat()
            observedPillars.isNotEmpty() -> {
                val totalObservedWeight = observedPillars.sumOf { it.pillar.examWeight.toDouble() }.toFloat()
                observedPillars.sumOf {
                    (it.mastery * it.pillar.examWeight).toDouble()
                }.toFloat() / totalObservedWeight
            }
            else -> 52f
        }.coerceIn(0f, 100f)

        val cefrLevel = if (!hasScoredSkillEvidence) {
            "Noch nicht eingestuft"
        } else {
            when {
                overallIndex < 42f -> "B2.1 · interne Schätzung"
                overallIndex < 55f -> "B2.2 · interne Schätzung"
                overallIndex < 68f -> "C1.1 · interne Schätzung"
                overallIndex < 82f -> "C1.2 · interne Schätzung"
                else -> "C1+ · interne Schätzung, nicht zertifiziert"
            }
        }

    return PillarDiagnosticProjection(
        snapshots = snapshots,
        vitalLeveragePercent = vitalLeveragePercent,
        overallIndex = overallIndex,
        cefrLevel = cefrLevel,
        hasScoredSkillEvidence = hasScoredSkillEvidence,
        scoredAssessmentCount = skillEvidence
            .filter { it.skill != C1SkillDomain.TRANSFER }.sumOf { it.assessmentCount },
        scoredSkillCount = skillEvidence
            .count { it.skill != C1SkillDomain.TRANSFER && it.assessmentCount > 0 }
    )
}
