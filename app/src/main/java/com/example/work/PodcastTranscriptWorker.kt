package com.example.work

import android.app.Notification
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import android.content.pm.ServiceInfo
import android.os.Build
import androidx.core.app.NotificationCompat
import androidx.work.ForegroundInfo
import com.example.MainActivity
import com.example.R
import kotlinx.coroutines.NonCancellable
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.withContext
import java.util.concurrent.ConcurrentHashMap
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
 *
 * 14 Dec 2026 (owner decision): the run is a foreground service (WorkManager's `setForeground`, type dataSync) with a
 * progress notification and an "Abbrechen" action. Cancel by the learner ([cancelByUser], also the in-app button) throws
 * the partial state away via `discardPartial`; a stop by the system keeps it for the resume. Everything stays on the device.
 */
class PodcastTranscriptWorker(
    context: Context,
    params: WorkerParameters
) : CoroutineWorker(context, params) {

    override suspend fun doWork(): Result {
        val episode = episodeFromData(inputData) ?: return Result.failure()
        val repo = PodcastLocalAsrRepository(applicationContext)
        if (repo.cached(episode) != null) return Result.success()
        try {
            return transcribe(episode, repo)
        } catch (cancelled: CancellationException) {
            if (userCancelled.remove(episode.audioUrl) != null) {
                withContext(NonCancellable) { repo.discardPartial(episode.audioUrl) }
            }
            throw cancelled
        }
    }

    private suspend fun transcribe(episode: PodcastEpisodeItem, repo: PodcastLocalAsrRepository): Result {
        var shown: TranscriptNotificationState? = null
        suspend fun show(phase: String?, fraction: Float?) {
            val next = TranscriptNotificationModel.of(phase, fraction, episode.title)
            if (!TranscriptNotificationModel.shouldUpdate(shown, next)) return
            shown = next
            // Android 12+ refuses a foreground start from the background (e.g. a Wi-Fi-only job that begins while the app
            // is closed). The transcription then simply runs as plain background work and still resumes after a stop.
            runCatching { setForeground(foregroundInfo(episode.audioUrl, next)) }
        }
        show("PUBLISHER_CHECK", null)
        return coroutineScope {
            val reporter = launch {
                repo.status.collect {
                    if (it.audioUrl == null || it.audioUrl == episode.audioUrl || it.phase == "MODEL_DOWNLOAD") {
                        setProgress(workDataOf(KEY_PHASE to it.phase, KEY_PROGRESS to (it.progress ?: -1f)))
                        show(it.phase, it.progress)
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

    private fun foregroundInfo(audioUrl: String, state: TranscriptNotificationState): ForegroundInfo {
        val ctx = applicationContext
        val notification = buildNotification(ctx, id.hashCode(), audioUrl, state)
        return if (Build.VERSION.SDK_INT >= 29) {
            ForegroundInfo(NOTIFICATION_ID, notification, ServiceInfo.FOREGROUND_SERVICE_TYPE_DATA_SYNC)
        } else {
            ForegroundInfo(NOTIFICATION_ID, notification)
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
        const val CHANNEL_ID = "transcript_progress"
        const val NOTIFICATION_ID = 7301

        /** Episodes whose run the learner cancelled; the worker discards their partial state when it unwinds. */
        private val userCancelled = ConcurrentHashMap<String, Boolean>()

        private fun ensureChannel(context: Context) {
            if (Build.VERSION.SDK_INT < 26) return
            val manager = context.getSystemService(Context.NOTIFICATION_SERVICE) as? NotificationManager ?: return
            manager.createNotificationChannel(
                NotificationChannel(CHANNEL_ID, "Transkription auf dem Gerät", NotificationManager.IMPORTANCE_LOW).apply {
                    description = "Fortschritt, solange ein Podcast-Transkript auf diesem Gerät erstellt wird"
                    setShowBadge(false)
                }
            )
        }

        internal fun buildNotification(context: Context, requestCode: Int, audioUrl: String, state: TranscriptNotificationState): Notification {
            ensureChannel(context)
            val open = PendingIntent.getActivity(
                context, 0,
                Intent(context, MainActivity::class.java).apply { flags = Intent.FLAG_ACTIVITY_SINGLE_TOP or Intent.FLAG_ACTIVITY_CLEAR_TOP },
                PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
            )
            val cancel = PendingIntent.getBroadcast(
                context, requestCode,
                Intent(context, TranscriptCancelReceiver::class.java).putExtra(TranscriptCancelReceiver.EXTRA_AUDIO_URL, audioUrl),
                PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
            )
            val builder = NotificationCompat.Builder(context, CHANNEL_ID)
                .setSmallIcon(R.drawable.ic_reminder_mask)
                .setContentTitle(state.title)
                .setContentText(state.text)
                .setOnlyAlertOnce(true)
                .setOngoing(true)
                .setContentIntent(open)
                .addAction(0, "Abbrechen", cancel)
            if (state.percent != null) builder.setProgress(100, state.percent, false) else builder.setProgress(0, 0, true)
            return builder.build()
        }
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

        /**
         * Learner cancel (in-app button and notification action): stops the work and discards the partial state. Blocks on a
         * WorkManager lookup, so call it off the main thread ([cancel] does).
         */
        fun cancelByUser(context: Context, audioUrl: String) {
            val app = context.applicationContext
            val manager = WorkManager.getInstance(app)
            val name = uniqueName(audioUrl)
            val running = runCatching { manager.getWorkInfosForUniqueWork(name).get().any { it.state == androidx.work.WorkInfo.State.RUNNING } }
                .getOrDefault(false)
            if (running) userCancelled[audioUrl] = true
            manager.cancelUniqueWork(name)
            // Not running (waiting for Wi-Fi or charging): nobody else will clean up.
            if (!running) PodcastLocalAsrRepository(app).discardPartial(audioUrl)
        }

        fun cancel(context: Context, audioUrl: String) {
            val app = context.applicationContext
            Thread { cancelByUser(app, audioUrl) }.start()
        }
    }
}
