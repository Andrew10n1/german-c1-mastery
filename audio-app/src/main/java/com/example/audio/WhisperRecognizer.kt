package com.example.audio

import android.content.Context
import android.util.Log
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import org.json.JSONObject
import java.io.File
import java.io.FileOutputStream
import kotlin.runCatching

/**
 * BA-01: remembers a release() that arrives while initialize() is still inside the blocking, uncancellable
 * nativeInitialize(). release() cannot see the owner token yet at that point, so without this the token would be
 * set after the release and never freed. Pure state, unit-tested.
 */
class WhisperInitGate {
    @Volatile private var initializing = false
    @Volatile private var releaseRequested = false

    fun beginInit() { releaseRequested = false; initializing = true }
    fun endInit() { initializing = false }

    /** Called by release(). Returns true when it was recorded for an initialize() in progress. */
    fun requestReleaseIfInitializing(): Boolean {
        if (!initializing) return false
        releaseRequested = true
        return true
    }

    /** True when a release arrived since beginInit(); the finished native model must then be freed again. */
    fun releaseWasRequested(): Boolean = releaseRequested
}

class WhisperRecognizer(context: Context, private val installedModel: File? = null) {

    private val context = context.applicationContext
    private val ownerToken = Any()
    @Volatile
    private var initialized = false
    private val modelName = "whisper-tiny.bin"
    private val initGate = WhisperInitGate()

    companion object {
        private val nativeLock = Any()
        @Volatile private var activeNativeOwnerToken: Any? = null
        // D-15 (29 Nov 2026): in-flight blocking native calls, counted under
        // nativeLock. release() defers while any call is in flight instead
        // of blocking on it for up to 300 s.
        @Volatile private var inFlightNativeCalls = 0
        @Volatile private var releasePending = false
        val isNativeAvailable: Boolean get() = nativeLoaded
        private const val TAG = "WhisperRecognizer"
        private val nativeLoaded: Boolean = try {
            System.loadLibrary("whisper_jni")
            true
        } catch (error: UnsatisfiedLinkError) {
            Log.e(TAG, "Failed to load whisper_jni", error)
            false
        }
    }

    private external fun nativeInitialize(modelPath: String, useGpu: Boolean): Boolean
    private external fun nativeTranscribe(audioData: FloatArray, language: String?, translate: Boolean, timeoutMs: Int): String
    private external fun nativeTranscribeStreaming(audioChunk: FloatArray, isLast: Boolean): String
    private external fun nativeResetStreaming()
    private external fun nativeGetModelInfo(): String
    private external fun nativeRelease()
    private external fun nativeSetParams(
        nThreads: Int,
        temperature: Float,
        temperatureInc: Float,
        maxTokens: Int,
        noTimestamps: Boolean
    )

    suspend fun initialize(useGpu: Boolean = false): Boolean {
        if (!nativeLoaded) {
            Log.e(TAG, "Native library is unavailable")
            return false
        }
        if (initialized) return true
        if (activeNativeOwnerToken != null && activeNativeOwnerToken !== ownerToken) return false
        if (releasePending) return false

        initGate.beginInit()
        return withContext(Dispatchers.IO) {
            try {
                val modelFile = installedModel ?: copyModelFromAssets()
                synchronized(nativeLock) {
                    if (releasePending) return@synchronized false
                    if (activeNativeOwnerToken != null && activeNativeOwnerToken !== this@WhisperRecognizer.ownerToken) return@synchronized false
                    if (initialized && activeNativeOwnerToken === this@WhisperRecognizer.ownerToken) return@synchronized true
                    if (initGate.releaseWasRequested()) return@synchronized false
                    if (!nativeInitialize(modelFile.absolutePath, useGpu)) return@synchronized false
                    if (initGate.releaseWasRequested()) {
                        // BA-01: release() arrived while the model was loading; free it instead of leaking the owner token.
                        runCatching { nativeRelease() }
                        return@synchronized false
                    }
                    activeNativeOwnerToken = this@WhisperRecognizer.ownerToken
                    initialized = true
                    nativeSetParams(
                        nThreads = 4,
                        temperature = 0.0f,
                        temperatureInc = 0.2f,
                        maxTokens = 0,
                        noTimestamps = false
                    )
                    true
                }
            } catch (error: Exception) {
                Log.e(TAG, "Whisper initialization failed", error)
                false
            } catch (error: LinkageError) {
                // A missing JNI symbol is an Error, not an Exception; it ended the process.
                Log.e(TAG, "Whisper native method unavailable", error)
                false
            } finally {
                initGate.endInit()
            }
        }
    }

