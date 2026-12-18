package com.example.domain.engine

import com.example.data.local.LearningObservationEntity
import com.example.domain.model.AdaptiveProductionAssessment
import com.example.domain.model.AdaptiveProductionPrompt
import com.example.domain.model.C1Pillar
import com.example.domain.model.C1SkillDomain
import org.json.JSONObject
import kotlinx.coroutines.CancellationException
import kotlin.math.roundToInt

fun DiagnosticController.projectAuthenticLesson(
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
                    template.authenticPracticeOnly -> templatePrompt.contextDe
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
                    template.authenticPracticeOnly -> templatePrompt.instructionDe
                    stage.ordinal == SessionPhase.DISCOVER.ordinal ||
                        stage.ordinal == SessionPhase.LISTEN.ordinal ||
                        stage.ordinal == SessionPhase.PRODUCE.ordinal ||
                        isRefine || isRetain -> templatePrompt.instructionDe
                    else -> payload.getString("instructionDe")
                }
                val displayTitle = if (template.authenticPracticeOnly || isRetain || isRefine ||
                    stage.ordinal == SessionPhase.DISCOVER.ordinal ||
                    stage.ordinal == SessionPhase.LISTEN.ordinal ||
                    stage.ordinal == SessionPhase.PRODUCE.ordinal
                ) template.title else payload.optString("titleDe", template.title)
                template.copy(
                    title = displayTitle,
                    controllerReason = when {
                        template.authenticPracticeOnly -> template.controllerReason
                        isRetain -> "Geschlossener Abruf ohne vorherige Antworten oder Quellmaterial"
                        else -> "Geordnete, bewertete Lernaufgabe aus einer gemeinsamen authentischen Audioquelle"
                    },
                    authenticListeningMission = if (isListen) mission else null,
                    quizProbes = if (isListen) template.quizProbes else emptyList(),
                    playableDurationSeconds = template.playableDurationSeconds,
                    estimatedMinutes = template.estimatedMinutes,
                    adaptation = template.adaptation?.copy(
                        modifiedConstraintDe = instruction,
                        adaptationBadge = when {
                            template.authenticPracticeOnly -> template.adaptation.adaptationBadge
                            lesson.generationState == "READY" -> "KI · GEPRÜFTE LERNAUFGABE"
                            else -> "ORIGINALE LERNAUFGABE"
                        }
                    ),
                    authenticLessonId = lesson.lessonId, authenticLessonStageId = stage.stageId,
                    authenticLessonStageOrdinal = stage.ordinal,
                    adaptiveProductionPrompts = listOf(AdaptiveProductionPrompt(
                        stage.stageId, stage.ordinal, if (template.authenticPracticeOnly) templatePrompt.skill else skill, displayTitle,
                        context, instruction,
                        if (template.authenticPracticeOnly) templatePrompt.targetObjectiveDe
                            else payload.optString("objectiveDe", templatePrompt.targetObjectiveDe),
                        if (isRetain && template.authenticPracticeOnly) null else lesson.sourceTitle,
                        if (isRetain && template.authenticPracticeOnly) null else lesson.sourceUrl,
                        sourceResourceAccessNote = when {
                            isRetain -> null
                            template.authenticPracticeOnly -> "Hörarbeit ohne Wertung. Die Folge bleibt beim Anbieter."
                            else -> "Lernaufgabe: " + payload.optString("provenance") + ". Externe Medienquelle separat prüfen."
                        }
                    ))
                )
            }
    }

