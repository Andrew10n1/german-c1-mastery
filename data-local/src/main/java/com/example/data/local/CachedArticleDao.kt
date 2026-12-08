package com.example.data.local

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query

/** §37 offline: cached article bodies for offline reading. */
@Dao
interface CachedArticleDao {
    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun save(body: CachedArticleBodyEntity)

    @Query("SELECT * FROM cached_article_bodies WHERE url = :url")
    suspend fun get(url: String): CachedArticleBodyEntity?

    /** Cached bodies for the given URLs only (callers chunk to stay under SQLite's variable limit). Never touches the network. */
    @Query("SELECT * FROM cached_article_bodies WHERE url IN (:urls)")
    suspend fun getMany(urls: List<String>): List<CachedArticleBodyEntity>

    @Query("SELECT url FROM cached_article_bodies ORDER BY fetchedAt DESC")
    suspend fun cachedUrls(): List<String>

    /** D8 (29 Nov 2026): evict entries fetched before [cutoffEpochMs]. */
    @Query("DELETE FROM cached_article_bodies WHERE fetchedAt < :cutoffEpochMs")
    suspend fun pruneOlderThan(cutoffEpochMs: Long): Int

    /** D8 (29 Nov 2026): keep only the [keep] most recently fetched bodies. */
    @Query("DELETE FROM cached_article_bodies WHERE url NOT IN (SELECT url FROM cached_article_bodies ORDER BY fetchedAt DESC LIMIT :keep)")
    suspend fun pruneBeyondCap(keep: Int): Int

    @Query("SELECT COUNT(*) FROM cached_article_bodies")
    suspend fun count(): Int
}
