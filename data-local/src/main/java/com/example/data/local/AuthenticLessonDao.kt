package com.example.data.local

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import androidx.room.Transaction

@Dao
interface AuthenticLessonDao {
    @Query("SELECT * FROM authentic_lessons ORDER BY epochDay DESC")
    fun observeLessons(): kotlinx.coroutines.flow.Flow<List<AuthenticLessonEntity>>

    @Query("SELECT * FROM authentic_lesson_stages ORDER BY lessonId, ordinal")
    fun observeStages(): kotlinx.coroutines.flow.Flow<List<AuthenticLessonStageEntity>>

    @Query("SELECT * FROM authentic_lessons WHERE epochDay = :epochDay LIMIT 1")
    suspend fun forDay(epochDay: Long): AuthenticLessonEntity?

    @Query("SELECT * FROM authentic_lessons WHERE lessonId = :lessonId LIMIT 1")
    suspend fun get(lessonId: String): AuthenticLessonEntity?

    @Query("SELECT * FROM authentic_lesson_stages WHERE lessonId = :lessonId ORDER BY ordinal")
    suspend fun stages(lessonId: String): List<AuthenticLessonStageEntity>

    @androidx.room.Transaction
    @Query("SELECT * FROM authentic_lessons WHERE lessonId = :lessonId LIMIT 1")
    suspend fun withStages(lessonId: String): LessonWithStages?

    @Insert(onConflict = OnConflictStrategy.IGNORE)
    suspend fun insertLesson(lesson: AuthenticLessonEntity): Long

    @Insert(onConflict = OnConflictStrategy.ABORT)
    suspend fun insertStages(stages: List<AuthenticLessonStageEntity>)

    @Query("DELETE FROM authentic_lesson_stages WHERE lessonId = :lessonId")
    suspend fun deleteStagesForLesson(lessonId: String)

    @Query("UPDATE authentic_lessons SET generationState = :state, generationError = :error, validatedPayloadJson = :payload, updatedAt = :now WHERE lessonId = :lessonId")
    suspend fun updateJourneyVersion(
        lessonId: String,
        state: String,
        error: String?,
        payload: String,
        now: Long
    )

    @Transaction
    suspend fun replaceStagesForJourneyVersion(
        lessonId: String,
        replacement: List<AuthenticLessonStageEntity>,
        state: String,
        error: String?,
        payload: String,
        now: Long
    ) {
        deleteStagesForLesson(lessonId)
        insertStages(replacement)
        updateJourneyVersion(lessonId, state, error, payload, now)
    }

    @Transaction
    suspend fun ensureLesson(lesson: AuthenticLessonEntity, stages: List<AuthenticLessonStageEntity>): AuthenticLessonEntity {
        if (insertLesson(lesson) != -1L) insertStages(stages)
        val existing = requireNotNull(forDay(lesson.epochDay))
        // D30 (29 Nov 2026): insertLesson IGNORE returns -1L for ANY
        // conflict — the same lessonId, or a different lesson on the same
        // epochDay (unique index on authentic_lessons.epochDay). Returning
        // forDay() unchecked would silently hand the caller another
        // mission's lesson for the day; fail loudly instead.
        require(existing.lessonId == lesson.lessonId) {
            "ensureLesson: epochDay ${lesson.epochDay} already holds lesson ${existing.lessonId}, not ${lesson.lessonId}"
        }
        return existing
    }

    @Query("UPDATE authentic_lessons SET generationState = 'FAILED', generationError = 'Assembly interrupted; original tasks retained' WHERE generationState = 'RUNNING' AND updatedAt < :before")
    suspend fun expireAbandonedGeneration(before: Long): Int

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
        // D6 (29 Nov 2026): a stage-set mismatch used to throw
        // IllegalArgumentException out of this @Transaction function,
        // crashing the generation path. Fail soft like the neighbouring
        // branch below: mark the lesson FAILED and keep the original tasks.
        if (stagePayloads.keys != current.map { it.stageId }.toSet()) {
            finishGeneration(lessonId, "FAILED", "Generated stages do not match stored stages; keeping original tasks", "{}", now)
            return
        }
        // Never change a task after the learner has completed any stage.
        if (current.any { it.status != "PENDING" }) {
            finishGeneration(lessonId, "FAILED", "Lesson already started; keeping original tasks", "{}", now)
            return
        }
        stagePayloads.forEach { (id, json) -> updatePendingPayload(id, json) }
        finishGeneration(lessonId, "READY", null, payload, now)
    }

    @Query("UPDATE authentic_lesson_stages SET status = 'ACTIVE' WHERE stageId = :stageId AND status = 'PENDING'")
    suspend fun activate(stageId: String)

    @Transaction
    suspend fun activateNext(lessonId: String, stageId: String): AuthenticLessonStageEntity? {
        val next = stages(lessonId).firstOrNull { it.status != "COMPLETED" } ?: return null
        if (next.stageId != stageId) return null
        activate(stageId)
        return next.copy(status = "ACTIVE")
    }

    @Query("SELECT * FROM learning_observations WHERE observationId = :observationId LIMIT 1")
    suspend fun evidence(observationId: String): LearningObservationEntity?

    @Query("UPDATE authentic_lesson_stages SET status = 'COMPLETED', evidenceObservationId = :observationId, completedAt = :now WHERE stageId = :stageId AND status IN ('PENDING', 'ACTIVE')")
    suspend fun markCompleted(stageId: String, observationId: String, now: Long): Int

    @Query("UPDATE authentic_lesson_stages SET status = 'COMPLETED', completedAt = :now WHERE stageId = :stageId AND status IN ('PENDING', 'ACTIVE') AND evidenceObservationId IS NULL")
    suspend fun markUnscoredComplete(stageId: String, now: Long): Int

    /** Navigation only. The domain policy must authorize a no-evidence step first. */
    @Transaction
    suspend fun completeNextUnscored(lessonId: String, stageId: String, now: Long): Boolean {
        val ordered = stages(lessonId)
        val next = ordered.firstOrNull { it.status != "COMPLETED" }
        if (next?.stageId != stageId) {
            return ordered.any { it.stageId == stageId && it.status == "COMPLETED" && it.evidenceObservationId == null }
        }
        // Do not replace a scored receipt committed just before a process cut.
        if (evidence("lesson-evidence:$stageId") != null) return false
        return markUnscoredComplete(stageId, now) == 1
    }

    @Transaction
    suspend fun completeNext(lessonId: String, stageId: String, observationId: String, now: Long): Boolean {
        val ordered = stages(lessonId)
        val next = ordered.firstOrNull { it.status != "COMPLETED" } ?: return false
        if (next.stageId != stageId) return false
        val observed = evidence(observationId) ?: return false
        // Only stage-owned, valid scored evidence can complete a stage.
        if (!observed.isValid || observed.scorePercent == null || observed.promptId != stageId ||
            observed.skillId != next.skillId) return false
        if (ordered.any { it.evidenceObservationId == observationId }) return false
        return markCompleted(stageId, observationId, now) == 1
    }
}
