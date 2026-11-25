package com.example.data.local

import androidx.room.Embedded
import androidx.room.Relation

/** §35 entity mapping: declared parent→child relations instead of manual DAO joins. */
data class LessonWithStages(
    @Embedded val lesson: AuthenticLessonEntity,
    @Relation(parentColumn = "lessonId", entityColumn = "lessonId")
    val stages: List<AuthenticLessonStageEntity>,
)

data class AssetWithUsages(
    @Embedded val asset: ContentAssetEntity,
    @Relation(parentColumn = "assetId", entityColumn = "assetId")
    val usages: List<ContentAssetUsageEntity>,
)

data class AdaptiveTaskWithChildren(
    @Embedded val task: AdaptiveLearningTaskEntity,
    @Relation(parentColumn = "taskId", entityColumn = "taskId")
    val evidence: List<AdaptiveTaskEvidenceEntity>,
    @Relation(parentColumn = "taskId", entityColumn = "taskId")
    val prompts: List<AdaptiveTaskPromptEntity>,
)
