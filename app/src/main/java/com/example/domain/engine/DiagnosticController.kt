package com.example.domain.engine

import android.content.Context
import android.util.Log
import com.example.ai.GeminiC1Service
import com.example.data.local.AppDatabase
import com.example.data.curriculum.C1CurriculumRepository
import com.example.data.local.AiGeneratedQuizEntity
import com.example.data.local.AiGeneratedSlideEntity
import com.example.data.local.AiGeneratedVocabEntity
import com.example.data.local.AdaptiveLearningTaskEntity
import com.example.data.local.AdaptiveTaskEvidenceEntity
import com.example.data.local.AdaptiveTaskPromptEntity
import com.example.data.local.AssessmentResultEntity
import com.example.data.local.SpeakingBenchmarkRatingEntity
import com.example.data.local.LearningObservationEntity
import com.example.data.local.SpeakingRecordingEntity
import com.example.data.local.WritingSubmissionEntity
import com.example.data.local.ControllerConfigEntity
import com.example.data.local.ContentGateResultEntity
import com.example.data.local.ControllerDecisionRecordEntity
import com.example.data.local.StoryArcProgressEntity
import com.example.data.local.DiagnosticDao
import com.example.data.local.DiagnosticSessionLogEntity
import com.example.data.local.ErrorPatternEntity
import com.example.data.local.GeneratedContentVersionEntity
import com.example.data.local.DailyActivityEntity
import com.example.data.local.MasteryEventEntity
import com.example.data.local.MistakeLedgerEntity
import com.example.data.local.PillarMasteryEntity
import com.example.data.local.PrunedContentEntity
import com.example.data.local.ReadingMissionStepEntity
import com.example.data.local.OfflineAssessmentQueueEntity
import com.example.data.local.RepoUnitProgressEntity
import com.example.data.local.SavedVocabularyDao
import com.example.data.local.SavedWordReviewItem
import com.example.data.local.SavedWordSenseEntity
import com.example.data.local.SrsCardStateEntity
import com.example.domain.engine.ContentGate
import com.example.domain.model.AiMutationReport
import com.example.domain.model.AdaptiveRemediationPlan
import com.example.domain.model.AdaptiveInterventionType
import com.example.domain.model.AdaptiveProductionAssessment
import com.example.domain.model.AdaptiveProductionPrompt
import com.example.domain.model.C1Pillar
import com.example.domain.model.C1QuizItem
import com.example.domain.model.C1SkillDomain
import com.example.domain.model.C1VocabCard
import com.example.domain.model.CognitiveLoadLevel
import com.example.domain.model.ContextTrack
import com.example.domain.model.ControllerStrategyMode
import com.example.domain.model.ErrorArchetype
import com.example.domain.model.PersonalizationErrorCategory11
import com.example.domain.model.PersonalizedExercise
import com.example.domain.model.PostSessionAdaptationSummary
import com.example.domain.model.PrioritizedPersonalizedExercise
import com.example.domain.model.PrioritizedRepoUnit
import com.example.domain.model.RoadmapStageGroup
import com.example.domain.model.SkillEvidenceSnapshot
import com.example.domain.model.SituationAiFeedback
import com.example.domain.model.SpontaneousCoachingEvaluation
import com.example.domain.model.VisualDiagramType
import com.example.domain.model.VisualLessonModule
import com.example.domain.model.VisualSlide
import com.example.domain.model.WritingDiagnosticResult
import com.example.domain.model.WritingFeedbackCategory
import com.example.domain.model.WritingOriginalValidity
import com.example.domain.model.LearnerProfileDefaults
import com.example.data.resource.GermanLearningResource
import org.json.JSONObject
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.launch
import kotlinx.coroutines.sync.withLock
import kotlin.math.max
import kotlin.math.min
import kotlin.math.roundToInt
import kotlin.math.pow
import java.util.UUID
import java.security.MessageDigest
import java.util.Locale

/** Reliability of one multiple-choice tap as evidence (a measurement property, not learner confidence). */
private const val QUIZ_EVIDENCE_RELIABILITY = 0.5f
private const val IRT_RECALIBRATE_EVERY = 25
private const val ADAPTIVE_TASK_PENDING = "PENDING"
private const val ADAPTIVE_TASK_COMPLETED = "COMPLETED"
private const val ADAPTIVE_STAGE_REMEDIATE = "REMEDIATE"
private const val ADAPTIVE_STAGE_TRANSFER = "DELAYED_TRANSFER"
private const val ADAPTIVE_STAGE_WEEKLY_TRANSFER = "WEEKLY_TRANSFER"
private const val WEEKLY_TRANSFER_DELAY_HOURS = 168L

private fun normalizePromptText(value: String): String =
    value.lowercase(Locale.ROOT).replace(Regex("\\s+"), " ").trim()

private fun quizTemplateVersion(item: C1QuizItem, skill: C1SkillDomain?): String {
    val canonical = listOf(
        normalizePromptText(item.promptDe),
        normalizePromptText(item.contextSnippet),
        normalizePromptText(item.options[item.correctIndex]),
        item.options.map(::normalizePromptText).sorted().joinToString("\n")
    ).joinToString("\n---\n")
    val fingerprint = MessageDigest.getInstance("SHA-256")
        .digest(canonical.toByteArray(Charsets.UTF_8))
        .joinToString("") { byte -> "%02x".format(byte) }
    return "quiz-${skill?.id?.lowercase(Locale.ROOT) ?: "general"}-v1#template=$fingerprint"
}

private fun AiGeneratedQuizEntity.toVersionPayload(): String = JSONObject().apply {
    put("id", id)
    put("pillarId", pillarId)
    put("difficulty", difficulty)
    put("archetypeId", archetypeId)
    put("promptDe", promptDe)
    put("contextSnippet", contextSnippet)
    put("option0", option0)
    put("option1", option1)
    put("option2", option2)
    put("option3", option3)
    put("correctIndex", correctIndex)
    put("explanationDe", explanationDe)
    put("explanationEn", explanationEn)
    put("trapNote", trapNote)
    put("createdAt", createdAt)
    put("remediationTaskId", remediationTaskId)
    put("remediationStage", remediationStage)
    put("remediationCycle", remediationCycle)
    put("assessedSkillId", assessedSkillId)
    put("sourceResourceTitle", sourceResourceTitle)
    put("sourceResourceUrl", sourceResourceUrl)
    put("generatedContentKey", generatedContentKey)
    put("sourceResourceAccessNote", sourceResourceAccessNote)
}.toString()

private fun String.toAiGeneratedQuizEntity(): AiGeneratedQuizEntity {
    val json = JSONObject(this)
    fun nullableString(key: String): String? =
        if (!json.has(key) || json.isNull(key)) null else json.getString(key)
    return AiGeneratedQuizEntity(
        id = json.getString("id"),
        pillarId = json.getString("pillarId"),
        difficulty = json.getInt("difficulty"),
        archetypeId = json.getString("archetypeId"),
        promptDe = json.getString("promptDe"),
        contextSnippet = json.getString("contextSnippet"),
        option0 = json.getString("option0"),
        option1 = json.getString("option1"),
        option2 = json.getString("option2"),
        option3 = json.getString("option3"),
        correctIndex = json.getInt("correctIndex"),
        explanationDe = json.getString("explanationDe"),
        explanationEn = json.getString("explanationEn"),
        trapNote = json.getString("trapNote"),
        createdAt = json.getLong("createdAt"),
        remediationTaskId = nullableString("remediationTaskId"),
        remediationStage = nullableString("remediationStage"),
        remediationCycle = if (json.isNull("remediationCycle")) null else json.getInt("remediationCycle"),
        assessedSkillId = nullableString("assessedSkillId"),
        sourceResourceTitle = nullableString("sourceResourceTitle"),
        sourceResourceUrl = nullableString("sourceResourceUrl"),
        generatedContentKey = nullableString("generatedContentKey"),
        sourceResourceAccessNote = nullableString("sourceResourceAccessNote")
    )
}

private fun AdaptiveTaskPromptEntity.toVersionPayload(): String = JSONObject()
    .put("taskId", taskId)
    .put("stage", stage)
    .put("cycleNumber", cycleNumber)
    .put("promptIndex", promptIndex)
    .put("promptId", promptId)
    .put("skillId", skillId)
    .put("titleDe", titleDe)
    .put("contextDe", contextDe)
    .put("instructionDe", instructionDe)
    .put("targetObjectiveDe", targetObjectiveDe)
    .put("sourceResourceTitle", sourceResourceTitle)
    .put("sourceResourceUrl", sourceResourceUrl)
    .put("sourceResourceAccessNote", sourceResourceAccessNote)
    .put("createdAt", createdAt)
    .toString()

private fun String.toAdaptiveTaskPromptEntity(): AdaptiveTaskPromptEntity {
    val json = JSONObject(this)
    fun nullableString(key: String): String? =
        if (!json.has(key) || json.isNull(key)) null else json.getString(key)
    return AdaptiveTaskPromptEntity(
        taskId = json.getString("taskId"),
        stage = json.getString("stage"),
        cycleNumber = json.getInt("cycleNumber"),
        promptIndex = json.getInt("promptIndex"),
        promptId = json.getString("promptId"),
        skillId = json.getString("skillId"),
        titleDe = json.getString("titleDe"),
        contextDe = json.getString("contextDe"),
        instructionDe = json.getString("instructionDe"),
        targetObjectiveDe = json.getString("targetObjectiveDe"),
        sourceResourceTitle = nullableString("sourceResourceTitle"),
        sourceResourceUrl = nullableString("sourceResourceUrl"),
        sourceResourceAccessNote = nullableString("sourceResourceAccessNote"),
        createdAt = json.getLong("createdAt")
    )
}

typealias AdaptiveDiagnosticController = DiagnosticController

/**
 * State-of-the-Art Psychometric & Decision-Theoretic Controller:
 * - Kalman-Bayesian 3PL + Response-Time IRT (detects automaticity vs. mental translation)
 * - Custom power-law SRS retention & desirable-difficulty scheduling
 * - Expected-Value-Per-Minute (EVPM) Dynamic Knapsack & Cognitive-Ergonomic Reordering
 * - Real-Time On-the-Fly Content Adaptation + Closed-Loop Gemini Curriculum Mutation
 */
