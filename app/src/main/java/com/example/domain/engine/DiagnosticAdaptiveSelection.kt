package com.example.domain.engine

import android.content.Context
import android.util.Log
import com.example.data.local.AdaptiveLearningTaskEntity
import com.example.data.local.ReadingMissionStepEntity
import com.example.domain.model.AdaptiveRemediationPlan
import com.example.domain.model.AdaptiveProductionPrompt
import com.example.domain.model.C1Pillar
import com.example.domain.model.C1QuizItem
import com.example.domain.model.C1SkillDomain
import com.example.domain.model.CognitiveLoadLevel
import com.example.data.resource.GermanLearningResource
import org.json.JSONObject
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.launch
import kotlinx.coroutines.sync.withLock
import kotlin.math.max
import kotlin.math.min
import kotlin.math.roundToInt
import java.util.UUID

internal suspend fun DiagnosticController.retryOfflineProductionAssessmentLocked(
        queueId: String,
        diagnosticBriefing: String
    ): Result<Unit> {
        val queued = dao.getOfflineAssessmentQueueItem(queueId)
            ?: return Result.failure(IllegalStateException("Queued assessment was not found."))
        val task = dao.getAdaptiveLearningTask(queued.taskId)
        if (
            task == null || task.status != ADAPTIVE_TASK_PENDING ||
            task.stage != queued.stage || task.cycleNumber != queued.cycleNumber
        ) {
            dao.incrementOfflineAssessmentAttempt(queueId)
            return Result.failure(
                IllegalStateException("The saved response belongs to a task that is no longer active.")
            )
        }
        val storedPrompt = dao.getAdaptiveTaskPrompts(task.taskId, task.stage, task.cycleNumber)
            .singleOrNull { it.promptId == queued.promptId }
        if (storedPrompt == null) {
            dao.incrementOfflineAssessmentAttempt(queueId)
            return Result.failure(IllegalStateException("The saved assessment prompt is no longer available."))
        }
        val skill = C1SkillDomain.fromId(storedPrompt.skillId)
        if (skill == null) {
            dao.incrementOfflineAssessmentAttempt(queueId)
            return Result.failure(IllegalStateException("The saved assessment has an unknown skill."))
        }
        val prompt = AdaptiveProductionPrompt(
            promptId = storedPrompt.promptId,
            promptIndex = storedPrompt.promptIndex,
            skill = skill,
            titleDe = storedPrompt.titleDe,
            contextDe = storedPrompt.contextDe,
            instructionDe = storedPrompt.instructionDe,
            targetObjectiveDe = storedPrompt.targetObjectiveDe,
            sourceResourceTitle = storedPrompt.sourceResourceTitle,
            sourceResourceUrl = storedPrompt.sourceResourceUrl
        )
        val plan = AdaptiveRemediationPlanner.toPlan(task)
        if (plan == null) {
            dao.incrementOfflineAssessmentAttempt(queueId)
            return Result.failure(IllegalStateException("The saved adaptive plan is no longer available."))
        }
        val assessment = try {
            geminiService.evaluateAdaptiveProductionResponse(
                plan = plan,
                prompt = prompt,
                response = queued.response,
                diagnosticBriefing = diagnosticBriefing
            )
        } catch (cancelled: CancellationException) {
            throw cancelled
        } catch (error: Exception) {
            dao.incrementOfflineAssessmentAttempt(queueId)
            return Result.failure(error)
        }
        val assessmentFailure = assessment.exceptionOrNull()
        if (assessmentFailure is CancellationException) throw assessmentFailure
        if (assessmentFailure != null) {
            dao.incrementOfflineAssessmentAttempt(queueId)
            return Result.failure(assessmentFailure)
        }
        return try {
            recordAdaptiveProductionAssessment(
                task = task,
                prompt = prompt,
                response = queued.response,
                assessment = assessment.getOrThrow()
            )
            dao.deleteOfflineAssessmentQueueItem(queueId)
            Result.success(Unit)
        } catch (error: CancellationException) {
            throw error
        } catch (error: Exception) {
            dao.incrementOfflineAssessmentAttempt(queueId)
            Result.failure(error)
        }
    }

