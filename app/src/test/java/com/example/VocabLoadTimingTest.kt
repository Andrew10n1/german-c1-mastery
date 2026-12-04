package com.example

import android.os.Looper
import androidx.lifecycle.viewModelScope
import androidx.room.Room
import androidx.test.core.app.ApplicationProvider
import com.example.data.curriculum.C1CurriculumRepository
import com.example.data.curriculum.YearExpansionLoader
import com.example.data.local.AppDatabase
import com.example.ui.MainViewModel
import kotlinx.coroutines.Job
import org.junit.Assert.fail
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.Shadows.shadowOf
import org.robolectric.annotation.Config

/** MEASUREMENT ONLY (4 Dec 2026, Instinct): times the startup vocab load and finds what blocks MainViewModel shutdown. Fails on purpose to print the numbers. */
@RunWith(RobolectricTestRunner::class)
@Config(sdk = [35])
class VocabLoadTimingTest {
    @Test
    fun measure() {
        val app = ApplicationProvider.getApplicationContext<android.app.Application>()
        val out = StringBuilder("TIMING ")
        var t = System.nanoTime()
        fun lap(name: String) { val n = System.nanoTime(); out.append("$name=${(n - t) / 1_000_000}ms; "); t = System.nanoTime() }
        val ye = YearExpansionLoader.load(app)
        lap("YearExpansionLoader.load(cards=${ye.extraVocabCards.size})")
        val repo = C1CurriculumRepository(app)
        val vocab = repo.getAllVocabCards()
        lap("repo.getAllVocabCards(n=${vocab.size})")
        val db = Room.inMemoryDatabaseBuilder(app, AppDatabase::class.java).allowMainThreadQueries().build()
        val vm = MainViewModel(app, db)
        lap("MainViewModel ctor")
        val job = vm.viewModelScope.coroutineContext[Job]!!
        job.cancel()
        val looper = shadowOf(Looper.getMainLooper())
        val start = System.nanoTime()
        var dumped = false
        while (!job.isCompleted && System.nanoTime() - start < 100_000_000_000L) {
            looper.idle()
            if (!dumped && System.nanoTime() - start > 15_000_000_000L) {
                dumped = true
                Thread.getAllStackTraces().forEach { (th, st) ->
                    val frames = st.filter { it.className.startsWith("com.example") }.take(6)
                    if (frames.isNotEmpty()) out.append("[THREAD ${th.name}: ${frames.joinToString(" < ") { it.className.substringAfterLast('.') + "." + it.methodName + ":" + it.lineNumber }}] ")
                }
            }
            Thread.sleep(5)
        }
        lap("shutdown(completed=${job.isCompleted})")
        fail(out.toString())
    }
}
