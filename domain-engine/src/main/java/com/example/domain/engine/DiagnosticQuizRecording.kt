package com.example.domain.engine

import com.example.data.local.LearningObservationEntity
import com.example.data.local.DiagnosticSessionLogEntity
import com.example.data.local.ErrorPatternEntity
import com.example.data.local.PillarMasteryEntity
import com.example.domain.model.C1QuizItem
import com.example.domain.model.C1SkillDomain
import org.json.JSONObject

/**
 * Lane K (3 Dec 2026, Instinct; owner decision, option a): how much a repeated
 * correct answer on an already-seen template counts toward mastery. Before this,
 * the full Bayesian posterior was discarded for known templates, so a strong
 * learner who had seen every template stopped moving (Lane G's measured bug: a
 * true ~90 read as ~86). A repeated correct answer now closes this fraction of
 * the gap to the freshly computed posterior; the full update stays reserved for
 * new templates. Repeated WRONG answers keep the old behavior (no mastery move):
 * their signal already flows through the mistake ledger and repair queue.
 */
private const val REPEATED_TEMPLATE_MASTERY_CREDIT = 0.25f

suspend fun DiagnosticController.recordQuizAnswerImpl(
        item: C1QuizItem,
        selectedIndex: Int = item.correctIndex,
        isCorrect: Boolean,
        responseTimeMs: Long,
        markCalibrated: Boolean = false,
        isLastInBurst: Boolean = false,
        isAssisted: Boolean = false
    ): Boolean {
        // Rule-made alternatives can be valid German. Wording comparison is practice, not a model or scheduling signal.
        if (item.originalWordingOnly) return false
        ensureInitialized()
        require(item.options.indices.contains(selectedIndex)) { "Selected option index is invalid." }
        require(isCorrect == (selectedIndex == item.correctIndex)) {
            "Quiz correctness must match the selected and answer-key indices."
        }
        val now = System.currentTimeMillis()
        if (isAssisted) {
            recordAssistedQuizAnswer(item, selectedIndex, isCorrect, now)
            return false
        }
        val skill = C1SkillDomain.fromId(item.assessedSkillId)
            ?: AdaptiveRemediationPlanner.skillFor("QUIZ", item.pillar.id)
        val taskType = if (skill == C1SkillDomain.READING) "READING_COMPREHENSION" else "QUIZ"
        val assessmentVersion = quizTemplateVersion(item, skill)
        val isNewTemplate = dao.getComparableLearningObservations(taskType, assessmentVersion).isEmpty()
        val currentPillars = dao.getAllPillarMasteryOnce().associateBy { it.pillarId }
        val existing = currentPillars[item.pillar.id] ?: PillarMasteryEntity(
            item.pillar.id, 52f, 22f, 2, 0, 0, 0, 0, now
        )

        val (projectedMastery, projectedSigma) = PsychometricMathEngine.projectTemporalPrior(
            existing.masteryScore,
            existing.confidenceSigma,
            existing.lastPracticedAt,
            now
        )

        // 12 Dec 2026: feed the item-difficulty calibration with the model's expectation before this answer.
        try {
            srsSchedulingConfigProvider().itemAnswerObserver?.invoke(
                ItemDifficultyCalibrator.groupKey(item),
                PsychometricMathEngine.probabilityAtMastery(projectedMastery, item.difficulty, item.isAiGenerated),
                isCorrect
            )
        } catch (_: Exception) {}

        val posterior = PsychometricMathEngine.computeBayesian3PlUpdate(
            priorMastery = projectedMastery,
            priorSigma = projectedSigma,
            currentTier = existing.targetDifficultyTier,
            // Challenge check is inclusive: the third consecutive correct answer is the
            // one that may promote. Mirrors the scored-evidence path below (sessionStreak).
            recentStreak = if (isCorrect) existing.recentStreak + 1 else 0,
            itemDifficulty = item.difficulty,
            isAiSurgical = item.isAiGenerated,
            isCorrect = isCorrect,
            responseTimeMs = responseTimeMs,
            guessingFloorC = PrecisionGateways.guessingFloorFor(item.pillar.name, item.isAiGenerated),
            archetypeId = item.archetype.id,
            personalRtBaseline = personalRtBaseline
        )

        val newStreak = if (isCorrect) existing.recentStreak + 1 else 0

        val updatedPillar = existing.copy(
            masteryScore = posterior.updatedMastery,
            confidenceSigma = posterior.updatedSigma,
            targetDifficultyTier = posterior.updatedTier,
            attemptsCount = existing.attemptsCount + 1,
            correctCount = existing.correctCount + if (isCorrect) 1 else 0,
            recentStreak = newStreak,
            lastPracticedAt = now
        )

        // Precision Mistake Ledger & Automaticity-Gated Auto-Pruning
        updateMistakeLedgerForQuiz(item, selectedIndex, isCorrect, isNewTemplate, posterior, existing, now)

        val errorMap = dao.getErrorPatternsOnce().associateBy { it.archetypeId }
        val errEntity = errorMap[item.archetype.id] ?: ErrorPatternEntity(item.archetype.id, 0, 0, 0L)
        dao.upsertErrorPattern(
            if (isCorrect) errEntity.copy(remediationCount = errEntity.remediationCount + 1)
            else errEntity.copy(errorCount = errEntity.errorCount + 1, lastTriggeredAt = now)
        )

        dao.insertSessionLog(
            DiagnosticSessionLogEntity(
                timestamp = now,
                pillarId = item.pillar.id,
                difficulty = item.difficulty,
                isCorrect = isCorrect,
                responseTimeMs = responseTimeMs,
                archetypeId = item.archetype.id
            )
        )
        val nonBinaryEvidence = LearningEvidenceRules.buildRawEvidence(
            responseTimeMs = responseTimeMs,
            // No learner-reported confidence or measured automaticity exists for a quiz tap:
            // the response-time class goes into extraFields instead of invented numbers.
            extraFields = mapOf(
                "automaticityClass" to posterior.automaticity.name,
                "itemId" to item.id,
                "archetypeId" to item.archetype.id,
                "selectedIndex" to selectedIndex,
                "isCorrect" to isCorrect
            ) +
                (item.remediationTaskId?.let { mapOf("remediationTaskId" to it) } ?: emptyMap())
        )
        answersSinceCalibration++
        if (answersSinceCalibration >= IRT_RECALIBRATE_EVERY) recalibrateIrt()
        // Lane K (3 Dec 2026, Instinct, option a): on a known template the full
        // posterior is still withheld, but a correct answer now moves mastery a
        // little (REPEATED_TEMPLATE_MASTERY_CREDIT of the gap to the posterior),
        // so consistently correct learners keep converging upward. Tier and
        // counters keep the conservative prior values; only mastery/sigma move.
        val dampenedRepeatedUpdate = if (
            !isNewTemplate && isCorrect && posterior.updatedMastery > existing.masteryScore
        ) {
            updatedPillar.copy(
                masteryScore = existing.masteryScore +
                    (posterior.updatedMastery - existing.masteryScore) * REPEATED_TEMPLATE_MASTERY_CREDIT,
                confidenceSigma = existing.confidenceSigma +
                    (posterior.updatedSigma - existing.confidenceSigma) * REPEATED_TEMPLATE_MASTERY_CREDIT,
                targetDifficultyTier = existing.targetDifficultyTier
            )
        } else null
        val effectiveMasteryUpdate = if (isNewTemplate) updatedPillar else dampenedRepeatedUpdate
        persistLearningObservation(
            LearningObservationEntity(
                observationId = "quiz_${item.id}_$now",
                sessionId = null,
                taskType = taskType,
                itemVersion = assessmentVersion,
                pillarId = item.pillar.id,
                scorePercent = if (isCorrect) 100 else 0,
                dimensionsJson = JSONObject(mapOf(
                    "correct" to isCorrect,
                    "automaticity" to posterior.automaticity.name,
                    "repeatedTemplate" to !isNewTemplate
                )).toString(),
                rawEvidenceJson = nonBinaryEvidence,
                evaluatorVersion = "psychometric-3pl-rt-v2",
                confidence = QUIZ_EVIDENCE_RELIABILITY,
                isValid = true,
                validityReason = null,
                promptId = null,
                recordingUri = null,
                createdAt = now,
                skillId = skill?.id
            ),
            pillar = item.pillar.takeIf { effectiveMasteryUpdate != null },
            masteryUpdate = effectiveMasteryUpdate
        )
        recordQuizTransferEvidence(item, isCorrect, responseTimeMs, isLastInBurst, assessmentVersion, posterior, now)

        dao.getControllerConfigOnce()?.let { config ->
            val xpGain = if (isCorrect) 15 + item.difficulty * 5 else 5
            dao.upsertControllerConfig(
                updateDailyActivity(config, xpGain, 1, config.diagnosticCalibrated || markCalibrated)
            )
        }

        // Check if unresolved mistakes in this pillar warrant autonomous AI content synthesis
        val pillarUnresolved = dao.getMistakeLedgerOnce().count { !it.isResolved && it.pillarId == item.pillar.id }
        val existingAiForPillar = dao.getAiQuizOnce().count { it.pillarId == item.pillar.id }
        return !isCorrect && pillarUnresolved >= 2 && existingAiForPillar < 6
    }
