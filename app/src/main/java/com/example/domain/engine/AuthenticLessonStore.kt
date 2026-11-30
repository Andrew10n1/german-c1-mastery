package com.example.domain.engine

import com.example.data.local.AuthenticLessonDao
import com.example.data.local.AuthenticLessonEntity
import com.example.data.local.AuthenticLessonStageEntity
import com.example.domain.model.AuthenticListeningMission
import com.example.domain.model.C1Pillar
import com.example.domain.model.C1SkillDomain
import com.example.data.resource.GermanLearningResource
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.NonCancellable
import kotlinx.coroutines.withContext
import org.json.JSONObject
import java.security.MessageDigest

/** Generation implementations must return reviewed, source-grounded original tasks, never copied source text. */
fun interface AuthenticLessonGenerator {
    suspend fun generate(mission: AuthenticListeningMission, learnerBrief: String): Result<Map<String, String>>
}

/** Durable lesson/job ownership. Network generation is explicit, never a side effect of reading a queue. */
class AuthenticLessonStore(private val dao: AuthenticLessonDao) {

    /**
     * Persist an article-anchored daily journey using the existing durable
     * lesson/stage tables. The publisher body remains in the native-reader
     * cache; only source metadata and app-authored task payloads are stored.
     */
    suspend fun ensureArticleDay(
        article: GermanLearningResource,
        weakPillars: Set<C1Pillar>,
        epochDay: Long,
        learnerBrief: String,
        now: Long,
        publisherArticleBody: String,
        sourceWasCached: Boolean = false,
        requestedMinutes: Int = 35
    ): AuthenticLessonEntity? {
        require(requestedMinutes in 5..60)
        require(publisherArticleBody.trim().length >= 300) {
            "An authentic article lesson requires a successfully extracted publisher body."
        }
        val publisherExcerpt = publisherEvidenceExcerpt(publisherArticleBody)
        val existing = dao.forDay(epochDay)
        if (existing != null) return existing
        val plan = AuthenticArticleLessonEngine.assemble(
            article = article,
            mission = null,
            weakPillars = weakPillars,
            epochDay = epochDay,
            busyDay = false
        )
        val lessonId = lessonKey(epochDay, article.id)
        val objective = "Einen authentischen Beitrag von ${article.sourceName} verstehen, sprachlich erschließen und eigenständig verwenden."
        val plannedMinutes = allocateArticleStageMinutes(plan.beats.map { it.estimatedMinutes }, requestedMinutes)
        val stages = plan.beats.mapIndexed { index, beat ->
            val stageMinutes = plannedMinutes[index]
            val prompt = beat.adaptiveProductionPrompts.firstOrNull()
                ?: error("Article stage ${beat.id} has no production prompt")
            val phase = requireNotNull(beat.sessionPhase)
            val playableSeconds = stageMinutes * 60
            val payload = JSONObject().apply {
                put("titleDe", prompt.titleDe)
                put("contextDe", prompt.contextDe)
                put("instructionDe", prompt.instructionDe)
                put("objectiveDe", prompt.targetObjectiveDe)
                put("sourceResourceId", prompt.sourceResourceId ?: article.id)
                put("sourceResourceAccessNote", prompt.sourceResourceAccessNote ?: article.accessNoteDe)
                put("sourceEvidenceType", "PUBLISHER_BODY_EXCERPT")
                put("provenance", "APP_AUTHORED_TASK_ON_AUTHENTIC_ARTICLE")
                put("beatType", beat.beatType.name)
                put("controllerReason", beat.controllerReason)
                put("targetPillar", beat.targetPillar.id)
                put("evPerMinute", beat.evPerMinute.toDouble())
                put("playableDurationSeconds", playableSeconds)
                put("adaptationBadge", beat.adaptation?.adaptationBadge ?: "AUTHENTISCHE QUELLE")
                put("modifiedConstraintDe", beat.adaptation?.modifiedConstraintDe ?: prompt.instructionDe)
                put("targetLatencySeconds", beat.adaptation?.targetLatencySeconds ?: 9)
                put("recommendedAudioRate", (beat.adaptation?.recommendedAudioRate ?: 1f).toDouble())
                put("scaffoldingLevel", beat.adaptation?.scaffoldingLevel ?: 1)
                article.imageUrl?.let { put("anchorImageUrl", it) }
                article.imageCreditDe?.let { put("anchorImageCreditDe", it) }
            }.toString()
            AuthenticLessonStageEntity(
                stageId = lessonId + "_stage_" + phase.ordinal,
                lessonId = lessonId,
                ordinal = phase.ordinal,
                skillId = prompt.skill.id,
                estimatedMinutes = stageMinutes,
                status = "PENDING",
                payloadJson = payload,
                evidenceObservationId = null,
                completedAt = null
            )
        }
        val config = JSONObject()
            .put("learnerBrief", learnerBrief)
            .put("requestedMinutes", requestedMinutes)
            .put("plannedMinutes", plannedMinutes.sum())
            .put("sourceEvidenceType", "PUBLISHER_BODY_EXCERPT")
            .put("sourceExcerptDe", publisherExcerpt)
            .put("sourceExcerptWasCached", sourceWasCached)
            .put("journeyVersion", 2)
            .put("journeyType", "AUTHENTIC_ARTICLE")
            .put("objectiveDe", objective)
            .put("resourceFormat", article.format.name)
            .put("resourceSummaryDe", article.summaryDe)
            .put("relatedSkills", org.json.JSONArray(article.relatedSkills.map { it.id }))
            .put("roleDe", article.roleDe ?: "")
            .put("accessNoteDe", article.accessNoteDe)
            .put("sourceTags", org.json.JSONArray(article.sourceTags.toList()))
            .apply {
                article.imageUrl?.let { put("imageUrl", it) }
                article.imageCreditDe?.let { put("imageCreditDe", it) }
            }.toString()
        return dao.ensureLesson(
            AuthenticLessonEntity(
                lessonId = lessonId,
                resourceId = article.id,
                epochDay = epochDay,
                learnerFingerprint = fingerprint(learnerBrief),
                sourceTitle = article.title,
                sourceUrl = article.url,
                provenance = "AUTHENTIC_ARTICLE",
                generationState = "NOT_REQUESTED",
                generationError = null,
                validatedPayloadJson = config,
                createdAt = now,
                updatedAt = now
            ),
            stages
        )
    }

