package com.example.ui

import androidx.room.Room
import androidx.test.core.app.ApplicationProvider
import com.example.data.local.AppDatabase
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.async
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.runBlocking
import kotlinx.coroutines.withTimeout
import kotlinx.coroutines.yield
import org.junit.Assert.assertEquals
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

/**
 * A failed save must reach the learner as one short German line instead of vanishing
 * (bug audit item 1, 2 Dec 2026, Instinct).
 */
@RunWith(RobolectricTestRunner::class)
@Config(sdk = [35])
@OptIn(ExperimentalCoroutinesApi::class)
class MainViewModelPersistenceFailureTest {
    @Test
    fun reportedFailureIsEmittedAsUserMessage() = runBlocking {
        val app = ApplicationProvider.getApplicationContext<android.app.Application>()
        val db = Room.inMemoryDatabaseBuilder(app, AppDatabase::class.java)
            .allowMainThreadQueries()
            .build()
        val viewModel = MainViewModel(app, db)
        val received = async { withTimeout(10_000) { viewModel.userMessages.first() } }
        yield()
        viewModel.reportFailure("test save", "Speichern fehlgeschlagen.", IllegalStateException("disk full"))
        assertEquals("Speichern fehlgeschlagen.", received.await())
        db.close()
    }
}
