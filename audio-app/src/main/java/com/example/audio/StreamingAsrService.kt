package com.example.audio

import android.annotation.SuppressLint
import android.app.Notification
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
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
import java.io.File
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.cancel
import kotlinx.coroutines.launch
import kotlinx.coroutines.runBlocking
import kotlinx.coroutines.withContext
import kotlinx.coroutines.withTimeoutOrNull
import java.util.concurrent.atomic.AtomicBoolean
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
        private const val AUDIO_QUEUE_TIMEOUT_MS = 1000L
        private const val ACTION_STOP = "com.example.audio.action.STOP_STREAMING_ASR"
    }

    inner class LocalBinder : Binder() {
        fun service(): StreamingAsrService = this@StreamingAsrService
    }

    private val binder = LocalBinder()
    private val processingScope = CoroutineScope(SupervisorJob() + Dispatchers.IO)
    private val audioQueue = StreamingAudioQueue()
    private val mainHandler = Handler(Looper.getMainLooper())
    private val finished = AtomicBoolean(false)

    @Volatile
    private var isRecording = false
    private var modelFile: File? = null
    private var whisperRecognizer: WhisperRecognizer? = null
    private var foregroundStartError: String? = null
    private var stopRequested = false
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

    override fun onStartCommand(intent: Intent?, flags: Int, startId: Int): Int {
        if (intent?.action == ACTION_STOP) {
            stopRequested = true
            if (isRecording || initializationJob?.isActive == true) {
                stopRecording()
            } else {
                stopForeground(STOP_FOREGROUND_REMOVE)
                stopSelf(startId)
            }
            return START_NOT_STICKY
        }
        foregroundStartError = null
        stopRequested = false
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
            foregroundStartError = "Mikrofonzugriff für den Aufnahmedienst fehlt."
            Log.e(TAG, "Could not promote the service to microphone foreground", error)
        } catch (error: IllegalArgumentException) {
            foregroundStartError = "Der Mikrofon-Aufnahmedienst wird von Android nicht unterstützt."
            Log.e(TAG, "Could not promote the service to microphone foreground", error)
        } catch (error: IllegalStateException) {
            // 5 Dec 2026 audit: API 31+ throws ForegroundServiceStartNotAllowedException
            // (an IllegalStateException) when the app is not allowed to start a
            // foreground service right now. It was uncaught and ended the process.
            foregroundStartError = "Die Aufnahme kann gerade nicht gestartet werden. Öffne die App und versuch es nochmal."
            Log.e(TAG, "Could not promote the service to microphone foreground", error)
        }
        return START_NOT_STICKY
    }

    fun startRecording(
        modelFile: File,
        onResult: (TranscriptionResult) -> Unit,
        onError: (String) -> Unit,
        onFinished: () -> Unit
    ) {
        if (isRecording || initializationJob?.isActive == true) {
            onError("Eine lokale Aufnahme läuft bereits.")
            return
        }

        finished.set(false)
        this.modelFile = modelFile
        resultCallback = onResult
        errorCallback = onError
        finishedCallback = onFinished

        if (stopRequested) {
            rejectStart("Aufnahme wurde beendet.")
            return
        }
        foregroundStartError?.let {
            rejectStart(it)
            return
        }
        if (ContextCompat.checkSelfPermission(this, Manifest.permission.RECORD_AUDIO) !=
            PackageManager.PERMISSION_GRANTED
        ) {
            rejectStart("Mikrofonberechtigung fehlt.")
            return
        }
        if (!modelFile.isFile || modelFile.length() <= 1_000_000L) {
            rejectStart("Das lokale Whisper-Modell fehlt oder ist unvollständig.")
            return
        }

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
            rejectStart("Mikrofonzugriff für den Aufnahmedienst fehlt.")
            return
        } catch (error: IllegalArgumentException) {
            rejectStart("Der Mikrofon-Aufnahmedienst wird von Android nicht unterstützt.")
            return
        } catch (error: IllegalStateException) {
            rejectStart("Die Aufnahme kann gerade nicht gestartet werden. Öffne die App und versuch es nochmal.")
            return
        }

        initializationJob = processingScope.launch {
            try {
                val recognizer = WhisperRecognizer(this@StreamingAsrService, modelFile)
                whisperRecognizer = recognizer
                if (!recognizer.initialize(false)) {
                    val reason = if (WhisperRecognizer.isNativeAvailable) {
                        "Die lokale Transkription startet gerade nicht. Prüfe das Modell oder beende eine andere Transkription."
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
                    finishWithError("Das hat gerade nicht geklappt. Versuch es gleich nochmal.")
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
                finishWithError("Das hat gerade nicht geklappt. Versuch es gleich nochmal.")
            } catch (error: Exception) {
                Log.e(TAG, "Failed to start recording", error)
                finishWithError("Das hat gerade nicht geklappt. Versuch es gleich nochmal.")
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
                    if (!audioQueue.offer(samples, AUDIO_QUEUE_TIMEOUT_MS)) {
                        reportError(
                            "Die Spracherkennung kommt nicht hinterher. Aufnahme wurde beendet, " +
                                "um Speicherverbrauch zu begrenzen; ein Teil des Audios kann fehlen."
                        )
                        isRecording = false
                        break
                    }

                    val now = SystemClock.elapsedRealtime()
                    if (now - lastNotificationAt >= 1000L) {
                        val rms = sqrt(sumSquares / count).toFloat()
                        updateNotificationLevel((rms * 10f).coerceIn(0f, 1f))
                        lastNotificationAt = now
                    }
                } else if (count < 0 && isRecording) {
                    Log.e(TAG, "AudioRecord read failed: $count")
                    reportError("Das hat gerade nicht geklappt. Versuch es gleich nochmal.")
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
            runCatching { audioQueue.finish() }
        }
    }

    private suspend fun processAudioQueue() {
        try {
            processStreamingAudio(
                queue = audioQueue,
                transcribe = { chunk, isLast ->
                    requireNotNull(whisperRecognizer).transcribeStreaming(chunk, isLast)
                },
                onResult = ::reportResult,
                onError = ::reportError
            )
        } catch (error: CancellationException) {
            throw error
        } catch (error: Exception) {
            Log.e(TAG, "Audio transcription failed", error)
            reportError("Das hat gerade nicht geklappt. Versuch es gleich nochmal.")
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
                whisperRecognizer?.release()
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
        audioQueue.clear()
        audioQueue.finish()
        whisperRecognizer?.release()
        finishService()
    }

    private suspend fun finishService() {
        if (!finished.compareAndSet(false, true)) return
        whisperRecognizer?.release()
        whisperRecognizer = null
        withContext(Dispatchers.Main) {
            stopForeground(STOP_FOREGROUND_REMOVE)
            stopSelf()
            finishedCallback?.invoke()
            resultCallback = null
            errorCallback = null
            finishedCallback = null
        }
    }

    private fun rejectStart(message: String) {
        finished.set(true)
        reportError(message)
        mainHandler.post {
            stopForeground(STOP_FOREGROUND_REMOVE)
            finishedCallback?.invoke()
            resultCallback = null
            errorCallback = null
            finishedCallback = null
            stopSelf()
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
            .addAction(
                android.R.drawable.ic_media_pause,
                "Aufnahme stoppen",
                PendingIntent.getService(
                    this,
                    NOTIFICATION_ID,
                    Intent(this, StreamingAsrService::class.java).setAction(ACTION_STOP),
                    PendingIntent.FLAG_UPDATE_CURRENT or
                        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.M) PendingIntent.FLAG_IMMUTABLE else 0
                )
            )
            .build()

    // POST_NOTIFICATIONS is checked below on API 33+ (not required earlier); lint cannot
    // see through the combined SDK_INT/permission guard and reports MissingPermission.
    @SuppressLint("MissingPermission")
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
        val initialization = initializationJob
        val processing = processingJob
        val recorder = audioRecord
        val capture = captureThread
        val recognizer = whisperRecognizer

        initialization?.cancel()
        processing?.cancel()
        audioQueue.clear()
        runCatching { audioQueue.finish() }
        audioRecord = null
        captureThread = null
        whisperRecognizer = null
        processingScope.cancel()

        // AudioRecord and native Whisper teardown can block while a read or JNI
        // transcription unwinds. Never wait for those operations on the main
        // service lifecycle thread.
        Thread({
            runCatching {
                if (recorder?.state == AudioRecord.STATE_INITIALIZED) recorder.stop()
            }
            capture?.interrupt()
            if (capture != null && capture !== Thread.currentThread()) {
                runCatching { capture.join(1_500L) }
                if (capture.isAlive) {
                    runCatching {
                        if (recorder?.state == AudioRecord.STATE_INITIALIZED) recorder.release()
                    }
                    runCatching { capture.join(1_000L) }
                }
            }

            // Wait until cancelled initialization/transcription has left JNI
            // before releasing its native recognizer context. N-D-03: the joins
            // are bounded — an unresponsive recognizer used to block this
            // teardown thread forever and leak the service.
            runCatching {
                runBlocking {
                    withTimeoutOrNull(2_000L) {
                        initialization?.join()
                        processing?.join()
                    }
                }
            }
            runCatching { recognizer?.release() }
        }, "asr-service-teardown").apply {
            isDaemon = true
            start()
        }
        super.onDestroy()
    }
}
