package com.example.ui

import android.app.Application
import android.content.Context
import android.util.Log
import java.io.File
import java.io.IOException
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import dagger.hilt.android.lifecycle.HiltViewModel
import javax.inject.Inject
import com.example.ai.GeminiC1Service
import com.example.diagnostics.FunnelLog
import com.example.data.curriculum.C1CurriculumRepository
import com.example.data.local.AppDatabase
import com.example.data.local.AdaptiveLearningTaskEntity
import com.example.data.local.ControllerDecisionRecordEntity
import com.example.data.local.AdaptiveTaskPromptEntity
import com.example.data.local.GeneratedContentVersionEntity
import com.example.data.local.OfflineAssessmentQueueEntity
import com.example.data.local.SavedWordReviewItem
import com.example.data.local.SpeakingRecordingEntity
import com.example.data.local.WritingSubmissionEntity
import com.example.data.local.LearningObservationEntity
import com.example.data.resource.GermanLearningResource
import com.example.data.resource.GermanLearningResourceDiscovery
import com.example.data.resource.GermanResourceFormat
import com.example.data.resource.ResourceDiscoveryReport
import com.example.domain.engine.AdaptiveRemediationPlanner
import com.example.domain.engine.CommanderOverrideConfig
import com.example.domain.engine.DailyBeatType
import com.example.domain.engine.DiagnosticController
import com.example.domain.engine.CoachDebrief
import com.example.domain.engine.CoachDebriefCodec
import com.example.domain.engine.CoachFeedbackRequest
import com.example.domain.engine.LearningInsightEngine
import com.example.domain.engine.MasterControlState
import com.example.domain.engine.PlacementEngine
import com.example.domain.engine.ProgressionReportEngine
import com.example.domain.engine.ProgressionReportMapper
import com.example.domain.engine.SessionQueueEditor
import com.example.domain.engine.SessionResumePlanner
import com.example.domain.engine.ControllerDecisionEvent
import com.example.domain.model.AiMutationReport
import com.example.domain.model.C1Pillar
import com.example.domain.model.C1QuizItem
import com.example.domain.model.C1SkillDomain
import com.example.domain.model.AdaptiveProductionPrompt
import com.example.domain.model.GoetheSpeakingScenario
import com.example.domain.model.MediationScenarioItem
import com.example.domain.model.C1VocabCard
import com.example.domain.model.ContextTrack
import com.example.domain.model.LearnerProfileDefaults
import com.example.domain.model.ControllerStrategyMode
import com.example.domain.model.PersonalizedExercise
import com.example.domain.model.PostSessionAdaptationSummary
import com.example.domain.model.RepoCurriculumUnit
import com.example.domain.model.SituationAiFeedback
import com.example.domain.model.SpontaneousCoachingEvaluation
import com.example.domain.model.VisualLessonModule
import com.example.domain.model.VisualSlide
import com.example.domain.model.WritingDiagnosticResult
import com.example.domain.engine.WeeklyProgressReport
import com.example.domain.engine.DiscussionTopic
import com.example.domain.engine.DiscussionEngine
import com.example.domain.engine.SimulationTurn
import com.example.domain.engine.SimulationEngine
import com.example.ui.theme.AccentStyle
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.collect
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.edit
import com.example.data.settings.CommanderPrefs
import com.example.data.settings.ContentPrefs
import com.example.data.settings.DraftPrefs
import com.example.data.settings.OnboardingPrefs
import com.example.data.settings.SessionProgressPrefs
import com.example.data.settings.commanderDataStore
import com.example.data.settings.clearPodcastData
import com.example.data.settings.clearReaderData
import com.example.data.settings.contentDataStore
import com.example.data.settings.draftsDataStore
import com.example.data.settings.onboardingDataStore
import com.example.data.settings.sessionProgressDataStore
import com.example.data.settings.videoPlaybackDataStore
import kotlinx.coroutines.flow.filterNotNull
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.debounce
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.flowOn
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import kotlinx.coroutines.withTimeout
import kotlinx.coroutines.withTimeoutOrNull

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

