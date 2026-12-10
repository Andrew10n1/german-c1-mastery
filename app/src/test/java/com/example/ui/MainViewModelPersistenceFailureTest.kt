package com.example.ui

import android.os.Looper
import androidx.room.Room
import androidx.test.core.app.ApplicationProvider
import com.example.data.local.AppDatabase
import androidx.lifecycle.viewModelScope
import kotlinx.coroutines.CoroutineStart
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.Job
import kotlinx.coroutines.async
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.runBlocking
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import com.example.SonareRobolectricTestRunner
import org.robolectric.Shadows.shadowOf
import org.robolectric.annotation.Config

/**
 * A failed save must reach the learner as one short German line instead of vanishing
 * (bug audit item 1, 2 Dec 2026, Instinct).
 *
 * 5 Dec 2026 (Instinct): both tests now build the ViewModel with
 * initializeBackgroundTasks = false. With the production constructor the init block
 * calls launchStartupJobs(), which runs GermanLearningResourceDiscovery.discoverForExplore()
 * (real HTTP feed loads) and prepareAuthenticLesson(generate = true) on Dispatchers.IO
 * (MainViewModel.kt:1254-1308). Cancelling the scope is cooperative, so a thread parked
 * in a socket read or DNS lookup cannot be stopped; shutdownMainViewModelForTest then
 * spins until its deadline and fails with "jobs did not finish within 60000ms after cancel"
 * (CI shard 1, three runs on different refs). Raising that deadline from 10 s to 60 s on
 * 3 Dec did not fix it for the same reason - the work is unbounded, not slow. The startup
 * jobs are network/AI side effects, not ViewModel scope hygiene, so a Robolectric unit
 * test must not start them.
 */
@RunWith(SonareRobolectricTestRunner::class)
@Config(sdk = [35])
@OptIn(ExperimentalCoroutinesApi::class)
class MainViewModelPersistenceFailureTest {
    @Test
    fun reportedFailureIsEmittedAsUserMessage() = runBlocking {
        val app = ApplicationProvider.getApplicationContext<android.app.Application>()
        val db = Room.inMemoryDatabaseBuilder(app, AppDatabase::class.java)
            .allowMainThreadQueries()
            .build()
        val viewModel = MainViewModel(app, db, initializeBackgroundTasks = false)
        try {
            val received = async(start = CoroutineStart.UNDISPATCHED) { viewModel.userMessages.first() }
            viewModel.reportFailure("test save", "Speichern fehlgeschlagen.", IllegalStateException("disk full"))
            assertEquals("Speichern fehlgeschlagen.", received.await())
        } finally {
            // 2 Dec 2026 (Instinct, lane G): cancel the ViewModel scope and drain the
            // main looper before closing the database - the init coroutines (EVPM
            // collector, startup jobs) used to keep running and their crash on the
            // closed database surfaced as UncaughtExceptionsBeforeTest in the next
            // TestScope test of this fork (PodcastPlayerCardScrollTest, run 46973916043).
            //
            // 5 Dec 2026: in finally, so a failed assertion cannot leave the scope
            // running and block the fork's shutdown the way CI shard 1 did.
            shutdownMainViewModelForTest(viewModel)
            db.close()
        }
    }

    @Test
    fun scopeShutdownCompletesAllViewModelWork() = runBlocking {
        val app = ApplicationProvider.getApplicationContext<android.app.Application>()
        val db = Room.inMemoryDatabaseBuilder(app, AppDatabase::class.java)
            .allowMainThreadQueries()
            .build()
        val viewModel = MainViewModel(app, db, initializeBackgroundTasks = false)
        val scopeJob = viewModel.viewModelScope.coroutineContext[Job]!!
        try {
            shutdownMainViewModelForTest(viewModel)
            assertTrue("cancel must complete the ViewModel scope", scopeJob.isCompleted)
            assertTrue("no ViewModel work may stay active after shutdown", scopeJob.children.none { it.isActive })
        } finally {
            drainViewModelScope(viewModel)
            db.close()
        }
    }

    /**
     * Last-resort cleanup: cancels every child of the ViewModel scope, waits (bounded) for
     * them to finish and drains the main looper. Only real dispatchers escape cancellation,
     * so the wait is bounded and a stuck child is reported instead of hanging the fork.
     */
    private fun drainViewModelScope(viewModel: MainViewModel) {
        val scopeJob = viewModel.viewModelScope.coroutineContext[Job] ?: return
        scopeJob.cancel()
        var waited = 0L
        while (scopeJob.children.any { it.isActive } && waited < 5_000L) {
            shadowOf(Looper.getMainLooper()).idle()
            Thread.sleep(10L)
            waited += 10L
        }
        shadowOf(Looper.getMainLooper()).idle()
    }
}
