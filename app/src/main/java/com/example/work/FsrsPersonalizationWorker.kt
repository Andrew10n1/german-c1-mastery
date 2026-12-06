package com.example.work

import android.content.Context
import androidx.work.Constraints
import androidx.work.CoroutineWorker
import androidx.work.ExistingPeriodicWorkPolicy
import androidx.work.PeriodicWorkRequestBuilder
import androidx.work.WorkManager
import androidx.work.WorkerParameters
import com.example.domain.engine.FsrsPersonalizationStore
import java.io.File
import java.util.concurrent.TimeUnit
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

/**
 * Fits FSRS weights from the learner's own review log (7 Dec 2026, Instinct; owner
 * approved 6 Dec 22:42/22:43). Runs only while charging and idle, off the main thread,
 * no network. The fitter accepts new weights only if they beat the current ones on
 * held-out reviews; the previous weights are kept for rollback.
 */
class FsrsPersonalizationWorker(
    context: Context,
    params: WorkerParameters
) : CoroutineWorker(context, params) {

    override suspend fun doWork(): Result = withContext(Dispatchers.Default) {
        try {
            FsrsPersonalizationStore(File(applicationContext.filesDir, "fsrs")).runPersonalization()
            Result.success()
        } catch (_: Exception) {
            Result.success() // never retry-storm; the next daily window tries again
        }
    }

    companion object {
        fun enqueue(context: Context) {
            val request = PeriodicWorkRequestBuilder<FsrsPersonalizationWorker>(24, TimeUnit.HOURS)
                .setConstraints(
                    Constraints.Builder()
                        .setRequiresCharging(true)
                        .setRequiresDeviceIdle(true)
                        .build()
                )
                .build()
            WorkManager.getInstance(context).enqueueUniquePeriodicWork(
                "fsrs_personalization",
                ExistingPeriodicWorkPolicy.KEEP,
                request
            )
        }
    }
}