internal fun DiagnosticController.selectNextAdaptiveItemImpl(
        pool: List<C1QuizItem>,
        state: MasterControlState,
        alreadyAskedIds: Set<String>,
        recentConsecutiveErrors: Int,
        calibrationMode: Boolean,
        coveredPillarsInSession: Set<C1Pillar>,
        pinnedPillar: C1Pillar? = null,
        mistakeRepairMode: Boolean = false
    ): C1QuizItem? {
        val candidates = pool.filterNot { it.id in alreadyAskedIds }.ifEmpty { pool }
        val pillarMap = state.pillarSnapshots.associateBy { it.pillar }
        val activeMistakeSourceIds = state.unresolvedMistakes.map { it.sourceItemId }.toSet()
        val activeMistakeArchetypes = state.unresolvedMistakes.map { it.archetypeId }.toSet()

        val prioritizedCandidates = if (mistakeRepairMode) {
            candidates.filter { it.id in activeMistakeSourceIds }.ifEmpty { candidates }
        } else {
            candidates
        }

        return prioritizedCandidates.maxByOrNull { item ->
            val snap = pillarMap[item.pillar]
            val mastery = snap?.mastery ?: 50f
            val sigma = snap?.confidenceSigma ?: 20f
            val currentTier = snap?.targetDifficultyTier ?: 2
            val targetTier = PsychometricMathEngine.selectDifficultyTier(
                mastery = mastery,
                sigma = sigma,
                currentTier = currentTier,
                challengeBias = state.strategyMode.targetDifficultyBias
            )

            val theta = PsychometricMathEngine.masteryToTheta(mastery) + state.strategyMode.targetDifficultyBias
            val adjustedTheta = if (recentConsecutiveErrors >= 2 || state.cognitiveLoad == CognitiveLoadLevel.FATIGUED) {
                theta - 0.78f
            } else {
                theta
            }

            val a = PsychometricMathEngine.difficultyToDiscrimination(item.difficulty, item.isAiGenerated)
            val b = PsychometricMathEngine.difficultyToBeta(item.difficulty)
            val fisher3Pl = PsychometricMathEngine.fisherInformation3Pl(adjustedTheta, a, b, PsychometricMathEngine.GUESSING_FLOOR)

            val targetSuccess = (
                0.72f + state.strategyMode.targetDifficultyBias * 0.06f -
                    (sigma / 100f) * 0.08f
                )
                .coerceIn(0.55f, 0.82f)
            val predictedSuccess = PsychometricMathEngine.predictedSuccess(
                mastery, sigma, item.difficulty, item.isAiGenerated
            )
            val challengeFit = (1f - kotlin.math.abs(targetSuccess - predictedSuccess)).coerceAtLeast(0.25f)
            val tierAlignment = if (item.difficulty == targetTier) 1.1f else 1.0f
            val ucbExplore = 1f + (sigma / 32f)

            val roiMultiplier = when {
                pinnedPillar != null && item.pillar == pinnedPillar -> 3.6f
                pinnedPillar != null -> 0.18f
                calibrationMode && item.pillar !in coveredPillarsInSession -> 3.2f
                snap?.isParetoVital20 == true -> 1.92f
                snap?.statusTag == PillarStatusTag.MASTERED -> 0.30f
                else -> ((snap?.roiScore ?: 25f) / 28f).coerceIn(0.55f, 2.1f)
            }

            val mistakeBoost = when {
                mistakeRepairMode && item.id in activeMistakeSourceIds -> 5.5f
                mistakeRepairMode && item.archetype.id in activeMistakeArchetypes -> 2.8f
                item.id in activeMistakeSourceIds -> 2.6f
                item.archetype == state.dominantErrorArchetype -> 1.48f
                else -> 1.0f
            }

            // Unreviewed AI items get no selection advantage over curated items; targeted repair
            // already earns its weight through mistakeBoost.
            val aiCustomBoost = 1.0f

            fisher3Pl * challengeFit * tierAlignment * ucbExplore * roiMultiplier * mistakeBoost * aiCustomBoost
        }
    }

internal suspend fun DiagnosticController.createAdaptiveLearningTaskImpl(
        plan: AdaptiveRemediationPlan,
        resource: GermanLearningResource?
    ): AdaptiveLearningTaskEntity {
        ensureInitialized()
        dao.getPendingAdaptiveTaskForSkill(plan.skill.id)?.let { return it }
        val now = System.currentTimeMillis()
        val task = AdaptiveLearningTaskEntity(
            taskId = plan.planId,
            planId = plan.planId,
            skillId = plan.skill.id,
            targetPillarId = plan.targetPillar.id,
            evidenceCount = plan.evidenceCount,
            evidenceSummaryDe = plan.evidenceSummaryDe,
            objectiveDe = plan.objectiveDe,
            scaffoldingLevel = plan.scaffoldingLevel,
            taskConstraintDe = plan.taskConstraintDe,
            successCriteriaDe = plan.successCriteriaDe,
            minimumScorePercent = plan.minimumScorePercent,
            maxAttempts = plan.maxAttempts,
            retryRuleDe = plan.retryRuleDe,
            delayedTransferTaskDe = plan.delayedTransferTaskDe,
            transferDelayHours = plan.transferDelayHours,
            interventionType = plan.interventionType.name,
            stage = ADAPTIVE_STAGE_REMEDIATE,
            cycleNumber = 0,
            attemptedCount = 0,
            correctCount = 0,
            dueAt = now,
            status = ADAPTIVE_TASK_PENDING,
            sourceResourceTitle = resource?.title,
            sourceResourceUrl = resource?.url,
            sourceResourceSummary = resource?.summaryDe,
            sourceResourceAccessNote = resource?.accessNoteDe,
            createdAt = now,
            updatedAt = now
        )
        dao.upsertAdaptiveLearningTask(task)
        if (plan.skill == C1SkillDomain.READING) {
            dao.insertReadingMissionSteps(
                ReadingMissionPlan.steps.mapIndexed { index, (stepId, instruction) ->
                    ReadingMissionStepEntity(
                        taskId = task.taskId,
                        stepNumber = index + 1,
                        stepId = stepId,
                        instruction = instruction,
                        status = "PENDING",
                        createdAt = now + index
                    )
                }
            )
        }
        val evidenceIds = dao.getRecentLearningObservations(200)
            .filter {
                it.isValid && it.scorePercent != null &&
                    (it.skillId == plan.skill.id ||
                        AdaptiveRemediationPlanner.skillFor(it.taskType, it.pillarId) == plan.skill)
            }
            .take(plan.evidenceCount.coerceAtLeast(0))
            .map { it.observationId }
        recordControllerDecision(
            decisionType = "ADAPTIVE_TASK",
            selectedAction = "${task.skillId}:${task.interventionType}:${task.stage}",
            rationale = "${plan.evidenceSummaryDe} ${plan.objectiveDe}",
            observationIds = evidenceIds,
            createdAt = now
        )
        return task
    }
