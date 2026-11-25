package com.example.audio

import android.content.Context
import android.util.Log
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import org.json.JSONArray
import org.json.JSONObject
import java.io.File
import java.io.FileOutputStream
import java.io.IOException
import kotlin.runCatching

class WhisperRecognizer(context: Context, private val installedModel: File? = null) {

    private val context = context.applicationContext
    private val ownerToken = Any()
    @Volatile
    private var initialized = false
    private val modelName = "whisper-tiny.bin"

    companion object {
        private val nativeLock = Any()
        @Volatile private var activeNativeOwnerToken: Any? = null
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

        return withContext(Dispatchers.IO) {
            try {
                val modelFile = installedModel ?: copyModelFromAssets()
                synchronized(nativeLock) {
                    if (activeNativeOwnerToken != null && activeNativeOwnerToken !== this@WhisperRecognizer.ownerToken) return@synchronized false
                    if (initialized && activeNativeOwnerToken === this@WhisperRecognizer.ownerToken) return@synchronized true
                    if (!nativeInitialize(modelFile.absolutePath, useGpu)) return@synchronized false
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
        return withContext(Dispatchers.IO) {
            runCatching { parseResult(synchronized(nativeLock) { check(activeNativeOwnerToken === this@WhisperRecognizer.ownerToken); nativeTranscribe(audioData, language, translate, timeoutMs.coerceIn(1, 300_000)) }) }
                .getOrElse { error ->
                    Log.e(TAG, "Transcription failed", error)
                    TranscriptionResult(error = error.message ?: "Transcription failed")
                }
        }
    }

    suspend fun transcribeStreaming(audioChunk: FloatArray, isLast: Boolean): TranscriptionResult {
        if (!initialized) return TranscriptionResult(error = "Whisper is not initialized")
        return withContext(Dispatchers.IO) {
            runCatching { parseResult(synchronized(nativeLock) { check(activeNativeOwnerToken === this@WhisperRecognizer.ownerToken); nativeTranscribeStreaming(audioChunk, isLast) }) }
                .getOrElse { error ->
                    Log.e(TAG, "Streaming transcription failed", error)
                    TranscriptionResult(error = error.message ?: "Streaming transcription failed")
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
        if (activeNativeOwnerToken !== ownerToken) { initialized = false; return }
        synchronized(nativeLock) {
            if (activeNativeOwnerToken === ownerToken) { nativeRelease(); activeNativeOwnerToken = null }
            initialized = false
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
                for (index in 0 until segmentsJson.length()) {
                    val segment = segmentsJson.optJSONObject(index) ?: continue
                    add(
                        TranscriptionSegment(
                            start = segment.optDouble("start"),
                            end = segment.optDouble("end"),
                            text = segment.optString("text")
                        )
                    )
                }
            }
        }
        return TranscriptionResult(
            text = result.optString("text").trim(),
            language = result.optString("language", "unknown"),
            segments = segments
        )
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
}

data class TranscriptionSegment(
    val start: Double,
    val end: Double,
    val text: String
)