@HiltViewModel
class MainViewModel internal constructor(
    application: Application,
    database: AppDatabase,
    private val initializeBackgroundTasks: Boolean
) : AndroidViewModel(application) {

    /** Production constructor used by Hilt; background startup jobs enabled. */
    @Inject
    constructor(application: Application, database: AppDatabase) :
        this(application, database, initializeBackgroundTasks = true)

    private val geminiService = GeminiC1Service(
        learnerProfileProvider = { currentLearnerProfile() },
        feedbackInstructionProvider = { practicePreferences().feedbackInstruction() }
    )
    val diagnosticController = DiagnosticController(
        context = application,
        geminiService = geminiService,
        learnerProfileProvider = { currentLearnerProfile() },
        database = database
    )
    val speakingRecordings: StateFlow<List<SpeakingRecordingEntity>> = diagnosticController.observeSpeakingRecordings()
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), emptyList())
    val writingSubmissions: StateFlow<List<WritingSubmissionEntity>> = diagnosticController.observeWritingSubmissions()
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), emptyList())
    val learningObservations: StateFlow<List<LearningObservationEntity>> = diagnosticController.observeLearningObservations()
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), emptyList())
    val weeklyProgressReport: StateFlow<WeeklyProgressReport?> = learningObservations
        .map { diagnosticController.weeklyProgressReport() }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), null)

    /** §23.4 evidence-of-progression: per-skill trend + "was hält dich auf?" narrative. */
    val progressionReport: StateFlow<ProgressionReportEngine.Report?> = combine(
        learningObservations,
        diagnosticController.observeErrorPatterns(),
    ) { observations, errorPatterns ->
        val inputs = ProgressionReportMapper.toEngineInputs(
            observations = observations,
            errorPatterns = errorPatterns,
            nowMs = System.currentTimeMillis(),
        )
        ProgressionReportEngine.build(inputs)
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), null)
    val generatedContentVersions: StateFlow<List<GeneratedContentVersionEntity>> =
        diagnosticController.observeGeneratedContentVersions()
            .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), emptyList())
    private val _recordingActionError = MutableStateFlow<String?>(null)
    val recordingActionError: StateFlow<String?> = _recordingActionError.asStateFlow()
    private val _generatedContentActionError = MutableStateFlow<String?>(null)
    val generatedContentActionError: StateFlow<String?> = _generatedContentActionError.asStateFlow()

    private val coreTelemetryBaseFlow = combine(
        diagnosticController.observeAllPillarMastery(),
        diagnosticController.observeErrorPatterns(),
        diagnosticController.observeSrsStates(),
        diagnosticController.observeRecentLogs(),
        diagnosticController.observeControllerConfig()
    ) { pillars, errors, srs, logs, config ->
        CoreTelemetryBundle(pillars, errors, srs, logs, config)
    }
    private val coreTelemetryFlow = combine(
        coreTelemetryBaseFlow,
        diagnosticController.observeDailyActivity()
    ) { core, dailyActivity ->
        core.copy(dailyActivity = dailyActivity)
    }

    private val curriculumMutationFlow = combine(
        diagnosticController.observeMistakeLedger(),
        diagnosticController.observePrunedContent(),
        diagnosticController.observeAiSlides(),
        diagnosticController.observeAiVocab(),
        diagnosticController.observeAiQuiz()
    ) { mistakes, pruned, aiSlides, aiVocab, aiQuiz ->
        CurriculumMutationBundle(mistakes, pruned, aiSlides, aiVocab, aiQuiz)
    }

    private val stintOffsetFlow = MutableStateFlow(0)

    /** History of debrief answers (accept/adjust/disagree) — persisted, drives plan changes. */
    private val _coachFeedbackRequests = MutableStateFlow<List<CoachFeedbackRequest>>(emptyList())
    val coachFeedbackRequests: StateFlow<List<CoachFeedbackRequest>> =
        _coachFeedbackRequests.asStateFlow()

    /** Last shown AI Coach Debrief, restored after process death so it is not lost. */
    private val _lastCoachDebrief = MutableStateFlow<CoachDebrief?>(null)
    val lastCoachDebrief: StateFlow<CoachDebrief?> = _lastCoachDebrief.asStateFlow()

    /**
     * The learner's latest answer to the debrief identified by [sessionId]
     * (CoachDebrief.sessionId, a stable per-session identity — not the session
     * title, which repeats across sessions). Restored with the persisted
     * requests. Returns null when no answer exists for that debrief — a saved
     * answer is never shown under the wrong debrief.
     */
    fun lastCoachResponseFor(sessionId: String?): CoachFeedbackRequest? {
        if (sessionId.isNullOrBlank()) return null
        return _coachFeedbackRequests.value
            .filter { it.sessionId == sessionId }
            .maxByOrNull { it.recordedAtMs }
    }

    /** LearningInsightEngine output for the Fortschritt screen (wired 25 Nov 2026). */
    val learningInsights: StateFlow<LearningInsightEngine.WeeklyReport> = combine(
        learningObservations,
        diagnosticController.observeMistakeLedger()
    ) { observations, mistakes ->
        LearningInsightEngine.build(observations, mistakes)
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), LearningInsightEngine.WeeklyReport(emptyList(), true))
    private val contentDataStore = application.contentDataStore
    private val commanderDataStore = application.commanderDataStore
    private val onboardingDataStore = application.onboardingDataStore
    private val sessionProgressDataStore = application.sessionProgressDataStore
    private val draftsDataStore = application.draftsDataStore
    // Compile-fix lane D (29 Nov 2026): videoPlaybackDataStore is a Context
    // extension (AppPreferenceStores.kt); the bare imported name does not
    // resolve in this ViewModel. Hold it like the sibling stores above.
    private val videoPlaybackDataStore = application.videoPlaybackDataStore
    private val _sessionProgress = MutableStateFlow(
        SessionResumePlanner.StoredProgress(epochDay = -1L, queueSignature = "", completedBeatIds = emptySet(), skippedBeatIds = emptySet())
    )
    private val _commanderConfig = MutableStateFlow(CommanderOverrideConfig())

    /** Latest persisted EVPM predictions, used to calibrate stint selection (feedback loop). */
    private val evpmPredictionState = MutableStateFlow<List<ControllerDecisionRecordEntity>>(emptyList())
    private val _storyArcStates = MutableStateFlow<List<com.example.domain.engine.StoryArcState>>(emptyList())
    val storyArcStates: StateFlow<List<com.example.domain.engine.StoryArcState>> = _storyArcStates

    // Pre-course placement (§1): pending until a measured placement sets the flag.
    private val _placementPending = MutableStateFlow<Boolean?>(null) // null = loading
    val placementPending: StateFlow<Boolean?> = _placementPending.asStateFlow()
    private val _placementItems = MutableStateFlow<List<PlacementEngine.PlacementItem>>(emptyList())
    val placementItems: StateFlow<List<PlacementEngine.PlacementItem>> = _placementItems.asStateFlow()
    private val _placementResult = MutableStateFlow<PlacementEngine.PlacementResult?>(null)
    val placementResult: StateFlow<PlacementEngine.PlacementResult?> = _placementResult.asStateFlow()

    /** Whether a measured placement has been completed (null while loading). */
    fun isPlacementPending(): StateFlow<Boolean?> = placementPending

    /** Submit the completed placement: score, persist starting mastery, set calibrated. */
    fun submitPlacement(answers: List<PlacementEngine.PlacementAnswer>) {
        viewModelScope.launch {
            val result = PlacementEngine.score(answers)
            diagnosticController.applyPlacementResult(result)
            _placementResult.value = result
            _placementPending.value = !result.calibrated
        }
    }

    init {
        viewModelScope.launch {
            _placementPending.value = diagnosticController.isPlacementPending()
            _placementItems.value = runCatching {
                com.example.data.curriculum.PlacementBankLoader.load(getApplication())
            }.getOrDefault(emptyList())
        }
        viewModelScope.launch {
            diagnosticController.observeEvpmPredictions().collect { evpmPredictionState.value = it }
        }
        viewModelScope.launch {
            _storyArcStates.value = diagnosticController.storyArcStates()
        }
        // Word-lookup TTS: app-scoped so any screen's word sheet can speak.
        attachWordTts(com.example.audio.DialogueTtsController(getApplication<Application>()))
    }

    // "Dein Stil": persisted accent choice, default Antique Gold. Swap only, no full themes. (29 Nov 2026: was "default lime" — AccentStyle.DEFAULT carries a null accent, so the default renders primaryAccent Antique Gold #D2A452. Comment only.)
    private val _accentStyle = MutableStateFlow(AccentStyle.fromId(null))
    val accentStyle: StateFlow<AccentStyle> = _accentStyle.asStateFlow()

    // "Dein Stil" can also drive the launcher icon (activity-alias). Off by default = Standard icon.
    private val _themeIconEnabled = MutableStateFlow(false)
    val themeIconEnabled: StateFlow<Boolean> = _themeIconEnabled.asStateFlow()

    // Appearance (§47.13): dark-only identity. The stored preference is hydrated so a
    // legacy "light" value migrates, but nothing in the UI reads it anymore.
    private val _themeMode = MutableStateFlow(com.example.ui.theme.ThemeMode.SYSTEM)
    val themeMode: StateFlow<com.example.ui.theme.ThemeMode> = _themeMode.asStateFlow()

    private fun startPreferenceHydration() {
        // Hydrate all persisted preferences from DataStore, then keep every cache in
        // step with subsequent writes (writes also re-emit here — idempotent).
        // Invoked after all StateFlow fields are declared: the collectors below can
        // emit on a Dispatchers.Default thread while the constructor is still running,
        // so running them from an earlier init block raced field initialization
        // (NullPointerException on _contentInterests under fast CI DataStores).
        var lastAppliedAccent: AccentStyle? = null
        var lastAppliedIcon: Boolean? = null
        // Bug-scan fix E-P1-4 (29 Nov 2026): the startup reminder reconcile
        // used to read _remindersEnabled before this collector ever ran.
        var reminderScheduleReconciled = false
        viewModelScope.launch {
            contentDataStore.data.collect { prefs ->
                val accent = AccentStyle.fromId(prefs[ContentPrefs.ACCENT_STYLE])
                val iconEnabled = prefs[ContentPrefs.THEME_ICON_ENABLED] ?: false
                _accentStyle.value = accent
                _themeIconEnabled.value = iconEnabled
                _contentInterests.value = prefs[ContentPrefs.INTEREST_TOPICS].orEmpty().toSet()
                _learnerProfile.value = LearnerProfileDefaults.normalize(
                    prefs[ContentPrefs.LEARNER_PROFILE] ?: LearnerProfileDefaults.NEUTRAL
                )
                _feedbackIntensity.value = prefs[ContentPrefs.FEEDBACK_INTENSITY] ?: "Ausgewogen"
                _speakingIntensity.value = prefs[ContentPrefs.SPEAKING_INTENSITY] ?: "Ausgewogen"
                _reviewFrequencyDays.value = prefs[ContentPrefs.REVIEW_FREQUENCY_DAYS] ?: 1
                _preferredFormats.value =
                    prefs[ContentPrefs.PREFERRED_FORMATS] ?: setOf("Story", "Infografik", "Medien")
                _themeMode.value = com.example.ui.theme.ThemeMode.fromId(prefs[ContentPrefs.THEME_MODE])
                _saveRecordingsLocally.value = prefs[ContentPrefs.SAVE_RECORDINGS_LOCALLY] ?: true
                _voiceRecordingConsent.value = prefs[ContentPrefs.VOICE_RECORDING_CONSENT] ?: false
                _remindersEnabled.value = prefs[ContentPrefs.REMINDERS_ENABLED] ?: true
                _reminderHour.value = prefs[ContentPrefs.REMINDER_HOUR] ?: 19
                _quietHoursStart.value = prefs[ContentPrefs.QUIET_HOURS_START] ?: 22
                _quietHoursEnd.value = prefs[ContentPrefs.QUIET_HOURS_END] ?: 7
                val saved = prefs[ContentPrefs.SAVED_RESOURCES]
                _exploreState.update { state ->
                    state.copy(
                        savedResources = parseSavedResources(saved),
                        completedUrls = prefs[ContentPrefs.COMPLETED_RESOURCE_URLS].orEmpty()
                    )
                }
                _coachFeedbackRequests.value = CoachFeedbackRequest
                    .decodeAll(prefs[ContentPrefs.COACH_FEEDBACK_REQUESTS])
                if (_lastCoachDebrief.value == null) {
                    _lastCoachDebrief.value = CoachDebriefCodec.decode(prefs[ContentPrefs.LAST_COACH_DEBRIEF])
                }
                // Reconcile the launcher alias whenever the persisted choice differs from
                // what the system last confirmed (also repairs a half-applied switch
                // after a crash, and covers data restored from backup).
                if (accent != lastAppliedAccent || iconEnabled != lastAppliedIcon) {
                    com.example.ui.theme.ThemeAppIcon.apply(getApplication(), accent, iconEnabled)
                    lastAppliedAccent = accent
                    lastAppliedIcon = iconEnabled
                }
                // Bug-scan fix E-P1-4 (29 Nov 2026): reconcile the reminder
                // schedule once, here, after the first persisted value lands
                // — so a user who disabled reminders no longer gets them
                // scheduled on every cold start from the default (true).
                if (!reminderScheduleReconciled) {
                    reminderScheduleReconciled = true
                    updateReminderSchedule()
                }
            }
        }
        viewModelScope.launch {
            commanderDataStore.data.collect { prefs -> _commanderConfig.value = commanderConfigFrom(prefs) }
        }
        viewModelScope.launch {
            onboardingDataStore.data.collect { prefs ->
                _onboardingCompleted.value = prefs[OnboardingPrefs.ONBOARDING_COMPLETED] ?: false
            }
        }
        viewModelScope.launch {
            sessionProgressDataStore.data.collect { prefs ->
                _sessionProgress.value = SessionResumePlanner.StoredProgress(
                    epochDay = prefs[SessionProgressPrefs.EPOCH_DAY] ?: -1L,
                    queueSignature = prefs[SessionProgressPrefs.QUEUE_SIGNATURE] ?: "",
                    completedBeatIds = prefs[SessionProgressPrefs.COMPLETED_BEAT_IDS].orEmpty().toSet(),
                    skippedBeatIds = prefs[SessionProgressPrefs.SKIPPED_BEAT_IDS].orEmpty().toSet()
                )
            }
        }
    }

    fun selectAccentStyle(style: AccentStyle) {
        _accentStyle.value = style
        viewModelScope.launch { contentDataStore.edit { it[ContentPrefs.ACCENT_STYLE] = style.id } }
        if (_themeIconEnabled.value) {
            _themeIconError.value = !com.example.ui.theme.ThemeAppIcon.apply(getApplication(), style, true)
        }
    }

    private val _themeIconError = MutableStateFlow(false)
    val themeIconError: StateFlow<Boolean> = _themeIconError.asStateFlow()

    fun setThemeIconEnabled(enabled: Boolean) {
        val ok = com.example.ui.theme.ThemeAppIcon.apply(getApplication(), _accentStyle.value, enabled)
        _themeIconError.value = !ok
        // Only claim the switch when the system confirmed it; otherwise fall back to the Standard icon state.
        val effective = enabled && ok
        _themeIconEnabled.value = effective
        viewModelScope.launch { contentDataStore.edit { it[ContentPrefs.THEME_ICON_ENABLED] = effective } }
        if (!ok) com.example.ui.theme.ThemeAppIcon.apply(getApplication(), _accentStyle.value, false)
    }
    private val _onboardingCompleted = MutableStateFlow(false)
    val onboardingCompleted: StateFlow<Boolean> = _onboardingCompleted.asStateFlow()

    private val sessionDurationOverride = MutableStateFlow<Int?>(null)
    // One-session edit, held in memory as types, not persisted exercise or prompt snapshots.
    private val sessionQueueOrder = MutableStateFlow<List<DailyBeatType>?>(null)
    private val _contentInterests = MutableStateFlow(emptySet<String>())
    val contentInterests: StateFlow<Set<String>> = _contentInterests.asStateFlow()
    private val _learnerProfile = MutableStateFlow(LearnerProfileDefaults.NEUTRAL)
    val learnerProfile: StateFlow<String> = _learnerProfile.asStateFlow()
    private val _learnerDataDeletionError = MutableStateFlow<String?>(null)
    val learnerDataDeletionError: StateFlow<String?> = _learnerDataDeletionError.asStateFlow()

    val audioSpeedBias: StateFlow<Float> = _commanderConfig.map { it.audioSpeedBias }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), 1.0f)

    private val _feedbackIntensity = MutableStateFlow("Ausgewogen")
    val feedbackIntensity: StateFlow<String> = _feedbackIntensity.asStateFlow()

    private fun practicePreferences() = com.example.domain.engine.LearnerPracticePreferences(
        feedbackIntensity = _feedbackIntensity.value,
        speakingIntensity = _speakingIntensity.value,
        reviewFrequencyDays = _reviewFrequencyDays.value,
        preferredFormats = _preferredFormats.value
    )

    private val practicePreferencesRevision = MutableStateFlow(0)

    fun setFeedbackIntensity(intensity: String) {
        _feedbackIntensity.value = intensity
        viewModelScope.launch { contentDataStore.edit { it[ContentPrefs.FEEDBACK_INTENSITY] = intensity } }
    }

    private val _speakingIntensity = MutableStateFlow("Ausgewogen")
    val speakingIntensity: StateFlow<String> = _speakingIntensity.asStateFlow()

    fun setSpeakingIntensity(intensity: String) {
        _speakingIntensity.value = intensity
        viewModelScope.launch { contentDataStore.edit { it[ContentPrefs.SPEAKING_INTENSITY] = intensity } }
        practicePreferencesRevision.value++
    }

    private val _reviewFrequencyDays = MutableStateFlow(1)
    val reviewFrequencyDays: StateFlow<Int> = _reviewFrequencyDays.asStateFlow()

    fun setReviewFrequencyDays(days: Int) {
        _reviewFrequencyDays.value = days
        viewModelScope.launch { contentDataStore.edit { it[ContentPrefs.REVIEW_FREQUENCY_DAYS] = days } }
        practicePreferencesRevision.value++
    }

    private val _preferredFormats = MutableStateFlow(setOf("Story", "Infografik", "Medien"))
    val preferredFormats: StateFlow<Set<String>> = _preferredFormats.asStateFlow()

    fun togglePreferredFormat(format: String) {
        val current = _preferredFormats.value
        val updated = if (format in current) {
            if (current.size > 1) current - format else current
        } else {
            current + format
        }
        _preferredFormats.value = updated
        viewModelScope.launch { contentDataStore.edit { it[ContentPrefs.PREFERRED_FORMATS] = updated } }
        practicePreferencesRevision.value++
    }

    private val _saveRecordingsLocally = MutableStateFlow(true)
    val saveRecordingsLocally: StateFlow<Boolean> = _saveRecordingsLocally.asStateFlow()

    fun setSaveRecordingsLocally(enabled: Boolean) {
        _saveRecordingsLocally.value = enabled
        viewModelScope.launch { contentDataStore.edit { it[ContentPrefs.SAVE_RECORDINGS_LOCALLY] = enabled } }
    }

    // §38 privacy: explicit, revocable consent for voice recording (separate from
    // the OS microphone permission, which is a system-level gate).
    private val _voiceRecordingConsent = MutableStateFlow(false)
    val voiceRecordingConsent: StateFlow<Boolean> = _voiceRecordingConsent.asStateFlow()

    fun setVoiceRecordingConsent(granted: Boolean) {
        _voiceRecordingConsent.value = granted
        viewModelScope.launch { contentDataStore.edit { it[ContentPrefs.VOICE_RECORDING_CONSENT] = granted } }
    }

    private val _remindersEnabled = MutableStateFlow(true)
    val remindersEnabled: StateFlow<Boolean> = _remindersEnabled.asStateFlow()

    private val _reminderHour = MutableStateFlow(19)
    val reminderHour: StateFlow<Int> = _reminderHour.asStateFlow()

    private val _quietHoursStart = MutableStateFlow(22)
    val quietHoursStart: StateFlow<Int> = _quietHoursStart.asStateFlow()

    private val _quietHoursEnd = MutableStateFlow(7)
    val quietHoursEnd: StateFlow<Int> = _quietHoursEnd.asStateFlow()

    fun setRemindersEnabled(enabled: Boolean) {
        _remindersEnabled.value = enabled
        viewModelScope.launch { contentDataStore.edit { it[ContentPrefs.REMINDERS_ENABLED] = enabled } }
        updateReminderSchedule()
    }

    fun setReminderHour(hour: Int) {
        _reminderHour.value = hour
        viewModelScope.launch { contentDataStore.edit { it[ContentPrefs.REMINDER_HOUR] = hour } }
        updateReminderSchedule()
    }

    private val _premiumUnlocked = kotlinx.coroutines.flow.MutableStateFlow(false)

    /** Play-Billing entitlement; pushed by PremiumBillingManager on purchase/restore. */
    fun setPremiumUnlocked(unlocked: Boolean) {
        _premiumUnlocked.value = unlocked
    }

    val premiumUnlocked: kotlinx.coroutines.flow.StateFlow<Boolean> = _premiumUnlocked

    fun setQuietHours(start: Int, end: Int) {
        _quietHoursStart.value = start
        _quietHoursEnd.value = end
        viewModelScope.launch {
            contentDataStore.edit {
                it[ContentPrefs.QUIET_HOURS_START] = start
                it[ContentPrefs.QUIET_HOURS_END] = end
            }
        }
        updateReminderSchedule()
    }

    private fun updateReminderSchedule() {
        if (!initializeBackgroundTasks) return
        val config = com.example.notification.NotificationPreferences(
            remindersEnabled = _remindersEnabled.value,
            reminderHour = _reminderHour.value,
            quietHoursStartHour = _quietHoursStart.value,
            quietHoursEndHour = _quietHoursEnd.value
        )
        try {
            com.example.notification.LearningReminderScheduler.scheduleOrUpdate(getApplication(), config)
            com.example.work.WhisperPrefetchWorker.enqueue(getApplication())
        } catch (_: Exception) {
            // WorkManager may be uninitialized in some test harnesses
        }
    }
    val offlineAssessmentQueue: StateFlow<List<OfflineAssessmentQueueEntity>> =
        diagnosticController.observeOfflineAssessmentQueue()
            .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), emptyList())
    private val _offlineAssessmentQueueError = MutableStateFlow<String?>(null)
    val offlineAssessmentQueueError: StateFlow<String?> = _offlineAssessmentQueueError.asStateFlow()
    private val _offlineAssessmentRetrying = MutableStateFlow(false)
    val offlineAssessmentRetrying: StateFlow<Boolean> = _offlineAssessmentRetrying.asStateFlow()

    private val baseControlStateSources = combine(
        coreTelemetryFlow,
        curriculumMutationFlow,
        diagnosticController.observeRepoUnitProgress()
    ) { core, mut, unitProgress ->
        Triple(core, mut, unitProgress)
    }

    private val controlStateSources = combine(
        baseControlStateSources,
        stintOffsetFlow,
        _commanderConfig,
        diagnosticController.observeLearningObservations(),
        combine(
            diagnosticController.observeAdaptiveLearningTasks(),
            diagnosticController.observeAdaptiveTaskPrompts(),
            combine(
                diagnosticController.authenticLessons,
                diagnosticController.authenticLessonStages
            ) { lessons, stages -> lessons to stages },
            flow {
                while (true) {
                    emit(Unit)
                    delay(60_000L)
                }
            },
            diagnosticController.observeSavedWords()
        ) { tasks, prompts, authentic, _, saved ->
            AdaptiveSources(tasks, prompts, authentic.first, authentic.second, saved.map { it.word })
        }
    ) { base, offset, cmdConfig, observations, adaptiveData ->
        ControlStateSources(
            base.first,
            base.second,
            base.third,
            offset,
            cmdConfig,
            observations,
            adaptiveData.tasks,
            adaptiveData.prompts,
            adaptiveData.authenticLessons,
            adaptiveData.authenticStages,
            adaptiveData.savedWords,
            evpmPredictions = evpmPredictionState.value,
            coachFeedbackRequests = _coachFeedbackRequests.value
        )
    }

    // Room re-emits on any table write and several tables change together after one answer.
    // Collapse those bursts so buildMasterControlState,
    // a heavy function, runs once per burst instead of once per table.
    @OptIn(kotlinx.coroutines.FlowPreview::class)
    private val debouncedControlStateSources = controlStateSources
        .debounce(120L)

    val controlState: StateFlow<MasterControlState?> = combine(
        debouncedControlStateSources,
        sessionDurationOverride,
        sessionQueueOrder,
        practicePreferencesRevision,
        _contentInterests
    ) { sources, durationOverride, manualOrder, _, interests ->
        val core = sources.core
        val mut = sources.mutations
        if (core.pillars.isEmpty()) null
        else diagnosticController.buildMasterControlState(
            pillars = core.pillars,
            errorPatterns = core.errors,
            srsStates = core.srs,
            recentLogs = core.logs,
            configEntity = core.config?.let { config ->
                durationOverride?.let { config.copy(dailyGoalMinutes = it) } ?: config
            },
            mistakes = mut.mistakes,
            prunedItems = mut.pruned,
            aiSlides = mut.aiSlides,
            aiVocab = mut.aiVocab,
            aiQuiz = mut.aiQuiz,
            unitProgress = sources.unitProgress,
            stintOffset = sources.stintOffset,
            commanderOverride = sources.commanderConfig,
            learningObservations = sources.learningObservations,
            adaptiveTasks = sources.adaptiveTasks,
            adaptiveTaskPrompts = sources.adaptiveTaskPrompts,
            dailyActivity = core.dailyActivity,
            authenticLessons = sources.authenticLessons,
            authenticLessonStages = sources.authenticLessonStages,
            savedWords = sources.savedWords,
            practicePreferences = practicePreferences(),
            evpmPredictions = sources.evpmPredictions,
            declaredInterestTopics = interests,
            coachFeedbackRequests = sources.coachFeedbackRequests
        ).let { state ->
            val withSavedGlow = state.copy(
                savedVocabularyWords = sources.savedWords.map { it.word }.filter { it.isNotBlank() }.distinct()
            )
            if (manualOrder == null) withSavedGlow.copy(
                dailySessionQueue = practicePreferences().orderOptionalPractice(withSavedGlow.dailySessionQueue)
            ) else {
                val queue = SessionQueueEditor.resolve(manualOrder, withSavedGlow.availableSessionBeats, withSavedGlow.dailySessionQueue)
                withSavedGlow.copy(
                    dailySessionQueue = queue,
                    manualSessionQueueActive = true,
                    precisionTelemetry = state.precisionTelemetry.copy(
                        reorderedSectorsReason = "Manuelle Auswahl; nur aktuell verfügbare Schritte.",
                        activeContentModificationsCount = queue.count { it.adaptation != null }
                    ),
                    decisionFeed = listOf(
                        ControllerDecisionEvent(
                            titleDe = "Session manuell bearbeitet",
                            detailDe = "Reihenfolge und Auswahl gelten für die nächste Session; verfügbare Inhalte bleiben dynamisch.",
                            metricBadge = "${queue.size} Schritte",
                            isOverride = true
                        )
                    ) + withSavedGlow.decisionFeed.drop(1)
                )
            }
        }
    }.flowOn(Dispatchers.Default)
        .stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5_000),
        initialValue = null
    )

    private val _arenaState = MutableStateFlow(ArenaUiState())
    val arenaState: StateFlow<ArenaUiState> = _arenaState.asStateFlow()

    private val _writingState = MutableStateFlow<WritingEvalUiState>(WritingEvalUiState.Idle)
    val writingState: StateFlow<WritingEvalUiState> = _writingState.asStateFlow()
    /** Tracks the current writing-revision round so a new prompt never inherits a stale result. */
    private var currentWritingPromptId: String? = null

    /** Last submitted writing draft and its topic, kept so a failed AI
     *  evaluation can be retried without the learner retyping the text. */
    private var lastWritingDraft: Pair<String, String>? = null
    /** The WritingRevisionRound produced by submitWritingDraft, used by submitWritingRevision. */
    private var currentWritingRevisionRound: com.example.domain.engine.WritingRevisionRound? = null

    private val _naturalnessCoachState = MutableStateFlow<NaturalnessCoachUiState>(NaturalnessCoachUiState.Idle)
    val naturalnessCoachState: StateFlow<NaturalnessCoachUiState> = _naturalnessCoachState.asStateFlow()

    // §19/20: AI-generated discussion/simulation content (null = curated fallback).
    private val _aiDiscussionTopic = MutableStateFlow<DiscussionTopic?>(null)
    val aiDiscussionTopic: StateFlow<DiscussionTopic?> = _aiDiscussionTopic.asStateFlow()
    private val _aiSimulationTurn = MutableStateFlow<SimulationTurn?>(null)
    val aiSimulationTurn: StateFlow<SimulationTurn?> = _aiSimulationTurn.asStateFlow()

    val dailyActivity: StateFlow<List<com.example.data.local.DailyActivityEntity>> =
        diagnosticController.observeDailyActivity()
            .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), emptyList())

    private val personalVocabularyRepository =
        com.example.domain.vocabulary.PersonalVocabularyRepository(
            database,
            cohortKey = com.example.domain.engine.VocabularySrsRollout.cohortKey(application)
        )

    private val _wordLookupState = MutableStateFlow<WordLookupUiState>(WordLookupUiState.Idle)
    val wordLookupState: StateFlow<WordLookupUiState> = _wordLookupState.asStateFlow()

    /** Personal saved-word senses (separate from C1 grammar pillar cards; saving creates no mastery). */
    val savedWords: StateFlow<List<SavedWordReviewItem>> =
        personalVocabularyRepository.words
            .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), emptyList())

    fun reviewSavedWord(id: String, quality: Int) {
        viewModelScope.launch {
            try {
                personalVocabularyRepository.review(id, quality.coerceIn(1, 4))
            } catch (error: CancellationException) {
                throw error
            } catch (_: Exception) {
                // Self-rated practice only; a failed rating never blocks reading.
            }
        }
    }

    fun removeSavedWord(id: String) {
        viewModelScope.launch {
            try {
                personalVocabularyRepository.remove(id)
            } catch (error: CancellationException) {
                throw error
            } catch (_: Exception) {
                // List state stays authoritative via the words flow.
            }
        }
    }

    private val _articleReaderState = MutableStateFlow<ArticleReaderUiState>(ArticleReaderUiState.Idle)
    val articleReaderState: StateFlow<ArticleReaderUiState> = _articleReaderState.asStateFlow()
    // Ignore late results when the learner opens a different article or dismisses the reader.
    private var articleRequestId = 0

    fun openNativeArticle(resource: GermanLearningResource, highlightSentence: String? = null) {
        val requestId = ++articleRequestId
        _articleReaderState.value = ArticleReaderUiState.Loading(resource)
        viewModelScope.launch {
            val result = try {
                val dao = com.example.data.local.AppDatabase.getInstance(getApplication()).cachedArticleDao()
                com.example.data.resource.NativeArticleRepository.loadWithCache(resource, dao)
            } catch (error: CancellationException) {
                throw error
            } catch (error: Exception) {
                Result.failure(error)
            }
            if (requestId != articleRequestId) return@launch
            _articleReaderState.value = result.fold(
                onSuccess = { (article, fromCache) ->
                    // Only a successfully loaded publisher article is ingested.
                    // The ContentAssetStore reads the cached body; metadata-only
                    // feed entries never get a fabricated word count or context.
                    viewModelScope.launch(Dispatchers.IO) {
                        runCatching { diagnosticController.recordArticleResourceOpened(resource) }
                    }
                    ArticleReaderUiState.Ready(article, resource, fromCache, highlightSentence)
                },
                onFailure = {
                    ArticleReaderUiState.Failed(
                        it.localizedMessage ?: "Der Artikeltext konnte nicht geladen werden.",
                        resource
                    )
                }
            )
        }
    }

    fun dismissArticleReader() {
        articleRequestId++
        _articleReaderState.value = ArticleReaderUiState.Idle
    }

    /** Opens the catalog resource behind a lesson prompt (e.g. today's authentic article). */
    fun openLessonArticle(resourceId: String) {
        val resource = GermanLearningResourceDiscovery.curatedForExplore(getApplication())
            .firstOrNull { it.id == resourceId }
            ?: com.example.data.resource.LiveResourcePool.find(resourceId)
            // Unit-anchored authentic reading (1 Dec 2026 directive): the unit's
            // verified source resolves through the same native-reader pipeline.
            ?: resourceId.removePrefix("unit_anchor_").takeIf { resourceId.startsWith("unit_anchor_") }
                ?.let { unitId ->
                    C1CurriculumRepository.getInstance(getApplication()).getAuthenticAnchor(unitId)
                        ?.takeIf { it.availability != com.example.domain.model.AuthenticAnchorAvailability.UNRESOLVED }
                        ?.let(com.example.data.curriculum.AuthenticReadingLoader::toLearningResource)
                }
            ?: return
        openNativeArticle(resource)
    }

    private var wordLookupRequestId = 0

    fun lookupTappedWord(word: String, sentence: String, sourceTitle: String = "", sourceUrl: String? = null) {
        if (word.isBlank() || sentence.isBlank()) return
        val requestId = ++wordLookupRequestId
        sentenceTranslationRequestId++
        _sentenceTranslationState.value = SentenceTranslationUiState.Hidden
        _wordLookupState.value = WordLookupUiState.Loading(word, sentence)
        viewModelScope.launch {
            val result = try {
                personalVocabularyRepository.lookup(word, sentence, sourceTitle, sourceUrl)
            } catch (error: CancellationException) {
                throw error
            } catch (error: Exception) {
                Result.failure(error)
            }
            if (requestId != wordLookupRequestId) return@launch
            _wordLookupState.value = result.fold(
                onSuccess = { WordLookupUiState.Ready(word, sentence, it) },
                onFailure = {
                    WordLookupUiState.Failed(
                        word,
                        it.localizedMessage ?: "Für dieses Wort fehlt Kontext. Tippe ein Wort in einem vollständigen Satz an."
                    )
                }
            )
        }
    }

    fun saveTappedWord() {
        val current = _wordLookupState.value as? WordLookupUiState.Ready ?: return
        if (current.saved) return
        val requestId = wordLookupRequestId
        viewModelScope.launch {
            try {
                personalVocabularyRepository.save(current.meaning)
                if (requestId == wordLookupRequestId) {
                    val latest = _wordLookupState.value as? WordLookupUiState.Ready
                    if (latest?.word == current.word && latest.sentence == current.sentence) {
                        _wordLookupState.value = latest.copy(saved = true)
                    }
                }
            } catch (error: CancellationException) {
                throw error
            } catch (error: Exception) {
                if (requestId == wordLookupRequestId) {
                    val latest = _wordLookupState.value as? WordLookupUiState.Ready
                    if (latest?.word == current.word && latest.sentence == current.sentence) {
                        _wordLookupState.value = WordLookupUiState.Failed(
                            current.word,
                            error.localizedMessage ?: "Speichern fehlgeschlagen. Bitte erneut versuchen."
                        )
                    }
                }
            }
        }
    }

    fun dismissWordLookup() {
        wordLookupRequestId++
        sentenceTranslationRequestId++
        _wordLookupState.value = WordLookupUiState.Idle
        _sentenceTranslationState.value = SentenceTranslationUiState.Hidden
    }

    private val sentenceTranslator = com.example.domain.vocabulary.SentenceTranslator()

    /** App-scoped German TTS for word lookups; the app context is injected in init. */
    private var _wordTtsController: com.example.audio.DialogueTtsController? = null
    fun attachWordTts(controller: com.example.audio.DialogueTtsController) { _wordTtsController = controller }

    /** Speak a tapped word aloud in German (same synthetic-voice family as the dialogues). */
    fun speakGermanWord(word: String) {
        _wordTtsController?.speak(word)
    }

    /** Sentence under the active word sheet, cached per sentence (deterministic translation). */
    private var lastTranslatedSentence: String? = null
    private var sentenceTranslationRequestId = 0

    private val _sentenceTranslationState =
        MutableStateFlow<SentenceTranslationUiState>(SentenceTranslationUiState.Hidden)
    val sentenceTranslationState: StateFlow<SentenceTranslationUiState> = _sentenceTranslationState.asStateFlow()

    fun translateActiveSentence() {
        val sentence = when (val s = _wordLookupState.value) {
            is WordLookupUiState.Ready -> s.sentence
            is WordLookupUiState.Loading -> s.sentence
            else -> return
        }
        translateSentence(sentence)
    }

    fun translateSentence(sentence: String) {
        if (sentence.isBlank()) return
        if (sentence == lastTranslatedSentence) {
            val current = _sentenceTranslationState.value
            if (current is SentenceTranslationUiState.Ready && current.sentence == sentence) return
        }
        val requestId = ++sentenceTranslationRequestId
        _sentenceTranslationState.value = SentenceTranslationUiState.Loading(sentence)
        viewModelScope.launch {
            val result = try {
                sentenceTranslator.translate(sentence)
            } catch (error: CancellationException) {
                throw error
            } catch (error: Exception) {
                Result.failure(error)
            }
            if (requestId != sentenceTranslationRequestId) return@launch
            lastTranslatedSentence = sentence
            _sentenceTranslationState.value = result.fold(
                onSuccess = { SentenceTranslationUiState.Ready(sentence, it) },
                onFailure = {
                    SentenceTranslationUiState.Failed(
                        sentence,
                        it.localizedMessage ?: "Die Übersetzung ist fehlgeschlagen. Bitte erneut versuchen."
                    )
                }
            )
        }
    }

    private val _authenticAssessmentState = MutableStateFlow<AuthenticAssessmentUiState>(AuthenticAssessmentUiState.Idle)
    val authenticAssessmentState: StateFlow<AuthenticAssessmentUiState> = _authenticAssessmentState.asStateFlow()
    // Only the latest stage submission owns the visible assessment state.
    private var authenticAssessmentRequestId = 0

    fun beginAuthenticLessonStage(lessonId: String, stageId: String) {
        viewModelScope.launch {
            try {
                diagnosticController.beginAuthenticLessonStage(lessonId, stageId)
            } catch (error: CancellationException) {
                throw error
            } catch (_: Exception) {
                // Stage begin is best-effort; assessment still records evidence.
            }
        }
    }

    fun submitAuthenticLessonStage(lessonId: String, stageId: String, response: String) {
        if (response.isBlank()) {
            _authenticAssessmentState.value = AuthenticAssessmentUiState.Error(stageId, "Bitte gib zuerst eine Antwort ein.")
            return
        }
        val requestId = ++authenticAssessmentRequestId
        viewModelScope.launch {
            _authenticAssessmentState.value = AuthenticAssessmentUiState.Loading(stageId)
            val result = try {
                diagnosticController.assessAuthenticLessonStage(lessonId, stageId, response)
            } catch (error: CancellationException) {
                throw error
            } catch (error: Exception) {
                Result.failure(error)
            }
            if (requestId != authenticAssessmentRequestId) return@launch
            _authenticAssessmentState.value = result.fold(
                onSuccess = { AuthenticAssessmentUiState.Success(stageId, it) },
                onFailure = {
                    AuthenticAssessmentUiState.Error(
                        stageId,
                        it.localizedMessage ?: "Bewertung fehlgeschlagen. Bitte erneut versuchen."
                    )
                }
            )
        }
    }

    fun resetAuthenticAssessment() {
        authenticAssessmentRequestId++
        _authenticAssessmentState.value = AuthenticAssessmentUiState.Idle
    }

    private val _tutorState = MutableStateFlow<TutorStreamUiState>(TutorStreamUiState.Idle)
    val tutorState: StateFlow<TutorStreamUiState> = _tutorState.asStateFlow()

    private val _drillGenState = MutableStateFlow<DrillGenUiState>(DrillGenUiState.Idle)
    val drillGenState: StateFlow<DrillGenUiState> = _drillGenState.asStateFlow()

    private val _adaptiveProductionPreparation =
        MutableStateFlow<AdaptiveProductionPreparationState>(AdaptiveProductionPreparationState.Idle)
    val adaptiveProductionPreparation: StateFlow<AdaptiveProductionPreparationState> =
        _adaptiveProductionPreparation.asStateFlow()
    private val _adaptiveProductionEval = MutableStateFlow<AdaptiveProductionEvalUiState>(
        AdaptiveProductionEvalUiState.Idle
    )
    val adaptiveProductionEval: StateFlow<AdaptiveProductionEvalUiState> =
        _adaptiveProductionEval.asStateFlow()

    private val _exploreState = MutableStateFlow(
        ExploreUiState(
            report = ResourceDiscoveryReport(
                resources = GermanLearningResourceDiscovery.curatedForExplore(application),
                feedFailures = emptyList()
            ),
            savedResources = emptyList()
        )
    )
    val exploreState: StateFlow<ExploreUiState> = _exploreState.asStateFlow()

    private val _aiOrchestrationState = MutableStateFlow<AiOrchestrationUiState>(AiOrchestrationUiState.Idle)
    val aiOrchestrationState: StateFlow<AiOrchestrationUiState> = _aiOrchestrationState.asStateFlow()

    private val _situationEvalState = MutableStateFlow<SituationEvalUiState>(SituationEvalUiState.Idle)
    val situationEvalState: StateFlow<SituationEvalUiState> = _situationEvalState.asStateFlow()

    private val _spontaneousEvalState = MutableStateFlow<SpontaneousEvalUiState>(SpontaneousEvalUiState.Idle)
    val spontaneousEvalState: StateFlow<SpontaneousEvalUiState> = _spontaneousEvalState.asStateFlow()
    // Request ownership prevents late responses from replacing the active exercise result.
    private var situationEvalRequestId = 0
    private var spontaneousEvalRequestId = 0
    private var adaptiveProductionEvalRequestId = 0
    private var writingEvalRequestId = 0
    private var writingFeedbackRequestId = 0
    private var examWritingRequestId = 0
    private var naturalnessCoachRequestId = 0
    private var naturalnessSaveRequestId = 0
    private var discussionTopicRequestId = 0
    private var simulationTurnRequestId = 0
    private var drillGenerationRequestId = 0
    private var arenaSessionRequestId = 0
    private var arenaAnswerRequestId = 0
    private var arenaAdvanceRequestId = 0

    private val _lastPruneCount = MutableStateFlow<Int?>(null)
    val lastPruneCount: StateFlow<Int?> = _lastPruneCount.asStateFlow()

    private val _postSessionAdaptation = MutableStateFlow<PostSessionAdaptationSummary?>(null)
    val postSessionAdaptation: StateFlow<PostSessionAdaptationSummary?> = _postSessionAdaptation.asStateFlow()


    private var activeAiDrills: List<C1QuizItem> = emptyList()
    private var lastAutoAiMutationMs: Long = 0L
    private var preparedAdaptiveTaskKey: String? = null
    private var creatingAdaptivePlanKey: String? = null

    init {
        startPreferenceHydration()
        if (initializeBackgroundTasks) {
            launchStartupJobs()
        }
        // Reminder schedule reconcile moved into the hydration collector
        // (E-P1-4, 29 Nov 2026): reading _remindersEnabled here ran before
        // hydration and always saw the default (true).
    }

    private fun launchStartupJobs() {
        // Warm the live publisher pool BEFORE choosing today's source. These
        // jobs are deliberately sequenced: otherwise the audio lesson could
        // claim the unique day row before a ready article is considered.
        viewModelScope.launch(Dispatchers.IO) {
            runCatching {
                GermanLearningResourceDiscovery.discoverForExplore(getApplication(), null, emptySet(), false)
                    .onSuccess { com.example.data.resource.LiveResourcePool.update(it.resources) }
            }
            val state = withTimeoutOrNull(30_000L) { controlState.filterNotNull().first() }
                ?: return@launch
            try {
                val interests = _contentInterests.value
                val epochDay = java.time.LocalDate.now(java.time.ZoneId.systemDefault()).toEpochDay()
                var validatedResourceId: String? = null
                var validatedBody: String? = null
                var validatedWasCached = false
                if (state.dailyGoalMinutes >= 23 &&
                    com.example.domain.engine.AuthenticArticleLessonEngine.articleTrackOwnsDay(epochDay)
                ) {
                    val candidate = com.example.domain.engine.AuthenticArticleLessonEngine.selectArticle(
                        com.example.data.resource.LiveResourcePool.snapshot(),
                        com.example.domain.engine.WeeklyRhythm.focusSkillsForEpochDay(epochDay),
                        epochDay,
                        interests
                    )
                    if (candidate != null) {
                        val loaded = com.example.data.resource.NativeArticleRepository.loadWithCache(
                            candidate,
                            com.example.data.local.AppDatabase.getInstance(getApplication()).cachedArticleDao()
                        ).getOrNull()
                        val article = loaded?.first
                        if (article != null &&
                            article.sourceUrl == candidate.url &&
                            article.text.trim().length >= 300
                        ) {
                            validatedResourceId = candidate.id
                            validatedBody = article.text
                            validatedWasCached = loaded.second
                        }
                    }
                }
                diagnosticController.prepareAuthenticLesson(
                    state,
                    generate = true,
                    declaredInterestTopics = interests,
                    validatedArticleResourceId = validatedResourceId,
                    validatedPublisherArticleBody = validatedBody,
                    publisherArticleWasCached = validatedWasCached
                )
            } catch (error: CancellationException) {
                throw error
            } catch (_: Exception) {
                // When live discovery fails, the existing listening path remains
                // the honest fallback. No synthetic reading is substituted.
            }
        }
        viewModelScope.launch(Dispatchers.IO) {
            diagnosticController.warmUpCurriculum()
        }
        viewModelScope.launch(Dispatchers.IO) {
            diagnosticController.ensureInitialized()
        }
        viewModelScope.launch {
            controlState.filterNotNull().collect { state ->
                val plan = state.remediationPlan ?: return@collect
                val activeTask = state.activeAdaptiveTask
                if (activeTask == null) {
                    if (creatingAdaptivePlanKey == plan.planId) return@collect
                    if (diagnosticController.getPendingAdaptiveTaskForSkill(plan.skill.id) != null) return@collect
                    creatingAdaptivePlanKey = plan.planId
                    try {
                        val resource = discoverResource(plan)
                        diagnosticController.createAdaptiveLearningTask(plan, resource)
                    } catch (error: CancellationException) {
                        throw error
                    } catch (error: Exception) {
                        _drillGenState.value = DrillGenUiState.Error(
                            error.localizedMessage ?: "Adaptive Aufgabe konnte nicht vorbereitet werden."
                        )
                    } finally {
                        creatingAdaptivePlanKey = null
                    }
                    return@collect
                }

                val taskKey = "${activeTask.taskId}:${activeTask.stage}:${activeTask.cycleNumber}"
                if (preparedAdaptiveTaskKey == taskKey) return@collect
                preparedAdaptiveTaskKey = taskKey
                try {
                    val taskPlan = AdaptiveRemediationPlanner.toPlan(activeTask) ?: return@collect
                    if (taskPlan.skill == C1SkillDomain.SPEAKING || taskPlan.skill == C1SkillDomain.WRITING) {
                        prepareAdaptiveProductionTask(state, activeTask, taskPlan)
                        return@collect
                    }
                    val storedItems = diagnosticController.getAiQuizOnce().filter {
                        it.remediationTaskId == activeTask.taskId &&
                            it.remediationStage == activeTask.stage &&
                            it.remediationCycle == activeTask.cycleNumber
                    }
                    if (storedItems.size >= 3) return@collect
                    val resource = discoverResource(taskPlan, activeTask)
                    _drillGenState.value = DrillGenUiState.Loading
                    var generationResult: Result<List<C1QuizItem>>? = null
                    for (attempt in 0..1) {
                        val result = geminiService.generateAdaptiveDrills(
                            diagnosticBriefing = state.aiDiagnosticBriefing,
                            targetPillar = taskPlan.targetPillar,
                            targetArchetype = state.dominantErrorArchetype,
                            remediationPlan = taskPlan,
                            sourceResource = resource
                        )
                        generationResult = result
                        if (result.isSuccess || attempt == 1) break
                        delay(1_500L)
                    }
                    requireNotNull(generationResult).fold(
                        onSuccess = { generated ->
                            val tagged = diagnosticController.persistAdaptiveTaskDrills(activeTask, generated)
                            activeAiDrills = tagged
                            _drillGenState.value = DrillGenUiState.Success(tagged)
                        },
                        onFailure = { error ->
                            _drillGenState.value = DrillGenUiState.Error(
                                error.localizedMessage ?: "Adaptive Aufgaben konnten nicht erstellt werden."
                            )
                        }
                    )
                } catch (error: CancellationException) {
                    throw error
                } catch (error: Exception) {
                    _drillGenState.value = DrillGenUiState.Error(
                        error.localizedMessage ?: "Adaptive Aufgabe konnte nicht vorbereitet werden."
                    )
                }
            }
        }
    }

    private suspend fun prepareAdaptiveProductionTask(
        state: MasterControlState,
        task: AdaptiveLearningTaskEntity,
        plan: com.example.domain.model.AdaptiveRemediationPlan
    ) {
        val saved = diagnosticController.getAdaptiveTaskPrompts(task.taskId, task.stage, task.cycleNumber)
        if (saved.size == 3) {
            _adaptiveProductionPreparation.value = AdaptiveProductionPreparationState.Ready(task.taskId)
            return
        }
        _adaptiveProductionPreparation.value = AdaptiveProductionPreparationState.Loading(task.taskId)
        try {
            val resource = discoverResource(plan, task)
            var result: Result<List<AdaptiveProductionPrompt>>? = null
            for (attempt in 0..1) {
                result = geminiService.generateAdaptiveProductionPrompts(
                    task = task,
                    plan = plan,
                    diagnosticBriefing = state.aiDiagnosticBriefing,
                    sourceResource = resource
                )
                if (result?.isSuccess == true || attempt == 1) break
                delay(1_000L)
            }
            requireNotNull(result).fold(
                onSuccess = { prompts ->
                    diagnosticController.persistAdaptiveTaskProductionPrompts(task, prompts)
                    _adaptiveProductionPreparation.value = AdaptiveProductionPreparationState.Ready(task.taskId)
                },
                onFailure = { error ->
                    _adaptiveProductionPreparation.value = AdaptiveProductionPreparationState.Error(
                        taskId = task.taskId,
                        message = error.localizedMessage ?: "Produktionsaufgaben konnten nicht erstellt werden."
                    )
                }
            )
        } catch (error: CancellationException) {
            throw error
        } catch (error: Exception) {
            _adaptiveProductionPreparation.value = AdaptiveProductionPreparationState.Error(
                taskId = task.taskId,
                message = error.localizedMessage ?: "Produktionsaufgaben konnten nicht vorbereitet werden."
            )
        }
    }

    private suspend fun discoverResource(
        plan: com.example.domain.model.AdaptiveRemediationPlan,
        task: AdaptiveLearningTaskEntity? = null
    ): GermanLearningResource? {
        // An existing task's attribution is immutable. Never substitute a different source
        // merely because the original article has disappeared from a current RSS feed.
        if (task != null && task.sourceResourceUrl == null) return null
        val report = GermanLearningResourceDiscovery.discover(
            getApplication(),
            plan,
            _contentInterests.value
        ).getOrNull()
        if (task != null) {
            val url = task.sourceResourceUrl ?: return null
            val matched = report?.resources?.firstOrNull { it.url == url }
            return matched?.copy(
                title = task.sourceResourceTitle ?: matched.title,
                summaryDe = task.sourceResourceSummary ?: matched.summaryDe,
                accessNoteDe = task.sourceResourceAccessNote ?: matched.accessNoteDe
            ) ?: GermanLearningResource(
                id = "saved_source_${url.hashCode()}",
                title = task.sourceResourceTitle ?: url,
                sourceName = runCatching { java.net.URI(url).host }.getOrNull() ?: "Gespeicherte Quelle",
                url = url,
                format = GermanResourceFormat.LEARNING_REFERENCE,
                summaryDe = task.sourceResourceSummary.orEmpty(),
                publishedAt = null,
                relatedSkills = setOf(plan.skill),
                accessNoteDe = task.sourceResourceAccessNote ?: "Zugänglichkeit nicht geprüft"
            )
        }
        return report?.resources?.firstOrNull { plan.skill in it.relatedSkills }
            ?: GermanLearningResourceDiscovery.curatedFor(plan).firstOrNull()
    }

    private fun commanderConfigFrom(prefs: Preferences): CommanderOverrideConfig {
        val enabled = prefs[CommanderPrefs.CMD_ENABLED] ?: false
        val pillarId = prefs[CommanderPrefs.CMD_PILLAR]
        val pinnedPillar = C1Pillar.entries.firstOrNull { it.id == pillarId }
        val savedBeats = prefs[CommanderPrefs.CMD_BEATS]
        val beats = if (savedBeats.isNullOrEmpty()) {
            DailyBeatType.entries.toSet()
        } else {
            savedBeats.mapNotNull { name -> runCatching { DailyBeatType.valueOf(name) }.getOrNull() }
                .toSet()
                .ifEmpty { DailyBeatType.entries.toSet() }
        }
        val speed = (prefs[CommanderPrefs.CMD_SPEED] ?: 1.0f).coerceIn(0.85f, 1.30f)
        val diff = (prefs[CommanderPrefs.CMD_DIFF] ?: 0).coerceIn(-1, 1)
        return CommanderOverrideConfig(
            commanderEnabled = enabled,
            pinnedFocusPillar = pinnedPillar,
            enabledBeatTypes = beats,
            audioSpeedBias = speed,
            difficultyOffset = diff
        )
    }

    private fun persistCommanderConfig(cfg: CommanderOverrideConfig) {
        _commanderConfig.value = cfg
        viewModelScope.launch {
            commanderDataStore.edit {
                it[CommanderPrefs.CMD_ENABLED] = cfg.commanderEnabled
                cfg.pinnedFocusPillar?.id?.let { id -> it[CommanderPrefs.CMD_PILLAR] = id }
                    ?: it.remove(CommanderPrefs.CMD_PILLAR)
                it[CommanderPrefs.CMD_BEATS] = cfg.enabledBeatTypes.map { b -> b.name }.toSet()
                it[CommanderPrefs.CMD_SPEED] = cfg.audioSpeedBias
                it[CommanderPrefs.CMD_DIFF] = cfg.difficultyOffset
            }
        }
    }

    fun setCommanderEnabled(enabled: Boolean) {
        persistCommanderConfig(_commanderConfig.value.copy(commanderEnabled = enabled))
    }

    fun pinFocusPillarInCommander(pillar: C1Pillar?) {
        val current = _commanderConfig.value
        persistCommanderConfig(
            current.copy(
                commanderEnabled = pillar != null || current.commanderEnabled,
                pinnedFocusPillar = pillar
            )
        )
    }

    fun toggleBeatTypeInCommander(beatType: DailyBeatType) {
        val current = _commanderConfig.value
        val nextSet = if (beatType in current.enabledBeatTypes) {
            val reduced = current.enabledBeatTypes - beatType
            if (reduced.isEmpty()) current.enabledBeatTypes else reduced
        } else {
            current.enabledBeatTypes + beatType
        }
        persistCommanderConfig(
            current.copy(
                commanderEnabled = true,
                enabledBeatTypes = nextSet
            )
        )
    }

    fun setCommanderAudioSpeed(speed: Float) {
        persistCommanderConfig(
            _commanderConfig.value.copy(
                commanderEnabled = true,
                audioSpeedBias = speed.coerceIn(0.85f, 1.30f)
            )
        )
    }

    fun setCommanderDifficultyOffset(offset: Int) {
        persistCommanderConfig(
            _commanderConfig.value.copy(
                commanderEnabled = true,
                difficultyOffset = offset.coerceIn(-1, 1)
            )
        )
    }

    fun resetCommanderToAutopilot() {
        persistCommanderConfig(CommanderOverrideConfig())
    }

    private fun currentQueueTypes(): List<DailyBeatType> =
        controlState.value?.dailySessionQueue?.map { it.beatType }?.distinct().orEmpty()

    fun moveSessionBeat(type: DailyBeatType, direction: Int) {
        val current = currentQueueTypes()
        if (current.isNotEmpty()) sessionQueueOrder.value = SessionQueueEditor.move(current, type, direction)
    }

    fun removeSessionBeat(type: DailyBeatType) {
        val current = currentQueueTypes()
        if (current.size > 1 && type in current) sessionQueueOrder.value = SessionQueueEditor.remove(current, type)
    }

    fun addSessionBeat(type: DailyBeatType) {
        val state = controlState.value ?: return
        val current = state.dailySessionQueue.map { it.beatType }.distinct()
        val available = state.availableSessionBeats.map { it.beatType }.toSet()
        val next = SessionQueueEditor.add(current, type, available)
        if (next != current) sessionQueueOrder.value = next
    }

    fun resetSessionQueue() {
        sessionQueueOrder.value = null
        clearSessionBeatProgress()
    }

    fun regenerateSessionQueue() {
        sessionQueueOrder.value = null
        clearSessionBeatProgress()
        stintOffsetFlow.update { it + 1 }
    }

    // Session place-keeping (pilot item 22): which beats of the current daily
    // queue were already advanced past, surviving process death. Pure
    // navigation state, scoped to the local day and the exact queue identity;
    // it carries no mastery or activity evidence (those stay on the existing
    // beat-completion path) and never re-awards on restore.
    private fun localEpochDay(nowMs: Long = System.currentTimeMillis()): Long =
        (nowMs + java.util.TimeZone.getDefault().getOffset(nowMs)) / 86_400_000L

    fun restorableSessionBeatIds(): Set<String> {
        val queue = controlState.value?.dailySessionQueue ?: return emptySet()
        val stored = _sessionProgress.value
        return SessionResumePlanner.plan(stored, queue, localEpochDay()).completedBeatIds
    }

    /** Skipped beats restored for the same day/queue (navigation only, no evidence). */
    fun restorableSkippedBeatIds(): Set<String> {
        val queue = controlState.value?.dailySessionQueue ?: return emptySet()
        val stored = _sessionProgress.value
        return SessionResumePlanner.plan(stored, queue, localEpochDay()).skippedBeatIds
    }

    /** Alias used by MainActivity's session call site (same navigation-only set). */
    fun restorableSessionSkippedBeatIds(): Set<String> = restorableSkippedBeatIds()

    /** Persist a completed beat. Completion always clears any prior skip. */
    fun recordSessionBeatNavigated(beatId: String) {
        persistSessionProgress(beatId = beatId, skipped = false)
    }

    /** Persist a deliberate skip. Distinct from completion; never awards evidence. */
    fun recordSessionBeatSkipped(beatId: String) {
        persistSessionProgress(beatId = beatId, skipped = true)
    }

    private fun persistSessionProgress(beatId: String, skipped: Boolean) {
        val queue = controlState.value?.dailySessionQueue ?: return
        if (queue.none { it.id == beatId }) return
        val signature = SessionResumePlanner.queueSignature(queue)
        val today = localEpochDay()
        val stored = _sessionProgress.value
        val base = if (stored.epochDay == today && stored.queueSignature == signature) stored else
            SessionResumePlanner.StoredProgress(today, signature, emptySet(), emptySet())
        if (skipped && beatId in base.completedBeatIds) return
        val updated = if (skipped) {
            base.copy(completedBeatIds = base.completedBeatIds - beatId, skippedBeatIds = base.skippedBeatIds + beatId)
        } else {
            base.copy(completedBeatIds = base.completedBeatIds + beatId, skippedBeatIds = base.skippedBeatIds - beatId)
        }
        persistState(updated, queue.size)
    }

    private fun persistState(updated: SessionResumePlanner.StoredProgress, queueSize: Int) {
        _sessionProgress.value = updated
        viewModelScope.launch {
            sessionProgressDataStore.edit {
                it[SessionProgressPrefs.EPOCH_DAY] = updated.epochDay
                it[SessionProgressPrefs.QUEUE_SIGNATURE] = updated.queueSignature
                it[SessionProgressPrefs.COMPLETED_BEAT_IDS] = updated.completedBeatIds
                it[SessionProgressPrefs.SKIPPED_BEAT_IDS] = updated.skippedBeatIds
                it[SessionProgressPrefs.TODAY_PHASE_PROGRESS] = "${updated.completedBeatIds.size}/${queueSize}"
            }
            com.example.widget.TodayWidgetRefresher.requestRefresh(getApplication())
        }
    }

    fun clearSessionBeatProgress() {
        viewModelScope.launch {
            sessionProgressDataStore.edit {
                it.clear()
                it[SessionProgressPrefs.TODAY_PHASE_PROGRESS] = "0/0"
            }
            com.example.widget.TodayWidgetRefresher.requestRefresh(getApplication())
        }
    }

    fun toggleContentInterest(topic: String) {
        val updated = _contentInterests.value.toMutableSet().apply {
            if (!add(topic)) remove(topic)
        }.toSet()
        _contentInterests.value = updated
        viewModelScope.launch { contentDataStore.edit { it[ContentPrefs.INTEREST_TOPICS] = updated } }
    }

    fun saveLearnerProfile(value: String) {
        val normalized = LearnerProfileDefaults.normalize(value)
        _learnerProfile.value = normalized
        viewModelScope.launch { contentDataStore.edit { it[ContentPrefs.LEARNER_PROFILE] = normalized } }
    }

    fun deleteAllLearnerData() {
        viewModelScope.launch {
            try {
                diagnosticController.deleteAllLearnerData()
                draftsDataStore.edit { it.clear() }
                listOf(
                    File(getApplication<Application>().filesDir, "speaking-recordings"),
                    File(getApplication<Application>().cacheDir, "gemini_studio_wav"),
                    File(getApplication<Application>().cacheDir, "rss_feeds"),
                    File(getApplication<Application>().cacheDir, "learning_resource_feeds"),
                    // Bug-scan fix C-D3 (ViewModel part, 29 Nov 2026): installed
                    // content-drop packs survived deletion. ContentDropManager
                    // has no production caller, so no single on-disk base is
                    // established in code — clear both plausible bases.
                    File(getApplication<Application>().filesDir, "content-drops"),
                    File(getApplication<Application>().cacheDir, "content-drops")
                ).forEach { directory ->
                    check(!directory.exists() || directory.deleteRecursively()) {
                        "Could not delete ${directory.name}."
                    }
                }
                contentDataStore.edit { it.clear() }
                // N-E-04: REMINDERS_ENABLED lived in contentDataStore, so the
                // wipe cleared it on disk while the in-memory toggle kept
                // reading true and the periodic reminder worker kept firing.
                // Reset the flag and cancel/reschedule the work off.
                _remindersEnabled.value = false
                updateReminderSchedule()
                // 29 Nov 2026 (PARTIAL-hunter, L810): the voice-recording
                // consent key lives in contentDataStore, so the wipe above
                // deletes it on disk — but the in-memory StateFlow would stay
                // `true` until restart and the Profile toggle would keep
                // showing consent as granted. Reset it here.
                _voiceRecordingConsent.value = false
                // Bug-scan fix C-D3 (ViewModel part, 29 Nov 2026): these three
                // DataStores survived "delete all learner data" and
                // repopulated the app on next launch (session progress, video
                // positions, commander prefs).
                sessionProgressDataStore.edit { it.clear() }
                videoPlaybackDataStore.edit { it.clear() }
                commanderDataStore.edit { it.clear() }
                // Reader bookmarks/notes live in their own DataStore; deleting them
                // is part of "delete all learner data" (data-flow doc, §38).
                getApplication<Application>().clearReaderData()
                getApplication<Application>().clearPodcastData()
                _contentInterests.value = emptySet()
                _learnerProfile.value = LearnerProfileDefaults.NEUTRAL
                sessionQueueOrder.value = null
                _exploreState.value = ExploreUiState(
                    report = ResourceDiscoveryReport(GermanLearningResourceDiscovery.curatedForExplore(getApplication()), emptyList())
                )
                _learnerDataDeletionError.value = null
                _offlineAssessmentQueueError.value = null
            } catch (error: Exception) {
                _learnerDataDeletionError.value =
                    error.localizedMessage ?: "Die Lerndaten konnten nicht vollständig gelöscht werden."
            }
        }
    }

    private fun currentLearnerProfile(): String = _learnerProfile.value

    /** Fills publisher lead images (their own og:image, never stock) for Entdecken cards. */
    private fun enrichExploreImages() {
        val articles = _exploreState.value.report?.resources.orEmpty()
            .filter { it.imageUrl == null }.take(16)
        if (articles.isEmpty()) return
        viewModelScope.launch {
            try {
                com.example.data.resource.ArticleImageEnricher.warm(articles)
                _exploreState.update { state ->
                    val report = state.report ?: return@update state
                    state.copy(report = report.copy(resources = report.resources.map { r ->
                        if (r.imageUrl != null) r
                        else com.example.data.resource.ArticleImageEnricher.cachedImageUrl(r.id)
                            ?.let { url -> r.copy(imageUrl = url, imageCreditDe = r.imageCreditDe ?: r.sourceName) }
                            ?: r
                    }))
                }
            } catch (error: CancellationException) {
                throw error
            } catch (_: Exception) {
                // Images stay on the icon band.
            }
        }
    }

    fun refreshExploreResources() {
        if (_exploreState.value.isLoading) return
        val focusSkill = controlState.value?.activeAdaptiveTask?.skillId
            ?.let(C1SkillDomain::fromId)
        val currentSaved = _exploreState.value.savedResources
        _exploreState.update { it.copy(isLoading = true, error = null, savedResources = currentSaved) }
        viewModelScope.launch {
            try {
                GermanLearningResourceDiscovery.discoverForExplore(
                    getApplication(), focusSkill, _contentInterests.value, forceRefresh = true
                ).fold(
                    onSuccess = { report ->
                        _exploreState.value = ExploreUiState(
                            isLoading = false,
                            report = report,
                            error = report.feedFailures.takeIf { it.isNotEmpty() }?.joinToString(" · "),
                            savedResources = currentSaved
                        )
                        com.example.data.resource.LiveResourcePool.update(report.resources)
                        enrichExploreImages()
                    },
                    onFailure = { error ->
                        _exploreState.update { it.copy(isLoading = false, error = error.localizedMessage ?: "Ressourcen konnten nicht geladen werden.") }
                    }
                )
            } catch (error: CancellationException) {
                throw error
            } catch (error: Exception) {
                _exploreState.update { it.copy(isLoading = false, error = error.localizedMessage ?: "Ressourcen konnten nicht geladen werden.") }
            }
        }
    }

    fun toggleSaveResource(resource: GermanLearningResource) {
        val current = _exploreState.value.savedResources.toMutableList()
        if (resource.url in current.map { it.url }) {
            current.removeAll { it.url == resource.url }
        } else {
            current.add(resource)
        }
        _exploreState.update { it.copy(savedResources = current) }
        persistSavedResources(current)
    }

    // "Merken" is a persisted bookmark list (title, source, link, summary). It does NOT
    // download anything, so the UI never calls it offline.
    private fun persistSavedResources(list: List<GermanLearningResource>) {
        val arr = org.json.JSONArray()
        list.forEach { r ->
            arr.put(
                org.json.JSONObject()
                    .put("id", r.id).put("title", r.title).put("source", r.sourceName)
                    .put("url", r.url).put("format", r.format.name).put("summary", r.summaryDe)
                    .put("published", r.publishedAt ?: org.json.JSONObject.NULL)
                    .put("access", r.accessNoteDe)
            )
        }
        val json = arr.toString()
        viewModelScope.launch { contentDataStore.edit { it[ContentPrefs.SAVED_RESOURCES] = json } }
    }

    private fun parseSavedResources(raw: String?): List<GermanLearningResource> {
        if (raw.isNullOrEmpty()) return emptyList()
        return try {
            val arr = org.json.JSONArray(raw)
            (0 until arr.length()).mapNotNull { i ->
                val o = arr.getJSONObject(i)
                val format = runCatching { com.example.data.resource.GermanResourceFormat.valueOf(o.getString("format")) }
                    .getOrNull() ?: return@mapNotNull null
                GermanLearningResource(
                    id = o.getString("id"), title = o.getString("title"), sourceName = o.getString("source"),
                    url = o.getString("url"), format = format, summaryDe = o.optString("summary"),
                    publishedAt = if (o.isNull("published")) null else o.optString("published"),
                    relatedSkills = emptySet(), accessNoteDe = o.optString("access")
                )
            }
        } catch (e: Exception) {
            emptyList()
        }
    }

    fun toggleResourceCompleted(resource: GermanLearningResource) {
        val updated = _exploreState.value.completedUrls.let {
            if (resource.url in it) it - resource.url else it + resource.url
        }
        _exploreState.update { it.copy(completedUrls = updated) }
        viewModelScope.launch { contentDataStore.edit { it[ContentPrefs.COMPLETED_RESOURCE_URLS] = updated } }
    }

    fun isResourceSaved(resource: GermanLearningResource): Boolean =
        _exploreState.value.savedResources.any { it.url == resource.url }

    fun getModuleById(id: String): VisualLessonModule? {
        return controlState.value?.orderedModules?.find { it.module.id == id }?.module
            ?: diagnosticController.getModuleById(id)
    }

    fun getRepoUnitById(unitId: String): RepoCurriculumUnit? {
        return diagnosticController.getRepoUnitById(unitId)
            ?: diagnosticController.getAllRepoUnits().firstOrNull()
    }

    fun getExactRepoUnitById(unitId: String): RepoCurriculumUnit? =
        diagnosticController.getRepoUnitById(unitId)

    fun getAllRepoUnits(): List<RepoCurriculumUnit> = diagnosticController.getAllRepoUnits()

    fun selectContextTrack(track: ContextTrack?) {
        viewModelScope.launch {
            diagnosticController.updateContextTrack(track)
        }
    }

    fun recordRepoUnitStep(unitId: String, stepType: String) {
        viewModelScope.launch {
            diagnosticController.recordRepoUnitStep(unitId, stepType)
        }
    }

    fun evaluateSituationReply(
        scenarioTitle: String,
        partnerPrompt: String,
        objective: String,
        userReply: String,
        pillar: C1Pillar
    ) {
        if (userReply.isBlank()) {
            _situationEvalState.value = SituationEvalUiState.Error("Bitte gib zuerst eine Antwort ein.")
            return
        }
        val requestId = ++situationEvalRequestId
        val normalizedReply = userReply.trim()
        val trackLabel = controlState.value?.selectedContextTrack?.titleDe ?: ContextTrack.GENERAL.titleDe
        viewModelScope.launch {
            _situationEvalState.value = SituationEvalUiState.Loading
            try {
                val result = geminiService.evaluateSituationTurn(
                    scenarioTitle = scenarioTitle,
                    partnerPrompt = partnerPrompt,
                    objective = objective,
                    userReply = normalizedReply,
                    contextTrackLabel = trackLabel
                )
                result.fold(
                    onSuccess = { feedback ->
                        diagnosticController.recordSituationEvaluation(
                            scenarioTitle = scenarioTitle,
                            userReply = normalizedReply,
                            feedback = feedback,
                            pillar = pillar
                        )
                        if (requestId == situationEvalRequestId) {
                            _situationEvalState.value = SituationEvalUiState.Success(feedback)
                        }
                    },
                    onFailure = { error ->
                        if (error is CancellationException) throw error
                        diagnosticController.recordInvalidEvaluation(
                            observationId = "situation_failure_${scenarioTitle.hashCode()}_${System.currentTimeMillis()}",
                            taskType = "SITUATION_SPEAKING",
                            itemVersion = scenarioTitle,
                            pillar = pillar,
                            promptId = scenarioTitle,
                            rawFailure = error.localizedMessage ?: "AI assessment failed"
                        )
                        if (requestId == situationEvalRequestId) {
                            _situationEvalState.value = SituationEvalUiState.Error(
                                error.localizedMessage ?: "AI-Bewertung der Situation fehlgeschlagen."
                            )
                        }
                    }
                )
            } catch (cancelled: CancellationException) {
                throw cancelled
            } catch (error: Exception) {
                if (requestId == situationEvalRequestId) {
                    _situationEvalState.value = SituationEvalUiState.Error(
                        error.localizedMessage ?: "AI-Bewertung der Situation fehlgeschlagen."
                    )
                }
            }
        }
    }

    fun resetSituationEval() {
        situationEvalRequestId++
        _situationEvalState.value = SituationEvalUiState.Idle
    }

    fun recordReadingCardResult(
        passageId: String,
        pillar: com.example.domain.model.C1Pillar,
        firstChoiceCorrect: Map<Int, Boolean>,
        totalQuestions: Int
    ) {
        viewModelScope.launch {
            diagnosticController.recordReadingCardResult(passageId, pillar, firstChoiceCorrect, totalQuestions)
        }
    }

    fun recordPersonalizedBeat(exerciseId: String, beatType: String) {
        viewModelScope.launch {
            diagnosticController.recordPersonalizedBeat(exerciseId, beatType)
        }
    }

    /** Pilot puzzle: first failed check is scoreable mistake evidence (Satzklammer ordering). */
    fun recordPilotPuzzleFirstWrong(unitId: String, pillarId: String, submittedOrder: String, targetOrder: String, syntaxRule: String) {
        viewModelScope.launch {
            diagnosticController.recordPilotPuzzleFirstWrong(unitId, pillarId, submittedOrder, targetOrder, syntaxRule)
        }
    }

    /** Pilot puzzle: a clean solve counts as a remediation pass against any open puzzle mistake. */
    fun recordPilotPuzzleSolved(unitId: String) {
        viewModelScope.launch {
            diagnosticController.recordPilotPuzzleSolved(unitId)
        }
    }

    /** Pilot recall micro-check: first selection is scoreable; retries after the explanation are not. */
    fun recordPilotRecallFirstChoice(
        unitId: String,
        pillarId: String,
        prompt: String,
        chosenText: String,
        correctText: String,
        explanation: String,
        isCorrect: Boolean
    ) {
        viewModelScope.launch {
            diagnosticController.recordPilotRecallFirstChoice(unitId, pillarId, prompt, chosenText, correctText, explanation, isCorrect)
        }
    }

    /** Pilot register comparison: first C1-vs-avoid pick is scoreable; retries are not. */
    fun recordPilotContextFirstChoice(
        unitId: String,
        trackId: String,
        pillarId: String,
        chosenText: String,
        correctText: String,
        sceneLabel: String,
        grammarHint: String,
        isCorrect: Boolean
    ) {
        viewModelScope.launch {
            diagnosticController.recordPilotContextFirstChoice(unitId, trackId, pillarId, chosenText, correctText, sceneLabel, grammarHint, isCorrect)
        }
    }

    /** Persists the highest reached stage of a unit's staged pilot flow (survives restart). */
    fun recordPilotSectionCheckpoint(unitId: String, reachedStage: Int) {
        viewModelScope.launch {
            diagnosticController.recordPilotSectionCheckpoint(unitId, reachedStage)
        }
    }

    /** Persists a first-choice pilot media quiz result so mistakes feed future practice selection. */
    fun recordPilotMediaQuizResult(
        unitId: String,
        mediaKind: String,
        firstChoiceCorrect: Map<Int, Boolean>,
        totalQuestions: Int
    ) {
        viewModelScope.launch {
            diagnosticController.recordPilotMediaQuizResult(unitId, mediaKind, firstChoiceCorrect, totalQuestions)
        }
    }

    /** Loads the persisted resume stage of a unit's staged pilot flow (null = never started). */
    fun loadPilotResumeStage(unitId: String, onResult: (Int?) -> Unit) {
        viewModelScope.launch {
            onResult(diagnosticController.getPilotResumeStage(unitId))
        }
    }

    fun recordHumanSpeakingBenchmark(
        recordingId: String,
        transcript: String,
        promptId: String,
        raterId: String,
        fluency: Int,
        pronunciation: Int,
        interaction: Int,
        notes: String
    ) {
        viewModelScope.launch {
            diagnosticController.recordHumanSpeakingBenchmark(
                recordingId, transcript, promptId, raterId,
                fluency, pronunciation, interaction, notes
            )
        }
    }

    fun dismissRecordingActionError() {
        _recordingActionError.value = null
    }

    // §4 Speaking review/playback (30 Nov 2026, Instinct): consented
    // recordings were written to disk + DB but had NO playback path — the
    // learner could never hear themselves. A dedicated small MediaPlayer
    // (not the podcast controller, whose isPlaying state the player UI
    // owns) plays the saved wav; only one recording plays at a time.
    private var speakingRecordingPlayer: android.media.MediaPlayer? = null
    private val _playingSpeakingRecordingId = MutableStateFlow<String?>(null)
    val playingSpeakingRecordingId: StateFlow<String?> = _playingSpeakingRecordingId.asStateFlow()

    fun toggleSpeakingRecordingPlayback(recording: SpeakingRecordingEntity) {
        val uri = recording.audioUri ?: return
        if (_playingSpeakingRecordingId.value == recording.recordingId) {
            stopSpeakingRecordingPlayback()
            return
        }
        stopSpeakingRecordingPlayback()
        runCatching {
            val player = android.media.MediaPlayer()
            speakingRecordingPlayer = player
            player.setDataSource(uri)
            player.setOnPreparedListener { mp ->
                if (speakingRecordingPlayer !== mp) {
                    runCatching { mp.release() }
                    return@setOnPreparedListener
                }
                _playingSpeakingRecordingId.value = recording.recordingId
                mp.start()
            }
            player.setOnCompletionListener { stopSpeakingRecordingPlayback() }
            player.setOnErrorListener { _, _, _ ->
                stopSpeakingRecordingPlayback()
                true
            }
            player.prepareAsync()
        }.onFailure {
            runCatching { speakingRecordingPlayer?.release() }
            speakingRecordingPlayer = null
            _playingSpeakingRecordingId.value = null
        }
    }

    fun stopSpeakingRecordingPlayback() {
        runCatching { speakingRecordingPlayer?.stop() }
        runCatching { speakingRecordingPlayer?.release() }
        speakingRecordingPlayer = null
        _playingSpeakingRecordingId.value = null
    }

    fun deleteSpeakingRecording(recordingId: String) {        viewModelScope.launch(Dispatchers.IO) {
            _recordingActionError.value = null
            try {
                val recording = diagnosticController.getSpeakingRecording(recordingId) ?: return@launch
                recording.audioUri?.let { uri ->
                    val recordingsDirectory = File(getApplication<Application>().filesDir, "speaking-recordings")
                        .canonicalFile
                    val audioFile = File(uri).canonicalFile
                    require(audioFile.parentFile == recordingsDirectory && audioFile.extension == "wav") {
                        "Recording path is outside the app's recording directory."
                    }

                    if (audioFile.exists() && !audioFile.delete()) {
                        throw IllegalStateException("Could not delete the saved audio file.")
                    }
                }
                diagnosticController.deleteSpeakingRecording(recordingId)
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                _recordingActionError.value = e.localizedMessage ?: "Aufnahme konnte nicht gelöscht werden."
            }
        }
    }

    fun rejectGeneratedContentVersion(versionId: String) {
        viewModelScope.launch(Dispatchers.IO) {
            _generatedContentActionError.value = null
            try {
                val rejected = diagnosticController.rejectGeneratedContentVersion(
                    versionId = versionId,
                    reason = "Vom Lernenden als fehlerhaft markiert."
                )
                if (!rejected) {
                    _generatedContentActionError.value = "Die generierte Version ist nicht mehr verfügbar."
                }
            } catch (error: CancellationException) {
                throw error
            } catch (error: Exception) {
                _generatedContentActionError.value =
                    error.localizedMessage ?: "Die Version konnte nicht zurückgesetzt werden."
            }
        }
    }

    fun assessVocabularyProduction(
        card: C1VocabCard,
        contextId: String,
        response: String,
        onResult: (Result<com.example.domain.model.AdaptiveProductionAssessment>) -> Unit
    ) {
        val delayedRecall = contextId == "vocab-delayed-recall"
        val recall = contextId == "vocab-recall" || delayedRecall
        if (delayedRecall) {
            val lastReview = controlState.value?.orderedSrsCards?.firstOrNull { it.card.id == card.id }?.state?.lastReviewedAt ?: 0L
            viewModelScope.launch {
                // Delayed recall is independent evidence, so an unreadable
                // exposure timestamp must fail closed rather than count as unseen.
                val lastSeen = try {
                    draftsDataStore.data.first()[DraftPrefs.seen(card.id)] ?: 0L
                } catch (cancelled: CancellationException) {
                    throw cancelled
                } catch (error: Exception) {
                    onResult(Result.failure(
                        IllegalStateException("Der verzögerte Abruf kann gerade nicht verifiziert werden. Bitte als normale Übung fortsetzen.", error)
                    ))
                    return@launch
                }
                if (!com.example.domain.vocabulary.VocabularyMasteryPolicy.delayedRecallEligible(
                        maxOf(lastSeen, lastReview), card.meaningEn, card.expression, System.currentTimeMillis())) {
                    onResult(Result.failure(IllegalStateException("Der Abruf ist noch nicht unabhängig verzögert. Bitte als Übung fortsetzen.")))
                    return@launch
                }
                runVocabularyAssessment(card, contextId, response, recall = recall, delayedRecall = delayedRecall, onResult = onResult)
            }
            return
        }
        runVocabularyAssessment(card, contextId, response, recall = recall, delayedRecall = false, onResult = onResult)
    }

    private fun runVocabularyAssessment(
        card: C1VocabCard,
        contextId: String,
        response: String,
        recall: Boolean,
        delayedRecall: Boolean,
        onResult: (Result<com.example.domain.model.AdaptiveProductionAssessment>) -> Unit
    ) {
        val contexts = mapOf(
            "vocab-context-0" to "Erkläre einem Kollegen eine begründete Entscheidung im Arbeitsalltag.",
            "vocab-context-1" to "Widersprich in einer öffentlichen Diskussion höflich einer verallgemeinerten Behauptung.",
            "vocab-context-2" to "Erkläre einem Freund eine unerwartete Änderung eines gemeinsamen Plans."
        )
        val context = if (recall) "Verdeckter Abruf aus der Bedeutung: " + card.meaningEn else contexts[contextId]
        if (context == null || response.isBlank()) {
            onResult(Result.failure(IllegalArgumentException("Keine bewertbare Antwort oder ungültiger Kontext.")))
            return
        }
        viewModelScope.launch {
            try {
                val prompt = AdaptiveProductionPrompt(
                    card.id, 0, C1SkillDomain.SPEAKING, "Ausdruck eigenständig verwenden",
                    context,
                    if (recall) "Recall the German expression for the displayed meaning without seeing the target. Expected expression: " + card.expression
                    else "Verwende den Ausdruck in zwei eigenen Sätzen im angegebenen Kontext: " + card.expression,
                    (if (recall) "Assess whether the learner independently recalled the expected expression; accept inflection and orthographic variation but not a different expression. " else "Evaluate semantic and grammatical use of the specified expression, register and naturalness. ") +
                        "A missing, misused or merely copied expression must not pass. Accept valid inflection. " +
                        "This is written language-production evidence only, never pronunciation evidence."
                )
                val assessment = geminiService.evaluateProductionPrompt(prompt, response.trim(), currentLearnerProfile()).getOrThrow()
                diagnosticController.recordLearningObservation(
                    observationId = "vocab-production-" + java.util.UUID.randomUUID(),
                    taskType = if (delayedRecall) "VOCABULARY_RECALL" else if (recall) "VOCABULARY_CUED_RECALL" else "VOCABULARY_PRODUCTION", itemVersion = card.id, pillar = null,
                    scorePercent = assessment.scorePercent,
                    dimensionsJson = org.json.JSONObject(assessment.dimensionScores).put("assisted", recall && !delayedRecall).toString(),
                    rawEvidenceJson = org.json.JSONObject().put("response", response.trim()).put("contextId", contextId)
                        .put("assisted", recall && !delayedRecall).put("naturalnessScore", assessment.dimensionScores["naturalness"] ?: 0)
                        .put("expression", card.expression).put("context", context).toString(),
                    evaluatorVersion = assessment.evaluatorVersion,
                    confidence = assessment.confidence, isValid = !recall || delayedRecall,
                    validityReason = if (recall && !delayedRecall) "Cued practice after visible word card, not independent recall evidence" else null, promptId = card.id,
                    skillDomain = C1SkillDomain.VOCABULARY
                )
                if (recall) {
                    // An AI-assessed recall must reschedule the card: otherwise
                    // measured performance changes the learner model but the
                    // same card is served again at the old interval.
                    val quality = when {
                        assessment.scorePercent >= 85 -> 4
                        assessment.scorePercent >= 70 -> 3
                        assessment.scorePercent >= 45 -> 2
                        else -> 1
                    }
                    diagnosticController.recordSrsReview(card, quality)
                    // The SRS review timestamp already blocks an immediate
                    // delayed-recall claim. Failure to refresh the auxiliary
                    // exposure marker must not turn a saved score into a failed
                    // assessment or prompt the learner to submit it again.
                    try {
                        draftsDataStore.edit { it[DraftPrefs.seen(card.id)] = System.currentTimeMillis() }
                    } catch (cancelled: CancellationException) {
                        throw cancelled
                    } catch (error: Exception) {
                        Log.w("MainViewModel", "Could not refresh vocabulary exposure timestamp", error)
                    }
                }
                onResult(Result.success(assessment))
            } catch (error: CancellationException) { throw error }
            catch (error: Exception) { onResult(Result.failure(error)) }
        }
    }

    fun evaluateSpontaneousExercise(exercise: PersonalizedExercise, userReply: String) {
        if (userReply.isBlank()) {
            _spontaneousEvalState.value = SpontaneousEvalUiState.Error("Bitte gib zuerst eine Antwort ein.")
            return
        }
        val requestId = ++spontaneousEvalRequestId
        val normalizedReply = userReply.trim()
        viewModelScope.launch {
            _spontaneousEvalState.value = SpontaneousEvalUiState.Loading
            try {
                val result = geminiService.evaluateSpontaneousCounterpart(
                    exerciseTitle = exercise.title,
                    subRegister = exercise.subRegister,
                    speakingPrompt = exercise.speakingTask,
                    interactionTwist = exercise.interactionTask,
                    userReply = normalizedReply
                )
                result.fold(
                    onSuccess = { evaluation ->
                        diagnosticController.recordSpontaneousCoachingEval(
                            exercise = exercise,
                            userReply = normalizedReply,
                            eval = evaluation
                        )
                        if (requestId == spontaneousEvalRequestId) {
                            _spontaneousEvalState.value = SpontaneousEvalUiState.Success(evaluation)
                        }
                    },
                    onFailure = { error ->
                        if (error is CancellationException) throw error
                        diagnosticController.recordInvalidEvaluation(
                            observationId = "spontaneous_failure_${exercise.id}_${System.currentTimeMillis()}",
                            taskType = "SPONTANEOUS_SPEAKING",
                            itemVersion = exercise.id,
                            pillar = exercise.mappedPillar,
                            promptId = exercise.id,
                            rawFailure = error.localizedMessage ?: "AI assessment failed"
                        )
                        if (requestId == spontaneousEvalRequestId) {
                            _spontaneousEvalState.value = SpontaneousEvalUiState.Error(
                                error.localizedMessage ?: "AI-Gegenpart-Analyse fehlgeschlagen."
                            )
                        }
                    }
                )
            } catch (cancelled: CancellationException) {
                throw cancelled
            } catch (error: Exception) {
                if (requestId == spontaneousEvalRequestId) {
                    _spontaneousEvalState.value = SpontaneousEvalUiState.Error(
                        error.localizedMessage ?: "AI-Gegenpart-Analyse fehlgeschlagen."
                    )
                }
            }
        }
    }

    fun resetSpontaneousEval() {
        spontaneousEvalRequestId++
        _spontaneousEvalState.value = SpontaneousEvalUiState.Idle
    }

    fun startArenaSession(
        mode: ArenaMode = ArenaMode.ADAPTIVE_CAT,
        pinnedPillar: C1Pillar? = null,
        customAiItems: List<C1QuizItem> = emptyList()
    ) {
        val state = controlState.value ?: return
        val requestId = ++arenaSessionRequestId
        FunnelLog.log(
            File(getApplication<Application>().filesDir, "diagnostics"),
            FunnelLog.Events.SESSION_STARTED,
            mapOf("pillar" to pinnedPillar?.id, "mode" to mode.name)
        )
        if (customAiItems.isNotEmpty()) activeAiDrills = customAiItems
        viewModelScope.launch {
            try {
                val activePool = diagnosticController.getActiveQuizPool()
                val activeTask = state.activeAdaptiveTask
                val taskPool = activeTask?.let { task ->
                    val completedItemIds = diagnosticController.getAdaptiveTaskEvidence(
                        task.taskId, task.stage, task.cycleNumber
                    ).map { it.itemId }.toSet()
                    activePool.filter {
                        it.remediationTaskId == task.taskId &&
                            it.remediationStage == task.stage &&
                            it.remediationCycle == task.cycleNumber &&
                            it.id !in completedItemIds
                    }
                }.orEmpty()
                val taskSession = mode == ArenaMode.ADAPTIVE_CAT && taskPool.isNotEmpty()
                val pool = if (mode == ArenaMode.AI_CUSTOM_DRILLS && activeAiDrills.isNotEmpty()) {
                    activeAiDrills
                } else if (taskSession) {
                    taskPool
                } else {
                    activePool
                }
                val total = when (mode) {
                    ArenaMode.CALIBRATION_SWEEP -> 8
                    ArenaMode.MISTAKE_REPAIR -> state.unresolvedMistakes.size.coerceIn(4, 6)
                    ArenaMode.AI_CUSTOM_DRILLS -> pool.size.coerceAtMost(6)
                    ArenaMode.ADAPTIVE_CAT -> if (taskSession) taskPool.size else 6
                    else -> 6
                }
                val firstItem = diagnosticController.selectNextAdaptiveItem(
                    pool = pool,
                    state = state,
                    alreadyAskedIds = emptySet(),
                    recentConsecutiveErrors = 0,
                    calibrationMode = mode == ArenaMode.CALIBRATION_SWEEP,
                    coveredPillarsInSession = emptySet(),
                    pinnedPillar = pinnedPillar,
                    mistakeRepairMode = mode == ArenaMode.MISTAKE_REPAIR
                )
                if (requestId != arenaSessionRequestId) return@launch
                arenaAnswerRequestId++
                arenaAdvanceRequestId++
                _arenaState.value = ArenaUiState(
                    mode = mode,
                    currentItem = firstItem,
                    totalQuestions = if (firstItem == null) 0 else total,
                    questionNumber = 1,
                    pinnedPillar = pinnedPillar,
                    adaptiveTaskSession = taskSession,
                    sessionFinished = firstItem == null,
                    questionStartMs = System.currentTimeMillis()
                )
                if (firstItem == null && mode == ArenaMode.AI_CUSTOM_DRILLS) {
                    _drillGenState.value = DrillGenUiState.Error(
                        "Es wurden keine verfügbaren Übungsfragen gefunden. Bitte erstelle neue Drills."
                    )
                }
            } catch (cancelled: CancellationException) {
                throw cancelled
            } catch (error: Exception) {
                if (requestId == arenaSessionRequestId && mode == ArenaMode.AI_CUSTOM_DRILLS) {
                    _arenaState.value = ArenaUiState(mode = mode, totalQuestions = 0, sessionFinished = true)
                    _drillGenState.value = DrillGenUiState.Error(
                        error.localizedMessage ?: "Die Übungen konnten nicht geladen werden. Bitte erneut versuchen."
                    )
                }
            }
        }
    }
    fun selectArenaOption(index: Int) {
        if (_arenaState.value.isSubmitted || _arenaState.value.isRecording) return
        _arenaState.update { it.copy(selectedOptionIndex = index) }
    }

    fun submitArenaAnswer() {
        val current = _arenaState.value
        val item = current.currentItem ?: return
        val selected = current.selectedOptionIndex ?: return
        if (current.isSubmitted || current.isRecording) return

        val isCorrect = selected == item.correctIndex
        val elapsedMs = (System.currentTimeMillis() - current.questionStartMs).coerceIn(500L, 60_000L)
        val newConsecutiveErrors = if (isCorrect) 0 else current.consecutiveErrors + 1
        val enrichedModule = controlState.value?.orderedModules
            ?.firstOrNull { it.module.pillar == item.pillar }?.module
            ?: diagnosticController.getModuleForPillar(item.pillar)
        val intervention = if (!isCorrect && newConsecutiveErrors >= 2) {
            enrichedModule.slides.lastOrNull { it.isAiSynthesized } ?: enrichedModule.slides.firstOrNull()
        } else null

        val requestId = ++arenaAnswerRequestId
        _arenaState.update { state ->
            if (state.currentItem?.id == item.id && !state.isSubmitted) {
                state.copy(isRecording = true, submissionError = null)
            } else state
        }

        viewModelScope.launch {
            try {
                val isLastCalibration = current.mode == ArenaMode.CALIBRATION_SWEEP &&
                    current.questionNumber >= current.totalQuestions
                val shouldMutate = diagnosticController.recordQuizAnswer(
                    item = item,
                    selectedIndex = selected,
                    isCorrect = isCorrect,
                    responseTimeMs = elapsedMs,
                    markCalibrated = isLastCalibration || current.coveredPillars.size >= 4,
                    isLastInBurst = current.adaptiveTaskSession &&
                        current.questionNumber >= current.totalQuestions
                )
                if (requestId != arenaAnswerRequestId) return@launch
                _arenaState.update { state ->
                    if (state.currentItem?.id != item.id || !state.isRecording) state
                    else state.copy(
                        isSubmitted = true,
                        isRecording = false,
                        submissionError = null,
                        correctInSession = state.correctInSession + if (isCorrect) 1 else 0,
                        consecutiveErrors = newConsecutiveErrors,
                        askedIds = state.askedIds + item.id,
                        coveredPillars = state.coveredPillars + item.pillar,
                        interventionSlide = intervention
                    )
                }
                if (shouldMutate) maybeTriggerAutonomousAiMutation()
            } catch (cancelled: CancellationException) {
                if (requestId == arenaAnswerRequestId) {
                    _arenaState.update { state ->
                        if (state.currentItem?.id == item.id) state.copy(isRecording = false) else state
                    }
                }
                throw cancelled
            } catch (error: Exception) {
                if (requestId == arenaAnswerRequestId) {
                    _arenaState.update { state ->
                        if (state.currentItem?.id == item.id && state.isRecording) {
                            // Keep the response visible and prevent accidental duplicate evidence.
                            state.copy(
                                isSubmitted = true,
                                isRecording = false,
                                submissionError = "Die Antwort wurde angezeigt, aber der Lernfortschritt konnte nicht sicher gespeichert werden. Diese Antwort wird nicht erneut gewertet."
                            )
                        } else state
                    }
                }
            }
        }
    }

    fun advanceArenaQuestion() {
        val current = _arenaState.value
        val state = controlState.value ?: return
        if (!current.isSubmitted || current.isRecording || current.isAdvancing) return
        if (current.questionNumber >= current.totalQuestions) {
            _arenaState.update { it.copy(sessionFinished = true, isAdvancing = false) }
            return
        }
        val currentItemId = current.currentItem?.id ?: return
        val requestId = ++arenaAdvanceRequestId
        _arenaState.update { active ->
            if (active.currentItem?.id == currentItemId && active.isSubmitted) {
                active.copy(isAdvancing = true, submissionError = null)
            } else active
        }
        viewModelScope.launch {
            try {
                val activePool = diagnosticController.getActiveQuizPool()
                val customPool = activeAiDrills
                val pool = if (current.mode == ArenaMode.AI_CUSTOM_DRILLS && customPool.isNotEmpty()) customPool else activePool
                val nextItem = diagnosticController.selectNextAdaptiveItem(
                    pool = pool,
                    state = state,
                    alreadyAskedIds = current.askedIds,
                    recentConsecutiveErrors = current.consecutiveErrors,
                    calibrationMode = current.mode == ArenaMode.CALIBRATION_SWEEP,
                    coveredPillarsInSession = current.coveredPillars,
                    pinnedPillar = current.pinnedPillar,
                    mistakeRepairMode = current.mode == ArenaMode.MISTAKE_REPAIR
                )
                if (requestId != arenaAdvanceRequestId) return@launch
                _arenaState.update { active ->
                    if (active.currentItem?.id != currentItemId || !active.isAdvancing) active
                    else active.copy(
                        currentItem = nextItem,
                        selectedOptionIndex = null,
                        isSubmitted = false,
                        isRecording = false,
                        isAdvancing = false,
                        submissionError = null,
                        questionNumber = if (nextItem == null) active.questionNumber else active.questionNumber + 1,
                        interventionSlide = null,
                        questionStartMs = System.currentTimeMillis(),
                        sessionFinished = nextItem == null
                    )
                }
            } catch (cancelled: CancellationException) {
                if (requestId == arenaAdvanceRequestId) {
                    _arenaState.update { active ->
                        if (active.currentItem?.id == currentItemId) active.copy(isAdvancing = false) else active
                    }
                }
                throw cancelled
            } catch (error: Exception) {
                if (requestId == arenaAdvanceRequestId) {
                    _arenaState.update { active ->
                        if (active.currentItem?.id == currentItemId) active.copy(
                            isAdvancing = false,
                            submissionError = error.localizedMessage
                                ?: "Die nächste Aufgabe konnte nicht geladen werden. Bitte erneut versuchen."
                        ) else active
                    }
                }
            }
        }
    }
    fun runAiCurriculumOptimizer() {
        val state = controlState.value ?: return
        if (_aiOrchestrationState.value is AiOrchestrationUiState.Running) return
        _aiOrchestrationState.value = AiOrchestrationUiState.Running
        viewModelScope.launch {
            try {
                diagnosticController.orchestrateWithGemini(state).fold(
                    onSuccess = { report -> _aiOrchestrationState.value = AiOrchestrationUiState.Success(report) },
                    onFailure = { err ->
                        _aiOrchestrationState.value = AiOrchestrationUiState.Error(
                            err.localizedMessage ?: "Gemini curriculum optimization failed."
                        )
                    }
                )
            } catch (error: CancellationException) {
                throw error
            } catch (error: Exception) {
                _aiOrchestrationState.value = AiOrchestrationUiState.Error(
                    error.localizedMessage ?: "KI-Inhalte konnten nicht gespeichert werden."
                )
            }
        }
    }

    fun runParetoPruneSweep() {
        viewModelScope.launch {
            val count = diagnosticController.runParetoPruneSweep()
            _lastPruneCount.value = count
        }
    }

    fun restorePrunedItem(contentId: String) {
        viewModelScope.launch {
            diagnosticController.restorePrunedItem(contentId)
        }
    }

    fun recordSlideSeen(pillar: C1Pillar, slideIndex: Int, checkpointCorrect: Boolean?) {
        viewModelScope.launch {
            diagnosticController.recordVisualSlideProgress(pillar, slideIndex, checkpointCorrect)
        }
    }

    fun rateSrsCard(card: C1VocabCard, quality: Int) {
        viewModelScope.launch {
            diagnosticController.recordSrsReview(card, quality)
        }
    }

    /** Shadowing result below the accuracy bar lands in the SRS queue (item 6). */
    fun recordPronunciationResult(line: String, accuracyPercent: Int) {
        viewModelScope.launch {
            diagnosticController.recordPronunciationReview(line, accuracyPercent)
        }
    }

    /** Phoneme-level drill state (item 3): weak words with their coaching tips.
     *  Seeded from the targeted sound catalog so drills exist from the first
     *  session, before any shadowing feedback has arrived. */
    private val _pronunciationDrills =
        kotlinx.coroutines.flow.MutableStateFlow<List<com.example.domain.engine.PronunciationDrillItem>>(
            com.example.domain.engine.PronunciationDrillEngine.catalogDrills(nowMs = System.currentTimeMillis())
        )
    val pronunciationDrills: kotlinx.coroutines.flow.StateFlow<List<com.example.domain.engine.PronunciationDrillItem>> =
        _pronunciationDrills

    fun recordWordFeedback(
        feedback: List<com.example.domain.engine.PronunciationDrillEngine.PhonemeWordFeedbackLite>
    ) {
        val now = System.currentTimeMillis()
        _pronunciationDrills.value = com.example.domain.engine.PronunciationDrillEngine.fromWordFeedback(
            wordFeedback = feedback,
            existing = _pronunciationDrills.value,
            nowMs = now
        )
    }

    fun markWordMastered(word: String, scorePercent: Int) {
        _pronunciationDrills.value = com.example.domain.engine.PronunciationDrillEngine.markMastered(
            _pronunciationDrills.value, word, scorePercent
        )
    }

    fun setStrategyMode(mode: ControllerStrategyMode) {
        viewModelScope.launch {
            diagnosticController.updateStrategyMode(mode)
        }
    }

    fun setDailyGoal(minutes: Int) {
        val selectedMinutes = minutes.coerceIn(5, 60)
        sessionDurationOverride.value = selectedMinutes
        viewModelScope.launch {
            diagnosticController.updateDailyGoal(selectedMinutes)
        }
    }

    fun startSessionWithDuration(minutes: Int, onReady: () -> Unit) {
        val selectedMinutes = minutes.coerceIn(5, 60)
        sessionDurationOverride.value = selectedMinutes
        FunnelLog.log(
            File(getApplication<Application>().filesDir, "diagnostics"),
            FunnelLog.Events.SESSION_STARTED,
            mapOf("minutes" to selectedMinutes)
        )
        viewModelScope.launch {
            // onReady must run on EVERY path out of this launch: the session screen is
            // built to render chrome over not-yet-loaded content, so a slow AI prompt
            // warm-up or its timeout must never swallow the navigation (the dead tap on
            // "Sitzung beginnen"). Failures only skip prompt pre-warming. The whole
            // warm-up lives inside one withTimeout: the first controlState.first { ... }
            // has no deadline of its own, and a stalled flow would otherwise suspend
            // here forever with the tap already dead.
            try {
                withTimeout(8_000L) {
                    diagnosticController.updateDailyGoal(selectedMinutes)
                    val currentState = controlState.first { it?.dailyGoalMinutes == selectedMinutes }
                        ?: return@withTimeout
                    val task = currentState.activeAdaptiveTask
                    val skill = C1SkillDomain.fromId(task?.skillId)
                    if (task != null && (skill == C1SkillDomain.SPEAKING || skill == C1SkillDomain.WRITING)) {
                        try {
                            if (diagnosticController.getAdaptiveTaskPrompts(task.taskId, task.stage, task.cycleNumber).size != 3) {
                                val plan = AdaptiveRemediationPlanner.toPlan(task)
                                    ?: return@withTimeout
                                prepareAdaptiveProductionTask(currentState, task, plan)
                                if (diagnosticController.getAdaptiveTaskPrompts(task.taskId, task.stage, task.cycleNumber).size != 3) {
                                    return@withTimeout
                                }
                            }
                            withTimeout(5_000L) {
                                controlState.first {
                                    it != null &&
                                        it.activeAdaptiveTask?.taskId == task.taskId &&
                                        it.activeAdaptiveProductionPrompts.size == 3
                                }
                            }
                        } catch (cancelled: CancellationException) {
                            if (cancelled is kotlinx.coroutines.TimeoutCancellationException) {
                                // Warm-up timed out — start anyway; prompts generate lazily in-session.
                            } else {
                                throw cancelled
                            }
                        }
                    }
                }
            } catch (cancelled: CancellationException) {
                if (cancelled !is kotlinx.coroutines.TimeoutCancellationException) {
                    throw cancelled
                }
                // Outer warm-up timed out — start anyway.
            } catch (warmUpFailure: Throwable) {
                // A warm-up bug must never take the start tap with it: log and
                // open the session; the in-session path regenerates lazily.
                Log.e("MainViewModel", "Session warm-up failed; starting anyway", warmUpFailure)
            } finally {
                prepareNewSession()
                onReady()
            }
        }
    }

    fun evaluateAdaptiveProductionResponse(
        task: AdaptiveLearningTaskEntity,
        prompt: AdaptiveProductionPrompt,
        response: String
    ) {
        if (response.isBlank()) {
            adaptiveProductionEvalRequestId++
            _adaptiveProductionEval.value = AdaptiveProductionEvalUiState.Error(
                prompt.promptId,
                "Bitte gib zuerst eine bewertbare Antwort ab."
            )
            return
        }
        val state = controlState.value ?: return
        val plan = AdaptiveRemediationPlanner.toPlan(task)
            ?: run {
                adaptiveProductionEvalRequestId++
                _adaptiveProductionEval.value = AdaptiveProductionEvalUiState.Error(
                    prompt.promptId,
                    "Die adaptive Aufgabe ist nicht mehr verfügbar."
                )
                return
            }
        val requestId = ++adaptiveProductionEvalRequestId
        val normalizedResponse = response.trim()
        viewModelScope.launch {
            _adaptiveProductionEval.value = AdaptiveProductionEvalUiState.Loading(prompt.promptId)
            try {
                val result = geminiService.evaluateAdaptiveProductionResponse(
                    plan = plan,
                    prompt = prompt,
                    response = normalizedResponse,
                    diagnosticBriefing = state.aiDiagnosticBriefing
                )
                result.fold(
                    onSuccess = { assessment ->
                        diagnosticController.recordAdaptiveProductionAssessment(
                            task = task,
                            prompt = prompt,
                            response = normalizedResponse,
                            assessment = assessment
                        )
                        if (requestId == adaptiveProductionEvalRequestId) {
                            _adaptiveProductionEval.value = AdaptiveProductionEvalUiState.Success(
                                prompt.promptId,
                                assessment
                            )
                        }
                    },
                    onFailure = { error ->
                        if (error is CancellationException) throw error
                        diagnosticController.enqueueOfflineProductionResponse(
                            task = task,
                            prompt = prompt,
                            response = normalizedResponse
                        )
                        if (requestId == adaptiveProductionEvalRequestId) {
                            _adaptiveProductionEval.value = AdaptiveProductionEvalUiState.Error(
                                prompt.promptId,
                                "Lokal gespeichert. Du kannst die KI-Bewertung später im Profil erneut versuchen."
                            )
                        }
                    }
                )
            } catch (cancelled: CancellationException) {
                throw cancelled
            } catch (error: Exception) {
                if (requestId == adaptiveProductionEvalRequestId) {
                    _adaptiveProductionEval.value = AdaptiveProductionEvalUiState.Error(
                        prompt.promptId,
                        error.localizedMessage ?: "Die Antwort konnte nicht bewertet oder lokal gespeichert werden."
                    )
                }
            }
        }
    }

    fun retryOfflineAssessments() {
        if (_offlineAssessmentRetrying.value) return
        _offlineAssessmentRetrying.value = true
        viewModelScope.launch {
            _offlineAssessmentQueueError.value = null
            try {
                val briefing = controlState.value?.aiDiagnosticBriefing ?: LearnerProfileDefaults.NEUTRAL
                val pending = diagnosticController.getOfflineAssessmentQueue()
                val failures = mutableListOf<String>()
                pending.forEach { item ->
                    val result = try {
                        diagnosticController.retryOfflineProductionAssessment(item.queueId, briefing)
                    } catch (cancelled: CancellationException) {
                        throw cancelled
                    } catch (error: Exception) {
                        Result.failure(error)
                    }
                    result.exceptionOrNull()?.let { error ->
                        failures += error.localizedMessage ?: "Assessment ${item.promptId} failed."
                    }
                }
                _offlineAssessmentQueueError.value = failures.takeIf { it.isNotEmpty() }
                    ?.joinToString(" · ")
            } catch (cancelled: CancellationException) {
                throw cancelled
            } catch (error: Exception) {
                _offlineAssessmentQueueError.value =
                    error.localizedMessage ?: "Pending assessments could not be retried."
            } finally {
                _offlineAssessmentRetrying.value = false
            }
        }
    }


    fun resetAdaptiveProductionEval() {
        adaptiveProductionEvalRequestId++
        _adaptiveProductionEval.value = AdaptiveProductionEvalUiState.Idle
    }

    // GAP-2 option C (29 Nov 2026): the standalone writing route picks a new
    // prompt after the previous one completes; reset the shared eval state so
    // no stale feedback leaks across prompts (evaluateWriting only resets
    // per-prompt round state, not the eval result itself).
    fun resetWritingEval() {
        writingEvalRequestId++
        _writingState.value = WritingEvalUiState.Idle
    }

    fun completeOnboarding(
        track: ContextTrack? = null,
        dailyGoalMinutes: Int
    ) {
        viewModelScope.launch { onboardingDataStore.edit { it[OnboardingPrefs.ONBOARDING_COMPLETED] = true } }
        _onboardingCompleted.value = true
        viewModelScope.launch {
            diagnosticController.updateContextTrack(track)
            diagnosticController.updateDailyGoal(dailyGoalMinutes)
        }
    }

    fun skipOnboarding() {
        viewModelScope.launch { onboardingDataStore.edit { it[OnboardingPrefs.ONBOARDING_COMPLETED] = true } }
        _onboardingCompleted.value = true
    }

    fun resetDiagnostics(reopenOnboarding: Boolean = true) {
        viewModelScope.launch {
            diagnosticController.resetDiagnosticTelemetry()
            stintOffsetFlow.value = 0
            sessionQueueOrder.value = null
            _postSessionAdaptation.value = null
            _aiOrchestrationState.value = AiOrchestrationUiState.Idle
            _situationEvalState.value = SituationEvalUiState.Idle
            _spontaneousEvalState.value = SpontaneousEvalUiState.Idle
            _writingState.value = WritingEvalUiState.Idle
            currentWritingPromptId = null
            currentWritingRevisionRound = null
            _tutorState.value = TutorStreamUiState.Idle
            _drillGenState.value = DrillGenUiState.Idle
            _lastPruneCount.value = null
            if (reopenOnboarding) {
                onboardingDataStore.edit { it[OnboardingPrefs.ONBOARDING_COMPLETED] = false }
                _onboardingCompleted.value = false
            }
        }
    }

    /**
     * Retry path for a failed AI writing evaluation: re-runs assessment on the
     * kept draft so the learner does not retype their text. No-op when there is
     * nothing to retry (e.g. process death).
     */
    fun retryLastWritingEvaluation(topic: String) {
        val draft = lastWritingDraft ?: return
        evaluateWriting(draft.first, topic.ifBlank { draft.second }, isRevision = false, previousDraft = null)
    }

    fun evaluateWriting(userText: String, topic: String, isRevision: Boolean = false, previousDraft: String? = null) {
        if (userText.isBlank()) {
            writingEvalRequestId++
            _writingState.value = WritingEvalUiState.Error("Bitte gib einen deutschen Absatz zur Diagnose ein.")
            return
        }
        val requestId = ++writingEvalRequestId
        if (currentWritingPromptId != topic) {
            currentWritingPromptId = topic
            currentWritingRevisionRound = null
        }
        lastWritingDraft = userText.trim() to topic
        val normalizedDraft = userText.trim()
        viewModelScope.launch {
            _writingState.value = WritingEvalUiState.Loading
            try {
                val adaptivePrompt = AdaptiveProductionPrompt(
                    promptId = "writing-${topic.hashCode()}",
                    promptIndex = 0,
                    skill = C1SkillDomain.WRITING,
                    titleDe = topic,
                    contextDe = topic,
                    instructionDe = "Schreibe einen C1-Text zum Thema.",
                    targetObjectiveDe = "C1-gerechter Text mit klarer Struktur und passendem Register."
                )
                if (isRevision && previousDraft != null) {
                    val previousRound = currentWritingRevisionRound
                        ?: com.example.domain.engine.WritingRevisionRound(
                            roundNumber = 1,
                            draft = previousDraft,
                            assessment = com.example.domain.model.AdaptiveProductionAssessment(
                                scorePercent = 0,
                                dimensionScores = emptyMap(),
                                feedbackDe = "",
                                nextStepDe = "",
                                evaluatorVersion = "previous-session",
                                confidence = 0f
                            ),
                            addressedPreviousFeedback = null,
                            dimensionDeltas = emptyMap(),
                            overallDelta = null
                        )
                    val result = diagnosticController.submitWritingRevision(adaptivePrompt, previousRound, normalizedDraft)
                    if (requestId != writingEvalRequestId) return@launch
                    result.fold(
                        onSuccess = { step ->
                            currentWritingRevisionRound = step.round
                            val assessment = step.round.assessment
                            _writingState.value = WritingEvalUiState.Success(
                                result = WritingDiagnosticResult(
                                    estimatedLevel = "C1 (Revision ${step.round.roundNumber})",
                                    c1Score = assessment.scorePercent,
                                    upgradedText = step.round.draft,
                                    diagnosticFeedback = assessment.feedbackDe,
                                    detectedArchetypes = emptyList(),
                                    transformations = emptyList(),
                                    dimensionScores = assessment.dimensionScores,
                                    confidence = assessment.confidence
                                ),
                                roundNumber = step.round.roundNumber,
                                isRevision = true
                            )
                        },
                        onFailure = { error ->
                            if (error is CancellationException) throw error
                            diagnosticController.recordInvalidEvaluation(
                                observationId = "writing_revision_failure_${System.currentTimeMillis()}",
                                taskType = "WRITING_REVISION",
                                itemVersion = "writing-c1-v1",
                                pillar = C1Pillar.RHETORIK,
                                promptId = topic,
                                rawFailure = error.localizedMessage ?: "AI revision assessment failed"
                            )
                            _writingState.value = WritingEvalUiState.Error(
                                error.localizedMessage ?: "Die Überarbeitung konnte gerade nicht bewertet werden.",
                                canRetry = true,
                                retryTopic = topic
                            )
                        }
                    )
                    return@launch
                }

                val result = diagnosticController.submitWritingDraft(adaptivePrompt, normalizedDraft)
                if (requestId != writingEvalRequestId) return@launch
                result.fold(
                    onSuccess = { step ->
                        currentWritingRevisionRound = step.round
                        val assessment = step.round.assessment
                        val diagnostic = WritingDiagnosticResult(
                            estimatedLevel = "C1 (Runde ${step.round.roundNumber})",
                            c1Score = assessment.scorePercent,
                            upgradedText = assessment.feedbackDe.takeIf { it.isNotBlank() } ?: normalizedDraft,
                            diagnosticFeedback = assessment.feedbackDe,
                            detectedArchetypes = emptyList(),
                            transformations = emptyList(),
                            dimensionScores = assessment.dimensionScores,
                            confidence = assessment.confidence
                        )
                        diagnosticController.recordWritingDiagnostic(diagnostic)
                        _writingState.value = WritingEvalUiState.Success(
                            result = diagnostic,
                            roundNumber = step.round.roundNumber,
                            isRevision = false
                        )
                    },
                    onFailure = { error ->
                        if (error is CancellationException) throw error
                        diagnosticController.recordInvalidEvaluation(
                            observationId = "writing_failure_${System.currentTimeMillis()}",
                            taskType = "WRITING",
                            itemVersion = "writing-c1-v1",
                            pillar = C1Pillar.RHETORIK,
                            promptId = topic,
                            rawFailure = error.localizedMessage ?: "AI assessment failed"
                        )
                        _writingState.value = WritingEvalUiState.Error(
                            error.localizedMessage ?: "Der Text konnte gerade nicht bewertet werden.",
                            canRetry = true,
                            retryTopic = topic
                        )
                    }
                )
            } catch (cancelled: CancellationException) {
                throw cancelled
            } catch (error: Exception) {
                if (requestId == writingEvalRequestId) {
                    _writingState.value = WritingEvalUiState.Error(
                        error.localizedMessage ?: "Der Text konnte gerade nicht bewertet werden.",
                        canRetry = true,
                        retryTopic = topic
                    )
                }
            }
        }
    }


    /**
     * Learner responded to the AI Coach Debrief (§7.19). The answer is persisted and
     * actually reshapes the next session: skill re-weighting, session length and
     * difficulty flow through CoachFeedbackPolicy into the stint optimizer.
     */
    fun recordCoachPlanResponse(
        accepted: Boolean,
        changes: List<String>,
        disagreement: String?,
        debrief: CoachDebrief? = _lastCoachDebrief.value
    ) {
        com.example.diagnostics.FunnelLog.log(
            java.io.File(getApplication<Application>().filesDir, "diagnostics"),
            "coach_debrief_response",
            mapOf(
                "accepted" to accepted,
                "changes" to changes.joinToString("|"),
                "disagreement" to disagreement
            )
        )
        val request = CoachFeedbackRequest(
            recordedAtMs = System.currentTimeMillis(),
            accepted = accepted,
            requestedChanges = changes,
            disagreementDe = disagreement?.takeIf { it.isNotBlank() },
            sessionId = debrief?.sessionId?.ifBlank { null }
        )
        _coachFeedbackRequests.value = _coachFeedbackRequests.value + request
        debrief?.let { _lastCoachDebrief.value = it }
        viewModelScope.launch {
            contentDataStore.edit { prefs ->
                prefs[ContentPrefs.COACH_FEEDBACK_REQUESTS] = CoachFeedbackRequest
                    .encodeAll(_coachFeedbackRequests.value)
                debrief?.let { prefs[ContentPrefs.LAST_COACH_DEBRIEF] = CoachDebriefCodec.encode(it) }
            }
        }
        if (!accepted) {
            // "Anpassen"/"Nicht einverstanden" rebuilds the next session WITHOUT
            // discarding evidence: bump the stint offset so the planner re-runs on
            // the same learner model, now including the persisted request.
            stintOffsetFlow.value += 1
        }
    }

    fun getGoetheSpeakingScenarios(): List<GoetheSpeakingScenario> =
        C1CurriculumRepository.getInstance(getApplication()).getGoetheSpeakingScenarios()

    fun getMediationScenarios(): List<MediationScenarioItem> =
        C1CurriculumRepository.getInstance(getApplication()).getMediations()

    /** AI writing feedback state (item 5). */
    private val _writingFeedbackState = kotlinx.coroutines.flow.MutableStateFlow<
        com.example.domain.engine.WritingFeedbackEngine.WritingFeedback?>(null)
    val writingFeedbackState: kotlinx.coroutines.flow.StateFlow<com.example.domain.engine.WritingFeedbackEngine.WritingFeedback?> =
        _writingFeedbackState

    private val _writingFeedbackLoading = kotlinx.coroutines.flow.MutableStateFlow(false)
    val writingFeedbackLoading: kotlinx.coroutines.flow.StateFlow<Boolean> = _writingFeedbackLoading

    /** Exam-simulation writing evaluation: same rubric, callback delivery. */
    fun evaluateExamWriting(
        taskPrompt: String,
        essay: String,
        onFeedback: (com.example.domain.engine.WritingFeedbackEngine.WritingFeedback) -> Unit
    ) {
        if (essay.isBlank()) return
        val requestId = ++examWritingRequestId
        viewModelScope.launch {
            val feedback = try {
                com.example.domain.engine.WritingFeedbackEngine.evaluate(
                    provider = com.example.ai.GeminiAIProvider(),
                    taskPrompt = taskPrompt,
                    essay = essay
                )
            } catch (cancelled: CancellationException) {
                throw cancelled
            } catch (_: Exception) {
                com.example.domain.engine.WritingFeedbackEngine.localFallback(taskPrompt, essay)
            }
            if (requestId == examWritingRequestId) onFeedback(feedback)
        }
    }

    fun evaluateWriting(taskPrompt: String, essay: String) {
        if (essay.isBlank()) {
            writingFeedbackRequestId++
            _writingFeedbackLoading.value = false
            return
        }
        val requestId = ++writingFeedbackRequestId
        viewModelScope.launch {
            _writingFeedbackLoading.value = true
            try {
                val feedback = try {
                    com.example.domain.engine.WritingFeedbackEngine.evaluate(
                        provider = com.example.ai.GeminiAIProvider(),
                        taskPrompt = taskPrompt,
                        essay = essay
                    )
                } catch (cancelled: CancellationException) {
                    throw cancelled
                } catch (_: Exception) {
                    com.example.domain.engine.WritingFeedbackEngine.localFallback(taskPrompt, essay)
                }
                if (requestId != writingFeedbackRequestId) return@launch
                _writingFeedbackState.value = feedback
                feedback.errorLabels.forEach { label ->
                    try {
                        diagnosticController.logEssayErrorLabel(label)
                    } catch (cancelled: CancellationException) {
                        throw cancelled
                    } catch (_: Exception) {
                        // Feedback remains usable when optional error-pattern logging fails.
                    }
                }
            } catch (cancelled: CancellationException) {
                throw cancelled
            } finally {
                if (requestId == writingFeedbackRequestId) _writingFeedbackLoading.value = false
            }
        }
    }

    fun coachNaturalness(utterance: String, contextDe: String) {
        if (utterance.isBlank()) {
            naturalnessCoachRequestId++
            naturalnessSaveRequestId++
            _naturalnessCoachState.value = NaturalnessCoachUiState.Error("Schreib oder sprich zuerst einen deutschen Satz.")
            return
        }
        val requestId = ++naturalnessCoachRequestId
        naturalnessSaveRequestId++
        val normalizedUtterance = utterance.trim()
        val normalizedContext = contextDe.trim()
        val state = controlState.value ?: return
        viewModelScope.launch {
            _naturalnessCoachState.value = NaturalnessCoachUiState.Loading
            try {
                val result = geminiService.coachNaturalness(
                    utterance = normalizedUtterance,
                    contextDe = normalizedContext,
                    diagnosticBriefing = state.aiDiagnosticBriefing
                )
                result.fold(
                    onSuccess = { guidance ->
                        if (requestId == naturalnessCoachRequestId) {
                            _naturalnessCoachState.value = NaturalnessCoachUiState.Success(
                                guidance = guidance,
                                utterance = normalizedUtterance,
                                contextDe = normalizedContext
                            )
                        }
                    },
                    onFailure = { error ->
                        if (error is CancellationException) throw error
                        if (requestId == naturalnessCoachRequestId) {
                            _naturalnessCoachState.value = NaturalnessCoachUiState.Error(
                                error.localizedMessage ?: "Der KI-Coach ist gerade nicht erreichbar. Versuch es gleich nochmal."
                            )
                        }
                    }
                )
            } catch (cancelled: CancellationException) {
                throw cancelled
            } catch (error: Exception) {
                if (requestId == naturalnessCoachRequestId) {
                    _naturalnessCoachState.value = NaturalnessCoachUiState.Error(
                        error.localizedMessage ?: "Der KI-Coach ist gerade nicht erreichbar. Versuch es gleich nochmal."
                    )
                }
            }
        }
    }

    /** Generate a fresh AI discussion topic; null state signals "use curated fallback". */
    fun generateDiscussionTopic(domainHintDe: String = "") {
        val state = controlState.value ?: return
        val requestId = ++discussionTopicRequestId
        viewModelScope.launch {
            try {
                val result = geminiService.generateDiscussionTopic(domainHintDe, state.aiDiagnosticBriefing)
                if (requestId == discussionTopicRequestId) _aiDiscussionTopic.value = result.getOrNull()
            } catch (cancelled: CancellationException) {
                throw cancelled
            } catch (_: Exception) {
                if (requestId == discussionTopicRequestId) _aiDiscussionTopic.value = null
            }
        }
    }

    /** Generate the next AI simulation turn; null state signals "use scripted fallback". */
    fun generateSimulationTurn(
        situationDe: String,
        personalityDe: String,
        goalDe: String,
        turnNumber: Int,
        learnerReplyDe: String
    ) {
        val state = controlState.value ?: return
        val requestId = ++simulationTurnRequestId
        viewModelScope.launch {
            try {
                val result = geminiService.generateSimulationTurn(
                    scenarioSituationDe = situationDe,
                    characterPersonalityDe = personalityDe,
                    characterGoalDe = goalDe,
                    turnNumber = turnNumber,
                    learnerReplyDe = learnerReplyDe,
                    diagnosticBriefing = state.aiDiagnosticBriefing
                )
                if (requestId == simulationTurnRequestId) _aiSimulationTurn.value = result.getOrNull()
            } catch (cancelled: CancellationException) {
                throw cancelled
            } catch (_: Exception) {
                if (requestId == simulationTurnRequestId) _aiSimulationTurn.value = null
            }
        }
    }
    fun saveNaturalnessCorrection(
        chosen: com.example.domain.engine.RegisterOption,
        originalUtterance: String
    ) {
        val current = _naturalnessCoachState.value as? NaturalnessCoachUiState.Success ?: return
        if (current.saved || current.saving || originalUtterance.isBlank()) return
        val requestId = ++naturalnessSaveRequestId
        _naturalnessCoachState.value = current.copy(saving = true, saveError = null)
        viewModelScope.launch {
            try {
                personalVocabularyRepository.saveCorrectiveExpression(
                    guidance = current.guidance,
                    chosen = chosen,
                    originalUtterance = originalUtterance.trim(),
                    situationDe = current.contextDe
                )
                if (requestId == naturalnessSaveRequestId &&
                    (_naturalnessCoachState.value as? NaturalnessCoachUiState.Success)?.utterance == current.utterance
                ) {
                    _naturalnessCoachState.value = current.copy(saved = true, saving = false, saveError = null)
                }
            } catch (cancelled: CancellationException) {
                if (requestId == naturalnessSaveRequestId) {
                    val active = _naturalnessCoachState.value as? NaturalnessCoachUiState.Success
                    if (active?.utterance == current.utterance) _naturalnessCoachState.value = active.copy(saving = false)
                }
                throw cancelled
            } catch (error: Exception) {
                if (requestId == naturalnessSaveRequestId) {
                    val active = _naturalnessCoachState.value as? NaturalnessCoachUiState.Success
                    if (active?.utterance == current.utterance) {
                        _naturalnessCoachState.value = active.copy(
                            saving = false,
                            saveError = error.localizedMessage ?: "Speichern fehlgeschlagen. Bitte erneut versuchen."
                        )
                    }
                }
            }
        }
    }

    fun resetNaturalnessCoach() {
        naturalnessCoachRequestId++
        naturalnessSaveRequestId++
        _naturalnessCoachState.value = NaturalnessCoachUiState.Idle
    }

    fun saveWritingSubmission(
        promptId: String,
        writingType: String,
        draftText: String,
        rewrittenText: String?,
        result: WritingDiagnosticResult
    ) {
        viewModelScope.launch {
            diagnosticController.saveWritingSubmission(
                promptId = promptId,
                writingType = writingType,
                draftText = draftText,
                rewrittenText = rewrittenText,
                result = result
            )
        }
    }

    fun generateAdaptiveAiDrills(targetPillar: C1Pillar? = null) {
        val state = controlState.value ?: return
        val pillar = targetPillar
            ?: state.pillarSnapshots.firstOrNull()?.pillar
            ?: state.remediationPlan?.targetPillar
        if (pillar == null) {
            drillGenerationRequestId++
            _drillGenState.value = DrillGenUiState.Error(
                "Noch kein Lernprofil vorhanden – starte zuerst eine Session."
            )
            return
        }
        val archetype = state.dominantErrorArchetype
        val requestId = ++drillGenerationRequestId
        viewModelScope.launch {
            _drillGenState.value = DrillGenUiState.Loading
            try {
                val result = geminiService.generateAdaptiveDrills(
                    diagnosticBriefing = state.aiDiagnosticBriefing,
                    targetPillar = state.remediationPlan?.targetPillar ?: pillar,
                    targetArchetype = archetype,
                    remediationPlan = state.remediationPlan
                )
                if (requestId != drillGenerationRequestId) return@launch
                result.fold(
                    onSuccess = { items ->
                        activeAiDrills = items
                        _drillGenState.value = DrillGenUiState.Success(items)
                        startArenaSession(mode = ArenaMode.AI_CUSTOM_DRILLS, customAiItems = items)
                    },
                    onFailure = { error ->
                        if (error is CancellationException) throw error
                        _drillGenState.value = DrillGenUiState.Error("Die Übungen konnten gerade nicht erstellt werden.")
                    }
                )
            } catch (cancelled: CancellationException) {
                throw cancelled
            } catch (_: Exception) {
                if (requestId == drillGenerationRequestId) {
                    _drillGenState.value = DrillGenUiState.Error("Die Übungen konnten gerade nicht erstellt werden.")
                }
            }
        }
    }
    fun recordMediaMissionCompleted(missionId: String, quizCorrect: Boolean) {
        viewModelScope.launch {
            diagnosticController.recordMediaMissionCompleted(missionId, quizCorrect)
        }
    }

    fun concludeStintAndAdapt(
        completedSectorsCount: Int,
        sessionStartedAtMs: Long,
        plannedDurationMinutes: Int
    ) {
        com.example.ui.sound.FocusStageSoundManager.play(
            com.example.ui.sound.FocusStageSoundManager.Cue.SESSION_COMPLETE
        )
        viewModelScope.launch {
            // Pillars the finished session actually drilled: they anchor the
            // "anderes Thema" demotion for tomorrow's plan (§7.19).
            val lastPillars = controlState.value?.dailySessionQueue
                ?.map { it.targetPillar }
                ?.toSet()
                ?: emptySet()
            val summary = diagnosticController.concludeDailyStintAndAdapt(
                completedSectorsCount = completedSectorsCount,
                nextStintOffset = stintOffsetFlow.value + 1,
                sessionStartedAtMs = sessionStartedAtMs,
                plannedDurationMinutes = plannedDurationMinutes,
                coachFeedbackRequests = _coachFeedbackRequests.value,
                lastSessionPillars = lastPillars
            )
            _postSessionAdaptation.value = summary
            summary.coachDebrief?.let { debrief ->
                _lastCoachDebrief.value = debrief
                contentDataStore.edit { it[ContentPrefs.LAST_COACH_DEBRIEF] = CoachDebriefCodec.encode(debrief) }
            }
        }
    }

    fun prepareNewSession() {
        resetSpontaneousEval()
        resetSituationEval()
        _postSessionAdaptation.value = null
    }

    fun advanceStintCycle() {
        resetSpontaneousEval()
        resetSituationEval()
        _postSessionAdaptation.value = null
        sessionQueueOrder.value = null
        stintOffsetFlow.update { it + 1 }
    }

    override fun onCleared() {
        stopSpeakingRecordingPlayback()
        super.onCleared()
    }

    private data class CoreTelemetryBundle(
        val pillars: List<com.example.data.local.PillarMasteryEntity>,
        val errors: List<com.example.data.local.ErrorPatternEntity>,
        val srs: List<com.example.data.local.SrsCardStateEntity>,
        val logs: List<com.example.data.local.DiagnosticSessionLogEntity>,
        val config: com.example.data.local.ControllerConfigEntity?,
        val dailyActivity: List<com.example.data.local.DailyActivityEntity> = emptyList()
    )

    private data class AdaptiveSources(
        val tasks: List<AdaptiveLearningTaskEntity>,
        val prompts: List<AdaptiveTaskPromptEntity>,
        val authenticLessons: List<com.example.data.local.AuthenticLessonEntity>,
        val authenticStages: List<com.example.data.local.AuthenticLessonStageEntity>,
        val savedWords: List<com.example.data.local.SavedWordSenseEntity>
    )

    private data class ControlStateSources(
        val core: CoreTelemetryBundle,
        val mutations: CurriculumMutationBundle,
        val unitProgress: List<com.example.data.local.RepoUnitProgressEntity>,
        val stintOffset: Int,
        val commanderConfig: CommanderOverrideConfig,
        val learningObservations: List<LearningObservationEntity>,
        val adaptiveTasks: List<AdaptiveLearningTaskEntity>,
        val adaptiveTaskPrompts: List<AdaptiveTaskPromptEntity>,
        val authenticLessons: List<com.example.data.local.AuthenticLessonEntity>,
        val authenticLessonStages: List<com.example.data.local.AuthenticLessonStageEntity>,
        val savedWords: List<com.example.data.local.SavedWordSenseEntity> = emptyList(),
        val evpmPredictions: List<ControllerDecisionRecordEntity> = emptyList(),
        val coachFeedbackRequests: List<CoachFeedbackRequest> = emptyList()
    )

    private data class CurriculumMutationBundle(
        val mistakes: List<com.example.data.local.MistakeLedgerEntity>,
        val pruned: List<com.example.data.local.PrunedContentEntity>,
        val aiSlides: List<com.example.data.local.AiGeneratedSlideEntity>,
        val aiVocab: List<com.example.data.local.AiGeneratedVocabEntity>,
        val aiQuiz: List<com.example.data.local.AiGeneratedQuizEntity>
    )
}

