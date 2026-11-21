package com.example.data.local

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import androidx.room.Transaction

@Dao
interface AuthenticLessonDao {
    @Query("SELECT * FROM authentic_lessons WHERE epochDay = :epochDay LIMIT 1")
    suspend fun forDay(epochDay: Long): AuthenticLessonEntity?

    @Query("SELECT * FROM authentic_lessons WHERE lessonId = :lessonId LIMIT 1")
    suspend fun get(lessonId: String): AuthenticLessonEntity?

    @Query("SELECT * FROM authentic_lesson_stages WHERE lessonId = :lessonId ORDER BY ordinal")
    suspend fun stages(lessonId: String): List<AuthenticLessonStageEntity>

    @Insert(onConflict = OnConflictStrategy.IGNORE)
    suspend fun insertLesson(lesson: AuthenticLessonEntity): Long

    @Insert(onConflict = OnConflictStrategy.ABORT)
    suspend fun insertStages(stages: List<AuthenticLessonStageEntity>)

    @Transaction
    suspend fun ensureLesson(lesson: AuthenticLessonEntity, stages: List<AuthenticLessonStageEntity>): AuthenticLessonEntity {
        if (insertLesson(lesson) != -1L) insertStages(stages)
        return requireNotNull(forDay(lesson.epochDay))
    }

    // A compare-and-set claim is durable across recomposition, processes and callers.
    @Query("UPDATE authentic_lessons SET generationState = 'RUNNING', updatedAt = :now WHERE lessonId = :lessonId AND generationState = 'NOT_REQUESTED'")
    suspend fun claimGeneration(lessonId: String, now: Long): Int

    @Query("UPDATE authentic_lessons SET generationState = :state, generationError = :error, validatedPayloadJson = :payload, updatedAt = :now WHERE lessonId = :lessonId AND generationState = 'RUNNING'")
    suspend fun finishGeneration(lessonId: String, state: String, error: String?, payload: String, now: Long): Int

    @Query("UPDATE authentic_lesson_stages SET payloadJson = :payload WHERE stageId = :stageId AND status = 'PENDING'")
    suspend fun updatePendingPayload(stageId: String, payload: String)

    @Transaction
    suspend fun publishGenerated(lessonId: String, payload: String, stagePayloads: Map<String, String>, now: Long) {
        if (get(lessonId)?.generationState != "RUNNING") return
        val current = stages(lessonId)
        require(stagePayloads.keys == current.map { it.stageId }.toSet())
        // Never change a task after the learner has completed any stage.
        if (current.any { it.status != "PENDING" }) {
            finishGeneration(lessonId, "FAILED", "Lesson already started; keeping original tasks", "{}", now)
            return
        }
        stagePayloads.forEach { (id, json) -> updatePendingPayload(id, json) }
        finishGeneration(lessonId, "READY", null, payload, now)
    }

    @Query("SELECT * FROM learning_observations WHERE observationId = :observationId LIMIT 1")
    suspend fun evidence(observationId: String): LearningObservationEntity?

    @Query("UPDATE authentic_lesson_stages SET status = 'COMPLETED', evidenceObservationId = :observationId, completedAt = :now WHERE stageId = :stageId AND status = 'PENDING'")
    suspend fun markCompleted(stageId: String, observationId: String, now: Long): Int

    @Transaction
    suspend fun completeNext(lessonId: String, stageId: String, observationId: String, now: Long): Boolean {
        val ordered = stages(lessonId)
        val next = ordered.firstOrNull { it.status == "PENDING" } ?: return false
        if (next.stageId != stageId) return false
        val observed = evidence(observationId) ?: return false
        // Only stage-owned, valid scored evidence can complete a stage.
        if (!observed.isValid || observed.scorePercent == null || observed.promptId != stageId ||
            observed.skillId != next.skillId) return false
        if (ordered.any { it.evidenceObservationId == observationId }) return false
        return markCompleted(stageId, observationId, now) == 1
    }
}