    private fun publisherEvidenceExcerpt(rawBody: String): String {
        val body = rawBody.trim()
        require(body.length >= 300)
        val paragraph = body.split(Regex("\\n\\s*\\n"))
            .asSequence()
            .map { it.trim() }
            .firstOrNull { it.length >= 180 }
            ?: body
        if (paragraph.length <= 1_100) return paragraph
        val bounded = paragraph.take(1_100)
        val sentenceBoundary = maxOf(
            bounded.lastIndexOf(". "),
            bounded.lastIndexOf("? "),
            bounded.lastIndexOf("! ")
        )
        return if (sentenceBoundary >= 450) {
            paragraph.substring(0, sentenceBoundary + 1)
        } else {
            paragraph.substring(0, bounded.lastIndexOf(' ').takeIf { it >= 450 } ?: 900).trimEnd() + " …"
        }
    }

    /**
     * Fits the article stages to the learner's goal without reducing a stage
     * below one minute. Longer goals do not create filler content.
     */
    private fun allocateArticleStageMinutes(baseMinutes: List<Int>, requestedMinutes: Int): List<Int> {
        require(baseMinutes.isNotEmpty())
        val base = baseMinutes.map { it.coerceAtLeast(1) }
        val target = requestedMinutes.coerceIn(base.size, base.sum())
        val remaining = target - base.size
        val weights = base.map { it - 1 }
        val weightTotal = weights.sum()
        if (remaining == 0 || weightTotal == 0) return List(base.size) { 1 }
        val numerators = weights.map { it * remaining }
        val extra = numerators.map { it / weightTotal }.toMutableList()
        var leftover = remaining - extra.sum()
        val order = weights.indices.sortedWith(
            compareByDescending<Int> { numerators[it] % weightTotal }.thenBy { it }
        )
        var cursor = 0
        while (leftover > 0) {
            extra[order[cursor % order.size]] += 1
            cursor += 1
            leftover -= 1
        }
        return extra.map { it + 1 }
    }

