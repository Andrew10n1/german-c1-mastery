package com.example.work

import android.content.Context
import androidx.work.Constraints
import androidx.work.CoroutineWorker
import androidx.work.Data
import androidx.work.ExistingWorkPolicy
import androidx.work.NetworkType
import androidx.work.OneTimeWorkRequestBuilder
import androidx.work.WorkManager
import androidx.work.WorkerParameters
import androidx.work.workDataOf
import com.example.audio.PodcastEpisodeItem
import com.example.audio.PodcastLocalAsrRepository
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.launch

/**
 * "Transkript vorbereiten" (8 Dec 2026): runs the on-device Whisper transcription for ONE episode, only ever
 * enqueued from the learner's tap (never from playback, discovery or a schedule). Installs the checksum-verified
 * model first when it is missing (the card states that cost before the tap). The result lands in the
 * durable [com.example.audio.TranscriptCache] labelled AI_GENERATED. The repository saves text after every
 * chunk and keeps the downloaded audio, so when WorkManager stops this worker (constraints lost, time limit,
 * process death) the next run resumes instead of starting over.
 */
class PodcastTranscriptWorker(
    context: Context,
    params: WorkerParameters
) : CoroutineWorker(context, params) {

    override suspend fun doWork(): Result {
        val episode = episodeFromData(inputData) ?: return Result.failure()
        val repo = PodcastLocalAsrRepository(applicationContext)
        if (repo.cached(episode) != null) return Result.success()
        return coroutineScope {
            val reporter = launch {
                repo.status.collect {
                    if (it.audioUrl == null || it.audioUrl == episode.audioUrl || it.phase == "MODEL_DOWNLOAD") {
                        setProgress(workDataOf(KEY_PHASE to it.phase, KEY_PROGRESS to (it.progress ?: -1f)))
                    }
                }
            }
            try {
                if (!repo.modelReady) {
                    setProgress(workDataOf(KEY_PHASE to "MODEL_DOWNLOAD", KEY_PROGRESS to -1f))
                    val model = repo.downloadModelExplicitly()
                    if (model.isFailure) return@coroutineScope retryOrFail(model.exceptionOrNull()?.message)
                }
                repo.createLocalTranscript(episode).fold(
                    onSuccess = { Result.success() },
                    onFailure = { retryOrFail(it.message) }
                )
            } finally {
                reporter.cancel()
            }
        }
    }

    private fun retryOrFail(message: String?): Result =
        if (runAttemptCount < MAX_ATTEMPTS) Result.retry()
        else Result.failure(workDataOf(KEY_ERROR to (message ?: "Das hat gerade nicht geklappt. Versuch es gleich nochmal.")))

    companion object {
        const val KEY_PHASE = "phase"
        const val KEY_PROGRESS = "progress"
        const val KEY_ERROR = "error"
        private const val MAX_ATTEMPTS = 4
        private const val KEY_FEED = "feedId"
        private const val KEY_SOURCE_NAME = "sourceName"
        private const val KEY_TITLE = "title"
        private const val KEY_AUDIO = "audioUrl"
        private const val KEY_SOURCE_URL = "sourceUrl"
        private const val KEY_DURATION = "durationLabel"

        fun uniqueName(audioUrl: String): String = "podcast_transcript_" + PodcastLocalAsrRepository.cacheKey(audioUrl).take(24)

        /** Wi-Fi only = unmetered network (else any connection); charging only is optional. Storage must not be low. */
        fun constraints(wifiOnly: Boolean, chargingOnly: Boolean): Constraints = Constraints.Builder()
            .setRequiredNetworkType(if (wifiOnly) NetworkType.UNMETERED else NetworkType.CONNECTED)
            .setRequiresCharging(chargingOnly)
            .setRequiresStorageNotLow(true)
            .build()

        fun inputData(episode: PodcastEpisodeItem): Data = workDataOf(
            KEY_FEED to episode.feedId, KEY_SOURCE_NAME to episode.sourceName, KEY_TITLE to episode.title,
            KEY_AUDIO to episode.audioUrl, KEY_SOURCE_URL to episode.sourceUrl, KEY_DURATION to episode.durationLabel
        )

        fun episodeFromData(data: Data): PodcastEpisodeItem? {
            val audio = data.getString(KEY_AUDIO)?.takeIf { it.isNotBlank() } ?: return null
            return PodcastEpisodeItem(
                feedId = data.getString(KEY_FEED).orEmpty(), sourceName = data.getString(KEY_SOURCE_NAME).orEmpty(),
                title = data.getString(KEY_TITLE).orEmpty(), audioUrl = audio, pubDate = "",
                durationLabel = data.getString(KEY_DURATION).orEmpty(), summaryDe = "",
                sourceUrl = data.getString(KEY_SOURCE_URL)
            )
        }

        /** Only call from the learner's explicit tap. KEEP: a second tap never starts a second job for the same episode. */
        fun enqueue(context: Context, episode: PodcastEpisodeItem, wifiOnly: Boolean, chargingOnly: Boolean) {
            val request = OneTimeWorkRequestBuilder<PodcastTranscriptWorker>()
                .setConstraints(constraints(wifiOnly, chargingOnly))
                .setInputData(inputData(episode))
                .build()
            WorkManager.getInstance(context.applicationContext)
                .enqueueUniqueWork(uniqueName(episode.audioUrl), ExistingWorkPolicy.KEEP, request)
        }

        fun cancel(context: Context, audioUrl: String) {
            WorkManager.getInstance(context.applicationContext).cancelUniqueWork(uniqueName(audioUrl))
        }
    }
}
