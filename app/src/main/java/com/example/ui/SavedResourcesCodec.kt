package com.example.ui

import com.example.data.resource.GermanLearningResource
import com.example.data.resource.GermanResourceFormat
import com.example.data.resource.ResourceOrigin
import com.example.data.resource.ResourceVerificationState
import org.json.JSONArray
import org.json.JSONObject

/**
 * Parses the saved-resources bookmark list. 5 Dec 2026 audit: one entry with a missing
 * key used to throw for the whole list, the caller got an empty list, and the next save
 * overwrote the stored bookmarks with it (data loss). Now each entry is parsed on its own.
 */
internal object SavedResourcesCodec {
    /** Bookmarks keep routing and provenance, not a cached article body or audio. */
    fun encode(resources: List<GermanLearningResource>): String = JSONArray().apply {
        resources.forEach { resource ->
            put(JSONObject()
                .put("id", resource.id).put("title", resource.title).put("source", resource.sourceName)
                .put("url", resource.url).put("format", resource.format.name).put("summary", resource.summaryDe)
                .put("published", resource.publishedAt ?: JSONObject.NULL).put("access", resource.accessNoteDe)
                .put("preferOriginal", resource.preferOriginal).put("podcastFeedId", resource.podcastFeedId ?: JSONObject.NULL)
                .put("licenceUrl", resource.licenceUrl ?: JSONObject.NULL).put("origin", resource.origin.name)
                .put("verificationState", resource.verificationState.name)
                .put("roleDe", resource.roleDe ?: JSONObject.NULL).put("sessionUseDe", resource.sessionUseDe ?: JSONObject.NULL))
        }
    }.toString()

    private fun JSONObject.optionalString(key: String): String? =
        if (isNull(key)) null else optString(key).takeIf { it.isNotBlank() }

    fun parse(raw: String?): List<GermanLearningResource> {
        if (raw.isNullOrEmpty()) return emptyList()
        val arr = runCatching { org.json.JSONArray(raw) }.getOrNull() ?: return emptyList()
        return (0 until arr.length()).mapNotNull { i ->
            runCatching {
                val o = arr.getJSONObject(i)
                val format = GermanResourceFormat.valueOf(o.getString("format"))
                val origin = ResourceOrigin.entries.firstOrNull { it.name == o.optionalString("origin") } ?: ResourceOrigin.CURATED
                GermanLearningResource(
                    id = o.getString("id"), title = o.getString("title"), sourceName = o.getString("source"),
                    url = o.getString("url"), format = format, summaryDe = o.optString("summary"),
                    publishedAt = o.optionalString("published"),
                    relatedSkills = emptySet(), accessNoteDe = o.optString("access"),
                    preferOriginal = o.optBoolean("preferOriginal", false),
                    podcastFeedId = o.optionalString("podcastFeedId"),
                    licenceUrl = o.optionalString("licenceUrl"),
                    origin = origin,
                    verificationState = ResourceVerificationState.entries.firstOrNull { it.name == o.optionalString("verificationState") }
                        ?: ResourceVerificationState.from(origin),
                    roleDe = o.optionalString("roleDe"), sessionUseDe = o.optionalString("sessionUseDe")
                )
            }.getOrNull()
        }
    }
}
