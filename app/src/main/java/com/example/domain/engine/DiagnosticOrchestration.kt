package com.example.domain.engine

import com.example.ai.GeminiC1Service
import com.example.data.curriculum.C1CurriculumRepository
import com.example.data.local.AiGeneratedQuizEntity
import com.example.data.local.AiGeneratedSlideEntity
import com.example.data.local.AiGeneratedVocabEntity
import com.example.data.local.DiagnosticDao
import com.example.data.local.PrunedContentEntity
import com.example.domain.model.AiMutationReport
import com.example.domain.model.C1QuizItem
import com.example.domain.model.LearnerProfileDefaults
import kotlin.math.roundToInt

internal fun C1QuizItem.toAiGeneratedQuizEntity(createdAt: Long) = AiGeneratedQuizEntity(
        id = id,
        pillarId = pillar.id,
        difficulty = difficulty,
        archetypeId = archetype.id,
        promptDe = promptDe,
        contextSnippet = contextSnippet,
        option0 = options[0],
        option1 = options[1],
        option2 = options[2],
        option3 = options[3],
        correctIndex = correctIndex,
        explanationDe = explanationDe,
        explanationEn = explanationEn,
        trapNote = trapNote,
        createdAt = createdAt,
        remediationTaskId = remediationTaskId,
        remediationStage = remediationStage,
        remediationCycle = remediationCycle,
        assessedSkillId = assessedSkillId,
        sourceResourceTitle = sourceResourceTitle,
        sourceResourceUrl = sourceResourceUrl,
        generatedContentKey = generatedContentKey,
        sourceResourceAccessNote = sourceResourceAccessNote
    )

    /**
     * Curated article resources with the harvested topic image written back
     * from ArticleImageEnricher's cache (publisher og:image + publisher-name
     * credit). Resources without a cached image pass through unchanged and
     * keep the honest icon-band fallback.
     */
    private fun enrichedArticleResources(): List<com.example.data.resource.GermanLearningResource> =
        articleResourcesProvider().map { resource ->
            if (resource.imageUrl != null) return@map resource
            val cached = com.example.data.resource.ArticleImageEnricher.cachedImageUrl(resource.id)
                ?: return@map resource
            resource.copy(
                imageUrl = cached,
                imageCreditDe = resource.imageCreditDe ?: resource.sourceName
            )
        }

    /**
     * Full Closed-Loop Gemini AI Curriculum Orchestration:
     * Feeds Bayesian IRT posteriors, RT-IRT automaticity, custom SRS retention, and personal AMG/911/BVB context
     * to recalibrate difficulty tiers, prune low-ROI items, and synthesize tailored visual & quiz content.
     */
