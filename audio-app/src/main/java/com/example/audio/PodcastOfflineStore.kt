package com.example.audio

import android.content.Context
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ensureActive
import kotlinx.coroutines.withContext
import org.json.JSONObject
import java.io.File
import java.io.IOException
import java.net.HttpURLConnection
import java.net.URL
import java.security.MessageDigest
import kotlin.coroutines.coroutineContext

/**
 * "Für unterwegs" (10 Dec 2026, item 10, lane S): learner-facing offline copies of podcast
 * episodes. A download only ever starts from the learner's explicit tap in PodcastsScreen
 * (the worker is Wi-Fi-constrained), playback prefers the local file, and delete frees the
 * space. Kept separate from [PodcastLocalAsrRepository] on purpose: the ASR cache is an
 * internal byproduct of transcription with its own lifecycle (partial files get discarded);
 * these files belong to the learner until they delete them.
 */
class PodcastOfflineStore(context: Context) {

    data class OfflineEpisode(
        val key: String,
        val audioUrl: String,
        val title: String,
        val sourceName: String,
        val bytes: Long,
        val downloadedAtEpochSec: Long
    ) {
        fun toJson(): JSONObject = JSONObject()
            .put("audioUrl", audioUrl)
            .put("title", title)
            .put("sourceName", sourceName)
            .put("bytes", bytes)
            .put("downloadedAt", downloadedAtEpochSec)

        companion object {
            fun parse(key: String, json: JSONObject): OfflineEpisode? = runCatching {
                OfflineEpisode(
                    key = key,
                    audioUrl = json.getString("audioUrl"),
                    title = json.optString("title"),
                    sourceName = json.optString("sourceName"),
                    bytes = json.getLong("bytes"),
                    downloadedAtEpochSec = json.optLong("downloadedAt")
                )
            }.getOrNull()
        }
    }

    private val app = context.applicationContext
    private val root = File(app.filesDir, "podcast-offline")

    private fun audioFile(key: String) = File(root, "$key.audio")
    private fun partFile(key: String) = File(root, "$key.part")
    private fun metaFile(key: String) = File(root, "$key.json")

    /** The finished local copy for [audioUrl], or null when nothing usable is stored. */
    fun fileFor(audioUrl: String): File? {
        val key = keyFor(audioUrl)
        val file = audioFile(key)
        // A file whose meta is missing or whose head is not audio is debris (killed mid-write
        // before atomic rename, or a served HTML page): treat it as not downloaded, never play it.
        return if (file.isFile && metaFile(key).isFile && AudioDownloadCheck.looksLikeAudio(file)) file else null
    }

    fun infoFor(audioUrl: String): OfflineEpisode? {
        val key = keyFor(audioUrl)
        if (fileFor(audioUrl) == null) return null
        return runCatching { OfflineEpisode.parse(key, JSONObject(metaFile(key).readText())) }.getOrNull()
    }

    fun list(): List<OfflineEpisode> {
        val dir = root.listFiles() ?: return emptyList()
        return dir.filter { it.name.endsWith(".json") }.mapNotNull { meta ->
            val key = meta.name.removeSuffix(".json")
            runCatching { OfflineEpisode.parse(key, JSONObject(meta.readText())) }.getOrNull()
                ?.takeIf { audioFile(key).isFile }
        }.sortedByDescending { it.downloadedAtEpochSec }
    }

    fun delete(audioUrl: String): Boolean {
        val key = keyFor(audioUrl)
        val a = audioFile(key).delete()
        partFile(key).delete()
        val m = metaFile(key).delete()
        return a || m
    }

    /** Total bytes held for offline listening (for the card's honest size line). */
    fun totalBytes(): Long = (root.listFiles()?.filter { it.name.endsWith(".audio") }?.sumOf { it.length() }) ?: 0L

    /**
     * Streams the episode to disk. Writes go to a .part file and are renamed only after the
     * audio check passes, so a killed run never leaves a half file that [fileFor] would serve.
     */
    suspend fun download(
        audioUrl: String,
        title: String,
        sourceName: String,
        onProgress: suspend (downloadedBytes: Long) -> Unit = {}
    ): Result<OfflineEpisode> = withContext(Dispatchers.IO) {
        val key = keyFor(audioUrl)
        runCatching {
            root.mkdirs()
            val connection = (URL(audioUrl).openConnection() as HttpURLConnection).apply {
                connectTimeout = 15_000
                readTimeout = 30_000
                instanceFollowRedirects = true
            }
            try {
                connection.connect()
                if (connection.responseCode !in 200..299) {
                    throw IOException("HTTP ${connection.responseCode}")
                }
                val part = partFile(key)
                var total = 0L
                connection.inputStream.use { input ->
                    part.outputStream().use { output ->
                        val buffer = ByteArray(64 * 1024)
                        while (true) {
                            coroutineContext.ensureActive()
                            val read = input.read(buffer)
                            if (read < 0) break
                            total += read
                            if (total > MAX_EPISODE_BYTES) throw IOException("too large")
                            output.write(buffer, 0, read)
                            onProgress(total)
                        }
                    }
                }
                if (!AudioDownloadCheck.looksLikeAudio(part)) {
                    part.delete()
                    throw IOException("not audio")
                }
                val target = audioFile(key)
                target.delete()
                if (!part.renameTo(target)) throw IOException("rename failed")
                val episode = OfflineEpisode(
                    key = key,
                    audioUrl = audioUrl,
                    title = title,
                    sourceName = sourceName,
                    bytes = total,
                    downloadedAtEpochSec = System.currentTimeMillis() / 1000L
                )
                metaFile(key).writeText(episode.toJson().toString())
                episode
            } finally {
                connection.disconnect()
                partFile(key).delete()
            }
        }.onFailure { partFile(key).delete() }
    }

    companion object {
        /** Hard cap while streaming; a longer episode is refused instead of filling the phone. */
        const val MAX_EPISODE_BYTES = 512L * 1024L * 1024L

        fun keyFor(audioUrl: String): String {
            val digest = MessageDigest.getInstance("SHA-256").digest(audioUrl.toByteArray(Charsets.UTF_8))
            return digest.joinToString("") { "%02x".format(it) }.take(32)
        }
    }
}
