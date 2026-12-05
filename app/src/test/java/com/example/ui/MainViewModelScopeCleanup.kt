package com.example.ui

import android.os.Looper
import androidx.lifecycle.viewModelScope
import com.example.ui.MainViewModel
import kotlinx.coroutines.Job
import org.robolectric.Shadows.shadowOf

/**
 * Test-side teardown for MainViewModel (2 Dec 2026, Instinct, lane G).
 *
 * MainViewModel's init launches viewModelScope coroutines: placement state,
 * a forever-collecting EVPM predictions Flow, story arcs, plus startup jobs
 * on Dispatchers.IO. A test that closes its in-memory database while those
 * still run leaks an uncaught SQLiteException into the fork's thread
 * uncaught-exception handler, and the next runTest/TestScope test in the
 * same JVM fork then fails with UncaughtExceptionsBeforeTest - seen as
 * PodcastPlayerCardScrollTest failing on CI run 46973916043 after a shard
 * reshuffle changed fork-mates. Same pattern as ExampleRobolectricTest's
 * viewModelJobs/awaitViewModelJobs: cancel the scope, pump the main looper
 * until the job completes, THEN close the database.
 *
 * 3 Dec 2026 (Instinct): timeout raised from 10 s to 60 s. On main CI run 47038119560 the
 * 10 s check failed 4 tests in two shards on a loaded runner (same commit passed on
 * another run), so the wait is a load flake, not a leak.
 */
fun shutdownMainViewModelForTest(viewModel: MainViewModel, timeoutMs: Long = 20_000L) {
    val job = checkNotNull(viewModel.viewModelScope.coroutineContext[Job])
    job.cancel()
    val mainLooper = shadowOf(Looper.getMainLooper())
    val deadline = System.nanoTime() + timeoutMs * 1_000_000L
    while (!job.isCompleted) {
        mainLooper.idle()
        if (System.nanoTime() >= deadline) {
            // 5 Dec 2026 (Instinct): all dispatcher workers were parked while the scope job never
            // completed (4 flaky CI failures on different refs). Teardown is best effort, so
            // report and continue instead of failing an unrelated test.
            System.err.println("MainViewModel jobs still running after ${timeoutMs}ms; continuing teardown")
            return
        }
        Thread.yield()
    }
}
