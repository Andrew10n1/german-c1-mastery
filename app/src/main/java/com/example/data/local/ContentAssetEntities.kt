package com.example.data.local

import androidx.room.Entity
import androidx.room.Index
import androidx.room.PrimaryKey

/**
 * One reusable authentic content asset in the discovery pipeline.
 *
 * An asset is keyed by its source URL, never by a day: the same validated
 * article or mission serves many sessions. Pipeline stage lives in
 * [stage] and only ever moves forward (see ContentAssetPipeline).
 */
@Entity(
    tableName = "content_assets",
    indices = [Index(value = ["stage"]), Index(value = ["lastUsedAt"])]
)
data class ContentAssetEntity(
    @PrimaryKey val sourceUrl: String,
    val assetId: String,
    val kind: String,
    val title: String,
    val sourceName: String,
    val stage: String,
    val extractionJson: String,
    val objectivesJson: String,
    val tasksJson: String,
    val validationJson: String,
    val qualityScore: Int,
    val qualityState: String,
    val usageCount: Int,
    val lastUsedAt: Long,
    val discoveredAt: Long,
    val updatedAt: Long
)

/** One session that actually used an asset; the reuse evidence for the coach. */
@Entity(
    tableName = "content_asset_usages",
    indices = [
        Index(value = ["assetId"]),
        Index(value = ["epochDay"]),
        // D12 (29 Nov 2026): the "once per asset and day" dedup is enforced
        // by the schema now, not only by the check-then-insert in
        // ContentAssetDao.recordUsage. MIGRATION_25_26 dedups pre-existing
        // rows before creating this index.
        Index(value = ["assetId", "epochDay"], unique = true)
    ]
)
data class ContentAssetUsageEntity(
    @PrimaryKey(autoGenerate = true) val usageId: Long = 0,
    val assetId: String,
    val epochDay: Long,
    val sessionKind: String,
    val usedAt: Long
)
