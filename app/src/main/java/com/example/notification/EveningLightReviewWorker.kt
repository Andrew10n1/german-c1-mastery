package com.example.notification

import android.app.NotificationManager
import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import android.os.Build
import androidx.core.app.NotificationCompat
import androidx.work.CoroutineWorker
import androidx.work.WorkerParameters
import com.example.MainActivity
import com.example.R
import com.example.data.local.AppDatabase
import com.example.data.settings.ContentPrefs
import com.example.data.settings.contentDataStore
import kotlinx.coroutines.flow.first
import java.io.IOException
import java.util.Calendar

/**
 * Evening light review (4 Dec 2026, Instinct; learning-lane matrix, model-only
 * +2-4% retention claim, approved by owner): a short, pressure-free recall
 * top-up in the evening. Sent only on days the learner was already active
 * (ReminderPolicy.shouldSendEveningLightReview) and never in quiet hours.
 * Calm du-form copy; no streak pressure, no error wording.
 */
class EveningLightReviewWorker(
    private val appContext: Context,
    workerParams: WorkerParameters
) : CoroutineWorker(appContext, workerParams) {

    override suspend fun doWork(): Result {
        val prefs = try {
            appContext.contentDataStore.data.first()
        } catch (error: IOException) {
            return Result.retry()
        }
        val config = NotificationPreferences(
            remindersEnabled = prefs[ContentPrefs.REMINDERS_ENABLED] ?: true,
            quietHoursStartHour = prefs[ContentPrefs.QUIET_HOURS_START] ?: 22,
            quietHoursEndHour = prefs[ContentPrefs.QUIET_HOURS_END] ?: 7,
            eveningLightReviewEnabled = prefs[ContentPrefs.EVENING_LIGHT_REVIEW_ENABLED] ?: true,
            eveningLightReviewHour = prefs[ContentPrefs.EVENING_LIGHT_REVIEW_HOUR] ?: 21
        )
        if (!config.remindersEnabled || !config.eveningLightReviewEnabled) {
            return Result.success()
        }
        if (config.isQuietHour(Calendar.getInstance().get(Calendar.HOUR_OF_DAY))) {
            return Result.success()
        }

        val db = AppDatabase.getInstance(appContext)
        val lastActive = runCatching { db.diagnosticDao().getControllerConfigOnce()?.lastActiveEpochDay }.getOrNull()
            ?: return Result.success()
        val now = System.currentTimeMillis()
        val today = (now + java.util.TimeZone.getDefault().getOffset(now)) / 86_400_000L
        if (!ReminderPolicy.shouldSendEveningLightReview(today, lastActive)) return Result.success()

        val dueCount = runCatching { db.diagnosticDao().getDueSrsCount(now) }.getOrDefault(0)
        sendEveningNotification(dueCount)
        return Result.success()
    }

    private fun sendEveningNotification(dueReviews: Int) {
        val notificationManager = appContext.getSystemService(Context.NOTIFICATION_SERVICE) as? NotificationManager
            ?: return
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
            action = com.example.NavRoutes.ACTION_OPEN_REVIEWS
            putExtra(com.example.EXTRA_OPEN_DESTINATION, com.example.DEST_REVIEWS)
        }
        val pendingIntent = PendingIntent.getActivity(
            appContext,
            0,
            launchIntent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )
        val bodyText = if (dueReviews > 0) {
            "Ein paar leichte Wiederholungen sichern, was du heute gelernt hast. Fünf Minuten reichen."
        } else {
            "Ein kurzer Blick zurück auf heute. Fünf ruhige Minuten, mehr nicht."
        }
        val notification = NotificationCompat.Builder(appContext, LearningReminderWorker.CHANNEL_ID)
            .setSmallIcon(R.drawable.ic_reminder_mask)
            .setContentTitle("Ä · Kurzer Abend-Impuls")
            .setContentText(bodyText)
            .setStyle(NotificationCompat.BigTextStyle().bigText(bodyText))
            .setContentIntent(pendingIntent)
            .setAutoCancel(true)
            .setCategory(NotificationCompat.CATEGORY_REMINDER)
            .build()
        notificationManager.notify(NOTIFICATION_ID, notification)
    }

    companion object {
        const val NOTIFICATION_ID = 2002
        const val WORK_NAME = "c1_evening_light_review"
    }
}
