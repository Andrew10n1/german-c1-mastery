package com.example.work

import android.content.Context
import androidx.work.Constraints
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

/**
 * Prefetches the local Whisper model over unmetered (Wi-Fi) network in the
 * background, so the first shadowing session doesn't stall on a 210 MB download.
 * Reuses the existing exclusive, checksum-verified download path; a cellular
 * device simply never runs this and downloads explicitly instead.
 */
class WhisperPrefetchWorker(
    context: Context,
    params: WorkerParameters
) : CoroutineWorker(context, params) {

    override suspend fun doWork(): Result {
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
        fun enqueue(context: Context) {
            val request = OneTimeWorkRequestBuilder<WhisperPrefetchWorker>()
                .setConstraints(
                    Constraints.Builder()
                        .setRequiredNetworkType(NetworkType.UNMETERED)
                        .setRequiresStorageNotLow(true)
                        .build()
                )
                .build()
            WorkManager.getInstance(context).enqueueUniqueWork(
                "whisper_model_prefetch",
                ExistingWorkPolicy.KEEP,
                request
            )
        }
    }
}
