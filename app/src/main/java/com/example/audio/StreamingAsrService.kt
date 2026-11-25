package com.example.audio

import android.app.Notification
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.Service
import android.Manifest
import android.content.pm.PackageManager
import androidx.core.content.ContextCompat
import android.content.Intent
import android.content.pm.ServiceInfo
import android.media.AudioFormat
import android.media.AudioRecord
import android.media.MediaRecorder
import android.os.Binder
import android.os.Build
import android.os.Handler
import android.os.IBinder
import android.os.Looper
import android.os.SystemClock
import android.util.Log
import androidx.core.app.NotificationCompat
import androidx.core.app.NotificationManagerCompat
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.cancel
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.util.concurrent.LinkedBlockingQueue
import kotlin.math.sqrt

class StreamingAsrService : Service() {

    companion object {
        private const val TAG = "StreamingAsrService"
        private const val NOTIFICATION_ID = 1001
        private const val CHANNEL_ID = "asr_streaming_channel"
        private const val SAMPLE_RATE = 16000
        private const val CHANNEL_CONFIG = AudioFormat.CHANNEL_IN_MONO
        private const val AUDIO_FORMAT = AudioFormat.ENCODING_PCM_16BIT
        private const val BUFFER_SIZE_FACTOR = 2
    }

    inner class LocalBinder : Binder() {
        fun service(): StreamingAsrService = this@StreamingAsrService
    }

    private val binder = LocalBinder()
    private val processingScope = CoroutineScope(SupervisorJob() + Dispatchers.IO)
    private val audioQueue = LinkedBlockingQueue<FloatArray>()
    private val endOfAudio = FloatArray(0)
    private val mainHandler = Handler(Looper.getMainLooper())
    private val whisperRecognizer by lazy { WhisperRecognizer(this) }

    @Volatile
    private var isRecording = false
    private var audioRecord: AudioRecord? = null
    private var captureThread: Thread? = null
    private var initializationJob: Job? = null
    private var processingJob: Job? = null
    private var resultCallback: ((TranscriptionResult) -> Unit)? = null
    private var errorCallback: ((String) -> Unit)? = null
    private var finishedCallback: (() -> Unit)? = null

    override fun onCreate() {
        super.onCreate()
        createNotificationChannel()
    }

    override fun onBind(intent: Intent?): IBinder = binder

    fun startRecording(
        onResult: (TranscriptionResult) -> Unit,
        onError: (String) -> Unit,
        onFinished: () -> Unit
    ) {
        if (isRecording || initializationJob?.isActive == true) return

        resultCallback = onResult
        errorCallback = onError
        finishedCallback = onFinished

        try {
            val notification = buildNotification("Initialisiere Spracherkennung…", 0)
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.R) {
                startForeground(
                    NOTIFICATION_ID,
                    notification,
                    ServiceInfo.FOREGROUND_SERVICE_TYPE_MICROPHONE
                )
            } else {
                startForeground(NOTIFICATION_ID, notification)
            }
        } catch (error: SecurityException) {
            reportError("Mikrofonzugriff für den Aufnahmedienst fehlt.")
            stopSelf()
            mainHandler.post { finishedCallback?.invoke() }
            return
        }

