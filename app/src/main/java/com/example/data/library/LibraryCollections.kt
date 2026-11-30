package com.example.data.library

import android.content.Context
import org.json.JSONArray
import org.json.JSONObject

/**
 * A learner-made collection in Bibliothek (30 Nov 2026, Instinct; uncompiled).
 * It only references saved words (by id) and saved sources (by URL), so the
 * Room-backed vocabulary stays the single source of truth for the content.
 */
data class LibraryCollection(
    val id: String,
    val name: String,
    val wordIds: Set<String> = emptySet(),
    val resourceUrls: Set<String> = emptySet()
)

/** Pure, testable collection operations. Names are trimmed and unique ignoring case. */
object LibraryCollectionOps {
    const val MAX_NAME_LENGTH = 40

    fun normalizedName(raw: String): String = raw.trim().replace(Regex("\\s+"), " ").take(MAX_NAME_LENGTH)

    fun nameError(raw: String, existing: List<LibraryCollection>, ignoreId: String? = null): String? {
        val name = normalizedName(raw)
        if (name.isEmpty()) return "Bitte gib einen Namen ein."
        val clash = existing.any { it.id != ignoreId && it.name.equals(name, ignoreCase = true) }
        return if (clash) "Diese Sammlung gibt es schon." else null
    }

    fun create(existing: List<LibraryCollection>, rawName: String, id: String): List<LibraryCollection> {
        if (nameError(rawName, existing) != null) return existing
        return existing + LibraryCollection(id = id, name = normalizedName(rawName))
    }

    fun rename(existing: List<LibraryCollection>, id: String, rawName: String): List<LibraryCollection> {
        if (nameError(rawName, existing, ignoreId = id) != null) return existing
        return existing.map { if (it.id == id) it.copy(name = normalizedName(rawName)) else it }
    }

    fun delete(existing: List<LibraryCollection>, id: String): List<LibraryCollection> =
        existing.filterNot { it.id == id }

    fun toggleWord(existing: List<LibraryCollection>, id: String, wordId: String): List<LibraryCollection> =
        existing.map {
            if (it.id != id) it else it.copy(
                wordIds = if (wordId in it.wordIds) it.wordIds - wordId else it.wordIds + wordId
            )
        }

    fun toggleResource(existing: List<LibraryCollection>, id: String, url: String): List<LibraryCollection> =
        existing.map {
            if (it.id != id) it else it.copy(
                resourceUrls = if (url in it.resourceUrls) it.resourceUrls - url else it.resourceUrls + url
            )
        }

    /** Drops references to words/sources that no longer exist, so counts never lie. */
    fun prune(existing: List<LibraryCollection>, liveWordIds: Set<String>): List<LibraryCollection> =
        existing.map { it.copy(wordIds = it.wordIds.intersect(liveWordIds)) }
}

/** Small SharedPreferences-backed store; collections are tiny, so one JSON blob is enough. */
class LibraryCollectionsStore(context: Context) {
    private val prefs = context.applicationContext.getSharedPreferences("sonare_library", Context.MODE_PRIVATE)

    fun load(): List<LibraryCollection> {
        val raw = prefs.getString(KEY, null) ?: return emptyList()
        return runCatching {
            val array = JSONArray(raw)
            (0 until array.length()).map { index ->
                val item = array.getJSONObject(index)
                LibraryCollection(
                    id = item.getString("id"),
                    name = item.getString("name"),
                    wordIds = item.optJSONArray("words").toStringSet(),
                    resourceUrls = item.optJSONArray("sources").toStringSet()
                )
            }
        }.getOrDefault(emptyList())
    }

    fun save(collections: List<LibraryCollection>) {
        val array = JSONArray()
        collections.forEach { c ->
            array.put(
                JSONObject()
                    .put("id", c.id)
                    .put("name", c.name)
                    .put("words", JSONArray(c.wordIds.toList()))
                    .put("sources", JSONArray(c.resourceUrls.toList()))
            )
        }
        prefs.edit().putString(KEY, array.toString()).apply()
    }

    private fun JSONArray?.toStringSet(): Set<String> =
        if (this == null) emptySet() else (0 until length()).map { getString(it) }.toSet()

    private companion object {
        const val KEY = "collections_v1"
    }
}
