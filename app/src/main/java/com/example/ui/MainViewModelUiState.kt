package com.example.ui

import com.example.data.resource.GermanLearningResource
import com.example.data.resource.ResourceDiscoveryReport
import com.example.domain.engine.NaturalnessGuidance
import com.example.domain.model.AiMutationReport
import com.example.domain.model.C1Pillar
import com.example.domain.model.C1QuizItem
import com.example.domain.model.SituationAiFeedback
import com.example.domain.model.SpontaneousCoachingEvaluation
import com.example.domain.model.VisualSlide
import com.example.domain.model.WritingDiagnosticResult
import com.example.domain.engine.DiscussionTopic
import com.example.domain.engine.SimulationTurn

enum class ArenaMode(val title: String) {
    ADAPTIVE_CAT("80/20 Adaptive CAT"),
    MISTAKE_REPAIR("Surgical Mistake Repair"),
    CALIBRATION_SWEEP("6-Pillar Diagnostic Sweep"),
    AI_CUSTOM_DRILLS("Gemini AI Custom Drills"),
    PINNED_PILLAR("Targeted Pillar Drill")
}

data class ArenaUiState(
    val mode: ArenaMode = ArenaMode.ADAPTIVE_CAT,
    val currentItem: C1QuizItem? = null,
    val selectedOptionIndex: Int? = null,
    val isSubmitted: Boolean = false,
    val questionNumber: Int = 1,
    val totalQuestions: Int = 6,
    val correctInSession: Int = 0,
    val consecutiveErrors: Int = 0,
    val askedIds: Set<String> = emptySet(),
    val coveredPillars: Set<C1Pillar> = emptySet(),
    val interventionSlide: VisualSlide? = null,
    val sessionFinished: Boolean = false,
    val adaptiveTaskSession: Boolean = false,
    val pinnedPillar: C1Pillar? = null,
    val questionStartMs: Long = System.currentTimeMillis(),
    val isRecording: Boolean = false,
    val isAdvancing: Boolean = false,
    val submissionError: String? = null
)

sealed interface WritingEvalUiState {
    data object Idle : WritingEvalUiState
    data object Loading : WritingEvalUiState
    /** A draft/revision was assessed. roundNumber/isRevision let the UI render
     *  round-appropriate headers (DRAFT→ANALYZE→FEEDBACK→REFINE→REWRITE→REASSESS, §17). */
    data class Success(
        val result: WritingDiagnosticResult,
        val roundNumber: Int = 1,
        val isRevision: Boolean = false
    ) : WritingEvalUiState
    /** Assessment failed and the learner's text was NOT lost: the draft is kept so
     *  the same text can be resubmitted without retyping (AI-failure surfacing, §17). */
    data class Error(val message: String, val canRetry: Boolean = false, val retryTopic: String? = null) : WritingEvalUiState
}

sealed interface NaturalnessCoachUiState {
    data object Idle : NaturalnessCoachUiState
    data object Loading : NaturalnessCoachUiState
    data class Success(
        val guidance: com.example.domain.engine.NaturalnessGuidance,
        val utterance: String,
        val contextDe: String,
        val saved: Boolean = false,
        val saving: Boolean = false,
        val saveError: String? = null
    ) : NaturalnessCoachUiState
    data class Error(val message: String) : NaturalnessCoachUiState
}

sealed interface TutorStreamUiState {
    data object Idle : TutorStreamUiState
    data object Loading : TutorStreamUiState
    data class Streaming(val text: String) : TutorStreamUiState
    data class Success(val text: String) : TutorStreamUiState
    data class Error(val message: String) : TutorStreamUiState
}

sealed interface DrillGenUiState {
    data object Idle : DrillGenUiState
    data object Loading : DrillGenUiState
    data class Success(val items: List<C1QuizItem>) : DrillGenUiState
    data class Error(val message: String) : DrillGenUiState
}

sealed interface AdaptiveProductionPreparationState {
    data object Idle : AdaptiveProductionPreparationState
    data class Loading(val taskId: String) : AdaptiveProductionPreparationState
    data class Ready(val taskId: String) : AdaptiveProductionPreparationState
    data class Error(val taskId: String, val message: String) : AdaptiveProductionPreparationState
}

sealed interface AdaptiveProductionEvalUiState {
    data object Idle : AdaptiveProductionEvalUiState
    data class Loading(val promptId: String) : AdaptiveProductionEvalUiState
    data class Success(
        val promptId: String,
        val assessment: com.example.domain.model.AdaptiveProductionAssessment
    ) : AdaptiveProductionEvalUiState
    data class Error(val promptId: String, val message: String) : AdaptiveProductionEvalUiState
}

sealed interface ArticleReaderUiState {
    data object Idle : ArticleReaderUiState
    data class Loading(val resource: GermanLearningResource) : ArticleReaderUiState
    data class Ready(
        val article: com.example.data.resource.NativeArticle,
        val resource: GermanLearningResource,
        val fromCache: Boolean = false,
        /** Sentence a saved word was collected from: the reader scrolls to it. */
        val highlightSentence: String? = null
    ) : ArticleReaderUiState
    data class Failed(val message: String, val resource: GermanLearningResource) : ArticleReaderUiState
}

sealed interface WordLookupUiState {
    data object Idle : WordLookupUiState
    data class Loading(val word: String, val sentence: String) : WordLookupUiState
    data class Ready(
        val word: String,
        val sentence: String,
        val meaning: com.example.domain.vocabulary.ContextualWordMeaning,
        val saved: Boolean = false
    ) : WordLookupUiState
    data class Failed(val word: String, val message: String) : WordLookupUiState
}

/** Sentence-level translation for the tap-vocab sheet ("Satz verstehen"). */
sealed interface SentenceTranslationUiState {
    data object Hidden : SentenceTranslationUiState
    data class Loading(val sentence: String) : SentenceTranslationUiState
    data class Ready(val sentence: String, val translation: String) : SentenceTranslationUiState
    data class Failed(val sentence: String, val messageDe: String) : SentenceTranslationUiState
}

sealed interface AuthenticAssessmentUiState {
    data object Idle : AuthenticAssessmentUiState
    data class Loading(val stageId: String) : AuthenticAssessmentUiState
    data class Success(
        val stageId: String,
        val assessment: com.example.domain.model.AdaptiveProductionAssessment
    ) : AuthenticAssessmentUiState
    data class Error(val stageId: String, val message: String) : AuthenticAssessmentUiState
}

data class ExploreUiState(
    val isLoading: Boolean = false,
    val report: ResourceDiscoveryReport? = null,
    val error: String? = null,
    val savedResources: List<GermanLearningResource> = emptyList(),
    /** URLs the learner explicitly marked as completed (never set by merely opening a link). */
    val completedUrls: Set<String> = emptySet()
)

sealed interface AiOrchestrationUiState {
    data object Idle : AiOrchestrationUiState
    data object Running : AiOrchestrationUiState
    data class Success(val report: AiMutationReport) : AiOrchestrationUiState
    data class Error(val message: String) : AiOrchestrationUiState
}

sealed interface SituationEvalUiState {
    data object Idle : SituationEvalUiState
    data object Loading : SituationEvalUiState
    data class Success(val feedback: SituationAiFeedback) : SituationEvalUiState
    data class Error(val message: String) : SituationEvalUiState
}

sealed interface SpontaneousEvalUiState {
    data object Idle : SpontaneousEvalUiState
    data object Loading : SpontaneousEvalUiState
    data class Success(val evaluation: SpontaneousCoachingEvaluation) : SpontaneousEvalUiState
    data class Error(val message: String) : SpontaneousEvalUiState
}