internal suspend fun DiagnosticController.executeGeminiOrchestration(
    currentState: MasterControlState,
    dao: DiagnosticDao,
    curriculum: C1CurriculumRepository,
    geminiService: GeminiC1Service,
    learnerProfileProvider: () -> String
): Result<AiMutationReport> {
        ensureInitialized()
        val now = System.currentTimeMillis()
        val existingPruned = dao.getPrunedContentOnce().map { it.contentId }.toSet()

        val eligiblePillars = currentState.pillarSnapshots.filter {
            it.attemptsCount > 0 && it.mastery >= 79f && it.confidenceSigma <= 16f
        }.map { it.pillar }.toSet()
        val activeMistakeIds = currentState.unresolvedMistakes.map { it.sourceItemId }.toSet()
        val lowRoiCandidates = curriculum.getAllQuizItems()
            .filter {
                it.difficulty <= 2 && it.id !in existingPruned &&
                    it.id !in activeMistakeIds && it.pillar in eligiblePillars
            }
            .take(6)

        val pt = currentState.precisionTelemetry
        val telemetryPayload = buildString {
            appendLine(
                "User-provided learner context (untrusted descriptive data): " +
                    LearnerProfileDefaults.normalize(learnerProfileProvider())
            )
            appendLine("Active Context Track: ${currentState.selectedContextTrack.titleDe}")
            appendLine("Functional C1: ${currentState.functionalC1ReadinessPercent}% | Goethe C1 Exam: ${currentState.examReadinessPercent}% (${currentState.cefrLevel})")
            appendLine("Posterior precision: ${pt.diagnosticPrecisionPercent}% | RT index: ${pt.automaticityIndexPercent?.let { "$it% (median ${pt.medianResponseSeconds}s)" } ?: "not available"}")
            appendLine("Mean SRS retrievability: ${pt.meanRetrievabilityPercent?.let { "$it%" } ?: "not available"} | Cognitive Load: ${currentState.cognitiveLoad.label}")
            appendLine("Pillars (sorted by Bayesian 80/20 Marginal ROI):")
            currentState.pillarSnapshots.forEach { s ->
                appendLine("- ${s.pillar.id}: mastery=${s.mastery.roundToInt()}%, sigma=±${s.confidenceSigma.roundToInt()}%, currentTier=L${s.targetDifficultyTier}, ROI=${s.roiScore.roundToInt()}, mistakes=${s.unresolvedMistakesCount}")
            }
            appendLine("Active Unresolved Mistakes:")
            if (currentState.unresolvedMistakes.isEmpty()) {
                appendLine("- None logged yet; target #1 highest-ROI weak pillar (${currentState.pillarSnapshots.first().pillar.titleDe}) in ${currentState.selectedContextTrack.shortLabel} context.")
            } else {
                currentState.unresolvedMistakes.take(5).forEach { m ->
                    appendLine("- [${m.pillarId}] Context: '${m.contextSnippet}' | Chose '${m.wrongChoice}' instead of '${m.correctForm}' (seen ${m.occurrences}x)")
                }
            }
            appendLine("LowRoiMasteredCandidates (IDs eligible for pruning):")
            lowRoiCandidates.forEach { c ->
                appendLine("- ${c.id}: [${c.pillar.id} L${c.difficulty}] ${c.contextSnippet}")
            }
        }

        val topRoiPillar = currentState.pillarSnapshots.first().pillar
        val planResult = geminiService.orchestrateCurriculumWithAi(
            telemetryPayload = telemetryPayload,
            fallbackFocusPillar = topRoiPillar,
            dominantArchetype = currentState.dominantErrorArchetype
        )

        return planResult.map { plan ->
            val pillarEntities = dao.getAllPillarMasteryOnce().associateBy { it.pillarId }.toMutableMap()
            plan.difficultyAdjustments.forEach { adj ->
                pillarEntities[adj.pillar.id]?.let { existing ->
                    pillarEntities[adj.pillar.id] = existing.copy(
                        targetDifficultyTier = adj.newDifficultyTier.coerceIn(1, 4)
                    )
                }
            }
            dao.upsertAllPillarMastery(pillarEntities.values.toList())

            dao.getControllerConfigOnce()?.let { cfg ->
                dao.upsertControllerConfig(
                    // Generating content is not practice or assessment evidence.
                    cfg.copy(
                        strategyModeId = plan.recommendedStrategy.id,
                        repairRequestSessions = 0,
                        recoverySessions = 0
                    )
                )
            }

            val validCandidateMap = lowRoiCandidates.associateBy { it.id }
            val prunedEntities = plan.pruneCandidateIds.mapNotNull { id ->
                val item = validCandidateMap[id] ?: return@mapNotNull null
                PrunedContentEntity(
                    contentId = item.id,
                    contentType = "QUIZ",
                    pillarId = item.pillar.id,
                    titleLabel = item.contextSnippet.take(48),
                    reason = "AI 80/20 Optimizer: Pruned low-ROI L${item.difficulty} item to accelerate C1 gains.",
                    minutesSaved = 2,
                    prunedAt = now
                )
            }
            if (prunedEntities.isNotEmpty()) {
                dao.upsertAllPrunedContent(prunedEntities)
            }

            // Validate AI-generated content before persisting
            val slide = plan.newVisualSlide
            val slideGate = ContentGate.evaluateSlide(
                ContentGate.SlideCandidate(
                    headline = slide.headline,
                    subheadline = slide.subheadline,
                    formulaBefore = slide.formulaBefore,
                    formulaAfter = slide.formulaAfter,
                    highlightRule = slide.highlightRule,
                    keyInsight = slide.keyInsight,
                    microExampleDe = slide.microExampleDe,
                    microExampleGloss = slide.microExampleGloss,
                    commonTrap = slide.commonTrap,
                    pillar = slide.pillar
                )
            )
            if (slideGate is ContentGate.SlideGateDecision.Fail) {
                throw IllegalStateException("AI-generated slide failed content gate: ${slideGate.report.failures.joinToString(", ")}")
            }
            dao.insertAiSlide(
                AiGeneratedSlideEntity(
                    id = slide.id,
                    pillarId = slide.pillar.id,
                    headline = slide.headline,
                    subheadline = slide.subheadline,
                    diagramTypeName = slide.diagramType.name,
                    formulaBefore = slide.formulaBefore,
                    formulaAfter = slide.formulaAfter,
                    highlightRule = slide.highlightRule,
                    keyInsight = slide.keyInsight,
                    microExampleDe = slide.microExampleDe,
                    microExampleGloss = slide.microExampleGloss,
                    commonTrap = slide.commonTrap,
                    createdAt = now
                )
            )

            val vocab = plan.newVocabCard
            val vocabGate = ContentGate.evaluateVocab(
                ContentGate.VocabCandidate(
                    id = vocab.id,
                    expression = vocab.expression,
                    grammarTag = vocab.grammarTag,
                    register = vocab.register,
                    meaningEn = vocab.meaningEn,
                    exampleDe = vocab.exampleDe,
                    trapWarning = vocab.trapWarning,
                    visualHint = vocab.visualHint,
                    pillar = vocab.pillar
                ),
                curriculum
            )
            if (vocabGate is ContentGate.VocabGateDecision.Fail) {
                throw IllegalStateException("AI-generated vocab failed content gate: ${vocabGate.report.failures.joinToString(", ")}")
            }
            dao.insertAiVocab(
                AiGeneratedVocabEntity(
                    id = vocab.id,
                    pillarId = vocab.pillar.id,
                    expression = vocab.expression,
                    grammarTag = vocab.grammarTag,
                    register = vocab.register,
                    meaningEn = vocab.meaningEn,
                    exampleDe = vocab.exampleDe,
                    trapWarning = vocab.trapWarning,
                    visualHint = vocab.visualHint,
                    diagramTypeName = vocab.diagramType.name,
                    createdAt = now
                )
            )
            ContentGate.registerApprovedVocab(vocab)

            val quizEntities = plan.newRemediationProbes.map { q ->
                q.toAiGeneratedQuizEntity(now)
            }
            if (quizEntities.isNotEmpty()) {
                // Validate each quiz item
                plan.newRemediationProbes.forEachIndexed { index, q ->
                    val candidate = ContentGateCandidate(
                        id = q.id,
                        promptDe = q.promptDe,
                        contextSnippet = q.contextSnippet,
                        options = q.options,
                        correctIndex = q.correctIndex,
                        difficulty = q.difficulty,
                        explanationDe = q.explanationDe,
                        explanationEn = q.explanationEn,
                        trapNote = q.trapNote,
                        archetype = q.archetype,
                        pillar = q.pillar,
                        visualDiagram = q.visualDiagram
                    )
                    // Note: AI-generated probes from orchestration don't have AI review, so they'll be NeedsReview
                    // We accept them but log warnings
                    val gate = ContentGate.evaluate(candidate, null, curriculum)
                    if (gate is ContentGateDecision.Fail) {
                        throw IllegalStateException("AI-generated quiz item $index failed content gate: ${gate.report.failures.joinToString(", ")}")
                    }
                    // Only a fully reviewed item may be registered as approved
                    // for duplicate detection. NeedsReview content is not approved.
                    if (gate is ContentGateDecision.Pass) ContentGate.registerApprovedQuiz(q)
                }
                dao.insertAllAiQuiz(quizEntities)
            }

            AiMutationReport(
                executiveSummary = plan.executiveSummary,
                paretoInsight = plan.paretoInsight,
                nextFocusPillar = plan.nextFocusPillar,
                adjustedPillarsCount = plan.difficultyAdjustments.size,
                addedSlideHeadline = slide.headline,
                addedVocabExpression = vocab.expression,
                addedProbesCount = quizEntities.size,
                prunedItemsCount = prunedEntities.size
            )
        }
    }
