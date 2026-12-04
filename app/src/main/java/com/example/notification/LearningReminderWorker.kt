package com.example.notification

import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import android.os.Build
import androidx.core.app.NotificationCompat
import androidx.work.CoroutineWorker
import androidx.work.ExistingPeriodicWorkPolicy
import androidx.work.PeriodicWorkRequestBuilder
import androidx.work.WorkManager
import androidx.work.WorkerParameters
import com.example.MainActivity
import com.example.R
import com.example.data.local.AppDatabase
import com.example.data.settings.contentDataStore
import kotlinx.coroutines.flow.first
import java.io.IOException
import java.util.Calendar
import java.util.concurrent.TimeUnit

class LearningReminderWorker(
    private val appContext: Context,
    workerParams: WorkerParameters
) : CoroutineWorker(appContext, workerParams) {

    override suspend fun doWork(): Result {
        // N-C-01: a corrupt preferences file throws here and turned the whole
        // reminder run into a failure; retry instead of giving up.
        val prefs = try {
            appContext.contentDataStore.data.first()
        } catch (error: IOException) {
            return Result.retry()
        }
        val config = NotificationPreferences(
            remindersEnabled = prefs[com.example.data.settings.ContentPrefs.REMINDERS_ENABLED] ?: true,
            reminderHour = prefs[com.example.data.settings.ContentPrefs.REMINDER_HOUR] ?: 19,
            reminderMinute = prefs[com.example.data.settings.ContentPrefs.REMINDER_MINUTE] ?: 0,
            quietHoursStartHour = prefs[com.example.data.settings.ContentPrefs.QUIET_HOURS_START] ?: 22,
            quietHoursEndHour = prefs[com.example.data.settings.ContentPrefs.QUIET_HOURS_END] ?: 7
        )

        if (!config.remindersEnabled) {
            return Result.success()
        }

        val currentHour = Calendar.getInstance().get(Calendar.HOUR_OF_DAY)
        if (config.isQuietHour(currentHour)) {
            // Respect quiet hours without disturbing the user (master spec §31)
            return Result.success()
        }

        // Real numbers, read at notification time: a stale due-count is worse than none.
        val db = AppDatabase.getInstance(appContext)
        val dueCount = runCatching { db.diagnosticDao().getDueSrsCount(System.currentTimeMillis()) }
            .getOrDefault(0)

        // Comeback nudge (4 Dec 2026, Instinct): exactly day 3 and day 7 of silence
        // get calm re-engagement copy; any failure falls back to the normal reminder.
        val nudgeTier = runCatching {
            val days = db.diagnosticDao().observeDailyActivity().first().map { it.epochDay }
            val today = (System.currentTimeMillis() +
                java.util.TimeZone.getDefault().getOffset(System.currentTimeMillis())) / 86_400_000L
            val state = com.example.domain.engine.ComebackPolicy.analyze(days, today)
            com.example.domain.engine.ComebackPolicy.nudgeTierOnDay(state.absenceDays)
        }.getOrDefault(com.example.domain.engine.ComebackPolicy.ReminderTier.NORMAL)

        // Skip the nudge when the learner already studied today, and thin it out the longer
        // they have been away (ReminderPolicy). Integration s2: the comeback day-3 and day-7
        // nudges are exact-day messages and bypass the thinning, otherwise day 7 would be
        // dropped on most days. A missing config sends as before.
        if (nudgeTier == com.example.domain.engine.ComebackPolicy.ReminderTier.NORMAL) {
            val lastActive = runCatching { db.diagnosticDao().getControllerConfigOnce()?.lastActiveEpochDay }.getOrNull()
            if (lastActive != null) {
                val now = System.currentTimeMillis()
                val today = (now + java.util.TimeZone.getDefault().getOffset(now)) / 86_400_000L
                if (!ReminderPolicy.shouldSend(today, lastActive)) return Result.success()
            }
        }

        sendLearningReminderNotification(dueCount, nudgeTier)
        return Result.success()
    }

    private fun sendLearningReminderNotification(
        dueReviews: Int,
        nudgeTier: com.example.domain.engine.ComebackPolicy.ReminderTier = com.example.domain.engine.ComebackPolicy.ReminderTier.NORMAL
    ) {
        val notificationManager = appContext.getSystemService(Context.NOTIFICATION_SERVICE) as? NotificationManager
            ?: return

        val channelId = CHANNEL_ID
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            val channel = NotificationChannel(
                channelId,
                "C1-Lernimpulse & Wiederholungen",
                NotificationManager.IMPORTANCE_DEFAULT
            ).apply {
                description = "Erinnerungen für die tägliche Session und fällige Wortschatz-Wiederholungen"
            }
            notificationManager.createNotificationChannel(channel)
        }

        // 2 Dec 2026 (Instinct): on Android 13+ notify() without the runtime
        // permission is dropped silently; skip the work explicitly instead.
        if (Build.VERSION.SDK_INT >= 33 &&
            androidx.core.content.ContextCompat.checkSelfPermission(
                appContext,
                android.Manifest.permission.POST_NOTIFICATIONS
            ) != android.content.pm.PackageManager.PERMISSION_GRANTED
        ) {
            return
        }

        val launchIntent = Intent(appContext, MainActivity::class.java).apply {
            flags = Intent.FLAG_ACTIVITY_SINGLE_TOP or Intent.FLAG_ACTIVITY_CLEAR_TOP
            // Item 11: a tap lands in the due reviews, not at the app root.
            action = com.example.NavRoutes.ACTION_OPEN_REVIEWS
            putExtra(com.example.EXTRA_OPEN_DESTINATION, com.example.DEST_REVIEWS)
        }
        val pendingIntent = PendingIntent.getActivity(
            appContext,
            0,
            launchIntent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )

        val bodyText = if (dueReviews > 1) {
            "$dueReviews Wiederholungen sind fällig — heute ein Impuls, kein Druck."
        } else if (dueReviews == 1) {
            "1 Wiederholung ist fällig — heute ein Impuls, kein Druck."
        } else {
            "Dein täglicher Sprachfokus steht bereit. Ohne Druck, in deinem Tempo."
        }
        val nudge = com.example.domain.engine.ComebackPolicy.nudgeCopy(nudgeTier)
        val titleText = nudge?.first ?: if (dueReviews > 1) "Ä · $dueReviews Wiederholungen warten" else if (dueReviews == 1) "Ä · 1 Wiederholung wartet" else "Ä · Dein Tag auf der Bühne"
        val shownBody = nudge?.second ?: bodyText
        val notification = NotificationCompat.Builder(appContext, channelId)
            .setSmallIcon(R.drawable.ic_reminder_mask)
            .setContentTitle(titleText)
            .setContentText(shownBody)
            .setStyle(NotificationCompat.BigTextStyle().bigText(shownBody))
            .setContentIntent(pendingIntent)
            .setAutoCancel(true)
            .setCategory(NotificationCompat.CATEGORY_REMINDER)
            .build()

        notificationManager.notify(NOTIFICATION_ID, notification)
    }

    companion object {
        const val CHANNEL_ID = "c1_learning_reminders"
        const val NOTIFICATION_ID = 2001
        const val WORK_NAME = "c1_daily_learning_reminder"
    }
}