suspend fun DiagnosticController.prepareAuthenticLessonImpl(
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
        existing?.let { recoverAuthenticSpeakingReceipt(it.lessonId) }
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

internal suspend fun DiagnosticController.recoverAuthenticSpeakingReceiptLocked(
    lessonId: String, expectedStageId: String?
): AdaptiveProductionAssessment? {
    val owner = lessonDao ?: return null
    val next = owner.stages(lessonId).firstOrNull { it.status != "COMPLETED" } ?: return null
    if (next.skillId != C1SkillDomain.SPEAKING.id || (expectedStageId != null && next.stageId != expectedStageId)) return null
    val saved = owner.evidence("lesson-evidence:${next.stageId}") ?: return null
    val score = saved.scorePercent ?: return null
    if (!saved.isValid || score !in 0..100 || saved.promptId != next.stageId || saved.skillId != next.skillId ||
        saved.taskType != "AUTHENTIC_LESSON_STAGE") return null
    val raw = runCatching { JSONObject(saved.rawEvidenceJson) }.getOrNull() ?: return null
    if (raw.optString("lessonId") != lessonId || raw.optString("stageId") != next.stageId ||
        raw.optString("responseModality") != "CONFIRMED_MIC_TRANSCRIPT" || (raw.opt("response") as? String).isNullOrBlank()) return null
    val dims = runCatching { JSONObject(saved.dimensionsJson) }.getOrNull() ?: return null
    val result = AdaptiveProductionAssessment(score, dims.keys().asSequence()
        .filter { dims.opt(it) is Number }.associateWith { dims.getInt(it) },
        raw.optString("feedbackDe"), raw.optString("nextStepDe"), saved.confidence, saved.evaluatorVersion)
    return result.takeIf { owner.completeNext(lessonId, next.stageId, saved.observationId, System.currentTimeMillis()) }
}

suspend fun DiagnosticController.assessAuthenticLessonStageLocked(lessonId: String, stageId: String, response: String,
    speech: AcceptedAuthenticSpeech?): Result<AdaptiveProductionAssessment> {
        val owner = lessonDao ?: return Result.failure(IllegalStateException("Lesson storage is unavailable"))
        val lesson = owner.get(lessonId) ?: return Result.failure(IllegalArgumentException("Unknown lesson"))
        val submittedStage = owner.stages(lessonId).firstOrNull { it.stageId == stageId }
            ?: return Result.failure(IllegalArgumentException("Unknown lesson stage"))
        if (submittedStage.skillId == C1SkillDomain.SPEAKING.id) {
            recoverAuthenticSpeakingReceiptLocked(lessonId, stageId)?.let { return Result.success(it) }
            if (speech?.stageId != stageId || speech.text != response.trim() || speech.text.isBlank()) {
                return Result.failure(IllegalStateException("Für diese Sprechaufgabe brauchst du eine bestätigte Aufnahme."))
            }
            // A receipt that fails the ownership/modality check is not new speaking evidence.
            if (owner.evidence("lesson-evidence:$stageId") != null) {
                return Result.failure(IllegalStateException("Die frühere Antwort lässt sich nicht als Sprechwertung übernehmen."))
            }
        }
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
        val mission = curriculum.getAuthenticListeningMissions().firstOrNull { it.id == lesson.resourceId }
        if (lesson.provenance != "AUTHENTIC_ARTICLE" && mission != null &&
            AuthenticLessonEngine.isListenOnlyPractice(mission, stage.ordinal)
        ) {
            return Result.failure(IllegalStateException("Dieser Hörschritt wird nicht bewertet."))
        }
        val publisherText = if (lesson.provenance == "AUTHENTIC_ARTICLE") {
            runCatching { JSONObject(lesson.validatedPayloadJson) }.getOrNull()?.let { config ->
                config.optString("sourceExcerptDe").takeIf {
                    it.trim().length >= 180 && config.optString("sourceEvidenceType") == "PUBLISHER_BODY_EXCERPT"
                }
            }
        } else null
        val publisherTranscriptContext = if (skill == C1SkillDomain.READING &&
            stage.ordinal == SessionPhase.INPUT.ordinal && mission != null && AuthenticLessonEngine.hasPublisherTranscript(mission)
        ) {
            val duration = runCatching { JSONObject(lesson.validatedPayloadJson).optInt("requestedMinutes", 35) }
                .getOrDefault(35).coerceIn(5, 60)
            AuthenticLessonEngine.assembleFromMission(mission, lesson.epochDay, duration).beats
                .getOrNull(stage.ordinal)?.adaptiveProductionPrompts?.firstOrNull()?.contextDe
        } else null
        if (skill == C1SkillDomain.READING) {
            val anchoredArticle = publisherText != null &&
                json.optString("sourceEvidenceType") == "PUBLISHER_BODY_EXCERPT" &&
                json.optString("sourceResourceId") == lesson.resourceId
            val anchoredTranscript = publisherTranscriptContext != null &&
                json.optString("contextDe") == publisherTranscriptContext
            if (!anchoredArticle && !anchoredTranscript) {
                return Result.failure(IllegalStateException("Ohne verfügbaren Originaltext gibt es keine Lesebewertung."))
            }
        }
        // Validate local provenance here; do not add publisher excerpts to the evaluator payload.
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
            val targetPillar = C1Pillar.entries.firstOrNull { it.id == json.optString("targetPillar") }
            val observationId = "lesson-evidence:$stageId"
            recordLearningObservation(
                observationId = observationId, taskType = "AUTHENTIC_LESSON_STAGE",
                itemVersion = "lesson-v1#${AuthenticLessonStore.fingerprint(stage.payloadJson)}",
                pillar = mission?.mappedPillar ?: targetPillar, scorePercent = result.scorePercent,
                dimensionsJson = JSONObject(result.dimensionScores).toString(),
                rawEvidenceJson = JSONObject().put("lessonId", lessonId).put("stageId", stageId)
                    .put("response", response).put("feedbackDe", result.feedbackDe)
                    .put("responseModality", if (skill == C1SkillDomain.SPEAKING) "CONFIRMED_MIC_TRANSCRIPT" else "TEXT")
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
