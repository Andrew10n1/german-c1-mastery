package com.example.ui.screens

import com.example.data.local.SrsCardStateEntity
import com.example.domain.engine.ControllerDirective
import com.example.domain.engine.DailyBeatType
import com.example.domain.engine.DailySessionBeat
import com.example.domain.engine.DirectiveActionType
import com.example.domain.engine.MasterControlState
import com.example.domain.engine.ParetoSummary
import com.example.domain.engine.PrioritizedSrsCard
import com.example.domain.model.BatchValidationReport
import com.example.domain.model.C1Pillar
import com.example.domain.model.C1VocabCard
import com.example.domain.model.CognitiveLoadLevel
import com.example.domain.model.ContentAuditReport
import com.example.domain.model.ContextTrack
import com.example.domain.model.ControllerStrategyMode
import com.example.domain.model.PersonalizedLibraryBundle
import com.example.domain.model.VisualDiagramType

/**
 * Shared state for the Exam Stage tests (behaviour + rendered shots), so the
 * stage is exercised with the same lead beat in both.
 */
internal object ExamStageTestState {

    fun leadBeat(
        title: String = "Mietpreise in Berlin",
        minutes: Int = 25,
        expression: String = "die Kaltmiete",
        meaning: String = "cold rent, excluding utilities"
    ) = DailySessionBeat(
        id = "lead",
        sectorNumber = 2,
        beatType = DailyBeatType.SRS_VOCAB_BURST,
        title = title,
        controllerReason = "Konnektoren sitzen noch nicht.",
        estimatedMinutes = minutes,
        targetPillar = C1Pillar.MODALPARTIKELN,
        srsCards = listOf(
            PrioritizedSrsCard(
                card = C1VocabCard(
                    id = "card-1",
                    pillar = C1Pillar.MODALPARTIKELN,
                    expression = expression,
                    grammarTag = "Nomen + Genitiv",
                    register = "neutral",
                    meaningEn = meaning,
                    exampleDe = "Die Kaltmiete beträgt 900 Euro.",
                    trapWarning = "Nicht mit der Warmmiete verwechseln.",
                    visualHint = "Miete vs. Nebenkosten",
                    diagramType = VisualDiagramType.COLLOCATION_NETWORK
                ),
                state = SrsCardStateEntity(
                    cardId = "card-1",
                    stabilityDays = 4f,
                    difficulty = 5f,
                    repetitions = 3,
                    lapses = 1,
                    nextReviewAt = 1_000L,
                    lastQuality = 3
                ),
                isDue = true,
                roiScore = 30f,
                priorityScore = 25f,
                controllerTag = "due"
            )
        )
    )

    fun controlState(
        queue: List<DailySessionBeat>,
        minutesToday: Int = 0,
        goalMinutes: Int = 25
    ) = MasterControlState(
        overallC1Index = 0f,
        cefrLevel = "",
        functionalC1ReadinessPercent = 0,
        examReadinessPercent = 0,
        selectedContextTrack = ContextTrack.GENERAL,
        strategyMode = ControllerStrategyMode.BALANCED_GROWTH,
        cognitiveLoad = CognitiveLoadLevel.UNKNOWN,
        calibrated = false,
        paretoSummary = ParetoSummary(
            vitalPillars = emptyList(),
            vitalGainSharePercent = 0,
            activeMistakesCount = 0,
            resolvedMistakesCount = 0,
            prunedItemsCount = 0,
            minutesSavedByPruning = 0,
            aiAddedContentCount = 0,
            headlineSummary = ""
        ),
        pillarSnapshots = emptyList(),
        stagesRoadmap = emptyList(),
        prioritizedRepoUnits = emptyList(),
        personalizedLibrary = PersonalizedLibraryBundle(
            contentAudit = ContentAuditReport("", "", emptyList(), emptyList(), emptyList()),
            validationReport = BatchValidationReport(
                batchName = "",
                totalExercises = 0,
                scenarioFamiliesCount = 0,
                skillsCovered = emptyMap(),
                contextDistribution = emptyMap(),
                difficultyDistribution = emptyMap(),
                duplicatesDetected = 0,
                qualityChecksCompleted = emptyList(),
                missingAudioAssets = emptyList(),
                integrationStatus = ""
            ),
            scenarioFamilies = emptyList(),
            exercises = emptyList()
        ),
        prioritizedPersonalizedExercises = emptyList(),
        conversations = emptyList(),
        mediations = emptyList(),
        footballScenarios = emptyList(),
        errorStats = emptyList(),
        dominantErrorArchetype = null,
        unresolvedMistakes = emptyList(),
        prunedItems = emptyList(),
        directive = ControllerDirective(
            actionType = DirectiveActionType.LAUNCH_TARGETED_DRILL,
            headline = "Ein Text. Eine Frage. Ein Tag, der zählt.",
            rationale = "Controller reason.",
            badgeText = "",
            roiBadgeText = "",
            targetPillar = C1Pillar.RHETORIK,
            targetModuleId = null,
            estimatedMinutes = 15
        ),
        orderedModules = emptyList(),
        orderedSrsCards = emptyList(),
        dueSrsCount = 0,
        dailyGoalMinutes = goalMinutes,
        minutesToday = minutesToday,
        streakDays = 0,
        totalXp = 0,
        aiDiagnosticBriefing = "",
        dailySessionQueue = queue
    )
}