    suspend fun transcribe(
        audioData: FloatArray,
        language: String = "de",
        translate: Boolean = false,
        timeoutMs: Int = 300_000
    ): TranscriptionResult {
        if (!initialized) return TranscriptionResult(error = "Whisper is not initialized")
        // D-15: claim the call under the lock, then run the blocking JNI call
        // OUTSIDE it. The old code held the global lock for up to 300 s, so
        // release() and every other instance blocked behind one transcription.
        if (!claimNativeCall()) return TranscriptionResult(error = "Whisper is not initialized")
        return withContext(Dispatchers.IO) {
            try {
                runCatching { parseResult(nativeTranscribe(audioData, language, translate, timeoutMs.coerceIn(1, 300_000))) }
                    .getOrElse { error ->
                        Log.e(TAG, "Transcription failed", error)
                        TranscriptionResult(error = error.message ?: "Transcription failed")
                    }
            } finally {
                finishNativeCall()
            }
        }
    }

    suspend fun transcribeStreaming(audioChunk: FloatArray, isLast: Boolean): TranscriptionResult {
        if (!initialized) return TranscriptionResult(error = "Whisper is not initialized")
        // D-15: same claim-outside-the-lock pattern as transcribe().
        if (!claimNativeCall()) return TranscriptionResult(error = "Whisper is not initialized")
        return withContext(Dispatchers.IO) {
            try {
                runCatching { parseResult(nativeTranscribeStreaming(audioChunk, isLast)) }
                    .getOrElse { error ->
                        Log.e(TAG, "Streaming transcription failed", error)
                        TranscriptionResult(error = error.message ?: "Streaming transcription failed")
                    }
            } finally {
                finishNativeCall()
            }
        }
    }

    /**
     * D-15: claims one blocking native call under the lock (ownership + no
     * release pending) and counts it as in flight. The JNI call itself then
     * runs outside the lock.
     */
    private fun claimNativeCall(): Boolean = synchronized(nativeLock) {
        if (activeNativeOwnerToken !== ownerToken || releasePending) false
        else {
            inFlightNativeCalls++
            true
        }
    }

    /**
     * D-15: ends one in-flight call. When the last in-flight call ends while
     * a release is pending, the deferred release completes here — the native
     * model is freed under the lock, so a new initialize() can never sneak in
     * between clearing the owner token and freeing the model.
     */
    private fun finishNativeCall() {
        synchronized(nativeLock) {
            inFlightNativeCalls--
            if (inFlightNativeCalls <= 0 && releasePending) {
                inFlightNativeCalls = 0
                releasePending = false
                activeNativeOwnerToken = null
                runCatching { nativeRelease() }
            }
        }
    }

    fun resetStreaming() {
        if (initialized) synchronized(nativeLock) { if (activeNativeOwnerToken === ownerToken) nativeResetStreaming() }
    }

    suspend fun getModelInfo(): String? {
        if (!initialized) return null
        return withContext(Dispatchers.IO) {
            runCatching { synchronized(nativeLock) { check(activeNativeOwnerToken === this@WhisperRecognizer.ownerToken); nativeGetModelInfo() } }
                .onFailure { Log.e(TAG, "Failed to read model information", it) }
                .getOrNull()
        }
    }

    fun release() {
        // D-15: never block on an in-flight transcription (up to 300 s).
        // This instance is unusable immediately; the native model is freed
        // at once only when nothing is in flight, otherwise the release is
        // deferred to the last in-flight call's finishNativeCall().
        initialized = false
        initGate.requestReleaseIfInitializing()
        if (activeNativeOwnerToken !== ownerToken) return
        synchronized(nativeLock) {
            if (activeNativeOwnerToken === ownerToken) {
                if (inFlightNativeCalls == 0) {
                    activeNativeOwnerToken = null
                    runCatching { nativeRelease() }
                } else {
                    releasePending = true
                }
            }
        }
    }

