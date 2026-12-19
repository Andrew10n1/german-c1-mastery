package com.example.ui

import com.example.domain.model.userFacingGerman
import com.example.ui.components.SentenceTranslationUiState
import com.example.ui.components.WordLookupUiState
import android.app.Application
import android.content.Context
import java.io.File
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
import com.example.domain.engine.CommanderOverrideConfig
import com.example.domain.engine.DailyBeatType
import com.example.domain.engine.createDiagnosticController
import com.example.domain.engine.CoachDebrief
import com.example.domain.engine.CoachDebriefCodec
import com.example.domain.engine.recordConfirmedFlashcardReview
import com.example.domain.engine.CoachFeedbackRequest
import com.example.domain.engine.CoachFeedbackPolicy
import com.example.domain.engine.LearningInsightEngine
import com.example.domain.engine.MasterControlState
import com.example.domain.engine.enrollVocabularyCards
import com.example.domain.engine.PlacementCat
import com.example.domain.engine.PlacementEngine
import com.example.domain.engine.ProgressionReportEngine
import com.example.domain.engine.ProgressionReportMapper
import com.example.domain.engine.SessionQueueEditor
import com.example.domain.engine.SessionResumePlanner
import com.example.domain.engine.ControllerDecisionEvent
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
import com.example.domain.model.VisualLessonModule
import com.example.domain.model.WritingDiagnosticResult
import com.example.domain.engine.WeeklyProgressReport
import com.example.domain.engine.DiscussionTopic
import com.example.domain.engine.SimulationTurn
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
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
import com.example.data.settings.errorJournalDataStore
import com.example.data.settings.onboardingDataStore
import com.example.data.settings.sessionProgressDataStore
import com.example.data.settings.videoPlaybackDataStore
import kotlinx.coroutines.flow.filterNotNull
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.SharedFlow
import kotlinx.coroutines.flow.asSharedFlow
import kotlinx.coroutines.channels.BufferOverflow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.debounce
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.flowOn
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import kotlinx.coroutines.withTimeoutOrNull

