package com.example.domain.engine

import com.example.data.local.AuthenticLessonDao
import com.example.data.local.AuthenticLessonEntity
import com.example.data.local.AuthenticLessonStageEntity
import com.example.domain.model.AuthenticListeningMission
import com.example.domain.model.C1Pillar
import com.example.domain.model.C1SkillDomain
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
