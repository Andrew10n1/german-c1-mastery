package com.example.work

import android.app.Notification
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.Manifest
import android.content.Context
import android.content.pm.PackageManager
import android.content.Intent
import android.content.pm.ServiceInfo
import android.os.Build
import androidx.core.app.NotificationCompat
import androidx.core.content.ContextCompat
import androidx.work.ForegroundInfo
import com.example.MainActivity
import com.example.R
import kotlinx.coroutines.CancellationException
import java.util.UUID
import java.util.concurrent.Executors
import java.util.concurrent.TimeUnit
import kotlinx.coroutines.runBlocking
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
 * enqueued from the learner's tap (never from playback, discovery or a schedule). It never installs the model;
 * that requires a separate explicit Wi-Fi download in Profil. The result lands in the
 * durable [com.example.audio.TranscriptCache] labelled AI_GENERATED. The repository saves text after every
 * chunk and keeps the downloaded audio, so when WorkManager stops this worker (constraints lost, time limit,
 * process death) the next run resumes instead of starting over.
 *
 * 14 Dec 2026 (owner decision): the run is a foreground service (WorkManager's `setForeground`, type dataSync) with a
 * progress notification and an "Abbrechen" action. Cancel by the learner ([cancel], also the in-app button) throws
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
        requiredModelError(repo.modelReady)?.let { return Result.failure(workDataOf(KEY_ERROR to it)) }
        return transcribe(episode, repo)
    }

    private suspend fun transcribe(episode: PodcastEpisodeItem, repo: PodcastLocalAsrRepository): Result {
        var shown: TranscriptNotificationState? = null
        suspend fun show(phase: String?, fraction: Float?) {
            val next = TranscriptNotificationModel.of(phase, fraction, episode.title)
            if (!TranscriptNotificationModel.shouldUpdate(shown, next)) return
            setForeground(foregroundInfo(episode.audioUrl, next))
            shown = next
        }
        try {
            show("PUBLISHER_CHECK", null)
        } catch (cancelled: CancellationException) {
            throw cancelled
        } catch (_: IllegalStateException) {
            return retryOrFail("Öffne die App erneut, damit die Vorbereitung mit einer Benachrichtigung starten kann.")
        } catch (_: SecurityException) {
            return Result.failure(workDataOf(KEY_ERROR to "Die Vorbereitung konnte nicht als Vordergrunddienst starten."))
        }
        return coroutineScope {
            val reporter = launch {
                repo.status.collect {
                    if (it.audioUrl == episode.audioUrl && it.phase in setOf("PUBLISHER_CHECK", "AUDIO_DOWNLOAD", "DECODING", "TRANSCRIBING")) {
                        setProgress(workDataOf(KEY_PHASE to it.phase, KEY_PROGRESS to (it.progress ?: -1f)))
                        val next = TranscriptNotificationModel.of(it.phase, it.progress, episode.title)
                        if (TranscriptNotificationModel.shouldUpdate(shown, next)) {
                            try {
                                setForeground(foregroundInfo(episode.audioUrl, next))
                                shown = next
                            } catch (cancelled: CancellationException) {
                                throw cancelled
                            } catch (error: IllegalStateException) {
                                android.util.Log.w("PodcastTranscript", "Could not refresh foreground progress", error)
                            } catch (error: SecurityException) {
                                android.util.Log.w("PodcastTranscript", "Foreground progress not allowed", error)
                            }
                        }
                    }
                }
            }
            try {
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
        val notificationId = id.hashCode() and Int.MAX_VALUE
        val notification = buildNotification(ctx, id, audioUrl, state)
        return if (Build.VERSION.SDK_INT >= 29) {
            ForegroundInfo(notificationId, notification, ServiceInfo.FOREGROUND_SERVICE_TYPE_DATA_SYNC)
        } else {
            ForegroundInfo(notificationId, notification)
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
        internal fun notificationsVisible(context: Context): Boolean =
            (Build.VERSION.SDK_INT < 33 || ContextCompat.checkSelfPermission(context, Manifest.permission.POST_NOTIFICATIONS) == PackageManager.PERMISSION_GRANTED) &&
                androidx.core.app.NotificationManagerCompat.from(context).areNotificationsEnabled()

        internal fun requiredModelError(ready: Boolean): String? = if (ready) null else
            "Lade zuerst das Sprachmodell (ca. 190 MB, nur im WLAN) unter Profil → Offline-Spracherkennung."
        // User commands serialize enqueue and cleanup. A retry tap cannot start while a cancel is clearing files.
        private val commands = Executors.newSingleThreadExecutor()
        private const val COMMAND_TIMEOUT_SECONDS = 3L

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

        internal fun buildNotification(context: Context, workId: UUID, audioUrl: String, state: TranscriptNotificationState): Notification {
            ensureChannel(context)
            val open = PendingIntent.getActivity(
                context, 0,
                Intent(context, MainActivity::class.java).apply { flags = Intent.FLAG_ACTIVITY_SINGLE_TOP or Intent.FLAG_ACTIVITY_CLEAR_TOP },
                PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
            )
            val cancel = PendingIntent.getBroadcast(
                context, workId.hashCode(),
                Intent(context, TranscriptCancelReceiver::class.java)
                    .setData(android.net.Uri.parse("sonare://transcription/$workId"))
                    .putExtra(TranscriptCancelReceiver.EXTRA_AUDIO_URL, audioUrl)
                    .putExtra(TranscriptCancelReceiver.EXTRA_WORK_ID, workId.toString()),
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
            val app = context.applicationContext
            commands.execute {
                try {
                    WorkManager.getInstance(app)
                        .enqueueUniqueWork(uniqueName(episode.audioUrl), ExistingWorkPolicy.KEEP, request)
                        .result.get(COMMAND_TIMEOUT_SECONDS, TimeUnit.SECONDS)
                } catch (error: Exception) {
                    android.util.Log.w("PodcastTranscript", "Could not enqueue preparation", error)
                }
            }
        }

        fun cancel(context: Context, audioUrl: String, workId: UUID, done: () -> Unit = {}) {
            val app = context.applicationContext
            commands.execute {
                try {
                    val manager = WorkManager.getInstance(app)
                    val latest = manager.getWorkInfosForUniqueWork(uniqueName(audioUrl)).get(COMMAND_TIMEOUT_SECONDS, TimeUnit.SECONDS)
                        .firstOrNull { !it.state.isFinished }
                    if (latest?.id != workId) {
                        done()
                        return@execute
                    }
                    manager.cancelWorkById(workId).result.get(COMMAND_TIMEOUT_SECONDS, TimeUnit.SECONDS)
                } catch (error: Exception) {
                    android.util.Log.w("PodcastTranscript", "Could not cancel preparation", error)
                    done()
                    return@execute
                }
                done() // Allow the receiver to finish after cancellation has been recorded.
                // Wait for any active writer to unwind before touching its files.
                runBlocking { PodcastLocalAsrRepository(app).discardInterruptedTranscript(audioUrl) }
            }
        }
    }
}
