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
fun shutdownMainViewModelForTest(viewModel: MainViewModel, timeoutMs: Long = 60_000L) {
    val job = checkNotNull(viewModel.viewModelScope.coroutineContext[Job])
    job.cancel()
    val mainLooper = shadowOf(Looper.getMainLooper())
    val deadline = System.nanoTime() + timeoutMs * 1_000_000L
    while (!job.isCompleted) {
        mainLooper.idle()
        check(System.nanoTime() < deadline) {
            val stacks = Thread.getAllStackTraces().entries
                .filter { (_, st) -> st.any { it.className.startsWith("com.example") || it.className.startsWith("kotlinx.coroutines") } }
                .joinToString(" || ") { (th, st) -> th.name + ": " + st.take(8).joinToString(" < ") { it.className.substringAfterLast('.') + "." + it.methodName + ":" + it.lineNumber } }
            "MainViewModel jobs did not finish within ${timeoutMs}ms after cancel. STACKS(measure 4 Dec 2026, Instinct): $stacks"
        }
        Thread.yield()
    }
}
