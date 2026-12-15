package com.example.audio

import android.content.Context
import android.media.MediaPlayer
import android.media.MediaRecorder
import android.os.Build
import android.os.SystemClock
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.io.File

/** In-exercise recordings only. All recorder/player methods are called on the main thread. */
class StudioRetellAudio(context: Context) {
    private val app = context.applicationContext
    private val root = File(app.cacheDir, "studio-retell")
    private val retained = mutableSetOf<File>()
    private var recorder: MediaRecorder? = null
    private var pending: File? = null
    private var player: MediaPlayer? = null

    @Suppress("DEPRECATION") // Use the context constructor on Android 12+.
    fun start(): Boolean {
        if (recorder != null) return false
        stopPlayback()
        return runCatching {
            root.mkdirs()
            val cutoff = System.currentTimeMillis() - 86_400_000L
            root.listFiles()?.filter { it.name.startsWith("take-") && it.lastModified() < cutoff }?.forEach { it.delete() }
            val file = File.createTempFile("take-", ".m4a", root)
            pending = file
            val next = if (Build.VERSION.SDK_INT >= 31) MediaRecorder(app) else MediaRecorder()
            recorder = next
            next.setAudioSource(MediaRecorder.AudioSource.MIC)
            next.setOutputFormat(MediaRecorder.OutputFormat.MPEG_4)
            next.setAudioEncoder(MediaRecorder.AudioEncoder.AAC)
            next.setAudioChannels(1)
            next.setAudioSamplingRate(44_100)
            next.setAudioEncodingBitRate(64_000)
            next.setOutputFile(file.absolutePath)
            next.prepare()
            next.start()
            true
        }.getOrElse { cancelCapture(); false }
    }

    fun finish(): File? {
        val active = recorder ?: return null
        val file = pending
        recorder = null
        pending = null
        val stopped = runCatching { active.stop() }.isSuccess
        runCatching { active.release() }
        if (file == null) return null
        if (!stopped || file.length() == 0L) { file.delete(); return null }
        retained += file
        return file
    }

    fun cancelCapture() {
        val active = recorder
        recorder = null
        runCatching { active?.release() }
        pending?.delete()
        pending = null
    }

    fun play(file: File, onStarted: () -> Unit, onFinished: (Boolean) -> Unit): Boolean {
        if (recorder != null || file !in retained) return false
        stopPlayback()
        return runCatching {
            val next = MediaPlayer()
            player = next
            next.setDataSource(file.absolutePath)
            next.setOnPreparedListener { if (player === next) {
                if (runCatching { next.start() }.isSuccess) onStarted() else { stopPlayback(); onFinished(false) }
            } }
            next.setOnCompletionListener { if (player === next) { stopPlayback(); onFinished(true) } }
            next.setOnErrorListener { _, _, _ ->
                if (player === next) { stopPlayback(); onFinished(false) }
                true
            }
            next.prepareAsync()
            true
        }.getOrElse { stopPlayback(); false }
    }

    fun stopPlayback() {
        val active = player
        player = null
        runCatching { active?.release() }
    }

    fun discard(file: File) { if (retained.remove(file)) file.delete() }

    fun close() {
        cancelCapture()
        stopPlayback()
        retained.forEach { it.delete() }
        retained.clear()
    }
}

/** Explicit, local-only, foreground transcript. Never downloads or chooses another recognizer. */
suspend fun studioRetellTranscript(context: Context, file: File): String? = withContext(Dispatchers.IO) {
    val repo = PodcastLocalAsrRepository(context)
    val model = repo.installedModelFileOrNull() ?: return@withContext null
    if (repo.capacityError() != null) return@withContext null
    val whisper = WhisperRecognizer(context.applicationContext, model)
    try {
        if (!whisper.initialize()) return@withContext null
        val text = mutableListOf<String>()
        PodcastPcmDecoder.decodeChunks(file, deadlineMs = SystemClock.elapsedRealtime() + 20_000L) { chunk, _ ->
            val result = whisper.transcribe(chunk.samples, timeoutMs = 30_000)
            if (result.isSuccess && result.text.isNotBlank()) text += result.text.trim()
        }
        text.joinToString(" ").takeIf { it.isNotBlank() }
    } catch (error: kotlinx.coroutines.CancellationException) {
        throw error
    } catch (error: Exception) {
        null
    } finally {
        whisper.release()
    }
}
