package com.example.audio

import android.content.Context
import android.media.AudioAttributes
import android.media.MediaPlayer
import android.media.PlaybackParams
import android.util.Log
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.Stable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.platform.LocalContext
import com.example.domain.model.PersonalizedExercise
import com.example.ai.GeminiApiClient
import com.example.ai.GeminiSpeechTurn
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.TimeoutCancellationException
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import kotlinx.coroutines.withTimeout
import java.io.File
import java.security.MessageDigest

private const val TAG = "HybridC1Audio"

@Stable
class HybridC1AudioController(
    private val context: Context,
    private val scope: CoroutineScope
) {
    var isPlaying by mutableStateOf(false)
        private set
    var isLoading by mutableStateOf(false)
        private set
    var isPodcastStream by mutableStateOf(false)
        private set
    var activeKey by mutableStateOf<String?>(null)
        private set
    var engineBadge by mutableStateOf("Gemini 3.8 Studio Audio")
        private set
    var playbackSpeed by mutableFloatStateOf(1.05f)
        private set
    var positionMs by mutableIntStateOf(0)
        private set
    var durationMs by mutableIntStateOf(0)
        private set
    var errorMessage by mutableStateOf<String?>(null)
        private set

    /** Current audio session id for the platform Visualizer meter, 0 when idle. */
    var audioSessionId by mutableIntStateOf(0)
        private set

    private var mediaPlayer: MediaPlayer? = null
    private var activeJob: Job? = null
    private var progressJob: Job? = null
    private var pendingSeekMs: Int? = null

    private val cacheDir: File by lazy {
        File(context.cacheDir, "gemini_studio_wav").apply { mkdirs() }
    }

    fun playDialogueScene(
        exercise: PersonalizedExercise,
        speed: Float = playbackSpeed
    ) {
        val key = "dlg_${exercise.id}"
        if (isPlaying && activeKey == key) {
            stop()
            return
        }
        playbackSpeed = speed
        activeJob?.cancel()
        errorMessage = null
        activeJob = scope.launch {
            isLoading = true
            isPodcastStream = false
            activeKey = key
            engineBadge = "Gemini 3.8 Studio · Mehrsprecher"
            try {
                val wavFile = getOrGenerateMultiSpeakerWav(exercise)
                playLocalWavFile(wavFile, speed)
            } catch (timeout: TimeoutCancellationException) {
                // A withTimeout expiry is a failure, not a user cancellation:
                // surface it honestly instead of ending silently (same
                // branch order as GeminiAIProvider / SentenceTranslation).
                Log.e(TAG, "Dialogue audio generation timed out", timeout)
                isPlaying = false
                errorMessage = "Studio-Audio hat zu lange gedauert. Verbindung prüfen und erneut versuchen."
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                Log.e(TAG, "Dialogue audio generation failed", e)
                isPlaying = false
                errorMessage = "Studio-Audio nicht erreichbar (${e.localizedMessage ?: "Netzwerk oder Gemini API-Key prüfen"}). Öffnen Sie unten das Transkript oder streamen Sie einen Echt-Podcast."
            } finally {
                isLoading = false
            }
        }
    }

    fun speakPhrase(
        phrase: String,
        speed: Float = 1.0f,
        voice: String? = null
    ) {
        val trimmed = phrase.trim()
        if (trimmed.isEmpty()) return
        val key = "phr_${sha256(trimmed).take(12)}"
        if (isPlaying && activeKey == key) {
            stop()
            return
        }
        playbackSpeed = speed
        activeJob?.cancel()
        errorMessage = null
        activeJob = scope.launch {
            isLoading = true
            isPodcastStream = false
            activeKey = key
            engineBadge = "Gemini 3.8 Studio · Einzelstimme"
            try {
                val wavFile = getOrGenerateSingleVoiceWav(trimmed, voice)
                playLocalWavFile(wavFile, speed)
            } catch (timeout: TimeoutCancellationException) {
                // A withTimeout expiry is a failure, not a user cancellation:
                // surface it honestly instead of ending silently (same
                // branch order as GeminiAIProvider / SentenceTranslation).
                Log.e(TAG, "Phrase audio generation timed out", timeout)
                isPlaying = false
                errorMessage = "Studio-Audio hat zu lange gedauert. Verbindung prüfen und erneut versuchen."
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                Log.e(TAG, "Phrase audio generation failed", e)
                isPlaying = false
                errorMessage = "Studio-Audio gerade nicht verfügbar (${e.localizedMessage ?: "Verbindung prüfen"})."
            } finally {
                isLoading = false
            }
        }
    }

    /**
     * Play a mission's (AI-fictional) transcript as synthesized speech.
     * This is never authentic radio audio — caller labels it as KI-generiert.
     */
    fun speakMissionTranscript(transcript: String, missionId: String, speed: Float = playbackSpeed) {
        val trimmed = transcript.trim()
        if (trimmed.isEmpty()) return
        // Chunk very long transcripts so a single TTS request stays within limits.
        val chunks = trimmed.chunked(900)
        val key = "mis_${sha256(missionId + "_" + chunks.hashCode().toString())}"
        if (isPlaying && activeKey == key) {
            stop()
            return
        }
        activeJob?.cancel()
        errorMessage = null
        activeJob = scope.launch {
            isLoading = true
            isPodcastStream = false
            activeKey = key
            engineBadge = "KI-Stimme · fiktives Hörbeispiel"
            try {
                val files = chunks.map { getOrGenerateSingleVoiceWav(it) }
                playLocalWavSequence(files, speed)
            } catch (timeout: TimeoutCancellationException) {
                // A withTimeout expiry is a failure, not a user cancellation:
                // surface it honestly instead of ending silently (same
                // branch order as GeminiAIProvider / SentenceTranslation).
                Log.e(TAG, "Mission transcript audio generation timed out", timeout)
                isPlaying = false
                errorMessage = "KI-Stimme hat zu lange gedauert. Verbindung prüfen und erneut versuchen."
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                Log.e(TAG, "Mission transcript audio generation failed", e)
                isPlaying = false
                errorMessage = "KI-Stimme nicht verfügbar (${e.localizedMessage ?: "Netzwerk oder API-Key prüfen"})."
            } finally {
                isLoading = false
            }
        }
    }

    /** Play several local WAV files back-to-back from the beginning. */
    private fun playLocalWavSequence(files: List<File>, speed: Float) {
        if (files.isEmpty()) return
        if (files.size == 1) {
            playLocalWavFile(files.first(), speed)
            return
        }
        var index = 0
        fun playNext() {
            val file = files[index]
            val player = MediaPlayer().apply {
                setAudioAttributes(
                    AudioAttributes.Builder()
                        .setContentType(AudioAttributes.CONTENT_TYPE_SPEECH)
                        .setUsage(AudioAttributes.USAGE_MEDIA)
                        .build()
                )
                setDataSource(file.absolutePath)
                setOnPreparedListener { mp ->
                    if (mediaPlayer !== mp) {
                        runCatching { mp.release() }
                        return@setOnPreparedListener
                    }
                    runCatching { mp.playbackParams = PlaybackParams().setSpeed(speed.coerceIn(0.75f, 1.45f)) }
                    this@HybridC1AudioController.durationMs = mp.duration.coerceAtLeast(0)
                    this@HybridC1AudioController.isLoading = false
                    this@HybridC1AudioController.isPlaying = true
                    mp.start()
                }
                setOnCompletionListener { completedPlayer ->
                    runCatching { completedPlayer.release() }
                    if (mediaPlayer === completedPlayer) {
                        mediaPlayer = null
                        audioSessionId = 0
                    }
                    index++
                    if (index < files.size) {
                        playNext()
                    } else {
                        this@HybridC1AudioController.isPlaying = false
                        this@HybridC1AudioController.positionMs = 0
                        this@HybridC1AudioController.durationMs = 0
                        this@HybridC1AudioController.progressJob?.cancel()
                    }
                }
                setOnErrorListener { failedPlayer, what, extra ->
                    Log.e(TAG, "Mission WAV sequence error what=$what extra=$extra")
                    runCatching { failedPlayer.release() }
                    if (mediaPlayer === failedPlayer) {
                        mediaPlayer = null
                        audioSessionId = 0
                    }
                    this@HybridC1AudioController.isPlaying = false
                    this@HybridC1AudioController.isLoading = false
                    this@HybridC1AudioController.errorMessage = "Audiowiedergabe fehlgeschlagen."
                    true
                }
                prepareAsync()
            }
            mediaPlayer = player
            audioSessionId = player.audioSessionId
        }
        playNext()
    }

    fun togglePodcastStream(
        episode: PodcastEpisodeItem,
        speed: Float = 1.0f
    ) {
        val key = "pod_${episode.audioUrl.hashCode()}"
        if (isPlaying && activeKey == key) {
            pause()
            return
        }
        if (activeKey == key && mediaPlayer != null) {
            resume()
            return
        }
        playbackSpeed = speed
        activeJob?.cancel()
        errorMessage = null
        activeJob = scope.launch {
            isLoading = true
            isPodcastStream = true
            activeKey = key
            engineBadge = "Echt-Rundfunk MP3 · ${episode.sourceName}"
            try {
                streamRemoteMp3(episode.audioUrl, speed)
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                Log.e(TAG, "Podcast MP3 stream failed", e)
                isPlaying = false
                errorMessage = "Stream konnte nicht gestartet werden (${e.localizedMessage ?: "Verbindung prüfen"})."
            } finally {
                isLoading = false
            }
        }
    }

    fun pause() {
        val mp = mediaPlayer ?: return
        runCatching {
            if (mp.isPlaying) {
                positionMs = mp.currentPosition.coerceAtLeast(0)
                mp.pause()
                isPlaying = false
                progressJob?.cancel()
            }
        }.onFailure { error ->
            Log.e(TAG, "Podcast pause failed", error)
            errorMessage = "Wiedergabe konnte nicht pausiert werden."
        }
    }

    fun resume() {
        val mp = mediaPlayer ?: return
        runCatching {
            if (durationMs > 0 && positionMs == 0) mp.seekTo(0)
            mp.playbackParams = PlaybackParams().setSpeed(playbackSpeed.coerceIn(0.75f, 1.45f))
            mp.start()
            isPlaying = true
            startProgressTicker()
        }.onFailure { error ->
            Log.e(TAG, "Podcast resume failed", error)
            errorMessage = "Wiedergabe konnte nicht fortgesetzt werden."
        }
    }

    fun updateSpeed(newSpeed: Float) {
        val clamped = newSpeed.coerceIn(0.75f, 1.45f)
        playbackSpeed = clamped
        runCatching {
            val mp = mediaPlayer
            if (mp != null && mp.isPlaying) {
                mp.playbackParams = PlaybackParams().setSpeed(clamped)
            }
        }
    }

    /** Absolute seek, e.g. a tapped transcript cue. No-op without a prepared player. */
    fun seekToMs(targetMs: Int) {
        val mp = mediaPlayer ?: return
        runCatching {
            val dur = mp.duration.takeIf { it > 0 } ?: return
            val target = targetMs.coerceIn(0, dur)
            mp.seekTo(target)
            positionMs = target
        }
    }

    /** Start this episode and jump to a cue once the stream is prepared. */
    fun playPodcastFrom(episode: PodcastEpisodeItem, startAtMs: Int, speed: Float = 1.0f) {
        val key = "pod_${episode.audioUrl.hashCode()}"
        if (activeKey == key && mediaPlayer != null) {
            seekToMs(startAtMs)
            if (!isPlaying) resume()
            return
        }
        pendingSeekMs = startAtMs
        togglePodcastStream(episode, speed)
    }

    fun seekByMs(deltaMs: Int) {
        val mp = mediaPlayer ?: return
        runCatching {
            val dur = mp.duration.takeIf { it > 0 } ?: return
            val target = (mp.currentPosition + deltaMs).coerceIn(0, dur)
            mp.seekTo(target)
            positionMs = target
        }
    }

    fun stop() {
        activeJob?.cancel()
        progressJob?.cancel()
        pendingSeekMs = null
        runCatching {
            mediaPlayer?.let { mp ->
                if (mp.isPlaying) mp.stop()
                mp.reset()
                mp.release()
            }
        }
        mediaPlayer = null
        audioSessionId = 0
        isPlaying = false
        isLoading = false
        positionMs = 0
        durationMs = 0
    }

    fun release() {
        stop()
    }

    private suspend fun getOrGenerateMultiSpeakerWav(ex: PersonalizedExercise): File {
        val speakerNames = ex.transcriptTurns.map { it.speaker.trim() }.distinct()
        val s1Name = speakerNames.getOrElse(0) { ex.speakers.getOrNull(0)?.name ?: "Sprecher 1" }
        val s2Name = speakerNames.getOrElse(1) { ex.speakers.getOrNull(1)?.name ?: "Sprecher 2" }

        val varietyNote = ex.audioRequirements.regionalVariety.ifBlank { "natürliches gesprochenes Deutsch" }
        val styleNote = ex.audioRequirements.deliveryStyle.ifBlank { "authentisches Tempo, spontane Intonation" }
        val turns = if (ex.transcriptTurns.isNotEmpty()) {
            ex.transcriptTurns.map { turn ->
                GeminiSpeechTurn(
                    text = turn.line.trim(),
                    speaker = if (turn.speaker.trim() == s1Name) "S1" else "S2"
                )
            }
        } else {
            listOf(GeminiSpeechTurn(text = ex.transcript, speaker = "S1"))
        }
        val scriptLines = turns.joinToString("\n") { "${it.speaker}: ${it.text}" }
        val cacheKey = sha256("multi_v2_${ex.id}_${scriptLines}")
        val cachedFile = File(cacheDir, "$cacheKey.wav")
        if (cachedFile.exists() && cachedFile.length() > 128L) {
            return cachedFile
        }

        val voice1 = pickVoiceForSpeaker(s1Name, isFirst = true)
        val voice2 = pickVoiceForSpeaker(s2Name, isFirst = false)

        val audio = withTimeout(60_000L) {
            GeminiApiClient.generateSpeech(
                turns = turns.map { it.copy(style = "$varietyNote, $styleNote") },
                voices = mapOf("S1" to voice1, "S2" to voice2)
            )
        }

        val wavBytes = if (audio.mimeType.contains("wav", ignoreCase = true)) {
            audio.bytes
        } else {
            val sr = WavPcmEncoder.extractSampleRateFromMime(audio.mimeType)
            WavPcmEncoder.wrapPcm16MonoToWav(audio.bytes, sampleRate = sr)
        }

        withContext(Dispatchers.IO) {
            cachedFile.writeBytes(wavBytes)
        }
        return cachedFile
    }

    private suspend fun getOrGenerateSingleVoiceWav(phrase: String, voice: String? = null): File {
        val cacheKey = sha256("single_v3_$phrase")
        val cachedFile = File(cacheDir, "$cacheKey.wav")
        if (cachedFile.exists() && cachedFile.length() > 128L) {
            return cachedFile
        }

        val audio = withTimeout(45_000L) {
            GeminiApiClient.generateSpeech(
                turns = listOf(buildSingleVoiceTurn(phrase)),
                voices = mapOf("single" to (voice ?: "Charon"))
            )
        }

        val wavBytes = if (audio.mimeType.contains("wav", ignoreCase = true)) {
            audio.bytes
        } else {
            val sr = WavPcmEncoder.extractSampleRateFromMime(audio.mimeType)
            WavPcmEncoder.wrapPcm16MonoToWav(audio.bytes, sampleRate = sr)
        }

        withContext(Dispatchers.IO) {
            cachedFile.writeBytes(wavBytes)
        }
        return cachedFile
    }

    private fun playLocalWavFile(file: File, speed: Float) {
        cleanupPlayerOnly()
        val player = MediaPlayer().apply {
            setAudioAttributes(
                AudioAttributes.Builder()
                    .setContentType(AudioAttributes.CONTENT_TYPE_SPEECH)
                    .setUsage(AudioAttributes.USAGE_MEDIA)
                    .build()
            )
            setDataSource(file.absolutePath)
            setOnPreparedListener { mp ->
                if (mediaPlayer !== mp) {
                    runCatching { mp.release() }
                    return@setOnPreparedListener
                }
                runCatching { mp.playbackParams = PlaybackParams().setSpeed(speed.coerceIn(0.75f, 1.45f)) }
                this@HybridC1AudioController.durationMs = mp.duration.coerceAtLeast(0)
                this@HybridC1AudioController.isLoading = false
                this@HybridC1AudioController.isPlaying = true
                mp.start()
                startProgressTicker()
            }
            setOnCompletionListener { completedPlayer ->
                if (mediaPlayer === completedPlayer) {
                    runCatching { completedPlayer.seekTo(0) }
                    this@HybridC1AudioController.isPlaying = false
                    this@HybridC1AudioController.positionMs = 0
                    progressJob?.cancel()
                }
            }
            setOnErrorListener { failedPlayer, what, extra ->
                Log.e(TAG, "Local WAV MediaPlayer error what=$what extra=$extra")
                runCatching { failedPlayer.release() }
                if (mediaPlayer === failedPlayer) {
                    mediaPlayer = null
                    audioSessionId = 0
                }
                this@HybridC1AudioController.isPlaying = false
                this@HybridC1AudioController.isLoading = false
                this@HybridC1AudioController.errorMessage = "Audiowiedergabe fehlgeschlagen."
                true
            }
            prepareAsync()
        }
        mediaPlayer = player
        audioSessionId = player.audioSessionId
    }

    private fun streamRemoteMp3(url: String, speed: Float) {
        cleanupPlayerOnly()
        val player = MediaPlayer().apply {
            setAudioAttributes(
                AudioAttributes.Builder()
                    .setContentType(AudioAttributes.CONTENT_TYPE_SPEECH)
                    .setUsage(AudioAttributes.USAGE_MEDIA)
                    .build()
            )
            setDataSource(url)
            setOnPreparedListener { mp ->
                if (mediaPlayer !== mp) {
                    runCatching { mp.release() }
                    return@setOnPreparedListener
                }
                runCatching { mp.playbackParams = PlaybackParams().setSpeed(speed.coerceIn(0.75f, 1.45f)) }
                this@HybridC1AudioController.durationMs = mp.duration.coerceAtLeast(0)
                this@HybridC1AudioController.isLoading = false
                this@HybridC1AudioController.isPlaying = true
                pendingSeekMs?.let { target ->
                    val bounded = target.coerceIn(0, mp.duration.coerceAtLeast(0))
                    runCatching { mp.seekTo(bounded) }
                    this@HybridC1AudioController.positionMs = bounded
                }
                pendingSeekMs = null
                mp.start()
                startProgressTicker()
            }
            setOnCompletionListener { completedPlayer ->
                if (mediaPlayer === completedPlayer) {
                    runCatching { completedPlayer.seekTo(0) }
                    this@HybridC1AudioController.isPlaying = false
                    this@HybridC1AudioController.positionMs = 0
                    progressJob?.cancel()
                }
            }
            setOnErrorListener { failedPlayer, what, extra ->
                Log.e(TAG, "Stream MP3 MediaPlayer error what=$what extra=$extra")
                runCatching { failedPlayer.release() }
                if (mediaPlayer === failedPlayer) {
                    mediaPlayer = null
                    audioSessionId = 0
                }
                this@HybridC1AudioController.isPlaying = false
                this@HybridC1AudioController.isLoading = false
                this@HybridC1AudioController.errorMessage = "Live-Stream konnte nicht geladen werden (HTTP/Netzwerk)."
                true
            }
            prepareAsync()
        }
        mediaPlayer = player
        audioSessionId = player.audioSessionId
    }

    private fun startProgressTicker() {
        progressJob?.cancel()
        progressJob = scope.launch {
            while (isActive && isPlaying) {
                val mp = mediaPlayer
                if (mp != null) {
                    runCatching {
                        if (mp.isPlaying) {
                            positionMs = mp.currentPosition.coerceAtLeast(0)
                            if (durationMs <= 0 && mp.duration > 0) durationMs = mp.duration
                        }
                    }
                }
                delay(250L)
            }
        }
    }

    private fun cleanupPlayerOnly() {
        progressJob?.cancel()
        runCatching {
            mediaPlayer?.let { mp ->
                if (mp.isPlaying) mp.stop()
                mp.reset()
                mp.release()
            }
        }
        mediaPlayer = null
        audioSessionId = 0
    }

    private fun pickVoiceForSpeaker(name: String, isFirst: Boolean): String {
        val lower = name.lowercase()
        val likelyFemale = lower.contains("frau") ||
            lower.contains("kassiererin") ||
            lower.contains("lisa") ||
            lower.contains("sabine") ||
            lower.contains("anna") ||
            lower.contains("maria") ||
            lower.contains("mama") ||
            lower.contains("prüferin") ||
            lower.contains("nachbarin") ||
            lower.contains("mutter")
        return when {
            likelyFemale && isFirst -> "Aoede"
            likelyFemale -> "Kore"
            isFirst -> "Charon"
            else -> "Fenrir"
        }
    }

    private fun sha256(input: String): String {
        val bytes = MessageDigest.getInstance("SHA-256").digest(input.toByteArray())
        return bytes.joinToString("") { "%02x".format(it) }
    }
}

@Composable
fun rememberHybridC1AudioController(): HybridC1AudioController {
    val context = LocalContext.current.applicationContext
    val scope = rememberCoroutineScope()
    val controller = remember(context) { HybridC1AudioController(context, scope) }
    DisposableEffect(controller) {
        onDispose { controller.release() }
    }
    return controller
}