    suspend fun ensureDay(
        missions: List<AuthenticListeningMission>,
        focusSkills: Set<C1SkillDomain>,
        weakPillars: Set<C1Pillar>,
        epochDay: Long,
        learnerBrief: String,
        now: Long,
        requestedMinutes: Int = 35
    ): AuthenticLessonEntity? {
        // Two bounded 60-second requests cannot legitimately outlive this margin.
        // A killed process leaves a terminal fallback, never an automatic retry.
        dao.expireAbandonedGeneration(now - 5 * 60_000L)
        require(requestedMinutes in 5..60)
        val existing = dao.forDay(epochDay)
        val existingStages = existing?.let { dao.stages(it.lessonId) }.orEmpty()
        if (existing != null && existingStages.size == SessionPhase.LOOP.size) return existing

        val eligibleMissions = AuthenticLessonEngine.eligibleMissions(missions)
        val existingMission = existing?.let { row ->
            eligibleMissions.firstOrNull { it.id == row.resourceId }
        }
        val plan = if (existingMission != null) {
            AuthenticLessonEngine.assembleFromMission(existingMission, epochDay, requestedMinutes)
        } else {
            if (existing != null) return existing
            AuthenticLessonEngine.todaysLesson(eligibleMissions, focusSkills, weakPillars, epochDay, requestedMinutes)
                ?: return null
        }
        val mission = eligibleMissions.firstOrNull { it.id == plan.missionId } ?: return existing
        val lessonId = existing?.lessonId ?: lessonKey(epochDay, mission.id)
        val frozenBrief = existing?.let {
            runCatching { JSONObject(it.validatedPayloadJson).optString("learnerBrief", learnerBrief) }
                .getOrDefault(learnerBrief)
        } ?: learnerBrief
        val completedLegacyOrdinals = mapOf(0 to 1, 1 to 4, 2 to 2)
        val migratedProgress = existingStages.any { it.status == "COMPLETED" }
        val stages = plan.beats.mapIndexed { index, beat ->
            val prompt = beat.adaptiveProductionPrompts.firstOrNull()
            val previous = existingStages.firstOrNull {
                it.status == "COMPLETED" && completedLegacyOrdinals[it.ordinal] == index
            }
            val skill = previous?.skillId ?: (prompt?.skill ?: beat.primarySkill()).id
            val stageId = previous?.stageId ?: if (existing == null) {
                lessonId + "_stage_" + index
            } else {
                lessonId + "_v2_stage_" + index
            }
            val payload = JSONObject().apply {
                put("titleDe", prompt?.titleDe ?: beat.title)
                put("contextDe", if (beat.sessionPhase == SessionPhase.RETAIN) "" else
                    (prompt?.contextDe ?: mission.transcriptDe.ifBlank { mission.listeningMissionDe }))
                put("instructionDe", prompt?.instructionDe
                    ?: beat.adaptation?.modifiedConstraintDe ?: mission.listeningMissionDe)
                put("objectiveDe", prompt?.targetObjectiveDe ?: beat.controllerReason)
                put("provenance", "ORIGINAL_REPOSITORY_TASK")
                put("playableDurationSeconds", beat.playableDurationSeconds ?: beat.estimatedMinutes * 60)
                put("journeyVersion", 2)
            }.toString()
            AuthenticLessonStageEntity(
                stageId = stageId, lessonId = lessonId, ordinal = index,
                skillId = skill, estimatedMinutes = beat.estimatedMinutes,
                status = if (previous != null) "COMPLETED" else "PENDING",
                payloadJson = payload,
                evidenceObservationId = previous?.evidenceObservationId,
                completedAt = previous?.completedAt
            )
        }
        val config = JSONObject()
            .put("learnerBrief", frozenBrief)
            .put("requestedMinutes", requestedMinutes)
            .put("journeyVersion", 2)
            .toString()

        if (existing != null) {
            // Old three-step lessons used ordinal 0=reading, 1=production,
            // 2=collocation precision. Preserve only completed evidence and map
            // it to the equivalent new stages; an active, unscored task is retried.
            dao.replaceStagesForJourneyVersion(
                lessonId = lessonId,
                replacement = stages,
                state = if (migratedProgress) "FAILED" else "NOT_REQUESTED",
                error = if (migratedProgress) "Journey upgraded to seven stages; scored legacy evidence retained" else null,
                payload = config,
                now = now
            )
            return dao.get(lessonId)
        }

        return dao.ensureLesson(
            AuthenticLessonEntity(lessonId, mission.id, epochDay, fingerprint(frozenBrief),
                mission.title, mission.externalUrl,
                "Original repository tasks. External media provenance must be checked independently.",
                "NOT_REQUESTED", null, config, now, now),
            stages
        )
    }

