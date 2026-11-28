package com.example.data.local

import androidx.room.Entity
import androidx.room.ForeignKey
import androidx.room.Index
import androidx.room.PrimaryKey

/** One stable local-day lesson. A failed or interrupted generation never erases its fallback. */
@Entity(tableName = "authentic_lessons", indices = [Index(value = ["epochDay"], unique = true)])
data class AuthenticLessonEntity(
    @PrimaryKey val lessonId: String,
    val resourceId: String,
    val epochDay: Long,
    val learnerFingerprint: String,
    val sourceTitle: String,
    val sourceUrl: String,
    val provenance: String,
    val generationState: String,
    val generationError: String?,
    val validatedPayloadJson: String,
    val createdAt: Long,
    val updatedAt: Long
)

@Entity(
    tableName = "authentic_lesson_stages",
    indices = [Index(value = ["lessonId", "ordinal"], unique = true)],
    foreignKeys = [
        ForeignKey(
            entity = AuthenticLessonEntity::class,
            parentColumns = ["lessonId"],
            childColumns = ["lessonId"],
            onDelete = ForeignKey.CASCADE
        )
    ]
)
data class AuthenticLessonStageEntity(
    @PrimaryKey val stageId: String,
    val lessonId: String,
    val ordinal: Int,
    val skillId: String,
    val estimatedMinutes: Int,
    val status: String,
    val payloadJson: String,
    val evidenceObservationId: String?,
    val completedAt: Long?
)
