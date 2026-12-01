package com.example.domain.engine

import com.example.domain.model.AdaptiveProductionAssessment
import com.example.domain.model.AdaptiveProductionPrompt
import com.example.domain.model.AdaptiveRemediationPlan
import com.example.domain.model.AiOrchestrationPlan
import com.example.domain.model.C1Pillar
import com.example.domain.model.ErrorArchetype
import com.example.domain.model.VisualDiagramType

/**
 * The AI coaching surface the domain engine needs.
 *
 * Implemented by com.example.ai.GeminiC1Service in :app. The interface lives
 * in :domain-engine so the engine never depends on the app module; every
 * parameter and return type is a :core-model or :domain-engine type. Member
 * set mirrors exactly the service members the engine calls (1 Dec 2026,
 * stage 4b).
 */
interface GeminiCoachingPort {
    val modelVersion: String
    fun authenticLessonGenerator(): AuthenticLessonGenerator
    suspend fun orchestrateCurriculumWithAi(
        telemetryPayload: String,
        fallbackFocusPillar: C1Pillar,
        dominantArchetype: ErrorArchetype?
    ): Result<AiOrchestrationPlan>
    suspend fun evaluateAdaptiveProductionResponse(
        plan: AdaptiveRemediationPlan,
        prompt: AdaptiveProductionPrompt,
        response: String,
        diagnosticBriefing: String
    ): Result<AdaptiveProductionAssessment>
    suspend fun evaluateProductionPrompt(
        prompt: AdaptiveProductionPrompt,
        response: String,
        diagnosticBriefing: String
    ): Result<AdaptiveProductionAssessment>
    suspend fun evaluateWritingRevision(
        prompt: AdaptiveProductionPrompt,
        revisedResponse: String,
        previousDraft: String,
        previousAssessment: AdaptiveProductionAssessment,
        diagnosticBriefing: String
    ): Result<WritingRevisionAssessment>
    fun diagramForPillar(pillar: C1Pillar): VisualDiagramType
}