        initializationJob = processingScope.launch {
            try {
                if (!whisperRecognizer.initialize(false)) {
                    val reason = if (WhisperRecognizer.isNativeAvailable) {
                        "Whisper konnte nicht initialisiert werden. Modell prüfen."
                    } else {
                        "Whisper ist in diesem App-Build nicht enthalten. App mit der nativen Whisper-Bibliothek neu bauen."
                    }
                    finishWithError(reason)
                    return@launch
                }

                val minimumBuffer = AudioRecord.getMinBufferSize(
                    SAMPLE_RATE,
                    CHANNEL_CONFIG,
                    AUDIO_FORMAT
                )
                if (minimumBuffer <= 0) {
                    finishWithError("AudioRecord meldet eine ungültige Puffergröße: $minimumBuffer")
                    return@launch
                }

                val bufferSizeBytes = minimumBuffer * BUFFER_SIZE_FACTOR
                val recorder = AudioRecord(
                    MediaRecorder.AudioSource.VOICE_RECOGNITION,
                    SAMPLE_RATE,
                    CHANNEL_CONFIG,
                    AUDIO_FORMAT,
                    bufferSizeBytes
                )
                if (recorder.state != AudioRecord.STATE_INITIALIZED) {
                    recorder.release()
                    finishWithError("Das Mikrofon konnte nicht initialisiert werden.")
                    return@launch
                }

                audioRecord = recorder
                audioQueue.clear()
                recorder.startRecording()
                isRecording = true
                processingJob = processingScope.launch { processAudioQueue() }
                captureThread = Thread(
                    { captureAudio(recorder, bufferSizeBytes) },
                    "AudioCapture"
                ).also(Thread::start)
            } catch (error: SecurityException) {
                finishWithError("Mikrofonberechtigung fehlt.")
            } catch (error: CancellationException) {
                throw error
            } catch (error: IllegalStateException) {
                finishWithError("Die Audioaufnahme konnte nicht gestartet werden: ${error.message}")
            } catch (error: Exception) {
                Log.e(TAG, "Failed to start recording", error)
                finishWithError(error.message ?: "Die Audioaufnahme konnte nicht gestartet werden.")
            }
        }
    }

    private fun captureAudio(recorder: AudioRecord, bufferSizeBytes: Int) {
        val shortBuffer = ShortArray(bufferSizeBytes / 2)
        var lastNotificationAt = 0L
        try {
            while (isRecording && !Thread.currentThread().isInterrupted) {
                val count = recorder.read(shortBuffer, 0, shortBuffer.size)
                if (count > 0) {
                    val samples = FloatArray(count)
                    var sumSquares = 0.0
                    for (index in 0 until count) {
                        val sample = shortBuffer[index] / 32768.0f
                        samples[index] = sample
                        sumSquares += sample * sample
                    }
                    audioQueue.put(samples)

                    val now = SystemClock.elapsedRealtime()
                    if (now - lastNotificationAt >= 1000L) {
                        val rms = sqrt(sumSquares / count).toFloat()
                        updateNotificationLevel((rms * 10f).coerceIn(0f, 1f))
                        lastNotificationAt = now
                    }
                } else if (count < 0 && isRecording) {
                    Log.e(TAG, "AudioRecord read failed: $count")
                    reportError("Audioaufnahme fehlgeschlagen (AudioRecord $count).")
                    isRecording = false
                }
            }
        } catch (error: InterruptedException) {
            Thread.currentThread().interrupt()
        } catch (error: IllegalStateException) {
            if (isRecording) {
                Log.e(TAG, "Audio capture failed", error)
                reportError("Audioaufnahme wurde unerwartet beendet.")
                isRecording = false
            }
        } finally {
            if (recorder.state == AudioRecord.STATE_INITIALIZED) {
                runCatching { recorder.release() }
            }
            if (audioRecord === recorder) audioRecord = null
            audioQueue.offer(endOfAudio)
        }
    }

    private suspend fun processAudioQueue() {
        try {
            while (true) {
                val chunk = audioQueue.take()
                if (chunk.isEmpty()) break
                val result = whisperRecognizer.transcribeStreaming(chunk, isLast = false)
                if (!result.isSuccess) {
                    reportError(result.error ?: "Transkription fehlgeschlagen.")
                    continue
                }
                if (result.text.isNotBlank()) reportResult(result)
            }

            val finalResult = whisperRecognizer.transcribeStreaming(floatArrayOf(), isLast = true)
            if (!finalResult.isSuccess) {
                reportError(finalResult.error ?: "Abschließende Transkription fehlgeschlagen.")
            } else if (finalResult.text.isNotBlank()) {
                reportResult(finalResult)
            }
        } catch (error: CancellationException) {
            throw error
        } catch (error: Exception) {
            Log.e(TAG, "Audio transcription failed", error)
            reportError(error.message ?: "Transkription fehlgeschlagen.")
        } finally {
            finishService()
        }
    }

    fun stopRecording() {
        if (!isRecording && initializationJob?.isActive != true) return
        isRecording = false
        if (initializationJob?.isActive == true) {
            initializationJob?.cancel()
            processingScope.launch {
                whisperRecognizer.release()
                finishService()
            }
            return
        }
        try {
            audioRecord?.stop()
        } catch (error: IllegalStateException) {
            Log.w(TAG, "AudioRecord was already stopped", error)
        }
    }

    private suspend fun finishWithError(message: String) {
        reportError(message)
        isRecording = false
        audioRecord?.let { recorder ->
            runCatching {
                if (recorder.state == AudioRecord.STATE_INITIALIZED) {
                    recorder.stop()
                    recorder.release()
                }
            }
        }
        audioRecord = null
        processingJob?.cancel()
        audioQueue.offer(endOfAudio)
        whisperRecognizer.release()
        finishService()
    }

    private suspend fun finishService() {
        whisperRecognizer.release()
        withContext(Dispatchers.Main) {
            stopForeground(STOP_FOREGROUND_REMOVE)
            stopSelf()
            finishedCallback?.invoke()
        }
    }

    private fun reportResult(result: TranscriptionResult) {
        mainHandler.post { resultCallback?.invoke(result) }
    }

    private fun reportError(message: String) {
        mainHandler.post { errorCallback?.invoke(message) }
    }

    private fun createNotificationChannel() {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            val channel = NotificationChannel(
                CHANNEL_ID,
                "Spracherkennung",
                NotificationManager.IMPORTANCE_LOW
            ).apply {
                description = "Läuft während der Sprachaufnahme für die Goethe-Simulation."
                setSound(null, null)
            }
            getSystemService(NotificationManager::class.java).createNotificationChannel(channel)
        }
    }

    private fun buildNotification(text: String, progress: Int): Notification =
        NotificationCompat.Builder(this, CHANNEL_ID)
            .setSmallIcon(android.R.drawable.ic_btn_speak_now)
            .setContentTitle("Goethe Sprechen – Aufnahme")
            .setContentText(text)
            .setProgress(100, progress, false)
            .setOngoing(true)
            .setCategory(NotificationCompat.CATEGORY_SERVICE)
            .build()

    private fun updateNotificationLevel(level: Float) {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU &&
            ContextCompat.checkSelfPermission(this, Manifest.permission.POST_NOTIFICATIONS) !=
            PackageManager.PERMISSION_GRANTED
        ) {
            return
        }
        val notification = buildNotification(
            "Aufnahme läuft… ${(level * 100).toInt()}%",
            (level * 100).toInt()
        )
        NotificationManagerCompat.from(this).notify(NOTIFICATION_ID, notification)
    }

    override fun onDestroy() {
        isRecording = false
        initializationJob?.cancel()
        processingJob?.cancel()
        audioRecord?.let { recorder ->
            runCatching {
                if (recorder.state == AudioRecord.STATE_INITIALIZED) recorder.stop()
                recorder.release()
            }
        }
        audioRecord = null
        whisperRecognizer.release()
        processingScope.cancel()
        super.onDestroy()
    }
}
