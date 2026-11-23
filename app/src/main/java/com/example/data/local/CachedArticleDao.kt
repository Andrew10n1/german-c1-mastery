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

    @Query("SELECT url FROM cached_article_bodies ORDER BY fetchedAt DESC")
    suspend fun cachedUrls(): List<String>
}
