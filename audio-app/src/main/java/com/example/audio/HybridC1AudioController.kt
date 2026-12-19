package com.example.audio

import com.example.domain.model.userFacingGerman
import android.content.Context
import android.media.AudioAttributes
import android.media.AudioFocusRequest
import android.media.AudioManager
import android.media.MediaPlayer
import android.os.Build
import android.os.Handler
import android.os.Looper
import android.media.PlaybackParams
import android.util.Log
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.Stable
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.getValue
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

/** Speed bounds. PlaybackParams leave pitch at 1.0, so sped-up or slowed speech keeps its natural pitch. */
private const val MIN_SPEED = 0.75f
private const val MAX_SPEED = 1.5f

@Stable
class HybridC1AudioController(
    private val context: Context,
    private val scope: CoroutineScope
) {
    private var isPlayingState by mutableStateOf(false)

    /** 8 Dec 2026 (Verlauf): every change also feeds the weekly listening minutes (podcast audio, lesson audio). */
    var isPlaying: Boolean
        get() = isPlayingState
        private set(value) {
            if (value != isPlayingState) com.example.domain.engine.ListeningTime.setPlaying("audio", value)
            isPlayingState = value
        }
    var isLoading by mutableStateOf(false)
        private set
    var isPodcastStream by mutableStateOf(false)
        private set
    var activeKey by mutableStateOf<String?>(null)
        private set
    var engineBadge by mutableStateOf("Gemini 3.8 Studio Audio")
        private set
    // B-P1-10 (29 Nov 2026): 1.05x matches no speed button — both UIs offer
    // 1.0x. The default is the offered value.
    var playbackSpeed by mutableFloatStateOf(1.0f)
        private set
    var positionMs by mutableIntStateOf(0)
        private set
    var durationMs by mutableIntStateOf(0)
        private set
    var errorMessage by mutableStateOf<String?>(null)
        private set

    init {
        runCatching { com.example.domain.engine.ListeningTime.attach(context.applicationContext.filesDir) }
    }

    /** Current audio session id for the platform Visualizer meter, 0 when idle. */
    var audioSessionId by mutableIntStateOf(0)
        private set

    private var mediaPlayer: MediaPlayer? = null
    private var activeJob: Job? = null
    // D-47 (29 Nov 2026): monotonic token of the most recent playback job.
    // A cancelled job's catch/finally handlers run after the replacement job
    // started — they must not clear the new job's isLoading/error state.
    private var activeJobToken = 0
    private var progressJob: Job? = null
    private var pendingSeekMs: Int? = null
    // D-14/D-51 (29 Nov 2026): the activeKey a queued seek belongs to. A seek
    // queued for one episode must never be applied to another.
    private var pendingSeekKey: String? = null

    // Interruptions (30 Nov 2026, Instinct): hold the audio focus while audio
    // plays, so a call, alarm or another app pauses the lesson instead of
    // talking over it. A permanent loss stops playback; a transient loss
    // pauses and resumes when focus returns; ducking lowers the volume.
    private val audioManager = context.getSystemService(Context.AUDIO_SERVICE) as AudioManager
    private var focusRequest: AudioFocusRequest? = null
    private var legacyFocusHeld = false
    private var resumeAfterFocusGain = false
    private val focusListener = AudioManager.OnAudioFocusChangeListener { change ->
        when (change) {
            AudioManager.AUDIOFOCUS_LOSS -> {
                resumeAfterFocusGain = false
                stop()
            }
            AudioManager.AUDIOFOCUS_LOSS_TRANSIENT -> {
                if (isPlaying) {
                    resumeAfterFocusGain = true
                    pause()
                }
            }
            AudioManager.AUDIOFOCUS_LOSS_TRANSIENT_CAN_DUCK -> {
                runCatching { mediaPlayer?.setVolume(0.3f, 0.3f) }
            }
            AudioManager.AUDIOFOCUS_GAIN -> {
                runCatching { mediaPlayer?.setVolume(1f, 1f) }
                if (resumeAfterFocusGain) {
                    resumeAfterFocusGain = false
                    resume()
                }
            }
        }
    }

    private fun ensureAudioFocus(): Boolean {
        abandonAudioFocus()
        if (Build.VERSION.SDK_INT < 26) {
            // minSdk is 24: AudioFocusRequest is API 26+, the legacy call is the only path there (lint NewApi).
            @Suppress("DEPRECATION")
            val granted = audioManager.requestAudioFocus(
                focusListener, AudioManager.STREAM_MUSIC, AudioManager.AUDIOFOCUS_GAIN
            ) == AudioManager.AUDIOFOCUS_REQUEST_GRANTED
            legacyFocusHeld = granted
            return granted
        }
        val attrs = AudioAttributes.Builder()
            .setUsage(AudioAttributes.USAGE_MEDIA)
            .setContentType(AudioAttributes.CONTENT_TYPE_SPEECH)
            .build()
        val request = AudioFocusRequest.Builder(AudioManager.AUDIOFOCUS_GAIN)
            .setAudioAttributes(attrs)
            .setOnAudioFocusChangeListener(focusListener, Handler(Looper.getMainLooper()))
            .build()
        val granted = audioManager.requestAudioFocus(request) == AudioManager.AUDIOFOCUS_REQUEST_GRANTED
        if (granted) focusRequest = request
        return granted
    }

    private fun abandonAudioFocus() {
        if (legacyFocusHeld) {
            @Suppress("DEPRECATION")
            runCatching { audioManager.abandonAudioFocus(focusListener) }
            legacyFocusHeld = false
        }
        if (Build.VERSION.SDK_INT >= 26) {
            // focusRequest is only ever set on the >=26 path, but lint cannot prove that (NewApi, minSdk 24).
            focusRequest?.let { runCatching { audioManager.abandonAudioFocusRequest(it) } }
        }
        focusRequest = null
        resumeAfterFocusGain = false
    }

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
        val token = ++activeJobToken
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
                if (token == activeJobToken) {
                    isPlaying = false
                    errorMessage = "Studio-Audio hat zu lange gedauert. Verbindung prüfen und erneut versuchen."
                }
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                Log.e(TAG, "Dialogue audio generation failed", e)
                if (token == activeJobToken) {
                    isPlaying = false
                    errorMessage = "Studio-Audio nicht erreichbar (${e.userFacingGerman("Netzwerk oder Gemini API-Key prüfen")}). Öffne unten das Transkript oder höre einen Original-Podcast."
                }
            } finally {
                if (token == activeJobToken) isLoading = false
            }
        }
    }

    fun speakPhrase(
        phrase: String,
        speed: Float = 1.0f,
        voice: String? = null
    ) = speakPhraseWithCompletion(phrase, speed, voice) {}

    /** The callback is only the active decoder's natural end, never a stop, loss of focus or error. */
    fun speakPhraseWithCompletion(phrase: String, speed: Float = 1.0f, voice: String? = null, onCompleted: () -> Unit) {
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
        val token = ++activeJobToken
        isLoading = true
        activeJob = scope.launch {
            var decoderAdmitted = false
            isPodcastStream = false
            activeKey = key
            engineBadge = "Gemini 3.8 Studio · Einzelstimme"
            try {
                val wavFile = getOrGenerateSingleVoiceWav(trimmed, voice)
                decoderAdmitted = playLocalWavFile(wavFile, speed) { if (token == activeJobToken) onCompleted() }
            } catch (timeout: TimeoutCancellationException) {
                // A withTimeout expiry is a failure, not a user cancellation:
                // surface it honestly instead of ending silently (same
                // branch order as GeminiAIProvider / SentenceTranslation).
                Log.e(TAG, "Phrase audio generation timed out", timeout)
                if (token == activeJobToken) {
                    isPlaying = false
                    errorMessage = "Studio-Audio hat zu lange gedauert. Verbindung prüfen und erneut versuchen."
                }
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                Log.e(TAG, "Phrase audio generation failed", e)
                if (token == activeJobToken) {
                    isPlaying = false
                    errorMessage = "Studio-Audio gerade nicht verfügbar (${e.userFacingGerman("Verbindung prüfen")})."
                }
            } finally {
                // The prepared/error listener, not successful synthesis, marks the decoder ready.
                if (token == activeJobToken && !decoderAdmitted) isLoading = false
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
        val token = ++activeJobToken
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
                if (token == activeJobToken) {
                    isPlaying = false
                    errorMessage = "KI-Stimme hat zu lange gedauert. Verbindung prüfen und erneut versuchen."
                }
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                Log.e(TAG, "Mission transcript audio generation failed", e)
                if (token == activeJobToken) {
                    isPlaying = false
                    errorMessage = "KI-Stimme nicht verfügbar (${e.userFacingGerman("Netzwerk oder API-Key prüfen")})."
                }
            } finally {
                if (token == activeJobToken) isLoading = false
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
                    runCatching { mp.playbackParams = PlaybackParams().setSpeed(speed.coerceIn(MIN_SPEED, MAX_SPEED)) }
                    this@HybridC1AudioController.durationMs = mp.duration.coerceAtLeast(0)
                    this@HybridC1AudioController.isLoading = false
                    this@HybridC1AudioController.isPlaying = true
                    mp.start()
                }
                setOnCompletionListener { completedPlayer ->
                    // D-13 (29 Nov 2026): a stale completion (from a stopped or
                    // replaced sequence) must not advance the sequence — only
                    // the current player completes it.
                    if (mediaPlayer !== completedPlayer) {
                        runCatching { completedPlayer.release() }
                        return@setOnCompletionListener
                    }
                    runCatching { completedPlayer.release() }
                    mediaPlayer = null
                    audioSessionId = 0
                    index++
                    if (index < files.size) {
                        playNext()
                    } else {
                        this@HybridC1AudioController.isPlaying = false
                        this@HybridC1AudioController.positionMs = 0
                        this@HybridC1AudioController.durationMs = 0
                        this@HybridC1AudioController.progressJob?.cancel()
                        abandonAudioFocus() // BA-12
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
                    this@HybridC1AudioController.errorMessage = "Das hat gerade nicht geklappt. Versuch es gleich nochmal."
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
            // BA-11: a tap while the stream is still preparing must not call start() on an unprepared player.
            if (!isLoading) resume()
            return
        }
        playbackSpeed = speed
        activeJob?.cancel()
        errorMessage = null
        val token = ++activeJobToken
        activeJob = scope.launch {
            isLoading = true
            isPodcastStream = true
            activeKey = key
            // "Für unterwegs" (10 Dec 2026): a downloaded episode plays from the local file,
            // so the train ride needs no network; everything else streams as before. MediaPlayer
            // takes a file path through the same setDataSource call.
            val offlineFile = PodcastOfflineStore(context).fileFor(episode.audioUrl)
            engineBadge = if (offlineFile != null) {
                "Auf dem Gerät · ${episode.sourceName}"
            } else {
                "Echt-Rundfunk MP3 · ${episode.sourceName}"
            }
            try {
                streamRemoteMp3(offlineFile?.absolutePath ?: episode.audioUrl, speed)
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                Log.e(TAG, "Podcast MP3 stream failed", e)
                if (token == activeJobToken) {
                    isPlaying = false
                    isLoading = false
                    errorMessage = "Das hat gerade nicht geklappt. Versuch es gleich nochmal."
                }
            }
            // BA-11: no `finally { isLoading = false }` here. streamRemoteMp3 returns right after prepareAsync();
            // the prepared/error listeners (and stop()) clear isLoading when the stream is really ready or failed.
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
            errorMessage = "Das hat gerade nicht geklappt. Versuch es gleich nochmal."
        }
    }

    fun resume() {
        val mp = mediaPlayer ?: return
        // BA-12: focus is abandoned when a clip completes; take it again when the learner replays.
        if (focusRequest == null) ensureAudioFocus()
        runCatching {
            if (durationMs > 0 && positionMs == 0) mp.seekTo(0)
            mp.playbackParams = PlaybackParams().setSpeed(playbackSpeed.coerceIn(MIN_SPEED, MAX_SPEED))
            mp.start()
            isPlaying = true
            startProgressTicker()
        }.onFailure { error ->
            Log.e(TAG, "Podcast resume failed", error)
            errorMessage = "Das hat gerade nicht geklappt. Versuch es gleich nochmal."
        }
    }

    fun updateSpeed(newSpeed: Float) {
        val clamped = newSpeed.coerceIn(MIN_SPEED, MAX_SPEED)
        playbackSpeed = clamped
        runCatching {
            val mp = mediaPlayer
            if (mp != null && mp.isPlaying) {
                mp.playbackParams = PlaybackParams().setSpeed(clamped)
            }
        }
    }

    /** Absolute seek, e.g. a tapped transcript cue. */
    fun seekToMs(targetMs: Int) {
        val mp = mediaPlayer
        if (mp == null) {
            // D-51 (29 Nov 2026): no player yet — queue the seek for the
            // podcast stream being prepared instead of dropping it silently.
            // Only for a podcast job: WAV playback never consumes a pending seek.
            if (activeKey?.startsWith("pod_") == true) {
                pendingSeekMs = targetMs.coerceAtLeast(0)
                pendingSeekKey = activeKey
            }
            return
        }
        runCatching {
            val dur = mp.duration.takeIf { it > 0 }
            if (dur == null) {
                // D-51: player exists but duration is not known yet — queue
                // the seek; the prepared listener applies it, bounded.
                pendingSeekMs = targetMs.coerceAtLeast(0)
                pendingSeekKey = activeKey
            } else {
                val target = targetMs.coerceIn(0, dur)
                mp.seekTo(target)
                positionMs = target
            }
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
        pendingSeekKey = key
        togglePodcastStream(episode, speed)
    }

    fun seekByMs(deltaMs: Int) {
        val mp = mediaPlayer
        if (mp == null) {
            // D-51: queue for the podcast stream being prepared (see seekToMs).
            if (activeKey?.startsWith("pod_") == true) {
                pendingSeekMs = (positionMs + deltaMs).coerceAtLeast(0)
                pendingSeekKey = activeKey
            }
            return
        }
        runCatching {
            val dur = mp.duration.takeIf { it > 0 }
            if (dur == null) {
                pendingSeekMs = (positionMs + deltaMs).coerceAtLeast(0)
                pendingSeekKey = activeKey
            } else {
                val target = (mp.currentPosition + deltaMs).coerceIn(0, dur)
                mp.seekTo(target)
                positionMs = target
            }
        }
    }

    fun stop() {
        activeJob?.cancel()
        progressJob?.cancel()
        pendingSeekMs = null
        pendingSeekKey = null
        mediaPlayer?.let { stopResetRelease(it) }
        mediaPlayer = null
        audioSessionId = 0
        isPlaying = false
        isLoading = false
        positionMs = 0
        durationMs = 0
        abandonAudioFocus()
    }

    fun release() {
        stop()
    }

    private suspend fun getOrGenerateMultiSpeakerWav(ex: PersonalizedExercise): File {
        val speakerNames = ex.transcriptTurns.map { it.speaker.trim() }.distinct()
        // D-49 (29 Nov 2026): every distinct speaker gets its own voice slot
        // (S1/S2/S3...). The old code collapsed every third and later speaker
        // onto S2 — and onto the second voice. S2 remains only the fallback
        // for a turn whose speaker is not in the map.
        val speakerSlots = speakerNames.mapIndexed { index, name -> name to "S${index + 1}" }.toMap()

        val varietyNote = ex.audioRequirements.regionalVariety.ifBlank { "natürliches gesprochenes Deutsch" }
        val styleNote = ex.audioRequirements.deliveryStyle.ifBlank { "authentisches Tempo, spontane Intonation" }
        val turns = if (ex.transcriptTurns.isNotEmpty()) {
            ex.transcriptTurns.map { turn ->
                GeminiSpeechTurn(
                    text = turn.line.trim(),
                    speaker = speakerSlots[turn.speaker.trim()] ?: "S2"
                )
            }
        } else {
            listOf(GeminiSpeechTurn(text = ex.transcript, speaker = "S1"))
        }
        val scriptLines = turns.joinToString("\n") { "${it.speaker}: ${it.text}" }
        // Cache key bumped to multi_v3: the slot assignment changed, so a v2
        // file would serve the old S2-collapsed audio.
        val cacheKey = sha256("multi_v3_${ex.id}_${scriptLines}")
        readCachedWav(cacheKey)?.let { return it }

        val voices = speakerNames.mapIndexed { index, name ->
            "S${index + 1}" to pickVoiceForSpeaker(name, isFirst = index == 0)
        }.toMap()

        val audio = withTimeout(60_000L) {
            GeminiApiClient.generateSpeech(
                turns = turns.map { it.copy(style = "$varietyNote, $styleNote") },
                voices = voices
            )
        }

        val wavBytes = if (audio.mimeType.contains("wav", ignoreCase = true)) {
            audio.bytes
        } else {
            val sr = WavPcmEncoder.extractSampleRateFromMime(audio.mimeType)
            WavPcmEncoder.wrapPcm16MonoToWav(audio.bytes, sampleRate = sr)
        }

        return writeCachedWav(cacheKey, wavBytes)
    }

    private suspend fun getOrGenerateSingleVoiceWav(phrase: String, voice: String? = null): File {
        val cacheKey = sha256("single_v3_$phrase")
        readCachedWav(cacheKey)?.let { return it }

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

        return writeCachedWav(cacheKey, wavBytes)
    }

    private fun playLocalWavFile(file: File, speed: Float, onCompleted: () -> Unit = {}): Boolean {
        cleanupPlayerOnly()
        if (!ensureAudioFocus()) {
            isLoading = false
            errorMessage = "Gerade läuft ein Anruf oder anderer Ton. Versuch es danach nochmal."
            return false
        }
        val player = MediaPlayer()
        mediaPlayer = player
        try {
            player.apply {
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
                    runCatching { mp.playbackParams = PlaybackParams().setSpeed(speed.coerceIn(MIN_SPEED, MAX_SPEED)) }
                    this@HybridC1AudioController.durationMs = mp.duration.coerceAtLeast(0)
                    this@HybridC1AudioController.isLoading = false
                    runCatching { mp.start() }.onSuccess {
                        this@HybridC1AudioController.isPlaying = true
                        startProgressTicker()
                    }.onFailure {
                        cleanupPlayerOnly()
                        abandonAudioFocus()
                        this@HybridC1AudioController.isPlaying = false
                        this@HybridC1AudioController.errorMessage = "Das hat gerade nicht geklappt. Versuch es gleich nochmal."
                    }
                }
                setOnCompletionListener { completedPlayer ->
                    if (mediaPlayer === completedPlayer) {
                        runCatching { completedPlayer.seekTo(0) }
                        this@HybridC1AudioController.isPlaying = false
                        this@HybridC1AudioController.positionMs = 0
                        progressJob?.cancel()
                        abandonAudioFocus() // BA-12: release the focus so other apps' audio resumes
                        onCompleted()
                    }
                }
                setOnErrorListener { failedPlayer, what, extra ->
                    Log.e(TAG, "Local WAV MediaPlayer error what=$what extra=$extra")
                    if (mediaPlayer === failedPlayer) {
                        cleanupPlayerOnly()
                        abandonAudioFocus()
                        this@HybridC1AudioController.isPlaying = false
                        this@HybridC1AudioController.isLoading = false
                        this@HybridC1AudioController.errorMessage = "Das hat gerade nicht geklappt. Versuch es gleich nochmal."
                    }
                    true
                }
                prepareAsync()
            }
        } catch (error: Exception) {
            cleanupPlayerOnly()
            abandonAudioFocus()
            throw error
        }
        audioSessionId = player.audioSessionId
        return true
    }

    private fun streamRemoteMp3(url: String, speed: Float) {
        cleanupPlayerOnly()
        if (!ensureAudioFocus()) {
            isLoading = false
            errorMessage = "Gerade läuft ein Anruf oder anderer Ton. Versuch es danach nochmal."
            return
        }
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
                runCatching { mp.playbackParams = PlaybackParams().setSpeed(speed.coerceIn(MIN_SPEED, MAX_SPEED)) }
                this@HybridC1AudioController.durationMs = mp.duration.coerceAtLeast(0)
                this@HybridC1AudioController.isLoading = false
                this@HybridC1AudioController.isPlaying = true
                // D-14/D-51: apply a queued seek only if it belongs to this
                // episode; a seek queued for a previous episode is dropped.
                if (pendingSeekKey == activeKey) {
                    pendingSeekMs?.let { target ->
                        val bounded = target.coerceIn(0, mp.duration.coerceAtLeast(0))
                        runCatching { mp.seekTo(bounded) }
                        this@HybridC1AudioController.positionMs = bounded
                    }
                }
                pendingSeekMs = null
                pendingSeekKey = null
                mp.start()
                startProgressTicker()
            }
            setOnCompletionListener { completedPlayer ->
                if (mediaPlayer === completedPlayer) {
                    runCatching { completedPlayer.seekTo(0) }
                    this@HybridC1AudioController.isPlaying = false
                    this@HybridC1AudioController.positionMs = 0
                    progressJob?.cancel()
                    abandonAudioFocus() // BA-12: release the focus so other apps' audio resumes
                }
            }
            setOnErrorListener { failedPlayer, what, extra ->
                Log.e(TAG, "Stream MP3 MediaPlayer error what=$what extra=$extra")
                // D-14 (29 Nov 2026): a failed stream must not leave a queued
                // seek for the next episode to pick up.
                pendingSeekMs = null
                pendingSeekKey = null
                runCatching { failedPlayer.release() }
                if (mediaPlayer === failedPlayer) {
                    mediaPlayer = null
                    audioSessionId = 0
                }
                this@HybridC1AudioController.isPlaying = false
                this@HybridC1AudioController.isLoading = false
                this@HybridC1AudioController.errorMessage = "Das hat gerade nicht geklappt. Versuch es gleich nochmal."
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
        mediaPlayer?.let { stopResetRelease(it) }
        mediaPlayer = null
        audioSessionId = 0
    }

    /**
     * D-48 (29 Nov 2026): stop, reset and release a player, guaranteeing
     * release() even if stop() throws. The old single runCatching skipped
     * reset()/release() on the first failure, leaking the player.
     */
    private fun stopResetRelease(mp: MediaPlayer) {
        try {
            if (mp.isPlaying) mp.stop()
        } catch (e: Exception) {
            Log.e(TAG, "MediaPlayer stop failed", e)
        } finally {
            runCatching { mp.reset() }
            runCatching { mp.release() }
        }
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

    /**
     * D-50 (29 Nov 2026): a cached WAV is only trusted when its sidecar
     * (`<key>.meta`, written with the file) matches — expected byte length AND
     * SHA-256. The old size-only check (`length > 128`) accepted any truncated
     * or corrupt file over 128 bytes. Entries without a sidecar, or with a
     * mismatch, are treated as a miss and regenerated; a partial write (killed
     * between the .wav and the .meta) can never be served.
     */
    private suspend fun readCachedWav(cacheKey: String): File? = withContext(Dispatchers.IO) {
        val cachedFile = File(cacheDir, "$cacheKey.wav")
        val metaFile = File(cacheDir, "$cacheKey.meta")
        if (!cachedFile.exists() || !metaFile.exists()) return@withContext null
        val meta = runCatching { metaFile.readText().trim() }.getOrNull() ?: return@withContext null
        val parts = meta.split(" ")
        val expectedLength = parts.getOrNull(0)?.toLongOrNull() ?: return@withContext null
        val expectedHash = parts.getOrNull(1) ?: return@withContext null
        if (cachedFile.length() != expectedLength) return@withContext null
        val actualHash = runCatching { sha256(cachedFile.readBytes()) }.getOrNull()
            ?: return@withContext null
        if (actualHash != expectedHash) return@withContext null
        cachedFile
    }

    private suspend fun writeCachedWav(cacheKey: String, wavBytes: ByteArray): File =
        withContext(Dispatchers.IO) {
            val cachedFile = File(cacheDir, "$cacheKey.wav")
            val metaFile = File(cacheDir, "$cacheKey.meta")
            cachedFile.writeBytes(wavBytes)
            metaFile.writeText("${wavBytes.size} ${sha256(wavBytes)}")
            cachedFile
        }

    private fun sha256(input: String): String = sha256(input.toByteArray())

    private fun sha256(bytes: ByteArray): String {
        val digest = MessageDigest.getInstance("SHA-256").digest(bytes)
        return digest.joinToString("") { "%02x".format(it) }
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
