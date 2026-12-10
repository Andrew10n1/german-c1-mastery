package com.example.work

import android.content.Context
import androidx.work.Constraints
import androidx.work.CoroutineWorker
import androidx.work.ExistingWorkPolicy
import androidx.work.NetworkType
import androidx.work.OneTimeWorkRequestBuilder
import androidx.work.WorkManager
import androidx.work.WorkerParameters
import androidx.work.workDataOf
import com.example.audio.PodcastOfflineStore
import java.io.IOException

/**
 * "Für unterwegs" download (10 Dec 2026, item 10, lane S): fetches ONE podcast episode into
 * [PodcastOfflineStore], only ever enqueued from the learner's tap in PodcastsScreen and only
 * on unmetered Wi-Fi. Unique work per episode: a second tap while one run is active is a no-op.
 */
class PodcastEpisodeDownloadWorker(
    context: Context,
    params: WorkerParameters
) : CoroutineWorker(context, params) {

    override suspend fun doWork(): Result {
        val url = inputData.getString(KEY_URL) ?: return Result.failure()
        val title = inputData.getString(KEY_TITLE).orEmpty()
        val source = inputData.getString(KEY_SOURCE).orEmpty()
        val store = PodcastOfflineStore(applicationContext)
        if (store.fileFor(url) != null) return Result.success()
        val result = store.download(url, title, source) { bytes ->
            setProgress(workDataOf(KEY_BYTES to bytes))
        }
        return result.fold(
            onSuccess = { Result.success() },
            onFailure = { error -> if (error is IOException) Result.retry() else Result.failure() }
        )
    }

    companion object {
        const val KEY_URL = "audioUrl"
        const val KEY_TITLE = "title"
        const val KEY_SOURCE = "sourceName"
        const val KEY_BYTES = "downloadedBytes"

        fun uniqueName(audioUrl: String): String = "podcast-offline-${PodcastOfflineStore.keyFor(audioUrl)}"

        fun enqueue(context: Context, audioUrl: String, title: String, sourceName: String) {
            val request = OneTimeWorkRequestBuilder<PodcastEpisodeDownloadWorker>()
                .setConstraints(
                    Constraints.Builder().setRequiredNetworkType(NetworkType.UNMETERED).build()
                )
                .setInputData(
                    workDataOf(KEY_URL to audioUrl, KEY_TITLE to title, KEY_SOURCE to sourceName)
                )
                .build()
            WorkManager.getInstance(context.applicationContext).enqueueUniqueWork(
                uniqueName(audioUrl), ExistingWorkPolicy.KEEP, request
            )
        }
    }
}
