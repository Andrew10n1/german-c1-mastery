package com.example.watch

import org.json.JSONObject
import java.io.File

/**
 * Durable on-device store for mined sentence cards (10 Dec 2026): one `<id>.json` per card, written atomically.
 * Plain files on purpose (no Room migration); the merge lane can bridge cards into the review queue through
 * [all]. The audio clips live next to the JSON as `<id>.m4a`.
 */
class SentenceCardStore(private val dir: File) {
    init { dir.mkdirs() }

    fun clipFile(id: String): File = File(dir, "$id.m4a")

    fun put(card: SentenceCard) {
        val tmp = File(dir, "${card.id}.json.tmp")
        tmp.writeText(toJson(card).toString())
        val target = File(dir, "${card.id}.json")
        if (!tmp.renameTo(target)) { target.delete(); tmp.renameTo(target) }
    }

    fun get(id: String): SentenceCard? = runCatching { fromJson(JSONObject(File(dir, "$id.json").readText())) }.getOrNull()

    /** Newest first. Corrupt files are skipped, not deleted. */
    fun all(): List<SentenceCard> = (dir.listFiles { f -> f.name.endsWith(".json") } ?: emptyArray())
        .mapNotNull { f -> runCatching { fromJson(JSONObject(f.readText())) }.getOrNull() }
        .sortedByDescending { it.createdAtMs }

    fun delete(id: String) {
        File(dir, "$id.json").delete()
        clipFile(id).delete()
    }

    companion object {
        fun toJson(c: SentenceCard): JSONObject = JSONObject()
            .put("id", c.id).put("sentence", c.sentence).put("translation", c.translation ?: JSONObject.NULL)
            .put("mediaUrl", c.mediaUrl).put("mediaTitle", c.mediaTitle)
            .put("clipStartMs", c.clipStartMs).put("clipEndMs", c.clipEndMs)
            .put("audioClipPath", c.audioClipPath ?: JSONObject.NULL)
            .put("origin", c.origin.id).put("createdAtMs", c.createdAtMs)

        fun fromJson(o: JSONObject): SentenceCard = SentenceCard(
            id = o.getString("id"),
            sentence = o.getString("sentence"),
            translation = if (o.isNull("translation")) null else o.optString("translation").ifBlank { null },
            mediaUrl = o.getString("mediaUrl"),
            mediaTitle = o.optString("mediaTitle", "Video"),
            clipStartMs = o.getLong("clipStartMs"),
            clipEndMs = o.getLong("clipEndMs"),
            audioClipPath = if (o.isNull("audioClipPath")) null else o.optString("audioClipPath").ifBlank { null },
            origin = TranscriptOrigin.fromId(o.optString("origin")),
            createdAtMs = o.optLong("createdAtMs", 0L),
        )
    }
}
