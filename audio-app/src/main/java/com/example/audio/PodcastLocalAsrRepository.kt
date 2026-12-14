package com.example.audio

import android.app.ActivityManager
import android.content.Context
import android.net.ConnectivityManager
import android.net.NetworkCapabilities
import com.example.data.resource.PublicLearningSourceFetch
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import kotlinx.coroutines.withContext
import java.io.File
import java.security.MessageDigest

/**
 * BA-05: a download counts as audio only when its first bytes are a known audio/container signature. An HTML consent
 * or captcha page served as 200 must not be marked as a finished download.
 */
object AudioDownloadCheck {
    fun looksLikeAudio(head: ByteArray): Boolean {
        if (head.size < 4) return false
        fun at(i: Int, text: String) = head.size >= i + text.length && text.indices.all { head[i + it] == text[it].code.toByte() }
        val b0 = head[0].toInt() and 0xFF
        val b1 = head[1].toInt() and 0xFF
        return at(0, "ID3") || at(0, "OggS") || at(0, "RIFF") || at(0, "fLaC") || at(0, "#!AMR") ||
            at(4, "ftyp") || at(0, "FORM") ||
            (b0 == 0x1A && b1 == 0x45 && (head[2].toInt() and 0xFF) == 0xDF && (head[3].toInt() and 0xFF) == 0xA3) ||
            (b0 == 0xFF && (b1 and 0xE0) == 0xE0) // MPEG audio / ADTS frame sync
    }

    fun looksLikeAudio(file: File): Boolean = runCatching {
        file.inputStream().use { input ->
            val head = ByteArray(16)
            val n = input.read(head)
            n >= 4 && looksLikeAudio(head.copyOf(n))
        }
    }.getOrDefault(false)

    /** Decoder messages that mean "this file is not usable audio" (not an ASR or model problem). */
    fun isUnusableAudioError(error: Throwable): Boolean =
        error.message in setOf("Keine unterstützte Audiospur", "Audiodauer nicht überprüfbar")
}