    private fun copyModelFromAssets(): File {
        val modelFile = File(context.filesDir, modelName)
        if (modelFile.isFile && modelFile.length() > 1_000_000L) return modelFile

        val temporaryFile = File(context.filesDir, "$modelName.tmp")
        context.assets.open(modelName).use { input ->
            FileOutputStream(temporaryFile).use { output -> input.copyTo(output) }
        }
        if (temporaryFile.length() <= 1_000_000L) {
            temporaryFile.delete()
            throw IllegalStateException("Whisper model asset is empty or incomplete")
        }
        if (!temporaryFile.renameTo(modelFile)) {
            temporaryFile.delete()
            throw IllegalStateException("Could not install Whisper model in app storage")
        }
        return modelFile
    }

    private fun parseResult(json: String): TranscriptionResult {
        val result = JSONObject(json)
        val error = result.optString("error").takeIf { result.has("error") && !result.isNull("error") }
        if (error != null) return TranscriptionResult(error = error)

        val segmentsJson = result.optJSONArray("segments")
        val segments = buildList {
            if (segmentsJson != null) {
                // D-52 (29 Nov 2026): optDouble returns NaN for a missing
                // timestamp, and NaN used to flow into TranscriptionSegment.
                // Drop segments with neither timestamp; default a missing
                // start to the previous segment end (or 0.0), a missing end
                // to the start; end never precedes start.
                var previousEnd = 0.0
                for (index in 0 until segmentsJson.length()) {
                    val segment = segmentsJson.optJSONObject(index) ?: continue
                    val startValue = segment.optDouble("start")
                    val endValue = segment.optDouble("end")
                    val hasStart = startValue.isFinite()
                    val hasEnd = endValue.isFinite()
                    if (!hasStart && !hasEnd) continue
                    val start = if (hasStart) startValue else previousEnd
                    val end = maxOf(if (hasEnd) endValue else start, start)
                    add(
                        TranscriptionSegment(
                            start = start,
                            end = end,
                            text = segment.optString("text"),
                            words = parseAlignedWords(segment, start, end)
                        )
                    )
                    previousEnd = end
                }
            }
        }
        return TranscriptionResult(
            text = result.optString("text").trim(),
            language = result.optString("language", "unknown"),
            segments = segments
        )
    }

    /**
     * Track H2 (6 Dec 2026, Instinct): word-level alignment emitted by the
     * native side (token timestamps + mean token probability). Same NaN
     * handling as segments: a word with neither timestamp is dropped, a
     * missing start defaults to the segment start, a missing end to the
     * start; end never precedes start. Confidence is coerced to 0..1.
     */
    private fun parseAlignedWords(
        segment: JSONObject,
        segmentStart: Double,
        segmentEnd: Double
    ): List<AlignedWord> {
        val wordsJson = segment.optJSONArray("words") ?: return emptyList()
        return buildList {
            for (index in 0 until wordsJson.length()) {
                val word = wordsJson.optJSONObject(index) ?: continue
                val text = word.optString("text").trim()
                if (text.isEmpty()) continue
                val startValue = word.optDouble("start")
                val endValue = word.optDouble("end")
                if (!startValue.isFinite() && !endValue.isFinite()) continue
                val start = if (startValue.isFinite()) startValue else segmentStart
                val end = maxOf(if (endValue.isFinite()) endValue else start, start)
                add(
                    AlignedWord(
                        start = start,
                        end = minOf(end, segmentEnd).coerceAtLeast(start),
                        text = text,
                        confidence = word.optDouble("confidence", 0.0).toFloat().coerceIn(0f, 1f)
                    )
                )
            }
        }
    }
}

data class TranscriptionResult(
    val text: String = "",
    val language: String = "unknown",
    val segments: List<TranscriptionSegment> = emptyList(),
    val error: String? = null
) {
    val isSuccess: Boolean get() = error == null
    val isPartial: Boolean get() = text.isEmpty() && error == null

    /** All word-level alignments across segments (empty when the native build emits none). */
    val words: List<AlignedWord> get() = segments.flatMap { it.words }
}

data class TranscriptionSegment(
    val start: Double,
    val end: Double,
    val text: String,
    val words: List<AlignedWord> = emptyList()
)

/** One word with its audio span (seconds) and model confidence (0..1). */
data class AlignedWord(
    val start: Double,
    val end: Double,
    val text: String,
    val confidence: Float
)
