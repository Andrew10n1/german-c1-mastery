package com.example.ui.screens

import android.app.Application
import android.graphics.Bitmap
import androidx.activity.ComponentActivity
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.assertIsSelected
import androidx.compose.ui.test.assertTextEquals
import androidx.compose.ui.test.junit4.StateRestorationTester
import androidx.compose.ui.test.junit4.createAndroidComposeRule
import androidx.compose.ui.test.onAllNodesWithTag
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollTo
import androidx.compose.ui.unit.Density
import androidx.room.Room
import com.example.data.local.AppDatabase
import com.example.data.local.LearningObservationEntity
import com.example.data.local.SavedWordReviewItem
import com.example.data.local.SavedWordSenseEntity
import com.example.data.local.SrsCardStateEntity
import com.example.ui.theme.GermanC1Theme
import java.io.File
import java.time.Instant
import java.util.TimeZone
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.runBlocking
import org.junit.Assert.assertEquals
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode

@RunWith(RobolectricTestRunner::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(sdk = [35], application = Application::class, qualifiers = "w355dp-h809dp-xxhdpi")
class ForecastRoomHostTest {
    @get:Rule val compose = createAndroidComposeRule<ComponentActivity>()
    private val zone = TimeZone.getTimeZone("Europe/Berlin")
    private val now = Instant.parse("2026-12-19T19:00:00Z").toEpochMilli()
    private fun node(tag: String) = compose.onNodeWithTag(tag)
    private fun waitFor(tag: String) = compose.waitUntil(10_000) { compose.onAllNodesWithTag(tag).fetchSemanticsNodes().isNotEmpty() }
    private fun word(id: String) = SavedWordSenseEntity(id, id, "Wort $id", id, "Bedeutung", "word", "English",
        "neutral", "Beispiel", "Satz", "Lokaler Test", null, "test", now - 86_400_000)
    private fun state(id: String, due: Long) = SrsCardStateEntity(id, 1f, 5f, 1, 0, due, 3, now - 86_400_000)
    private fun snap(name: String) {
        val output = System.getProperty("sonare.host.forecastFrames")?.let(::File) ?: return
        check(output.isDirectory || output.mkdirs())
        compose.runOnIdle {
            val view = compose.activity.window.decorView
            val image = Bitmap.createBitmap(view.width, view.height, Bitmap.Config.ARGB_8888)
            view.draw(android.graphics.Canvas(image))
            File(output, "$name.png").outputStream().use { check(image.compress(Bitmap.CompressFormat.PNG, 100, it)) }
            image.recycle()
        }
    }

    @OptIn(androidx.compose.ui.test.ExperimentalTestApi::class)
    @Test
    @Config(qualifiers = "w320dp-h809dp-xxhdpi")
    fun realSavedWordSchedulesAndRecordedPersonalPaceWithExactDaySelection() {
        val ctx = compose.activity.application
        val db = Room.inMemoryDatabaseBuilder(ctx, AppDatabase::class.java).allowMainThreadQueries().build()
        val restore = StateRestorationTester(compose)
        var opens = 0
        try {
            runBlocking {
                val words = db.savedVocabularyDao()
                listOf("past", "later", "tomorrow", "unscheduled").forEach { words.insert(word(it)) }
                words.schedule(state("past", now - 60_000))
                words.schedule(state("later", now + 60_000))
                words.schedule(state("tomorrow", now + 86_400_000))
                words.schedule(state("curriculum-only", now - 60_000))
                repeat(3) { day ->
                    repeat(6) { n ->
                        db.diagnosticDao().upsertLearningObservation(LearningObservationEntity("review-$day-$n", null,
                            "PERSONAL_VOCAB_SELF_REVIEW", "past", null, null, "{}", "{}", "self-report-v1", 0f, false,
                            "Only recall", null, null, now - (day + 1) * 86_400_000L, "VOCABULARY"))
                    }
                }
            }
            val source = LocalForecastData(db)
            restore.setContent {
                val d = LocalDensity.current
                CompositionLocalProvider(LocalDensity provides Density(d.density, 2f)) {
                    GermanC1Theme { ForecastRoom(source, {}, { opens++ }, { now }, { zone }) }
                }
            }
            waitFor("forecast-due-now")
            node("forecast-due-now").assertTextEquals("1 jetzt fällig").assertIsDisplayed()
            node("forecast-later-today").assertTextEquals("1 später heute").assertIsDisplayed()
            node("forecast-week-total").assertTextEquals("3 Termine in 7 Tagen. Aufgerundet: 1 pro Tag.")
            val back = node("laneh-back").assertIsDisplayed()
            val anchor = back.fetchSemanticsNode().boundsInRoot
            snap("01-actual-due-and-later-today-200")
            node("forecast-start-review").assertIsDisplayed().performClick()
            assertEquals(1, opens)
            node("forecast-day-1").performScrollTo().performClick()
            node("forecast-day-1").assertIsSelected().assertIsDisplayed()
            node("forecast-selected-day").assertTextEquals("So., 20. Dez. · 1 Termin")
            assertEquals(anchor, back.fetchSemanticsNode().boundsInRoot)
            snap("02-selected-tomorrow-200")
            restore.emulateSavedInstanceStateRestore()
            waitFor("forecast-selected-day")
            node("forecast-day-1").assertIsSelected()
            node("forecast-capacity").performScrollTo().assertTextEquals("Richtwert: 6 pro Tag, aus deinen Wiederholungen gespeicherter Wörter.")
            node("forecast-start-review").assertIsDisplayed()
            snap("03-history-capacity-200")
            runBlocking { db.savedVocabularyDao().schedule(state("past", now + 2 * 86_400_000)) }
            compose.waitUntil(10_000) { compose.onAllNodesWithTag("forecast-start-review").fetchSemanticsNodes().isEmpty() }
            node("forecast-due-now").assertTextEquals("0 jetzt fällig")
            node("forecast-day-1").assertIsSelected()
        } finally { db.close() }
    }

    @Test fun historyReadFailureLeavesDueWordsAvailableWithoutMakingACapacityClaim() {
        val ctx = compose.activity.application
        val db = Room.inMemoryDatabaseBuilder(ctx, AppDatabase::class.java).allowMainThreadQueries().build()
        try {
            runBlocking {
                db.savedVocabularyDao().insert(word("due"))
                db.savedVocabularyDao().schedule(state("due", now - 60_000))
            }
            val source = object : ForecastData by LocalForecastData(db) {
                override suspend fun savedReviewTimes(): List<Long> = error("on-purpose history failure")
            }
            compose.setContent { GermanC1Theme { ForecastRoom(source, {}, {}, { now }, { zone }) } }
            waitFor("forecast-due-now")
            node("forecast-due-now").assertTextEquals("1 jetzt fällig")
            node("forecast-start-review").assertIsDisplayed()
            node("forecast-capacity").performScrollTo().assertTextEquals("Keine Schätzung zum Tempo. Der Abrufverlauf ist nicht verfügbar.")
            compose.onNodeWithText("über Richtwert", substring = true).assertDoesNotExist()
        } finally { db.close() }
    }

    @Test fun failedReadIsNeitherZeroNorStartableAndRetryReadsTheStoreAgain() {
        var reads = 0
        val source = object : ForecastData {
            override val savedWords = flow<List<SavedWordReviewItem>> {
                if (++reads == 1) error("on-purpose read failure")
                emit(emptyList())
            }
            override suspend fun savedReviewTimes() = emptyList<Long>()
        }
        compose.setContent { GermanC1Theme { ForecastRoom(source, {}, {}, { now }, { zone }) } }
        waitFor("forecast-error")
        node("forecast-due-now").assertDoesNotExist()
        node("forecast-start-review").assertDoesNotExist()
        snap("04-forecast-read-error")
        node("forecast-error_retry").performScrollTo().performClick()
        waitFor("forecast-due-now")
        compose.onNodeWithText("Keine gespeicherten Termine in diesem Zeitraum.").assertIsDisplayed()
        assertEquals(2, reads)
    }
}
