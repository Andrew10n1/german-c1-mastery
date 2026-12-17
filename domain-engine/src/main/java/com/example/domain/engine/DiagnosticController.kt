package com.example.domain.engine

import android.util.Log
import com.example.data.local.AiGeneratedQuizEntity
import com.example.data.local.AiGeneratedSlideEntity
import com.example.data.local.AiGeneratedVocabEntity
import com.example.data.local.AdaptiveLearningTaskEntity
import com.example.data.local.AdaptiveTaskPromptEntity
import com.example.data.local.AssessmentResultEntity
import com.example.data.local.SpeakingBenchmarkRatingEntity
import com.example.data.local.LearningObservationEntity
import com.example.data.local.SpeakingRecordingEntity
import com.example.data.local.ControllerConfigEntity
import com.example.data.local.ControllerDecisionRecordEntity
import com.example.data.local.StoryArcProgressEntity
import com.example.data.local.DiagnosticDao
import com.example.data.local.DiagnosticSessionLogEntity
import com.example.data.local.ErrorPatternEntity
import com.example.data.local.DailyActivityEntity
import com.example.data.local.MistakeLedgerEntity
import com.example.data.local.PillarMasteryEntity
import com.example.data.local.PrunedContentEntity
import com.example.data.local.OfflineAssessmentQueueEntity
import com.example.data.local.RepoUnitProgressEntity
import com.example.data.local.SavedVocabularyDao
import com.example.data.local.SavedWordReviewItem
import com.example.data.local.SavedWordSenseEntity
import com.example.data.local.SrsCardStateEntity
import com.example.domain.model.AiMutationReport
import com.example.domain.model.AdaptiveRemediationPlan
import com.example.domain.model.AdaptiveProductionAssessment
import com.example.domain.model.AdaptiveProductionPrompt
import com.example.domain.model.C1Pillar
import com.example.domain.model.C1QuizItem
import com.example.domain.model.C1SkillDomain
import com.example.domain.model.C1VocabCard
import com.example.domain.model.ContextTrack
import com.example.domain.model.ControllerStrategyMode
import com.example.domain.model.ErrorArchetype
import com.example.domain.model.PersonalizationErrorCategory11
import com.example.domain.model.PersonalizedExercise
import com.example.domain.model.SituationAiFeedback
import com.example.domain.model.SpontaneousCoachingEvaluation
import com.example.domain.model.WritingDiagnosticResult
import com.example.domain.model.WritingFeedbackCategory
import com.example.domain.model.WritingOriginalValidity
import com.example.domain.model.LearnerProfileDefaults
import com.example.data.resource.GermanLearningResource
import com.example.data.resource.PersonalisationProfile
import org.json.JSONObject
import kotlinx.coroutines.launch
import kotlinx.coroutines.sync.withLock
import kotlin.math.max
import kotlin.math.min
import kotlin.math.roundToInt
import java.util.UUID

/** Reliability of one multiple-choice tap as evidence (a measurement property, not learner confidence). */
const val QUIZ_EVIDENCE_RELIABILITY = 0.5f
const val IRT_RECALIBRATE_EVERY = 25
const val ADAPTIVE_TASK_PENDING = "PENDING"
const val ADAPTIVE_TASK_COMPLETED = "COMPLETED"
const val ADAPTIVE_STAGE_REMEDIATE = "REMEDIATE"
const val ADAPTIVE_STAGE_TRANSFER = "DELAYED_TRANSFER"
const val ADAPTIVE_STAGE_WEEKLY_TRANSFER = "WEEKLY_TRANSFER"
const val WEEKLY_TRANSFER_DELAY_HOURS = 168L

typealias AdaptiveDiagnosticController = DiagnosticController

/**
 * State-of-the-Art Psychometric & Decision-Theoretic Controller:
 * - Kalman-Bayesian 3PL + Response-Time IRT (detects automaticity vs. mental translation)
 * - Custom power-law SRS retention & desirable-difficulty scheduling
 * - Expected-Value-Per-Minute (EVPM) Dynamic Knapsack & Cognitive-Ergonomic Reordering
 * - Real-Time On-the-Fly Content Adaptation + Closed-Loop Gemini Curriculum Mutation
 */
