package com.example.work

import android.content.Context
import androidx.work.Constraints
import androidx.work.CoroutineWorker
import androidx.work.ExistingPeriodicWorkPolicy
import androidx.work.NetworkType
import androidx.work.PeriodicWorkRequestBuilder
import androidx.work.WorkManager
import androidx.work.WorkerParameters
import com.example.data.local.AppDatabase
import com.example.data.resource.GermanLearningResourceDiscovery
import com.example.data.resource.NativeArticleRepository
import com.example.domain.engine.ResourceHarvestPlanner
import java.util.concurrent.TimeUnit
import kotlinx.coroutines.CancellationException

/**
 * Background resource harvest (12 Dec 2026, resource pipeline). Every 12 hours, on an unmetered network with enough
 * battery, it reads the app's own article feeds and stores a few new article bodies in the offline cache through the
 * reader's normal path (paywalled pages are refused there). When the learner next opens the app, even offline, the
 * daily text pool already holds fresh real texts to vet, rank and turn into exercises. No new hosts, no spend.
 */
class ResourceHarvestWorker(
    context: Context,
    params: WorkerParameters
) : CoroutineWorker(context, params) {

    override suspend fun doWork(): Result {
        return try {
            val report = GermanLearningResourceDiscovery.discoverForExplore(
                applicationContext, interestTopics = setOf(ResourceHarvestPlanner.HOME_REGION_TOPIC)
            ).getOrNull()
                ?: return Result.success()
            val dao = AppDatabase.getInstance(applicationContext).cachedArticleDao()
            val picks = ResourceHarvestPlanner.select(
                report.resources, dao.cachedUrls().toSet(), setOf(ResourceHarvestPlanner.HOME_REGION_TOPIC), max = BACKGROUND_MAX
            )
            for (resource in picks) NativeArticleRepository.loadWithCache(resource, dao)
            Result.success()
        } catch (cancelled: CancellationException) {
            throw cancelled
        } catch (_: Exception) {
            Result.success() // never retry-storm; the next window tries again
        }
    }

    companion object {
        private const val WORK_NAME = "resource_harvest"
        const val BACKGROUND_MAX = 8

        fun enqueue(context: Context) {
            val request = PeriodicWorkRequestBuilder<ResourceHarvestWorker>(12, TimeUnit.HOURS)
                .setConstraints(
                    Constraints.Builder()
                        .setRequiredNetworkType(NetworkType.UNMETERED)
                        .setRequiresBatteryNotLow(true)
                        // Speed/battery pass (12 Dec 2026): it writes article bodies to disk; never on a full phone.
                        .setRequiresStorageNotLow(true)
                        .build()
                )
                .build()
            WorkManager.getInstance(context).enqueueUniquePeriodicWork(WORK_NAME, ExistingPeriodicWorkPolicy.KEEP, request)
        }
    }
}