object LearningReminderScheduler {

    fun scheduleOrUpdate(context: Context, preferences: NotificationPreferences) {
        val workManager = WorkManager.getInstance(context)
        if (!preferences.remindersEnabled) {
            workManager.cancelUniqueWork(LearningReminderWorker.WORK_NAME)
            workManager.cancelUniqueWork(EveningLightReviewWorker.WORK_NAME)
            return
        }

        val initialDelay = preferences.calculateInitialDelayMillis()
        val workRequest = PeriodicWorkRequestBuilder<LearningReminderWorker>(24, TimeUnit.HOURS)
            .setInitialDelay(initialDelay, TimeUnit.MILLISECONDS)
            .addTag("c1_learning_reminder")
            .build()

        workManager.enqueueUniquePeriodicWork(
            LearningReminderWorker.WORK_NAME,
            ExistingPeriodicWorkPolicy.UPDATE,
            workRequest
        )

        // Evening light review (4 Dec 2026, Instinct): separate periodic work so
        // either reminder can be cancelled without touching the other.
        if (preferences.eveningLightReviewEnabled) {
            val eveningRequest = PeriodicWorkRequestBuilder<EveningLightReviewWorker>(24, TimeUnit.HOURS)
                .setInitialDelay(preferences.calculateEveningInitialDelayMillis(), TimeUnit.MILLISECONDS)
                .addTag("c1_evening_light_review")
                .build()
            workManager.enqueueUniquePeriodicWork(
                EveningLightReviewWorker.WORK_NAME,
                ExistingPeriodicWorkPolicy.UPDATE,
                eveningRequest
            )
        } else {
            workManager.cancelUniqueWork(EveningLightReviewWorker.WORK_NAME)
        }
    }

    fun cancel(context: Context) {
        WorkManager.getInstance(context).cancelUniqueWork(LearningReminderWorker.WORK_NAME)
        WorkManager.getInstance(context).cancelUniqueWork(EveningLightReviewWorker.WORK_NAME)
    }
}