    suspend fun nextStage(lessonId: String): AuthenticLessonStageEntity? =
        dao.stages(lessonId).firstOrNull { it.status != "COMPLETED" }

    suspend fun generateOnce(
        lessonId: String,
        mission: AuthenticListeningMission,
        learnerBrief: String,
        generator: AuthenticLessonGenerator,
        now: () -> Long = System::currentTimeMillis
    ): AuthenticLessonEntity? {
        val existing = dao.get(lessonId) ?: return null
        require(existing.resourceId == mission.id)
        if (dao.claimGeneration(lessonId, now()) != 1) return dao.get(lessonId)
        try {
            val frozenBrief = JSONObject(existing.validatedPayloadJson).optString("learnerBrief", learnerBrief)
            val generated = generator.generate(mission, frozenBrief).getOrThrow()
            val stages = dao.stages(lessonId)
            require(generated.keys == stages.map { it.ordinal.toString() }.toSet()) { "Generation must cover the exact ordered lesson stages" }
            val payloads = stages.associate { stage ->
                val json = requireNotNull(generated[stage.ordinal.toString()])
                val task = JSONObject(json)
                listOf("titleDe", "contextDe", "instructionDe", "objectiveDe").forEach { key ->
                    require(task.optString(key).isNotBlank()) { "Missing task field: $key" }
                }
                require(task.getString("contextDe").length <= 3000)
                require(task.getString("instructionDe").length <= 1500)
                task.put("provenance", "AI_GENERATED_REVIEWED_TASK")
                stage.stageId to task.toString()
            }
            dao.publishGenerated(lessonId, JSONObject(payloads).toString(), payloads, now())
        } catch (cancelled: CancellationException) {
            withContext(NonCancellable) {
                dao.finishGeneration(lessonId, "FAILED", "Assembly interrupted; original tasks retained", "{}", now())
            }
            throw cancelled
        } catch (_: Exception) {
            // Persist a terminal, non-sensitive reason. No retries on re-entry.
            dao.finishGeneration(lessonId, "FAILED", "Assembly or validation failed; original tasks retained", "{}", now())
        }
        return dao.get(lessonId)
    }

    companion object {
        fun lessonKey(epochDay: Long, resourceId: String): String =
            "lesson_${epochDay}_${fingerprint(resourceId).take(16)}"

        fun fingerprint(text: String): String = MessageDigest.getInstance("SHA-256")
            .digest(text.toByteArray(Charsets.UTF_8)).joinToString("") { "%02x".format(it) }
    }
}
