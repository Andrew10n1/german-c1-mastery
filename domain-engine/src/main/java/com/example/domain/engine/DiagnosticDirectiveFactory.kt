package com.example.domain.engine

import com.example.domain.model.C1Pillar
import com.example.domain.model.ContextTrack
import com.example.domain.model.PrioritizedRepoUnit
import com.example.domain.model.PrioritizedPersonalizedExercise
import com.example.domain.model.ErrorArchetype
import com.example.domain.model.CognitiveLoadLevel
import com.example.data.local.MistakeLedgerEntity
import com.example.domain.model.ControllerStrategyMode
import kotlin.math.roundToInt

fun synthesizeDirective(
        calibrated: Boolean,
        snapshots: List<PillarDiagnosticSnapshot>,
        orderedModules: List<PrioritizedModule>,
        topRepoUnit: PrioritizedRepoUnit?,
        topPersonalized: PrioritizedPersonalizedExercise?,
        selectedTrack: ContextTrack,
        unresolvedMistakes: List<MistakeLedgerEntity>,
        dominantError: ErrorArchetype?,
        cognitiveLoad: CognitiveLoadLevel,
        strategyMode: ControllerStrategyMode,
        dueCount: Int,
        overallIndex: Float,
        // Lane A personalisation (3 Dec 2026, Instinct): rationale track labels
        // get the profile-driven field label; empty profile keeps the old text.
        profile: com.example.data.resource.PersonalisationProfile = com.example.data.resource.PersonalisationProfile(),
        sessionIndex: Int = 0
    ): ControllerDirective {
        val topVital = snapshots.first()
        val targetModId = orderedModules.firstOrNull { it.module.pillar == topVital.pillar }?.module?.id
        val roiTag = "ROI +${topVital.roiScore.roundToInt()} pts · Tier L${topVital.targetDifficultyTier}"

        if (unresolvedMistakes.size >= 2) {
            val topMistakePillar = C1Pillar.entries.find { it.id == unresolvedMistakes.first().pillarId } ?: topVital.pillar
            return ControllerDirective(
                actionType = DirectiveActionType.FIX_CRITICAL_MISTAKES,
                headline = "Surgical Repair: ${unresolvedMistakes.size} Active Mistakes",
                rationale = "Fixing logged errors (${dominantError?.shortCode ?: "Register/Kasus"}) delivers 3.4× higher C1 ROI than passive reading.",
                badgeText = "MISTAKE REPAIR",
                roiBadgeText = "3.4× EXAM ROI",
                targetPillar = topMistakePillar,
                targetModuleId = targetModId,
                targetRepoUnitId = topRepoUnit?.unit?.id,
                estimatedMinutes = 3
            )
        }

        if (topRepoUnit != null && topRepoUnit.completedStepsCount < 3) {
            val bookBadge = topRepoUnit.unit.bookBridge?.shortBookBadge ?: "Stufe ${topRepoUnit.unit.stage}"
            val ctxGoal = topRepoUnit.unit.contexts[selectedTrack].orEmpty()
            val fieldLabel = profile.fieldFor(sessionIndex)?.labelDe
            return ControllerDirective(
                actionType = DirectiveActionType.LAUNCH_REPO_UNIT,
                headline = topRepoUnit.unit.title,
                rationale = "[$bookBadge · ${selectedTrack.shortLabel}" +
                    (fieldLabel?.let { " · $it" } ?: "") + "] $ctxGoal",
                badgeText = "80/20 VITAL UNIT",
                roiBadgeText = roiTag,
                targetPillar = topRepoUnit.unit.mappedPillar,
                targetModuleId = targetModId,
                targetRepoUnitId = topRepoUnit.unit.id,
                targetPersonalizedId = topPersonalized?.exercise?.id,
                estimatedMinutes = 5
            )
        }

        if (topPersonalized != null && (!topPersonalized.blindListeningDone || !topPersonalized.spontaneousSpeakingDone)) {
            return ControllerDirective(
                actionType = DirectiveActionType.LAUNCH_PERSONALIZED_LAB,
                headline = topPersonalized.exercise.title,
                rationale = topPersonalized.exercise.learningObjective,
                badgeText = "VISUAL C1 LAB · ${topPersonalized.exercise.difficulty}",
                roiBadgeText = "BLIND AUDIO + SPONTAN",
                targetPillar = topPersonalized.exercise.mappedPillar,
                targetModuleId = targetModId,
                targetRepoUnitId = topRepoUnit?.unit?.id,
                targetPersonalizedId = topPersonalized.exercise.id,
                estimatedMinutes = 5
            )
        }

        if (strategyMode == ControllerStrategyMode.EXAM_SPRINT || overallIndex >= 68f) {
            return ControllerDirective(
                actionType = DirectiveActionType.LAUNCH_SITUATIONS_SIMULATOR,
                headline = "Situations-Training & Gegenwind",
                rationale = "Train spontaneous C1 reactions under unexpected interruptions (${selectedTrack.shortLabel}).",
                badgeText = "LIVE SITUATION",
                roiBadgeText = roiTag,
                targetPillar = C1Pillar.MODALPARTIKELN,
                targetModuleId = targetModId,
                targetRepoUnitId = topRepoUnit?.unit?.id,
                estimatedMinutes = 5
            )
        }

        return ControllerDirective(
            actionType = DirectiveActionType.LAUNCH_TARGETED_DRILL,
            headline = "80/20 High-ROI Drill: ${topVital.pillar.shortLabel}",
            rationale = "Calibrated to Tier L${topVital.targetDifficultyTier}/4 (${topVital.roiSharePercent}% of total C1 upside).",
            badgeText = "PARETO CAT",
            roiBadgeText = roiTag,
            targetPillar = topVital.pillar,
            targetModuleId = targetModId,
            targetRepoUnitId = topRepoUnit?.unit?.id,
            estimatedMinutes = 4
        )
    }
