package com.example.domain.engine

import com.example.data.curriculum.C1CurriculumRepository
import com.example.data.local.RepoUnitProgressEntity
import com.example.domain.model.C1Pillar
import com.example.domain.model.PrioritizedRepoUnit
import com.example.domain.model.RoadmapStageGroup
import kotlin.math.roundToInt

internal data class RepoUnitProjection(
    val progressMap: Map<String, RepoUnitProgressEntity>,
    val allPrioritizedRepoUnits: List<PrioritizedRepoUnit>,
    val stagesRoadmap: List<RoadmapStageGroup>,
    val sortedRepoUnits: List<PrioritizedRepoUnit>,
    val topVitalRepoUnit: PrioritizedRepoUnit?
)

internal fun projectRepoUnits(
    unitProgress: List<RepoUnitProgressEntity>,
    pillarSnapMap: Map<C1Pillar, PillarDiagnosticSnapshot>,
    curriculum: C1CurriculumRepository
): RepoUnitProjection {
        val progressMap = unitProgress.associateBy { it.unitId }
        val rawRepoUnits = curriculum.getAllRepoUnits().map { repoUnit ->
            val pSnap = pillarSnapMap[repoUnit.mappedPillar]
            val prog = progressMap[repoUnit.id]
            val stepsCount = listOfNotNull(
                prog?.visualDone?.takeIf { it },
                prog?.puzzleDone?.takeIf { it },
                prog?.bookDone?.takeIf { it },
                prog?.situationDone?.takeIf { it }
            ).size
            val hasScoredEvidence = pSnap?.attemptsCount?.let { it > 0 } == true
            val unitMastery = if (hasScoredEvidence) pSnap?.mastery ?: 0f else 0f
            val stageWeight = when (repoUnit.stage) {
                1, 2, 3 -> 1.28f
                4, 5 -> 1.16f
                else -> 0.94f
            }
            val incompleteSteps = 4 - stepsCount
            val mistakeBoost = (pSnap?.unresolvedMistakesCount ?: 0) * 14f
            val vitalBoost = if (pSnap?.isParetoVital20 == true) 20f else 0f
            val sigmaExploreBoost = (pSnap?.confidenceSigma ?: 15f) * 0.45f
            val unitRoi = ((100f - unitMastery).coerceAtLeast(5f) * stageWeight * (0.75f + incompleteSteps * 0.16f)) +
                vitalBoost + mistakeBoost + sigmaExploreBoost
            Triple(repoUnit, prog to stepsCount, unitMastery.roundToInt() to unitRoi)
        }

        val vitalUnitIds = rawRepoUnits
            .sortedByDescending { it.third.second }
            .take(6)
            .map { it.first.id }
            .toSet()

        val allPrioritizedRepoUnits = rawRepoUnits.map { (u, progPair, scorePair) ->
            val (prog, stepsDone) = progPair
            val (masteryPct, roi) = scorePair
            val hasScoredEvidence = pillarSnapMap[u.mappedPillar]?.attemptsCount?.let { it > 0 } == true
            val isVital = u.id in vitalUnitIds && masteryPct < 85
            val tier = pillarSnapMap[u.mappedPillar]?.targetDifficultyTier ?: 2
            val badge = when {
                stepsDone >= 4 -> "ABGESCHLOSSEN"
                hasScoredEvidence && masteryPct >= 85 -> "STÄRKE BELEGT"
                isVital -> "80/20 VITAL"
                stepsDone > 0 -> "$stepsDone/4 AKTIV"
                else -> u.bookBridge?.shortBookBadge ?: "STUFE ${u.stage}"
            }
            PrioritizedRepoUnit(
                unit = u,
                masteryPercent = masteryPct,
                roiScore = roi,
                isParetoVital20 = isVital,
                targetDifficultyTier = tier,
                visualDone = prog?.visualDone == true,
                puzzleDone = prog?.puzzleDone == true,
                bookDone = prog?.bookDone == true,
                situationDone = prog?.situationDone == true,
                completedStepsCount = stepsDone,
                statusBadge = badge,
                hasScoredEvidence = hasScoredEvidence
            )
        }

        val stagesList = curriculum.getStages()
        val stagesRoadmap = stagesList.mapIndexed { stageIdx, stageTitle ->
            val stageUnits = allPrioritizedRepoUnits.filter { it.unit.stage == stageIdx }
            val scoredStageUnits = stageUnits.filter { it.hasScoredEvidence }
            RoadmapStageGroup(
                stageIndex = stageIdx,
                stageTitle = stageTitle,
                averageMasteryPercent = scoredStageUnits.map { it.masteryPercent }.average().takeIf { it.isFinite() }
                    ?.roundToInt() ?: 0,
                hasVital20Unit = stageUnits.any { it.isParetoVital20 },
                units = stageUnits,
                hasScoredEvidence = scoredStageUnits.isNotEmpty()
            )
        }

        val sortedRepoUnits = allPrioritizedRepoUnits.sortedByDescending { it.roiScore }
        val topVitalRepoUnit = sortedRepoUnits.firstOrNull()

    return RepoUnitProjection(
        progressMap = progressMap,
        allPrioritizedRepoUnits = allPrioritizedRepoUnits,
        stagesRoadmap = stagesRoadmap,
        sortedRepoUnits = sortedRepoUnits,
        topVitalRepoUnit = topVitalRepoUnit
    )
}
