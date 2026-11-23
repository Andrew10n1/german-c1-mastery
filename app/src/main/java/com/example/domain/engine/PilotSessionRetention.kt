package com.example.domain.engine

import com.example.data.local.LearningObservationEntity
import org.json.JSONObject

/**
 * Schema-free retention for the staged pilot session (unit visual lesson flow):
 * which sections of one unit's staged flow (0 visual deck/puzzle, 1 vocab, 2 listening,
 * 3 video, 4 reading, 5 recall) the learner already reached, stored as ordinary
 * learning observations so progress survives an app restart without a database
 * migration.
 *
 * Semantics: a checkpoint records the highest stage REACHED in that unit's flow.
 * Checkpoints are non-scored practice events (isValid = false, no score), so they
 * never pollute mastery or remediation evidence; only the recorded stage progress
 * is read back to compute a resume point.
 */
object PilotSessionRetention {

    const val TASK_TYPE_PILOT_SECTION = "PILOT_SECTION"
    const val ITEM_VERSION_PILOT_FLOW = "pilot-flow-v1"
    const val VALIDITY_REASON_CHECKPOINT = "section_checkpoint"

    /** Highest stage index of the staged pilot flow (0..5); 6 means the flow was finished. */
    const val STAGE_RECALL = 5
    const val STAGE_FINISHED = 6

    const val MEDIA_KIND_LISTENING = "LISTENING"
    const val MEDIA_KIND_VIDEO = "VIDEO"

    fun checkpointObservationId(unitId: String, reachedStage: Int): String =
        "pilot_section_${unitId}_stage$reachedStage"

    fun checkpointDimensionsJson(unitId: String, reachedStage: Int): String =
        JSONObject(
            mapOf(
                "unitId" to unitId,
                "reachedStage" to reachedStage
            )
        ).toString()

    /**
     * Reads back the resume point for [unitId] from checkpoint [observations].
     *
     * @return null when no checkpoint exists for the unit (start the flow normally);
     * otherwise the highest reached stage (1..6). 6 means every section including
     * recall was finished - the caller decides how to present a completed flow.
     */
    fun resumeStageFor(observations: List<LearningObservationEntity>, unitId: String): Int? {
        val reached = observations
            .asSequence()
            .filter { it.taskType == TASK_TYPE_PILOT_SECTION }
            .filter { it.validityReason == VALIDITY_REASON_CHECKPOINT }
            .mapNotNull { observation ->
                val json = runCatching { JSONObject(observation.dimensionsJson) }.getOrNull()
                    ?: return@mapNotNull null
                if (json.optString("unitId") != unitId) return@mapNotNull null
                json.optInt("reachedStage", -1).takeIf { it in 1..STAGE_FINISHED }
            }
            .maxOrNull()
        return reached
    }
}
