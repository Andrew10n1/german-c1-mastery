package com.example.audio

import android.app.ActivityManager
import android.content.Context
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
    private val maxAudioBytes get() = (root.usableSpace - 100_000_000L).coerceAtLeast(0)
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
        private const val MAX_TRANSCRIPT_CACHE_BYTES = 10_000_000L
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
            // Resumable (8 Dec 2026): the partial file survives a dropped connection, a cancel or an app
            // restart and the next tap continues with a Range request. It is deleted only when the
            // finished file fails the checksum (corrupt) or after a successful install.
            val temp = File(root, "model.download")
            // No fixed wall-clock deadline: a ~190 MB file on a slow link used to hit the old
            // 5-minute cap and fail halfway. The size cap (210 MB) and the client's 20 s read
            // timeout (a stalled connection fails fast) still bound each attempt.
            PublicLearningSourceFetch.downloadResumable(MODEL_URL, temp, 210_000_000L, Long.MAX_VALUE)
            val sha = MessageDigest.getInstance("SHA-256")
            temp.inputStream().use { input -> val buffer = ByteArray(8192); while (true) { val n = input.read(buffer); if (n < 0) break; sha.update(buffer, 0, n) } }
            val actual = sha.digest().joinToString("") { "%02x".format(it) }
            if (actual != MODEL_SHA256) {
                temp.delete()
                throw IllegalArgumentException("Modellprüfung fehlgeschlagen; Download verworfen")
            }
            require(temp.renameTo(model)) { "Modell konnte nicht installiert werden" }
            File(root, "model.sha256").writeText(MODEL_SHA256)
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
        require(file.length() in 1L..MAX_TRANSCRIPT_CACHE_BYTES)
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
        require(maxAudioBytes > 0) { "Nicht genug freier Speicher für den Audio-Download" }
        val audio = File(root, "foreground-audio.download")
        val recognizer = WhisperRecognizer(app, model)
        try {
            current.value = LocalAsrStatus("AUDIO_DOWNLOAD", episode.audioUrl)
            PublicLearningSourceFetch.download(episode.audioUrl, audio, maxAudioBytes, Long.MAX_VALUE)
            current.value = LocalAsrStatus("DECODING", episode.audioUrl)
            require(recognizer.initialize()) { "Modell nicht ladbar oder Spracherkennung bereits belegt" }
            val segments = mutableListOf<TranscriptionSegment>()
            var recognizedText = false
            current.value = LocalAsrStatus("TRANSCRIBING", episode.audioUrl, progress = 0f)
            val decodedDurationMs = PodcastPcmDecoder.decodeChunks(audio) { chunk, totalDurationMs ->
                val chunkEndSample = chunk.startSample + chunk.samples.size
                val progress = (chunkEndSample * 1_000.0 / 16_000.0 / totalDurationMs)
                    .toFloat()
                    .coerceIn(0f, 1f)
                val result = recognizer.transcribe(chunk.samples, timeoutMs = 300_000)
                require(result.isSuccess) { result.error ?: "Whisper-Transkription fehlgeschlagen" }
                recognizedText = recognizedText || result.text.isNotBlank()
                segments += offsetTranscriptionSegments(result.segments, chunk.startSample)
                current.value = LocalAsrStatus("TRANSCRIBING", episode.audioUrl, progress = progress)
            }
            require(recognizedText) { "Kein verständlicher Text erkannt" }
            val durationSeconds = decodedDurationMs / 1_000.0
            val cues = segments.map {
                require(
                    it.start.isFinite() && it.end.isFinite() &&
                        it.start >= 0 && it.end > it.start && it.end <= durationSeconds + 1
                )
                PublishedTranscriptCue(it.text.trim(), (it.start * 1000).toLong(), (it.end * 1000).toLong())
            }.filter { it.text.isNotBlank() }
            require(cues.isNotEmpty()) { "Keine zeitlich zugeordneten Textabschnitte erkannt" }
            val transcript = PublishedTranscript(episode.sourceUrl ?: episode.audioUrl, cues, "AI_GENERATED", NOTICE_DE)
            val json = JSONObject().put("engine", ENGINE_VERSION).put("audioUrl", episode.audioUrl).put("cues", JSONArray().apply {
                cues.forEach { put(JSONObject().put("text", it.text).put("startMs", it.startMs).put("endMs", it.endMs)) }
            })
            val temp = File(root, "transcript.tmp")
            temp.writeText(json.toString())
            require(
                temp.length() <= MAX_TRANSCRIPT_CACHE_BYTES &&
                    temp.renameTo(File(root, "${cacheKey(episode.audioUrl)}.json"))
            ) { "Das hat gerade nicht geklappt. Versuch es gleich nochmal." }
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

data class LocalAsrStatus(
    val phase: String,
    val audioUrl: String? = null,
    val errorDe: String? = null,
    val progress: Float? = null
)

fun offsetTranscriptionSegments(
    segments: List<TranscriptionSegment>,
    startSample: Long
): List<TranscriptionSegment> {
    require(startSample >= 0)
    val offsetSeconds = startSample.toDouble() / WHISPER_SAMPLE_RATE
    return segments.map { segment ->
        segment.copy(
            start = segment.start + offsetSeconds,
            end = segment.end + offsetSeconds
        )
    }
}
