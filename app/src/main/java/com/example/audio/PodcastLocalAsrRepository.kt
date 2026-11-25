package com.example.audio

import android.app.ActivityManager
import android.content.Context
import android.os.SystemClock
import com.example.data.resource.PublicLearningSourceFetch
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.withContext
import org.json.JSONArray
import org.json.JSONObject
import java.io.File
import java.security.MessageDigest

/** Explicit foreground-only work. Never called by playback, discovery, or queue assembly. */
class PodcastLocalAsrRepository(context: Context) {
    private val app = context.applicationContext
    private val root = File(app.filesDir, "podcast-local-asr").apply { mkdirs() }
    private val model get() = File(root, "small-q5_1.bin")
    val status = current.asStateFlow()
    val modelReady: Boolean get() = model.isFile && File(root, "model.sha256").readTextOrNull() == MODEL_SHA256
    fun installedModelFileOrNull(): File? = model.takeIf { modelReady }
    fun capacityError(): String? {
        val info = ActivityManager.MemoryInfo()
        (app.getSystemService(Context.ACTIVITY_SERVICE) as ActivityManager).getMemoryInfo(info)
        return if (!info.lowMemory && info.availMem >= 1_000_000_000L) {
            null
        } else {
            "Für Whisper Small ist derzeit nicht genug freier Arbeitsspeicher verfügbar"
        }
    }

    companion object {
        const val ENGINE_VERSION = "whisper.cpp-1.5.4-small-q5_1-de-v1"
        const val MODEL_DOWNLOAD_BYTES = 190_000_000L
        const val MODEL_LABEL_DE = "Whisper Small (mehrsprachig, Q5_1), ca. 190 MB Download"
        const val NOTICE_DE = "KI-generiertes Transkript (Whisper Small, lokal auf diesem Gerät). Kann Wörter, Namen oder Dialekt falsch verstehen. Nicht vom Anbieter geprüft."
        private const val MODEL_URL = "https://huggingface.co/ggerganov/whisper.cpp/resolve/main/ggml-small-q5_1.bin"
        private const val MODEL_SHA256 = "ae85e4a935d7a567bd102fe55afc16bb595bdb618e11b2fc7591bc08120411bb"
        private val job = Mutex()
        private val current = MutableStateFlow(LocalAsrStatus("IDLE"))
        fun cacheKey(audioUrl: String): String = digest("$ENGINE_VERSION\n$audioUrl".toByteArray())
        private fun digest(bytes: ByteArray) = MessageDigest.getInstance("SHA-256").digest(bytes).joinToString("") { "%02x".format(it) }
    }

    /** Only a separate user-confirmed model-download action should invoke this. No cellular auto-download. */
    suspend fun downloadModelExplicitly(): Result<Unit> = exclusive("MODEL_DOWNLOAD") {
        requireCapacity()
        if (!modelReady) {
            require(root.usableSpace >= 450_000_000L) { "Mindestens 450 MB freier Speicher für die Modellinstallation nötig" }
            val temp = File(root, "model.download")
            try {
                PublicLearningSourceFetch.download(MODEL_URL, temp, 210_000_000L, SystemClock.elapsedRealtime() + 300_000)
                val sha = MessageDigest.getInstance("SHA-256")
                temp.inputStream().use { input -> val buffer = ByteArray(8192); while (true) { val n = input.read(buffer); if (n < 0) break; sha.update(buffer, 0, n) } }
                val actual = sha.digest().joinToString("") { "%02x".format(it) }
                require(actual == MODEL_SHA256) { "Modellprüfung fehlgeschlagen; Download verworfen" }
                require(temp.renameTo(model)) { "Modell konnte nicht installiert werden" }
                File(root, "model.sha256").writeText(MODEL_SHA256)
            } finally { temp.delete() }
        }
    }

    /** Publisher first, then durable local cache; never starts ASR or downloads a model. */
    suspend fun loadAvailable(episode: PodcastEpisodeItem): Result<PublishedTranscript> {
        val publisher = PodcastTranscriptRepository.load(episode)
        if (publisher.isSuccess) return publisher
        return cached(episode)?.let { Result.success(it) } ?: publisher
    }

    fun cached(episode: PodcastEpisodeItem): PublishedTranscript? = runCatching {
        val file = File(root, "${cacheKey(episode.audioUrl)}.json")
        require(file.length() in 1L..1_500_000L)
        val json = JSONObject(file.readText())
        require(json.getString("engine") == ENGINE_VERSION && json.getString("audioUrl") == episode.audioUrl)
        val values = json.getJSONArray("cues")
        val cues = (0 until values.length()).map { i -> values.getJSONObject(i).let {
            PublishedTranscriptCue(it.getString("text"), it.getLong("startMs"), it.getLong("endMs"))
        } }
        require(cues.isNotEmpty() && cues.all { it.text.isNotBlank() && requireNotNull(it.startMs) >= 0 && requireNotNull(it.endMs) > requireNotNull(it.startMs) })
        PublishedTranscript(episode.sourceUrl ?: episode.audioUrl, cues, "AI_GENERATED", NOTICE_DE)
    }.getOrNull()

