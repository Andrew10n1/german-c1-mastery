package com.example.work

import android.content.Context
import androidx.work.Constraints
import androidx.work.Data
import androidx.work.workDataOf
import androidx.work.CoroutineWorker
import androidx.work.ExistingWorkPolicy
import androidx.work.NetworkType
import androidx.work.OneTimeWorkRequestBuilder
import androidx.work.WorkManager
import androidx.work.WorkerParameters
import com.example.audio.PodcastLocalAsrRepository
import com.example.data.settings.contentDataStore
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.map

/** Resumable model download scheduled only from the explicit Profil action. */
class WhisperPrefetchWorker(
    context: Context,
    params: WorkerParameters
) : CoroutineWorker(context, params) {

    override suspend fun doWork(): Result {
        // Older versions queued this worker automatically. Their persisted inputs have no explicit request.
        if (!hasDownloadRequest(inputData)) return Result.success()
        val consent = applicationContext.contentDataStore.data
            .map { it[com.example.data.settings.ContentPrefs.VOICE_RECORDING_CONSENT] ?: false }
            .first()
        if (!consent) return Result.success()

        val result = PodcastLocalAsrRepository(applicationContext).downloadModelExplicitly()
        return result.fold(
            onSuccess = { Result.success() },
            onFailure = { if (runAttemptCount < 3) Result.retry() else Result.failure() }
        )
    }

    companion object {
        private const val EXPLICIT_DOWNLOAD = "whisper_model_explicit_download"
        internal fun explicitDownloadInput(): Data = workDataOf(EXPLICIT_DOWNLOAD to true)
        internal fun hasDownloadRequest(data: Data): Boolean = data.getBoolean(EXPLICIT_DOWNLOAD, false)

        fun enqueue(context: Context) {
            val request = OneTimeWorkRequestBuilder<WhisperPrefetchWorker>()
                .setConstraints(
                    Constraints.Builder()
                        .setRequiredNetworkType(NetworkType.UNMETERED)
                        .setRequiresStorageNotLow(true)
                        .build()
                )
                .setInputData(explicitDownloadInput())
                .build()
            WorkManager.getInstance(context).enqueueUniqueWork(
                "whisper_model_explicit_download",
                ExistingWorkPolicy.KEEP,
                request
            )
        }
    }
}