/** Explicit foreground-only work. Never called by playback, discovery, or queue assembly. */
class PodcastLocalAsrRepository(context: Context) {
    private val app = context.applicationContext
    private val root = File(app.filesDir, "podcast-local-asr").apply { mkdirs() }
    private val model get() = File(root, "small-q5_1.bin")
    private val cache = TranscriptCache(root, ENGINE_VERSION)
    private val progress = TranscriptProgressStore(root, ENGINE_VERSION)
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
        fun permitsModelDownload(wifi: Boolean, unmetered: Boolean): Boolean = wifi && unmetered
        const val MODEL_LABEL_DE = "Whisper Small (mehrsprachig, Q5_1), ca. 190 MB Download"
        const val NOTICE_DE = "KI-generiertes Transkript (Whisper Small, lokal auf diesem Gerät). Kann Wörter, Namen oder Dialekt falsch verstehen. Nicht vom Anbieter geprüft."
        private const val MODEL_URL = "https://huggingface.co/ggerganov/whisper.cpp/resolve/main/ggml-small-q5_1.bin"
        private const val MODEL_SHA256 = "ae85e4a935d7a567bd102fe55afc16bb595bdb618e11b2fc7591bc08120411bb"
        private val job = Mutex()
        private val current = MutableStateFlow(LocalAsrStatus("IDLE"))
        fun cacheKey(audioUrl: String): String = TranscriptCache.keyFor(ENGINE_VERSION, audioUrl)
    }

    /** Only a separate user-confirmed model-download action should invoke this. No cellular auto-download. */
    suspend fun downloadModelExplicitly(): Result<Unit> = exclusive("MODEL_DOWNLOAD") {
        requireCapacity()
        if (!modelReady) {
            val connectivity = app.getSystemService(ConnectivityManager::class.java)
            val network = connectivity?.activeNetwork?.let { connectivity.getNetworkCapabilities(it) }
            require(permitsModelDownload(
                wifi = network?.hasTransport(NetworkCapabilities.TRANSPORT_WIFI) == true,
                unmetered = network?.hasCapability(NetworkCapabilities.NET_CAPABILITY_NOT_METERED) == true
            )) { "Das Sprachmodell wird nur über nicht getaktetes WLAN geladen." }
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

    /** A finished machine transcript from this device (LRU-touched), always labelled AI_GENERATED. */
    fun cached(episode: PodcastEpisodeItem): PublishedTranscript? =
        cache.get(episode.audioUrl)?.let { PublishedTranscript(episode.sourceUrl ?: episode.audioUrl, it, "AI_GENERATED", NOTICE_DE) }

    /** Fraction (0..1) of an interrupted transcription that is already done and will be resumed, else null. */
    fun resumableFraction(audioUrl: String): Float? = progress.load(audioUrl)?.fraction?.takeIf { it > 0f }

    /** Throws away interrupted work (partial text and the downloaded audio) for [audioUrl]. */
    fun discardPartial(audioUrl: String) {
        progress.clear(audioUrl)
        audioFile(audioUrl).delete(); audioDoneMarker(audioUrl).delete()
    }

    /** Explicit cancel only. Wait for the transcript writer to leave its critical section. */
    suspend fun discardInterruptedTranscript(audioUrl: String) = withContext(Dispatchers.IO) {
        job.withLock { discardPartial(audioUrl) }
    }

    private fun audioFile(audioUrl: String) = File(root, "${cacheKey(audioUrl)}.audio")
    private fun audioDoneMarker(audioUrl: String) = File(root, "${cacheKey(audioUrl)}.audio.done")

    /**
     * Generate only after publisher transcript lookup fails; model installation requires separate user consent.
     * Resumable (8 Dec 2026): the audio download continues with Range requests, and the text produced so far is
     * saved after every ~2 minute chunk, so a restart picks up at the next unfinished chunk. Interrupted work
     * (audio + partial text) is kept until the transcript is finished or [discardPartial] is called; only
     * one episode's leftovers are ever kept.
     */
    suspend fun createLocalTranscript(episode: PodcastEpisodeItem): Result<PublishedTranscript> = exclusive("PUBLISHER_CHECK", episode.audioUrl) {
        val published = PodcastTranscriptRepository.load(episode)
        if (published.isSuccess) return@exclusive published.getOrThrow()
        cached(episode)?.let { return@exclusive it }
        requireCapacity()
        require(modelReady) { "Bitte zuerst das ca. 190 MB große Whisper-Small-Modell ausdrücklich herunterladen" }
        require(root.usableSpace >= 100_000_000L) { "Mindestens 100 MB freier Speicher nötig" }
        require(maxAudioBytes > 0) { "Nicht genug freier Speicher für den Audio-Download" }
        val url = episode.audioUrl
        progress.clearAllExcept(url)
        root.listFiles { f -> (f.name.endsWith(".audio") || f.name.endsWith(".audio.done")) && !f.name.startsWith(cacheKey(url)) }
            ?.forEach { it.delete() }
        val audio = audioFile(url)
        val recognizer = WhisperRecognizer(app, model)
        var finished = false
        try {
            if (!audioDoneMarker(url).isFile) {
                current.value = LocalAsrStatus("AUDIO_DOWNLOAD", url)
                PublicLearningSourceFetch.downloadResumable(url, audio, maxAudioBytes, Long.MAX_VALUE)
                if (!AudioDownloadCheck.looksLikeAudio(audio)) {
                    // BA-05: never mark a non-audio body (HTML consent page, error page) as downloaded.
                    discardPartial(url)
                    error("Der Download ist keine Audiodatei. Bitte später erneut versuchen.")
                }
                audioDoneMarker(url).writeText("1")
            }
            current.value = LocalAsrStatus("DECODING", url)
            require(recognizer.initialize()) { "Modell nicht ladbar oder Spracherkennung bereits belegt" }
            val resume = progress.load(url)
            val cues = resume?.cues.orEmpty().toMutableList()
            val resumeSamples = resume?.doneSamples ?: 0L
            var recognizedText = cues.isNotEmpty()
            current.value = LocalAsrStatus("TRANSCRIBING", url, progress = resume?.fraction ?: 0f)
            val decodedDurationMs = try { PodcastPcmDecoder.decodeChunks(audio) { chunk, totalDurationMs ->
                val chunkEndSample = chunk.startSample + chunk.samples.size
                if (chunkEndSample <= resumeSamples) return@decodeChunks
                val fraction = (chunkEndSample * 1_000.0 / 16_000.0 / totalDurationMs)
                    .toFloat()
                    .coerceIn(0f, 1f)
                val result = recognizer.transcribe(chunk.samples, timeoutMs = 300_000)
                require(result.isSuccess) { result.error ?: "Whisper-Transkription fehlgeschlagen" }
                recognizedText = recognizedText || result.text.isNotBlank()
                offsetTranscriptionSegments(result.segments, chunk.startSample).forEach {
                    require(it.start.isFinite() && it.end.isFinite() && it.start >= 0 && it.end > it.start)
                    if (it.text.isNotBlank()) cues += PublishedTranscriptCue(it.text.trim(), (it.start * 1000).toLong(), (it.end * 1000).toLong())
                }
                progress.save(url, TranscriptPartial(chunkEndSample, fraction, cues.toList()))
                current.value = LocalAsrStatus("TRANSCRIBING", url, progress = fraction)
            } } catch (error: Exception) {
                // BA-05: an undecodable file must not stay marked as downloaded, or every retry fails the same way.
                if (AudioDownloadCheck.isUnusableAudioError(error)) discardPartial(url)
                throw error
            }
            require(recognizedText) { "Kein verständlicher Text erkannt" }
            val durationMs = decodedDurationMs + 1_000L
            require(cues.isNotEmpty() && cues.all { requireNotNull(it.endMs) <= durationMs }) { "Keine zeitlich zugeordneten Textabschnitte erkannt" }
            require(cache.put(url, cues)) { "Das hat gerade nicht geklappt. Versuch es gleich nochmal." }
            finished = true
            PublishedTranscript(episode.sourceUrl ?: url, cues, "AI_GENERATED", NOTICE_DE)
        } finally {
            recognizer.release()
            // Interrupted (cancel, constraint loss, error): keep audio + partial text for the next try.
            if (finished) discardPartial(url)
        }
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
