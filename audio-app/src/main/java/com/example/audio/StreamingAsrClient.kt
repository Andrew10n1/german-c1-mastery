package com.example.audio

import com.example.domain.model.userFacingGerman
import android.Manifest
import android.content.ComponentName
import android.content.Context
import android.content.Intent
import android.content.ServiceConnection
import android.content.pm.PackageManager
import android.os.IBinder
import androidx.core.content.ContextCompat
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.asStateFlow
import java.io.File

data class StreamingAsrState(
    val isRecording: Boolean = false,
    val hasAttempted: Boolean = false,
    val transcript: String = "",
    val error: String? = null,
    // Track H2 (6 Dec 2026, Instinct): word-level alignment accumulated across
    // the recording's streaming windows; timestamps are recording-global (the
    // native side adds its window offset). Empty when the build emits none.
    val alignedWords: List<AlignedWord> = emptyList()
)

class StreamingAsrClient(context: Context) {
    private val appContext = context.applicationContext
    private val mutableState = MutableStateFlow(StreamingAsrState())
    val state = mutableState.asStateFlow()

    private var service: StreamingAsrService? = null
    private var bound = false
    private var closed = false
    private var pendingModel: File? = null
    // D-54 (29 Nov 2026): transcriptParts is touched from the UI thread
    // (start/clearTranscript) and from the service's onResult callback —
    // a plain list is not safe across those threads.
    private val transcriptPartsLock = Any()
    private val transcriptParts = mutableListOf<String>()
    private val alignedWordParts = mutableListOf<AlignedWord>()
    private val serviceIntent = Intent(appContext, StreamingAsrService::class.java)

    private val connection = object : ServiceConnection {
        override fun onServiceConnected(name: ComponentName?, binder: IBinder?) {
            if (closed) return
            service = (binder as? StreamingAsrService.LocalBinder)?.service()
            startPendingRecording()
        }

        override fun onServiceDisconnected(name: ComponentName?) {
            service = null
            mutableState.value = mutableState.value.copy(
                isRecording = false,
                error = "Der lokale Aufnahmedienst wurde unerwartet getrennt."
            )
        }
    }

    fun start(modelFile: File) {
        if (mutableState.value.isRecording) return
        if (ContextCompat.checkSelfPermission(appContext, Manifest.permission.RECORD_AUDIO) !=
            PackageManager.PERMISSION_GRANTED
        ) {
            mutableState.value = StreamingAsrState(
                hasAttempted = true,
                error = "Mikrofonberechtigung fehlt."
            )
            return
        }
        if (!modelFile.isFile || modelFile.length() <= MIN_MODEL_BYTES) {
            mutableState.value = StreamingAsrState(
                hasAttempted = true,
                error = "Das lokale Whisper-Modell fehlt oder ist unvollständig."
            )
            return
        }
        PodcastLocalAsrRepository(appContext).capacityError()?.let { message ->
            mutableState.value = StreamingAsrState(hasAttempted = true, error = message)
            return
        }

        closed = false
        synchronized(transcriptPartsLock) {
            transcriptParts.clear()
            alignedWordParts.clear()
        }
        pendingModel = modelFile
        mutableState.value = StreamingAsrState(isRecording = true, hasAttempted = true)
        try {
            ContextCompat.startForegroundService(appContext, serviceIntent)
            if (!bound) {
                bound = appContext.bindService(serviceIntent, connection, Context.BIND_AUTO_CREATE)
            }
            if (!bound) {
                pendingModel = null
                appContext.stopService(serviceIntent)
                mutableState.value = StreamingAsrState(
                    hasAttempted = true,
                    error = "Das hat gerade nicht geklappt. Versuch es gleich nochmal."
                )
            }
        } catch (error: Exception) {
            pendingModel = null
            if (bound) {
                appContext.unbindService(connection)
                bound = false
            }
            appContext.stopService(serviceIntent)
            mutableState.value = StreamingAsrState(
                hasAttempted = true,
                error = error.userFacingGerman("Das hat gerade nicht geklappt. Versuch es gleich nochmal.")
            )
        }
    }

    fun stop() {
        pendingModel = null
        service?.stopRecording()
    }

    fun clearTranscript() {
        synchronized(transcriptPartsLock) {
            transcriptParts.clear()
            alignedWordParts.clear()
        }
        mutableState.value = StreamingAsrState()
    }

    fun close() {
        closed = true
        pendingModel = null
        val wasRecording = mutableState.value.isRecording
        service?.stopRecording()
        if (bound) {
            appContext.unbindService(connection)
            bound = false
        }
        if (!wasRecording) appContext.stopService(serviceIntent)
        service = null
    }

    private fun startPendingRecording() {
        val model = pendingModel ?: return
        pendingModel = null
        val boundService = service ?: run {
            mutableState.value = mutableState.value.copy(
                isRecording = false,
                error = "Das hat gerade nicht geklappt. Versuch es gleich nochmal."
            )
            return
        }
        boundService.startRecording(
            modelFile = model,
            onResult = { result ->
                if (result.text.isNotBlank() || result.words.isNotEmpty()) {
                    // D-54: the append and the join run under the same lock —
                    // a concurrent clear between them used to lose or duplicate text.
                    synchronized(transcriptPartsLock) {
                        if (result.text.isNotBlank()) transcriptParts += result.text.trim()
                        alignedWordParts += result.words
                        mutableState.value = mutableState.value.copy(
                            transcript = transcriptParts.joinToString(" "),
                            alignedWords = alignedWordParts.toList()
                        )
                    }
                }
            },
            onError = { message ->
                mutableState.value = mutableState.value.copy(error = message)
            },
            onFinished = {
                mutableState.value = mutableState.value.copy(isRecording = false)
            }
        )
    }

    private companion object {
        const val MIN_MODEL_BYTES = 1_000_000L
    }
}
