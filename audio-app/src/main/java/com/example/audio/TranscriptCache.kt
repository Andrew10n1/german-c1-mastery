package com.example.audio

import org.json.JSONArray
import org.json.JSONObject
import java.io.File
import java.security.MessageDigest
import java.util.UUID

/**
 * Durable on-device store for finished machine transcripts (8 Dec 2026).
 *
 * Keyed by episode audio URL + [engineVersion] (a new Whisper model/engine never reuses old text). One
 * `<key>.json` file per transcript, written atomically (temp file, then rename), bounded in total size
 * with least-recently-used eviction: [get] refreshes the file's timestamp, [put] evicts the oldest
 * entries until the total is within [maxTotalBytes]. No Android types, so it is plain-JVM testable.
 *
 * It stores only cues. Provenance ("AI_GENERATED") and the honest notice are attached by the caller
 * when it builds the [PublishedTranscript]; nothing read from here is ever presented as publisher text.
 */
class TranscriptCache(
    private val dir: File,
    private val engineVersion: String,
    private val maxTotalBytes: Long = DEFAULT_MAX_TOTAL_BYTES,
    private val maxEntryBytes: Long = DEFAULT_MAX_ENTRY_BYTES,
    private val clock: () -> Long = System::currentTimeMillis
) {
    init { dir.mkdirs() }

    fun key(audioUrl: String): String = keyFor(engineVersion, audioUrl)

    private fun file(audioUrl: String) = File(dir, "${key(audioUrl)}.json")

    fun contains(audioUrl: String): Boolean = get(audioUrl, touch = false) != null

    /** Cues for [audioUrl], or null when absent, corrupt, from another engine or for another URL. */
    fun get(audioUrl: String, touch: Boolean = true): List<PublishedTranscriptCue>? {
        val f = file(audioUrl)
        val cues = runCatching {
            require(f.length() in 1L..maxEntryBytes)
            val json = JSONObject(f.readText())
            require(json.getString("engine") == engineVersion && json.getString("audioUrl") == audioUrl)
            val values = json.getJSONArray("cues")
            (0 until values.length()).map { i ->
                values.getJSONObject(i).let { PublishedTranscriptCue(it.getString("text"), it.getLong("startMs"), it.getLong("endMs")) }
            }.also { list ->
                require(list.isNotEmpty() && list.all {
                    it.text.isNotBlank() && requireNotNull(it.startMs) >= 0 && requireNotNull(it.endMs) > requireNotNull(it.startMs)
                })
            }
        }.getOrNull()
        if (cues != null && touch) f.setLastModified(clock())
        return cues
    }

    /** Stores [cues]; false when empty or larger than the per-entry bound. Older entries are evicted as needed. */
    fun put(audioUrl: String, cues: List<PublishedTranscriptCue>): Boolean {
        if (cues.isEmpty()) return false
        val json = JSONObject().put("engine", engineVersion).put("audioUrl", audioUrl).put("cues", JSONArray().apply {
            cues.forEach { put(JSONObject().put("text", it.text).put("startMs", it.startMs).put("endMs", it.endMs)) }
        }).toString()
        if (json.toByteArray().size > maxEntryBytes) return false
        val target = file(audioUrl)
        val temp = File(dir, "${UUID.randomUUID()}.tmp")
        return try {
            temp.writeText(json)
            if (!temp.renameTo(target)) {
                target.delete()
                if (!temp.renameTo(target)) return false
            }
            target.setLastModified(clock())
            evict(keep = target)
            true
        } finally { temp.delete() }
    }

    fun remove(audioUrl: String) { file(audioUrl).delete() }

    fun totalBytes(): Long = entries().sumOf { it.length() }

    fun entryCount(): Int = entries().size

    /** Drops least-recently-used entries until the total fits; [keep] (the entry just written) goes last. */
    fun evict(keep: File? = null) {
        dir.listFiles { f -> f.extension == "tmp" && clock() - f.lastModified() > STALE_TMP_MS }?.forEach { it.delete() }
        val all = entries().sortedBy { if (it == keep) Long.MAX_VALUE else it.lastModified() }.toMutableList()
        var total = all.sumOf { it.length() }
        while (total > maxTotalBytes && all.size > (if (keep != null && keep in all) 1 else 0)) {
            val oldest = all.removeAt(0)
            total -= oldest.length()
            oldest.delete()
        }
    }

    private fun entries(): List<File> = dir.listFiles { f -> f.isFile && f.extension == "json" }?.toList().orEmpty()

    companion object {
        const val DEFAULT_MAX_TOTAL_BYTES = 20_000_000L
        const val DEFAULT_MAX_ENTRY_BYTES = 10_000_000L
        private const val STALE_TMP_MS = 3_600_000L

        fun keyFor(engineVersion: String, audioUrl: String): String =
            MessageDigest.getInstance("SHA-256").digest("$engineVersion\n$audioUrl".toByteArray())
                .joinToString("") { "%02x".format(it) }
    }
}

/**
 * Persisted progress of one in-flight transcription so it survives backgrounding, process death and
 * a worker restart. Chunks are fixed-size and decoded in order, so [doneSamples] marks the first sample
 * not yet transcribed; [cues] holds the text produced so far (offsets already applied).
 */
data class TranscriptPartial(val doneSamples: Long, val fraction: Float, val cues: List<PublishedTranscriptCue>)

class TranscriptProgressStore(private val dir: File, private val engineVersion: String) {
    init { dir.mkdirs() }

    private fun file(audioUrl: String) = File(dir, "${TranscriptCache.keyFor(engineVersion, audioUrl)}.partial")

    fun load(audioUrl: String): TranscriptPartial? = runCatching {
        val json = JSONObject(file(audioUrl).readText())
        require(json.getString("engine") == engineVersion && json.getString("audioUrl") == audioUrl)
        val values = json.getJSONArray("cues")
        TranscriptPartial(
            json.getLong("doneSamples"),
            json.getDouble("fraction").toFloat().coerceIn(0f, 1f),
            (0 until values.length()).map { i ->
                values.getJSONObject(i).let { PublishedTranscriptCue(it.getString("text"), it.getLong("startMs"), it.getLong("endMs")) }
            }
        ).also { require(it.doneSamples >= 0) }
    }.getOrNull()

    fun save(audioUrl: String, partial: TranscriptPartial): Boolean {
        val json = JSONObject().put("engine", engineVersion).put("audioUrl", audioUrl)
            .put("doneSamples", partial.doneSamples).put("fraction", partial.fraction.toDouble())
            .put("cues", JSONArray().apply {
                partial.cues.forEach { put(JSONObject().put("text", it.text).put("startMs", it.startMs).put("endMs", it.endMs)) }
            }).toString()
        val temp = File(dir, "${UUID.randomUUID()}.tmp")
        return try {
            temp.writeText(json)
            val target = file(audioUrl)
            temp.renameTo(target) || (target.delete() && temp.renameTo(target))
        } finally { temp.delete() }
    }

    fun clear(audioUrl: String) { file(audioUrl).delete() }

    /** Removes partial files of every other episode (one job at a time keeps disk use bounded). */
    fun clearAllExcept(audioUrl: String?) {
        val keep = audioUrl?.let { file(it).name }
        dir.listFiles { f -> f.extension == "partial" && f.name != keep }?.forEach { it.delete() }
    }
}

/**
 * Whether a transcript may feed the rule-based exercise extractor and the question generator.
 * Machine transcripts (Whisper, "AI_GENERATED") never do: recognition errors must not become answers.
 */
fun PublishedTranscript.feedsExercises(): Boolean = provenance != "AI_GENERATED"
