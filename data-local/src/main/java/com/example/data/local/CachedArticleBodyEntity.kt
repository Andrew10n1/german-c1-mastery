package com.example.data.local

import androidx.room.Entity
import androidx.room.PrimaryKey

/** §37 offline: cached full text of a fetched article, keyed by source URL. */
@Entity(tableName = "cached_article_bodies")
data class CachedArticleBodyEntity(
    @PrimaryKey val url: String,
    val title: String,
    val sourceName: String,
    val body: String,
    val noticeDe: String,
    val imageUrl: String? = null,
    val fetchedAt: Long = System.currentTimeMillis(),
)
