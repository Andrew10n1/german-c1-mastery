package com.example.data.local

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import androidx.room.Transaction

@Dao
interface ContentAssetDao {
    @Query("SELECT * FROM content_assets ORDER BY qualityScore DESC, lastUsedAt ASC")
    fun observeAssets(): kotlinx.coroutines.flow.Flow<List<ContentAssetEntity>>

    @Query("SELECT * FROM content_assets WHERE sourceUrl = :sourceUrl LIMIT 1")
    suspend fun byUrl(sourceUrl: String): ContentAssetEntity?

    @Query("SELECT * FROM content_assets WHERE assetId = :assetId LIMIT 1")
    suspend fun byAssetId(assetId: String): ContentAssetEntity?

    @androidx.room.Transaction
    @Query("SELECT * FROM content_assets WHERE assetId = :assetId LIMIT 1")
    suspend fun withUsages(assetId: String): AssetWithUsages?

    @Query("SELECT * FROM content_assets WHERE stage = 'READY' AND qualityState = 'APPROVED' ORDER BY lastUsedAt ASC, qualityScore DESC")
    suspend fun reusable(): List<ContentAssetEntity>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsert(asset: ContentAssetEntity)

    /** Forward-only stage move: never demotes or overwrites a later stage with an earlier one. */
    @Query(
        "UPDATE content_assets SET stage = :stage, extractionJson = CASE WHEN :stage IN ('EXTRACTED','MAPPED','VALIDATED','READY') THEN :extractionJson ELSE extractionJson END, " +
            "objectivesJson = CASE WHEN :stage IN ('MAPPED','VALIDATED','READY') THEN :objectivesJson ELSE objectivesJson END, " +
            "tasksJson = CASE WHEN :stage IN ('MAPPED','VALIDATED','READY') THEN :tasksJson ELSE tasksJson END, " +
            "validationJson = CASE WHEN :stage IN ('VALIDATED','READY') THEN :validationJson ELSE validationJson END, " +
            "qualityScore = :qualityScore, qualityState = :qualityState, updatedAt = :now " +
            "WHERE sourceUrl = :sourceUrl AND stage != 'READY' " +
            // D10 (29 Nov 2026): the WHERE clause used to block only updates
            // once READY, so VALIDATED -> MAPPED (and any other demotion)
            // still rewrote stage/score/state. Rank the stages
            // DISCOVERED(0) < EXTRACTED(1) < MAPPED(2) < VALIDATED(3) <
            // READY(4) and allow only a move to the same or a later rank
            // (same-rank refresh is re-validation, not a demotion); an
            // unknown stage string ranks -1 and can never be a target.
            "AND CASE stage WHEN 'DISCOVERED' THEN 0 WHEN 'EXTRACTED' THEN 1 WHEN 'MAPPED' THEN 2 WHEN 'VALIDATED' THEN 3 WHEN 'READY' THEN 4 ELSE -1 END " +
            "<= CASE :stage WHEN 'DISCOVERED' THEN 0 WHEN 'EXTRACTED' THEN 1 WHEN 'MAPPED' THEN 2 WHEN 'VALIDATED' THEN 3 WHEN 'READY' THEN 4 ELSE -1 END"
    )
    suspend fun advance(
        sourceUrl: String,
        stage: String,
        extractionJson: String,
        objectivesJson: String,
        tasksJson: String,
        validationJson: String,
        qualityScore: Int,
        qualityState: String,
        now: Long
    ): Int

    @Query("UPDATE content_assets SET usageCount = usageCount + 1, lastUsedAt = :now WHERE assetId = :assetId")
    suspend fun touchUsage(assetId: String, now: Long): Int

    @Query("SELECT COUNT(*) FROM content_asset_usages WHERE assetId = :assetId AND epochDay = :epochDay")
    suspend fun usageCountOnDay(assetId: String, epochDay: Long): Int

    @Transaction
    suspend fun recordUsage(asset: ContentAssetEntity, epochDay: Long, sessionKind: String, now: Long): Boolean {
        if (usageCountOnDay(asset.assetId, epochDay) > 0) return false
        // D12 (29 Nov 2026): IGNORE + unique (assetId, epochDay) index makes
        // the once-per-day guarantee hold even if two writers race past the
        // check above; -1L means the row already existed.
        if (insertUsage(ContentAssetUsageEntity(assetId = asset.assetId, epochDay = epochDay, sessionKind = sessionKind, usedAt = now)) == -1L) return false
        return touchUsage(asset.assetId, now) == 1
    }

    @Insert(onConflict = OnConflictStrategy.IGNORE)
    suspend fun insertUsage(usage: ContentAssetUsageEntity): Long

    @Query("SELECT * FROM content_asset_usages ORDER BY usedAt DESC")
    suspend fun usages(): List<ContentAssetUsageEntity>
}
