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
import com.example.data.settings.contentDataStore
import kotlinx.coroutines.flow.first
import java.util.Calendar
import java.util.concurrent.TimeUnit

class LearningReminderWorker(
    private val appContext: Context,
    workerParams: WorkerParameters
) : CoroutineWorker(appContext, workerParams) {

    override suspend fun doWork(): Result {
        val prefs = appContext.contentDataStore.data.first()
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

        sendLearningReminderNotification()
        return Result.success()
    }

    private fun sendLearningReminderNotification() {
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

        val launchIntent = Intent(appContext, MainActivity::class.java).apply {
            flags = Intent.FLAG_ACTIVITY_SINGLE_TOP or Intent.FLAG_ACTIVITY_CLEAR_TOP
        }
        val pendingIntent = PendingIntent.getActivity(
            appContext,
            0,
            launchIntent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )

        val notification = NotificationCompat.Builder(appContext, channelId)
            .setSmallIcon(R.drawable.img_vibe_eq_cyan)
            .setContentTitle("Ä · Zeit für deinen C1-Impuls")
            .setContentText("Dein täglicher Sprachfokus und fällige Wiederholungen stehen bereit.")
            .setStyle(
                NotificationCompat.BigTextStyle().bigText(
                    "Dein täglicher Sprachfokus und fällige Wiederholungen stehen bereit. Ohne Druck, in deinem Tempo."
                )
            )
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
    }

    fun cancel(context: Context) {
        WorkManager.getInstance(context).cancelUniqueWork(LearningReminderWorker.WORK_NAME)
    }
}