class DiagnosticController(
    val dao: DiagnosticDao,
    val curriculum: CurriculumGateway,
    val geminiService: GeminiCoachingPort,
    private val learnerProfileProvider: () -> String = { LearnerProfileDefaults.NEUTRAL },
    val lessonDao: com.example.data.local.AuthenticLessonDao? = null,
    private val articleResourcesProvider: () -> List<com.example.data.resource.GermanLearningResource> = { emptyList() },
    private val vocabularyRanker: com.example.domain.vocabulary.VocabularyFrequencyRanker? = null,
    val savedVocabularyDao: SavedVocabularyDao? = null,
    private val contentAssetDao: com.example.data.local.ContentAssetDao? = null,
    private val cachedArticleDao: com.example.data.local.CachedArticleDao? = null,
    // Lane A personalisation (3 Dec 2026, Instinct): profile spine + Lane O
    // field banks, consumed via pick() with neutral fallback. Empty defaults
    // keep every narrative byte-identical to the pre-personalisation build.
    // Internal (not private) so the conclude-extension in DiagnosticStintConclusion
    // can pass the profile to buildAdaptationRationaleDe.
    internal val personalisationProfileProvider: () -> com.example.data.resource.PersonalisationProfile = { com.example.data.resource.PersonalisationProfile() },
    internal val fieldErrorFeedbackProvider: () -> List<com.example.data.resource.FieldErrorFeedback> = { emptyList() },
    internal val fieldScenarioProvider: () -> List<com.example.data.resource.FieldScenario> = { emptyList() },
    // 3 Dec 2026, Instinct: which scheduling engine + target retention the install
    // uses. Default keeps the legacy model so existing tests are unaffected.
    internal val srsSchedulingConfigProvider: () -> SrsSchedulingConfig = { SrsSchedulingConfig() }
) {
    /** Last plan whose EVPM predictions were recorded (bug sweep 12 Dec 2026: no duplicate rows per rebuild). */
    @Volatile
    private var lastRecordedPredictionKey: String? = null


    val authenticLessons = lessonDao?.observeLessons()
        ?: kotlinx.coroutines.flow.flowOf(emptyList<com.example.data.local.AuthenticLessonEntity>())
    val authenticLessonStages = lessonDao?.observeStages()
        ?: kotlinx.coroutines.flow.flowOf(emptyList<com.example.data.local.AuthenticLessonStageEntity>())

    private val contentAssetStore = lazy {
        contentAssetDao?.let { com.example.domain.engine.ContentAssetStore(it) }
    }

    /** Called by the app state owner, not by synchronous queue projection. */
    suspend fun prepareAuthenticLesson(
        state: MasterControlState,
        generate: Boolean = false,
        declaredInterestTopics: Set<String> = emptySet(),
        validatedArticleResourceId: String? = null,
        validatedPublisherArticleBody: String? = null,
        publisherArticleWasCached: Boolean = false
    ) =
        prepareAuthenticLessonImpl(state, generate, declaredInterestTopics, validatedArticleResourceId, validatedPublisherArticleBody, publisherArticleWasCached)

    suspend fun beginAuthenticLessonStage(lessonId: String, stageId: String): Boolean =
        lessonDao?.activateNext(lessonId, stageId) != null

    /** Article content enters the reusable library only after the native reader loaded it. */
    suspend fun recordArticleResourceOpened(resource: com.example.data.resource.GermanLearningResource) {
        ingestReusableAsset(resource, currentEpochDay(), "ARTICLE_READER")
    }

    /** Content pipeline: discovery -> validation -> reusable asset, recorded as used by this day. */
    private suspend fun ingestReusableAsset(
        resource: com.example.data.resource.GermanLearningResource,
        epochDay: Long,
        sessionKind: String
    ) {
        val body = try { cachedArticleDao?.get(resource.url)?.body } catch (cancel: kotlinx.coroutines.CancellationException) { throw cancel } catch (_: Exception) { null }
        val store = contentAssetStore.value ?: return
        val asset = try {
            store.ingest(resource, body, WeeklyRhythm.focusSkillsForEpochDay(epochDay))
        } catch (cancel: kotlinx.coroutines.CancellationException) {
            throw cancel
        } catch (error: Exception) {
            Log.w("DiagnosticController", "Content ingest failed for ${resource.url}", error)
            null
        } ?: return
        // N-D-04: a swallowed exception here hid a broken usage counter (and
        // with it the weekly rhythm's recommendations) from every diagnosis.
        try {
            store.recordUsage(asset, epochDay, sessionKind)
        } catch (cancel: kotlinx.coroutines.CancellationException) {
            throw cancel
        } catch (error: Exception) {
            Log.w("DiagnosticController", "Content usage recording failed for ${resource.url}", error)
        }
    }

    /** Mission sources enter the same reusable library through their external URL. */
    suspend fun ingestMissionAsset(
        mission: com.example.domain.model.AuthenticListeningMission,
        epochDay: Long
    ) {
        if (!mission.authenticityVerified) return
        val resource = com.example.data.resource.GermanLearningResource(
            id = "mission-" + mission.id,
            title = mission.title,
            sourceName = mission.sourceName,
            url = mission.externalUrl,
            format = com.example.data.resource.GermanResourceFormat.PODCAST,
            summaryDe = mission.listeningConditions,
            publishedAt = null,
            relatedSkills = setOf(
                com.example.domain.model.C1SkillDomain.LISTENING,
                com.example.domain.model.C1SkillDomain.SPEAKING,
                com.example.domain.model.C1SkillDomain.WRITING
            ),
            accessNoteDe = mission.listeningConditions,
            sourceTextContextDe = mission.contextTrack.name,
            podcastFeedId = mission.podcastFeedId
        )
        ingestReusableAsset(resource, epochDay, "LISTENING_MISSION")
    }

    private val lessonAssessmentMutex = kotlinx.coroutines.sync.Mutex()
    val adaptiveProductionAssessmentMutex = kotlinx.coroutines.sync.Mutex()
    private val offlineAssessmentRetryMutex = kotlinx.coroutines.sync.Mutex()

    /** A lesson stage owns its assessment. A Continue tap cannot create evidence. */
    suspend fun assessAuthenticLessonStage(lessonId: String, stageId: String, response: String): Result<AdaptiveProductionAssessment> {
        lessonAssessmentMutex.lock()
        return try { assessAuthenticLessonStageLocked(lessonId, stageId, response) }
        finally { lessonAssessmentMutex.unlock() }
    }


    private val currentProcessSessionId = UUID.randomUUID().toString()

    fun getWritingPrompts() = curriculum.getWritingPrompts()

    // Topic-interest engine (doc 1 §9 P2): declared topics stay primary;
    // engagement with tagged sources adds a gentle, capped observed boost.
    private val topicInterestEngine = TopicInterestEngine()

    /**
     * The learner's topic-interest profile: declared topics at full weight
     * plus observed completions on tagged source resources. Observations
     * without a resolvable source tie are skipped, never guessed.
     */
    /** Per-skill ability estimates with uncertainty from the recent evidence (12 Dec 2026, [SkillAbilityEstimator]). */
    suspend fun skillAbilities(nowMs: Long = System.currentTimeMillis()): Map<C1SkillDomain, SkillAbility> {
        ensureInitialized()
        return AdaptiveRemediationPlanner.abilities(dao.getRecentLearningObservations(500), nowMs)
    }

    /**
     * Inputs for the weekly recap (12 Dec 2026): the same recent evidence [skillAbilities] uses, as estimator
     * observations, plus the mistake ledger. Read-only.
     */
    suspend fun weeklyRecapInputs(): Pair<List<SkillAbilityEstimator.Observation>, List<MistakeLedgerEntity>> {
        ensureInitialized()
        val observations = AdaptiveRemediationPlanner.scoredBySkill(dao.getRecentLearningObservations(500)).map { (skill, o) ->
            SkillAbilityEstimator.Observation(skill, o.scorePercent ?: 0, o.confidence, o.createdAt, o.taskType, o.evaluatorVersion)
        }
        return observations to dao.getMistakeLedgerOnce()
    }

    suspend fun topicInterestProfile(declaredTopics: Set<String>): TopicInterestProfile {
        ensureInitialized()
        val resources = articleResourcesProvider()
        val byUrl = resources.associateBy { it.url }
        val byTitle = resources.associateBy { it.title }
        val completions = mutableMapOf<String, Int>()
        dao.getRecentLearningObservations(500)
            .filter { it.isValid && it.scorePercent != null }
            .forEach { observation ->
                val raw = runCatching { JSONObject(observation.rawEvidenceJson) }.getOrNull()
                    ?: return@forEach
                val url = raw.optString("sourceUrl").ifBlank { null }
                val title = raw.optString("sourceTitle").ifBlank { null }
                val resource = url?.let(byUrl::get) ?: title?.let(byTitle::get) ?: return@forEach
                resource.sourceTags.forEach { tag -> completions.merge(tag, 1, Int::plus) }
            }
        return topicInterestEngine.buildProfile(
            declaredTopics = declaredTopics,
            engagements = completions.map { (topic, count) -> TopicEngagement(topic, count) }
        )
    }

    // Repetitive exercise structure detection (doc 1 §9 P2): advisory report
    // over recent production prompts; the honest small-window state means
    // callers never act on thin evidence.
    private val exerciseStructureAnalyzer = ExerciseStructureAnalyzer()

    suspend fun recentExerciseStructureReport(limit: Int = 30): ExerciseStructureReport {
        ensureInitialized()
        val instructions = dao.getRecentAdaptiveTaskPrompts(limit).map { it.instructionDe }
        return exerciseStructureAnalyzer.analyze(instructions)
    }

    // Weekly progress aggregation (doc 1 §9 P2): actual performance only -
    // valid scored observations, honest empty weeks, no invented baseline.
    private val weeklyProgressAggregator = WeeklyProgressAggregator()

    /** Performance aggregation for the rolling 7-day window ending at [now]. */
    suspend fun weeklyProgressReport(now: Long = System.currentTimeMillis()): WeeklyProgressReport {
        ensureInitialized()
        val weekMillis = 7L * 24 * 60 * 60 * 1000
        val observations = dao.getRecentLearningObservations(1000)
        fun List<LearningObservationEntity>.between(windowStart: Long, windowEnd: Long) =
            filter { it.createdAt in windowStart until windowEnd }.map {
                PerformanceObservation(it.taskType, it.skillId, it.scorePercent, it.isValid, it.confidence)
            }
        return weeklyProgressAggregator.aggregate(
            currentWeek = observations.between(now - weekMillis, now),
            previousWeek = observations.between(now - 2 * weekMillis, now - weekMillis),
            allSkillIds = C1SkillDomain.entries.map { it.id }
        )
    }

    // Writing feedback and revision loop (doc 1 §9 P1): the caller holds the
    // rounds, the loop computes deltas and verdicts, and every round is
    // recorded as a valid learning observation so revision work feeds skill
    // mastery honestly. MAX_ROUNDS_REACHED is an honest non-pass, not a fail.
    // Loop targets follow the current difficulty profile (doc 1 §9 P2).
    private val writingRevisionLoop = WritingRevisionLoop()

    /**
     * The learner's current difficulty profile (doc 1 §9 P2): evidence-based,
     * CORE without enough observations, and never a scoring change - profiles
     * steer support and session targets only; the rubric stays one standard.
     */
    suspend fun currentDifficultyProfile(): C1DifficultyProfile {
        ensureInitialized()
        val recent = dao.getRecentLearningObservations(200)
            .filter { it.isValid && it.scorePercent != null }
        val average = recent.takeIf { it.isNotEmpty() }
            ?.map { requireNotNull(it.scorePercent) }
            ?.average()
            ?.roundToInt()
        return C1DifficultyProfiler.select(recent.size, average)
    }

    /** Round 1 of a writing revision loop: assess the first draft. */
    suspend fun evaluateWritingDraft(
        prompt: AdaptiveProductionPrompt,
        draft: String
    ): Result<WritingRevisionStep> {
        val assessed = geminiService.evaluateProductionPrompt(prompt, draft, learnerProfileProvider())
        if (assessed.isFailure) return Result.failure(assessed.exceptionOrNull()!!)
        val step = WritingRevisionLoop.forProfile(currentDifficultyProfile())
            .firstRound(draft, assessed.getOrThrow())
        return Result.success(step)
    }

    /**
     * Round N: re-assess the revised draft against the previous round. An
     * unchanged resubmission is refused before any evaluator call is spent.
     */
    suspend fun evaluateWritingRevision(
        prompt: AdaptiveProductionPrompt,
        previousRound: WritingRevisionRound,
        revisedDraft: String
    ): Result<WritingRevisionStep> {
        if (writingRevisionLoop.isUnchanged(previousRound.draft, revisedDraft)) {
            return Result.failure(IllegalStateException("The revision is unchanged from the previous draft."))
        }
        val evaluated = geminiService.evaluateWritingRevision(
            prompt, revisedDraft, previousRound.draft, previousRound.assessment, learnerProfileProvider()
        )
        if (evaluated.isFailure) return Result.failure(evaluated.exceptionOrNull()!!)
        val step = WritingRevisionLoop.forProfile(currentDifficultyProfile())
            .revisionRound(previousRound, revisedDraft, evaluated.getOrThrow())
        return Result.success(step)
    }

    // Evaluation can finish after a screen edits or leaves. Its caller accepts the current
    // request before recording. The attempt namespace keeps new cycles from replacing history.
    suspend fun recordAcceptedWritingRound(
        prompt: AdaptiveProductionPrompt,
        step: WritingRevisionStep,
        cycleId: String
    ) {
        val assessment = step.round.assessment
        recordLearningObservation(
            observationId = "writing-revision:${prompt.promptId}:$cycleId:round-${step.round.roundNumber}",
            taskType = "WRITING_REVISION_ROUND",
            itemVersion = "writing-revision-v1",
            pillar = null,
            scorePercent = assessment.scorePercent,
            dimensionsJson = JSONObject(assessment.dimensionScores).toString(),
            rawEvidenceJson = JSONObject()
                .put("promptId", prompt.promptId)
                .put("roundNumber", step.round.roundNumber)
                .put("outcome", step.outcome.name)
                .put("dimensionDeltas", JSONObject(step.round.dimensionDeltas))
                .put("overallDelta", step.round.overallDelta ?: JSONObject.NULL)
                .put("addressedPreviousFeedback", step.round.addressedPreviousFeedback ?: JSONObject.NULL)
                .put("focusDimensions", org.json.JSONArray(step.focusDimensions))
                .put("feedbackDe", assessment.feedbackDe)
                .put("nextStepDe", assessment.nextStepDe).toString(),
            evaluatorVersion = assessment.evaluatorVersion,
            confidence = assessment.confidence,
            isValid = true,
            promptId = prompt.promptId,
            skillDomain = prompt.skill
        )
    }

    fun getAuthenticListeningMissions() = curriculum.getAuthenticListeningMissions()

    fun getReadingPassages() = curriculum.getReadingPassages()

    fun getModuleById(id: String) = curriculum.getModuleById(id)

    fun getModulesForPillar(pillar: C1Pillar) = curriculum.getModulesForPillar(pillar)

    fun getModuleForPillar(pillar: C1Pillar) = curriculum.getModuleForPillar(pillar)

    fun getRepoUnitById(unitId: String) = curriculum.getRepoUnitById(unitId)

    fun getAllRepoUnits() = curriculum.getAllRepoUnits()

    fun observeSpeakingRecordings() = dao.observeSpeakingRecordings()

    fun observeWritingSubmissions() = dao.observeWritingSubmissions()

    fun observeLearningObservations() = dao.observeValidLearningObservations()

    /** Saved personal vocabulary feeding the session-queue merge (item 23); empty when unwired. */
    fun observeSavedWords(): kotlinx.coroutines.flow.Flow<List<SavedWordReviewItem>> =
        savedVocabularyDao?.observeWords()
            ?: kotlinx.coroutines.flow.flowOf(emptyList())

    fun observeGeneratedContentVersions() = dao.observeGeneratedContentVersions()

    fun observeAllPillarMastery() = dao.observeAllPillarMastery()

    fun observeErrorPatterns() = dao.observeErrorPatterns()

    fun observeEvpmPredictions() = dao.observeEvpmPredictions()

    /** Cold flow of the learner's position in each track's continuing story. */
    fun observeStoryArcStates() = kotlinx.coroutines.flow.flow {
        emit(storyArcStates())
    }

    /**
     * Narrative continuity: records a completed story scenario against its track's arc and
     * returns the learner's position ("Kapitel N"), so the recurring character's story
     * persists across days instead of each scene standing alone.
     */
    suspend fun recordStoryScenarioProgress(track: String, scenarioId: String): StoryArcProgressEntity? {
        val arc = curriculum.getTrackStoryArcs().firstOrNull { it.contextTrack.name == track }
            ?: return null
        val existing = dao.getStoryArcProgressOnce().firstOrNull { it.contextTrack == track }
        val ids = existing?.completedScenarioIds?.split(",")?.filter { it.isNotBlank() }?.toMutableList()
            ?: mutableListOf()
        if (scenarioId !in ids) ids.add(scenarioId)
        val updated = StoryArcProgressEntity(
            contextTrack = track,
            arcTitleDe = arc.arcTitleDe,
            recurringCharacterDe = arc.recurringCharacterDe,
            completedScenarioIds = ids.joinToString(","),
            lastBeatAt = System.currentTimeMillis()
        )
        dao.upsertStoryArcProgress(updated)
        return updated
    }

    suspend fun storyArcStates(): List<StoryArcState> {
        val arcs = curriculum.getTrackStoryArcs()
        if (arcs.isEmpty()) return emptyList()
        val progress = dao.getStoryArcProgressOnce().associateBy { it.contextTrack }
        val totalScenarios = arcs.size.coerceAtLeast(1)
        return arcs.map { arc ->
            val done = progress[arc.contextTrack.name]?.completedScenarioIds
                ?.split(",")?.count { it.isNotBlank() } ?: 0
            StoryArcState(
                arcTitleDe = arc.arcTitleDe,
                recurringCharacterDe = arc.recurringCharacterDe,
                chapter = (done + 1).coerceAtMost(totalScenarios),
                totalChapters = totalScenarios,
                summaryDe = arc.arcSummaryDe
            )
        }
    }

    fun observeSrsStates() = dao.observeSrsStates()

    fun observeRecentLogs() = dao.observeRecentLogs()

    fun observeControllerConfig() = dao.observeControllerConfig()

    fun observeDailyActivity() = dao.observeDailyActivity()

    fun observeMistakeLedger() = dao.observeMistakeLedger()

    fun observePrunedContent() = dao.observePrunedContent()

    fun observeAiSlides() = dao.observeAiSlides()

    fun observeAiVocab() = dao.observeAiVocab()

    fun observeAiQuiz() = dao.observeAiQuiz()

    fun observeOfflineAssessmentQueue() = dao.observeOfflineAssessmentQueue()

    fun observeRepoUnitProgress() = dao.observeRepoUnitProgress()

    fun observeAdaptiveLearningTasks() = dao.observeAdaptiveLearningTasks()

    fun observeAdaptiveTaskPrompts() = dao.observeAdaptiveTaskPrompts()

    suspend fun getPendingAdaptiveTaskForSkill(skillId: String) =
        dao.getPendingAdaptiveTaskForSkill(skillId)

    suspend fun getAiQuizOnce() = dao.getAiQuizOnce()

    suspend fun getAdaptiveTaskPrompts(taskId: String, stage: String, cycleNumber: Int) =
        dao.getAdaptiveTaskPrompts(taskId, stage, cycleNumber)

    suspend fun getAdaptiveTaskEvidence(taskId: String, stage: String, cycleNumber: Int) =
        dao.getAdaptiveTaskEvidence(taskId, stage, cycleNumber)

    suspend fun getSpeakingRecording(recordingId: String) =
        dao.getSpeakingRecording(recordingId)

    suspend fun deleteSpeakingRecording(recordingId: String) {
        ensureInitialized()
        val recording = dao.getSpeakingRecording(recordingId) ?: return
        dao.deleteSpeakingRecording(recordingId)
        recording.assessmentObservationId?.let { dao.deleteLearningObservation(it) }
    }

    suspend fun saveWritingSubmission(
        promptId: String,
        writingType: String,
        draftText: String,
        rewrittenText: String?,
        result: WritingDiagnosticResult
    ) =
        saveWritingSubmissionImpl(promptId, writingType, draftText, rewrittenText, result)

    suspend fun recordControllerDecision(
        decisionType: String,
        selectedAction: String,
        rationale: String,
        observationIds: List<String>,
        createdAt: Long = System.currentTimeMillis(),
        confidence: Float = 1.0f,
        metadataJson: String = "{}"
    ) {
        require(decisionType.isNotBlank() && selectedAction.isNotBlank() && rationale.isNotBlank())
        dao.insertControllerDecisionRecord(
            ControllerDecisionRecordEntity(
                decisionId = UUID.randomUUID().toString(),
                decisionType = decisionType,
                selectedAction = selectedAction,
                rationale = rationale,
                evidenceObservationIdsJson = org.json.JSONArray(observationIds).toString(),
                controllerVersion = "adaptive-controller-v2-irt",
                createdAt = createdAt,
                confidence = confidence.coerceIn(0f, 1f),
                metadataJson = metadataJson
            )
        )
    }

    /**
     * Refit per-tier IRT difficulty offsets from the learner's own answer log (see [IrtCalibration]).
     * Cheap; runs at start and every [IRT_RECALIBRATE_EVERY] answers.
     *
     * Precision pass: also fits per-archetype difficulty offsets and per-tier discriminations
     * (see [ItemCalibration]), the per-pillar Ebbinghaus decay rates and the per-learner target
     * retention (see [MemoryModel]), and the personal RT baseline (see [ResponseTimeModel]).
     */
    suspend fun recalibrateIrt() {
        val logs = dao.getSessionLogsSince(0L)
        if (logs.isEmpty()) return
        val pillars = dao.getAllPillarMasteryOnce()
        if (pillars.isEmpty()) return
        val meanTheta = PsychometricMathEngine.masteryToTheta(pillars.map { it.masteryScore }.average().toFloat())
        PsychometricMathEngine.tierBetaOffsets =
            IrtCalibration.fitTierOffsets(logs.map { it.difficulty to it.isCorrect }, meanTheta)
        val trials = logs.map { ItemCalibration.Trial(it.archetypeId, it.difficulty, it.isCorrect) }
        PsychometricMathEngine.archetypeBetaOffsets = ItemCalibration.fitArchetypeOffsets(trials, meanTheta)
        PsychometricMathEngine.tierDiscriminations = ItemCalibration.fitDiscriminations(trials, meanTheta)
        PsychometricMathEngine.pillarDecayRates = PrecisionGateways.fitPillarDecayRates(logs)
        val reviewOutcomes = logs.sortedBy { it.timestamp }.map { it.isCorrect }
        PsychometricMathEngine.targetRetention = MemoryModel.fitTargetRetention(reviewOutcomes)
        personalRtBaseline = PrecisionGateways.personalRtBaseline(logs)
        answersSinceCalibration = 0
    }

    var answersSinceCalibration = 0

    /** Personal response-time baseline (log-normal), refit in [recalibrateIrt]. */
    @Volatile
    var personalRtBaseline: ResponseTimeModel.RtBaseline? = null
        private set

    /** Preload bundled curriculum off the main thread (parallel parse). */
    fun warmUpCurriculum() = curriculum.warmUp()

    suspend fun ensureInitialized() {
        val existingPillars = dao.getAllPillarMasteryOnce()
        val now = System.currentTimeMillis()
        if (existingPillars.isEmpty()) {
            // Day-1 Profile Seeding (Zero Initial Assessment): initialized from known B2+->C1 learner priors
            val initialPillars = C1Pillar.entries.map { pillar ->
                val (baseScore, initSigma) = placementPriors[pillar] ?: when (pillar) {
                    C1Pillar.NOMINALISIERUNG -> 48f to 20f
                    C1Pillar.SATZGEFUEGE -> 45f to 18f
                    C1Pillar.MODALPARTIKELN -> 46f to 18f
                    C1Pillar.RHETORIK -> 49f to 17f
                    C1Pillar.KONJUNKTIV -> 54f to 16f
                    C1Pillar.NOMEN_VERB -> 56f to 15f
                    // D7 (29 Nov 2026): same Day-1 prior as NOMEN_VERB.
                    C1Pillar.ADJEKTIV_NOMEN -> 56f to 15f
                    C1Pillar.VERB_ADVERB -> 56f to 15f
                }
                PillarMasteryEntity(
                    pillarId = pillar.id,
                    masteryScore = baseScore,
                    confidenceSigma = initSigma,
                    targetDifficultyTier = PsychometricMathEngine.selectDifficultyTier(
                        baseScore, initSigma, currentTier = 2
                    ),
                    attemptsCount = 0,
                    correctCount = 0,
                    recentStreak = 0,
                    visualSlidesCompleted = 0,
                    lastPracticedAt = now
                )
            }
            dao.upsertAllPillarMastery(initialPillars)
        }

        if (dao.getErrorPatternsOnce().isEmpty()) {
            dao.upsertAllErrorPatterns(
                ErrorArchetype.entries.map { ErrorPatternEntity(it.id, 0, 0, 0L) }
            )
        }

        recalibrateIrt()

        val existingConfig = dao.getControllerConfigOnce()
        // diagnosticCalibrated stays FALSE on first run: the placement quiz must set
        // it after a real measurement (applyPlacementResult). No unconditional true.
        if (existingConfig == null) {
            dao.upsertControllerConfig(
                ControllerConfigEntity(
                    id = 1,
                    strategyModeId = ControllerStrategyMode.PARETO_80_20.id,
                    dailyGoalMinutes = 15,
                    minutesToday = 0,
                    streakDays = 0,
                    totalXp = 0,
                    lastActiveEpochDay = currentEpochDay(),
                    diagnosticCalibrated = false,
                    selectedContextTrackId = CONTEXT_TRACK_AUTO
                )
            )
        }
    }

    /** Same Day-1 priors the placement engine uses, shared for consistency. */
    private val placementPriors: Map<C1Pillar, Pair<Float, Float>> = mapOf(
        C1Pillar.NOMINALISIERUNG to (48f to 20f),
        C1Pillar.SATZGEFUEGE to (45f to 18f),
        C1Pillar.MODALPARTIKELN to (46f to 18f),
        C1Pillar.RHETORIK to (49f to 17f),
        C1Pillar.KONJUNKTIV to (54f to 16f),
        C1Pillar.NOMEN_VERB to (56f to 15f),
        // D7 (29 Nov 2026): same Day-1 prior as NOMEN_VERB — same collocation family.
        C1Pillar.ADJEKTIV_NOMEN to (56f to 15f),
        C1Pillar.VERB_ADVERB to (56f to 15f)
    )

    /**
     * Apply a completed placement: write the measured starting mastery per pillar
     * and mark the controller calibrated. Called once from the placement screen
     * after PlacementEngine.score.
     */
    suspend fun applyPlacementResult(result: PlacementEngine.PlacementResult) {
        // 7 Dec 2026: a retake used to zero attempts/correct/streak/slides for every pillar (REPLACE
        // upsert), wiping real practice history. Keep the history, only re-measure the mastery.
        val measured = result.measuredPillars
        if (measured.isEmpty()) return
        val existing = dao.getAllPillarMasteryOnce().associateBy { it.pillarId }
        placementUpdates(measured, existing).forEach { dao.upsertPillarMastery(it) }
        recalibrateIrt()
        val config = dao.getControllerConfigOnce()
        if (config != null && result.calibrated && !config.diagnosticCalibrated) {
            dao.upsertControllerConfig(config.copy(diagnosticCalibrated = true))
        }
    }

    private fun placementUpdates(
        measured: List<PlacementEngine.PlacedPillar>, existing: Map<String, PillarMasteryEntity>
    ): List<PillarMasteryEntity> = measured.map { placed ->
        val prev = existing[placed.pillar.id]
        PillarMasteryEntity(
            pillarId = placed.pillar.id, masteryScore = placed.masteryScore,
            confidenceSigma = placed.confidenceSigma, targetDifficultyTier = placed.targetDifficultyTier,
            attemptsCount = prev?.attemptsCount ?: 0, correctCount = prev?.correctCount ?: 0,
            recentStreak = prev?.recentStreak ?: 0, visualSlidesCompleted = prev?.visualSlidesCompleted ?: 0,
            lastPracticedAt = prev?.lastPracticedAt ?: 0L,
            activityCompletionCount = prev?.activityCompletionCount ?: 0
        )
    }

    private fun checkInUpdates(blended: List<CheckIn.BlendedPillar>, existing: Map<String, PillarMasteryEntity>) = blended.mapNotNull { b ->
        existing[b.pillar.id]?.let { prev ->
            prev.copy(
                masteryScore = b.after,
                confidenceSigma = b.sigmaAfter,
                targetDifficultyTier = PsychometricMathEngine.selectDifficultyTier(b.after, b.sigmaAfter, prev.targetDifficultyTier)
            )
        }
    }

    private fun placementCompletionId(state: PlacementCat.State, checkIn: Boolean): String {
        val hash = java.security.MessageDigest.getInstance("SHA-256")
            .digest(state.encode().toByteArray(Charsets.UTF_8)).joinToString("") { "%02x".format(it.toInt() and 0xff) }
        return "placement:${if (checkIn) "check-in" else "initial"}:$hash"
    }

    /** A prior receipt proves this saved run already completed. It never supplies a new score. */
    suspend fun priorPlacementCompletion(
        oldAssessedState: PlacementCat.State,
        checkIn: Boolean,
        expectedVersion: String = "placement-completion-v1"
    ): ControllerDecisionRecordEntity? =
        dao.getControllerDecisionById(placementCompletionId(oldAssessedState, checkIn))?.takeIf {
            it.decisionType == "PLACEMENT_COMPLETION" && it.controllerVersion == expectedVersion &&
                it.selectedAction == (if (checkIn) "check-in" else "placement")
        }

    /** Visible completion path: Room mastery + receipt are atomic; each history file uses that receipt as its dedupe key. */
    suspend fun completePlacementMeasurement(
        state: PlacementCat.State,
        result: PlacementEngine.PlacementResult,
        checkIn: Boolean,
        historyDir: java.io.File,
        nowMs: Long = System.currentTimeMillis(),
        oldAssessedState: PlacementCat.State? = null,
        preDictationHoldState: PlacementCat.State? = null
    ): String? {
        val prior = oldAssessedState?.let { priorPlacementCompletion(it, checkIn) }
            ?: preDictationHoldState?.let {
                priorPlacementCompletion(it, checkIn, CheckInProgress.PRE_DICTATION_HOLD_COMPLETION_VERSION)
            }
        prior?.let { receipt ->
            return receipt.rationale.takeIf { checkIn }
        }
        if (!result.hasMeasuredEvidence) return if (checkIn) CheckIn.blendSentence(emptyList()) else null
        val completionId = placementCompletionId(state, checkIn)
        val known = dao.getControllerDecisionById(completionId)
        val receipt = known ?: run {
            val existing = dao.getAllPillarMasteryOnce().associateBy { it.pillarId }
            val current = result.measuredPillars.mapNotNull { placed ->
                existing[placed.pillar.id]?.let { placed.pillar to (it.masteryScore to it.confidenceSigma) }
            }.toMap()
            val blended = if (checkIn) CheckIn.blend(current, result) else emptyList()
            val updates = if (checkIn) checkInUpdates(blended, existing) else placementUpdates(result.measuredPillars, existing)
            val proposed = ControllerDecisionRecordEntity(
                decisionId = completionId, decisionType = "PLACEMENT_COMPLETION",
                selectedAction = if (checkIn) "check-in" else "placement",
                rationale = if (checkIn) CheckIn.blendSentence(blended) else "Answered placement areas only.",
                evidenceObservationIdsJson = "[]", controllerVersion = CheckInProgress.COMPLETION_VERSION, createdAt = nowMs
            )
            dao.commitPlacementCompletion(proposed, updates, !checkIn && result.calibrated).also {
                if (it == proposed && updates.isNotEmpty()) recalibrateIrt()
            }
        }
        // An already-completed legacy receipt cannot backfill today's differently scoped estimate.
        if (receipt.controllerVersion == CheckInProgress.COMPLETION_VERSION) {
            kotlinx.coroutines.withContext(kotlinx.coroutines.Dispatchers.IO) {
                CheckInProgress.recordMeasurement(historyDir, result, receipt.createdAt, receipt.decisionId)
            }
        }
        return receipt.rationale.takeIf { checkIn }
    }

    /**
     * Check-in blend (10 Dec 2026): nudge each measured pillar's mastery toward the check-in estimate, damped, see
     * [CheckIn.blend]. History, streaks and last-practised time are kept; the tier is re-derived from the new mastery.
     * Does not touch the placement flag. Returns what moved, for the result screen.
     */
    suspend fun applyCheckInBlend(result: PlacementEngine.PlacementResult): List<CheckIn.BlendedPillar> {
        val existing = dao.getAllPillarMasteryOnce().associateBy { it.pillarId }
        val current = result.placedPillars.mapNotNull { placed ->
            existing[placed.pillar.id]?.let { placed.pillar to (it.masteryScore to it.confidenceSigma) }
        }.toMap()
        val blended = CheckIn.blend(current, result)
        checkInUpdates(blended, existing).forEach { dao.upsertPillarMastery(it) }
        if (blended.isNotEmpty()) recalibrateIrt()
        return blended
    }

    /** Whether a measured placement has been completed (drives the first-run gate). */
    suspend fun isPlacementPending(): Boolean =
        dao.getControllerConfigOnce()?.diagnosticCalibrated != true


    fun projectAuthenticArticleLesson(
        lesson: com.example.data.local.AuthenticLessonEntity,
        stages: List<com.example.data.local.AuthenticLessonStageEntity>,
        learningObservations: List<LearningObservationEntity>,
        orderedSrs: List<PrioritizedSrsCard>
    ): List<DailySessionBeat> {
        val config = runCatching { JSONObject(lesson.validatedPayloadJson) }.getOrNull() ?: return emptyList()
        val produceStageId = lesson.lessonId + "_stage_" + SessionPhase.PRODUCE.ordinal
        val produceEvidence = learningObservations.firstOrNull {
            it.observationId == "lesson-evidence:" + produceStageId && it.isValid
        }?.let { runCatching { JSONObject(it.rawEvidenceJson) }.getOrNull() }
        val originalResponse = produceEvidence?.optString("response").orEmpty()
        val originalFeedback = produceEvidence?.optString("feedbackDe").orEmpty()
        val originalNextStep = produceEvidence?.optString("nextStepDe").orEmpty()
        val objective = config.optString("objectiveDe").ifBlank {
            "Einen authentischen Artikel verstehen und die Sprache eigenständig verwenden."
        }
        val sourceId = lesson.resourceId

        val articleStages = stages.asSequence()
            .filter { it.lessonId == lesson.lessonId && it.status != "COMPLETED" }
            .sortedBy { it.ordinal }
            .mapNotNull { stage ->
                val phase = SessionPhase.LOOP.getOrNull(stage.ordinal) ?: return@mapNotNull null
                val payload = runCatching { JSONObject(stage.payloadJson) }.getOrNull() ?: return@mapNotNull null
                val skill = C1SkillDomain.fromId(stage.skillId) ?: return@mapNotNull null
                val isRefine = phase == SessionPhase.REFINE
                if (isRefine && originalResponse.isBlank()) return@mapNotNull null
                val taskContext = payload.optString("contextDe")
                val publisherExcerpt = config.optString("sourceExcerptDe")
                val publisherEvidence = if (
                    config.optString("sourceEvidenceType") == "PUBLISHER_BODY_EXCERPT" &&
                    publisherExcerpt.length >= 180
                ) {
                    "PUBLISHER-ORIGINALAUSZUG (WÖRTLICH, NICHT KI-GENERIERT):\\n$publisherExcerpt"
                } else {
                    ""
                }
                val context = buildString {
                    if (taskContext.isNotBlank()) append(taskContext)
                    if (phase == SessionPhase.PRODUCE || isRefine) {
                        if (publisherEvidence.isNotBlank()) {
                            if (isNotEmpty()) append("\\n\\n")
                            append(publisherEvidence)
                        }
                    }
                    if (isRefine) {
                        if (isNotEmpty()) append("\\n\\n")
                        append("DEINE ERSTFASSUNG AUS DEM PRODUKTIONS-SCHRITT:\\n")
                        append(originalResponse.take(4000))
                        if (originalFeedback.isNotBlank()) {
                            append("\\n\\nBEWERTUNG DES COACHS:\\n")
                            append(originalFeedback.take(2000))
                        }
                        if (originalNextStep.isNotBlank()) {
                            append("\\n\\nKONKRETER NÄCHSTER SCHRITT:\\n")
                            append(originalNextStep.take(1000))
                        }
                    }
                }
                val title = payload.optString("titleDe").ifBlank { lesson.sourceTitle }
                val instruction = payload.optString("instructionDe").ifBlank {
                    payload.optString("modifiedConstraintDe")
                }
                val prompt = AdaptiveProductionPrompt(
                    promptId = stage.stageId,
                    promptIndex = stage.ordinal,
                    skill = skill,
                    titleDe = title,
                    contextDe = context,
                    instructionDe = instruction,
                    targetObjectiveDe = payload.optString("objectiveDe").ifBlank { objective },
                    sourceResourceTitle = lesson.sourceTitle,
                    sourceResourceUrl = lesson.sourceUrl,
                    sourceResourceAccessNote = payload.optString("sourceResourceAccessNote").ifBlank { null },
                    sourceResourceId = payload.optString("sourceResourceId").ifBlank { sourceId }
                )
                val beatType = runCatching {
                    DailyBeatType.valueOf(payload.optString("beatType"))
                }.getOrDefault(DailyBeatType.ADAPTIVE_PRODUCTION)
                val pillar = C1Pillar.entries.firstOrNull { it.id == payload.optString("targetPillar") }
                    ?: C1Pillar.RHETORIK
                val seconds = payload.optInt("playableDurationSeconds", stage.estimatedMinutes * 60)
                    .coerceIn(30, 60 * 60)
                DailySessionBeat(
                    id = "beat_${stage.stageId}",
                    sectorNumber = stage.ordinal + 1,
                    beatType = beatType,
                    title = title,
                    controllerReason = payload.optString("controllerReason")
                        .ifBlank { "Lernaufgabe auf Basis der authentischen Quelle ${lesson.sourceTitle}" },
                    estimatedMinutes = SessionActivityDurationEstimator.ceilMinutes(seconds),
                    targetPillar = pillar,
                    evPerMinute = payload.optDouble("evPerMinute", 16.0).toFloat(),
                    adaptation = BeatAdaptationSpec(
                        adaptationBadge = payload.optString("adaptationBadge").ifBlank { "AUTHENTISCHE QUELLE" },
                        modifiedConstraintDe = payload.optString("modifiedConstraintDe").ifBlank { instruction },
                        targetLatencySeconds = payload.optInt("targetLatencySeconds", 9),
                        recommendedAudioRate = payload.optDouble("recommendedAudioRate", 1.0).toFloat(),
                        scaffoldingLevel = payload.optInt("scaffoldingLevel", 1)
                    ),
                    adaptiveProductionPrompts = listOf(prompt),
                    authenticLessonId = lesson.lessonId,
                    authenticLessonStageId = stage.stageId,
                    authenticLessonStageOrdinal = stage.ordinal,
                    sessionPhase = phase,
                    sessionProfileId = SessionProfile.READING.id,
                    sessionObjectiveDe = objective,
                    sessionAnchorId = sourceId,
                    sourceLinkedAnchorId = sourceId,
                    sourceProvenanceDe = "Authentischer Beitrag von ${lesson.sourceTitle}",
                    playableDurationSeconds = seconds,
                    anchorImageUrl = payload.optString("anchorImageUrl").ifBlank { null },
                    anchorImageCreditDe = payload.optString("anchorImageCreditDe").ifBlank { null }
                )
            }.toList()

        // Saved words keep the source title/URL from the native article reader.
        // Only reviews tied to this exact article enter its Retain phase.
        val articleUrl = lesson.sourceUrl.trimEnd('/')
        val sourceLinkedCards = orderedSrs.filter { entry ->
            entry.card.sourceUrl?.trimEnd('/') == articleUrl
        }.take(3)
        val retainBeat = if (sourceLinkedCards.isEmpty()) {
            emptyList()
        } else {
            val averageRetrievability = sourceLinkedCards.map { it.retrievabilityPercent }.average().toFloat()
            val lapseCount = sourceLinkedCards.sumOf { it.state?.lapses ?: 0 }
            listOf(
                DailySessionBeat(
                    id = "beat_${lesson.lessonId}_source_srs",
                    sectorNumber = SessionPhase.RETAIN.ordinal + 1,
                    beatType = DailyBeatType.SRS_VOCAB_BURST,
                    title = "Wortschatz aus deinem Artikel",
                    controllerReason = "${sourceLinkedCards.size} gespeicherte Ausdrücke aus ${lesson.sourceTitle} · fällige Wiederholung",
                    estimatedMinutes = 3,
                    targetPillar = sourceLinkedCards.first().card.pillar,
                    evPerMinute = 14f + ((92f - averageRetrievability).coerceAtLeast(0f) * 0.24f) + lapseCount * 3.4f,
                    adaptation = BeatAdaptationSpec(
                        adaptationBadge = "RETENTION · DEINE QUELLE",
                        modifiedConstraintDe = "Rufe zuerst Bedeutung und Verwendung aus dem Gedächtnis ab. Bilde danach einen neuen Satz, bevor du die Karte bewertest.",
                        targetLatencySeconds = 5,
                        recommendedAudioRate = 1f,
                        scaffoldingLevel = 1
                    ),
                    srsCards = sourceLinkedCards,
                    authenticLessonId = lesson.lessonId,
                    authenticLessonStageOrdinal = SessionPhase.RETAIN.ordinal,
                    sessionPhase = SessionPhase.RETAIN,
                    sessionProfileId = SessionProfile.READING.id,
                    sessionObjectiveDe = objective,
                    sessionAnchorId = sourceId,
                    sourceLinkedAnchorId = sourceId,
                    sourceProvenanceDe = "Gespeicherter Wortschatz aus ${lesson.sourceTitle}",
                    playableDurationSeconds = 180
                )
            )
        }
        return articleStages + retainBeat
    }


    suspend fun buildMasterControlState(
        pillars: List<PillarMasteryEntity>,
        errorPatterns: List<ErrorPatternEntity>,
        srsStates: List<SrsCardStateEntity>,
        recentLogs: List<DiagnosticSessionLogEntity>,
        configEntity: ControllerConfigEntity?,
        mistakes: List<MistakeLedgerEntity> = emptyList(),
        prunedItems: List<PrunedContentEntity> = emptyList(),
        aiSlides: List<AiGeneratedSlideEntity> = emptyList(),
        aiVocab: List<AiGeneratedVocabEntity> = emptyList(),
        aiQuiz: List<AiGeneratedQuizEntity> = emptyList(),
        unitProgress: List<RepoUnitProgressEntity> = emptyList(),
        stintOffset: Int = 0,
        commanderOverride: CommanderOverrideConfig = CommanderOverrideConfig(),
        learningObservations: List<LearningObservationEntity> = emptyList(),
        adaptiveTasks: List<AdaptiveLearningTaskEntity> = emptyList(),
        adaptiveTaskPrompts: List<AdaptiveTaskPromptEntity> = emptyList(),
        dailyActivity: List<DailyActivityEntity> = emptyList(),
        authenticLessons: List<com.example.data.local.AuthenticLessonEntity> = emptyList(),
        authenticLessonStages: List<com.example.data.local.AuthenticLessonStageEntity> = emptyList(),
        savedWords: List<SavedWordSenseEntity> = emptyList(),
        practicePreferences: LearnerPracticePreferences = LearnerPracticePreferences(),
        evpmPredictions: List<ControllerDecisionRecordEntity> = emptyList(),
        declaredInterestTopics: Set<String> = emptySet(),
        coachFeedbackRequests: List<CoachFeedbackRequest> = emptyList(),
        lastSessionPillars: Set<C1Pillar> = emptySet(),
        fieldTrackIds: List<String> = emptyList(),
        personalisationProfile: PersonalisationProfile = PersonalisationProfile()
    ): MasterControlState {
        val now = System.currentTimeMillis()
        val todayEpochDay = currentEpochDay()
        val evpmCalibration = computeEvpmCalibration(pillars, evpmPredictions, learningObservations, now)
        val recentStudyDaysActive = computeRecentStudyDays(dailyActivity, todayEpochDay)
        val config = configEntity ?: ControllerConfigEntity(
            1, ControllerStrategyMode.PARETO_80_20.id, 15, 0, 0, 0, currentEpochDay(), true, CONTEXT_TRACK_AUTO
        )
        val isAutoRotateTrack = config.selectedContextTrackId.equals(CONTEXT_TRACK_AUTO, ignoreCase = true) ||
            config.selectedContextTrackId.isBlank()
        val selectedTrack = if (isAutoRotateTrack) {
            // Fachgebiete (3 Dec 2026, Instinct): with fields selected, auto rotation cycles
            // only through their tracks, so several fields alternate per stint.
            val order = fieldTrackIds.map { ContextTrack.fromId(it) }.ifEmpty { AUTO_ROTATION_ORDER }
            order[stintOffset.coerceAtLeast(0) % order.size]
        } else {
            ContextTrack.fromId(config.selectedContextTrackId)
        }
        val strategyMode = ControllerStrategyMode.entries.find { it.id == config.strategyModeId }
            ?: ControllerStrategyMode.PARETO_80_20

        val prunedIdSet = prunedItems.map { it.contentId }.toSet()
        // 12 Dec 2026: only recently seen open mistakes steer the plan (MistakeActivityPolicy).
        val unresolvedMistakes = MistakeActivityPolicy.active(mistakes, now)
        val resolvedMistakesCount = mistakes.count { it.isResolved }
        val mistakesByPillar = unresolvedMistakes.groupBy { it.pillarId }
        val skillEvidence = AdaptiveRemediationPlanner.summarize(learningObservations)
        // Outcome-learned gap weighting: refresh the planner's weight from the evidence
        // before building the plan (shrunk toward 0.14, bounded 0.05..0.30).
        SkillGapPlanner.setLearnedGapWeight(skillEvidence)
        val activeAdaptiveTask = adaptiveTasks
            .filter { it.status == ADAPTIVE_TASK_PENDING && it.dueAt <= now }
            .minByOrNull { it.dueAt }
        val generatedPlan = AdaptiveRemediationPlanner.createPlan(skillEvidence)
        val remediationPlan = activeAdaptiveTask?.let(AdaptiveRemediationPlanner::toPlan)
            ?: generatedPlan?.takeUnless { unresolvedMistakes.isNotEmpty() && it.evidenceCount == 0 }
        val learnerEvidenceReport = LearnerEvidenceEngine.build(
            observations = learningObservations,
            mistakes = mistakes,
            nowMillis = now,
            plannedSkillMix = remediationPlan?.skill?.let { listOf(it) } ?: emptyList()
        )
        val activeProductionPrompts = activeAdaptiveTask?.let { task ->
            adaptiveTaskPrompts
                .filter {
                    it.taskId == task.taskId &&
                        it.stage == task.stage &&
                        it.cycleNumber == task.cycleNumber
                }
                .sortedBy { it.promptIndex }
                .mapNotNull { prompt ->
                    val skill = C1SkillDomain.fromId(prompt.skillId) ?: return@mapNotNull null
                    AdaptiveProductionPrompt(
                        promptId = prompt.promptId,
                        promptIndex = prompt.promptIndex,
                        skill = skill,
                        titleDe = prompt.titleDe,
                        contextDe = prompt.contextDe,
                        instructionDe = prompt.instructionDe,
                        targetObjectiveDe = prompt.targetObjectiveDe,
                        sourceResourceTitle = prompt.sourceResourceTitle,
                        sourceResourceUrl = prompt.sourceResourceUrl
                    )
                }
        }.orEmpty()

        val (errorSnapshots, dominantError) = buildErrorSnapshots(errorPatterns, now)

        val aiSlidesByPillar = aiSlides.groupBy { it.pillarId }
        val pillarMap = pillars.associateBy { it.pillarId }

        val pillarProjection = projectPillarDiagnostics(
            pillars = pillars,
            pillarMap = pillarMap,
            mistakesByPillar = mistakesByPillar,
            aiSlidesByPillar = aiSlidesByPillar,
            now = now,
            curriculum = curriculum,
            selectedTrack = selectedTrack,
            strategyMode = strategyMode,
            skillEvidence = skillEvidence
        )
        val snapshots = pillarProjection.snapshots
        val pillarSnapMap = snapshots.associateBy { it.pillar }
        val vitalLeveragePercent = pillarProjection.vitalLeveragePercent
        val overallIndex = pillarProjection.overallIndex
        val cefrLevel = pillarProjection.cefrLevel
        val hasScoredSkillEvidence = pillarProjection.hasScoredSkillEvidence
        val mergedVocab = buildActiveVocabList(aiVocab, prunedIdSet, curriculum, geminiService, savedWords)
        val suspendedLeeches = try { srsSchedulingConfigProvider().suspendedCardIds() } catch (_: Exception) { emptySet() }
        val srsProjection = prioritizeSrsCards(
            mergedVocab = if (suspendedLeeches.isEmpty()) mergedVocab else mergedVocab.filter { it.id !in suspendedLeeches },
            srsStates = srsStates,
            snapshots = snapshots,
            now = now,
            vocabularyRanker = vocabularyRanker,
            learningObservations = learningObservations,
            unresolvedMistakes = unresolvedMistakes,
            targetRetention = srsSchedulingConfigProvider().targetRetention,
            shortSessionRecallFloor = srsSchedulingConfigProvider().shortSessionRecallFloor
        )
        val orderedSrs = srsProjection.orderedSrs
        val dueCount = srsProjection.dueCount
        val reviewDueCount = srsProjection.reviewDueCount
        val newCardsCount = srsProjection.newCardsCount

        // Step 3: Multi-Signal Drift-Diffusion Cognitive Load & Precision Diagnostics
        val trackedRetrievabilities = srsStates.map { PsychometricMathEngine.computeCustomSrsRetrievability(it, now) }
        val (cognitiveLoad, rawPrecisionTelemetry) = PsychometricMathEngine.analyzeSessionTelemetry(
            logs = recentLogs,
            pillarSigmas = snapshots.map { it.confidenceSigma },
            srsRetrievabilities = trackedRetrievabilities
        )

        val orderedModules = prioritizeVisualModules(
            snapshots = snapshots,
            aiSlidesByPillar = aiSlidesByPillar,
            prunedIdSet = prunedIdSet,
            evpmBeatMultipliers = evpmCalibration.multipliersByBeatType,
            curriculum = curriculum
        )

        val minutesSaved = prunedItems.sumOf { it.minutesSaved }
        val totalAiAdded = aiSlides.size + aiVocab.size + aiQuiz.size
        val paretoSummary = ParetoSummary(
            vitalPillars = snapshots.take(2).map { it.pillar },
            vitalGainSharePercent = vitalLeveragePercent,
            activeMistakesCount = unresolvedMistakes.size,
            resolvedMistakesCount = resolvedMistakesCount,
            prunedItemsCount = prunedItems.size,
            minutesSavedByPruning = minutesSaved,
            aiAddedContentCount = totalAiAdded,
            headlineSummary = "Focusing on ${snapshots[0].pillar.shortLabel} & ${snapshots[1].pillar.shortLabel} drives $vitalLeveragePercent% of your next C1 score jump."
        )

        val repoUnitProjection = projectRepoUnits(
            unitProgress = unitProgress,
            pillarSnapMap = pillarSnapMap,
            curriculum = curriculum
        )
        val progressMap = repoUnitProjection.progressMap
        val allPrioritizedRepoUnits = repoUnitProjection.allPrioritizedRepoUnits
        val stagesRoadmap = repoUnitProjection.stagesRoadmap
        val sortedRepoUnits = repoUnitProjection.sortedRepoUnits
        val topVitalRepoUnit = repoUnitProjection.topVitalRepoUnit

        // Fachgebiet (3 Dec 2026, Instinct): Lane O's lean field-scenario overlays join
        // the Tagesplan pool here, at read time, so the personalized library's content
        // contract (audio spec, comprehension tasks, register alternatives) keeps
        // applying only to the full-shape base and year-pack exercises. Only overlays
        // matching the profile join: with an empty profile or no match the pool is
        // exactly the library, and prioritized == library still holds.
        val personalizedLib = curriculum.getPersonalizedLibrary().let { lib ->
            val overlays = personalisationProfile.pick(curriculum.getFieldExercises(), requireMatch = true) { it.tags }
            if (overlays.isEmpty()) lib else lib.copy(exercises = (lib.exercises + overlays).distinctBy { it.id })
        }
        val prioritizedPersonalized = prioritizePersonalizedExercises(
            library = personalizedLib,
            progressMap = progressMap,
            pillarSnapMap = pillarSnapMap,
            translationRiskDetected = rawPrecisionTelemetry.translationRiskDetected,
            selectedTrack = selectedTrack,
            unresolvedMistakes = unresolvedMistakes,
            profile = personalisationProfile
        )

        val directive = synthesizeDirective(
            calibrated = config.diagnosticCalibrated,
            snapshots = snapshots,
            orderedModules = orderedModules,
            topRepoUnit = topVitalRepoUnit,
            topPersonalized = prioritizedPersonalized.firstOrNull(),
            selectedTrack = selectedTrack,
            unresolvedMistakes = unresolvedMistakes,
            dominantError = dominantError,
            cognitiveLoad = cognitiveLoad,
            strategyMode = strategyMode,
            dueCount = dueCount,
            overallIndex = overallIndex,
            profile = personalisationProfileProvider(),
            sessionIndex = snapshots.size
        )

        val readinessProjection = projectReadiness(
            skillEvidence = skillEvidence,
            pillarSnapMap = pillarSnapMap
        )
        val functionalReadiness = readinessProjection.functionalReadiness
        val hasFunctionalReadinessEvidence = readinessProjection.hasFunctionalReadinessEvidence
        val readiness = readinessProjection.readiness
        val hasExamReadinessEvidence = readinessProjection.hasExamReadinessEvidence

        // Step 7: State-of-the-Art EVPM Stint Sequence Optimizer & Content Adapter
        val activeQuizSync = buildActiveQuizListSync(aiQuiz, prunedIdSet)
        val mediaMissions = curriculum.getMediaImmersionMissions()
        val completedMediaIds = unitProgress
            .filter { it.unitId.startsWith("media_") }
            .map { it.unitId.removePrefix("media_") }
            .toSet()

        val completedDiscussionTopicIds = loadCompletedDiscussionTopicIds()
        val focusAbilities = AdaptiveRemediationPlanner.abilities(learningObservations, now)
        val fluencyFocus = LearnerFocus.active(focusAbilities)
        val stintPlan = StintSequenceOptimizer.buildOptimalStint(
            dailyGoalMinutes = config.dailyGoalMinutes,
            calibrated = config.diagnosticCalibrated,
            coachAdjustments = CoachFeedbackPolicy.adjustments(coachFeedbackRequests, now),
            plannerWeights = srsSchedulingConfigProvider().plannerWeights,
            planObserver = srsSchedulingConfigProvider().planObserver,
            lastSessionPillars = lastSessionPillars,
            snapshots = snapshots,
            unresolvedMistakes = unresolvedMistakes,
            dominantError = dominantError,
            cognitiveLoad = cognitiveLoad,
            translationRiskDetected = rawPrecisionTelemetry.translationRiskDetected,
            strategyMode = strategyMode,
            prioritizedPersonalized = prioritizedPersonalized,
            prioritizedRepoUnits = sortedRepoUnits,
            orderedSrs = orderedSrs.filter { entry ->
                entry.isDue || (entry.state?.lapses ?: 0) > 0 ||
                    practicePreferences.includeUpcomingReview(entry.state?.lastReviewedAt ?: 0L, now)
            },
            activeQuizPool = activeQuizSync,
            footballList = curriculum.getFootballScenarios(),
            mediationList = curriculum.getMediations(),
            selectedTrack = selectedTrack,
            isAutoRotateTrack = isAutoRotateTrack,
            stintOffset = stintOffset,
            mediaMissions = mediaMissions,
            completedMediaIds = completedMediaIds,
            commanderOverride = commanderOverride,
            remediationPlan = remediationPlan,
            adaptiveTask = activeAdaptiveTask,
            adaptiveProductionPrompts = activeProductionPrompts,
            writingPrompts = curriculum.getWritingPrompts(),
            readingPassages = curriculum.getReadingPassages(),
            authenticListeningMissions = curriculum.getAuthenticListeningMissions(),
            weekdayFocusSkills = WeeklyRhythm.focusSkillsForEpochDay(todayEpochDay),
            declaredInterestTopics = declaredInterestTopics,
            liveDiscoverPick = com.example.data.resource.LiveResourcePool.pick(
                remediationPlan?.skill,
                stintOffset
            ),
            speakingPrompts = curriculum.getSpeakingPrompts(),
            realVideo = com.example.data.resource.LiveVideoPool.attachmentFor(
                WeeklyRhythm.focusSkillsForEpochDay(todayEpochDay), todayEpochDay.toInt(), declaredInterestTopics
            ),
            realText = com.example.data.resource.LiveTextPool.attachmentFor(todayEpochDay, declaredInterestTopics),
            dueGrammarPatternIds = try { srsSchedulingConfigProvider().dueGrammarPatternIds() } catch (_: Exception) { emptySet() },
            // 12 Dec 2026: the learner's stated focus (speaking + fast informal listening) leads until measured at target.
            skillGapBonuses = LearnerFocus.merge(
                SkillGapPlanner.bonuses(skillEvidence, now, focusAbilities),
                LearnerFocus.merge(LearnerFocus.bonuses(fluencyFocus, todayEpochDay), LearnerPriors.bonuses(focusAbilities))
            ),
            fluencyFocus = fluencyFocus,
            tempoClips = try { srsSchedulingConfigProvider().tempoClips() } catch (_: Exception) { emptyList() },
            authenticLessonBeats = projectAuthenticLesson(
                authenticLessons.firstOrNull { it.epochDay == todayEpochDay }, authenticLessonStages,
                snapshots.filter { it.mastery < 72f }.map { it.pillar }.toSet(), todayEpochDay,
                config.dailyGoalMinutes, learningObservations, orderedSrs
            ),
            evpmMultipliers = evpmCalibration.multipliersByBeatType,
            completedDiscussionTopicIds = completedDiscussionTopicIds,
            // Authentic-content-first (owner directive, 1 Dec 2026): source-grounded
            // writing prompts from the curated anchor mapping override the generic
            // unit writing task when present; empty mapping keeps current behavior.
            anchorWritingPrompts = curriculum.getAllAuthenticAnchors()
                .mapNotNull { anchor ->
                    anchor.writingPromptDe.takeIf { it.isNotBlank() }?.let { anchor.unitId to it }
                }.toMap()
        )

        // Persist each beat's predicted EVPM so a later plan build can score the
        // prediction against realized outcomes (prediction-vs-outcome feedback loop).
        val predictionsToRecord = stintPlan.orderedBeats.map { beat ->
            EvpmCalibrationEngine.predictionRecord(
                decisionId = java.util.UUID.randomUUID().toString(),
                beatType = beat.beatType,
                predictedEvPerMinute = beat.evPerMinute,
                predictedAt = now,
                controllerVersion = "adaptive-controller-v2-irt"
            )
        }
        // Bug sweep 12 Dec 2026: the plan is rebuilt every minute while the app is open and after every answer, and
        // each rebuild used to insert one prediction per beat. The table grew without bound and calibration re-read
        // and paired all of it (quadratic) on every rebuild, so the app slowed down over weeks. Record a plan only
        // when it differs from the last recorded one, and prune predictions past the calibration horizon.
        val predictionKey = EvpmCalibrationEngine.planKey(stintPlan.orderedBeats, now)
        val recordPredictions = predictionsToRecord.isNotEmpty() && predictionKey != lastRecordedPredictionKey
        if (recordPredictions) {
            lastRecordedPredictionKey = predictionKey
            runCatching { dao.deleteEvpmPredictionsBefore(now - EvpmCalibrationEngine.PREDICTION_RETENTION_MS) }
        }
        if (recordPredictions) {
            // D-37 (29 Nov 2026): the insert runs directly in this suspend function
            // instead of a fire-and-forget MainScope launch. The old scope was never
            // cancelled with the controller, so the write could outlive the plan
            // build; the DAO call is suspend and this function is suspend, so no
            // extra scope is needed. Still best-effort (runCatching): a failed
            // prediction write must not fail the plan build.
            runCatching { dao.insertControllerDecisionRecords(predictionsToRecord) }
        }

        val finalPrecisionTelemetry = rawPrecisionTelemetry.copy(
            reorderedSectorsReason = stintPlan.decisionHeadlineDe,
            activeContentModificationsCount = stintPlan.modificationsCount
        )

        val topBeat = stintPlan.orderedBeats.firstOrNull()
        val topVitalSnap = snapshots.first()
        val decisionFeed = buildControllerDecisionFeed(
            commanderEnabled = commanderOverride.commanderEnabled,
            decisionHeadlineDe = stintPlan.decisionHeadlineDe,
            topBeatEvPerMinute = topBeat?.evPerMinute,
            finalPrecisionTelemetry = finalPrecisionTelemetry,
            dueCount = dueCount,
            unresolvedMistakes = unresolvedMistakes,
            prunedItems = prunedItems,
            minutesSaved = minutesSaved,
            isAutoRotateTrack = isAutoRotateTrack,
            selectedTrack = selectedTrack,
            profile = personalisationProfileProvider()
        )

        val briefing = buildDiagnosticBriefing(
            functionalReadiness = functionalReadiness,
            readiness = readiness,
            cefrLevel = cefrLevel,
            finalPrecisionTelemetry = finalPrecisionTelemetry,
            selectedTrack = selectedTrack,
            isAutoRotateTrack = isAutoRotateTrack,
            unresolvedMistakes = unresolvedMistakes,
            skillEvidence = skillEvidence,
            remediationPlan = remediationPlan,
            prunedItems = prunedItems,
            minutesSaved = minutesSaved,
            profile = personalisationProfileProvider()
        )


        return MasterControlState(
            overallC1Index = overallIndex,
            cefrLevel = cefrLevel,
            functionalC1ReadinessPercent = functionalReadiness,
            examReadinessPercent = readiness,
            precisionTelemetry = finalPrecisionTelemetry,
            selectedContextTrack = selectedTrack,
            isAutoRotateTrack = isAutoRotateTrack,
            strategyMode = strategyMode,
            cognitiveLoad = cognitiveLoad,
            calibrated = config.diagnosticCalibrated,
            paretoSummary = paretoSummary,
            pillarSnapshots = snapshots,
            pillarReadiness = snapshots.map { snap ->
                // Readiness = mastery minus a 2σ uncertainty discount, floored at 0.
                // A pillar drilled once shows honest low readiness, not false confidence.
                val discount = (2.0 * snap.confidenceSigma).roundToInt()
                PillarReadiness(
                    pillar = snap.pillar,
                    masteryPercent = snap.mastery.roundToInt(),
                    readinessPercent = (snap.mastery.roundToInt() - discount).coerceIn(0, 100),
                    attemptsCount = snap.attemptsCount,
                    isWeakPoint = snap.mastery.roundToInt() < 60 || snap.unresolvedMistakesCount > 3
                )
            },
            stagesRoadmap = stagesRoadmap,
            prioritizedRepoUnits = sortedRepoUnits,
            personalizedLibrary = personalizedLib,
            prioritizedPersonalizedExercises = prioritizedPersonalized,
            mediaMissions = mediaMissions,
            yearAuditReport = curriculum.getYearAuditReport(),
            conversations = curriculum.getConversations(),
            mediations = curriculum.getMediations(),
            footballScenarios = curriculum.getFootballScenarios(),
            errorStats = errorSnapshots,
            dominantErrorArchetype = dominantError,
            unresolvedMistakes = unresolvedMistakes,
            resolvedMistakes = mistakes.filter { it.isResolved },
            prunedItems = prunedItems,
            directive = directive,
            dailySessionQueue = stintPlan.orderedBeats,
            sessionPlan = stintPlan.sessionPlan,
            availableSessionBeats = stintPlan.availableBeats,
            orderedModules = orderedModules,
            orderedSrsCards = orderedSrs,
            dueSrsCount = dueCount,
            reviewDueSrsCount = reviewDueCount,
            newSrsCount = newCardsCount,
            dailyGoalMinutes = config.dailyGoalMinutes,
            // Engine audit 1 (11 Dec 2026): yesterday's minutes must not show as today's after midnight.
            minutesToday = minutesTodayOn(config.minutesToday, config.lastActiveEpochDay, currentEpochDay()),
            streakDays = config.streakDays,
            totalXp = config.totalXp,
            aiDiagnosticBriefing = briefing,
            commanderConfig = commanderOverride,
            decisionFeed = decisionFeed,
            skillEvidence = skillEvidence,
            learnerEvidenceReport = learnerEvidenceReport,
            contentLibrarySummary = run {
                val dao = contentAssetDao ?: return@run null
                val assets = try { kotlinx.coroutines.withTimeoutOrNull(2_000) { dao.reusable() } } catch (cancel: kotlinx.coroutines.CancellationException) { throw cancel } catch (_: Exception) { null } ?: return@run null
                ContentAssetPipeline.ContentAssetLibrarySummary(
                    readyCount = assets.size,
                    assets = assets.take(5).map {
                ContentAssetPipeline.ContentAssetLibrarySummary.Entry(
                            title = it.title, sourceName = it.sourceName,
                            qualityScore = it.qualityScore, usageCount = it.usageCount,
                            origin = ContentAssetPipeline.ContentOrigin.AUTHENTIC
                        )
                    }
                )
            },
            remediationPlan = remediationPlan,
            activeAdaptiveTask = activeAdaptiveTask,
            activeAdaptiveProductionPrompts = activeProductionPrompts,
            errorPatternDiagnoses = ErrorPatternEngine.diagnose(
                observations = learningObservations.map {
                    PatternObservation(it.observationId, it.scorePercent, it.rawEvidenceJson, it.isValid)
                },
                mistakes = mistakes.map {
                    PatternMistake(it.sourceItemId, it.archetypeId, it.occurrences, it.isResolved)
                }
            ),
            recentStudyDaysActive = recentStudyDaysActive,
            hasScoredSkillEvidence = hasScoredSkillEvidence,
            scoredAssessmentCount = pillarProjection.scoredAssessmentCount,
            scoredSkillCount = pillarProjection.scoredSkillCount,
            hasFunctionalReadinessEvidence = hasFunctionalReadinessEvidence,
            hasExamReadinessEvidence = hasExamReadinessEvidence
        )
    }

    private suspend fun buildActiveQuizListSync(
        aiQuizEntities: List<AiGeneratedQuizEntity>,
        prunedIds: Set<String>
    ): List<C1QuizItem> {
        val dynamicItems = aiQuizEntities.mapNotNull { entity ->
            val pillar = C1Pillar.entries.find { it.id == entity.pillarId } ?: return@mapNotNull null
            val archetype = ErrorArchetype.entries.find { it.id == entity.archetypeId }
                ?: ErrorArchetype.REGISTER_COLLOCATION
            C1QuizItem(
                id = entity.id,
                pillar = pillar,
                difficulty = entity.difficulty,
                archetype = archetype,
                promptDe = entity.promptDe,
                contextSnippet = entity.contextSnippet,
                options = listOf(entity.option0, entity.option1, entity.option2, entity.option3),
                correctIndex = entity.correctIndex,
                visualDiagram = geminiService.diagramForPillar(pillar),
                explanationDe = entity.explanationDe,
                explanationEn = entity.explanationEn,
                trapNote = entity.trapNote,
                isAiGenerated = true,
                remediationTaskId = entity.remediationTaskId,
                remediationStage = entity.remediationStage,
                remediationCycle = entity.remediationCycle,
                assessedSkillId = entity.assessedSkillId,
                sourceResourceTitle = entity.sourceResourceTitle,
                sourceResourceUrl = entity.sourceResourceUrl,
                generatedContentKey = entity.generatedContentKey,
                sourceResourceAccessNote = entity.sourceResourceAccessNote
            )
        }
        // 12 Dec 2026: a daily, pillar-balanced slice of sourced real-sentence cloze joins the probe pool.
        val allReal = runCatching { curriculum.getRealClozeProbes() }.getOrDefault(emptyList())
        val probeDay = System.currentTimeMillis() / 86_400_000L
        // 12 Dec 2026 (owner focus: informal speech, Schwäbisch): a fixed everyday share on top of the pillar slice.
        val realProbes = RealProbeRotation.forDay(allReal, probeDay) + RealProbeRotation.everyday(allReal, probeDay)
        val combined = (dynamicItems + curriculum.getAllQuizItems() + realProbes).distinctBy { it.id }
        // 12 Dec 2026: serve items at their measured difficulty once their group has enough answers.
        val groups = try { srsSchedulingConfigProvider().itemDifficultyGroups() } catch (_: Exception) { emptyMap() }
        val filtered = ItemDifficultyCalibrator.apply(combined.filterNot { it.id in prunedIds }, groups)
        val pool = filtered.ifEmpty { curriculum.getAllQuizItems() }
        // A4 information-maximizing probe ordering: while the overall posterior is imprecise
        // (sigma above the precision floor), order the pool so the highest-Fisher-information
        // item at the learner's current mastery comes first — each answer then moves the
        // estimate the most. The pool itself is unchanged, only the presentation order.
        val pillarsSnapshot = dao.getAllPillarMasteryOnce()
        val overallSigma = pillarsSnapshot.map { it.confidenceSigma }.average()
            .takeUnless { it.isNaN() }?.toFloat()
        if (overallSigma != null && FisherItemSelector.needsProbe(overallSigma) && pool.size > 1) {
            val meanMastery = pillarsSnapshot.map { it.masteryScore }.average()
                .takeUnless { it.isNaN() }?.toFloat() ?: return pool
            return pool.sortedByDescending { item ->
                FisherItemSelector.informationAt(
                    FisherItemSelector.Candidate(
                        id = item.id,
                        difficulty = item.difficulty,
                        isAiSurgical = item.isAiGenerated,
                        archetypeId = item.archetype.id,
                        guessingFloor = PrecisionGateways.guessingFloorFor(item.pillar.name, item.isAiGenerated)
                    ),
                    meanMastery
                )
            }
        }
        return pool
    }

    suspend fun createAdaptiveLearningTask(
        plan: AdaptiveRemediationPlan,
        resource: GermanLearningResource?
    ) =
        createAdaptiveLearningTaskImpl(plan, resource)


    suspend fun restorePreviousApprovedGeneratedQuiz(contentKey: String): Boolean {
        ensureInitialized()
        val versions = dao.getGeneratedContentVersions(contentKey)
        val previous = versions.firstOrNull {
            !it.isActive && it.qualityStatus == "APPROVED" && it.contentType == "ADAPTIVE_QUIZ"
        } ?: return false
        val quiz = previous.payloadJson.toAiGeneratedQuizEntity()
        dao.restoreGeneratedQuizVersion(contentKey, previous, quiz)
        return true
    }

    suspend fun persistAdaptiveTaskProductionPrompts(
        task: AdaptiveLearningTaskEntity,
        prompts: List<AdaptiveProductionPrompt>
    ) = persistAdaptiveTaskProductionPromptsImpl(task, prompts)

    suspend fun enqueueOfflineProductionResponse(
        task: AdaptiveLearningTaskEntity,
        prompt: AdaptiveProductionPrompt,
        response: String
    ) {
        require(response.isNotBlank()) { "An offline response must not be blank." }
        val persistedTask = dao.getAdaptiveLearningTask(task.taskId)
            ?: throw IllegalStateException("Cannot queue a response for a missing adaptive task.")
        require(
            persistedTask.status == ADAPTIVE_TASK_PENDING &&
                persistedTask.stage == task.stage &&
                persistedTask.cycleNumber == task.cycleNumber
        ) { "Cannot queue a response for a task that is no longer active." }
        val persistedPrompt = dao.getAdaptiveTaskPrompts(task.taskId, task.stage, task.cycleNumber)
            .singleOrNull { it.promptId == prompt.promptId }
            ?: throw IllegalStateException("Cannot queue a response for a prompt that is not persisted.")
        require(persistedPrompt.instructionDe == prompt.instructionDe) {
            "Cannot queue a response for a changed prompt."
        }
        dao.upsertOfflineAssessmentQueueItem(
            OfflineAssessmentQueueEntity(
                queueId = "${task.taskId}:${task.stage}:${task.cycleNumber}:${prompt.promptId}",
                taskId = task.taskId,
                stage = task.stage,
                cycleNumber = task.cycleNumber,
                promptId = prompt.promptId,
                response = response.trim(),
                createdAt = System.currentTimeMillis()
            )
        )
    }

    suspend fun getOfflineAssessmentQueue(): List<OfflineAssessmentQueueEntity> =
        dao.getOfflineAssessmentQueue()

    suspend fun retryOfflineProductionAssessment(
        queueId: String,
        diagnosticBriefing: String
    ): Result<Unit> = offlineAssessmentRetryMutex.withLock {
        retryOfflineProductionAssessmentLocked(queueId, diagnosticBriefing)
    }


    suspend fun rejectGeneratedContentVersion(versionId: String, reason: String): Boolean {
        ensureInitialized()
        require(reason.isNotBlank()) { "A rejection reason is required." }
        val rejected = dao.getGeneratedContentVersion(versionId) ?: return false
        require(rejected.isActive && rejected.qualityStatus == "APPROVED") {
            "Only active approved generated content can be rejected."
        }
        val reasonText = reason.trim()
        val previous = dao.getGeneratedContentVersions(rejected.contentKey).firstOrNull {
            it.versionId != rejected.versionId &&
                !it.isActive &&
                it.qualityStatus == "APPROVED" &&
                it.contentType == rejected.contentType
        }
        when (rejected.contentType) {
            "ADAPTIVE_QUIZ" -> {
                dao.rejectAndRestoreGeneratedQuizVersion(
                    rejectedVersionId = versionId,
                    reason = reasonText,
                    contentKey = rejected.contentKey,
                    fallbackVersion = previous,
                    fallbackQuiz = previous?.payloadJson?.toAiGeneratedQuizEntity()
                )
            }
            "ADAPTIVE_PRODUCTION_PROMPT" -> {
                val parts = rejected.contentKey.split(':')
                require(parts.size == 5) { "Generated prompt key is malformed." }
                dao.rejectAndRestoreGeneratedProductionPromptVersion(
                    rejectedVersionId = versionId,
                    reason = reasonText,
                    contentKey = rejected.contentKey,
                    taskId = parts[1],
                    stage = parts[2],
                    cycle = parts[3].toInt(),
                    promptIndex = parts[4].toInt(),
                    fallbackVersion = previous,
                    fallbackPrompt = previous?.payloadJson?.toAdaptiveTaskPromptEntity()
                )
            }
            else -> error("Unsupported generated content type: ${rejected.contentType}")
        }
        return true
    }

    suspend fun recordAdaptiveProductionAssessment(
        task: AdaptiveLearningTaskEntity,
        prompt: AdaptiveProductionPrompt,
        response: String,
        assessment: AdaptiveProductionAssessment
    ) = recordAdaptiveProductionAssessmentImpl(task, prompt, response, assessment)

    suspend fun getActiveQuizPool(): List<C1QuizItem> {
        val prunedIds = dao.getPrunedContentOnce().map { it.contentId }.toSet()
        val aiQuizEntities = dao.getAiQuizOnce()
        return buildActiveQuizListSync(aiQuizEntities, prunedIds)
    }

    /**
     * State-of-the-Art 3PL Fisher Information + Upper Confidence Bound (UCB) + Surgical Mistake Item Selector
     */
    fun selectNextAdaptiveItem(
        pool: List<C1QuizItem>,
        state: MasterControlState,
        alreadyAskedIds: Set<String>,
        recentConsecutiveErrors: Int,
        calibrationMode: Boolean,
        coveredPillarsInSession: Set<C1Pillar>,
        pinnedPillar: C1Pillar? = null,
        mistakeRepairMode: Boolean = false
    ) =
        selectNextAdaptiveItemImpl(pool, state, alreadyAskedIds, recentConsecutiveErrors, calibrationMode, coveredPillarsInSession, pinnedPillar, mistakeRepairMode)

    /**
     * Records a quiz response using Bayesian 3PL + Response-Time IRT posterior updating.
     * Returns true if a critical mistake cluster warrants autonomous background AI curriculum mutation.
     */
    suspend fun recordQuizAnswer(
        item: C1QuizItem,
        selectedIndex: Int = item.correctIndex,
        isCorrect: Boolean,
        responseTimeMs: Long,
        markCalibrated: Boolean = false,
        isLastInBurst: Boolean = false,
        isAssisted: Boolean = false
    ): Boolean = recordQuizAnswerImpl(item, selectedIndex, isCorrect, responseTimeMs, markCalibrated, isLastInBurst, isAssisted)

    suspend fun recordAssistedQuizAnswer(
        item: C1QuizItem,
        selectedIndex: Int,
        isCorrect: Boolean,
        now: Long
    ) {
        val skill = C1SkillDomain.fromId(item.assessedSkillId)
            ?: AdaptiveRemediationPlanner.skillFor("QUIZ", item.pillar.id)
        recordLearningObservation(
            observationId = "assisted_quiz_${item.id}_$now",
            taskType = if (skill == C1SkillDomain.READING) "READING_COMPREHENSION" else "QUIZ",
            itemVersion = "assisted-${skill?.id?.lowercase() ?: "general"}-v1",
            pillar = item.pillar,
            scorePercent = null,
            dimensionsJson = JSONObject(mapOf("assisted" to true, "correct" to isCorrect)).toString(),
            rawEvidenceJson = JSONObject(
                mapOf(
                    "selectedIndex" to selectedIndex,
                    "itemId" to item.id,
                    "assisted" to true,
                    "source" to "quiz_response"
                )
            ).toString(),
            evaluatorVersion = "assisted-practice-v1",
            confidence = 0f,
            isValid = false,
            validityReason = "Assisted responses are practice evidence only.",
            skillDomain = skill
        )
        dao.getControllerConfigOnce()?.let { config ->
            dao.upsertControllerConfig(
                updateDailyActivity(
                    config,
                    xpGain = 5,
                    minutesGain = 1,
                    calibrated = config.diagnosticCalibrated
                )
            )
        }
    }

    suspend fun updateMistakeLedgerForQuiz(
        item: C1QuizItem,
        selectedIndex: Int,
        isCorrect: Boolean,
        isNewTemplate: Boolean,
        posterior: Bayesian3PlPosterior,
        existing: PillarMasteryEntity,
        now: Long
    ) {
        val mistakeKey = "quiz_${item.id}"
        val existingMistake = dao.getMistakeByKey(mistakeKey)
        if (!isCorrect) {
            val chosenText = item.options.getOrElse(selectedIndex) { "Incorrect option" }
            val correctText = item.options[item.correctIndex]
            dao.upsertMistake(
                MistakeLedgerEntity(
                    mistakeKey = mistakeKey,
                    sourceItemId = item.id,
                    pillarId = item.pillar.id,
                    archetypeId = item.archetype.id,
                    contextSnippet = item.contextSnippet,
                    wrongChoice = chosenText,
                    correctForm = correctText,
                    explanationDe = item.explanationDe,
                    occurrences = (existingMistake?.occurrences ?: 0) + 1,
                    remediationPasses = 0,
                    isResolved = false,
                    lastSeenAt = now
                )
            )
        } else if (existingMistake != null && !existingMistake.isResolved) {
            val passes = existingMistake.remediationPasses + 1
            // Recurring errors (occurrences >= 2) demand 2 clean passes before full resolution!
            val requiredPasses = if (existingMistake.occurrences >= 2) 2 else 1
            dao.upsertMistake(
                existingMistake.copy(
                    remediationPasses = passes,
                    isResolved = passes >= requiredPasses,
                    lastSeenAt = now
                )
            )
        } else if (
            isCorrect &&
            isNewTemplate &&
            posterior.automaticity == AutomaticityClassification.FAST_CORRECT_RESPONSE &&
            item.difficulty <= 2 &&
            posterior.updatedMastery >= 78f &&
            existing.recentStreak >= 3
        ) {
            // Require repeated fast correct evidence; one rapid response is not proof of mastery.
            dao.upsertPrunedContent(
                PrunedContentEntity(
                    contentId = item.id,
                    contentType = "QUIZ",
                    pillarId = item.pillar.id,
                    titleLabel = item.contextSnippet.take(48),
                    reason = "Repeated fast correct responses (RT evidence); streak=${existing.recentStreak + 1}, posterior mastery=${posterior.updatedMastery.roundToInt()}%.",
                    minutesSaved = 2,
                    prunedAt = now
                )
            )
        }
        if (isCorrect) repairProductionMistake(item.archetype.id, now)
        // 12 Dec 2026: a daily probe that trains a grammar pattern also reviews that pattern's FSRS card.
        item.grammarPatternId?.let { pattern ->
            try { srsSchedulingConfigProvider().grammarPatternObserver?.invoke(pattern, isCorrect, now) } catch (_: Exception) {}
        }
    }

    /**
     * A correct answer of the same error archetype is one repair pass for the oldest open writing or speaking
     * mistake (12 Dec 2026, [MistakeActivityPolicy]); those mistakes have no item that could be shown again.
     */
    private suspend fun repairProductionMistake(archetypeId: String, now: Long) {
        val target = MistakeActivityPolicy.productionRepairTarget(dao.getMistakeLedgerOnce(), archetypeId) ?: return
        dao.upsertMistake(MistakeActivityPolicy.applyRepairPass(target, now))
    }

    suspend fun recordQuizTransferEvidence(
        item: C1QuizItem,
        isCorrect: Boolean,
        responseTimeMs: Long,
        isLastInBurst: Boolean,
        assessmentVersion: String,
        posterior: Bayesian3PlPosterior,
        now: Long
    ) {
        val taskId = item.remediationTaskId
        val stage = item.remediationStage
        val cycle = item.remediationCycle
        if ((stage == ADAPTIVE_STAGE_TRANSFER || stage == ADAPTIVE_STAGE_WEEKLY_TRANSFER) && taskId != null) {
            val nonBinaryEvidence = LearningEvidenceRules.buildRawEvidence(
                responseTimeMs = responseTimeMs,
                extraFields = mapOf("automaticityClass" to posterior.automaticity.name)
            )
            recordLearningObservation(
                observationId = "transfer_${taskId}_${item.id}_$now",
                taskType = if (stage == ADAPTIVE_STAGE_WEEKLY_TRANSFER) "WEEKLY_TRANSFER" else "DELAYED_TRANSFER",
                itemVersion = assessmentVersion,
                pillar = null,
                scorePercent = if (isCorrect) 100 else 0,
                dimensionsJson = JSONObject(mapOf(
                    "correct" to isCorrect,
                    "automaticity" to posterior.automaticity.name
                )).toString(),
                rawEvidenceJson = nonBinaryEvidence,
                evaluatorVersion = "psychometric-3pl-rt-v2",
                confidence = QUIZ_EVIDENCE_RELIABILITY,
                isValid = true,
                skillDomain = C1SkillDomain.TRANSFER
            )
        }
        if (taskId != null && stage != null && cycle != null) {
            recordAdaptiveTaskResponse(
                taskId = taskId,
                stage = stage,
                cycle = cycle,
                itemId = item.id,
                scorePercent = if (isCorrect) 100 else 0,
                isLastInBurst = isLastInBurst,
                now = now
            )
        }
    }



    /**
     * Runs an immediate 80/20 Low-ROI Prune Sweep using Bayesian mastery + local SRS stability.
     */
    suspend fun runParetoPruneSweep(): Int {
        ensureInitialized()
        val now = System.currentTimeMillis()
        val existingPruned = dao.getPrunedContentOnce().map { it.contentId }.toSet()
        val pillars = dao.getAllPillarMasteryOnce().associateBy { it.pillarId }
        val srsStates = dao.getAllSrsStatesOnce().associateBy { it.cardId }
        val toPrune = mutableListOf<PrunedContentEntity>()

        curriculum.getAllQuizItems().forEach { q ->
            if (q.id !in existingPruned) {
                val pEntity = pillars[q.pillar.id]
                val pMastery = pEntity?.masteryScore ?: 50f
                val pSigma = pEntity?.confidenceSigma ?: 22f
                if ((q.difficulty == 1 && pMastery >= 55f) || (q.difficulty <= 2 && pMastery >= 79f && pSigma <= 16f)) {
                    toPrune.add(
                        PrunedContentEntity(
                            contentId = q.id,
                            contentType = "QUIZ",
                            pillarId = q.pillar.id,
                            titleLabel = q.contextSnippet.take(48),
                            reason = "80/20 Sweep: Low Fisher Information (L${q.difficulty} vs ${pMastery.roundToInt()}% mastery).",
                            minutesSaved = 2,
                            prunedAt = now
                        )
                    )
                }
            }
        }

        curriculum.getAllVocabCards().forEach { card ->
            if (card.id !in existingPruned) {
                val st = srsStates[card.id]
                val r = PsychometricMathEngine.computeCustomSrsRetrievability(st, now)
                if (st != null && st.stabilityDays >= 14f && st.lapses == 0 && r >= 0.92f) {
                    toPrune.add(
                        PrunedContentEntity(
                            contentId = card.id,
                            contentType = "VOCAB",
                            pillarId = card.pillar.id,
                            titleLabel = card.expression,
                            reason = "Local SRS sweep: stability ${st.stabilityDays.roundToInt()}d (${(r * 100).roundToInt()}% R) with 0 lapses.",
                            minutesSaved = 2,
                            prunedAt = now
                        )
                    )
                }
            }
        }

        if (toPrune.isNotEmpty()) {
            dao.upsertAllPrunedContent(toPrune)
        }
        return toPrune.size
    }

    suspend fun restorePrunedItem(contentId: String) {
        dao.restorePrunedContent(contentId)
    }

    /**
     * Full Closed-Loop Gemini AI Curriculum Orchestration:
     * Feeds Bayesian IRT posteriors, RT-IRT automaticity, custom SRS retention, and personal AMG/911/BVB context
     * to recalibrate difficulty tiers, prune low-ROI items, and synthesize tailored visual & quiz content.
     */
    suspend fun orchestrateWithGemini(currentState: MasterControlState): Result<AiMutationReport> =
        executeGeminiOrchestration(currentState, dao, curriculum, geminiService, learnerProfileProvider)

    internal val reviewedRepairMutex = kotlinx.coroutines.sync.Mutex()

    private val dailyGrammarCheckpointMutex = kotlinx.coroutines.sync.Mutex()

    suspend fun recordVisualSlideProgress(
        pillar: C1Pillar,
        slideIndex: Int,
        checkpointCorrect: Boolean?,
        checkpointScope: String? = null,
        assessedSkill: C1SkillDomain = C1SkillDomain.GRAMMAR
    ) {
        if (checkpointScope == null || checkpointCorrect == null) {
            recordVisualSlideProgressImpl(pillar, slideIndex, checkpointCorrect, null, assessedSkill)
            return
        }
        dailyGrammarCheckpointMutex.withLock {
            ensureInitialized()
            val firstChoiceId = "visual_checkpoint_${pillar.id}_${slideIndex}_$checkpointScope"
            if (!dao.hasLearningObservation(firstChoiceId)) {
                recordVisualSlideProgressImpl(pillar, slideIndex, checkpointCorrect, firstChoiceId, assessedSkill)
            }
        }
    }

    private suspend fun recordVisualSlideProgressImpl(
        pillar: C1Pillar,
        slideIndex: Int,
        checkpointCorrect: Boolean?,
        firstChoiceId: String?,
        assessedSkill: C1SkillDomain
    ) {
        ensureInitialized()
        val now = System.currentTimeMillis()
        val existing = dao.getAllPillarMasteryOnce().find { it.pillarId == pillar.id } ?: return
        checkpointCorrect?.let { correct ->
            recordLearningObservation(
                observationId = firstChoiceId ?: "visual_checkpoint_${pillar.id}_${slideIndex}_$now",
                taskType = "VISUAL_CHECKPOINT",
                itemVersion = "${pillar.id}_slide_$slideIndex",
                pillar = pillar.takeIf { assessedSkill == C1SkillDomain.GRAMMAR },
                scorePercent = if (correct) 100 else 0,
                dimensionsJson = JSONObject(mapOf("checkpointCorrect" to correct)).toString(),
                rawEvidenceJson = JSONObject(
                    mapOf("slideIndex" to slideIndex, "activityCompletionIsMastery" to false)
                ).toString(),
                evaluatorVersion = "visual-checkpoint-v1",
                confidence = 0.55f,
                isValid = true,
                skillDomain = assessedSkill
            )
        }
        val afterAssessment = dao.getAllPillarMasteryOnce().firstOrNull { it.pillarId == pillar.id } ?: existing
        dao.upsertPillarMastery(
            afterAssessment.copy(
                visualSlidesCompleted = max(afterAssessment.visualSlidesCompleted, slideIndex),
                activityCompletionCount = afterAssessment.activityCompletionCount + 1,
                lastPracticedAt = now
            )
        )
        dao.getControllerConfigOnce()?.let { config ->
            dao.upsertControllerConfig(updateDailyActivity(config, 10, 1, config.diagnosticCalibrated))
        }

    }

    suspend fun recordStructuredAssessment(
        assessmentId: String,
        assessmentType: String,
        pillar: C1Pillar?,
        scorePercent: Int,
        durationMs: Long?,
        structuredPayload: String,
        modelVersion: String,
        provenance: String,
        rubricVersion: String = C1AssessmentRubric.VERSION
    ) {
        ensureInitialized()
        require(scorePercent in 0..100)
        require(rubricVersion.isNotBlank())
        dao.upsertAssessmentResult(
            AssessmentResultEntity(
                assessmentId = assessmentId,
                assessmentType = assessmentType,
                pillarId = pillar?.id,
                scorePercent = scorePercent.coerceIn(0, 100),
                durationMs = durationMs,
                structuredPayload = structuredPayload,
                modelVersion = modelVersion,
                provenance = provenance,
                createdAt = System.currentTimeMillis(),
                rubricVersion = rubricVersion
            )
        )
    }

    suspend fun recordLearningObservation(
        observationId: String,
        sessionId: String? = null,
        taskType: String,
        itemVersion: String,
        pillar: C1Pillar?,
        scorePercent: Int?,
        dimensionsJson: String,
        rawEvidenceJson: String,
        evaluatorVersion: String,
        confidence: Float,
        isValid: Boolean,
        validityReason: String? = null,
        promptId: String? = null,
        recordingUri: String? = null,
        skillDomain: C1SkillDomain? = null
    ) {
        ensureInitialized()
        require(taskType.isNotBlank() && itemVersion.isNotBlank() && evaluatorVersion.isNotBlank())
        require(confidence in 0f..1f)
        if (isValid) require(scorePercent != null && scorePercent in 0..100) {
            "Valid assessments require a score in 0..100."
        }
        val observation = LearningObservationEntity(
            observationId = observationId,
            sessionId = sessionId ?: currentProcessSessionId,
            taskType = taskType,
            itemVersion = itemVersion,
            pillarId = pillar?.id,
            scorePercent = scorePercent,
            dimensionsJson = dimensionsJson,
            rawEvidenceJson = rawEvidenceJson,
            evaluatorVersion = evaluatorVersion,
            confidence = confidence,
            isValid = isValid,
            validityReason = validityReason,
            promptId = promptId,
            recordingUri = recordingUri,
            createdAt = System.currentTimeMillis(),
            skillId = (skillDomain ?: AdaptiveRemediationPlanner.skillFor(taskType, pillar?.id))?.id
        )
        persistLearningObservation(observation, pillar)
    }



    suspend fun recordSpeakingRecording(
        recordingId: String,
        promptId: String,
        taskType: String,
        audioUri: String?,
        transcript: String,
        assessmentObservationId: String?,
        evaluatorVersion: String
    ) {
        ensureInitialized()
        require(recordingId.isNotBlank() && promptId.isNotBlank() && taskType.isNotBlank())
        dao.upsertSpeakingRecording(
            SpeakingRecordingEntity(
                recordingId = recordingId,
                promptId = promptId,
                taskType = taskType,
                audioUri = audioUri,
                transcript = transcript,
                assessmentObservationId = assessmentObservationId,
                evaluatorVersion = evaluatorVersion,
                createdAt = System.currentTimeMillis()
            )
        )
    }

    suspend fun getLearningOutcomeSummary(assessmentType: String? = null): LearningOutcomeSummary {
        ensureInitialized()
        val results = dao.getRecentLearningObservations(200)
            .filter { it.isValid && it.scorePercent != null && (assessmentType == null || it.taskType == assessmentType) }
        return LearningOutcomeSummary(
            assessmentCount = results.size,
            averageScorePercent = results.mapNotNull { it.scorePercent }.average()
                .takeIf { results.isNotEmpty() }?.roundToInt(),
            latestScorePercent = results.firstOrNull()?.scorePercent,
            modelVersions = results.map { it.evaluatorVersion }.distinct()
        )
    }

    suspend fun getLongitudinalTrend(taskType: String, itemVersion: String): List<LearningTrendPoint> {
        ensureInitialized()
        return dao.getComparableLearningObservations(taskType, itemVersion)
            .groupBy { it.createdAt / 604_800_000L }
            .toSortedMap()
            .map { (week, observations) ->
                LearningTrendPoint(
                    weekStartEpochMs = week * 604_800_000L,
                    averageScorePercent = observations.mapNotNull { it.scorePercent }.average().roundToInt(),
                    observationCount = observations.size
                )
            }
    }

    suspend fun recordInvalidEvaluation(
        observationId: String,
        taskType: String,
        itemVersion: String,
        pillar: C1Pillar?,
        promptId: String?,
        rawFailure: String
    ) {
        recordLearningObservation(
            observationId = observationId,
            taskType = taskType,
            itemVersion = itemVersion,
            pillar = pillar,
            scorePercent = null,
            dimensionsJson = "{}",
            rawEvidenceJson = JSONObject(mapOf("failure" to rawFailure)).toString(),
            evaluatorVersion = "evaluation-failed",
            confidence = 0f,
            isValid = false,
            validityReason = rawFailure,
            promptId = promptId
        )
    }

    suspend fun recordHumanSpeakingBenchmark(
        recordingId: String,
        transcript: String,
        promptId: String,
        humanRaterId: String,
        fluencyRating: Int,
        pronunciationRating: Int,
        interactionRating: Int,
        notes: String
    ) {
        ensureInitialized()
        require(recordingId.isNotBlank() && transcript.isNotBlank() && promptId.isNotBlank() && humanRaterId.isNotBlank())
        require(fluencyRating in 1..5 && pronunciationRating in 1..5 && interactionRating in 1..5) {
            "Human benchmark ratings must be between 1 and 5."
        }
        val ratings = listOf(fluencyRating, pronunciationRating, interactionRating).map { it.coerceIn(1, 5) }
        val score = (ratings.average() * 20).roundToInt()
        recordLearningObservation(
            observationId = "human_speaking_$recordingId",
            sessionId = null,
            taskType = "HUMAN_SPEAKING_BENCHMARK",
            itemVersion = promptId,
            pillar = null,
            scorePercent = score,
            dimensionsJson = JSONObject(
                mapOf(
                    "fluency" to ratings[0] * 20,
                    "pronunciation" to ratings[1] * 20,
                    "interaction" to ratings[2] * 20
                )
            ).toString(),
            rawEvidenceJson = JSONObject(
                mapOf("transcript" to transcript, "notes" to notes, "raterId" to humanRaterId)
            ).toString(),
            evaluatorVersion = "human-rubric-v1",
            confidence = 1f,
            isValid = true,
            promptId = promptId
        )
        dao.upsertSpeakingBenchmarkRating(
            SpeakingBenchmarkRatingEntity(
                recordingId = recordingId,
                transcript = transcript,
                promptId = promptId,
                humanRaterId = humanRaterId,
                fluencyRating = fluencyRating.coerceIn(1, 5),
                pronunciationRating = pronunciationRating.coerceIn(1, 5),
                interactionRating = interactionRating.coerceIn(1, 5),
                notes = notes,
                createdAt = System.currentTimeMillis()
            )
        )
    }

    /**
     * Pronunciation feedback loop (item 6): a weak shadowing attempt becomes an SRS
     * card keyed to the spoken line, so the sentence recycles like a lapsed vocab
     * card. Quality maps from accuracy: <60% → 2 (short interval), 60–79% → 3,
     * 80%+ → 4. Strong attempts do not create cards.
     */
    suspend fun recordPronunciationReview(line: String, accuracyPercent: Int) {
        ensureInitialized()
        if (accuracyPercent >= 80) return
        // 5 Dec 2026 audit: hashCode is not injective - two different lines
        // could share one card. Content-addressed ids are collision-resistant.
        // NOTE: cards written with the old hashCode id keep their old key and
        // are no longer touched; the same line now starts a fresh card.
        val cardId = VocabularySrsRollout.contentAddressedCardId("pron_", line)
        val rating = if (accuracyPercent < 60) 2 else 3
        val now = System.currentTimeMillis()
        val prev = dao.getSrsState(cardId)
        // 5 Dec 2026 audit: pronunciation cards share the vocabulary table and
        // must follow the same owner-decided scheduling law (FSRS at rollout
        // 100), not always the legacy fallback.
        val srsConfig = srsSchedulingConfigProvider()
        val schedule = if (srsConfig.useFsrs) {
            VocabularySrsRollout.nextState(prev, rating, now, srsConfig.targetRetention, srsConfig.weights)
        } else {
            PsychometricMathEngine.computeCustomSrsNextState(prev, rating, now)
        }
        dao.upsertSrsState(
            SrsCardStateEntity(
                cardId = cardId,
                stabilityDays = schedule.stabilityDays,
                difficulty = schedule.difficulty,
                repetitions = (prev?.repetitions ?: 0) + 1,
                lapses = schedule.lapses,
                nextReviewAt = now + (schedule.optimalIntervalDays * 86_400_000f).toLong(),
                lastQuality = rating,
                lastReviewedAt = now
            )
        )
        // 7 Dec 2026 (M3 follow-up): the same observation stream as vocabulary reviews
        // (recordSrsReviewImpl). One entry per scheduled pronunciation review, written exactly
        // where the card state is written, so it cannot double-log; strong attempts return
        // above and schedule nothing, so they log nothing either. A logging failure must
        // never break a review.
        try { srsConfig.reviewObserver?.invoke(cardId, now, rating) } catch (_: Exception) {}
    }

    /**
     * Logs one machine-readable essay-error label (item 5): bumps the matching
     * error-pattern counter so AI-reviewed writing mistakes recycle into drills.
     */
    suspend fun logEssayErrorLabel(label: String) {
        ensureInitialized()
        val now = System.currentTimeMillis()
        val existing = dao.getErrorPatternsOnce().firstOrNull { it.archetypeId == label }
        dao.upsertErrorPattern(
            (existing ?: ErrorPatternEntity(label, 0, 0, 0L)).copy(
                errorCount = (existing?.errorCount ?: 0) + 1,
                lastTriggeredAt = now
            )
        )
    }

    suspend fun recordSrsReview(card: C1VocabCard, quality: Int) =
        recordSrsReviewImpl(card, quality)

    suspend fun recordWritingDiagnostic(result: WritingDiagnosticResult) {
        ensureInitialized()
        val now = System.currentTimeMillis()
        require(result.rubricVersion == C1AssessmentRubric.VERSION)
        result.transformations.forEach {
            WritingFeedbackTaxonomy.validate(it.originalValidity, it.category)
        }
        recordLearningObservation(
            observationId = "writing_$now",
            sessionId = null,
            taskType = "WRITING",
            itemVersion = result.rubricVersion,
            pillar = C1Pillar.RHETORIK,
            scorePercent = result.c1Score,
            dimensionsJson = JSONObject(result.dimensionScores).toString(),
            rawEvidenceJson = JSONObject(
                mapOf(
                    "level" to result.estimatedLevel,
                    "rubricVersion" to result.rubricVersion,
                    "transformations" to result.transformations.map {
                        mapOf(
                            "originalPhrase" to it.originalPhrase,
                            "upgradedPhrase" to it.upgradedPhrase,
                            "originalValidity" to it.originalValidity.name,
                            "category" to it.category.name,
                            "ruleTag" to it.ruleTag
                        )
                    },
                    "archetypes" to result.detectedArchetypes.map { it.id }
                )
            ).toString(),
            evaluatorVersion = "gemini-writing-v2",
            confidence = result.confidence,
            isValid = true
        )
        recordStructuredAssessment(
            assessmentId = "writing_$now",
            assessmentType = "WRITING",
            pillar = C1Pillar.RHETORIK,
            scorePercent = result.c1Score,
            durationMs = null,
            structuredPayload = JSONObject(
                mapOf(
                    "rubricVersion" to result.rubricVersion,
                    "dimensionScores" to result.dimensionScores,
                    "feedbackDe" to result.diagnosticFeedback
                )
            ).toString(),
            modelVersion = "gemini-writing-v2",
            provenance = "AI rubric assessment of the learner-submitted writing response.",
            rubricVersion = result.rubricVersion
        )
        val errorMap = dao.getErrorPatternsOnce().associateBy { it.archetypeId }
        result.detectedArchetypes.forEach { arch ->
            val current = errorMap[arch.id] ?: ErrorPatternEntity(arch.id, 0, 0, 0L)
            dao.upsertErrorPattern(current.copy(errorCount = current.errorCount + 1, lastTriggeredAt = now))
        }
        result.transformations
            .filter {
                it.originalValidity == WritingOriginalValidity.INCORRECT &&
                    it.category == WritingFeedbackCategory.ERROR
            }
            .take(2)
            .forEach { t ->
            // 12 Dec 2026: one row per wrong phrase (no index in the key) so a repeat counts as a recurrence.
            val key = "writing_${t.originalPhrase.hashCode()}"
            dao.upsertMistake(MistakeActivityPolicy.recordOccurrence(dao.getMistakeByKey(key),
                MistakeLedgerEntity(
                    mistakeKey = key,
                    sourceItemId = t.originalPhrase,
                    pillarId = C1Pillar.RHETORIK.id,
                    archetypeId = result.detectedArchetypes.firstOrNull()?.id ?: ErrorArchetype.REGISTER_COLLOCATION.id,
                    contextSnippet = "Draft Stil-Upgrade (${t.ruleTag})",
                    wrongChoice = t.originalPhrase,
                    correctForm = t.upgradedPhrase,
                    explanationDe = t.explanation,
                    occurrences = 1,
                    remediationPasses = 0,
                    isResolved = false,
                    lastSeenAt = now
                ))
            )
            }
        dao.getControllerConfigOnce()?.let { config ->
            dao.upsertControllerConfig(updateDailyActivity(config, 35, 3, config.diagnosticCalibrated))
        }
    }

    suspend fun updateContextTrack(track: ContextTrack?) {
        ensureInitialized()
        val targetId = track?.id ?: CONTEXT_TRACK_AUTO
        dao.getControllerConfigOnce()?.let {
            dao.upsertControllerConfig(it.copy(selectedContextTrackId = targetId))
        }
    }

    suspend fun recordRepoUnitStep(
        unitId: String,
        stepType: String
    ) {
        ensureInitialized()
        val now = System.currentTimeMillis()
        val repoUnit = curriculum.getRepoUnitById(unitId) ?: return
        val existing = dao.getRepoUnitProgressById(unitId)
        val currentScore = existing?.masteryScore ?: 0f
        val updated = RepoUnitProgressEntity(
            unitId = unitId,
            masteryScore = currentScore,
            visualDone = (existing?.visualDone == true) || stepType == "VISUAL",
            puzzleDone = (existing?.puzzleDone == true) || stepType == "PUZZLE",
            bookDone = (existing?.bookDone == true) || stepType == "BOOK",
            situationDone = (existing?.situationDone == true) || stepType == "SITUATION",
            lastPracticedAt = now
        )
        dao.upsertRepoUnitProgress(updated)

        dao.getAllPillarMasteryOnce().find { it.pillarId == repoUnit.mappedPillar.id }?.let { p ->
            dao.upsertPillarMastery(
                p.copy(
                    activityCompletionCount = p.activityCompletionCount + 1,
                    lastPracticedAt = now
                )
            )
        }
        dao.getControllerConfigOnce()?.let { cfg ->
            dao.upsertControllerConfig(updateDailyActivity(cfg, 18, 2, cfg.diagnosticCalibrated))
        }
    }

    suspend fun recordSituationEvaluation(
        scenarioTitle: String,
        userReply: String,
        feedback: SituationAiFeedback,
        pillar: C1Pillar = C1Pillar.MODALPARTIKELN
    ) {
        ensureInitialized()
        val now = System.currentTimeMillis()
        val nonBinaryEvidence = LearningEvidenceRules.buildRawEvidence(
            automaticityIndex = feedback.confidence,
            confidenceRating = feedback.confidence,
            metacognitiveNote = "Situation: ${feedback.registerVerdict}"
        )
        recordLearningObservation(
            observationId = "situation_${scenarioTitle.hashCode()}_$now",
            sessionId = null,
            taskType = "SITUATION_SPEAKING",
            itemVersion = scenarioTitle,
            pillar = pillar,
            scorePercent = feedback.scorePercent,
            dimensionsJson = JSONObject(feedback.dimensionScores).toString(),
            rawEvidenceJson = nonBinaryEvidence,
            evaluatorVersion = "gemini-situation-v2",
            confidence = feedback.confidence,
            isValid = true,
            promptId = scenarioTitle
        )
        if (feedback.scorePercent < 78) {
            val sitKey = "sit_${scenarioTitle.hashCode()}"
            dao.upsertMistake(MistakeActivityPolicy.recordOccurrence(dao.getMistakeByKey(sitKey),
                MistakeLedgerEntity(
                    mistakeKey = sitKey,
                    sourceItemId = "uquiz_s3-negotiate",
                    pillarId = pillar.id,
                    archetypeId = ErrorArchetype.REGISTER_COLLOCATION.id,
                    contextSnippet = "Situation: $scenarioTitle",
                    wrongChoice = userReply.take(80),
                    correctForm = feedback.upgradedResponseDe.take(110),
                    explanationDe = feedback.keyTakeawayDe,
                    occurrences = 1,
                    remediationPasses = 0,
                    isResolved = false,
                    lastSeenAt = now
                ))
            )
        }
        dao.getControllerConfigOnce()?.let { cfg ->
            dao.upsertControllerConfig(updateDailyActivity(cfg, 30, 3, cfg.diagnosticCalibrated))
        }
    }

    /**
     * Scored READING evidence from the long-text reading card. [firstChoiceCorrect] holds the
     * result of the first tap per question; an incomplete card records nothing.
     * Idempotent per passage and day, so reopening the card cannot farm credit.
     */
    suspend fun recordReadingCardResult(
        passageId: String,
        pillar: C1Pillar,
        firstChoiceCorrect: Map<Int, Boolean>,
        totalQuestions: Int
    ) {
        val score = ReadingCardEvidence.scorePercent(firstChoiceCorrect, totalQuestions) ?: return
        recordLearningObservation(
            observationId = "reading_card_${passageId}_${currentEpochDay()}",
            taskType = "READING_CARD",
            itemVersion = passageId,
            pillar = pillar,
            scorePercent = score,
            dimensionsJson = JSONObject(mapOf(
                "correct" to firstChoiceCorrect.values.count { it },
                "questions" to totalQuestions,
                "firstChoiceOnly" to true
            )).toString(),
            rawEvidenceJson = JSONObject().put("passageId", passageId).toString(),
            evaluatorVersion = "reading-card-v1",
            confidence = ReadingCardEvidence.reliability(totalQuestions),
            isValid = true,
            skillDomain = C1SkillDomain.READING
        )
    }

    /**
     * Serializes the complete retention check/write/backfill sequences. Without it,
     * concurrent ViewModel launches race the query-before-write guard and the
     * monotonic progress backfill: both callers pass the guard, and the second
     * insert hits mastery-event ABORT-on-conflict, or a stage-2 backfill stale-
     * writes flags a stage-6 backfill just raised. Controller-scoped is the right
     * lifetime: the production controller is app-scoped, and a process restart
     * (fresh instance) serializes by definition.
     */
    private val pilotRetentionMutex = kotlinx.coroutines.sync.Mutex()

    /**
     * Retention checkpoint for the staged pilot unit flow: records the highest stage the
     * learner reached so the flow can resume at the right section after an app restart.
     * Deliberately non-scored (isValid = false): a checkpoint is navigation evidence only
     * and must never enter mastery or remediation scoring.
     */
    suspend fun recordPilotSectionCheckpoint(unitId: String, reachedStage: Int) {
        ensureInitialized()
        require(unitId.isNotBlank())
        require(reachedStage in 1..PilotSessionRetention.STAGE_FINISHED)
        pilotRetentionMutex.withLock {
            // Idempotence: the deterministic observation id yields a deterministic
            // mastery-event id, and mastery-event inserts are ABORT-on-conflict, so a
            // repeated checkpoint for the same unit+stage must be skipped before writing.
            val observationId = PilotSessionRetention.checkpointObservationId(unitId, reachedStage)
            val alreadyRecorded = dao.getAllObservationsForTask(PilotSessionRetention.TASK_TYPE_PILOT_SECTION)
                .any { it.observationId == observationId }
            if (alreadyRecorded) return@withLock
            recordLearningObservation(
                observationId = observationId,
                taskType = PilotSessionRetention.TASK_TYPE_PILOT_SECTION,
                itemVersion = PilotSessionRetention.ITEM_VERSION_PILOT_FLOW,
                pillar = null,
                scorePercent = null,
                dimensionsJson = PilotSessionRetention.checkpointDimensionsJson(unitId, reachedStage),
                rawEvidenceJson = JSONObject().put("unitId", unitId).put("reachedStage", reachedStage).toString(),
                evaluatorVersion = "pilot-retention-v1",
                confidence = 1f,
                isValid = false,
                validityReason = PilotSessionRetention.VALIDITY_REASON_CHECKPOINT
            )
            backfillPilotUnitProgress(unitId, reachedStage)
        }
    }

    /**
     * Checkpoint backfill: reaching the listening section (stage 2) means the deck
     * and puzzle sections (0-1) were completed, and finishing the flow (stage 5+)
     * means the reading/book section was completed. Mirror that into
     * repo_unit_progress so the unit's completion flags survive restart too and a
     * resumed unit does not look untouched on progress surfaces. Only ever raises
     * flags, never lowers them, and never touches masteryScore.
     */
    private suspend fun backfillPilotUnitProgress(unitId: String, reachedStage: Int) {
        if (reachedStage < 2) return
        val existing = dao.getRepoUnitProgressById(unitId)
        dao.upsertRepoUnitProgress(
            RepoUnitProgressEntity(
                unitId = unitId,
                masteryScore = existing?.masteryScore ?: 0f,
                visualDone = true,
                puzzleDone = true,
                bookDone = (existing?.bookDone == true) || reachedStage >= 5,
                situationDone = existing?.situationDone == true,
                lastPracticedAt = System.currentTimeMillis()
            )
        )
    }

    /**
     * Resume point for one unit's staged pilot flow, computed from persisted checkpoints.
     * @return null when the learner never reached past the entry stage (start normally),
     * otherwise the highest reached stage (1..6; 6 = flow finished).
     */
    suspend fun getPilotResumeStage(unitId: String): Int? {
        ensureInitialized()
        return PilotSessionRetention.resumeStageFor(
            dao.getAllObservationsForTask(PilotSessionRetention.TASK_TYPE_PILOT_SECTION),
            unitId
        )
    }

    /**
     * First-choice result of a pilot media comprehension quiz (the unit's listening episode
     * or video). Recorded as LISTENING skill evidence so wrong answers feed the existing
     * remediation planning (AdaptiveRemediationPlanner) that selects future practice -
     * the same loop reading-card results already use.
     */
    suspend fun recordPilotMediaQuizResult(
        unitId: String,
        mediaKind: String,
        firstChoiceCorrect: Map<Int, Boolean>,
        totalQuestions: Int
    ) {
        ensureInitialized()
        val score = ReadingCardEvidence.scorePercent(firstChoiceCorrect, totalQuestions) ?: return
        pilotRetentionMutex.withLock {
            // First record of the day only: the observation id is deterministic per
            // unit+kind+day, so a repeated same-day replay would hit mastery-event
            // ABORT-on-conflict - and replaying the same quiz is not fresh evidence.
            val observationId = "pilot_media_quiz_${mediaKind}_${unitId}_${currentEpochDay()}"
            val alreadyRecordedToday = dao.getAllObservationsForTask("MEDIA_COMPREHENSION")
                .any { it.observationId == observationId }
            if (alreadyRecordedToday) return@withLock
            recordLearningObservation(
                observationId = observationId,
                taskType = "MEDIA_COMPREHENSION",
                itemVersion = "pilot-media-quiz-v1:$mediaKind:$unitId",
                pillar = null,
                scorePercent = score,
                dimensionsJson = JSONObject(mapOf(
                    "correct" to firstChoiceCorrect.values.count { it },
                    "questions" to totalQuestions,
                    "firstChoiceOnly" to true,
                    "mediaKind" to mediaKind,
                    "unitId" to unitId
                )).toString(),
                rawEvidenceJson = JSONObject().put("unitId", unitId).put("mediaKind", mediaKind).toString(),
                evaluatorVersion = "pilot-media-quiz-v1",
                confidence = ReadingCardEvidence.reliability(totalQuestions),
                isValid = true,
                skillDomain = C1SkillDomain.LISTENING
            )
        }
    }

    /**
     * Pilot grammar mistake wiring (closes the pilot GAP: puzzle checks recorded nothing).
     * First failed Satzklammer check only - the UI gates retries after the target order
     * is shown, so repeated flailing never inflates occurrences. A later clean solve is a
     * remediation pass with the same auto-pruning rule as quiz mistakes.
     */
    suspend fun recordPilotPuzzleFirstWrong(
        unitId: String,
        pillarId: String,
        submittedOrder: String,
        targetOrder: String,
        syntaxRule: String
    ) {
        ensureInitialized()
        val mistakeKey = "pilot_puzzle_$unitId"
        val existing = dao.getMistakeByKey(mistakeKey)
        // Same-day repeats add no fresh evidence (the wrong-check feedback already
        // revealed the target order); only a first wrong on a new day raises occurrences.
        if (existing != null && epochDayOf(existing.lastSeenAt) >= currentEpochDay()) return
        dao.upsertMistake(
            MistakeLedgerEntity(
                mistakeKey = mistakeKey,
                sourceItemId = unitId,
                pillarId = pillarId,
                archetypeId = ErrorArchetype.WORD_ORDER_KLAMMER.id,
                contextSnippet = "Satzklammer Snap-Puzzle",
                wrongChoice = submittedOrder,
                correctForm = targetOrder,
                explanationDe = syntaxRule,
                occurrences = (existing?.occurrences ?: 0) + 1,
                remediationPasses = 0,
                isResolved = false,
                lastSeenAt = System.currentTimeMillis()
            )
        )
    }

    /**
     * Clean puzzle solve: remediation pass ONLY when the solve lands on a later day than
     * the last recorded wrong attempt. A same-day solve after the feedback revealed the
     * target order is copying, not retrieval, and must never erase evidence.
     */
    suspend fun recordPilotPuzzleSolved(unitId: String) {
        ensureInitialized()
        val existing = dao.getMistakeByKey("pilot_puzzle_$unitId") ?: return
        if (existing.isResolved) return
        if (epochDayOf(existing.lastSeenAt) >= currentEpochDay()) return
        val passes = existing.remediationPasses + 1
        val requiredPasses = if (existing.occurrences >= 2) 2 else 1
        dao.upsertMistake(
            existing.copy(
                remediationPasses = passes,
                isResolved = passes >= requiredPasses,
                lastSeenAt = System.currentTimeMillis()
            )
        )
    }

    /**
     * Pilot recall micro-check: the first selection is scoreable evidence (locked after
     * selection in the UI). Wrong first choice enters the ledger; a correct first choice
     * is a remediation pass. The free-text recall stage (self-reveal) is intentionally
     * NOT wired: passive self-assessment of free prose is not honest scoring evidence.
     */
    suspend fun recordPilotRecallFirstChoice(
        unitId: String,
        pillarId: String,
        prompt: String,
        chosenText: String,
        correctText: String,
        explanation: String,
        isCorrect: Boolean
    ) {
        ensureInitialized()
        val mistakeKey = "pilot_recall_$unitId"
        val existing = dao.getMistakeByKey(mistakeKey)
        val now = System.currentTimeMillis()
        if (!isCorrect) {
            // Same-day repeats add no fresh evidence.
            if (existing != null && epochDayOf(existing.lastSeenAt) >= currentEpochDay()) return
            dao.upsertMistake(
                MistakeLedgerEntity(
                    mistakeKey = mistakeKey,
                    sourceItemId = unitId,
                    pillarId = pillarId,
                    // Recall checks test unit-specific argumentation/rhetoric patterns, not
                    // one fixed grammar archetype; the pillar id carries the remediation axis.
                    // Unknown-to-enum ids are tolerated (ErrorArchetype lookup is nullable).
                    archetypeId = "PILOT_RECALL_CHECK",
                    contextSnippet = prompt,
                    wrongChoice = chosenText,
                    correctForm = correctText,
                    explanationDe = explanation,
                    occurrences = (existing?.occurrences ?: 0) + 1,
                    remediationPasses = 0,
                    isResolved = false,
                    lastSeenAt = now
                )
            )
        } else if (existing != null && !existing.isResolved) {
            // Same-day correct after seeing the explanation is not retrieval evidence.
            if (epochDayOf(existing.lastSeenAt) >= currentEpochDay()) return
            val passes = existing.remediationPasses + 1
            val requiredPasses = if (existing.occurrences >= 2) 2 else 1
            dao.upsertMistake(
                existing.copy(
                    remediationPasses = passes,
                    isResolved = passes >= requiredPasses,
                    lastSeenAt = now
                )
            )
        }
    }

    /**
     * Pilot register comparison (C1 formulation vs avoid phrase): the first pick is
     * scoreable; the UI fires it before the choice state changes. Same day-boundary
     * rules as puzzle/recall: same-day repeats and same-day passes after the revealed
     * answer are not evidence; archetype REGISTER_COLLOCATION fits the register choice.
     */
    suspend fun recordPilotContextFirstChoice(
        unitId: String,
        trackId: String,
        pillarId: String,
        chosenText: String,
        correctText: String,
        sceneLabel: String,
        grammarHint: String,
        isCorrect: Boolean
    ) {
        ensureInitialized()
        val mistakeKey = "pilot_context_${unitId}_$trackId"
        val existing = dao.getMistakeByKey(mistakeKey)
        val now = System.currentTimeMillis()
        if (!isCorrect) {
            if (existing != null && epochDayOf(existing.lastSeenAt) >= currentEpochDay()) return
            dao.upsertMistake(
                MistakeLedgerEntity(
                    mistakeKey = mistakeKey,
                    sourceItemId = unitId,
                    pillarId = pillarId,
                    archetypeId = ErrorArchetype.REGISTER_COLLOCATION.id,
                    contextSnippet = sceneLabel,
                    wrongChoice = chosenText,
                    correctForm = correctText,
                    explanationDe = grammarHint,
                    occurrences = (existing?.occurrences ?: 0) + 1,
                    remediationPasses = 0,
                    isResolved = false,
                    lastSeenAt = now
                )
            )
        } else if (existing != null && !existing.isResolved) {
            if (epochDayOf(existing.lastSeenAt) >= currentEpochDay()) return
            val passes = existing.remediationPasses + 1
            val requiredPasses = if (existing.occurrences >= 2) 2 else 1
            dao.upsertMistake(
                existing.copy(
                    remediationPasses = passes,
                    isResolved = passes >= requiredPasses,
                    lastSeenAt = now
                )
            )
        }
    }

    suspend fun recordPersonalizedBeat(
        exerciseId: String,
        beatType: String
    ) {
        ensureInitialized()
        // 6 Dec 2026 (owner directive P0.1a, Instinct): the generic bottom
        // continue passes "VISUAL_COMPLETE" with no learner response behind
        // it. That is Viewed, not practice: record NO progress, mastery or
        // daily-activity evidence for it. Renderer completions (real beat
        // type names) keep the full practice path below; assessed evidence
        // keeps flowing through the dedicated assessment callbacks.
        if (beatType == "VISUAL_COMPLETE") {
            return
        }
        // TRACK B (6 Dec 2026, worker 3): practice evidence only for a beat type this
        // build recognizes — a current DailyBeatType name or one of the three legacy
        // flag markers below. Anything else (a future type, a typo, an unparsable
        // payload name) describes a step we cannot identify: it is Viewed and must
        // write no progress, mastery or daily-activity evidence.
        val recognizedBeatType = DailyBeatType.entries.any { it.name == beatType } ||
            beatType == "BLIND_LISTEN" || beatType == "SPONTANEOUS_SPEAK" || beatType == "TRANSFER"
        if (!recognizedBeatType) {
            return
        }
        val now = System.currentTimeMillis()
        val ex = curriculum.getPersonalizedExerciseById(exerciseId) ?: return
        val existing = dao.getRepoUnitProgressById(exerciseId)
        val currentScore = existing?.masteryScore ?: 50f
        dao.upsertRepoUnitProgress(
            RepoUnitProgressEntity(
                unitId = exerciseId,
                masteryScore = currentScore,
                visualDone = (existing?.visualDone == true) || beatType == "BLIND_LISTEN",
                situationDone = (existing?.situationDone == true) || beatType == "SPONTANEOUS_SPEAK",
                puzzleDone = (existing?.puzzleDone == true) || beatType == "TRANSFER",
                bookDone = existing?.bookDone == true,
                lastPracticedAt = now
            )
        )
        dao.getAllPillarMasteryOnce().find { it.pillarId == ex.mappedPillar.id }?.let { p ->
            dao.upsertPillarMastery(
                p.copy(
                    activityCompletionCount = p.activityCompletionCount + 1,
                    lastPracticedAt = now
                )
            )
        }
        dao.getControllerConfigOnce()?.let { cfg ->
            dao.upsertControllerConfig(updateDailyActivity(cfg, 22, 2, cfg.diagnosticCalibrated))
        }
    }

    suspend fun recordSpontaneousCoachingEval(
        exercise: PersonalizedExercise,
        userReply: String,
        eval: SpontaneousCoachingEvaluation
    ) {
        recordPersonalizedBeat(exercise.id, "SPONTANEOUS_SPEAK")
        val now = System.currentTimeMillis()
        val nonBinaryEvidence = LearningEvidenceRules.buildRawEvidence(
            automaticityIndex = eval.confidence,
            confidenceRating = eval.confidence,
            metacognitiveNote = "Category: ${eval.primaryErrorCategory.labelDe}; Translation artifact: ${eval.detectedTranslationArtifactDe}"
        )
        recordLearningObservation(
            observationId = "spontaneous_${exercise.id}_$now",
            sessionId = null,
            taskType = "SPONTANEOUS_SPEAKING",
            itemVersion = exercise.id,
            pillar = exercise.mappedPillar,
            scorePercent = eval.overallScorePercent,
            dimensionsJson = JSONObject(eval.dimensionScores).toString(),
            rawEvidenceJson = nonBinaryEvidence,
            evaluatorVersion = "gemini-speaking-v3",
            confidence = eval.confidence,
            isValid = true,
            promptId = exercise.id
        )
        val hasDimensionBelowTarget = eval.dimensionScores.values.any { it < 82 } ||
            (eval.dimensionScores.isEmpty() && eval.naturalnessPercent < 82)
        if (hasDimensionBelowTarget) {
            val mappedArchetype = when (eval.primaryErrorCategory) {
                PersonalizationErrorCategory11.GRAMMAR_UNDER_PRESSURE,
                PersonalizationErrorCategory11.SENTENCE_FORMULATION -> ErrorArchetype.WORD_ORDER_KLAMMER
                PersonalizationErrorCategory11.INTERPRETATION -> ErrorArchetype.MOOD_MODALITY
                else -> ErrorArchetype.REGISTER_COLLOCATION
            }
            val pfKey = "pf_${exercise.id}_${eval.primaryErrorCategory.id}"
            dao.upsertMistake(MistakeActivityPolicy.recordOccurrence(dao.getMistakeByKey(pfKey),
                MistakeLedgerEntity(
                    mistakeKey = pfKey,
                    sourceItemId = "uquiz_s5-spontaneous",
                    pillarId = exercise.mappedPillar.id,
                    archetypeId = mappedArchetype.id,
                    contextSnippet = "${eval.primaryErrorCategory.id}: ${exercise.title}",
                    wrongChoice = userReply.take(85),
                    correctForm = (eval.naturalAlternatives.firstOrNull() ?: exercise.delayedRetrievalTarget).take(115),
                    explanationDe = "${eval.primaryErrorCategory.labelDe} — ${eval.targetedRepetitionPromptDe}",
                    occurrences = 1,
                    remediationPasses = 0,
                    isResolved = false,
                    lastSeenAt = now
                ))
            )
        }
    }

    /** Difficulty label of a media mission ("C1.1", "C1.2", ...), for the listening level calibration. Null when unknown. */
    suspend fun mediaMissionDifficulty(missionId: String): String? {
        ensureInitialized()
        return curriculum.getMediaImmersionMissionById(missionId)?.difficulty
    }

    suspend fun recordMediaMissionCompleted(missionId: String, quizCorrect: Boolean) {
        ensureInitialized()
        val now = System.currentTimeMillis()
        val mission = curriculum.getMediaImmersionMissionById(missionId)
        val pillar = mission?.mappedPillar ?: C1Pillar.MODALPARTIKELN

        dao.upsertRepoUnitProgress(
            RepoUnitProgressEntity(
                unitId = "media_$missionId",
                masteryScore = dao.getRepoUnitProgressById("media_$missionId")?.masteryScore ?: 48f,
                visualDone = true,
                puzzleDone = quizCorrect,
                bookDone = true,
                situationDone = true,
                lastPracticedAt = now
            )
        )

        val nonBinaryEvidence = LearningEvidenceRules.buildRawEvidence(
            automaticityIndex = if (quizCorrect) 0.8f else 0.4f,
            confidenceRating = if (quizCorrect) 0.7f else 0.4f
        )
        recordLearningObservation(
            observationId = "media_${missionId}_$now",
            sessionId = null,
            taskType = "MEDIA_COMPREHENSION",
            itemVersion = missionId,
            pillar = pillar,
            scorePercent = if (quizCorrect) 100 else 0,
            dimensionsJson = JSONObject(mapOf("quizCorrect" to quizCorrect)).toString(),
            rawEvidenceJson = nonBinaryEvidence,
            evaluatorVersion = "media-quiz-v1",
            confidence = 0.5f,
            isValid = true,
            promptId = missionId
        )

        dao.getControllerConfigOnce()?.let { cfg ->
            dao.upsertControllerConfig(
                updateDailyActivity(cfg, xpGain = if (quizCorrect) 28 else 16, minutesGain = 4, calibrated = true)
            )
        }
    }

    /**
     * Listening workflow free responses (MASTER-SPEC §11.4: Hauptaussage,
     * Zusammenfassung, Argumentation, Reaktion). These are learner PRODUCTION,
     * not auto-graded answers: recorded with scorePercent = null and
     * isValid = false (reason UNGRADED_FREE_RESPONSE) so no scoring analytic
     * ever treats them as assessments — every analytics query filters
     * isValid && scorePercent != null, so the raw record is preserved without
     * a fabricated score. The daily-activity gain DOES feed the learner model
     * (minutes/xp drive goal progress and post-session adaptation).
     */
    suspend fun recordListeningFreeResponse(missionId: String, mode: String, responseText: String) {
        val trimmed = responseText.trim()
        if (trimmed.isEmpty()) return
        ensureInitialized()
        val now = System.currentTimeMillis()
        val mission = curriculum.getMediaImmersionMissionById(missionId)
        val pillar = mission?.mappedPillar ?: C1Pillar.MODALPARTIKELN
        val wordCount = trimmed.split(Regex("\\s+")).size
        val nonBinaryEvidence = LearningEvidenceRules.buildRawEvidence(
            automaticityIndex = 0.5f,
            confidenceRating = 0.5f
        )
        recordLearningObservation(
            observationId = "media_fr_${missionId}_${mode}_$now",
            sessionId = null,
            taskType = "MEDIA_FREE_RESPONSE",
            itemVersion = missionId,
            pillar = pillar,
            scorePercent = null,
            dimensionsJson = JSONObject(mapOf("mode" to mode, "wordCount" to wordCount, "chars" to trimmed.length)).toString(),
            rawEvidenceJson = nonBinaryEvidence,
            evaluatorVersion = "listening-free-response-v1",
            confidence = 0.4f,
            isValid = false,
            validityReason = "UNGRADED_FREE_RESPONSE",
            promptId = missionId
        )
        dao.getControllerConfigOnce()?.let { cfg ->
            dao.upsertControllerConfig(
                updateDailyActivity(cfg, xpGain = 8, minutesGain = 2, calibrated = true)
            )
        }
    }

    /**
     * State-of-the-Art Active Post-Session Adaptation:
     * Runs immediately when the user finishes a Daily Stint (no initial assessment needed):
     * 1) Computes empirical accuracy & RT latency across recent attempts
     * 2) Upgrades/stabilizes pillar target difficulty tiers based on automaticity
     * 3) Shifts ControllerStrategyMode if mistakes cluster or exam-sprint threshold is reached
     * 4) Sweeps mastered low-ROI items & computes tomorrow's optimal next-stint preview
     */
    suspend fun concludeDailyStintAndAdapt(
        completedSectorsCount: Int,
        nextStintOffset: Int,
        sessionStartedAtMs: Long,
        plannedDurationMinutes: Int,
        coachFeedbackRequests: List<CoachFeedbackRequest> = emptyList(),
        lastSessionPillars: Set<C1Pillar> = emptySet(),
        assessmentWindowStartMs: Long = sessionStartedAtMs
    ) =
        concludeDailyStintAndAdaptImpl(
            completedSectorsCount, nextStintOffset, sessionStartedAtMs, plannedDurationMinutes,
            coachFeedbackRequests, assessmentWindowStartMs = assessmentWindowStartMs
        )


    // §7.9 duration calibration (record-only): persist the observed elapsed
    // time against the planned estimate so a later pass can calibrate the
    // planner. No estimate is changed here; the record lives in the
    // controller-decision ledger next to the other conclude-time decisions.
    suspend fun recordSessionDurationCalibration(elapsedMinutes: Int, plannedDurationMinutes: Int, now: Long) {
        recordControllerDecision(
            decisionType = "SESSION_DURATION_CALIBRATION",
            selectedAction = "$elapsedMinutes/$plannedDurationMinutes",
            rationale = "Session took $elapsedMinutes min against a $plannedDurationMinutes min plan.",
            observationIds = emptyList(),
            createdAt = now,
            metadataJson = JSONObject().apply {
                put("plannedDurationMinutes", plannedDurationMinutes)
                put("elapsedDurationMinutes", elapsedMinutes)
            }.toString()
        )
    }

    data class StrategyModeOutcome(
        val prevMode: ControllerStrategyMode,
        val nextMode: ControllerStrategyMode,
        val unresolvedCount: Int
    )

    // Rolling window over the last 30 answers (not one session) plus hysteresis in the policy,
    // so the plan does not flip on a single bad day. Decision logic lives in
    // StrategyModeEvaluator (extracted seam); this call loads data and persists the outcome.
    suspend fun evaluateAndApplyStrategyMode(
        pillarEntities: Map<String, PillarMasteryEntity>,
        // 2 Dec 2026 (Instinct, lane B): minutes credited to today's total by this
        // call. Conclude passes the measured remainder; the default keeps the old 2.
        minutesGain: Int = 2
    ): StrategyModeOutcome {
        val unresolvedCount = dao.getMistakeLedgerOnce().count { !it.isResolved }
        val overallAvg = pillarEntities.values.map { it.masteryScore }.average().toFloat()
        val projectedMasterySigma = pillarEntities.values.map { it.confidenceSigma }.average().toFloat()
        val oldConfig = dao.getControllerConfigOnce()
        val prevMode = ControllerStrategyMode.entries.find { it.id == oldConfig?.strategyModeId }
            ?: ControllerStrategyMode.PARETO_80_20

        // Rolling window over the last 30 answers (not one session) plus hysteresis in the policy,
        // so the plan does not flip on a single bad day. A CUSUM change-point on the same
        // stream flags a real drop in ~5-8 answers (surfaced in diagnostics; used by the
        // threshold replay harness) without widening the policy's window.
        // Decision logic lives in StrategyModeEvaluator (extracted seam); this call site
        // only loads the data and persists the outcome.
        val rollingLogs = dao.getRecentLogsOnce().take(30)
        val modeDecision = StrategyModeEvaluator.evaluate(
            StrategyModeEvaluator.Inputs(
                previousMode = prevMode,
                config = StrategyModeEvaluator.ControllerSnapshot(
                    strategyModeId = oldConfig?.strategyModeId,
                    repairRequestSessions = oldConfig?.repairRequestSessions ?: 0,
                    recoverySessions = oldConfig?.recoverySessions ?: 0,
                    repairStuckSessions = oldConfig?.repairStuckSessions ?: 0
                ),
                recentAnswerCorrectness = rollingLogs.map { it.isCorrect },
                unresolvedMistakes = unresolvedCount,
                overallMastery = overallAvg,
                masterySigma = projectedMasterySigma
            )
        )
        val nextMode = modeDecision.nextMode
        recordControllerDecision(
            decisionType = "STRATEGY_MODE_EVALUATION",
            selectedAction = nextMode.id,
            rationale = modeDecision.rationale,
            observationIds = emptyList()
        )

        oldConfig?.let { cfg ->
            dao.upsertControllerConfig(
                updateDailyActivity(
                    cfg.copy(
                        strategyModeId = nextMode.id,
                        repairRequestSessions = modeDecision.newState.repairRequestSessions,
                        recoverySessions = modeDecision.newState.recoverySessions,
                        repairStuckSessions = modeDecision.newState.repairStuckSessions
                    ),
                    xpGain = 35,
                    minutesGain = minutesGain,
                    calibrated = true
                )
            )
        }
        return StrategyModeOutcome(prevMode, nextMode, unresolvedCount)
    }

    // AI Coach Debrief: built only from this session's real scored observations. Skills with
    // no evidence are absent — the coach never invents an assessment.
    suspend fun buildSessionCoachDebrief(
        scoredObservations: List<LearningObservationEntity>,
        retentionObservations: List<LearningObservationEntity>,
        sessionStartedAtMs: Long,
        focusPillar: String,
        plannedDurationMinutes: Int,
        nextControlState: MasterControlState,
        elapsedMinutes: Int? = null
    ): CoachDebrief {
        val coachObservations = scoredObservations
            .mapNotNull { obs ->
                val skill = C1SkillDomain.fromId(obs.skillId) ?: C1SkillDomain.fromId(obs.pillarId)
                if (skill == null || obs.scorePercent == null) return@mapNotNull null
                val recurring = dao.getPreviousComparableLearningObservation(
                    taskType = obs.taskType, itemVersion = obs.itemVersion, beforeTime = sessionStartedAtMs
                )?.scorePercent?.let { it < 70 } == true
                CoachObservation(
                    skill = skill,
                    scorePercent = obs.scorePercent,
                    recurring = recurring,
                    noteDe = if (obs.taskType == "VISUAL_CHECKPOINT" && skill == C1SkillDomain.PRAGMATICS) {
                        "passende Gesprächsreaktion erkannt"
                    } else if (obs.taskType == "VISUAL_CHECKPOINT") "Antwort im Lerncheck"
                    else obs.taskType.replace('_', ' ').lowercase()
                )
            }
        // Keep separate observations: CoachDebriefEngine aggregates per skill only after
        // it can distinguish repeated evidence in this session from a single task result.
        // Expressions that were queried in SRS recall but not scored well today.
        val unresolvedExpressions = retentionObservations
            .filter { (it.scorePercent ?: 0) < 70 }
            .map { it.itemVersion }
            .take(5)
            .distinct()
        return CoachDebriefEngine.build(
            sessionTitleDe = "Session · $focusPillar",
            sessionId = "session-$sessionStartedAtMs",
            durationMinutes = plannedDurationMinutes,
            observations = coachObservations,
            unresolvedExpressions = unresolvedExpressions,
            nextSessionTitles = nextControlState.dailySessionQueue.take(3).map { it.title },
            profile = personalisationProfileProvider(),
            fieldErrors = fieldErrorFeedbackProvider(),
            fieldScenarios = fieldScenarioProvider()
        ).copy(
            elapsedDurationMinutes = elapsedMinutes,
            plannedDurationMinutes = plannedDurationMinutes
        )
    }

    suspend fun updateStrategyMode(mode: ControllerStrategyMode) {
        ensureInitialized()
        dao.getControllerConfigOnce()?.let {
            dao.upsertControllerConfig(
                it.copy(
                    strategyModeId = mode.id,
                    repairRequestSessions = 0,
                    recoverySessions = 0
                )
            )
        }
    }

    suspend fun updateDailyGoal(minutes: Int) {
        ensureInitialized()
        dao.getControllerConfigOnce()?.let { dao.upsertControllerConfig(it.copy(dailyGoalMinutes = minutes.coerceIn(5, 60))) }
    }

    suspend fun resetDiagnosticTelemetry() {
        dao.clearSessionLogs()
        dao.clearSrsStates()
        dao.clearMistakes()
        dao.clearPrunedContent()
        dao.clearRepoUnitProgress()
        dao.clearAiSlides()
        dao.clearAiVocab()
        dao.clearAiQuiz()
        dao.clearAllAdaptiveTaskEvidence()
        dao.clearAdaptiveLearningTasks()
        val now = System.currentTimeMillis()
        val seededPillars = C1Pillar.entries.map { pillar ->
            val (baseScore, initSigma) = when (pillar) {
                C1Pillar.NOMINALISIERUNG -> 48f to 20f
                C1Pillar.SATZGEFUEGE -> 45f to 18f
                C1Pillar.MODALPARTIKELN -> 46f to 18f
                C1Pillar.RHETORIK -> 49f to 17f
                C1Pillar.KONJUNKTIV -> 54f to 16f
                C1Pillar.NOMEN_VERB -> 56f to 15f
                C1Pillar.ADJEKTIV_NOMEN -> 55f to 15f
                C1Pillar.VERB_ADVERB -> 55f to 15f
            }
            PillarMasteryEntity(
                pillarId = pillar.id,
                masteryScore = baseScore,
                confidenceSigma = initSigma,
                targetDifficultyTier = PsychometricMathEngine.selectDifficultyTier(
                    baseScore, initSigma, currentTier = 2
                ),
                attemptsCount = 0,
                correctCount = 0,
                recentStreak = 0,
                visualSlidesCompleted = 0,
                lastPracticedAt = now
            )
        }
        dao.upsertAllPillarMastery(seededPillars)
        dao.upsertAllErrorPatterns(ErrorArchetype.entries.map { ErrorPatternEntity(it.id, 0, 0, 0L) })
        dao.getControllerConfigOnce()?.let {
            dao.upsertControllerConfig(
                it.copy(
                    diagnosticCalibrated = true,
                    minutesToday = 0,
                    streakDays = 0,
                    totalXp = 0,
                    lastActiveEpochDay = currentEpochDay(),
                    selectedContextTrackId = CONTEXT_TRACK_AUTO
                )
            )
        }
    }

    suspend fun deleteAllLearnerData() {
        dao.deleteAllLearnerData()
        lastRecordedPredictionKey = null
        ensureInitialized()
    }

    suspend fun updateDailyActivity(
        config: ControllerConfigEntity,
        xpGain: Int,
        minutesGain: Int,
        calibrated: Boolean
    ): ControllerConfigEntity {
        val today = currentEpochDay()
        val hasProgressGain = xpGain > 0 || minutesGain > 0
        if (hasProgressGain) dao.recordDailyActivity(today, System.currentTimeMillis())
        val newStreak = when {
            !hasProgressGain -> config.streakDays
            config.lastActiveEpochDay == today -> max(1, config.streakDays)
            config.lastActiveEpochDay == today - 1 -> config.streakDays + 1
            else -> 1
        }
        val newMinutes = if (config.lastActiveEpochDay == today) config.minutesToday + minutesGain else minutesGain
        // Lane B (2 Dec 2026, Instinct): remember what the per-answer estimates already
        // credited so conclude can top the day up to the measured session time.
        minutesCreditedSinceConclude += minutesGain
        return config.copy(
            minutesToday = newMinutes,
            streakDays = newStreak,
            totalXp = config.totalXp + xpGain,
            lastActiveEpochDay = today,
            diagnosticCalibrated = calibrated
        )
    }

    /** Minutes credited to the day by per-event estimates since the last conclude (lane B, 2 Dec 2026, Instinct). */
    @Volatile
    internal var minutesCreditedSinceConclude: Int = 0

    fun currentEpochDay(): Long = epochDayProvider()

    /** Epoch day for a millisecond timestamp, same local-time convention as the provider. */
    private fun epochDayOf(timestampMs: Long): Long =
        (timestampMs + java.util.TimeZone.getDefault().getOffset(timestampMs)) / 86_400_000L

    companion object {
        const val CONTEXT_TRACK_AUTO = "AUTO"

        /**
         * Test infrastructure seam: source of "today" for weekly-rhythm weighting.
         * Production keeps the default system clock; unit tests may pin this to a
         * fixed date so weekday-dependent queue assertions stay deterministic.
         */
        /** Minutes practised on [today]; the stored counter only belongs to [lastActiveEpochDay]. */
        fun minutesTodayOn(stored: Int, lastActiveEpochDay: Long, today: Long): Int =
            if (lastActiveEpochDay == today) stored else 0

        var epochDayProvider: () -> Long = {
            // java.time is API 26+ and the app has no desugaring (minSdk 24), so
            // compute the local epoch day from the system clock instead.
            val nowMs = System.currentTimeMillis()
            (nowMs + java.util.TimeZone.getDefault().getOffset(nowMs)) / 86_400_000L
        }
        val AUTO_ROTATION_ORDER = listOf(
            ContextTrack.GENERAL,
            ContextTrack.ENGINEERING,
            ContextTrack.SOCIAL,
            ContextTrack.COACHING
        )
    }
}
