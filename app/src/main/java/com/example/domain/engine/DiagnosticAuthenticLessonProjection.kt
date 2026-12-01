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
import com.example.domain.model.SituationAiFeedback
import com.example.domain.model.SpontaneousCoachingEvaluation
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
import java.util.UUID

internal fun DiagnosticController.projectAuthenticLesson(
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

internal suspend fun DiagnosticController.prepareAuthenticLessonImpl(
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

internal suspend fun DiagnosticController.assessAuthenticLessonStageLocked(lessonId: String, stageId: String, response: String): Result<AdaptiveProductionAssessment> {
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