class DiagnosticController(
    private val dao: DiagnosticDao,
    private val curriculum: C1CurriculumRepository,
    private val geminiService: GeminiC1Service = GeminiC1Service(),
    private val learnerProfileProvider: () -> String = { LearnerProfileDefaults.NEUTRAL },
    private val lessonDao: com.example.data.local.AuthenticLessonDao? = null,
    private val articleResourcesProvider: () -> List<com.example.data.resource.GermanLearningResource> = { emptyList() },
    private val vocabularyRanker: com.example.domain.vocabulary.VocabularyFrequencyRanker? = null,
    private val savedVocabularyDao: SavedVocabularyDao? = null,
    private val contentAssetDao: com.example.data.local.ContentAssetDao? = null,
    private val cachedArticleDao: com.example.data.local.CachedArticleDao? = null
) {
    constructor(
        context: Context,
        geminiService: GeminiC1Service = GeminiC1Service(),
        learnerProfileProvider: () -> String = { LearnerProfileDefaults.NEUTRAL },
        database: AppDatabase = AppDatabase.getInstance(context.applicationContext)
    ) : this(
        dao = database.diagnosticDao(),
        curriculum = C1CurriculumRepository(context.applicationContext),
        geminiService = geminiService,
        learnerProfileProvider = learnerProfileProvider,
        lessonDao = database.authenticLessonDao(),
        savedVocabularyDao = database.savedVocabularyDao(),
        articleResourcesProvider = {
            com.example.data.resource.GermanLearningResourceDiscovery.curatedForExplore(context.applicationContext)
        },
        // Frequency backbone for new-card introduction order (steal #6).
        // If the asset is missing the queue silently keeps its old order -
        // an honest degradation, never a crash.
        vocabularyRanker = try {
            com.example.domain.vocabulary.VocabularyFrequencyRanker.fromAssetJson(
                context.applicationContext.assets.open("de_frequency_ranks.json")
                    .bufferedReader().use { it.readText() }
            )
        } catch (e: Exception) {
            null
        },
        contentAssetDao = database.contentAssetDao(),
        cachedArticleDao = database.cachedArticleDao()
    )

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
    ): com.example.data.local.AuthenticLessonEntity? {
        val owner = lessonDao ?: return null
        val store = AuthenticLessonStore(owner)
        val day = currentEpochDay()
        val brief = state.pillarSnapshots.sortedBy { it.pillar.id }
            .joinToString(";") { "${it.pillar.id}:${it.mastery.roundToInt()}:${it.unresolvedMistakesCount}" }
        val existing = owner.forDay(day)
        // A persisted article journey owns its day until completion. Never
        // replace it with a different source after process recreation.
        if (existing?.provenance == "AUTHENTIC_ARTICLE") return existing

        val focusSkills = WeeklyRhythm.focusSkillsForEpochDay(day)
        val weakPillars = state.pillarSnapshots.filter { it.mastery < 72f }.map { it.pillar }.toSet()
        // Reading days use a live publisher article as the lesson anchor.
        // The article body stays in the native reader; no generated passage is
        // substituted when the article cannot be extracted.
        if (existing == null && state.dailyGoalMinutes >= 23 &&
            AuthenticArticleLessonEngine.articleTrackOwnsDay(day)
        ) {
            val article = AuthenticArticleLessonEngine.selectArticle(
                com.example.data.resource.LiveResourcePool.snapshot(),
                focusSkills,
                day,
                declaredInterestTopics
            )
            val verifiedBody = validatedPublisherArticleBody?.takeIf {
                it.length >= 300 && validatedArticleResourceId == article?.id
            }
            if (article != null && verifiedBody != null) {
                return store.ensureArticleDay(
                    article = article,
                    weakPillars = weakPillars,
                    epochDay = day,
                    learnerBrief = brief,
                    now = System.currentTimeMillis(),
                    publisherArticleBody = verifiedBody,
                    sourceWasCached = publisherArticleWasCached,
                    requestedMinutes = state.dailyGoalMinutes
                )
            }
        }

        // Listening days and honest no-article fallback keep the original
        // seven-stage audio lesson and its generation safeguards.
        val lesson = store.ensureDay(
            curriculum.getAuthenticListeningMissions(),
            focusSkills,
            weakPillars,
            day,
            brief,
            System.currentTimeMillis(),
            state.dailyGoalMinutes
        ) ?: return null
        curriculum.getAuthenticListeningMissions().firstOrNull { it.id == lesson.resourceId }?.let { mission ->
            ingestMissionAsset(mission, day)
        }
        if (!generate) return lesson
        val mission = curriculum.getAuthenticListeningMissions().firstOrNull { it.id == lesson.resourceId } ?: return lesson
        return store.generateOnce(lesson.lessonId, mission, brief, geminiService.authenticLessonGenerator())
    }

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
        val body = try { cachedArticleDao?.get(resource.url)?.body } catch (_: Exception) { null }
        val store = contentAssetStore.value ?: return
        val asset = try {
            store.ingest(resource, body, WeeklyRhythm.focusSkillsForEpochDay(epochDay))
        } catch (_: Exception) { null } ?: return
        // N-D-04: a swallowed exception here hid a broken usage counter (and
        // with it the weekly rhythm's recommendations) from every diagnosis.
        try {
            store.recordUsage(asset, epochDay, sessionKind)
        } catch (error: Exception) {
            Log.w("DiagnosticController", "Content usage recording failed for ${resource.url}", error)
        }
    }

    /** Mission sources enter the same reusable library through their external URL. */
    private suspend fun ingestMissionAsset(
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
    private val adaptiveProductionAssessmentMutex = kotlinx.coroutines.sync.Mutex()
    private val offlineAssessmentRetryMutex = kotlinx.coroutines.sync.Mutex()
    private val pilotRetentionLock = lessonAssessmentMutex // placeholder

    /** A lesson stage owns its assessment. A Continue tap cannot create evidence. */
    suspend fun assessAuthenticLessonStage(lessonId: String, stageId: String, response: String): Result<AdaptiveProductionAssessment> {
        lessonAssessmentMutex.lock()
        return try { assessAuthenticLessonStageLocked(lessonId, stageId, response) }
        finally { lessonAssessmentMutex.unlock() }
    }

    private suspend fun assessAuthenticLessonStageLocked(lessonId: String, stageId: String, response: String): Result<AdaptiveProductionAssessment> {
        val owner = lessonDao ?: return Result.failure(IllegalStateException("Lesson storage is unavailable"))
        val lesson = owner.get(lessonId) ?: return Result.failure(IllegalArgumentException("Unknown lesson"))
        val stage = owner.activateNext(lessonId, stageId)
            ?: return Result.failure(IllegalStateException("Lesson is already complete"))
        if (stage.stageId != stageId) return Result.failure(IllegalStateException("Complete the preceding stage first"))
        // Recover the narrow crash window after scored evidence committed but before
        // the completion link did. A stable evidence ID prevents duplicate mastery.
        val saved = owner.evidence("lesson-evidence:$stageId")
        if (saved != null && saved.isValid && saved.promptId == stageId && saved.skillId == stage.skillId) {
            val raw = JSONObject(saved.rawEvidenceJson)
            val dims = JSONObject(saved.dimensionsJson)
            val scores = dims.keys().asSequence().filter { dims.opt(it) is Number }
                .associateWith { dims.getInt(it) }
            if (owner.completeNext(lessonId, stageId, saved.observationId, System.currentTimeMillis())) {
                return Result.success(AdaptiveProductionAssessment(requireNotNull(saved.scorePercent), scores,
                    raw.optString("feedbackDe"), raw.optString("nextStepDe"), saved.confidence, saved.evaluatorVersion))
            }
        }
        val json = JSONObject(stage.payloadJson)
        val skill = C1SkillDomain.fromId(stage.skillId)
            ?: return Result.failure(IllegalStateException("Unknown stage skill"))
        val prompt = AdaptiveProductionPrompt(
            stage.stageId,
            stage.ordinal,
            skill,
            json.getString("titleDe"),
            json.getString("contextDe"),
            json.getString("instructionDe"),
            json.getString("objectiveDe"),
            lesson.sourceTitle,
            lesson.sourceUrl,
            json.optString("sourceResourceAccessNote").ifBlank { null },
            json.optString("sourceResourceId").ifBlank { null } ?: lesson.resourceId
        )
        val assessed = geminiService.evaluateProductionPrompt(prompt, response, "Original lesson-stage assessment; do not infer pronunciation from text.")
        if (assessed.isFailure) return assessed
        return try {
            val result = assessed.getOrThrow()
            val mission = curriculum.getAuthenticListeningMissions().firstOrNull { it.id == lesson.resourceId }
            val targetPillar = C1Pillar.entries.firstOrNull { it.id == json.optString("targetPillar") }
            val observationId = "lesson-evidence:$stageId"
            recordLearningObservation(
                observationId = observationId, taskType = "AUTHENTIC_LESSON_STAGE",
                itemVersion = "lesson-v1#${AuthenticLessonStore.fingerprint(stage.payloadJson)}",
                pillar = mission?.mappedPillar ?: targetPillar, scorePercent = result.scorePercent,
                dimensionsJson = JSONObject(result.dimensionScores).toString(),
                rawEvidenceJson = JSONObject().put("lessonId", lessonId).put("stageId", stageId)
                    .put("response", response).put("feedbackDe", result.feedbackDe)
                    .put("nextStepDe", result.nextStepDe)
                    .put("sourceTitle", lesson.sourceTitle).put("sourceUrl", lesson.sourceUrl)
                    .put("sourceResourceId", json.optString("sourceResourceId").ifBlank { lesson.resourceId })
                    .put("sourceEvidenceType", json.optString("sourceEvidenceType"))
                    .put("publisherExcerptWasCached", json.optBoolean("sourceExcerptWasCached"))
                    .toString(),
                evaluatorVersion = result.evaluatorVersion, confidence = result.confidence,
                isValid = true, promptId = stageId, skillDomain = skill
            )
            check(owner.completeNext(lessonId, stageId, observationId, System.currentTimeMillis()))
            Result.success(result)
        } catch (cancelled: CancellationException) {
            throw cancelled
        } catch (error: Exception) {
            Result.failure(error)
        }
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
    suspend fun submitWritingDraft(
        prompt: AdaptiveProductionPrompt,
        draft: String
    ): Result<WritingRevisionStep> {
        val assessed = geminiService.evaluateProductionPrompt(prompt, draft, learnerProfileProvider())
        if (assessed.isFailure) return Result.failure(assessed.exceptionOrNull()!!)
        val step = WritingRevisionLoop.forProfile(currentDifficultyProfile())
            .firstRound(draft, assessed.getOrThrow())
        recordWritingRevisionRound(prompt, step)
        return Result.success(step)
    }

    /**
     * Round N: re-assess the revised draft against the previous round. An
     * unchanged resubmission is refused before any evaluator call is spent.
     */
    suspend fun submitWritingRevision(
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
        recordWritingRevisionRound(prompt, step)
        return Result.success(step)
    }

    private suspend fun recordWritingRevisionRound(
        prompt: AdaptiveProductionPrompt,
        step: WritingRevisionStep
    ) {
        val assessment = step.round.assessment
        recordLearningObservation(
            observationId = "writing-revision:${prompt.promptId}:round-${step.round.roundNumber}",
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
    ) {
        ensureInitialized()
        val existing = dao.getWritingSubmissionsForPrompt(promptId)
        val previousRuleTags = existing.flatMap { submission ->
            runCatching {
                val json = JSONObject(submission.feedbackJson)
                val array = json.optJSONArray("transformations") ?: org.json.JSONArray()
                (0 until array.length()).mapNotNull { index ->
                    array.optJSONObject(index)?.optString("ruleTag")?.takeIf { it.isNotBlank() }
                }
            }.getOrDefault(emptyList())
        }
        val previousArchetypes = existing.flatMap { submission ->
            runCatching {
                val json = JSONObject(submission.feedbackJson)
                val array = json.optJSONArray("archetypes") ?: org.json.JSONArray()
                (0 until array.length()).map { array.getString(it) }
            }.getOrDefault(emptyList())
        }
        val currentRuleTags = result.transformations
            .filter {
                it.category == com.example.domain.model.WritingFeedbackCategory.ERROR ||
                    it.category == com.example.domain.model.WritingFeedbackCategory.IMPROVEMENT
            }
            .map { it.ruleTag }
        val currentArchetypes = result.detectedArchetypes.map { it.id }
        val attemptNumber = existing.size + 1
        val recurring = WritingAttemptLoop.summarize(
            attemptNumber = attemptNumber,
            rewrittenText = rewrittenText,
            previousRuleTags = previousRuleTags,
            previousArchetypes = previousArchetypes,
            currentRuleTags = currentRuleTags,
            currentArchetypes = currentArchetypes
        )
        val feedbackJson = JSONObject().apply {
            put("scorePercent", result.c1Score)
            put("estimatedLevel", result.estimatedLevel)
            put("feedback", result.diagnosticFeedback)
            put("dimensionScores", JSONObject(result.dimensionScores))
            put("archetypes", org.json.JSONArray(result.detectedArchetypes.map { it.id }))
            put("recurringRuleTags", org.json.JSONArray(recurring.recurringRuleTags))
            put("recurringArchetypes", org.json.JSONArray(recurring.recurringArchetypes))
            put("attemptNumber", recurring.attemptNumber)
            put("rewriteSaved", recurring.rewriteSaved)
            put("transformations", org.json.JSONArray(result.transformations.map {
                JSONObject().apply {
                    put("ruleTag", it.ruleTag)
                    put("originalPhrase", it.originalPhrase)
                    put("upgradedPhrase", it.upgradedPhrase)
                    put("category", it.category.name)
                }
            }))
        }.toString()
        val now = System.currentTimeMillis()
        dao.upsertWritingSubmission(
            WritingSubmissionEntity(
                submissionId = "writing_${promptId}_$now",
                promptId = promptId,
                writingType = writingType,
                draftText = draftText,
                feedbackJson = feedbackJson,
                rewrittenText = rewrittenText,
                scorePercent = result.c1Score,
                attemptNumber = attemptNumber,
                createdAt = now
            )
        )
    }

    private suspend fun recordControllerDecision(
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

    private var answersSinceCalibration = 0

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
        for (placed in result.placedPillars) {
            dao.upsertPillarMastery(
                PillarMasteryEntity(
                    pillarId = placed.pillar.id,
                    masteryScore = placed.masteryScore,
                    confidenceSigma = placed.confidenceSigma,
                    targetDifficultyTier = placed.targetDifficultyTier,
                    attemptsCount = 0,
                    correctCount = 0,
                    recentStreak = 0,
                    visualSlidesCompleted = 0,
                    lastPracticedAt = System.currentTimeMillis()
                )
            )
        }
        recalibrateIrt()
        val config = dao.getControllerConfigOnce()
        if (config != null) {
            dao.upsertControllerConfig(config.copy(diagnosticCalibrated = result.calibrated))
        }
    }

    /** Whether a measured placement has been completed (drives the first-run gate). */
    suspend fun isPlacementPending(): Boolean =
        dao.getControllerConfigOnce()?.diagnosticCalibrated != true

    private fun C1QuizItem.toAiGeneratedQuizEntity(createdAt: Long) = AiGeneratedQuizEntity(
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

    private fun projectAuthenticArticleLesson(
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

    private fun projectAuthenticLesson(
        lesson: com.example.data.local.AuthenticLessonEntity?,
        stages: List<com.example.data.local.AuthenticLessonStageEntity>,
        weakPillars: Set<C1Pillar>,
        day: Long,
        requestedMinutes: Int,
        learningObservations: List<LearningObservationEntity>,
        orderedSrs: List<PrioritizedSrsCard>
    ): List<DailySessionBeat> {
        if (lesson?.provenance == "AUTHENTIC_ARTICLE") {
            return projectAuthenticArticleLesson(lesson, stages, learningObservations, orderedSrs)
        }
        val mission = lesson?.let { stored ->
            curriculum.getAuthenticListeningMissions().firstOrNull { it.id == stored.resourceId }
        }
        // Never project transient stage ids that have no durable Room owner.
        // The persisted lesson flow will publish the queue once its seven stage
        // records exist; without an eligible source, the ordinary queue stays honest.
        if (lesson == null || mission == null ||
            AuthenticLessonEngine.eligibleMissions(listOf(mission)).isEmpty()
        ) return emptyList()
        val storedConfig = runCatching { JSONObject(lesson.validatedPayloadJson) }.getOrNull()
        val frozenDuration = storedConfig?.optInt("requestedMinutes", requestedMinutes)
            ?.takeIf { it in 5..60 } ?: requestedMinutes
        val templates = AuthenticLessonEngine.assembleFromMission(mission, lesson.epochDay, frozenDuration).beats
        val persistedProduceStageId = stages.firstOrNull {
            it.lessonId == lesson.lessonId && it.ordinal == SessionPhase.PRODUCE.ordinal
        }?.stageId ?: lesson.lessonId + "_stage_4"
        val produceEvidence = learningObservations.firstOrNull {
            it.observationId == "lesson-evidence:" + persistedProduceStageId && it.isValid
        }?.let { observation ->
            runCatching { JSONObject(observation.rawEvidenceJson) }.getOrNull()
        }
        val originalResponse = produceEvidence?.optString("response").orEmpty()
        val originalFeedback = produceEvidence?.optString("feedbackDe").orEmpty()
        val originalNextStep = produceEvidence?.optString("nextStepDe").orEmpty()

        return stages.filter { it.lessonId == lesson.lessonId && it.status != "COMPLETED" }
            .sortedBy { it.ordinal }.mapNotNull { stage ->
                val template = templates.getOrNull(stage.ordinal) ?: return@mapNotNull null
                val payload = runCatching { JSONObject(stage.payloadJson) }.getOrNull() ?: return@mapNotNull null
                val skill = C1SkillDomain.fromId(stage.skillId) ?: return@mapNotNull null
                val isListen = stage.ordinal == SessionPhase.LISTEN.ordinal
                val isRefine = stage.ordinal == SessionPhase.REFINE.ordinal
                val isRetain = stage.ordinal == SessionPhase.RETAIN.ordinal
                if (isRefine && originalResponse.isBlank()) return@mapNotNull null
                val templatePrompt = template.adaptiveProductionPrompts.first()
                val context = when {
                    isRetain -> ""
                    isRefine -> buildString {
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
                    stage.ordinal == SessionPhase.DISCOVER.ordinal ||
                        stage.ordinal == SessionPhase.LISTEN.ordinal -> templatePrompt.contextDe
                    stage.ordinal == SessionPhase.INPUT.ordinal ||
                        stage.ordinal == SessionPhase.LANGUAGE.ordinal ||
                        stage.ordinal == SessionPhase.PRODUCE.ordinal -> templatePrompt.contextDe
                    else -> payload.optString("contextDe").ifBlank { templatePrompt.contextDe }
                }
                val instruction = when {
                    stage.ordinal == SessionPhase.DISCOVER.ordinal ||
                        stage.ordinal == SessionPhase.LISTEN.ordinal ||
                        stage.ordinal == SessionPhase.PRODUCE.ordinal ||
                        isRefine || isRetain -> templatePrompt.instructionDe
                    else -> payload.getString("instructionDe")
                }
                val displayTitle = if (isRetain || isRefine ||
                    stage.ordinal == SessionPhase.DISCOVER.ordinal ||
                    stage.ordinal == SessionPhase.LISTEN.ordinal ||
                    stage.ordinal == SessionPhase.PRODUCE.ordinal
                ) template.title else payload.optString("titleDe", template.title)
                template.copy(
                    title = displayTitle,
                    controllerReason = when {
                        isRetain -> "Geschlossener Abruf ohne vorherige Antworten oder Quellmaterial"
                        else -> "Geordnete, bewertete Lernaufgabe aus einer gemeinsamen authentischen Audioquelle"
                    },
                    authenticListeningMission = if (isListen) mission else null,
                    quizProbes = if (isListen) template.quizProbes else emptyList(),
                    playableDurationSeconds = template.playableDurationSeconds,
                    estimatedMinutes = template.estimatedMinutes,
                    adaptation = template.adaptation?.copy(
                        modifiedConstraintDe = instruction,
                        adaptationBadge = if (lesson.generationState == "READY") "KI · GEPRÜFTE LERNAUFGABE" else "ORIGINALE LERNAUFGABE"
                    ),
                    authenticLessonId = lesson.lessonId, authenticLessonStageId = stage.stageId,
                    authenticLessonStageOrdinal = stage.ordinal,
                    adaptiveProductionPrompts = listOf(AdaptiveProductionPrompt(
                        stage.stageId, stage.ordinal, skill, displayTitle,
                        context, instruction,
                        payload.optString("objectiveDe", templatePrompt.targetObjectiveDe), lesson.sourceTitle, lesson.sourceUrl,
                        sourceResourceAccessNote = "Lernaufgabe: " + payload.optString("provenance") + ". Externe Medienquelle separat prüfen."
                    ))
                )
            }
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
        lastSessionPillars: Set<C1Pillar> = emptySet()
    ): MasterControlState {
        val now = System.currentTimeMillis()
        val todayEpochDay = currentEpochDay()
        // EVPM feedback loop: calibrate the optimizer's own predictions against realized,
        // valid scored observations before selection (bounded multipliers, shrink to 1).
        // V2: recency-weighted (14-day half-life), per-learner expected-score anchor, and a
        // multiplier is only applied when its confidence interval excludes 1.0 or the paired
        // sample is comfortably large.
        val meanMastery = pillars.map { it.masteryScore }.average().takeUnless { it.isNaN() } ?: 60.0
        val evpmCalibrationV2 = EvpmCalibrationV2.calibrate(
            predictions = EvpmCalibrationEngine.parsePredictions(evpmPredictions),
            outcomes = learningObservations.filter { it.isValid && it.scorePercent != null }.map {
                EvpmCalibrationEngine.ScoredOutcome(
                    taskType = it.taskType,
                    scorePercent = it.scorePercent!!,
                    createdAt = it.createdAt
                )
            },
            learnerAnchor = meanMastery.toFloat(),
            nowMs = now
        )
        val evpmCalibration = EvpmCalibrationEngine.Calibration(
            multipliersByBeatType = evpmCalibrationV2.multipliersByBeatType,
            pairedSampleCount = evpmCalibrationV2.pairedSampleCount
        )
        val activeEpochDays = dailyActivity.asSequence()
            .filter { it.activityCount > 0 }
            .map { it.epochDay }
            .toSet()
        val recentStudyDaysActive = (6 downTo 0).map { daysAgo ->
            todayEpochDay - daysAgo in activeEpochDays
        }
        val config = configEntity ?: ControllerConfigEntity(
            1, ControllerStrategyMode.PARETO_80_20.id, 15, 0, 0, 0, currentEpochDay(), true, CONTEXT_TRACK_AUTO
        )
        val isAutoRotateTrack = config.selectedContextTrackId.equals(CONTEXT_TRACK_AUTO, ignoreCase = true) ||
            config.selectedContextTrackId.isBlank()
        val selectedTrack = if (isAutoRotateTrack) {
            AUTO_ROTATION_ORDER[stintOffset.coerceAtLeast(0) % AUTO_ROTATION_ORDER.size]
        } else {
            ContextTrack.fromId(config.selectedContextTrackId)
        }
        val strategyMode = ControllerStrategyMode.entries.find { it.id == config.strategyModeId }
            ?: ControllerStrategyMode.PARETO_80_20

        val prunedIdSet = prunedItems.map { it.contentId }.toSet()
        val unresolvedMistakes = mistakes.filter { !it.isResolved }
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

        val errorMap = errorPatterns.associateBy { it.archetypeId }
        val errorSnapshots = ErrorArchetype.entries.map { arch ->
            val entity = errorMap[arch.id]
            val errs = entity?.errorCount ?: 0
            val rems = entity?.remediationCount ?: 0
            val recencyBoost = if (entity != null && entity.lastTriggeredAt > 0L) {
                val hoursAgo = ((now - entity.lastTriggeredAt).coerceAtLeast(0L) / 3_600_000f)
                if (hoursAgo < 24f) 1.8f else 0f
            } else 0f
            val severity = max(0f, errs * 1.65f - rems * 0.65f + recencyBoost)
            ErrorArchetypeSnapshot(arch, errs, rems, severity)
        }.sortedByDescending { it.severityScore }

        val dominantError = errorSnapshots.firstOrNull { it.errorCount > 0 }?.archetype

        val aiSlidesByPillar = aiSlides.groupBy { it.pillarId }
        val pillarMap = pillars.associateBy { it.pillarId }

        // Step 1: Kalman Temporal Projection + Bayesian Pareto 80/20 Marginal ROI per Pillar
        data class RawPillarCalc(
            val pillar: C1Pillar,
            val mastery: Float,
            val sigma: Float,
            val tier: Int,
            val roiRaw: Float,
            val urgency: Float,
            val attempts: Int,
            val accuracy: Int,
            val slidesDone: Int,
            val unresolvedCount: Int,
            val aiSlidesCount: Int,
            val calibrationSweep: CalibrationSweep
        )

        val rawCalcs = C1Pillar.entries.map { pillar ->
            val entity = pillarMap[pillar.id]
            val rawMastery = entity?.masteryScore ?: 52f
            val rawSigma = entity?.confidenceSigma ?: 22f
            val lastAt = entity?.lastPracticedAt ?: now
            val (mastery, sigma) = PsychometricMathEngine.projectTemporalPrior(rawMastery, rawSigma, lastAt, now)

            val tier = PsychometricMathEngine.selectDifficultyTier(
                mastery = mastery,
                sigma = sigma,
                currentTier = entity?.targetDifficultyTier ?: 2
            )
                .coerceIn(1, 4)
            val attempts = entity?.attemptsCount ?: 0
            val correct = entity?.correctCount ?: 0
            val slidesDone = entity?.visualSlidesCompleted ?: 0
            val unresolvedCount = mistakesByPillar[pillar.id]?.size ?: 0
            val aiSlidesCount = aiSlidesByPillar[pillar.id]?.size ?: 0
            val daysSince = ((now - lastAt).coerceAtLeast(0L) / 86_400_000f).coerceIn(0f, 14f)

            val baseModule = curriculum.getModuleForPillar(pillar)
            val estMinutes = baseModule.estimatedMinutes.coerceAtLeast(3).toFloat()

            // Context-Track Relevance Multiplier (aligns pillar ROI with active AMG/911, BVB, or Esslingen focus)
            val trackAffinity = when (selectedTrack) {
                ContextTrack.ENGINEERING -> when (pillar) {
                    C1Pillar.NOMINALISIERUNG, C1Pillar.NOMEN_VERB, C1Pillar.KONJUNKTIV -> 1.18f
                    else -> 1.0f
                }
                ContextTrack.COACHING -> when (pillar) {
                    C1Pillar.MODALPARTIKELN, C1Pillar.SATZGEFUEGE, C1Pillar.RHETORIK -> 1.18f
                    else -> 1.0f
                }
                ContextTrack.SOCIAL -> when (pillar) {
                    C1Pillar.MODALPARTIKELN, C1Pillar.SATZGEFUEGE -> 1.20f
                    else -> 1.0f
                }
                ContextTrack.UNIVERSITY -> when (pillar) {
                    C1Pillar.NOMINALISIERUNG, C1Pillar.KONJUNKTIV, C1Pillar.SATZGEFUEGE -> 1.18f
                    else -> 1.0f
                }
                ContextTrack.WORKPLACE -> when (pillar) {
                    C1Pillar.NOMINALISIERUNG, C1Pillar.KONJUNKTIV, C1Pillar.RHETORIK -> 1.18f
                    else -> 1.0f
                }
                ContextTrack.GENERAL -> 1.0f
            }

            val headroom = (100f - mastery).coerceAtLeast(4f).pow(1.14f)
            // Upper Confidence Bound (UCB) exploration bonus from Bayesian posterior uncertainty sigma
            val infoMultiplier = 1f + (sigma / 34f)
            val mistakeMultiplier = 1f + (unresolvedCount * 0.34f)
            val roiRaw = ((pillar.examWeight * 100f * headroom * infoMultiplier * mistakeMultiplier * trackAffinity) / (estMinutes * 18f))

            val urgency = headroom * strategyMode.remediationWeight +
                sigma * 0.92f +
                pillar.examWeight * 45f +
                unresolvedCount * 19f +
                daysSince * 2.2f

            val accuracy = if (attempts > 0) ((correct.toFloat() / attempts) * 100f).roundToInt() else mastery.roundToInt()

            // 3-Point Calibration Sweep: Estimate ability at three difficulty points for IRT calibration
            val calibrationPoints = listOf(
                CalibrationPoint(1, PsychometricMathEngine.predictedSuccess(mastery, sigma, 1, false)),
                CalibrationPoint(2, PsychometricMathEngine.predictedSuccess(mastery, sigma, 2, false)),
                CalibrationPoint(3, PsychometricMathEngine.predictedSuccess(mastery, sigma, 3, false))
            )
            val calibrationSweep = CalibrationSweep(
                pillar = pillar,
                points = calibrationPoints,
                estimatedTheta = PsychometricMathEngine.masteryToTheta(mastery),
                thetaUncertainty = sigma / 22f,
                infoAtTheta = PsychometricMathEngine.fisherInformation3Pl(
                    PsychometricMathEngine.masteryToTheta(mastery),
                    PsychometricMathEngine.difficultyToDiscrimination(tier, false),
                    PsychometricMathEngine.difficultyToBeta(tier)
                ),
                needsCalibration = sigma > 18.5f && attempts < 5
            )

            RawPillarCalc(
                pillar, mastery, sigma, tier, roiRaw, urgency,
                attempts, accuracy, slidesDone, unresolvedCount, aiSlidesCount,
                calibrationSweep = calibrationSweep
            )
        }.sortedByDescending {
            if (strategyMode == ControllerStrategyMode.PARETO_80_20) it.roiRaw else it.urgency
        }

        val totalRoiSum = rawCalcs.sumOf { it.roiRaw.toDouble() }.toFloat().coerceAtLeast(1f)
        val vitalPillarIds = rawCalcs.take(2).map { it.pillar.id }.toSet()

        val snapshots = rawCalcs.map { raw ->
            val sharePct = ((raw.roiRaw / totalRoiSum) * 100f).roundToInt().coerceIn(1, 95)
            val isVital = raw.pillar.id in vitalPillarIds
            val status = when {
                isVital && raw.mastery < 82f -> PillarStatusTag.VITAL_80_20
                raw.sigma > 18.5f && raw.attempts < 3 -> PillarStatusTag.CALIBRATING
                raw.mastery < 60f || raw.unresolvedCount >= 2 -> PillarStatusTag.CRITICAL_GAP
                raw.mastery >= 83f && raw.sigma <= 12f -> PillarStatusTag.MASTERED
                else -> PillarStatusTag.DEVELOPING
            }
            PillarDiagnosticSnapshot(
                pillar = raw.pillar,
                mastery = raw.mastery,
                confidenceSigma = raw.sigma,
                targetDifficultyTier = raw.tier,
                roiScore = raw.roiRaw,
                roiSharePercent = sharePct,
                isParetoVital20 = isVital,
                urgencyScore = raw.urgency,
                statusTag = status,
                attemptsCount = raw.attempts,
                accuracyPercent = raw.accuracy,
                visualSlidesCompleted = raw.slidesDone,
                unresolvedMistakesCount = raw.unresolvedCount,
                aiSlidesAddedCount = raw.aiSlidesCount,
                calibrationSweep = raw.calibrationSweep
            )
        }

        val vitalShareRaw = snapshots.take(2).sumOf { it.roiSharePercent }
        val vitalLeveragePercent = max(vitalShareRaw, snapshots.take(3).sumOf { it.roiSharePercent }.coerceAtMost(86))

        val observedSkillScores = skillEvidence
            .filter { it.skill != C1SkillDomain.TRANSFER && it.assessmentCount > 0 }
            .mapNotNull { it.averageScorePercent }
        val observedPillars = snapshots.filter { it.attemptsCount > 0 }
        val hasScoredSkillEvidence = observedSkillScores.isNotEmpty() || observedPillars.isNotEmpty()
        val overallIndex = when {
            observedSkillScores.isNotEmpty() -> observedSkillScores.average().toFloat()
            observedPillars.isNotEmpty() -> {
                val totalObservedWeight = observedPillars.sumOf { it.pillar.examWeight.toDouble() }.toFloat()
                observedPillars.sumOf {
                    (it.mastery * it.pillar.examWeight).toDouble()
                }.toFloat() / totalObservedWeight
            }
            else -> 52f
        }.coerceIn(0f, 100f)

        val cefrLevel = if (!hasScoredSkillEvidence) {
            "Noch nicht eingestuft"
        } else {
            when {
                overallIndex < 42f -> "B2.1 · interne Schätzung"
                overallIndex < 55f -> "B2.2 · interne Schätzung"
                overallIndex < 68f -> "C1.1 · interne Schätzung"
                overallIndex < 82f -> "C1.2 · interne Schätzung"
                else -> "C1+ · interne Schätzung, nicht zertifiziert"
            }
        }

        // Step 2: Custom power-law SRS retrievability & desirable-difficulty ranking
        val mergedVocab = buildActiveVocabList(aiVocab, prunedIdSet, savedWords)
        val srsMap = srsStates.associateBy { it.cardId }
        val pillarSnapMap = snapshots.associateBy { it.pillar }

        val orderedSrs = mergedVocab.map { card ->
            val st = srsMap[card.id]
            val snap = pillarSnapMap[card.pillar]
            val retrievability = PsychometricMathEngine.computeCustomSrsRetrievability(st, now)
            val retrievabilityPct = (retrievability * 100f).roundToInt().coerceIn(5, 100)
            val srsUrgency = PsychometricMathEngine.computeCustomSrsUrgency(st, retrievability)
            val isDue = st == null || st.nextReviewAt <= now || retrievability <= 0.90f

            val pillarRoi = snap?.roiScore ?: 20f
            val aiBoost = if (card.isAiGenerated) 24f else 0f
            val vitalBoost = if (snap?.isParetoVital20 == true) 22f else 0f
            // Frequency backbone: only NEW cards (st == null) get the boost,
            // so due cards keep outranking introduction candidates.
            val freqBoost = if (st == null) {
                vocabularyRanker?.introductionBoost(card.expression) ?: 0f
            } else 0f
            // Module 1 is Critical priority: typed collocation cards enter
            // slightly before other new cards of the same frequency. Total
            // new-card boost stays below any due card's urgency (48f).
            val collocationBoost = if (st == null &&
                card.diagramType == com.example.domain.model.VisualDiagramType.COLLOCATION_NETWORK
            ) 2f else 0f
            // Due reviews outrank introductions STRUCTURALLY, not by numeric
            // coincidence: tier 1 is every scheduled card due now, tier 2 the new
            // introductions (base 38 + frequency <= 8 + collocation 2), tier 3 the
            // scheduled cards not yet due. Pillar ROI, vital and AI boosts reorder
            // only within a tier. A pure numeric cap was not enough: adding pillarRoi
            // to new cards let high-ROI-pillar introductions leapfrog due reviews of
            // a lower-ROI pillar (caught by SavedWordSessionInjectionTest), and an
            // exact-48 tie would have kept a new card ahead by list order.
            val scheduledAndDue = st != null && (st.nextReviewAt <= now || retrievability <= 0.90f)
            val priority = when {
                scheduledAndDue -> 1000f + srsUrgency + pillarRoi * 0.78f + aiBoost + vitalBoost
                st == null -> 38f + freqBoost + collocationBoost
                else -> srsUrgency + pillarRoi * 0.78f + aiBoost + vitalBoost
            }

            val tag = when {
                card.isAiGenerated -> "AI Custom ROI"
                (st?.lapses ?: 0) >= 2 || (st != null && retrievabilityPct < 75) -> "Retention Rescue ($retrievabilityPct% R)"
                snap?.isParetoVital20 == true -> "80/20 Vital ($retrievabilityPct% R)"
                st == null -> "High-Yield C1"
                isDue -> "90%-Cliff Due ($retrievabilityPct% R)"
                else -> "Stabil ($retrievabilityPct% R)"
            }
            val masteryStage = com.example.domain.vocabulary.VocabularyMasteryPolicy.stage(card.id, learningObservations, now)
            PrioritizedSrsCard(
                card = card,
                state = st,
                isDue = isDue,
                retrievabilityPercent = retrievabilityPct,
                roiScore = pillarRoi,
                priorityScore = priority,
                controllerTag = tag,
                masteryStage = masteryStage,
                reviewPriorityTier = com.example.domain.vocabulary.VocabularyMasteryPolicy.reviewTier(
                    st,
                    unresolvedMistakes.any { it.sourceItemId == card.id && it.occurrences >= 2 },
                    st != null && retrievabilityPct < 75 && snap?.isParetoVital20 == true,
                    now,
                    masteryStage
                )
            )
        }.sortedWith(compareBy<PrioritizedSrsCard> { it.reviewPriorityTier }.thenByDescending { it.priorityScore })

        val dueCount = orderedSrs.count { it.isDue }
        // Display split (26 Nov 2026): genuinely due reviews (SRS row exists) vs
        // first-time introductions, so fresh profiles do not surface as overdue.
        val reviewDueCount = orderedSrs.count { it.isDue && it.state != null }
        val newCardsCount = orderedSrs.count { it.isDue && it.state == null }

        // Step 3: Multi-Signal Drift-Diffusion Cognitive Load & Precision Diagnostics
        val trackedRetrievabilities = srsStates.map { PsychometricMathEngine.computeCustomSrsRetrievability(it, now) }
        val (cognitiveLoad, rawPrecisionTelemetry) = PsychometricMathEngine.analyzeSessionTelemetry(
            logs = recentLogs,
            pillarSigmas = snapshots.map { it.confidenceSigma },
            srsRetrievabilities = trackedRetrievabilities
        )

        // Step 4: Enrich Visual Modules with AI-Synthesized Slides & Pruned Filter
        val orderedModules = snapshots.mapIndexed { index, snap ->
            val enrichedModule = buildEnrichedModule(snap.pillar, aiSlidesByPillar[snap.pillar.id].orEmpty(), prunedIdSet, snap.attemptsCount)
            val badge = when {
                snap.isParetoVital20 -> "80/20 VITAL ROI"
                snap.unresolvedMistakesCount > 0 -> "FIX ${snap.unresolvedMistakesCount} MISTAKES"
                snap.aiSlidesAddedCount > 0 -> "AI ADAPTED"
                snap.statusTag == PillarStatusTag.MASTERED -> "MASTERED (LOW ROI)"
                else -> "TIER L${snap.targetDifficultyTier}"
            }
            val reason = buildString {
                append("ROI ${snap.roiScore.roundToInt()} pts · Tier L${snap.targetDifficultyTier}/4 · ")
                if (snap.unresolvedMistakesCount > 0) {
                    append("${snap.unresolvedMistakesCount} active mistake(s) queued.")
                } else if (snap.isParetoVital20) {
                    append("Captures ${snap.roiSharePercent}% of immediate C1 exam upside.")
                } else {
                    append("Mastery ${snap.mastery.roundToInt()}% (±${snap.confidenceSigma.roundToInt()}%).")
                }
                // Surface the EVPM feedback loop to the learner: when calibration has
                // enough evidence that a beat type over- or under-delivers, say so
                // instead of keeping the multiplier invisible. A module is drilled
                // through production beats, so its note uses the strongest deviation
                // among the calibrated beat types.
                val beatMultipliers = evpmCalibration.multipliersByBeatType
                val multiplier = beatMultipliers.entries
                    .maxByOrNull { kotlin.math.abs(it.value - 1f) }?.value
                if (multiplier != null && multiplier >= 1.1f) {
                    append(" · This drill type beats its prediction — rising in your plan.")
                } else if (multiplier != null && multiplier <= 0.9f) {
                    append(" · Underperforming vs. prediction — re-priced, not dropped.")
                }
            }
            PrioritizedModule(
                module = enrichedModule,
                masteryPercent = snap.mastery.roundToInt(),
                targetDifficultyTier = snap.targetDifficultyTier,
                roiScore = snap.roiScore,
                isParetoVital20 = snap.isParetoVital20,
                priorityRank = index + 1,
                badgeLabel = badge,
                controllerReason = reason,
                slidesCompleted = snap.visualSlidesCompleted,
                aiSlidesCount = snap.aiSlidesAddedCount
            )
        }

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

        // Step 5: Dynamic Reordering of 28 Repo Units by Bayesian Pillar ROI, Mistakes & Track
        val progressMap = unitProgress.associateBy { it.unitId }
        val rawRepoUnits = curriculum.getAllRepoUnits().map { repoUnit ->
            val pSnap = pillarSnapMap[repoUnit.mappedPillar]
            val prog = progressMap[repoUnit.id]
            val stepsCount = listOfNotNull(
                prog?.visualDone?.takeIf { it },
                prog?.puzzleDone?.takeIf { it },
                prog?.bookDone?.takeIf { it },
                prog?.situationDone?.takeIf { it }
            ).size
            val hasScoredEvidence = pSnap?.attemptsCount?.let { it > 0 } == true
            val unitMastery = if (hasScoredEvidence) pSnap?.mastery ?: 0f else 0f
            val stageWeight = when (repoUnit.stage) {
                1, 2, 3 -> 1.28f
                4, 5 -> 1.16f
                else -> 0.94f
            }
            val incompleteSteps = 4 - stepsCount
            val mistakeBoost = (pSnap?.unresolvedMistakesCount ?: 0) * 14f
            val vitalBoost = if (pSnap?.isParetoVital20 == true) 20f else 0f
            val sigmaExploreBoost = (pSnap?.confidenceSigma ?: 15f) * 0.45f
            val unitRoi = ((100f - unitMastery).coerceAtLeast(5f) * stageWeight * (0.75f + incompleteSteps * 0.16f)) +
                vitalBoost + mistakeBoost + sigmaExploreBoost
            Triple(repoUnit, prog to stepsCount, unitMastery.roundToInt() to unitRoi)
        }

        val vitalUnitIds = rawRepoUnits
            .sortedByDescending { it.third.second }
            .take(6)
            .map { it.first.id }
            .toSet()

        val allPrioritizedRepoUnits = rawRepoUnits.map { (u, progPair, scorePair) ->
            val (prog, stepsDone) = progPair
            val (masteryPct, roi) = scorePair
            val hasScoredEvidence = pillarSnapMap[u.mappedPillar]?.attemptsCount?.let { it > 0 } == true
            val isVital = u.id in vitalUnitIds && masteryPct < 85
            val tier = pillarSnapMap[u.mappedPillar]?.targetDifficultyTier ?: 2
            val badge = when {
                stepsDone >= 4 -> "ABGESCHLOSSEN"
                hasScoredEvidence && masteryPct >= 85 -> "STÄRKE BELEGT"
                isVital -> "80/20 VITAL"
                stepsDone > 0 -> "$stepsDone/4 AKTIV"
                else -> u.bookBridge?.shortBookBadge ?: "STUFE ${u.stage}"
            }
            PrioritizedRepoUnit(
                unit = u,
                masteryPercent = masteryPct,
                roiScore = roi,
                isParetoVital20 = isVital,
                targetDifficultyTier = tier,
                visualDone = prog?.visualDone == true,
                puzzleDone = prog?.puzzleDone == true,
                bookDone = prog?.bookDone == true,
                situationDone = prog?.situationDone == true,
                completedStepsCount = stepsDone,
                statusBadge = badge,
                hasScoredEvidence = hasScoredEvidence
            )
        }

        val stagesList = curriculum.getStages()
        val stagesRoadmap = stagesList.mapIndexed { stageIdx, stageTitle ->
            val stageUnits = allPrioritizedRepoUnits.filter { it.unit.stage == stageIdx }
            val scoredStageUnits = stageUnits.filter { it.hasScoredEvidence }
            RoadmapStageGroup(
                stageIndex = stageIdx,
                stageTitle = stageTitle,
                averageMasteryPercent = scoredStageUnits.map { it.masteryPercent }.average().takeIf { it.isFinite() }
                    ?.roundToInt() ?: 0,
                hasVital20Unit = stageUnits.any { it.isParetoVital20 },
                units = stageUnits,
                hasScoredEvidence = scoredStageUnits.isNotEmpty()
            )
        }

        val sortedRepoUnits = allPrioritizedRepoUnits.sortedByDescending { it.roiScore }
        val topVitalRepoUnit = sortedRepoUnits.firstOrNull()

        // Step 6: Precision-Ranked Personalized Scenarios (AMG / 911 / BVB / Esslingen)
        val personalizedLib = curriculum.getPersonalizedLibrary()
        val familyMap = personalizedLib.scenarioFamilies.associateBy { it.id }
        val prioritizedPersonalized = personalizedLib.exercises.map { ex ->
            val prog = progressMap[ex.id]
            val blindDone = prog?.visualDone == true
            val speakDone = prog?.situationDone == true
            val transferDone = prog?.puzzleDone == true
            val doneCount = listOf(blindDone, speakDone, transferDone).count { it }
            val exSnap = pillarSnapMap[ex.mappedPillar]

            val skillWeight = when (ex.skill) {
                "NATURAL_LISTENING" -> 35f
                "SPONTANEOUS_SPEAKING" -> if (rawPrecisionTelemetry.translationRiskDetected) 42f else 33f
                "SITUATIONAL_PRAGMATICS" -> 30f
                "COLLOCATIONS_PARTICLES" -> 26f
                "ENGINEERING_COMMUNICATION" -> if (selectedTrack == ContextTrack.ENGINEERING) 40f else 24f
                "FOOTBALL_COACHING" -> if (selectedTrack == ContextTrack.COACHING) 40f else 24f
                else -> 20f
            }
            val trackMatchBoost = if (ex.mappedContextTrack == selectedTrack) 22f else 0f
            val incompleteBoost = (3 - doneCount) * 15f
            val pillarGapBoost = ((100f - (exSnap?.mastery ?: 55f)) * 0.28f)
            val mistakeMatchBoost = if (unresolvedMistakes.any { m ->
                    m.pillarId == ex.mappedPillar.id ||
                        ex.errorClassifications.any { it.startsWith(m.contextSnippet.substringBefore(":"), ignoreCase = true) }
                }
            ) 24f else 0f

            PrioritizedPersonalizedExercise(
                exercise = ex,
                familyTitle = familyMap[ex.scenarioFamilyId]?.title ?: ex.subskill,
                priorityScore = skillWeight + trackMatchBoost + incompleteBoost + pillarGapBoost + mistakeMatchBoost,
                blindListeningDone = blindDone,
                spontaneousSpeakingDone = speakDone,
                transferDone = transferDone
            )
        }.sortedByDescending { it.priorityScore }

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
            overallIndex = overallIndex
        )

        // Separate Functional C1 (Listening, Spontaneous Automaticity, Pragmatics) vs. Goethe Exam C1
        val functionalSkillScores = skillEvidence
            .filter {
                it.skill in setOf(C1SkillDomain.LISTENING, C1SkillDomain.SPEAKING, C1SkillDomain.PRAGMATICS) &&
                    it.assessmentCount > 0
            }
            .mapNotNull { it.averageScorePercent }
            .map { it.toFloat() }
        val functionalPillarScores = listOf(C1Pillar.MODALPARTIKELN, C1Pillar.SATZGEFUEGE, C1Pillar.NOMEN_VERB)
            .mapNotNull { pillar ->
                pillarSnapMap[pillar]?.takeIf { it.attemptsCount > 0 }?.mastery
            }
        val functionalEvidenceScores = functionalSkillScores.ifEmpty { functionalPillarScores }
        val hasFunctionalReadinessEvidence = functionalEvidenceScores.isNotEmpty()
        val functionalReadiness = (functionalEvidenceScores.takeIf { it.isNotEmpty() }?.average() ?: 0.0)
            .roundToInt().coerceIn(0, 100)

        val examSkillScores = skillEvidence
            .filter {
                it.skill in setOf(C1SkillDomain.GRAMMAR, C1SkillDomain.VOCABULARY, C1SkillDomain.READING, C1SkillDomain.WRITING) &&
                    it.assessmentCount > 0
            }
            .mapNotNull { it.averageScorePercent }
            .map { it.toFloat() }
        val examPillarScores = listOf(C1Pillar.NOMINALISIERUNG, C1Pillar.KONJUNKTIV, C1Pillar.RHETORIK)
            .mapNotNull { pillar ->
                pillarSnapMap[pillar]?.takeIf { it.attemptsCount > 0 }?.mastery
            }
        val examEvidenceScores = examSkillScores.ifEmpty { examPillarScores }
        val hasExamReadinessEvidence = examEvidenceScores.isNotEmpty()
        val readiness = (examEvidenceScores.takeIf { it.isNotEmpty() }?.average() ?: 0.0)
            .roundToInt().coerceIn(0, 100)

        // Step 7: State-of-the-Art EVPM Stint Sequence Optimizer & Content Adapter
        val activeQuizSync = buildActiveQuizListSync(aiQuiz, prunedIdSet)
        val mediaMissions = curriculum.getMediaImmersionMissions()
        val completedMediaIds = unitProgress
            .filter { it.unitId.startsWith("media_") }
            .map { it.unitId.removePrefix("media_") }
            .toSet()

        // Durable discussion progression (completion run; MASTER-SPEC §19):
        // skip topics the learner already completed (stored discussion turns,
        // Room v25) so the generator rotates past them. A failed read keeps
        // the previous behaviour (empty completed set) instead of failing
        // the whole daily-plan build.
        val completedDiscussionTopicIds = runCatching {
            dao.getDiscussionTurnsOnce().completedDiscussionTopicIds()
        }.getOrDefault(emptySet())

        val stintPlan = StintSequenceOptimizer.buildOptimalStint(
            dailyGoalMinutes = config.dailyGoalMinutes,
            calibrated = config.diagnosticCalibrated,
            coachAdjustments = CoachFeedbackPolicy.adjustments(coachFeedbackRequests, now),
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
            skillGapBonuses = SkillGapPlanner.bonuses(skillEvidence, now),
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
        if (predictionsToRecord.isNotEmpty()) {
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
        val decisionFeed = buildList {
            add(
                ControllerDecisionEvent(
                    titleDe = if (commanderOverride.commanderEnabled) "Commander-Steuerung aktiv" else "Sektor-1 Sieger (EV/min)",
                    detailDe = stintPlan.decisionHeadlineDe,
                    metricBadge = "${topBeat?.evPerMinute?.roundToInt() ?: 18} EV/m",
                    isOverride = commanderOverride.commanderEnabled
                )
            )
            add(
                ControllerDecisionEvent(
                    titleDe = "Antwortzeit-Evidenz",
                    detailDe = finalPrecisionTelemetry.medianResponseSeconds?.let { median ->
                        if (finalPrecisionTelemetry.translationRiskDetected) {
                            "Median ${median}s; lange Antwortzeiten erkannt. Übersetzung ist nur eine mögliche Erklärung."
                        } else {
                            "Median ${median}s aus bewerteten Quizantworten."
                        }
                    } ?: "Noch keine bewerteten Quizantworten für eine Antwortzeit-Auswertung.",
                    metricBadge = finalPrecisionTelemetry.automaticityIndexPercent?.let { "$it% RT-Index" } ?: "Keine Daten"
                )
            )
            add(
                ControllerDecisionEvent(
                    titleDe = "Lokaler SRS-Gedächtnisanker",
                    detailDe = finalPrecisionTelemetry.meanRetrievabilityPercent?.let {
                        "$dueCount Satzrahmen unter 90%-Abruf-Schwelle (Ø $it% R)."
                    } ?: "Noch keine SRS-Karten bewertet.",
                    metricBadge = "$dueCount fällig"
                )
            )
            add(
                ControllerDecisionEvent(
                    titleDe = "Fehlerspeicher & 80/20 Filter",
                    detailDe = if (unresolvedMistakes.isNotEmpty()) {
                        "${unresolvedMistakes.size} aktive Fehler priorisiert · ${prunedItems.size} leichte Items gefiltert."
                    } else {
                        "0 akute Fehler · ${prunedItems.size} leichte Items entfernt (${minutesSaved}m gespart)."
                    },
                    metricBadge = if (unresolvedMistakes.isNotEmpty()) "${unresolvedMistakes.size} Repair" else "${minutesSaved}m+"
                )
            )
            add(
                ControllerDecisionEvent(
                    titleDe = "Lebenswelt-Rotation",
                    detailDe = if (isAutoRotateTrack) {
                        "Auto-Rotation aktiv: aktuell ${selectedTrack.shortLabel} — rotiert automatisch pro Session zwischen Alltag, AMG/911, Esslingen & BVB."
                    } else {
                        "Manuell fixiert auf ${selectedTrack.shortLabel} (jederzeit auf Auto zurückstellbar)."
                    },
                    metricBadge = if (isAutoRotateTrack) "AUTO" else "PIN"
                )
            )
        }

        val briefing = buildString {
            append("Functional C1: $functionalReadiness% | Goethe Exam C1: $readiness% ($cefrLevel). ")
            append("Posterior precision: ${finalPrecisionTelemetry.diagnosticPrecisionPercent}% | ")
            append("Response-time index: ${finalPrecisionTelemetry.automaticityIndexPercent?.let { "$it% (median ${finalPrecisionTelemetry.medianResponseSeconds}s)" } ?: "not available"}. ")
            if (finalPrecisionTelemetry.translationRiskDetected) {
                append("Long response time observed (>12.5s; translation is only a possibility) -> Prioritize rapid German sentence-frame practice. ")
            }
            val trackModeTag = if (isAutoRotateTrack) "Auto-Rotation" else "Manual Lock"
            append("Track [$trackModeTag]: ${selectedTrack.titleDe} (Mercedes-AMG Powertrain / Porsche 911 / BVB 09 & SV 1845 Esslingen). ")
            if (unresolvedMistakes.isNotEmpty()) {
                append("Active Mistakes (${unresolvedMistakes.size}): ")
                append(unresolvedMistakes.take(3).joinToString("; ") { "'${it.wrongChoice}' -> '${it.correctForm}'" })
                append(". ")
            }
            append("Skill evidence: ")
            append(skillEvidence.joinToString("; ") { item ->
                "${item.skill.id}=${item.averageScorePercent?.let { "$it% (${item.assessmentCount})" } ?: "no scored evidence"}"
            })
            remediationPlan?.let { plan ->
                append(". Remediation objective [${plan.skill.id}]: ${plan.objectiveDe}; ")
                append("constraint=${plan.taskConstraintDe}; success=${plan.successCriteriaDe}; ")
                append("retry=${plan.retryRuleDe}; delayed transfer=${plan.delayedTransferTaskDe}. ")
            }
            append("Pruned Low-ROI Items: ${prunedItems.size} (${minutesSaved}m saved).")
        }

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
            availableSessionBeats = stintPlan.availableBeats,
            orderedModules = orderedModules,
            orderedSrsCards = orderedSrs,
            dueSrsCount = dueCount,
            reviewDueSrsCount = reviewDueCount,
            newSrsCount = newCardsCount,
            dailyGoalMinutes = config.dailyGoalMinutes,
            minutesToday = config.minutesToday,
            streakDays = config.streakDays,
            totalXp = config.totalXp,
            aiDiagnosticBriefing = briefing,
            commanderConfig = commanderOverride,
            decisionFeed = decisionFeed,
            skillEvidence = skillEvidence,
            learnerEvidenceReport = learnerEvidenceReport,
            contentLibrarySummary = run {
                val dao = contentAssetDao ?: return@run null
                val assets = try { kotlinx.coroutines.withTimeoutOrNull(2_000) { dao.reusable() } } catch (_: Exception) { null } ?: return@run null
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
        val combined = dynamicItems + curriculum.getAllQuizItems()
        val filtered = combined.filterNot { it.id in prunedIds }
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

    suspend fun persistAdaptiveTaskDrills(
        task: AdaptiveLearningTaskEntity,
        items: List<C1QuizItem>
    ): List<C1QuizItem> {
        ensureInitialized()
        require(items.size == 3) { "Adaptive task requires exactly three distinct new probes." }
        val taggedItems = items.mapIndexed { index, item ->
            require(item.qualityGateChecksJson != null && item.qualityGateEvaluatorVersion?.isNotBlank() == true) {
                "Adaptive drill has not passed the content gate."
            }
            val qualityChecks = JSONObject(item.qualityGateChecksJson)
            val requiredChecks = setOf(
                "structure",
                "required_fields",
                "exactly_four_options",
                "non_empty_options",
                "distinct_options",
                "correct_index_range",
                "difficulty_range",
                "length_limits",
                "grammar_correct",
                "idiomatic_german",
                "naturalness",
                "register_appropriate",
                "c1_relevant",
                "plausible_distractors",
                "explanation_quality",
                "answer_index_consistency",
                "difficulty_suitability",
                "c1_relevance_heuristic",
                "duplicate_detection",
                "basic_naturalness",
                "educational_value",
                "answer_validity_deterministic"
            )
            require(
                qualityChecks.length() == requiredChecks.size &&
                    qualityChecks.keys().asSequence().toSet() == requiredChecks &&
                    requiredChecks.all { qualityChecks.optBoolean(it, false) }
            ) {
                "Adaptive drill has a failed or incomplete content-gate report."
            }
            val contentKey = "adaptive-quiz:${task.taskId}:${task.stage}:${task.cycleNumber}:$index"
            item.copy(
                remediationTaskId = task.taskId,
                remediationStage = task.stage,
                remediationCycle = task.cycleNumber,
                assessedSkillId = task.skillId,
                sourceResourceTitle = task.sourceResourceTitle,
                sourceResourceUrl = task.sourceResourceUrl,
                sourceResourceAccessNote = task.sourceResourceAccessNote,
                generatedContentKey = contentKey
            )
        }
        val now = System.currentTimeMillis()
        taggedItems.forEachIndexed { index, item ->
            val contentKey = requireNotNull(item.generatedContentKey)
            val versionNumber = (dao.getLatestGeneratedContentVersionNumber(contentKey) ?: 0) + 1
            val quiz = item.toAiGeneratedQuizEntity(now)
            val gateResult = ContentGateResultEntity(
                resultId = "$contentKey:v$versionNumber",
                contentKey = contentKey,
                versionNumber = versionNumber,
                qualityStatus = "PASS",
                checksJson = requireNotNull(item.qualityGateChecksJson),
                evaluatorVersion = requireNotNull(item.qualityGateEvaluatorVersion),
                createdAt = now + index
            )
            dao.saveGeneratedQuizVersion(
                contentKey = contentKey,
                quiz = quiz,
                version = GeneratedContentVersionEntity(
                    versionId = "${contentKey}:v$versionNumber",
                    contentKey = contentKey,
                    versionNumber = versionNumber,
                    contentType = "ADAPTIVE_QUIZ",
                    payloadJson = quiz.toVersionPayload(),
                    modelVersion = geminiService.modelVersion,
                    promptVersion = if (task.skillId == C1SkillDomain.READING.id) {
                        "adaptive-reading-v2"
                    } else {
                        "adaptive-drill-v2"
                    },
                    sourceResourceTitle = task.sourceResourceTitle,
                    sourceResourceUrl = task.sourceResourceUrl,
                    qualityStatus = "APPROVED",
                    qualityDetails = item.qualityGateChecksJson,
                    isActive = true,
                    createdAt = now + index
                ),
                gateResult = gateResult
            )
            // Register in duplicate detector for future deduplication
            ContentGate.registerApprovedQuiz(item)
        }
        return taggedItems
    }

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
    ) {
        ensureInitialized()
        require(prompts.size == 3 && prompts.map { it.promptId }.distinct().size == 3) {
            "Adaptive production task requires exactly three distinct prompts."
        }
        val latest = dao.getAdaptiveLearningTask(task.taskId)
            ?: error("Adaptive task no longer exists.")
        require(
            latest.status == ADAPTIVE_TASK_PENDING &&
                latest.stage == task.stage &&
                latest.cycleNumber == task.cycleNumber
        ) { "Adaptive task changed while production prompts were being generated." }
        require(latest.dueAt <= System.currentTimeMillis()) {
            "Adaptive task is not due yet."
        }
        val priorTransferStage = when (task.stage) {
            ADAPTIVE_STAGE_TRANSFER -> ADAPTIVE_STAGE_REMEDIATE
            ADAPTIVE_STAGE_WEEKLY_TRANSFER -> ADAPTIVE_STAGE_TRANSFER
            else -> null
        }
        if (priorTransferStage != null) {
            val priorRemediationPrompts = dao.getAdaptiveTaskPrompts(
                task.taskId,
                priorTransferStage,
                task.cycleNumber - 1
            )
            require(priorRemediationPrompts.size == 3) {
                "Delayed transfer requires the completed remediation prompts."
            }
            val finalPrompt = prompts.singleOrNull { it.promptIndex == 2 }
                ?: error("Delayed transfer requires a final prompt.")
            val finalContext = normalizePromptText(finalPrompt.contextDe)
            val finalInstruction = normalizePromptText(finalPrompt.instructionDe)
            require(priorRemediationPrompts.none {
                normalizePromptText(it.contextDe) == finalContext ||
                    normalizePromptText(it.instructionDe) == finalInstruction
            }) {
                "The delayed-transfer prompt must use a new context and instruction."
            }
        }
        val savedPrompts = prompts.map { prompt ->
                require(prompt.skill.id == task.skillId && prompt.promptIndex in 0..2)
                AdaptiveTaskPromptEntity(
                    taskId = task.taskId,
                    stage = task.stage,
                    cycleNumber = task.cycleNumber,
                    promptIndex = prompt.promptIndex,
                    promptId = prompt.promptId,
                    skillId = prompt.skill.id,
                    titleDe = prompt.titleDe,
                    contextDe = prompt.contextDe,
                    instructionDe = prompt.instructionDe,
                    targetObjectiveDe = prompt.targetObjectiveDe,
                    sourceResourceTitle = prompt.sourceResourceTitle,
                    sourceResourceUrl = prompt.sourceResourceUrl,
                    sourceResourceAccessNote = prompt.sourceResourceAccessNote,
                    createdAt = System.currentTimeMillis()
                )
            }
        dao.upsertAdaptiveTaskPrompts(savedPrompts)
        savedPrompts.forEachIndexed { index, savedPrompt ->
            val contentKey =
                "adaptive-production:${task.taskId}:${task.stage}:${task.cycleNumber}:${savedPrompt.promptIndex}"
            val versionNumber = (dao.getLatestGeneratedContentVersionNumber(contentKey) ?: 0) + 1
            dao.saveGeneratedProductionPromptVersion(
                contentKey = contentKey,
                prompt = savedPrompt,
                version = GeneratedContentVersionEntity(
                    versionId = "$contentKey:v$versionNumber",
                    contentKey = contentKey,
                    versionNumber = versionNumber,
                    contentType = "ADAPTIVE_PRODUCTION_PROMPT",
                    payloadJson = savedPrompt.toVersionPayload(),
                    modelVersion = geminiService.modelVersion,
                    promptVersion = "adaptive-production-v2",
                    sourceResourceTitle = savedPrompt.sourceResourceTitle,
                    sourceResourceUrl = savedPrompt.sourceResourceUrl,
                    qualityStatus = "APPROVED",
                    qualityDetails = """{"structuralValidation":true,"independentReview":true}""",
                    isActive = true,
                    createdAt = savedPrompt.createdAt + index
                )
            )
        }
        dao.upsertAdaptiveLearningTask(latest.copy(updatedAt = System.currentTimeMillis()))
    }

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

    private suspend fun retryOfflineProductionAssessmentLocked(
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
    ) {
        adaptiveProductionAssessmentMutex.withLock {
            ensureInitialized()
            require(response.isNotBlank())
            require(prompt.skill.id == task.skillId)
            require(assessment.scorePercent in 0..100 && assessment.confidence in 0f..1f)
            val latest = dao.getAdaptiveLearningTask(task.taskId)
                ?: error("Adaptive task no longer exists.")
            require(
                latest.status == ADAPTIVE_TASK_PENDING &&
                    latest.stage == task.stage &&
                    latest.cycleNumber == task.cycleNumber
            ) { "This adaptive task cycle is no longer active." }
            require(latest.dueAt <= System.currentTimeMillis()) { "Adaptive task is not due yet." }
            val savedPrompts = dao.getAdaptiveTaskPrompts(task.taskId, task.stage, task.cycleNumber)
            val savedPrompt = savedPrompts.singleOrNull {
                it.promptId == prompt.promptId && it.promptIndex == prompt.promptIndex
            } ?: error("The production prompt does not belong to the active task cycle.")
            require(
                savedPrompt.skillId == prompt.skill.id &&
                    savedPrompt.titleDe == prompt.titleDe &&
                    savedPrompt.contextDe == prompt.contextDe &&
                    savedPrompt.instructionDe == prompt.instructionDe &&
                    savedPrompt.targetObjectiveDe == prompt.targetObjectiveDe &&
                    savedPrompt.sourceResourceTitle == prompt.sourceResourceTitle &&
                    savedPrompt.sourceResourceUrl == prompt.sourceResourceUrl
            ) { "The submitted production prompt differs from the persisted task." }
            if (dao.getAdaptiveTaskEvidence(task.taskId, task.stage, task.cycleNumber)
                    .any { it.itemId == prompt.promptId }
            ) return@withLock

            val taskType = if (prompt.skill == C1SkillDomain.SPEAKING) "SPONTANEOUS_SPEAKING" else "WRITING"
            val now = System.currentTimeMillis()
            recordLearningObservation(
                observationId = "adaptive_${prompt.promptId}_$now",
                taskType = taskType,
                itemVersion = "${prompt.skill.id.lowercase()}-production-rubric-v1",
                pillar = C1Pillar.entries.firstOrNull { it.id == latest.targetPillarId },
                scorePercent = assessment.scorePercent,
                dimensionsJson = JSONObject(assessment.dimensionScores).toString(),
                rawEvidenceJson = JSONObject(
                    mapOf(
                        "response" to response,
                        "taskTitle" to prompt.titleDe,
                        "taskInstruction" to prompt.instructionDe,
                        "feedbackDe" to assessment.feedbackDe,
                        "nextStepDe" to assessment.nextStepDe,
                        "sourceTitle" to prompt.sourceResourceTitle,
                        "sourceUrl" to prompt.sourceResourceUrl
                    )
                ).toString(),
                evaluatorVersion = assessment.evaluatorVersion,
                confidence = assessment.confidence,
                isValid = true,
                promptId = prompt.promptId,
                skillDomain = prompt.skill
            )
            recordStructuredAssessment(
                assessmentId = "adaptive-production-${prompt.promptId}-$now",
                assessmentType = taskType,
                pillar = C1Pillar.entries.firstOrNull { it.id == latest.targetPillarId },
                scorePercent = assessment.scorePercent,
                durationMs = null,
                structuredPayload = JSONObject(
                    mapOf(
                        "rubricVersion" to C1AssessmentRubric.VERSION,
                        "dimensionScores" to assessment.dimensionScores,
                        "feedbackDe" to assessment.feedbackDe,
                        "nextStepDe" to assessment.nextStepDe
                    )
                ).toString(),
                modelVersion = assessment.evaluatorVersion,
                provenance = "AI rubric assessment of the learner-submitted adaptive production response.",
                rubricVersion = C1AssessmentRubric.VERSION
            )
            if (task.stage == ADAPTIVE_STAGE_TRANSFER || task.stage == ADAPTIVE_STAGE_WEEKLY_TRANSFER) {
                val weeklyTransfer = task.stage == ADAPTIVE_STAGE_WEEKLY_TRANSFER
                recordLearningObservation(
                    observationId = "transfer_${prompt.promptId}_$now",
                    taskType = if (weeklyTransfer) "WEEKLY_TRANSFER" else "DELAYED_TRANSFER",
                    itemVersion = "${prompt.skill.id.lowercase()}-${if (weeklyTransfer) "weekly" else "delayed"}-transfer-rubric-v1",
                    pillar = null,
                    scorePercent = assessment.scorePercent,
                    dimensionsJson = JSONObject(assessment.dimensionScores).toString(),
                    rawEvidenceJson = JSONObject(
                        mapOf(
                            "sourceSkill" to prompt.skill.id,
                            "response" to response,
                            "taskTitle" to prompt.titleDe,
                            "taskInstruction" to prompt.instructionDe,
                            "feedbackDe" to assessment.feedbackDe,
                            "sourceTitle" to prompt.sourceResourceTitle,
                            "sourceUrl" to prompt.sourceResourceUrl
                        )
                    ).toString(),
                    evaluatorVersion = assessment.evaluatorVersion,
                    confidence = assessment.confidence,
                    isValid = true,
                    promptId = prompt.promptId,
                    skillDomain = C1SkillDomain.TRANSFER
                )
            }
            recordAdaptiveTaskResponse(
                taskId = task.taskId,
                stage = task.stage,
                cycle = task.cycleNumber,
                itemId = prompt.promptId,
                scorePercent = assessment.scorePercent,
                isLastInBurst = prompt.promptIndex == 2,
                now = now
            )
        }
    }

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
    ): Boolean {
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
            pillar = item.pillar.takeIf { isNewTemplate },
            masteryUpdate = updatedPillar.takeIf { isNewTemplate }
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

    private suspend fun recordAssistedQuizAnswer(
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

    private suspend fun updateMistakeLedgerForQuiz(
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
    }

    private suspend fun recordQuizTransferEvidence(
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

    private suspend fun recordAdaptiveTaskResponse(
        taskId: String,
        stage: String,
        cycle: Int,
        itemId: String,
        scorePercent: Int,
        isLastInBurst: Boolean,
        now: Long
    ) {
        require(scorePercent in 0..100)
        val task = dao.getAdaptiveLearningTask(taskId) ?: return
        if (task.status != ADAPTIVE_TASK_PENDING || task.stage != stage || task.cycleNumber != cycle) return

        dao.upsertAdaptiveTaskEvidence(
            AdaptiveTaskEvidenceEntity(
                taskId = taskId,
                stage = stage,
                cycleNumber = cycle,
                itemId = itemId,
                isCorrect = scorePercent >= task.minimumScorePercent,
                scorePercent = scorePercent,
                observedAt = now
            )
        )
        if (!isLastInBurst) return

        val evidence = dao.getAdaptiveTaskEvidence(taskId, stage, cycle)
        if (evidence.size < 3) return
        val scoredResults = evidence.map { it.scorePercent ?: if (it.isCorrect) 100 else 0 }
        val correctCount = evidence.count { it.isCorrect }
        val score = scoredResults.average().roundToInt()
        val nextIntervention = AdaptiveInterventionType.entries
            .firstOrNull { it.name == task.interventionType }
            ?.next()
            ?: AdaptiveInterventionType.CONTRASTIVE_REPAIR
        val failedAttempts = task.attemptedCount + 1
        val switchIntervention = stage == ADAPTIVE_STAGE_TRANSFER ||
            stage == ADAPTIVE_STAGE_WEEKLY_TRANSFER ||
            failedAttempts >= task.maxAttempts.coerceAtLeast(1)
        val nextTask = when {
            stage == ADAPTIVE_STAGE_REMEDIATE && score >= task.minimumScorePercent -> task.copy(
                stage = ADAPTIVE_STAGE_TRANSFER,
                interventionType = AdaptiveInterventionType.DELAYED_TRANSFER.name,
                cycleNumber = cycle + 1,
                attemptedCount = 0,
                correctCount = 0,
                dueAt = now + task.transferDelayHours * 60L * 60L * 1000L,
                updatedAt = now
            )
            stage == ADAPTIVE_STAGE_TRANSFER && score >= task.minimumScorePercent -> task.copy(
                // Spaced retrieval across days and weeks (doc 1 §9 P1): a passed
                // 24h transfer earns a second, week-delayed transfer probe before
                // the task completes, so retention is measured at both horizons.
                stage = ADAPTIVE_STAGE_WEEKLY_TRANSFER,
                cycleNumber = cycle + 1,
                attemptedCount = 0,
                correctCount = 0,
                dueAt = now + WEEKLY_TRANSFER_DELAY_HOURS * 60L * 60L * 1000L,
                updatedAt = now
            )
            stage == ADAPTIVE_STAGE_WEEKLY_TRANSFER && score >= task.minimumScorePercent -> task.copy(
                attemptedCount = evidence.size,
                correctCount = correctCount,
                status = ADAPTIVE_TASK_COMPLETED,
                updatedAt = now
            )
            else -> task.copy(
                stage = ADAPTIVE_STAGE_REMEDIATE,
                interventionType = if (switchIntervention) nextIntervention.name else task.interventionType,
                cycleNumber = cycle + 1,
                attemptedCount = if (switchIntervention) 0 else failedAttempts,
                correctCount = 0,
                dueAt = now,
                updatedAt = now
            )
        }
        dao.upsertAdaptiveLearningTask(nextTask)
        recordControllerDecision(
            decisionType = "ADAPTIVE_OUTCOME",
            selectedAction = "${nextTask.stage}:${nextTask.interventionType}:${nextTask.status}",
            rationale = "Stage $stage scored $score% against ${task.minimumScorePercent}% after ${evidence.size} evidence items.",
            observationIds = dao.getRecentLearningObservations(200)
                .filter { it.isValid && it.rawEvidenceJson.contains(task.taskId) }
                .map { it.observationId },
            createdAt = now
        )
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
    suspend fun orchestrateWithGemini(currentState: MasterControlState): Result<AiMutationReport> {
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
            recordSessionDurationCalibration(elapsedMinutes, plannedDurationMinutes, now)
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

    suspend fun recordVisualSlideProgress(pillar: C1Pillar, slideIndex: Int, checkpointCorrect: Boolean?) {
        ensureInitialized()
        val now = System.currentTimeMillis()
        val existing = dao.getAllPillarMasteryOnce().find { it.pillarId == pillar.id } ?: return
        checkpointCorrect?.let { correct ->
            recordLearningObservation(
                observationId = "visual_checkpoint_${pillar.id}_${slideIndex}_$now",
                taskType = "VISUAL_CHECKPOINT",
                itemVersion = "${pillar.id}_slide_$slideIndex",
                pillar = pillar,
                scorePercent = if (correct) 100 else 0,
                dimensionsJson = JSONObject(mapOf("checkpointCorrect" to correct)).toString(),
                rawEvidenceJson = JSONObject(
                    mapOf("slideIndex" to slideIndex, "activityCompletionIsMastery" to false)
                ).toString(),
                evaluatorVersion = "visual-checkpoint-v1",
                confidence = 0.55f,
                isValid = true,
                skillDomain = C1SkillDomain.GRAMMAR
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

    private suspend fun persistLearningObservation(
        observation: LearningObservationEntity,
        pillar: C1Pillar?,
        masteryUpdate: PillarMasteryEntity? = null
    ) {
        val assisted = if (observation.isValid && observation.scorePercent != null) {
            JSONObject(observation.dimensionsJson).optBoolean("assisted", false)
        } else {
            runCatching {
                JSONObject(observation.dimensionsJson).optBoolean("assisted", false)
            }.getOrDefault(false)
        }
        val eventType = LearningEvidenceRules.classify(
            observation.taskType,
            observation.isValid,
            observation.scorePercent,
            assisted
        )
        // MASTER-SPEC §24 (29 Nov 2026): SRS self-ratings never establish
        // production/naturalness/retention. The 0/45/75/95 score is the learner's own
        // rating, not measured evidence — the observation is recorded as evidence for
        // scheduling, but it must not move pillar mastery. VocabularyMasteryPolicy
        // already excludes the same evaluator version from the item-level ladder.
        val isSrsSelfRating =
            observation.evaluatorVersion == LearningEvidenceRules.SRS_SELF_RATING_EVALUATOR_VERSION
        if (!LearningEvidenceRules.contributesToMastery(eventType) || pillar == null || isSrsSelfRating) {
            dao.persistEvidenceEvent(
                observation,
                MasteryEventEntity(
                    eventId = "evidence:${observation.observationId}",
                    eventType = eventType.id,
                    observationId = observation.observationId,
                    skillId = observation.skillId,
                    pillarId = observation.pillarId,
                    scorePercent = observation.scorePercent,
                    assisted = assisted,
                    masteryBefore = null,
                    masteryAfter = null,
                    sigmaBefore = null,
                    sigmaAfter = null,
                    occurredAt = observation.createdAt
                )
            )
            return
        }

        require(observation.isValid && observation.scorePercent != null && observation.scorePercent in 0..100)
        require(observation.confidence in 0f..1f)
        val now = System.currentTimeMillis()
        val existing = dao.getAllPillarMasteryOnce().firstOrNull { it.pillarId == pillar.id } ?: return
        val update = masteryUpdate ?: run {
            val score = requireNotNull(observation.scorePercent)
            val (mastery, sigma) = PsychometricMathEngine.updateFromScoredEvidence(
                priorMastery = existing.masteryScore,
                priorSigma = existing.confidenceSigma,
                scorePercent = score,
                evidenceReliability = observation.confidence.coerceAtLeast(0.1f)
            )
            val targetTier = PsychometricMathEngine.selectDifficultyTier(
                mastery, sigma, existing.targetDifficultyTier
            )
            val sessionStreak = if (score >= 70) existing.recentStreak + 1 else 0
            val correctEvidence = score >= 70
            existing.copy(
                masteryScore = mastery,
                confidenceSigma = sigma,
                // Same challenge gate as the quiz path: a scored evidence session promotes the
                // tier only after CHALLENGE_CHECK_STREAK consecutive strong sessions, at most
                // one tier, and never demotes on strong evidence.
                targetDifficultyTier = PsychometricMathEngine.gateTierMovement(
                    currentTier = existing.targetDifficultyTier,
                    targetTier = targetTier,
                    recentStreak = sessionStreak,
                    correctEvidence = correctEvidence
                ),
                attemptsCount = existing.attemptsCount + 1,
                correctCount = existing.correctCount + if (correctEvidence) 1 else 0,
                recentStreak = sessionStreak,
                lastPracticedAt = now
            )
        }
        require(update.pillarId == pillar.id && update.attemptsCount == existing.attemptsCount + 1) {
            "Scored evidence must update the matching pillar exactly once."
        }
        dao.persistMasteryUpdate(
            observation,
            MasteryEventEntity(
                eventId = "evidence:${observation.observationId}",
                eventType = eventType.id,
                observationId = observation.observationId,
                skillId = observation.skillId,
                pillarId = observation.pillarId,
                scorePercent = observation.scorePercent,
                assisted = false,
                masteryBefore = existing.masteryScore,
                masteryAfter = update.masteryScore,
                sigmaBefore = existing.confidenceSigma,
                sigmaAfter = update.confidenceSigma,
                occurredAt = now
            ),
            update
        )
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
        val cardId = "pron_${line.hashCode().toUInt()}"
        val rating = if (accuracyPercent < 60) 2 else 3
        val now = System.currentTimeMillis()
        val prev = dao.getSrsState(cardId)
        val schedule = PsychometricMathEngine.computeCustomSrsNextState(prev, rating, now)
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

    suspend fun recordSrsReview(card: C1VocabCard, quality: Int) {
        ensureInitialized()
        val now = System.currentTimeMillis()
        val rating = quality.coerceIn(1, 4)
        val prev = dao.getSrsState(card.id)
        val delayedRecall = LearningEvidenceRules.isDelayedRecall(prev?.lastReviewedAt, now)
        val schedule = PsychometricMathEngine.computeCustomSrsNextState(prev, rating, now)

        // Saved personal vocabulary shares the SRS schedule but must not wear the
        // placeholder pillar's taxonomy (acceptance fix): pillar-carrying writes use
        // neutral attribution, vocabulary skill evidence stays real.
        val savedWordCard = SavedWordSessionInjection.isSavedWordCardId(card.id)
        val attributionPillar = if (savedWordCard) null else card.pillar
        val attributionPillarId =
            if (savedWordCard) SavedWordSessionInjection.PERSONAL_VOCABULARY_PILLAR_ID else card.pillar.id

        dao.upsertSrsState(
            SrsCardStateEntity(
                cardId = card.id,
                stabilityDays = schedule.stabilityDays,
                difficulty = schedule.difficulty,
                repetitions = (prev?.repetitions ?: 0) + 1,
                lapses = schedule.lapses,
                nextReviewAt = now + (schedule.optimalIntervalDays * 86_400_000f).toLong(),
                lastQuality = rating,
                lastReviewedAt = now
            )
        )

        // Cross-modality coupling: if a C1 collocation lapses (q == 1), log it for active structural repair!
        val vocabMistakeKey = "vocab_${card.id}"
        if (rating == 1) {            val existingMistake = dao.getMistakeByKey(vocabMistakeKey)
            dao.upsertMistake(
                MistakeLedgerEntity(
                    mistakeKey = vocabMistakeKey,
                    sourceItemId = card.id,
                    pillarId = attributionPillarId,
                    archetypeId = ErrorArchetype.REGISTER_COLLOCATION.id,
                    contextSnippet = "SRS lapse (${card.grammarTag})",
                    wrongChoice = card.meaningEn,
                    correctForm = card.expression,
                    explanationDe = card.trapWarning,
                    occurrences = (existingMistake?.occurrences ?: 0) + 1,
                    remediationPasses = 0,
                    isResolved = false,
                    lastSeenAt = now
                )
            )
        } else if (rating >= 3) {
            // Same rule as quiz mistakes: a recurring lapse (2+ occurrences) needs two good recalls.
            dao.getMistakeByKey(vocabMistakeKey)?.takeIf { !it.isResolved }?.let { m ->
                val passes = m.remediationPasses + 1
                val required = if (m.occurrences >= 2) 2 else 1
                dao.upsertMistake(m.copy(remediationPasses = passes, isResolved = passes >= required, lastSeenAt = now))
            }
        }

        // Instinct 2026-11-23: self-rated recall never retires an expression.
        // Production/naturalness/retention need independent, context-specific evidence.

        val score = when (rating) { 1 -> 0; 2 -> 45; 3 -> 75; else -> 95 }
        val nonBinaryEvidence = LearningEvidenceRules.buildRawEvidence(
            responseTimeMs = null,
            automaticityIndex = if (rating == 4) 0.9f else if (rating == 3) 0.7f else 0.4f,
            confidenceRating = when (rating) { 1 -> 0.3f; 2 -> 0.5f; 3 -> 0.7f; else -> 0.9f }
        )
        recordLearningObservation(
            observationId = "srs_${card.id}_$now",
            sessionId = null,
            taskType = if (delayedRecall) "DELAYED_RECALL" else "SRS_RECALL",
            itemVersion = card.id,
            pillar = attributionPillar,
            scorePercent = score,
            dimensionsJson = JSONObject(
                buildMap {
                    put("recallQuality", rating)
                    put("delayedRecall", delayedRecall)
                    put("assisted", false)
                    if (savedWordCard) put("personalVocabulary", true)
                }
            ).toString(),
            rawEvidenceJson = nonBinaryEvidence,
            evaluatorVersion = LearningEvidenceRules.SRS_SELF_RATING_EVALUATOR_VERSION,
            confidence = 0.65f,
            isValid = true,
            skillDomain = if (delayedRecall) C1SkillDomain.RETENTION else C1SkillDomain.VOCABULARY
        )

        dao.getControllerConfigOnce()?.let { config ->
            dao.upsertControllerConfig(updateDailyActivity(config, rating * 4, 1, config.diagnosticCalibrated))
        }
    }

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
            .forEachIndexed { idx, t ->
            val key = "writing_${t.originalPhrase.hashCode()}_$idx"
            dao.upsertMistake(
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
                )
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
            dao.upsertMistake(
                MistakeLedgerEntity(
                    mistakeKey = "sit_${scenarioTitle.hashCode()}",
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
                )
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
            dao.upsertMistake(
                MistakeLedgerEntity(
                    mistakeKey = "pf_${exercise.id}_${eval.primaryErrorCategory.id}",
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
                )
            )
        }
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
        lastSessionPillars: Set<C1Pillar> = emptySet()
    ): PostSessionAdaptationSummary {
        ensureInitialized()
        require(sessionStartedAtMs > 0L) { "Session start time must be valid." }
        require(plannedDurationMinutes in 5..60) { "Session duration must be between 5 and 60 minutes." }
        val now = System.currentTimeMillis()
        val stintLogs = dao.getSessionLogsSince(sessionStartedAtMs)
        val sessionAcc = stintLogs.takeIf { it.isNotEmpty() }?.let {
            ((it.count { log -> log.isCorrect }.toFloat() / it.size) * 100f).roundToInt()
        }

        val sortedRt = stintLogs.map { it.responseTimeMs }.filter { it > 0L }.sorted()
        val medianSec = sortedRt.takeIf { it.isNotEmpty() }?.let {
            val middle = if (it.size % 2 == 1) {
                it[it.size / 2].toFloat()
            } else {
                (it[it.size / 2 - 1] + it[it.size / 2]) / 2f
            }
            ((middle / 100f).roundToInt() / 10f).coerceIn(0.1f, 120.0f)
        }
        val scoredObservations = dao.getScoredLearningObservationsSince(sessionStartedAtMs)
            .filter { it.isValid && it.scorePercent != null }
        val sessionAverageScore = scoredObservations
            .mapNotNull { it.scorePercent }
            .takeIf { it.isNotEmpty() }
            ?.average()
            ?.roundToInt()
        val comparablePairs = mutableListOf<Pair<Int, Int>>()
        scoredObservations
            .groupBy { it.taskType to it.itemVersion }
            .forEach { (key, sessionItems) ->
                val previous = dao.getPreviousComparableLearningObservation(
                    taskType = key.first,
                    itemVersion = key.second,
                    beforeTime = sessionStartedAtMs
                )?.scorePercent ?: return@forEach
                val current = sessionItems.mapNotNull { it.scorePercent }.average().roundToInt()
                comparablePairs += previous to current
            }
        val previousComparableScore = comparablePairs
            .takeIf { it.isNotEmpty() }
            ?.map { it.first }
            ?.average()
            ?.roundToInt()
        val comparableChange = comparablePairs
            .takeIf { it.isNotEmpty() }
            ?.let { pairs ->
                pairs.map { it.second }.average().roundToInt() -
                    pairs.map { it.first }.average().roundToInt()
            }
        val retentionObservations = scoredObservations.filter { it.taskType == "SRS_RECALL" }
        val retentionAccuracy = retentionObservations
            .takeIf { it.isNotEmpty() }
            ?.let { group -> group.mapNotNull { it.scorePercent }.average().roundToInt() }
        val transferObservations = scoredObservations.filter {
            it.taskType == "SITUATION_SPEAKING" || it.taskType == "SPONTANEOUS_SPEAKING"
        }
        val transferAverage = transferObservations
            .takeIf { it.isNotEmpty() }
            ?.let { group -> group.mapNotNull { it.scorePercent }.average().roundToInt() }
        val elapsedMinutes = ((now - sessionStartedAtMs).coerceAtLeast(0L) / 60_000f)
            .roundToInt()
        val pillarEntities = dao.getAllPillarMasteryOnce().associateBy { it.pillarId }
        val adjustmentNotes = buildAdjustmentNotes(sessionAcc, stintLogs, comparableChange, retentionObservations, transferObservations)

        val (prevMode, nextMode, unresolvedCount) = evaluateAndApplyStrategyMode(pillarEntities)

        val prunedDelta = runParetoPruneSweep()

        val nextControlState = buildMasterControlState(
            pillars = dao.getAllPillarMasteryOnce(),
            errorPatterns = dao.getErrorPatternsOnce(),
            srsStates = dao.getAllSrsStatesOnce(),
            recentLogs = dao.getRecentLogsOnce(),
            configEntity = dao.getControllerConfigOnce(),
            mistakes = dao.getMistakeLedgerOnce(),
            prunedItems = dao.getPrunedContentOnce(),
            aiSlides = dao.getAiSlidesOnce(),
            aiVocab = dao.getAiVocabOnce(),
            aiQuiz = dao.getAiQuizOnce(),
            unitProgress = dao.getRepoUnitProgressOnce(),
            savedWords = savedVocabularyDao?.getAllOnce().orEmpty(),
            stintOffset = nextStintOffset,
            evpmPredictions = dao.getControllerDecisionRecords().filter { it.decisionType == EvpmCalibrationEngine.DECISION_TYPE }
        )

        val focusSnap = nextControlState.pillarSnapshots.firstOrNull()
        val strongestSnap = nextControlState.pillarSnapshots.maxByOrNull { it.mastery }
        val focusPillar = focusSnap?.pillar?.shortLabel ?: "Nominalisierung"
        val weakestLabel = focusSnap?.let { "${it.pillar.shortLabel} (${it.mastery.roundToInt()}% · L${it.targetDifficultyTier})" } ?: focusPillar
        val strongestLabel = strongestSnap?.let { "${it.pillar.shortLabel} (${it.mastery.roundToInt()}%)" } ?: "Konjunktiv II"

        val automaticityVerdictDe = medianSec?.let { median ->
            "Median der gemessenen Quiz-Antwortzeit: ${median}s (${stintLogs.size} Antworten)."
        } ?: "Keine bewerteten Quizantworten in dieser Sitzung; keine Antwortzeitaussage."

        val decisionHeadlineDe = buildString {
            append("${nextMode.title} · Fokus auf $focusPillar")
            if (unresolvedCount > 0) {
                append(" ($unresolvedCount Repair)")
            }
        }

        val rationaleDe = buildAdaptationRationaleDe(completedSectorsCount, sessionAcc, medianSec, scoredObservations, prevMode, nextMode, focusPillar, unresolvedCount, nextControlState)
recordControllerDecision(
            decisionType = "NEXT_STINT",
            selectedAction = buildString {
                append(nextMode.id)
                nextControlState.dailySessionQueue.firstOrNull()?.let { append(":${it.id}") }
                nextControlState.remediationPlan?.let { append(":${it.skill.id}") }
            },
            rationale = rationaleDe,
            observationIds = scoredObservations.map { it.observationId },
            createdAt = now
        )

        // --- AI Coach Debrief (owner spec 24 Nov, §7.15-7.20) ---
        val debrief = buildSessionCoachDebrief(scoredObservations, retentionObservations, sessionStartedAtMs, focusPillar, plannedDurationMinutes, nextControlState)

        return PostSessionAdaptationSummary(
            coachDebrief = debrief,
            coachAdjustmentSummaryDe = CoachFeedbackPolicy
                .adjustments(coachFeedbackRequests, System.currentTimeMillis())
                .summaryDe(plannedDurationMinutes),
            completedSectorsCount = completedSectorsCount,
            sessionAccuracyPercent = sessionAcc,
            medianLatencySeconds = medianSec,
            strategyModeAfter = nextMode,
            strategyChanged = nextMode != prevMode,
            adjustedPillarsSummary = adjustmentNotes.ifEmpty { listOf("$focusPillar (Optimal-Tier gehalten)") },
            prunedLowRoiCount = prunedDelta,
            primaryAdaptationReasonDe = rationaleDe,
            nextStintPreviewTitles = nextControlState.dailySessionQueue.take(4).map { "${it.beatType.shortSectorLabel}: ${it.title}" },
            aiOptimizationTriggered = false,
            plannedDurationMinutes = plannedDurationMinutes,
            elapsedDurationMinutes = elapsedMinutes,
            scoredAssessmentCount = scoredObservations.size,
            averageScorePercent = sessionAverageScore,
            previousComparableScorePercent = previousComparableScore,
            comparableScoreChangePoints = comparableChange,
            retentionReviewCount = retentionObservations.size,
            retentionAccuracyPercent = retentionAccuracy,
            transferAssessmentCount = transferObservations.size,
            transferAverageScorePercent = transferAverage,
            c1TrajectoryPercent = nextControlState.overallC1Index.roundToInt(),
            functionalC1AfterPercent = nextControlState.functionalC1ReadinessPercent,
            examReadinessAfterPercent = nextControlState.examReadinessPercent,
            cefrLevelAfter = nextControlState.cefrLevel,
            weakestPillarLabel = weakestLabel,
            strongestPillarLabel = strongestLabel,
            unresolvedMistakesCount = unresolvedCount,
            automaticityVerdictDe = automaticityVerdictDe,
            controllerDecisionHeadlineDe = decisionHeadlineDe
        )
    }


    // §7.9 duration calibration (record-only): persist the observed elapsed
    // time against the planned estimate so a later pass can calibrate the
    // planner. No estimate is changed here; the record lives in the
    // controller-decision ledger next to the other conclude-time decisions.
    private suspend fun recordSessionDurationCalibration(elapsedMinutes: Int, plannedDurationMinutes: Int, now: Long) {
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

    private fun buildAdjustmentNotes(
        sessionAcc: Int?,
        stintLogs: List<DiagnosticSessionLogEntity>,
        comparableChange: Int?,
        retentionObservations: List<LearningObservationEntity>,
        transferObservations: List<LearningObservationEntity>
    ): List<String> = buildList {
        if (sessionAcc != null) {
            add("Sitzungsgenauigkeit $sessionAcc% aus ${stintLogs.size} bewerteten Quizantworten.")
        }
        if (comparableChange != null) {
            add(
                "Vergleichbare Leistung ${if (comparableChange >= 0) "+" else ""}$comparableChange Punkte; " +
                    "dies ist ein Leistungs-, kein dauerhafter Masterynachweis."
            )
        }
        if (retentionObservations.isNotEmpty()) {
            add("Langzeitabruf: ${retentionObservations.size} bewertete Wiederholungen.")
        }
        if (transferObservations.isNotEmpty()) {
            add("Transfer: ${transferObservations.size} bewertete Produktionsaufgaben.")
        }
        if (isEmpty()) {
            add("Keine bewerteten Ergebnisse in dieser Sitzung; keine Kompetenzsteigerung abgeleitet.")
        }
    }

    private data class StrategyModeOutcome(
        val prevMode: ControllerStrategyMode,
        val nextMode: ControllerStrategyMode,
        val unresolvedCount: Int
    )

    // Rolling window over the last 30 answers (not one session) plus hysteresis in the policy,
    // so the plan does not flip on a single bad day. Decision logic lives in
    // StrategyModeEvaluator (extracted seam); this call loads data and persists the outcome.
    private suspend fun evaluateAndApplyStrategyMode(
        pillarEntities: Map<String, PillarMasteryEntity>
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
                    minutesGain = 2,
                    calibrated = true
                )
            )
        }
        return StrategyModeOutcome(prevMode, nextMode, unresolvedCount)
    }

    private fun buildAdaptationRationaleDe(
        completedSectorsCount: Int,
        sessionAcc: Int?,
        medianSec: Float?,
        scoredObservations: List<LearningObservationEntity>,
        prevMode: ControllerStrategyMode,
        nextMode: ControllerStrategyMode,
        focusPillar: String,
        unresolvedCount: Int,
        nextControlState: MasterControlState
    ): String = buildString {
        append("$completedSectorsCount Trainingsschritte abgeschlossen. ")
        if (sessionAcc != null && medianSec != null) {
            append("$sessionAcc% Quizgenauigkeit bei ${medianSec}s medianer Antwortzeit. ")
        } else {
            append("Keine bewerteten Quizantworten in dieser Sitzung. ")
        }
        if (scoredObservations.isEmpty()) {
            append("Es liegen keine gültigen Bewertungen vor; der Controller schreibt daher keinen Lernzuwachs gut. ")
        } else {
            append("${scoredObservations.size} gültige bewertete Ergebnisse fließen in die nächste Planung ein. ")
        }
        if (nextMode != prevMode) {
            append("Strategiewechsel: ${prevMode.title} → ${nextMode.title}. ")
        }
        if (medianSec != null && medianSec > 12.5f) {
            append("Lange Antwortzeit beobachtet → nächste Übungsphase mit kurzen, direkten Abrufaufgaben priorisiert. ")
        } else if (sessionAcc != null && sessionAcc >= 84) {
            append("Hohe Antwortgenauigkeit in bewerteten Aufgaben → Fokus auf $focusPillar beibehalten. ")
        }
        if (unresolvedCount > 0) {
            append("$unresolvedCount offene Fehler werden als nächstes in Sektor 1 repariert. ")
        } else {
            append("Nächster Zyklus priorisiert $focusPillar + frischen Fach-/Alltags-Podcast. ")
        }
        if (nextControlState.isAutoRotateTrack) {
            append("Kontext rotiert automatisch weiter zu: ${nextControlState.selectedContextTrack.shortLabel}.")
        }
    }

    // AI Coach Debrief: built only from this session's real scored observations. Skills with
    // no evidence are absent — the coach never invents an assessment.
    private suspend fun buildSessionCoachDebrief(
        scoredObservations: List<LearningObservationEntity>,
        retentionObservations: List<LearningObservationEntity>,
        sessionStartedAtMs: Long,
        focusPillar: String,
        plannedDurationMinutes: Int,
        nextControlState: MasterControlState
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
                    noteDe = obs.taskType.replace('_', ' ').lowercase()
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
            nextSessionTitles = nextControlState.dailySessionQueue.take(3).map { it.title }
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
        ensureInitialized()
    }

    private fun buildActiveVocabList(
        aiVocab: List<AiGeneratedVocabEntity>,
        prunedIds: Set<String>,
        savedWords: List<SavedWordSenseEntity> = emptyList()
    ): List<C1VocabCard> {
        val dynamic = aiVocab.mapNotNull { entity ->
            val pillar = C1Pillar.entries.find { it.id == entity.pillarId } ?: return@mapNotNull null
            val diagram = runCatching { VisualDiagramType.valueOf(entity.diagramTypeName) }
                .getOrElse { geminiService.diagramForPillar(pillar) }
            C1VocabCard(
                id = entity.id,
                pillar = pillar,
                expression = entity.expression,
                grammarTag = entity.grammarTag,
                register = entity.register,
                meaningEn = entity.meaningEn,
                exampleDe = entity.exampleDe,
                trapWarning = entity.trapWarning,
                visualHint = entity.visualHint,
                diagramType = diagram,
                isAiGenerated = true
            )
        }
        // Saved personal vocabulary joins the same queue (item 23): its cards share
        // the saved-word SRS state and can never collide with curriculum or AI ids.
        val savedCards = SavedWordSessionInjection.practiceCards(savedWords)
        val active = (dynamic + savedCards + curriculum.getAllVocabCards()).filterNot { it.id in prunedIds }
        return active.ifEmpty { curriculum.getAllVocabCards() }
    }

    private fun buildEnrichedModule(
        pillar: C1Pillar,
        aiSlides: List<AiGeneratedSlideEntity>,
        prunedIds: Set<String>,
        snapshotVisits: Int = 0
    ): VisualLessonModule {
        // WS08: rotate through every module mapped to this pillar (nominalisierung, relativsatz,
        // passiv, adjektiv, …) instead of always resolving the first, so each grammar topic
        // actually reaches the session queue across days. The rotated module owns the slides:
        // rotating only the shell kept serving the first module's content.
        val pillarModules = curriculum.getModulesForPillar(pillar)
        val base = if (pillarModules.size > 1) pillarModules[snapshotVisits % pillarModules.size]
        else curriculum.getModuleForPillar(pillar)
        val keptBaseSlides = base.slides.filterNot { it.id in prunedIds }.ifEmpty { base.slides }
        val convertedAi = aiSlides.mapIndexed { idx, entity ->
            val diagram = runCatching { VisualDiagramType.valueOf(entity.diagramTypeName) }
                .getOrElse { base.keyVisualDiagram }
            VisualSlide(
                id = entity.id,
                pillar = pillar,
                slideIndex = keptBaseSlides.size + idx + 1,
                totalSlides = keptBaseSlides.size + aiSlides.size,
                headline = entity.headline,
                subheadline = entity.subheadline,
                diagramType = diagram,
                formulaBefore = entity.formulaBefore,
                formulaAfter = entity.formulaAfter,
                highlightRule = entity.highlightRule,
                keyInsight = entity.keyInsight,
                microExampleDe = entity.microExampleDe,
                microExampleGloss = entity.microExampleGloss,
                commonTrap = entity.commonTrap,
                checkpoint = null,
                isAiSynthesized = true
            )
        }
        val allSlides = (keptBaseSlides + convertedAi).mapIndexed { i, sl ->
            sl.copy(slideIndex = i + 1, totalSlides = keptBaseSlides.size + convertedAi.size)
        }
        return base.copy(slides = allSlides)
    }

    private fun synthesizeDirective(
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
        overallIndex: Float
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
            return ControllerDirective(
                actionType = DirectiveActionType.LAUNCH_REPO_UNIT,
                headline = topRepoUnit.unit.title,
                rationale = "[$bookBadge · ${selectedTrack.shortLabel}] $ctxGoal",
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

    private suspend fun updateDailyActivity(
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
        return config.copy(
            minutesToday = newMinutes,
            streakDays = newStreak,
            totalXp = config.totalXp + xpGain,
            lastActiveEpochDay = today,
            diagnosticCalibrated = calibrated
        )
    }

    private fun currentEpochDay(): Long = epochDayProvider()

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
        internal var epochDayProvider: () -> Long = {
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
