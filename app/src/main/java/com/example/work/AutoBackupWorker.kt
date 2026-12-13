package com.example.work

import android.content.Context
import androidx.work.Constraints
import androidx.work.CoroutineWorker
import androidx.work.ExistingPeriodicWorkPolicy
import androidx.work.PeriodicWorkRequestBuilder
import androidx.work.WorkManager
import androidx.work.WorkerParameters
import com.example.data.backup.AutoBackup
import com.example.data.local.AppDatabase
import java.util.concurrent.TimeUnit
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

/**
 * Writes the daily local snapshot (filesDir/backup/sonare-auto.json) that Android's own backup carries.
 * No network. Same scheduling style as [FsrsPersonalizationWorker], without the charging/idle
 * constraints (the write is small); battery-not-low only.
 */
class AutoBackupWorker(
    context: Context,
    params: WorkerParameters
) : CoroutineWorker(context, params) {

    override suspend fun doWork(): Result = withContext(Dispatchers.IO) {
        try {
            val app = applicationContext
            val version = runCatching { app.packageManager.getPackageInfo(app.packageName, 0).versionName }
                .getOrNull().orEmpty()
            AutoBackup.writeIfDue(app, AppDatabase.getInstance(app), version, System.currentTimeMillis())
        } catch (_: Exception) {
            // never retry-storm; the next daily window tries again
        }
        Result.success()
    }

    companion object {
        fun enqueue(context: Context) {
            val request = PeriodicWorkRequestBuilder<AutoBackupWorker>(24, TimeUnit.HOURS)
                .setConstraints(
                    // Storage-not-low added in the speed/battery pass (12 Dec 2026): the backup writes a file.
                    Constraints.Builder().setRequiresBatteryNotLow(true).setRequiresStorageNotLow(true).build()
                )
                .build()
            WorkManager.getInstance(context).enqueueUniquePeriodicWork(
                "sonare_auto_backup",
                ExistingPeriodicWorkPolicy.KEEP,
                request
            )
        }
    }
}