@HiltViewModel
class MainViewModel internal constructor(
    application: Application,
    private val database: AppDatabase,
    private val initializeBackgroundTasks: Boolean
) : AndroidViewModel(application) {

    /** Production constructor used by Hilt; background startup jobs enabled. */
    @Inject
    constructor(application: Application, database: AppDatabase) :
        this(application, database, initializeBackgroundTasks = true)

    internal val geminiService = GeminiC1Service(
        learnerProfileProvider = { promptLearnerContext() },
        feedbackInstructionProvider = { practicePreferences().feedbackInstruction() }
    )
    /**
     * 7 Dec 2026: local profile and file backup (no cloud, no account). State and SAF file I/O live in
     * [BackupController]; the data work in com.example.data.backup. See docs/design/backup-format.md.
     */
    val backup = BackupController(application, database, viewModelScope)

    /** 12 Dec 2026: grammar-pattern FSRS cards ("Grammatik fällig"), shared with the daily probe; reviews join the FSRS log. */
    private val grammarPatternStore by lazy {
        com.example.domain.engine.GrammarPatternStore(java.io.File(application.filesDir, "fsrs")) { id, t, g ->
            fsrsStore.appendReview(id, t, g)
        }
    }

    /** 12 Dec 2026: measured exercise difficulty per item group, next to the FSRS files. */
    private val itemDifficultyStore by lazy {
        com.example.domain.engine.ItemDifficultyStore(java.io.File(application.filesDir, "fsrs"))
    }

    /** 7 Dec 2026: on-device FSRS personalisation store (review log + current/previous weights). */
    private val fsrsStore by lazy {
        com.example.domain.engine.FsrsPersonalizationStore(java.io.File(application.filesDir, "fsrs"))
    }
    /** 10 Dec 2026: closed-loop planner weights (plan log + tuned weights) and leech suspensions, next to the FSRS files. */
    private val plannerTuningStore by lazy {
        com.example.domain.engine.PlannerTuningStore(java.io.File(application.filesDir, "fsrs"))
    }
    private val leechStore by lazy {
        com.example.domain.engine.LeechStore(java.io.File(application.filesDir, "fsrs"))
    }
    private val _fsrsStatus = MutableStateFlow<com.example.domain.engine.FsrsPersonalizationStatus?>(null)
    /** Learner-visible FSRS personaliser status (M3, 7 Dec 2026); null until first read. */
    val fsrsStatus: StateFlow<com.example.domain.engine.FsrsPersonalizationStatus?> = _fsrsStatus.asStateFlow()

    fun refreshFsrsStatus() {
        launchGuarded(Dispatchers.IO) { _fsrsStatus.value = fsrsStore.status() }
    }

    /** Learner reset to the standard weights; the review log is kept (see [FsrsPersonalizationStore.resetToDefaults]). */
    fun resetFsrsWeights() {
        launchGuarded(Dispatchers.IO) {
            fsrsStore.resetToDefaults()
            _fsrsStatus.value = fsrsStore.status()
        }
    }

    /** Lets the daily pass fit again after a reset. */
    fun allowFsrsFitting() {
        launchGuarded(Dispatchers.IO) {
            fsrsStore.setPaused(false)
            _fsrsStatus.value = fsrsStore.status()
        }
    }

    val diagnosticController = createDiagnosticController(
        context = application,
        geminiService = geminiService,
        learnerProfileProvider = { promptLearnerContext() },
        database = database,
        personalisationProfileProvider = { personalisationProfile.value },
        srsSchedulingConfigProvider = {
            com.example.domain.engine.SrsSchedulingConfig(
                useFsrs = com.example.domain.engine.VocabularySrsRollout.usesFsrs(cohortKeyLazy.value),
                targetRetention = _targetRetention.value,
                weights = try { fsrsStore.currentWeights() } catch (_: Exception) { com.example.domain.engine.FsrsWeights.DEFAULT },
                reviewObserver = { id, t, g ->
                    fsrsStore.appendReview(id, t, g)
                    // A lapse is the only review that can turn a card into a leech.
                    if (g == 1 && leechStore.refresh(fsrsStore.loadReviews(), t).isNotEmpty()) leechPauseRevision.update { it + 1 }
                },
                plannerWeights = try { plannerTuningStore.currentWeights() } catch (_: Exception) { com.example.domain.engine.PlannerWeights.DEFAULT },
                planObserver = { t, f -> plannerTuningStore.appendPlanThrottled(t, f) },
                suspendedCardIds = { try { leechStore.suspendedIds() } catch (_: Exception) { emptySet() } },
                // 12 Dec 2026: the "Grammatik fällig" pattern queue reaches the daily probe, and answers review it.
                dueGrammarPatternIds = {
                    try {
                        com.example.domain.engine.GrammarDueQueue.due(grammarPatternStore.load(), emptySet(), System.currentTimeMillis())
                            .map { it.pattern.id }.toSet()
                    } catch (_: Exception) { emptySet() }
                },
                itemDifficultyGroups = { try { itemDifficultyStore.load() } catch (_: Exception) { emptyMap() } },
                itemAnswerObserver = { key, expected, correct -> itemDifficultyStore.record(key, expected, correct) },
                // 14 Dec 2026: native-speed clips for the "Echtes Tempo" plan step; empty while the flag is off.
                tempoClips = {
                    if (!com.example.FeatureFlags.isEnabled(com.example.Feature.ECHTES_TEMPO_STEP)) emptyList()
                    else try {
                        com.example.ui.screens.tempoCandidates(
                            com.example.audio.NativeSpeedClipsLoader.load(application).getOrNull() ?: com.example.audio.NativeSpeedClips.EMPTY
                        )
                    } catch (_: Exception) { emptyList() }
                },
                grammarPatternObserver = { patternId, correct, t ->
                    grammarPatternStore.recordRound(
                        patternId, if (correct) 1 else 0, 1, t, _targetRetention.value,
                        try { fsrsStore.currentWeights() } catch (_: Exception) { com.example.domain.engine.FsrsWeights.DEFAULT }
                    )
                }
            )
        }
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

    private val _coachResponseWrite = MutableStateFlow<CoachResponseWriteState>(CoachResponseWriteState.Idle)
    val coachResponseWrite = _coachResponseWrite.asStateFlow()
    private val _coachHistoryRead = MutableStateFlow(CoachHistoryRead.Loading)
    internal val coachHistoryRead = _coachHistoryRead.asStateFlow()
    private val _coachPlanReceipt = MutableStateFlow<CoachPlanReceipt?>(null)
    val coachPlanReceipt = _coachPlanReceipt.asStateFlow()

    /** LearningInsightEngine output for the Fortschritt screen (wired 25 Nov 2026). */
    val learningInsights: StateFlow<LearningInsightEngine.WeeklyReport> = combine(
        learningObservations,
        diagnosticController.observeMistakeLedger()
    ) { observations, mistakes ->
        LearningInsightEngine.build(observations, mistakes)
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), LearningInsightEngine.WeeklyReport(emptyList(), true))
    // Lane P (3 Dec 2026, Instinct): resolving a DataStore file and the cohort SharedPreferences
    // touch disk (StrictMode DiskRead up to 1.4 s on the main thread at launch). They are lazy
    // and warmed on Dispatchers.IO right away, so the main thread normally finds them ready.
    private val contentDataStore by lazy { application.contentDataStore }
    private val commanderDataStore by lazy { application.commanderDataStore }
    private val onboardingDataStore by lazy { application.onboardingDataStore }
    private val sessionProgressDataStore by lazy { application.sessionProgressDataStore }
    internal val draftsDataStore by lazy { application.draftsDataStore }
    private val cohortKeyLazy = lazy { com.example.domain.engine.VocabularySrsRollout.cohortKey(application) }
    init {
        launchGuarded(Dispatchers.IO) {
            try {
                contentDataStore
                commanderDataStore
                onboardingDataStore
                sessionProgressDataStore
                draftsDataStore
                cohortKeyLazy.value
            } catch (error: CancellationException) {
                throw error
            } catch (error: Exception) {
                // Warm-up only; the first real use resolves them again.
            }
        }
        // 12 Dec 2026 (Fehlermuster): weekly snapshot of the error patterns for the insights curve.
        recordMistakeWeek()
    }

    // Lane P (3 Dec 2026, Instinct): the plan-block offset survives process death
    // within the same calendar day (stored as "date:offset"); a stale date is ignored.
    init {
        launchGuarded {
            val today = stintDayKey()
            val stored = try {
                contentDataStore.data.first()[ContentPrefs.STINT_OFFSET_V1]
            } catch (error: CancellationException) {
                throw error
            } catch (error: Exception) {
                null
            }
            val parts = stored?.split(':')
            if (parts != null && parts.size == 2 && parts[0] == today && stintOffsetFlow.value == 0) {
                parts[1].toIntOrNull()?.takeIf { it > 0 }?.let { stintOffsetFlow.value = it }
            }
            stintOffsetFlow.collect { offset ->
                try {
                    contentDataStore.edit { it[ContentPrefs.STINT_OFFSET_V1] = "${stintDayKey()}:$offset" }
                } catch (error: CancellationException) {
                    throw error
                } catch (error: Exception) {
                    // Persistence is best effort; the in-memory offset stays authoritative.
                }
            }
        }
    }

    private fun stintDayKey(): String =
        java.text.SimpleDateFormat("yyyy-MM-dd", java.util.Locale.ROOT).format(java.util.Date())
    // Compile-fix lane D (29 Nov 2026): videoPlaybackDataStore is a Context
    // extension (AppPreferenceStores.kt); the bare imported name does not
    // resolve in this ViewModel. Hold it like the sibling stores above.
    private val videoPlaybackDataStore = application.videoPlaybackDataStore
    // 12 Dec 2026: progress is kept per length (Kurz / Standard / Lang), so switching length never overwrites it.
    private val _sessionProgress = MutableStateFlow<Map<com.example.domain.engine.SessionLength, SessionResumePlanner.StoredProgress>>(emptyMap())
    internal val sessionProgress = _sessionProgress.asStateFlow()
    private val sessionPlaceWrites = SessionPlaceWrites()
    private val sessionPlaceWriter = Mutex()
    private val _sessionPlaceWriteStates = MutableStateFlow<Map<com.example.domain.engine.SessionLength, SessionPlaceWriteState>>(emptyMap())
    internal val sessionPlaceWriteStates = _sessionPlaceWriteStates.asStateFlow()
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

    /**
     * Submit the finished adaptive placement: estimate, persist starting mastery per pillar, set
     * calibrated. [state] is the replayable (seed + answers) state of [PlacementCat].
     * [excludeUnansweredSkills] (15 Dec 2026): skills the learner chose to skip (e.g. Sprechen after a mic
     * denial). Their unanswered items leave the bank for selection AND scoring, so the run can finish and the
     * skill is reported as not measured; answers already given in such a skill stay in the bank and still count.
     */
    fun submitPlacement(
        state: PlacementCat.State,
        config: PlacementCat.Config = PlacementCat.Config(),
        checkIn: Boolean = false,
        excludeUnansweredSkills: Set<PlacementEngine.PlacementSkill> = emptySet()
    ) {
        launchGuarded {
            val answeredIds = state.responses.map { it.itemId }.toSet()
            val bank = if (excludeUnansweredSkills.isEmpty()) _placementItems.value
            else _placementItems.value.filter { it.skill !in excludeUnansweredSkills || it.id in answeredIds }
            val result = PlacementCat.result(bank, state, config)
            // A Check-in only adds a point to the level history; it never rewrites the learner model or the placement flag.
            if (!checkIn) diagnosticController.applyPlacementResult(result)
            // 10 Dec 2026 (owner): a Check-in also nudges the learner model toward the measured level, damped (CheckIn.blend).
            else _checkInBlendNote.value = runCatching {
                com.example.domain.engine.CheckIn.blendSentence(diagnosticController.applyCheckInBlend(result))
            }.getOrNull()
            // 8 Dec 2026 (Verlauf): one append-only point per finished adaptive placement (never back-filled).
            result.cat?.let { cat ->
                kotlinx.coroutines.withContext(Dispatchers.IO) {
                    com.example.domain.engine.LevelHistoryStore(progressDir()).append(
                        System.currentTimeMillis(), cat.theta.toDouble(), cat.standardError.toDouble(), cat.band.labelDe, result.calibrated
                    )
                    // 12 Dec 2026 (C1-Check): per-skill estimates too, so the next check can say what moved.
                    com.example.domain.engine.CheckInSkillStore(progressDir()).append(System.currentTimeMillis(), cat.skills)
                }
            }
            _placementResult.value = result
            if (!checkIn) _placementPending.value = !result.calibrated
            if (checkIn) {
                checkInDraft = null
                checkInDraftSkipSpeaking = false
            } else {
                placementDraft = null
                placementDraftSkipSpeaking = false
            }
            persistPlacementDraft(checkIn)
        }
    }

    private fun progressDir() = com.example.domain.engine.ListeningTime.progressDir(getApplication<Application>().filesDir)

    /**
     * Appends one line per answer to the placement response log (item, answer, time, ability estimate before and after), so
     * item difficulty can be calibrated against real answers later. Fire and forget; failures are swallowed by the store.
     */
    fun logPlacementResponse(
        before: PlacementCat.State,
        after: PlacementCat.State,
        checkIn: Boolean,
        responseMs: Long,
        config: PlacementCat.Config = PlacementCat.Config()
    ) {
        val bank = _placementItems.value
        val now = System.currentTimeMillis()
        launchGuarded {
            kotlinx.coroutines.withContext(Dispatchers.IO) {
                val kind = if (checkIn) com.example.domain.engine.PlacementResponseLog.Kind.CHECK_IN
                else com.example.domain.engine.PlacementResponseLog.Kind.PLACEMENT
                com.example.domain.engine.PlacementResponseLog.entryFor(bank, before, after, kind, now, responseMs, config)
                    ?.let { com.example.domain.engine.PlacementResponseLog(progressDir()).append(it) }
            }
        }
    }

    /** Items answered in any earlier placement or check-in, read off the response log (blocking file IO: call on IO). */
    fun seenPlacementItemIds(): Set<String> =
        runCatching { com.example.domain.engine.PlacementResponseLog(progressDir()).seenItemIds() }.getOrDefault(emptySet())

    /**
     * Encoded [PlacementCat.State] of an unfinished placement. Kept here so "Später" and coming
     * back resumes in the same process; the screen additionally saves it with rememberSaveable so
     * it survives process death. Null once the placement is submitted. The Check-in has its own draft.
     */
    private var placementDraft: String? = null
    private var checkInDraft: String? = null
    // 15 Dec 2026: the "Sprechen ohne Bewertung" skip survives the same resume paths as the draft.
    private var placementDraftSkipSpeaking: Boolean = false
    private var checkInDraftSkipSpeaking: Boolean = false
    private var placementDraftsHydrated = false

    /**
     * Cold-restart resume (15 Dec 2026, integrator requirement): the draft AND the skip flag persist in
     * [com.example.domain.engine.PlacementDraftStore] (filesDir/progress/placement_draft.tsv), not only in
     * memory and rememberSaveable. Hydrated lazily on first access.
     */
    private fun hydratePlacementDrafts() {
        if (placementDraftsHydrated) return
        placementDraftsHydrated = true
        runCatching {
            val store = com.example.domain.engine.PlacementDraftStore(progressDir())
            store.load(com.example.domain.engine.PlacementDraftStore.Kind.PLACEMENT)?.let {
                placementDraft = it.encodedState
                placementDraftSkipSpeaking = it.skipSpeaking
            }
            store.load(com.example.domain.engine.PlacementDraftStore.Kind.CHECK_IN)?.let {
                checkInDraft = it.encodedState
                checkInDraftSkipSpeaking = it.skipSpeaking
            }
        }
    }

    /** Persist the current draft + skip flag for one kind (small file write off the main thread). */
    private fun persistPlacementDraft(checkIn: Boolean) {
        val encoded = if (checkIn) checkInDraft else placementDraft
        val skip = if (checkIn) checkInDraftSkipSpeaking else placementDraftSkipSpeaking
        launchGuarded {
            kotlinx.coroutines.withContext(Dispatchers.IO) {
                val kind = if (checkIn) com.example.domain.engine.PlacementDraftStore.Kind.CHECK_IN
                else com.example.domain.engine.PlacementDraftStore.Kind.PLACEMENT
                com.example.domain.engine.PlacementDraftStore(progressDir()).save(
                    kind,
                    encoded?.let { com.example.domain.engine.PlacementDraftStore.Draft(it, skip) }
                )
            }
        }
    }

    fun placementDraft(checkIn: Boolean = false): String? {
        hydratePlacementDrafts()
        return if (checkIn) checkInDraft else placementDraft
    }
    fun placementDraftSkipSpeaking(checkIn: Boolean = false): Boolean {
        hydratePlacementDrafts()
        return if (checkIn) checkInDraftSkipSpeaking else placementDraftSkipSpeaking
    }
    fun savePlacementSkipSpeaking(skip: Boolean, checkIn: Boolean = false) {
        if (checkIn) checkInDraftSkipSpeaking = skip else placementDraftSkipSpeaking = skip
        persistPlacementDraft(checkIn)
    }
    fun savePlacementDraft(encoded: String?, checkIn: Boolean = false) {
        if (checkIn) checkInDraft = encoded else placementDraft = encoded
        persistPlacementDraft(checkIn)
    }

    private val _checkInBlendNote = MutableStateFlow<String?>(null)
    /** One sentence on what the last Check-in moved in the learner model; null until a Check-in finishes. */
    val checkInBlendNote: StateFlow<String?> = _checkInBlendNote.asStateFlow()

    /** Forget the shown result so a retake starts at question 1 instead of on the old result. */
    fun clearPlacementResult() { _placementResult.value = null; _checkInBlendNote.value = null }

    init {
        launchGuarded {
            _placementPending.value = diagnosticController.isPlacementPending()
            _placementItems.value = runCatching {
                val bank = com.example.data.curriculum.PlacementBankLoader.load(getApplication())
                // Scored placement (15 Dec 2026): Sprechen items need STRICT on-device speech recognition (the
                // same check the flow and the recogniser use). The regular service would break the "recording
                // stays on the device" promise, so without on-device recognition the skill is dropped from the
                // bank and honestly reported as not measured. No fallback to the regular service.
                if (com.example.audio.isOnDeviceGermanRecognitionAvailable(getApplication())) bank
                else bank.filter { it.skill != PlacementEngine.PlacementSkill.SPRECHEN }
            }.getOrDefault(emptyList())
        }
        launchGuarded {
            diagnosticController.observeEvpmPredictions().collect { evpmPredictionState.value = it }
        }
        launchGuarded {
            _storyArcStates.value = diagnosticController.storyArcStates()
        }
        // Word-lookup TTS: app-scoped so any screen's word sheet can speak.
        attachWordTts(com.example.audio.DialogueTtsController(getApplication<Application>()))
    }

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
        var launcherIconRestored = false
        // Bug-scan fix E-P1-4 (29 Nov 2026): the startup reminder reconcile
        // used to read _remindersEnabled before this collector ever ran.
        var reminderScheduleReconciled = false
        launchGuarded {
            contentDataStore.data.catch { error ->
                _coachHistoryRead.value = CoachHistoryRead.Failed
                throw error
            }.collect { prefs ->
                _contentInterests.value = prefs[ContentPrefs.INTEREST_TOPICS].orEmpty().toSet()
                _contentFields.value = prefs[ContentPrefs.FACHGEBIETE].orEmpty().toSet()
                _examEpochDay.value = prefs[ContentPrefs.EXAM_EPOCH_DAY]
                _appTextScale.value = (prefs[ContentPrefs.APP_TEXT_SCALE] ?: 1f).coerceIn(0.85f, 1.4f)
                _dialTickSound.value = prefs[ContentPrefs.DIAL_TICK_SOUND] ?: false
                _lastFieldSuggestion.value = prefs[ContentPrefs.FIELD_SUGGESTED_EPOCH_DAY] ?: -1L
                _styleWeights.value = parseWeights(prefs[ContentPrefs.SPRACHSTIL_WEIGHTS].orEmpty())
                _fieldWeights.value = prefs[ContentPrefs.FACHGEBIET_WEIGHTS].orEmpty().mapNotNull { e ->
                    val i = e.lastIndexOf(':')
                    if (i <= 0) null else e.substring(0, i) to (e.substring(i + 1).toIntOrNull()?.coerceIn(0, 100) ?: return@mapNotNull null)
                }.toMap()
                _learnerProfile.value = LearnerProfileDefaults.normalize(
                    prefs[ContentPrefs.LEARNER_PROFILE] ?: LearnerProfileDefaults.NEUTRAL
                )
                _feedbackIntensity.value = prefs[ContentPrefs.FEEDBACK_INTENSITY] ?: "Ausgewogen"
                _speakingIntensity.value = prefs[ContentPrefs.SPEAKING_INTENSITY] ?: "Ausgewogen"
                _reviewFrequencyDays.value = prefs[ContentPrefs.REVIEW_FREQUENCY_DAYS] ?: 1
                _targetRetention.value = prefs[ContentPrefs.TARGET_RETENTION] ?: 0.90f
                _preferredFormats.value =
                    prefs[ContentPrefs.PREFERRED_FORMATS] ?: setOf("Story", "Infografik", "Medien")
                _themeMode.value = com.example.ui.theme.ThemeMode.fromId(prefs[ContentPrefs.THEME_MODE])
                _saveRecordingsLocally.value = prefs[ContentPrefs.SAVE_RECORDINGS_LOCALLY] ?: true
                _voiceRecordingConsent.value = prefs[ContentPrefs.VOICE_RECORDING_CONSENT] ?: false
                _remindersEnabled.value = prefs[ContentPrefs.REMINDERS_ENABLED] ?: false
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
                receiveCoachHistory(prefs)
                // The themed launcher icons are retired: once per start, make sure the standard
                // alias is the enabled one (repairs installs that had switched to a themed icon).
                if (!launcherIconRestored) {
                    launcherIconRestored = true
                    com.example.ui.theme.LauncherIconRestore.restoreStandard(getApplication())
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
        launchGuarded {
            commanderDataStore.data.collect { prefs -> _commanderConfig.value = commanderConfigFrom(prefs) }
        }
        launchGuarded {
            onboardingDataStore.data.collect { prefs ->
                _onboardingCompleted.value = prefs[OnboardingPrefs.ONBOARDING_COMPLETED] ?: false
            }
        }
        launchGuarded {
            sessionProgressDataStore.data.collect { prefs ->
                val observed = com.example.domain.engine.SessionLength.entries.associateWith { length ->
                    val suffix = SessionResumePlanner.storageSuffix(length)
                    SessionResumePlanner.StoredProgress(
                        epochDay = prefs[SessionProgressPrefs.epochDay(suffix)] ?: -1L,
                        queueSignature = prefs[SessionProgressPrefs.queueSignature(suffix)] ?: "",
                        completedBeatIds = prefs[SessionProgressPrefs.completedBeatIds(suffix)].orEmpty().toSet(),
                        skippedBeatIds = prefs[SessionProgressPrefs.skippedBeatIds(suffix)].orEmpty().toSet(),
                        startedAtMs = prefs[SessionProgressPrefs.startedAt(suffix)] ?: 0L
                    )
                }
                sessionPlaceWrites.observe(observed)
                publishSessionPlace()
            }
        }
    }

    private val _onboardingCompleted = MutableStateFlow(false)
    val onboardingCompleted: StateFlow<Boolean> = _onboardingCompleted.asStateFlow()

    internal val sessionDurationOverride = MutableStateFlow<Int?>(null)
    // 8 Dec 2026 (Heute as one daily path): "5 Min" / "Standard" / "Lang". Persisted in its own tiny prefs file
    // (device-local, outside the backup; see SessionLengthPrefs). Applied to the optimizer's queue below.
    private val _sessionLength = MutableStateFlow(com.example.ui.screens.SessionLengthPrefs.load(application))
    val sessionLength: StateFlow<com.example.domain.engine.SessionLength> = _sessionLength.asStateFlow()
    private val _sessionLengthNote = MutableStateFlow<String?>(null)
    val sessionLengthNote: StateFlow<String?> = _sessionLengthNote.asStateFlow()

    fun setSessionLength(length: com.example.domain.engine.SessionLength) {
        if (_sessionLength.value == length) return
        _sessionLength.value = length
        com.example.ui.screens.SessionLengthPrefs.save(getApplication(), length)
    }
    // One-session edit, held in memory as types, not persisted exercise or prompt snapshots.
    private val sessionQueueOrder = MutableStateFlow<List<DailyBeatType>?>(null)
    private val _contentInterests = MutableStateFlow(emptySet<String>())
    val contentInterests: StateFlow<Set<String>> = _contentInterests.asStateFlow()

    // Fachgebiete (3 Dec 2026, Instinct): multi-select, stored like interests. Their topics are
    // merged into [effectiveInterests], which every content ranking reads.
    private val _contentFields = MutableStateFlow(emptySet<String>())
    val contentFields: StateFlow<Set<String>> = _contentFields.asStateFlow()

    // Weight per selected field, 0-100 (default 50). Read by the Profil mixer and the picker
    // dial: toggleContentField adds or removes a field, setContentFieldWeight moves its fader.
    private val _fieldWeights = MutableStateFlow(emptyMap<String, Int>())
    val contentFieldWeights: StateFlow<Map<String, Int>> = _fieldWeights.asStateFlow()

    // Sprachstil (Standard / Umgangssprache), multi-select with weights; none chosen = Standard.
    private val _styleWeights = MutableStateFlow(emptyMap<String, Int>())
    val styleWeights: StateFlow<Map<String, Int>> = _styleWeights.asStateFlow()

    private fun parseWeights(raw: Set<String>): Map<String, Int> = raw.mapNotNull { e ->
        val i = e.lastIndexOf(':')
        val w = if (i > 0) e.substring(i + 1).toIntOrNull() else null
        if (w == null) null else e.substring(0, i) to w.coerceIn(0, 100)
    }.toMap()

    // First-run setup stores (3 Dec 2026, Instinct): exam date, app-wide text scale, dial tick sound.
    private val _examEpochDay = MutableStateFlow<Long?>(null)
    /** Exam date as epoch day, null = not set. */
    val examEpochDay: StateFlow<Long?> = _examEpochDay.asStateFlow()
    fun setExamEpochDay(day: Long?) {
        _examEpochDay.value = day
        launchGuarded {
            contentDataStore.edit { if (day == null) it.remove(ContentPrefs.EXAM_EPOCH_DAY) else it[ContentPrefs.EXAM_EPOCH_DAY] = day }
        }
    }

    private val _appTextScale = MutableStateFlow(1f)
    /** App-wide text size scale, 0.85-1.4, default 1.0. */
    val appTextScale: StateFlow<Float> = _appTextScale.asStateFlow()
    fun setAppTextScale(scale: Float) {
        val v = scale.coerceIn(0.85f, 1.4f)
        _appTextScale.value = v
        launchGuarded { contentDataStore.edit { it[ContentPrefs.APP_TEXT_SCALE] = v } }
    }

    private val _dialTickSound = MutableStateFlow(false)
    /** Dial tick sound, default off. The UI must also respect the silent switch. */
    val dialTickSound: StateFlow<Boolean> = _dialTickSound.asStateFlow()
    fun setDialTickSound(enabled: Boolean) {
        _dialTickSound.value = enabled
        launchGuarded { contentDataStore.edit { it[ContentPrefs.DIAL_TICK_SOUND] = enabled } }
    }

    private val _lastFieldSuggestion = MutableStateFlow(-1L)

    /** The field to suggest on Heute today (every 14 days), or null. Not a notification. */
    val fieldSuggestion: StateFlow<com.example.data.resource.Fachgebiet?> =
        combine(_contentFields, _lastFieldSuggestion) { f, last ->
            com.example.data.resource.PersonalisationProfile.suggestField(f, last, todayEpochDay())
        }.stateIn(viewModelScope, SharingStarted.Eagerly, null)

    /** Call when the card is shown or dismissed; starts the next 14 days. */
    fun markFieldSuggestionShown() {
        val day = todayEpochDay()
        _lastFieldSuggestion.value = day
        launchGuarded { contentDataStore.edit { it[ContentPrefs.FIELD_SUGGESTED_EPOCH_DAY] = day } }
    }

    fun setStyleWeight(styleId: String, percent: Int) {
        val weights = _styleWeights.value + (styleId to percent.coerceIn(0, 100))
        _styleWeights.value = weights
        launchGuarded {
            contentDataStore.edit { it[ContentPrefs.SPRACHSTIL_WEIGHTS] = weights.map { (k, v) -> "$k:$v" }.toSet() }
        }
    }

    /** "Heute anders": one-day field mix; held in memory with its date, never written to the profile. */
    private data class DayOverride(val epochDay: Long, val fields: Map<String, Int>)
    private val _dayOverride = MutableStateFlow<DayOverride?>(null)
    val dayOverrideActive: StateFlow<Boolean> = _dayOverride.map { it != null && it.epochDay == todayEpochDay() }
        .stateIn(viewModelScope, SharingStarted.Eagerly, false)
    // Bug sweep 12 Dec 2026: was java.time.LocalDate (API 26; crashed on Android 7.x). Same local epoch day.
    private fun todayEpochDay(): Long = localEpochDay()

    /** Start today's override with these fields (weights 0-100). Pass an empty map to clear it. */
    fun setDayOverride(fields: Map<String, Int>) {
        _dayOverride.value = if (fields.isEmpty()) null else DayOverride(todayEpochDay(), fields)
    }
    fun clearDayOverride() { _dayOverride.value = null }

    /** The personalisation spine: every consumer reads this one value. */
    val personalisationProfile: StateFlow<com.example.data.resource.PersonalisationProfile> =
        combine(_contentInterests, _contentFields, _fieldWeights, _styleWeights, _dayOverride) { i, f, fw, sw, ov ->
            val today = ov?.takeIf { it.epochDay == todayEpochDay() }
            com.example.data.resource.PersonalisationProfile(
                fields = today?.fields ?: f.associateWith { fw[it] ?: 50 },
                interests = i,
                styles = sw
            )
        }.stateIn(viewModelScope, SharingStarted.Eagerly, com.example.data.resource.PersonalisationProfile())
    val effectiveInterests: StateFlow<Set<String>> = combine(_contentInterests, _contentFields) { i, f ->
        com.example.data.resource.Fachgebiet.effectiveInterests(i, f)
    }.stateIn(viewModelScope, SharingStarted.Eagerly, emptySet())
    private fun effectiveNow(): Set<String> =
        com.example.data.resource.Fachgebiet.effectiveInterests(_contentInterests.value, _contentFields.value)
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
        preferredFormats = _preferredFormats.value,
        targetRetention = _targetRetention.value
    )

    private val practicePreferencesRevision = MutableStateFlow(0)

    fun setFeedbackIntensity(intensity: String) {
        _feedbackIntensity.value = intensity
        launchGuarded { contentDataStore.edit { it[ContentPrefs.FEEDBACK_INTENSITY] = intensity } }
        practicePreferencesRevision.value++
    }

    private val _speakingIntensity = MutableStateFlow("Ausgewogen")
    val speakingIntensity: StateFlow<String> = _speakingIntensity.asStateFlow()

    fun setSpeakingIntensity(intensity: String) {
        _speakingIntensity.value = intensity
        launchGuarded { contentDataStore.edit { it[ContentPrefs.SPEAKING_INTENSITY] = intensity } }
        practicePreferencesRevision.value++
    }

    private val _reviewFrequencyDays = MutableStateFlow(1)
    val reviewFrequencyDays: StateFlow<Int> = _reviewFrequencyDays.asStateFlow()

    // 3 Dec 2026, Instinct: learner's target memory retention for FSRS review
    // timing. Lower values space reviews wider (less daily load, same session
    // length); higher values review sooner.
    private val _targetRetention = MutableStateFlow(0.90f)
    val targetRetention: StateFlow<Float> = _targetRetention.asStateFlow()

    fun setTargetRetention(retention: Float) {
        val clamped = retention.coerceIn(0.72f, 0.97f)
        _targetRetention.value = clamped
        launchGuarded { contentDataStore.edit { it[ContentPrefs.TARGET_RETENTION] = clamped } }
        practicePreferencesRevision.value++
    }

    fun setReviewFrequencyDays(days: Int) {
        _reviewFrequencyDays.value = days
        launchGuarded { contentDataStore.edit { it[ContentPrefs.REVIEW_FREQUENCY_DAYS] = days } }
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
        launchGuarded { contentDataStore.edit { it[ContentPrefs.PREFERRED_FORMATS] = updated } }
        practicePreferencesRevision.value++
    }

    private val _saveRecordingsLocally = MutableStateFlow(true)
    val saveRecordingsLocally: StateFlow<Boolean> = _saveRecordingsLocally.asStateFlow()

    fun setSaveRecordingsLocally(enabled: Boolean) {
        _saveRecordingsLocally.value = enabled
        launchGuarded { contentDataStore.edit { it[ContentPrefs.SAVE_RECORDINGS_LOCALLY] = enabled } }
    }

    // §38 privacy: explicit, revocable consent for voice recording (separate from
    // the OS microphone permission, which is a system-level gate).
    private val _voiceRecordingConsent = MutableStateFlow(false)
    val voiceRecordingConsent: StateFlow<Boolean> = _voiceRecordingConsent.asStateFlow()

    fun setVoiceRecordingConsent(granted: Boolean) {
        _voiceRecordingConsent.value = granted
        launchGuarded { contentDataStore.edit { it[ContentPrefs.VOICE_RECORDING_CONSENT] = granted } }
    }

    private val _remindersEnabled = MutableStateFlow(false)
    val remindersEnabled: StateFlow<Boolean> = _remindersEnabled.asStateFlow()

    private val _reminderHour = MutableStateFlow(19)
    val reminderHour: StateFlow<Int> = _reminderHour.asStateFlow()

    private val _quietHoursStart = MutableStateFlow(22)
    val quietHoursStart: StateFlow<Int> = _quietHoursStart.asStateFlow()

    private val _quietHoursEnd = MutableStateFlow(7)
    val quietHoursEnd: StateFlow<Int> = _quietHoursEnd.asStateFlow()

    fun setRemindersEnabled(enabled: Boolean) {
        _remindersEnabled.value = enabled
        launchGuarded { contentDataStore.edit { it[ContentPrefs.REMINDERS_ENABLED] = enabled } }
        updateReminderSchedule()
    }

    fun setReminderHour(hour: Int) {
        _reminderHour.value = hour
        launchGuarded { contentDataStore.edit { it[ContentPrefs.REMINDER_HOUR] = hour } }
        updateReminderSchedule()
    }

    fun setQuietHours(start: Int, end: Int) {
        _quietHoursStart.value = start
        _quietHoursEnd.value = end
        launchGuarded {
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
            // No silent Whisper download (owner decision, 14 Dec 2026): the Profil button enqueues it on a tap.
            com.example.work.FsrsPersonalizationWorker.enqueue(getApplication())
            com.example.work.AutoBackupWorker.enqueue(getApplication())
            com.example.work.ResourceHarvestWorker.enqueue(getApplication())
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
            // Bug sweep 12 Dec 2026 (BA-22): the plan rebuild is heavy; every 60 s it re-ran the whole controller
            // while the app was open. Real changes (answers, saved words) already emit through Room; the tick only
            // has to catch time passing (cards falling due, the day rolling over), so five minutes is enough.
            flow {
                while (true) {
                    emit(Unit)
                    delay(300_000L)
                }
            },
            combine(diagnosticController.observeSavedWords(), coachFeedbackRequests) { words, replies -> words to replies }
        ) { tasks, prompts, authentic, _, (saved, replies) ->
            AdaptiveSources(tasks, prompts, authentic.first, authentic.second, saved.map { it.word }, replies)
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
            coachFeedbackRequests = adaptiveData.replies
        )
    }

    // Room re-emits on any table write and several tables change together after one answer.
    // Collapse those bursts so buildMasterControlState,
    // a heavy function, runs once per burst instead of once per table.
    @OptIn(kotlinx.coroutines.FlowPreview::class)
    private val debouncedControlStateSources = controlStateSources
        .debounce(120L)

    // Bug sweep 12 Dec 2026: beats seen in this process, by id, so a started session can keep its queue when a rebuild
    // after an answer renames or drops one of its beats (see SessionResumePlanner.pinnedQueue).
    private val knownSessionBeats = java.util.concurrent.ConcurrentHashMap<String, com.example.domain.engine.DailySessionBeat>()

    private data class GrammarStintPin(
        val day: String,
        val offset: Int,
        val length: com.example.domain.engine.SessionLength,
        val queue: List<com.example.domain.engine.DailySessionBeat>,
        val modules: List<com.example.domain.engine.PrioritizedModule>
    )

    private val grammarStintPin = MutableStateFlow<GrammarStintPin?>(null)
    private val leechPauseRevision = MutableStateFlow(0)

    /** Refresh projected vocabulary after a pause ends, without moving an active daily checkpoint. */
    fun onVocabularyPauseEnded() { leechPauseRevision.update { it + 1 } }

    private fun rememberSessionBeats(vararg lists: List<com.example.domain.engine.DailySessionBeat>) {
        if (knownSessionBeats.size > 400) knownSessionBeats.clear()
        for (list in lists) for (beat in list) knownSessionBeats[beat.id] = beat
    }

    val controlState: StateFlow<MasterControlState?> = combine(
        debouncedControlStateSources,
        sessionDurationOverride,
        sessionQueueOrder,
        // _sessionProgress is a source so the queue is pinned as soon as the first beat of the day is recorded.
        combine(practicePreferencesRevision, _sessionLength, _sessionProgress, grammarStintPin, leechPauseRevision) { _, length, _, pin, _ -> length to pin },
        combine(_contentInterests, _contentFields, _fieldWeights, _styleWeights) { i, f, w, sw ->
            com.example.data.resource.PersonalisationProfile(
                fields = f.associateWith { w[it] ?: 50 },
                interests = i,
                styles = sw
            )
        }
    ) { sources, durationOverride, manualOrder, (lengthChoice, checkpointPin), profile ->
        val interests = profile.effectiveInterests()
        // Track rotation repeats each field's tracks by weight (one slot per 25 points), so a
        // 75/25 mix spends three of four stints on the heavier field.
        val fieldTrackIds = com.example.data.resource.Fachgebiet.selected(profile.fieldIds)
            .flatMap { f -> List(((profile.fields[f.id] ?: 50)).div(25).coerceAtLeast(1)) { f.contextTrackIds }.flatten() }
        val core = sources.core
        val mut = sources.mutations
        val planned = if (core.pillars.isEmpty()) null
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
            coachFeedbackRequests = sources.coachFeedbackRequests,
            fieldTrackIds = fieldTrackIds,
            personalisationProfile = profile
        ).let { state ->
            val withSavedGlow = state.copy(
                savedVocabularyWords = sources.savedWords.map { it.word }.filter { it.isNotBlank() }.distinct(),
                dailyStintOffset = sources.stintOffset
            )
            // A recorded answer can reorder the optimizer's candidates and even replace a
            // beat with the same id. Leave the chosen exercise and feedback intact until the stint advances.
            val fixed = checkpointPin?.takeIf {
                it.day == stintDayKey() && it.offset == sources.stintOffset && it.length == lengthChoice
            }
            if (fixed != null) {
                withSavedGlow.copy(dailySessionQueue = fixed.queue, orderedModules = fixed.modules)
            } else if (manualOrder == null) {
                val ordered = practicePreferences().orderOptionalPractice(withSavedGlow.dailySessionQueue)
                // 8 Dec 2026: trim or extend with the optimizer's own candidates; never adds a beat type.
                val lengthPlan = com.example.domain.engine.SessionLengthPlanner.plan(
                    lengthChoice, ordered, withSavedGlow.availableSessionBeats
                )
                _sessionLengthNote.value = lengthPlan.noteDe
                // Bug sweep 12 Dec 2026: once today's session has progress, keep its queue (ids and order) stable;
                // a rebuild after an answer used to rename beats and send the learner back to the first one.
                rememberSessionBeats(lengthPlan.beats, withSavedGlow.availableSessionBeats)
                val pinned = SessionResumePlanner.pinnedQueue(
                    stored = SessionResumePlanner.forLength(_sessionProgress.value, lengthChoice),
                    live = lengthPlan.beats,
                    known = knownSessionBeats,
                    todayEpochDay = localEpochDay()
                )
                withSavedGlow.copy(dailySessionQueue = pinned ?: lengthPlan.beats)
            } else {
                // A hand-edited queue wins over the length choice.
                _sessionLengthNote.value = null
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
                            titleDe = "Sitzung manuell bearbeitet",
                            detailDe = "Reihenfolge und Auswahl gelten für die nächste Sitzung; verfügbare Inhalte bleiben dynamisch.",
                            metricBadge = "${queue.size} Schritte",
                            isOverride = true
                        )
                    ) + withSavedGlow.decisionFeed.drop(1)
                )
            }
        }
        _coachPlanReceipt.value = planned?.let { CoachPlanReceipt(it, sources.coachFeedbackRequests) }
        planned
    }.flowOn(Dispatchers.Default)
        .stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5_000),
        initialValue = null
    )

    internal val _arenaState = MutableStateFlow(ArenaUiState())
    val arenaState: StateFlow<ArenaUiState> = _arenaState.asStateFlow()

    internal val _writingState = MutableStateFlow<WritingEvalUiState>(WritingEvalUiState.Idle)
    val writingState: StateFlow<WritingEvalUiState> = _writingState.asStateFlow()
    internal val writingAttempts = WritingAttemptLifecycle()
    internal var lastWritingSuccess: WritingEvalUiState.Success? = null
    private var writingEvaluationJob: kotlinx.coroutines.Job? = null

    internal val _naturalnessCoachState = MutableStateFlow<NaturalnessCoachUiState>(NaturalnessCoachUiState.Idle)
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
            cohortKeyProvider = { cohortKeyLazy.value }
        )

    private val _wordLookupState = MutableStateFlow<WordLookupUiState>(WordLookupUiState.Idle)
    val wordLookupState: StateFlow<WordLookupUiState> = _wordLookupState.asStateFlow()

    /** Personal saved-word senses (separate from C1 grammar pillar cards; saving creates no mastery). */
    val savedWords: StateFlow<List<SavedWordReviewItem>> =
        personalVocabularyRepository.words
            .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), emptyList())

    /** Authentic lesson stages, read-only; the Wochen-Brief sums real completed-stage minutes (Lane H, 3 Dec 2026, Instinct). */
    val authenticLessonStages: StateFlow<List<com.example.data.local.AuthenticLessonStageEntity>> =
        (diagnosticController.authenticLessonStages ?: kotlinx.coroutines.flow.flowOf(emptyList()))
            .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), emptyList())

    // Save failures used to vanish in empty catch blocks. They are logged and surfaced once as a
    // short German line that MainActivity shows in a snackbar.
    private val _userMessages = MutableSharedFlow<String>(
        extraBufferCapacity = 8,
        onBufferOverflow = BufferOverflow.DROP_OLDEST
    )
    val userMessages: SharedFlow<String> = _userMessages.asSharedFlow()

    internal fun reportFailure(what: String, userText: String, error: Throwable) {
        android.util.Log.w("MainViewModel", what + " failed", error)
        com.example.diagnostics.ErrorLog.record("MainViewModel", what + " failed", error)
        _userMessages.tryEmit(userText)
    }

    fun reviewSavedWord(id: String, quality: Int) {
        launchGuarded {
            try {
                personalVocabularyRepository.review(id, quality.coerceIn(1, 4))
            } catch (error: CancellationException) {
                throw error
            } catch (error: Exception) {
                reportFailure("reviewSavedWord", "Das hat gerade nicht geklappt. Versuch es gleich nochmal.", error)
            }
        }
    }

    fun removeSavedWord(id: String) {
        launchGuarded {
            try {
                personalVocabularyRepository.remove(id)
            } catch (error: CancellationException) {
                throw error
            } catch (error: Exception) {
                reportFailure("removeSavedWord", "Das hat gerade nicht geklappt. Versuch es gleich nochmal.", error)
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
        launchGuarded {
            val result = try {
                val dao = com.example.data.local.AppDatabase.getInstance(getApplication()).cachedArticleDao()
                com.example.data.resource.NativeArticleRepository.loadWithCache(resource, dao)
            } catch (error: CancellationException) {
                throw error
            } catch (error: Exception) {
                Result.failure(error)
            }
            if (requestId != articleRequestId) return@launchGuarded
            _articleReaderState.value = result.fold(
                onSuccess = { (article, fromCache) ->
                    // Only a successfully loaded publisher article is ingested.
                    // The ContentAssetStore reads the cached body; metadata-only
                    // feed entries never get a fabricated word count or context.
                    launchGuarded(Dispatchers.IO) {
                        runCatching { diagnosticController.recordArticleResourceOpened(resource) }
                    }
                    ArticleReaderUiState.Ready(article, resource, fromCache, highlightSentence)
                },
                onFailure = {
                    ArticleReaderUiState.Failed(
                        it.userFacingGerman("Das hat gerade nicht geklappt. Versuch es gleich nochmal."),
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
        launchGuarded {
            val result = try {
                personalVocabularyRepository.lookup(word, sentence, sourceTitle, sourceUrl)
            } catch (error: CancellationException) {
                throw error
            } catch (error: Exception) {
                Result.failure(error)
            }
            if (requestId != wordLookupRequestId) return@launchGuarded
            _wordLookupState.value = result.fold(
                onSuccess = { WordLookupUiState.Ready(word, sentence, it) },
                onFailure = {
                    WordLookupUiState.Failed(
                        word,
                        it.userFacingGerman("Für dieses Wort fehlt Kontext. Tippe ein Wort in einem vollständigen Satz an.")
                    )
                }
            )
        }
    }

    fun saveTappedWord() {
        val current = _wordLookupState.value as? WordLookupUiState.Ready ?: return
        if (current.saved) return
        val requestId = wordLookupRequestId
        launchGuarded {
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
                            error.userFacingGerman("Das hat gerade nicht geklappt. Versuch es gleich nochmal.")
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
        launchGuarded {
            val result = try {
                sentenceTranslator.translate(sentence)
            } catch (error: CancellationException) {
                throw error
            } catch (error: Exception) {
                Result.failure(error)
            }
            if (requestId != sentenceTranslationRequestId) return@launchGuarded
            lastTranslatedSentence = sentence
            _sentenceTranslationState.value = result.fold(
                onSuccess = { SentenceTranslationUiState.Ready(sentence, it) },
                onFailure = {
                    SentenceTranslationUiState.Failed(
                        sentence,
                        it.userFacingGerman("Das hat gerade nicht geklappt. Versuch es gleich nochmal.")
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
        launchGuarded {
            try {
                diagnosticController.beginAuthenticLessonStage(lessonId, stageId)
            } catch (error: CancellationException) {
                throw error
            } catch (error: Exception) {
                // Best-effort; assessment still records evidence. Logged, not shown.
                android.util.Log.w("MainViewModel", "beginAuthenticLessonStage failed", error)
                com.example.diagnostics.ErrorLog.record("MainViewModel", "beginAuthenticLessonStage failed", error)
            }
        }
    }

    fun completeAuthenticLessonPreparation(lessonId: String, stageId: String) {
        val requestId = ++authenticAssessmentRequestId
        launchGuarded {
            _authenticAssessmentState.value = AuthenticAssessmentUiState.Loading(stageId)
            val completed = try {
                diagnosticController.completeAuthenticLessonPreparation(lessonId, stageId)
            } catch (error: CancellationException) {
                throw error
            } catch (_: Exception) {
                false
            }
            if (requestId != authenticAssessmentRequestId) return@launchGuarded
            _authenticAssessmentState.value = if (completed) AuthenticAssessmentUiState.PreparationComplete(stageId)
                else AuthenticAssessmentUiState.Error(stageId, "Der Schritt konnte nicht gespeichert werden. Versuch es noch einmal.")
        }
    }

    fun submitAuthenticLessonStage(lessonId: String, stageId: String, response: String) {
        if (response.isBlank()) {
            _authenticAssessmentState.value = AuthenticAssessmentUiState.Error(stageId, "Bitte gib zuerst eine Antwort ein.")
            return
        }
        val requestId = ++authenticAssessmentRequestId
        launchGuarded {
            _authenticAssessmentState.value = AuthenticAssessmentUiState.Loading(stageId)
            val result = try {
                diagnosticController.assessAuthenticLessonStage(lessonId, stageId, response)
            } catch (error: CancellationException) {
                throw error
            } catch (error: Exception) {
                Result.failure(error)
            }
            if (requestId != authenticAssessmentRequestId) return@launchGuarded
            _authenticAssessmentState.value = result.fold(
                onSuccess = { AuthenticAssessmentUiState.Success(stageId, it) },
                onFailure = {
                    AuthenticAssessmentUiState.Error(
                        stageId,
                        it.userFacingGerman("Das hat gerade nicht geklappt. Versuch es gleich nochmal.")
                    )
                }
            )
        }
    }

    fun resetAuthenticAssessment() {
        authenticAssessmentRequestId++
        _authenticAssessmentState.value = AuthenticAssessmentUiState.Idle
    }

    private var lastAutoAiMutationMs: Long = 0L
    private val _tutorState = MutableStateFlow<TutorStreamUiState>(TutorStreamUiState.Idle)
    val tutorState: StateFlow<TutorStreamUiState> = _tutorState.asStateFlow()

    internal val _drillGenState = MutableStateFlow<DrillGenUiState>(DrillGenUiState.Idle)
    val drillGenState: StateFlow<DrillGenUiState> = _drillGenState.asStateFlow()

    private val _adaptiveProductionPreparation =
        MutableStateFlow<AdaptiveProductionPreparationState>(AdaptiveProductionPreparationState.Idle)
    val adaptiveProductionPreparation: StateFlow<AdaptiveProductionPreparationState> =
        _adaptiveProductionPreparation.asStateFlow()
    internal val _adaptiveProductionEval = MutableStateFlow<AdaptiveProductionEvalUiState>(
        AdaptiveProductionEvalUiState.Idle
    )
    val adaptiveProductionEval: StateFlow<AdaptiveProductionEvalUiState> =
        _adaptiveProductionEval.asStateFlow()

    private var enrichJob: kotlinx.coroutines.Job? = null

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

    private val _exploreLevels = MutableStateFlow<Map<String, com.example.domain.engine.TextLevelEstimator.Band>>(emptyMap())
    /** Estimated text level (Schätzung) per article URL, only for articles whose text is already in the local cache. */
    val exploreLevels: StateFlow<Map<String, com.example.domain.engine.TextLevelEstimator.Band>> = _exploreLevels.asStateFlow()

    /**
     * Reads cached article bodies for the Entdecken items (local Room read only; no network) and estimates their level.
     * Called when the item set changes and after an article was opened (which caches its body).
     */
    fun refreshExploreLevels() {
        val state = _exploreState.value
        val urls = (state.report?.resources.orEmpty() + state.savedResources).map { it.url }.distinct()
        if (urls.isEmpty()) return
        launchGuarded(Dispatchers.IO) {
            try {
                val dao = com.example.data.local.AppDatabase.getInstance(getApplication()).cachedArticleDao()
                val bodies = LinkedHashMap<String, String>()
                urls.chunked(com.example.ui.screens.ExploreLevelEstimates.URL_CHUNK).forEach { chunk ->
                    dao.getMany(chunk).forEach { bodies[it.url] = it.body }
                }
                val ranks = com.example.ui.screens.FrequencyRanks.load(getApplication<Application>().applicationContext)
                _exploreLevels.value = com.example.ui.screens.ExploreLevelEstimates.compute(bodies, ranks)
            } catch (error: CancellationException) {
                throw error
            } catch (_: Exception) {
                // No cache or no ranks: cards simply show no level line.
            }
        }
    }

    private val _aiOrchestrationState = MutableStateFlow<AiOrchestrationUiState>(AiOrchestrationUiState.Idle)
    val aiOrchestrationState: StateFlow<AiOrchestrationUiState> = _aiOrchestrationState.asStateFlow()

    internal val _situationEvalState = MutableStateFlow<SituationEvalUiState>(SituationEvalUiState.Idle)
    val situationEvalState: StateFlow<SituationEvalUiState> = _situationEvalState.asStateFlow()

    internal val _spontaneousEvalState = MutableStateFlow<SpontaneousEvalUiState>(SpontaneousEvalUiState.Idle)
    val spontaneousEvalState: StateFlow<SpontaneousEvalUiState> = _spontaneousEvalState.asStateFlow()
    // Request ownership prevents late responses from replacing the active exercise result.
    internal var situationEvalRequestId = 0
    internal var spontaneousEvalRequestId = 0
    internal var adaptiveProductionEvalRequestId = 0
    private var writingFeedbackRequestId = 0
    private var examWritingRequestId = 0
    internal var naturalnessCoachRequestId = 0
    internal var naturalnessSaveRequestId = 0
    private var discussionTopicRequestId = 0
    private var simulationTurnRequestId = 0
    private var drillGenerationRequestId = 0
    internal var arenaSessionRequestId = 0
    internal var arenaAnswerRequestId = 0
    internal var arenaAdvanceRequestId = 0

    private val _lastPruneCount = MutableStateFlow<Int?>(null)
    val lastPruneCount: StateFlow<Int?> = _lastPruneCount.asStateFlow()

    private val _postSessionAdaptation = MutableStateFlow<PostSessionAdaptationSummary?>(null)
    val postSessionAdaptation: StateFlow<PostSessionAdaptationSummary?> = _postSessionAdaptation.asStateFlow()


    internal var activeAiDrills: List<C1QuizItem> = emptyList()
    internal var preparedAdaptiveTaskKey: String? = null
    internal var creatingAdaptivePlanKey: String? = null

    init {
        startPreferenceHydration()
        if (initializeBackgroundTasks) {
            launchStartupJobs()
        }
        // Reminder schedule reconcile moved into the hydration collector
        // (E-P1-4, 29 Nov 2026): reading _remindersEnabled here ran before
        // hydration and always saw the default (true).
    }

    /**
     * Startup coroutines run in viewModelScope with no handler, so any exception from a
     * DataStore read or a Room call ended the process (5 Dec 2026 audit: a crash on every
     * cold start if one read keeps failing). Cancellation still propagates; any other
     * failure is logged and the screen keeps its default state.
     */
    internal fun launchGuarded(
        context: kotlin.coroutines.CoroutineContext = kotlin.coroutines.EmptyCoroutineContext,
        block: suspend kotlinx.coroutines.CoroutineScope.() -> Unit
    ) = viewModelScope.launch(context) {
        try {
            block()
        } catch (cancelled: CancellationException) {
            throw cancelled
        } catch (error: Exception) {
            runCatching { android.util.Log.w("MainViewModel", "startup job failed", error) }
            com.example.diagnostics.ErrorLog.record("MainViewModel", "startup job failed", error)
        }
    }

    /** Startup retry from the loading screen: seed the learner state again (idempotent). */
    fun retryStartup() {
        launchGuarded(Dispatchers.IO) { diagnosticController.ensureInitialized() }
    }

    private fun launchStartupJobs() {
        // Warm the live publisher pool BEFORE choosing today's source. These
        // jobs are deliberately sequenced: otherwise the audio lesson could
        // claim the unique day row before a ready article is considered.
        launchGuarded(Dispatchers.IO) { warmLiveResourcesAndPrepareAuthenticLesson() }
        launchGuarded(Dispatchers.IO) { warmLiveVideoPool() }
        launchGuarded(Dispatchers.IO) { warmLiveTextPool() }
        launchGuarded(Dispatchers.IO) {
            diagnosticController.warmUpCurriculum()
        }
        launchGuarded(Dispatchers.IO) {
            diagnosticController.ensureInitialized()
        }
        launchGuarded { observeRemediationPlansForAdaptiveTasks() }
    }

    /**
     * Real media (8 Dec 2026): one video feed per day, newest episodes with a direct, policy-permitted file. Offline or
     * on any failure the pool stays empty and the listening beat simply has no video; never blocks the session.
     */
    private suspend fun warmLiveVideoPool() {
        // YouTube channels (9 Dec 2026): one channel per day from the official feed, cached, same offline-safe rule.
        runCatching {
            val epochDay = Math.floorDiv(System.currentTimeMillis(), 86_400_000L).toInt()
            // Three channels a day so the interest picker has a real choice; the newest videos of each go into the pool.
            // Two of the three are everyday-speech channels (owner's weak spot: fast informal German, 12 Dec 2026).
            for (channel in com.example.youtube.YouTubeChannelRegistry.dailyPick(epochDay)) {
                (com.example.data.resource.YouTubeChannelRepository.load(getApplication(), channel) as? com.example.data.resource.YouTubeFeedResult.Loaded)
                    ?.let { loaded ->
                        com.example.data.resource.LiveVideoPool.updateFromYouTube(loaded.videos, channel) { id ->
                            com.example.youtube.YouTubeEmbedBlocklist.isBlocked(getApplication(), id)
                        }
                    }
            }
        }
        // Resource pipeline (12 Dec 2026): captions of the pooled YouTube videos become study texts for the daily card.
        launchGuarded(Dispatchers.IO) { harvestVideoTranscripts() }
        runCatching {
            val feeds = com.example.audio.VideoFeedLibrary.feeds
            val epochDay = Math.floorDiv(System.currentTimeMillis(), 86_400_000L).toInt()
            val feed = feeds[Math.floorMod(epochDay, feeds.size)]
            com.example.audio.PodcastRssClient.fetchFeed(getApplication(), feed).onSuccess { episodes ->
                com.example.data.resource.LiveVideoPool.updateFromEpisodes(episodes, feed.websiteUrl)
            }
        }
    }

    /**
     * Text des Tages (8 Dec 2026): fills [com.example.data.resource.LiveTextPool] from LOCAL data only (the offline article cache
     * and the bundled Originaltexte), so it never needs the network and never blocks the session. Any failure leaves the pool as
     * it was and the session without the card. Also loads the "Unklar" flags so extraction can skip those items.
     */
    private suspend fun warmLiveTextPool() {
        runCatching {
            val app = getApplication<Application>()
            com.example.ui.screens.ExerciseFeedbackPrefs.warm(app)
            val ranks = com.example.ui.screens.FrequencyRanks.load(app.applicationContext)
            if (ranks.isEmpty()) return@runCatching
            val candidates = ArrayList<com.example.domain.engine.RealTextAttachment>()
            val dao = com.example.data.local.AppDatabase.getInstance(app).cachedArticleDao()
            dao.cachedUrls().take(60).chunked(com.example.ui.screens.ExploreLevelEstimates.URL_CHUNK).forEach { chunk ->
                dao.getMany(chunk).forEach { c ->
                    val band = com.example.domain.engine.TextLevelEstimator.estimate(c.body, ranks)?.band
                    candidates += com.example.ui.screens.FreshContentWiring.candidateFor(c, band)
                }
            }
            com.example.data.curriculum.LesetexteLoader.load(app).texts.forEach { t ->
                val body = capAtParagraphs(t.paragraphs)
                candidates += com.example.domain.engine.RealTextAttachment(
                    id = "lesetext:" + t.id, title = "${t.author}: ${t.title}", sourceName = t.source.publisher,
                    sourceUrl = t.source.url, text = body,
                    band = com.example.domain.engine.TextLevelEstimator.estimate(body, ranks)?.band
                )
            }
            // Transcripts of videos/podcasts harvested this run go through the same vet + rank + extract path.
            com.example.data.resource.LiveTextPool.mediaSnapshot().forEach { m ->
                candidates += m.copy(band = com.example.domain.engine.TextLevelEstimator.estimate(m.text, ranks)?.band)
            }
            val comfort = com.example.domain.engine.LevelCalibration.comfortBand(
                com.example.ui.screens.LevelCalibrationStore.load(app)
            )
            // Resource pipeline (12 Dec 2026): vet and rank by the learner's own evidence (open Fehler-Journal entries,
            // recent accuracy per exercise kind, comfort band, interests). Any failure reading the evidence falls back to
            // the level-fit order, exactly as before.
            val signals = runCatching {
                val records = com.example.data.settings.ErrorJournalStore.load(app.errorJournalDataStore)
                val history = com.example.ui.screens.StudyHistoryStore.load(app)
                val today = System.currentTimeMillis().let { now ->
                    Math.floorDiv(now + java.util.TimeZone.getDefault().getOffset(now), 86_400_000L)
                }
                com.example.domain.engine.LearnerTextSignals(
                    errorCategoryCounts = com.example.domain.engine.ExerciseTypeSelector.categoryCounts(records),
                    kindAccuracy = com.example.ui.screens.ExerciseKindStatsStore.accuracies(app),
                    comfort = comfort,
                    interests = com.example.domain.engine.ResourceHarvestPlanner.withHomeRegion(effectiveNow()),
                    // Listening counts when the week's rhythm says so OR when the adaptive planner's own primary or
                    // secondary skill today is listening (it is chosen from weakness and recent-performance evidence).
                    preferListening = com.example.domain.model.C1SkillDomain.LISTENING in
                        com.example.domain.engine.WeeklyRhythm.focusSkillsForEpochDay(today) ||
                        controlState.value?.sessionPlan?.let {
                            it.primarySkill == com.example.domain.model.C1SkillDomain.LISTENING ||
                                it.secondarySkill == com.example.domain.model.C1SkillDomain.LISTENING
                        } == true,
                    // Need-based content switch: due grammar patterns add to the need of the exercise kind they practise.
                    dueGrammarKinds = com.example.ui.screens.FreshContentWiring.dueGrammarKinds(app),
                    blockedFingerprints = com.example.domain.engine.StudyHistory.blocked(history, today),
                    sourceAccuracy = com.example.domain.engine.StudyHistory.sourceAccuracy(history),
                    // Owner's stated weak spot (12 Dec 2026): fast informal everyday speech. Informal spoken sources gain
                    // until his own answers on them say they are too easy.
                    preferInformal = com.example.domain.engine.ResourceRoiRanker.preferInformal(
                        candidates.filter { it.register == com.example.domain.engine.TextRegister.INFORMAL }
                            .map { it.sourceName }.toSet(),
                        com.example.domain.engine.StudyHistory.sourceAccuracy(history)
                    )
                )
            }.getOrNull()
            if (signals != null) com.example.data.resource.LiveTextPool.updateRanked(candidates, ranks, signals)
            else com.example.data.resource.LiveTextPool.update(candidates, comfort)
        }
    }

    /**
     * Resource pipeline (12 Dec 2026): German captions of up to [MAX_VIDEO_TRANSCRIPTS] pooled YouTube videos (the existing
     * caption repository: uploader captions first, automatic ones labelled as such). Each transcript becomes a VIDEO study
     * text that plays in the app's embed player; texts without enough punctuated sentences are rejected later by the vetter.
     * A miss is normal (the endpoint often answers empty) and changes nothing.
     */
    private val MAX_VIDEO_TRANSCRIPTS = 4
    private val MAX_PODCAST_TRANSCRIPTS = 6

    /**
     * Resource pipeline (12 Dec 2026): publisher transcripts of the newest episodes of the live feeds that carry
     * `<podcast:transcript>` (feed_registry.json, transcriptInFeed = true). One episode per feed per run, newest first;
     * the transcript becomes a PODCAST study text that plays in the app's podcast player on the daily card. Local KI
     * transcripts are never used (see [com.example.domain.engine.StudyMediaText.podcastAttachment]).
     */
    private suspend fun harvestPodcastTranscripts() {
        runCatching {
            val app = getApplication<Application>()
            if (!com.example.data.resource.ConnectivityMonitor.isOnline(app)) return@runCatching
            val feeds = com.example.audio.LiveFeedRegistryLoader.load(app).getOrNull()?.feeds.orEmpty()
                .filter { it.transcriptInFeed == true }
                // Informal talk first (owner's weak spot: fast everyday speech), then mixed, then standard; each tier
                // rotates by day so all informal feeds come up over the week.
                .let { list ->
                    com.example.domain.engine.ResourceHarvestPlanner.rotateWithinTiers(
                        list, System.currentTimeMillis() / 86_400_000L
                    ) { com.example.domain.engine.TextRegister.fromFeed(it.register)?.let { r -> 2 - r.ordinal } ?: 3 }
                }
            val known = com.example.data.resource.LiveTextPool.mediaSnapshot().map { it.id }.toSet()
            val texts = mutableListOf<com.example.domain.engine.RealTextAttachment>()
            for (feed in feeds) {
                if (texts.size >= MAX_PODCAST_TRANSCRIPTS) break
                val episodes = com.example.audio.PodcastRssClient.fetchFeed(app, feed.toFeedSpec()).getOrNull().orEmpty()
                val episode = episodes.firstOrNull { it.transcriptUrl != null } ?: continue
                val transcript = com.example.audio.PodcastTranscriptRepository.load(episode).getOrNull() ?: continue
                val att = com.example.domain.engine.StudyMediaText.podcastAttachment(
                    episode, transcript, com.example.domain.engine.TextRegister.fromFeed(feed.register)
                ) ?: continue
                if (att.id !in known) texts += att
            }
            if (texts.isNotEmpty()) {
                com.example.data.resource.LiveTextPool.addMediaTexts(texts)
                warmLiveTextPool()
            }
        }
    }

    /** INFORMAL for channels tagged UMGANGSSPRACHE in the channel registry (street interviews, everyday talk); else unknown. */
    private fun videoRegister(sourceName: String): com.example.domain.engine.TextRegister? =
        com.example.youtube.YouTubeChannelRegistry.channels
            .firstOrNull { sourceName == it.name || sourceName == "${it.name} (YouTube)" }
            ?.takeIf { "UMGANGSSPRACHE" in it.tags }
            ?.let { com.example.domain.engine.TextRegister.INFORMAL }

    private suspend fun harvestVideoTranscripts() {
        runCatching {
            val app = getApplication<Application>()
            if (!com.example.data.resource.ConnectivityMonitor.isOnline(app)) return@runCatching
            val known = com.example.data.resource.LiveTextPool.mediaSnapshot().map { it.id }.toSet()
            val videos = com.example.data.resource.LiveVideoPool.snapshot()
                .filter { it.youTubeId != null && "video:${it.id}" !in known }
                .take(MAX_VIDEO_TRANSCRIPTS)
            val texts = videos.mapNotNull { v ->
                val result = com.example.data.resource.YouTubeCaptionRepository.load(v.youTubeId.orEmpty())
                val t = (result as? com.example.youtube.YouTubeCaptionResult.Available)?.transcript ?: return@mapNotNull null
                com.example.domain.engine.StudyMediaText.attachment(
                    id = "video:${v.id}", title = v.title, sourceName = v.sourceName, sourceUrl = v.pageUrl,
                    cues = t.cues, media = com.example.domain.engine.StudyMediaKind.VIDEO,
                    noticeDe = t.kind.noticeDe, youTubeId = v.youTubeId,
                    register = videoRegister(v.sourceName)
                )
            }
            if (texts.isNotEmpty()) {
                com.example.data.resource.LiveTextPool.addMediaTexts(texts)
                warmLiveTextPool()
            }
        }
    }

    /**
     * Resource pipeline (12 Dec 2026): fetches up to [com.example.domain.engine.ResourceHarvestPlanner.MAX_PER_RUN] new live
     * articles chosen by [com.example.domain.engine.ResourceHarvestPlanner] through the reader's own cached path (paywall
     * refusal and the 24 h cache rules unchanged), then rebuilds the Text des Tages pool. Offline or on any failure the
     * pool keeps what it had. Only feeds already in the app are used; no new hosts.
     */
    private suspend fun harvestFreshTexts() {
        runCatching {
            val app = getApplication<Application>()
            if (!com.example.data.resource.ConnectivityMonitor.isOnline(app)) return@runCatching
            val dao = com.example.data.local.AppDatabase.getInstance(app).cachedArticleDao()
            val picks = com.example.domain.engine.ResourceHarvestPlanner.select(
                com.example.data.resource.LiveResourcePool.snapshot(),
                dao.cachedUrls().toSet(),
                com.example.domain.engine.ResourceHarvestPlanner.withHomeRegion(effectiveNow()),
                sourceAccuracy = com.example.ui.screens.FreshContentWiring.harvestSourceAccuracy(app)
            )
            var fetched = 0
            for (resource in picks) {
                if (com.example.data.resource.NativeArticleRepository.loadWithCache(resource, dao).isSuccess) fetched++
            }
            if (fetched > 0) warmLiveTextPool()
        }
    }

    private fun capAtParagraphs(paragraphs: List<String>): String =
        com.example.ui.screens.FreshContentWiring.capAtParagraphs(paragraphs)

    private suspend fun warmLiveResourcesAndPrepareAuthenticLesson() {
        runCatching {
            GermanLearningResourceDiscovery.discoverForExplore(getApplication(), null, com.example.domain.engine.ResourceHarvestPlanner.withHomeRegion(effectiveNow()), false)
                .onSuccess {
                    com.example.data.resource.LiveResourcePool.update(it.resources)
                    // Resource pipeline (12 Dec 2026): fetch a few fresh article bodies in the background, then re-rank the
                    // Text des Tages pool. Runs on its own job so preparing today's lesson below never waits on it.
                    launchGuarded(Dispatchers.IO) { harvestFreshTexts() }
                    launchGuarded(Dispatchers.IO) { harvestPodcastTranscripts() }
                }
        }
        val state = withTimeoutOrNull(30_000L) { controlState.filterNotNull().first() }
            ?: return
        try {
            val interests = effectiveNow()
            val epochDay = System.currentTimeMillis().let { now ->
                Math.floorDiv(now + java.util.TimeZone.getDefault().getOffset(now), 86_400_000L)
            }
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


    internal suspend fun prepareAdaptiveProductionTask(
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
                        message = error.userFacingGerman("Das hat gerade nicht geklappt. Versuch es gleich nochmal.")
                    )
                }
            )
        } catch (error: CancellationException) {
            throw error
        } catch (error: Exception) {
            _adaptiveProductionPreparation.value = AdaptiveProductionPreparationState.Error(
                taskId = task.taskId,
                message = error.userFacingGerman("Das hat gerade nicht geklappt. Versuch es gleich nochmal.")
            )
        }
    }

    internal suspend fun discoverResource(
        plan: com.example.domain.model.AdaptiveRemediationPlan,
        task: AdaptiveLearningTaskEntity? = null
    ): GermanLearningResource? {
        // An existing task's attribution is immutable. Never substitute a different source
        // merely because the original article has disappeared from a current RSS feed.
        if (task != null && task.sourceResourceUrl == null) return null
        val report = GermanLearningResourceDiscovery.discover(
            getApplication(),
            plan,
            effectiveNow()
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
        launchGuarded {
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

    fun pinFocusPillarInCommander(pillar: C1Pillar?) {
        val current = _commanderConfig.value
        persistCommanderConfig(
            current.copy(
                commanderEnabled = pillar != null || current.commanderEnabled,
                pinnedFocusPillar = pillar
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

    // Session place-keeping (pilot item 22): which beats of the current daily
    // queue were already advanced past, surviving process death. Pure
    // navigation state, scoped to the local day and the exact queue identity;
    // it carries no mastery or activity evidence (those stay on the existing
    // beat-completion path) and never re-awards on restore.
    private fun localEpochDay(nowMs: Long = System.currentTimeMillis()): Long =
        (nowMs + java.util.TimeZone.getDefault().getOffset(nowMs)) / 86_400_000L

    internal fun sessionRestorePlan(
        queue: List<com.example.domain.engine.DailySessionBeat>,
        length: com.example.domain.engine.SessionLength,
        progress: Map<com.example.domain.engine.SessionLength, SessionResumePlanner.StoredProgress>
    ): SessionResumePlanner.RestorePlan =
        SessionResumePlanner.plan(SessionResumePlanner.forLength(progress, length), queue, localEpochDay())

    fun restorableSessionBeatIds(): Set<String> =
        sessionRestorePlan(controlState.value?.dailySessionQueue.orEmpty(), _sessionLength.value, _sessionProgress.value).completedBeatIds

    /** Skipped beats restored for the same day/queue (navigation only, no evidence). */
    fun restorableSkippedBeatIds(): Set<String> =
        sessionRestorePlan(controlState.value?.dailySessionQueue.orEmpty(), _sessionLength.value, _sessionProgress.value).skippedBeatIds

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
        val length = _sessionLength.value
        val before = _sessionProgress.value
        val after = SessionResumePlanner.record(before, length, queue, beatId, skipped, localEpochDay())
        if (after === before) return
        persistState(length, SessionResumePlanner.forLength(after, length), queue.size)
    }

    private fun publishSessionPlace() {
        _sessionProgress.value = sessionPlaceWrites.visible
        _sessionPlaceWriteStates.value = sessionPlaceWrites.writeStates
    }

    private fun persistState(length: com.example.domain.engine.SessionLength, updated: SessionResumePlanner.StoredProgress, queueSize: Int) {
        val ticket = sessionPlaceWrites.stage(length, updated, queueSize) ?: return
        publishSessionPlace()
        persistSessionPlace(ticket)
    }

    internal fun retrySessionPlace(length: com.example.domain.engine.SessionLength) {
        val ticket = sessionPlaceWrites.retry(length) ?: return
        publishSessionPlace()
        persistSessionPlace(ticket)
    }

    private fun persistSessionPlace(ticket: SessionPlaceWrites.Ticket) {
        launchGuarded {
            sessionPlaceWriter.withLock {
                if (!sessionPlaceWrites.owns(ticket)) return@withLock
                val updated = ticket.progress
                val suffix = SessionResumePlanner.storageSuffix(ticket.length)
                try {
                    sessionProgressDataStore.edit {
                        it[SessionProgressPrefs.epochDay(suffix)] = updated.epochDay
                        it[SessionProgressPrefs.queueSignature(suffix)] = updated.queueSignature
                        it[SessionProgressPrefs.completedBeatIds(suffix)] = updated.completedBeatIds
                        it[SessionProgressPrefs.skippedBeatIds(suffix)] = updated.skippedBeatIds
                        it[SessionProgressPrefs.startedAt(suffix)] = updated.startedAtMs
                        it[SessionProgressPrefs.TODAY_PHASE_PROGRESS] = "${updated.completedBeatIds.size}/${ticket.queueSize}"
                    }
                } catch (cancelled: CancellationException) {
                    throw cancelled
                } catch (error: Exception) {
                    sessionPlaceWrites.fail(ticket)
                    publishSessionPlace()
                    throw error
                }
                com.example.widget.TodayWidgetRefresher.requestRefresh(getApplication())
            }
        }
    }

    fun clearSessionBeatProgress() {
        launchGuarded { wipeSessionPlace(resetWidget = true) }
    }

    private suspend fun wipeSessionPlace(resetWidget: Boolean) = sessionPlaceWriter.withLock {
        sessionPlaceWrites.abandonPending()
        publishSessionPlace()
        sessionProgressDataStore.edit {
            it.clear()
            if (resetWidget) it[SessionProgressPrefs.TODAY_PHASE_PROGRESS] = "0/0"
        }
        if (resetWidget) com.example.widget.TodayWidgetRefresher.requestRefresh(getApplication())
    }

    fun toggleContentInterest(topic: String) {
        val updated = _contentInterests.value.toMutableSet().apply {
            if (!add(topic)) remove(topic)
        }.toSet()
        _contentInterests.value = updated
        launchGuarded { contentDataStore.edit { it[ContentPrefs.INTEREST_TOPICS] = updated } }
    }

    fun toggleContentField(fieldId: String) {
        val updated = _contentFields.value.toMutableSet().apply {
            if (!add(fieldId)) remove(fieldId)
        }.toSet()
        _contentFields.value = updated
        launchGuarded { contentDataStore.edit { it[ContentPrefs.FACHGEBIETE] = updated } }
    }

    fun setContentFieldWeight(fieldId: String, percent: Int) {
        val p = percent.coerceIn(0, 100)
        val weights = _fieldWeights.value + (fieldId to p)
        val fields = _contentFields.value.let { if (p > 0) it + fieldId else it - fieldId }
        _fieldWeights.value = weights
        _contentFields.value = fields
        launchGuarded {
            contentDataStore.edit {
                it[ContentPrefs.FACHGEBIETE] = fields
                it[ContentPrefs.FACHGEBIET_WEIGHTS] = weights.map { (k, v) -> "$k:$v" }.toSet()
            }
        }
    }

    fun saveLearnerProfile(value: String) {
        val normalized = LearnerProfileDefaults.normalize(value)
        _learnerProfile.value = normalized
        launchGuarded { contentDataStore.edit { it[ContentPrefs.LEARNER_PROFILE] = normalized } }
    }

    fun deleteAllLearnerData() {
        launchGuarded {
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
                    File(getApplication<Application>().cacheDir, "content-drops"),
                    // 7 Dec 2026: the FSRS review log + fitted weights and the funnel/diagnostics
                    // files are learner data too and used to survive "Alle Lerndaten löschen".
                    File(getApplication<Application>().filesDir, "fsrs"),
                    File(getApplication<Application>().filesDir, "diagnostics"),
                    // 8 Dec 2026 (Verlauf): listening-minutes and level history. Wiped, not in the backup scope.
                    File(getApplication<Application>().filesDir, "progress"),
                    // 8 Dec 2026: "Meine Quellen" holds text the learner pasted or fetched; it is personal, so it goes too.
                    File(getApplication<Application>().filesDir, "my-sources"),
                    // 9 Dec 2026 (BA-04): cached AI feedback on the learner's own texts quotes their sentences.
                    File(getApplication<Application>().filesDir, "own_text_feedback"),
                    File(getApplication<Application>().filesDir, com.example.ui.screens.LifeDayProgressStorage.DIR),
                    // 11 Dec 2026 (engine audit 5): stack traces carry exception messages that can quote learner text.
                    File(getApplication<Application>().filesDir, "crash-reports"),
                    // 12 Dec 2026 (wave 4): saved sentence cards (text + clips) are learner data; now also in the backup.
                    File(getApplication<Application>().filesDir, "sentence_cards")
                ).forEach { directory ->
                    check(!directory.exists() || directory.deleteRecursively()) {
                        "Could not delete ${directory.name}."
                    }
                }
                check(getApplication<Application>().getSharedPreferences(com.example.ui.screens.LifeDayProgressStorage.LEGACY_PREFS,
                    android.content.Context.MODE_PRIVATE).edit().clear().commit()) { "Could not clear local day progress." }
                // 2 Dec 2026 (Instinct): persist reminders OFF in the same edit as the
                // wipe, otherwise the prefs collector re-reads the empty store and
                // flips the toggle back to its default (true).
                contentDataStore.edit {
                    it.clear()
                    it[ContentPrefs.REMINDERS_ENABLED] = false
                }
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
                // 7 Dec 2026: Leitner flashcard boxes, the saved-library prefs and the SRS rollout
                // state sit in SharedPreferences, which the wipe never touched.
                // 8 Dec 2026: the level-calibration counters and the exercise feedback are cleared too (and the in-memory flags).
                com.example.domain.engine.ExerciseFeedbackStore.clear()
                com.example.data.resource.LiveTextPool.clear()
                // 12 Dec 2026 (wave 4): per-exercise-kind results and the Hörbuch recency day are learner data too.
                listOf("flashcards_v1", "sonare_library", "vocab_srs_rollout", "sonare_reading_state", "sonare_level_calibration", "sonare_exercise_feedback", "sonare_exercise_kind_stats", "hoerbuch_recency", com.example.ui.screens.SessionLengthPrefs.FILE).forEach { name ->
                    getApplication<Application>().getSharedPreferences(name, android.content.Context.MODE_PRIVATE).edit().clear().commit()
                }
                wipeSessionPlace(resetWidget = false)
                videoPlaybackDataStore.edit { it.clear() }
                commanderDataStore.edit { it.clear() }
                // Reader bookmarks/notes live in their own DataStore; deleting them
                // is part of "delete all learner data" (data-flow doc, §38).
                getApplication<Application>().clearReaderData()
                getApplication<Application>().clearPodcastData()
                // 7 Dec 2026 (backup inventory): the Fehler-Journal (recurring mistakes) is learner
                // data too and used to survive this wipe; the backup now covers it, so the wipe must as well.
                getApplication<Application>().errorJournalDataStore.edit { it.clear() }
                _contentInterests.value = emptySet()
                _learnerProfile.value = LearnerProfileDefaults.NEUTRAL
                // 7 Dec 2026: the local profile (name, initials, created date) sits in contentDataStore,
                // cleared above; its flow is now empty. Also drop any half-finished backup import.
                backup.onLearnerDataDeleted()
                sessionQueueOrder.value = null
                _exploreState.value = ExploreUiState(
                    report = ResourceDiscoveryReport(GermanLearningResourceDiscovery.curatedForExplore(getApplication()), emptyList())
                )
                _learnerDataDeletionError.value = null
                _offlineAssessmentQueueError.value = null
            } catch (error: Exception) {
                _learnerDataDeletionError.value =
                    error.userFacingGerman("Das hat gerade nicht geklappt. Versuch es gleich nochmal.")
            }
        }
    }

    internal fun currentLearnerProfile(): String = _learnerProfile.value

    /**
     * Learner context for AI prompts: the user's own text plus the personalisation line
     * (field mix, interests, register). The 500-character limit applies to the total, so a
     * long user text is shortened to leave room for the line.
     */
    internal fun promptLearnerContext(): String {
        val line = personalisationProfile.value.promptLine()
        if (line.isBlank()) return _learnerProfile.value
        val room = com.example.domain.model.LearnerProfileDefaults.MAX_LENGTH - line.length - 1
        return (_learnerProfile.value.take(room.coerceAtLeast(0)) + " " + line).trim()
    }

    /** Fills publisher lead images (their own og:image, never stock) for Entdecken cards. */
    /**
     * 3 Dec 2026 (Instinct): the first Entdecken list is the curated one and enrichment used to run
     * only after a manual refresh, so a fresh open never got original images. Screens call this on
     * entry; it is a no-op once every eligible item has an image or a cached verdict.
     */
    fun ensureExploreImages() = enrichExploreImages()

    private fun enrichExploreImages() {
        // 3 Dec 2026 (Instinct): every eligible imageless item (no 16 cap), in chunks of 12 so
        // images appear progressively; the enricher runs at most 4 lookups at once and caches.
        val imageless = _exploreState.value.report?.resources.orEmpty()
            .filter { it.imageUrl == null && com.example.data.resource.ArticleImageEnricher.isEligible(it) }
        if (imageless.isEmpty()) return
        enrichJob?.cancel()
        enrichJob = launchGuarded {
            try {
                imageless.chunked(12).forEach { chunk ->
                    com.example.data.resource.ArticleImageEnricher.warmAll(chunk) { feedId ->
                        com.example.audio.PodcastRssClient.fetchEpisodes(getApplication(), feedId)
                            .getOrNull()?.firstNotNullOfOrNull { it.artworkUrl }
                    }
                    _exploreState.update { state ->
                        val report = state.report ?: return@update state
                        state.copy(report = report.copy(resources = report.resources.map { r ->
                            if (r.imageUrl != null) r
                            else com.example.data.resource.ArticleImageEnricher.cachedImageUrl(r.id)
                                ?.let { url -> r.copy(imageUrl = url, imageCreditDe = r.imageCreditDe ?: r.sourceName) }
                                ?: r
                        }))
                    }
                }
            } catch (error: CancellationException) {
                throw error
            } catch (_: Exception) {
                // Images stay on the drawn fallback.
            }
        }
    }

    private var exploreRefreshDeadline: kotlinx.coroutines.Job? = null

    fun refreshExploreResources() {
        if (_exploreState.value.isLoading) return
        val focusSkill = controlState.value?.activeAdaptiveTask?.skillId?.let(C1SkillDomain::fromId)
        val interests = effectiveNow()
        _exploreState.update { it.copy(isLoading = true, error = null) }
        val refresh = launchGuarded {
            fun publish(report: ResourceDiscoveryReport, finished: Boolean) {
                _exploreState.update { current ->
                    // Keep already-resolved artwork and any bookmarks/completions made during refresh.
                    val previous = current.report?.resources.orEmpty().associateBy { it.url }
                    val resources = report.resources.map { item ->
                        val old = previous[item.url]
                        if (item.imageUrl != null || old?.imageUrl == null) item
                        else item.copy(imageUrl = old.imageUrl, imageCreditDe = old.imageCreditDe)
                    }
                    current.copy(
                        report = report.copy(resources = resources),
                        isLoading = !finished,
                        error = if (finished) report.feedFailures.takeIf { it.isNotEmpty() }?.joinToString(" · ") else null
                    )
                }
            }
            fun failed(error: Throwable) {
                _exploreState.update { it.copy(isLoading = false, error = error.userFacingGerman("Das hat gerade nicht geklappt. Versuch es gleich nochmal.")) }
            }
            try {
                GermanLearningResourceDiscovery.discoverForExplore(
                    getApplication(), focusSkill, interests,
                    onPartial = { report ->
                        kotlinx.coroutines.withContext(Dispatchers.Main.immediate) { publish(report, finished = false) }
                    }
                ).fold(
                    onSuccess = { report ->
                        publish(report, finished = true)
                        com.example.data.resource.LiveResourcePool.update(report.resources)
                        enrichExploreImages()
                    },
                    onFailure = ::failed
                )
            } catch (error: CancellationException) {
                throw error
            } catch (error: Exception) {
                failed(error)
            }
        }
        // Keep the UI deadline independent of the blocking HTTP workers' cleanup.
        exploreRefreshDeadline?.cancel()
        exploreRefreshDeadline = launchGuarded {
            delay(GermanLearningResourceDiscovery.EXPLORE_REFRESH_DEADLINE_MS)
            if (refresh.isActive) {
                refresh.cancel()
                _exploreState.update { it.copy(isLoading = false, error = "Einige Quellen haben nicht rechtzeitig geantwortet.") }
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
        launchGuarded { contentDataStore.edit { it[ContentPrefs.SAVED_RESOURCES] = json } }
    }

    private fun parseSavedResources(raw: String?): List<GermanLearningResource> =
        SavedResourcesCodec.parse(raw)

    fun toggleResourceCompleted(resource: GermanLearningResource) {
        val updated = _exploreState.value.completedUrls.let {
            if (resource.url in it) it - resource.url else it + resource.url
        }
        _exploreState.update { it.copy(completedUrls = updated) }
        launchGuarded { contentDataStore.edit { it[ContentPrefs.COMPLETED_RESOURCE_URLS] = updated } }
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

    fun getAllRepoUnits(): List<RepoCurriculumUnit> = diagnosticController.getAllRepoUnits()

    fun selectContextTrack(track: ContextTrack?) {
        launchGuarded {
            diagnosticController.updateContextTrack(track)
        }
    }

    fun recordRepoUnitStep(unitId: String, stepType: String) {
        launchGuarded {
            diagnosticController.recordRepoUnitStep(unitId, stepType)
        }
    }


    fun evaluateSituationReply(
        scenarioTitle: String,
        partnerPrompt: String,
        objective: String,
        userReply: String,
        pillar: C1Pillar
    ) = evaluateSituationReplyImpl(scenarioTitle, partnerPrompt, objective, userReply, pillar)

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
        launchGuarded {
            diagnosticController.recordReadingCardResult(passageId, pillar, firstChoiceCorrect, totalQuestions)
        }
    }

    fun recordPersonalizedBeat(exerciseId: String, beatType: String) {
        launchGuarded {
            diagnosticController.recordPersonalizedBeat(exerciseId, beatType)
        }
    }

    /** Pilot puzzle: first failed check is scoreable mistake evidence (Satzklammer ordering). */
    fun recordPilotPuzzleFirstWrong(unitId: String, pillarId: String, submittedOrder: String, targetOrder: String, syntaxRule: String) {
        launchGuarded {
            diagnosticController.recordPilotPuzzleFirstWrong(unitId, pillarId, submittedOrder, targetOrder, syntaxRule)
            // Lane H Fehler-Journal write path (3 Dec 2026, Instinct)
            journalMistake(com.example.domain.errorjournal.MistakeCategory.WORD_ORDER, com.example.domain.errorjournal.MistakeSkill.QUIZ, submittedOrder, targetOrder, syntaxRule)
        }
    }

    /** Pilot puzzle: a clean solve counts as a remediation pass against any open puzzle mistake. */
    fun recordPilotPuzzleSolved(unitId: String) {
        launchGuarded {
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
        launchGuarded {
            diagnosticController.recordPilotRecallFirstChoice(unitId, pillarId, prompt, chosenText, correctText, explanation, isCorrect)
            // Lane H Fehler-Journal write path (3 Dec 2026, Instinct)
            if (isCorrect) journalCorrectForm(correctText)
            else journalMistake(com.example.domain.errorjournal.MistakeCategory.WORD_CHOICE, com.example.domain.errorjournal.MistakeSkill.QUIZ, chosenText, correctText, prompt)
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
        launchGuarded {
            diagnosticController.recordPilotContextFirstChoice(unitId, trackId, pillarId, chosenText, correctText, sceneLabel, grammarHint, isCorrect)
            // Lane H Fehler-Journal write path (3 Dec 2026, Instinct)
            if (isCorrect) journalCorrectForm(correctText)
            else journalMistake(com.example.domain.errorjournal.MistakeCategory.REGISTER, com.example.domain.errorjournal.MistakeSkill.QUIZ, chosenText, correctText, sceneLabel)
        }
    }

    /** Persists the highest reached stage of a unit's staged pilot flow (survives restart). */
    fun recordPilotSectionCheckpoint(unitId: String, reachedStage: Int) {
        launchGuarded {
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
        launchGuarded {
            diagnosticController.recordPilotMediaQuizResult(unitId, mediaKind, firstChoiceCorrect, totalQuestions)
        }
    }

    /** Loads the persisted resume stage of a unit's staged pilot flow (null = never started). */
    fun loadPilotResumeStage(unitId: String, onResult: (Int?) -> Unit) {
        launchGuarded {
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
        launchGuarded {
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

    fun deleteSpeakingRecording(recordingId: String) {        launchGuarded(Dispatchers.IO) {
            _recordingActionError.value = null
            try {
                val recording = diagnosticController.getSpeakingRecording(recordingId) ?: return@launchGuarded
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
                _recordingActionError.value = e.userFacingGerman("Das hat gerade nicht geklappt. Versuch es gleich nochmal.")
            }
        }
    }

    fun rejectGeneratedContentVersion(versionId: String) {
        launchGuarded(Dispatchers.IO) {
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
                    error.userFacingGerman("Das hat gerade nicht geklappt. Versuch es gleich nochmal.")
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
            launchGuarded {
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
                    return@launchGuarded
                }
                if (!com.example.domain.vocabulary.VocabularyMasteryPolicy.delayedRecallEligible(
                        maxOf(lastSeen, lastReview), card.meaningEn, card.expression, System.currentTimeMillis())) {
                    onResult(Result.failure(IllegalStateException("Der Abruf ist noch nicht unabhängig verzögert. Bitte als Übung fortsetzen.")))
                    return@launchGuarded
                }
                runVocabularyAssessment(card, contextId, response, recall = recall, delayedRecall = delayedRecall, onResult = onResult)
            }
            return
        }
        runVocabularyAssessment(card, contextId, response, recall = recall, delayedRecall = false, onResult = onResult)
    }


    fun evaluateSpontaneousExercise(exercise: PersonalizedExercise, userReply: String) = evaluateSpontaneousExerciseImpl(exercise, userReply)

    fun resetSpontaneousEval() = resetSpontaneousEvalImpl()

    fun startArenaSession(
        mode: ArenaMode = ArenaMode.ADAPTIVE_CAT,
        pinnedPillar: C1Pillar? = null,
        customAiItems: List<C1QuizItem> = emptyList()
    ) = startArenaSessionImpl(mode, pinnedPillar, customAiItems)
    fun selectArenaOption(index: Int) = selectArenaOptionImpl(index)

    fun submitArenaAnswer() = submitArenaAnswerImpl()

    fun advanceArenaQuestion() = advanceArenaQuestionImpl()
    fun runAiCurriculumOptimizer() {
        val state = controlState.value ?: return
        if (_aiOrchestrationState.value is AiOrchestrationUiState.Running) return
        _aiOrchestrationState.value = AiOrchestrationUiState.Running
        launchGuarded {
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
                    error.userFacingGerman("Das hat gerade nicht geklappt. Versuch es gleich nochmal.")
                )
            }
        }
    }

    fun runParetoPruneSweep() {
        launchGuarded {
            val count = diagnosticController.runParetoPruneSweep()
            _lastPruneCount.value = count
        }
    }

    fun restorePrunedItem(contentId: String) {
        launchGuarded {
            diagnosticController.restorePrunedItem(contentId)
        }
    }

    fun recordSlideSeen(
        pillar: C1Pillar,
        slideIndex: Int,
        checkpointCorrect: Boolean?,
        skill: C1SkillDomain = C1SkillDomain.GRAMMAR
    ) {
        launchGuarded {
            diagnosticController.recordVisualSlideProgress(pillar, slideIndex, checkpointCorrect, assessedSkill = skill)
        }
    }

    internal fun recordDailyGrammarCheckpoint(
        queue: List<com.example.domain.engine.DailySessionBeat>,
        beat: com.example.domain.engine.DailySessionBeat,
        pillar: C1Pillar,
        slideIndex: Int,
        correct: Boolean,
        startedAtMs: Long,
        skill: C1SkillDomain
    ) {
        val day = stintDayKey()
        val offset = stintOffsetFlow.value
        val length = _sessionLength.value
        val moduleOrder = controlState.value?.orderedModules.orEmpty()
        if (grammarStintPin.value?.let { it.day == day && it.offset == offset && it.length == length } != true) {
            grammarStintPin.value = GrammarStintPin(day, offset, length, queue.toList(), moduleOrder)
        }
        val initialProgress = _sessionProgress.value
        val withWindow = SessionResumePlanner.recordAssessmentWindowStart(initialProgress, length, queue, localEpochDay(), startedAtMs)
        if (withWindow !== initialProgress) {
            persistState(length, SessionResumePlanner.forLength(withWindow, length), queue.size)
        }
        val scope = "daily_${day}_${offset}_${beat.id}"
        launchGuarded {
            diagnosticController.recordVisualSlideProgress(pillar, slideIndex, correct, checkpointScope = scope, assessedSkill = skill)
        }
    }

    suspend fun enrollVocabulary(cardIds: Set<String>, delayDays: Int): Int =
        diagnosticController.enrollVocabularyCards(cardIds, delayDays)

    suspend fun saveFlashcardReview(card: C1VocabCard, grade: Int, attemptId: String): Long =
        diagnosticController.recordConfirmedFlashcardReview(database, card, grade, attemptId)

    fun rateSrsCard(card: C1VocabCard, quality: Int) {
        launchGuarded {
            diagnosticController.recordSrsReview(card, quality)
        }
    }

    /** Shadowing result below the accuracy bar lands in the SRS queue (item 6). */
    fun recordPronunciationResult(line: String, accuracyPercent: Int) {
        launchGuarded {
            diagnosticController.recordPronunciationReview(line, accuracyPercent)
        }
        recordModalCalibrationForSpeech(line, accuracyPercent)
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
        feedback: List<com.example.audio.PhonemeWordFeedback>
    ) {
        val now = System.currentTimeMillis()
        // 2 Dec 2026 (Instinct): atomic update, two feedback batches can no
        // longer overwrite each other's read-modify-write.
        _pronunciationDrills.update { existing ->
            com.example.domain.engine.PronunciationDrillEngine.fromWordFeedback(
                wordFeedback = feedback,
                existing = existing,
                nowMs = now
            )
        }
    }

    fun setDailyGoal(minutes: Int) {
        val selectedMinutes = minutes.coerceIn(5, 60)
        sessionDurationOverride.value = selectedMinutes
        launchGuarded {
            diagnosticController.updateDailyGoal(selectedMinutes)
        }
    }

    fun startSessionWithDuration(minutes: Int?, onReady: () -> Unit) =
        startSessionWithDurationImpl(minutes, onReady)

    fun evaluateAdaptiveProductionResponse(
        task: AdaptiveLearningTaskEntity,
        prompt: AdaptiveProductionPrompt,
        response: String
    ) = evaluateAdaptiveProductionResponseImpl(task, prompt, response)

    fun retryOfflineAssessments() {
        if (_offlineAssessmentRetrying.value) return
        _offlineAssessmentRetrying.value = true
        launchGuarded {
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
        writingAttempts.reset()
        lastWritingSuccess = null
        writingEvaluationJob?.cancel()
        writingEvaluationJob = null
        _writingState.value = WritingEvalUiState.Idle
    }

    fun completeOnboarding(
        track: ContextTrack? = null,
        dailyGoalMinutes: Int
    ) {
        launchGuarded { onboardingDataStore.edit { it[OnboardingPrefs.ONBOARDING_COMPLETED] = true } }
        _onboardingCompleted.value = true
        launchGuarded {
            diagnosticController.updateContextTrack(track)
            diagnosticController.updateDailyGoal(dailyGoalMinutes)
        }
    }

    fun resetDiagnostics(reopenOnboarding: Boolean = true) {
        resetWritingEval()
        launchGuarded {
            diagnosticController.resetDiagnosticTelemetry()
            stintOffsetFlow.value = 0
            sessionQueueOrder.value = null
            _postSessionAdaptation.value = null
            _aiOrchestrationState.value = AiOrchestrationUiState.Idle
            _situationEvalState.value = SituationEvalUiState.Idle
            _spontaneousEvalState.value = SpontaneousEvalUiState.Idle
            _tutorState.value = TutorStreamUiState.Idle
            _drillGenState.value = DrillGenUiState.Idle
            _lastPruneCount.value = null
            if (reopenOnboarding) {
                onboardingDataStore.edit { it[OnboardingPrefs.ONBOARDING_COMPLETED] = false }
                _onboardingCompleted.value = false
            }
        }
    }

    fun retryLastWritingEvaluation(topic: String) {
        val attempt = writingAttempts.retry(topic) ?: return
        dispatchWritingEvaluation(attempt)
    }

    fun evaluateWriting(userText: String, topic: String, isRevision: Boolean = false, previousDraft: String? = null) {
        val target = WritingAssessmentTarget(topic, userText.trim(), isRevision, previousDraft?.trim())
        when (val start = writingAttempts.start(target)) {
            is WritingAttemptLifecycle.Start.Ready -> dispatchWritingEvaluation(start.attempt)
            is WritingAttemptLifecycle.Start.Refused -> {
                _writingState.value = WritingEvalUiState.Error(start.germanMessage, target = target)
            }
            WritingAttemptLifecycle.Start.Ignored -> {
                if (_writingState.value !is WritingEvalUiState.Loading) {
                    lastWritingSuccess?.takeIf { it.target == target }?.let { _writingState.value = it }
                }
            }
        }
    }

    private fun dispatchWritingEvaluation(attempt: WritingAttemptLifecycle.Attempt) {
        _writingState.value = WritingEvalUiState.Loading(attempt.target)
        writingEvaluationJob = launchGuarded { runWritingEvaluation(attempt) }
    }

    private fun receiveCoachHistory(prefs: androidx.datastore.preferences.core.Preferences) {
        if (_lastCoachDebrief.value == null) {
            _lastCoachDebrief.value = CoachDebriefCodec.decode(prefs[ContentPrefs.LAST_COACH_DEBRIEF])
        }
        try {
            _coachFeedbackRequests.value = CoachResponseStore.read(prefs)
            _coachHistoryRead.value = CoachHistoryRead.Ready
        } catch (error: IllegalStateException) {
            _coachHistoryRead.value = CoachHistoryRead.Failed
        }
    }

    fun reloadCoachHistory() {
        if (_coachHistoryRead.value == CoachHistoryRead.Loading) return
        _coachHistoryRead.value = CoachHistoryRead.Loading
        launchGuarded {
            try {
                receiveCoachHistory(contentDataStore.data.first())
            } catch (cancelled: CancellationException) {
                throw cancelled
            } catch (error: Exception) {
                _coachHistoryRead.value = CoachHistoryRead.Failed
            }
        }
    }

    /** Adjust only after the exact debrief reply has been saved locally. */
    fun recordCoachPlanResponse(accepted: Boolean, changes: List<String>, disagreement: String?, debrief: CoachDebrief) {
        if (debrief.sessionId.isBlank() || _coachHistoryRead.value != CoachHistoryRead.Ready || _coachResponseWrite.value is CoachResponseWriteState.Saving) return
        val checkedChanges = changes.filter { it in CoachFeedbackPolicy.offeredChanges }.distinct()
        val note = disagreement?.trim()?.takeIf { it.isNotBlank() }
        if (!accepted && checkedChanges.isEmpty() && note == null) return
        val request = CoachFeedbackRequest(System.currentTimeMillis(), accepted, checkedChanges, note, debrief.sessionId)
        writeCoachResponse(request)
    }

    fun retryCoachPlanResponse(sessionId: String) {
        val failed = _coachResponseWrite.value as? CoachResponseWriteState.Failed ?: return
        if (failed.request.sessionId == sessionId) writeCoachResponse(failed.request)
    }

    private fun writeCoachResponse(request: CoachFeedbackRequest) {
        _coachResponseWrite.value = CoachResponseWriteState.Saving(request)
        launchGuarded {
            try {
                _coachFeedbackRequests.value = CoachResponseStore.save(contentDataStore, request)
                _coachResponseWrite.value = CoachResponseWriteState.Idle
            } catch (cancelled: CancellationException) {
                throw cancelled
            } catch (error: Exception) {
                _coachResponseWrite.value = CoachResponseWriteState.Failed(request)
                android.util.Log.w("MainViewModel", "Could not save Coach response", error)
            }
        }
    }

    fun getGoetheSpeakingScenarios(): List<GoetheSpeakingScenario> =
        C1CurriculumRepository.getInstance(getApplication()).getGoetheSpeakingScenarios(personalisationProfile.value)

    fun getMediationScenarios(): List<MediationScenarioItem> =
        C1CurriculumRepository.getInstance(getApplication()).getMediations(personalisationProfile.value)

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
        launchGuarded {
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
        launchGuarded {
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
                if (requestId != writingFeedbackRequestId) return@launchGuarded
                _writingFeedbackState.value = feedback
                feedback.errorLabels.forEach { label ->
                    try {
                        diagnosticController.logEssayErrorLabel(label)
                    } catch (cancelled: CancellationException) {
                        throw cancelled
                    } catch (error: Exception) {
                        // Feedback remains usable; the failed pattern log is recorded.
                        android.util.Log.w("MainViewModel", "logEssayErrorLabel failed", error)
                    }
                }
            } catch (cancelled: CancellationException) {
                throw cancelled
            } finally {
                if (requestId == writingFeedbackRequestId) _writingFeedbackLoading.value = false
            }
        }
    }

    fun coachNaturalness(utterance: String, contextDe: String) = coachNaturalnessImpl(utterance, contextDe)

    /** Generate a fresh AI discussion topic; null state signals "use curated fallback". */
    fun generateDiscussionTopic(domainHintDe: String = "") {
        val state = controlState.value ?: return
        val requestId = ++discussionTopicRequestId
        launchGuarded {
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
        launchGuarded {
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
        launchGuarded {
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
                            saveError = error.userFacingGerman("Das hat gerade nicht geklappt. Versuch es gleich nochmal.")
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
        launchGuarded {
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
                "Noch kein Lernprofil vorhanden – starte zuerst eine Sitzung."
            )
            return
        }
        val archetype = state.dominantErrorArchetype
        val requestId = ++drillGenerationRequestId
        launchGuarded {
            _drillGenState.value = DrillGenUiState.Loading
            try {
                val result = geminiService.generateAdaptiveDrills(
                    diagnosticBriefing = state.aiDiagnosticBriefing,
                    targetPillar = state.remediationPlan?.targetPillar ?: pillar,
                    targetArchetype = archetype,
                    remediationPlan = state.remediationPlan
                )
                if (requestId != drillGenerationRequestId) return@launchGuarded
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
    fun askSocraticCoach(question: String) {
        val state = controlState.value ?: return
        if (question.isBlank()) return
        launchGuarded {
            _tutorState.value = TutorStreamUiState.Loading
            val buffer = StringBuilder()
            try {
                geminiService.streamSocraticCoach(question.trim(), state.aiDiagnosticBriefing)
                    .collect { chunk ->
                        buffer.append(chunk)
                        _tutorState.value = TutorStreamUiState.Streaming(buffer.toString())
                    }
                if (buffer.isNotBlank()) {
                    _tutorState.value = TutorStreamUiState.Success(buffer.toString())
                } else {
                    // 29 Nov 2026 (§08, G-1): was the hard-coded English
                    // "Coach returned an empty response." Reuses verbatim the
                    // repo's existing German coach-failure line (same line
                    // the naturalness coach already falls back to).
                    _tutorState.value = TutorStreamUiState.Error("Der KI-Coach ist gerade nicht erreichbar. Versuch es gleich nochmal.")
                }
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                // 29 Nov 2026 (§08, G-1): was e.localizedMessage verbatim
                // with the hard-coded English fallback "Streaming coach
                // request failed." Same German line as above; the re-ask
                // path (input + "Antworten" stay live) is unchanged.
                _tutorState.value = TutorStreamUiState.Error(
                    "Der KI-Coach ist gerade nicht erreichbar. Versuch es gleich nochmal."
                )
            }
        }
    }

    fun submitEmbeddedQuizProbe(
        item: C1QuizItem,
        selectedIndex: Int,
        responseTimeMs: Long,
        markCalibrated: Boolean = false
    ) {
        val correct = selectedIndex == item.correctIndex
        com.example.ui.sound.FocusStageSoundManager.play(
            if (correct) com.example.ui.sound.FocusStageSoundManager.Cue.CONFIRM
            else com.example.ui.sound.FocusStageSoundManager.Cue.MISS
        )
        launchGuarded {
            val shouldMutate = diagnosticController.recordQuizAnswer(
                item = item,
                selectedIndex = selectedIndex,
                isCorrect = correct,
                responseTimeMs = responseTimeMs.coerceIn(500L, 60_000L),
                markCalibrated = markCalibrated
            )
            if (shouldMutate) {
                maybeTriggerAutonomousAiMutation()
            }
        }
    }

    internal fun maybeTriggerAutonomousAiMutation() {
        val now = System.currentTimeMillis()
        if (now - lastAutoAiMutationMs < 180_000L) return
        if (_aiOrchestrationState.value is AiOrchestrationUiState.Running) return
        lastAutoAiMutationMs = now
        runAiCurriculumOptimizer()
    }

    fun recordMediaMissionCompleted(missionId: String, quizCorrect: Boolean) {
        launchGuarded {
            diagnosticController.recordMediaMissionCompleted(missionId, quizCorrect)
            // 10 Dec 2026: the comprehension check also feeds the learner's listening calibration (band from the mission's level).
            com.example.domain.engine.ModalCalibration.bandOfLabel(diagnosticController.mediaMissionDifficulty(missionId))?.let { band ->
                com.example.ui.screens.LevelCalibrationStore.record(
                    getApplication<Application>(), band, quizCorrect, com.example.domain.engine.ModalCalibration.Modality.LISTENING
                )
            }
        }
    }

    /**
     * Spoken attempts feed the learner's speaking calibration (10 Dec 2026): the band is the estimator's reading of the target
     * sentence, success is an accuracy at or above [com.example.domain.engine.ModalCalibration.SPEAKING_PASS_PERCENT].
     * Sentences too short for an estimate are skipped, never guessed.
     */
    private fun recordModalCalibrationForSpeech(line: String, accuracyPercent: Int) {
        launchGuarded(kotlinx.coroutines.Dispatchers.IO) {
            val app = getApplication<Application>()
            val ranks = com.example.ui.screens.FrequencyRanks.load(app.applicationContext)
            if (ranks.isEmpty()) return@launchGuarded
            val band = com.example.domain.engine.TextLevelEstimator.estimate(line, ranks)?.band ?: return@launchGuarded
            com.example.ui.screens.LevelCalibrationStore.record(
                app, band, com.example.domain.engine.ModalCalibration.speakingSuccess(accuracyPercent),
                com.example.domain.engine.ModalCalibration.Modality.SPEAKING
            )
        }
    }

    /** Listening free responses: production evidence, ungraded by design (§11.4). */
    fun recordListeningFreeResponse(missionId: String, mode: String, text: String) {
        launchGuarded {
            diagnosticController.recordListeningFreeResponse(missionId, mode, text)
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
        val assessmentWindowStartMs = sessionRestorePlan(
            controlState.value?.dailySessionQueue.orEmpty(), _sessionLength.value, _sessionProgress.value
        ).startedAtMs.takeIf { it in 1L..sessionStartedAtMs } ?: sessionStartedAtMs
        val concludeStartedAt = android.os.SystemClock.elapsedRealtime()
        android.util.Log.i("LanePConclude", "concludeStintAndAdapt start sectors=$completedSectorsCount")
        launchGuarded {
            // Pillars the finished session actually drilled: they anchor the
            // "anderes Thema" demotion for tomorrow's plan (§7.19).
            val lastPillars = controlState.value?.dailySessionQueue
                ?.map { it.targetPillar }
                ?.toSet()
                ?: emptySet()
            // Lane B (2 Dec 2026, Instinct): a failed conclusion used to die silently in this
            // coroutine, leaving the completion screen on "Zeit wird berechnet" forever.
            val summary = try {
                diagnosticController.concludeDailyStintAndAdapt(
                    completedSectorsCount = completedSectorsCount,
                    nextStintOffset = stintOffsetFlow.value + 1,
                    sessionStartedAtMs = sessionStartedAtMs,
                    plannedDurationMinutes = plannedDurationMinutes,
                    coachFeedbackRequests = _coachFeedbackRequests.value,
                    lastSessionPillars = lastPillars,
                    assessmentWindowStartMs = assessmentWindowStartMs
                )
            } catch (error: CancellationException) {
                throw error
            } catch (error: Exception) {
                reportFailure(
                    "concludeStintAndAdapt",
                    "Das hat gerade nicht geklappt. Versuch es gleich nochmal.",
                    error
                )
                return@launchGuarded
            }
            _postSessionAdaptation.value = summary
            android.util.Log.i(
                "LanePConclude",
                "concludeStintAndAdapt done in ${android.os.SystemClock.elapsedRealtime() - concludeStartedAt} ms, debrief=${summary.coachDebrief != null}"
            )
            summary.coachDebrief?.let { debrief ->
                _lastCoachDebrief.value = debrief
                try {
                    contentDataStore.edit { it[ContentPrefs.LAST_COACH_DEBRIEF] = CoachDebriefCodec.encode(debrief) }
                } catch (error: CancellationException) {
                    throw error
                } catch (error: Exception) {
                    reportFailure(
                        "persistCoachDebrief",
                        "Das hat gerade nicht geklappt. Versuch es gleich nochmal.",
                        error
                    )
                }
            }
        }
    }

    fun prepareNewSession() {
        resetSpontaneousEval()
        resetSituationEval()
        _postSessionAdaptation.value = null
    }

    /** Persist the next actual rotation before opening its in-flow debrief, without clearing the result. */
    internal fun prepareNextStintForDebrief(onReady: (Int?) -> Unit) {
        val sessionId = _postSessionAdaptation.value?.coachDebrief?.sessionId
        if (sessionId.isNullOrBlank()) {
            onReady(null)
            return
        }
        launchGuarded {
            val day = stintDayKey()
            val receipt = "$day:$sessionId"
            val prefs = try {
                contentDataStore.edit {
                    if (it[ContentPrefs.LAST_ADVANCED_DEBRIEF] != receipt) {
                        it[ContentPrefs.STINT_OFFSET_V1] = "$day:${stintOffsetFlow.value + 1}"
                        it[ContentPrefs.LAST_ADVANCED_DEBRIEF] = receipt
                    }
                }
            } catch (cancelled: CancellationException) {
                throw cancelled
            } catch (error: Exception) {
                reportFailure("prepareNextStintForDebrief", "Der nächste Schritt konnte noch nicht gespeichert werden.", error)
                onReady(null)
                return@launchGuarded
            }
            val offset = prefs[ContentPrefs.STINT_OFFSET_V1]
                ?.takeIf { it.startsWith("$day:") }?.substringAfter(':')?.toIntOrNull()
            if (offset != null) {
                sessionQueueOrder.value = null
                grammarStintPin.value = null
                stintOffsetFlow.value = offset
            }
            onReady(offset)
        }
    }

    fun advanceStintCycle() {
        resetSpontaneousEval()
        resetSituationEval()
        _postSessionAdaptation.value = null
        sessionQueueOrder.value = null
        stintOffsetFlow.update { it + 1 }
        grammarStintPin.value = null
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
        val savedWords: List<com.example.data.local.SavedWordSenseEntity>,
        val replies: List<CoachFeedbackRequest>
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