    /** Generate only after publisher transcript lookup fails; model installation requires separate user consent. */
    suspend fun createLocalTranscript(episode: PodcastEpisodeItem): Result<PublishedTranscript> = exclusive("PUBLISHER_CHECK", episode.audioUrl) {
        val published = PodcastTranscriptRepository.load(episode)
        if (published.isSuccess) return@exclusive published.getOrThrow()
        cached(episode)?.let { return@exclusive it }
        requireCapacity()
        require(modelReady) { "Bitte zuerst das ca. 190 MB große Whisper-Small-Modell ausdrücklich herunterladen" }
        require(root.usableSpace >= 100_000_000L) { "Mindestens 100 MB freier Speicher nötig" }
        val deadline = SystemClock.elapsedRealtime() + 300_000
        val audio = File(root, "foreground-audio.download")
        val recognizer = WhisperRecognizer(app, model)
        try {
            current.value = LocalAsrStatus("AUDIO_DOWNLOAD", episode.audioUrl)
            PublicLearningSourceFetch.download(episode.audioUrl, audio, 40_000_000L, deadline)
            current.value = LocalAsrStatus("DECODING", episode.audioUrl)
            val pcm = PodcastPcmDecoder.decode(audio, deadline)
            current.value = LocalAsrStatus("TRANSCRIBING", episode.audioUrl)
            require(recognizer.initialize()) { "Modell nicht ladbar oder Spracherkennung bereits belegt" }
            val remaining = (deadline - SystemClock.elapsedRealtime()).coerceAtMost(300_000)
            require(remaining > 0) { "Zeitlimit erreicht; bitte mit einer kürzeren Folge erneut versuchen" }
            val result = recognizer.transcribe(pcm, timeoutMs = remaining.toInt())
            require(SystemClock.elapsedRealtime() < deadline) { "Zeitlimit erreicht; kein unvollständiges Transkript gespeichert" }
            require(result.isSuccess && result.text.isNotBlank()) { result.error ?: "Kein verständlicher Text erkannt" }
            val cues = result.segments.map {
                require(it.start.isFinite() && it.end.isFinite() && it.start >= 0 && it.end > it.start && it.end <= 601)
                PublishedTranscriptCue(it.text.trim(), (it.start * 1000).toLong(), (it.end * 1000).toLong())
            }.filter { it.text.isNotBlank() }
            require(cues.isNotEmpty()) { "Keine zeitlich zugeordneten Textabschnitte erkannt" }
            val transcript = PublishedTranscript(episode.sourceUrl ?: episode.audioUrl, cues, "AI_GENERATED", NOTICE_DE)
            val json = JSONObject().put("engine", ENGINE_VERSION).put("audioUrl", episode.audioUrl).put("cues", JSONArray().apply {
                cues.forEach { put(JSONObject().put("text", it.text).put("startMs", it.startMs).put("endMs", it.endMs)) }
            })
            val temp = File(root, "transcript.tmp")
            temp.writeText(json.toString())
            require(temp.length() <= 1_500_000 && temp.renameTo(File(root, "${cacheKey(episode.audioUrl)}.json"))) { "Transkript konnte nicht gespeichert werden" }
            root.listFiles()?.filter { it.extension == "json" }?.sortedByDescending { it.lastModified() }?.drop(20)?.forEach { it.delete() }
            transcript
        } finally { recognizer.release(); audio.delete(); File(root, "transcript.tmp").delete() }
    }

    private fun requireCapacity() {
        val error = capacityError()
        require(error == null) { error.orEmpty() }
    }
    private suspend fun <T> exclusive(phase: String, audioUrl: String? = null, action: suspend () -> T): Result<T> {
        if (!job.tryLock()) return Result.failure(IllegalStateException("Eine lokale Transkription oder ein Modelldownload läuft bereits"))
        return try {
            current.value = LocalAsrStatus(phase, audioUrl)
            val value = withContext(Dispatchers.IO) { action() }
            current.value = LocalAsrStatus("READY", audioUrl)
            Result.success(value)
        } catch (cancelled: CancellationException) { current.value = LocalAsrStatus("CANCELLED", audioUrl); throw cancelled }
        catch (error: Exception) { current.value = LocalAsrStatus("FAILED", audioUrl, error.message); Result.failure(error) }
        finally { job.unlock() }
    }
    private fun File.readTextOrNull(): String? = runCatching { readText() }.getOrNull()
}

data class LocalAsrStatus(val phase: String, val audioUrl: String? = null, val errorDe: String? = null)
