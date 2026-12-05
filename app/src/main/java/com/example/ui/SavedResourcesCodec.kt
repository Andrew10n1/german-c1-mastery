package com.example.ui

import com.example.data.resource.GermanLearningResource
import com.example.data.resource.GermanResourceFormat

/**
 * Parses the saved-resources bookmark list. 5 Dec 2026 audit: one entry with a missing
 * key used to throw for the whole list, the caller got an empty list, and the next save
 * overwrote the stored bookmarks with it (data loss). Now each entry is parsed on its own.
 */
internal object SavedResourcesCodec {
    fun parse(raw: String?): List<GermanLearningResource> {
        if (raw.isNullOrEmpty()) return emptyList()
        val arr = runCatching { org.json.JSONArray(raw) }.getOrNull() ?: return emptyList()
        return (0 until arr.length()).mapNotNull { i ->
            runCatching {
                val o = arr.getJSONObject(i)
                val format = GermanResourceFormat.valueOf(o.getString("format"))
                GermanLearningResource(
                    id = o.getString("id"), title = o.getString("title"), sourceName = o.getString("source"),
                    url = o.getString("url"), format = format, summaryDe = o.optString("summary"),
                    publishedAt = if (o.isNull("published")) null else o.optString("published"),
                    relatedSkills = emptySet(), accessNoteDe = o.optString("access")
                )
            }.getOrNull()
        }
    }
}
