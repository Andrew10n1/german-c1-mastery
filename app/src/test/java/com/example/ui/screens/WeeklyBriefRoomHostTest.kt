package com.example.ui.screens

import android.app.Application
import android.content.Context
import android.graphics.Bitmap
import androidx.activity.ComponentActivity
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.assertIsSelected
import androidx.compose.ui.test.assertTextContains
import androidx.compose.ui.test.junit4.StateRestorationTester
import androidx.compose.ui.test.junit4.createAndroidComposeRule
import androidx.compose.ui.test.onAllNodesWithTag
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollTo
import androidx.compose.ui.test.performTouchInput
import androidx.compose.ui.test.swipeUp
import androidx.compose.ui.unit.Density
import androidx.room.Room
import com.example.AlltagUseReader
import com.example.FastSpeechLog
import com.example.data.local.AppDatabase
import com.example.data.local.AuthenticLessonEntity
import com.example.data.local.AuthenticLessonStageEntity
import com.example.data.local.LearningObservationEntity
import com.example.data.local.SavedWordSenseEntity
import com.example.data.settings.ErrorJournalStore
import com.example.data.settings.errorJournalDataStore
import com.example.domain.engine.SkillAbilityEstimator
import com.example.domain.errorjournal.MistakeCategory
import com.example.domain.errorjournal.MistakeObservation
import com.example.domain.errorjournal.MistakeSkill
import com.example.domain.model.C1SkillDomain
import com.example.domain.weeklyletter.WeeklyBriefWindow
import com.example.domain.weeklyletter.WeeklyLetter
import com.example.domain.weeklyletter.WeeklyRecapComposer
import com.example.ui.theme.GermanC1Theme
import java.io.File
import java.time.Instant
import java.util.TimeZone
import kotlinx.coroutines.runBlocking
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode

@RunWith(RobolectricTestRunner::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(sdk = [35], application = Application::class, qualifiers = "w355dp-h809dp-xxhdpi")
class WeeklyBriefRoomHostTest {
    @get:Rule val compose = createAndroidComposeRule<ComponentActivity>()
    private val now = Instant.parse("2026-12-16T10:11:00Z").toEpochMilli()
    private val zone = TimeZone.getTimeZone("Europe/Berlin")
    private val week = WeeklyBriefWindow.current(now, zone)
    private fun node(tag: String) = compose.onNodeWithTag(tag)
    private fun waitFor(tag: String) = compose.waitUntil(10_000) { compose.onAllNodesWithTag(tag).fetchSemanticsNodes().isNotEmpty() }
    private fun snap(name: String) {
        val dest = System.getProperty("sonare.host.weeklyFrames")?.let(::File) ?: return
        check(dest.isDirectory || dest.mkdirs())
        compose.runOnIdle {
            val view = compose.activity.window.decorView
            val image = Bitmap.createBitmap(view.width, view.height, Bitmap.Config.ARGB_8888)
            view.draw(android.graphics.Canvas(image))
            File(dest, "$name.png").outputStream().use { check(image.compress(Bitmap.CompressFormat.PNG, 100, it)) }
            image.recycle()
        }
    }

    @OptIn(androidx.compose.ui.test.ExperimentalTestApi::class)
    @Test fun weeklyLetterReadsRealRoomAndJournalAndKeepsSeparatePagePosition() {
        val application = compose.activity.application
        val db = Room.inMemoryDatabaseBuilder(application, AppDatabase::class.java).allowMainThreadQueries().build()
        val restore = StateRestorationTester(compose)
        fun observed(id: String, session: String, ts: Long, valid: Boolean) = LearningObservationEntity(id, session, "QUIZ",
            "v1", null, 80, "{}", "{}", "rule-v1", 1f, valid, null, null, null, ts, "LISTENING")
        try {
            runBlocking {
                val dao = db.diagnosticDao()
                dao.upsertLearningObservation(observed("first", "session", week.startMs, true))
                dao.upsertLearningObservation(observed("duplicate-session", "session", now - 200, true))
                dao.upsertLearningObservation(observed("invalid", "not-valid", now - 300, false))
                dao.upsertLearningObservation(observed("previous-week", "older", week.startMs - 1, true))
                dao.upsertLearningObservation(observed("future", "future", now + 1, true))
                val lessons = db.authenticLessonDao()
                lessons.insertLesson(AuthenticLessonEntity("brief-lesson", "resource", 2026, "test", "Gelernt",
                    "", "fixture", "DONE", null, "{}", now, now))
                lessons.insertStages(listOf(
                    AuthenticLessonStageEntity("stage1", "brief-lesson", 1, "LISTENING", 8, "COMPLETED", "{}", null, now - 1),
                    AuthenticLessonStageEntity("stage2", "brief-lesson", 2, "LISTENING", 99, "READY", "{}", null, null),
                ))
                db.savedVocabularyDao().insert(SavedWordSenseEntity("word", "sense", "etwas", "etwas", "etwas",
                    "something", "English", "neutral", "Ein Beispiel.", "etwas", "Test", null, "fixture", now - 1))
                val journal = application.errorJournalDataStore
                ErrorJournalStore.clear(journal)
                ErrorJournalStore.record(journal, MistakeObservation(MistakeCategory.WORD_CHOICE, MistakeSkill.WRITING,
                    "ein Beispiel", "das Beispiel", "", now / 1000))
            }
            val source = LocalWeeklyBriefData(application, db)
            var exits = 0
            restore.setContent {
                val density = LocalDensity.current
                CompositionLocalProvider(LocalDensity provides Density(density.density, 2f)) {
                    GermanC1Theme {
                        WeeklyBriefRoom({ exits++ }, source::readLetter, readRecap = { snapshot ->
                            WeeklyRecapComposer.compose(
                                listOf(SkillAbilityEstimator.Observation(C1SkillDomain.LISTENING, 75, 1f,
                                    snapshot.asOfMs - 1, "QUIZ", "rule-v1")),
                                (1..5).map { n -> WeeklyRecapComposer.FastSpeechAttempt(snapshot.asOfMs - 1000 * n, 1f, 5, 5) },
                                emptyList(), emptyList(), snapshot.startMs, snapshot.asOfMs, snapshot.previousStartMs,
                            )
                        }, now = { now }, zone = { zone })
                    }
                }
            }
            waitFor("weekly_letter_body")
            val back = node("laneh-back").assertIsDisplayed()
            val anchor = back.fetchSemanticsNode().boundsInRoot
            val main = node("weekly_letter_body")
            main.assertTextContains("1 Einheit ein bewertetes Ergebnis", substring = true)
            main.assertTextContains("geschätzt 8 Minuten", substring = true)
            main.assertTextContains("1 neues Wort", substring = true)
            main.assertTextContains("1 neuer Eintrag im Journal", substring = true)
            node("weekly_tab_letter").assertIsSelected()
            snap("01-actual-local-letter-200")
            main.performTouchInput { swipeUp() }
            val offset = main.fetchSemanticsNode().positionInRoot
            node("weekly_tab_recap").assertIsDisplayed().performClick()
            waitFor("weekly_recap")
            node("weekly_tab_recap").assertIsSelected()
            compose.onNodeWithText("Schnelle Sprache: 5 Diktatversuche").performScrollTo().assertIsDisplayed()
            snap("02-measured-notes-200")
            restore.emulateSavedInstanceStateRestore()
            waitFor("weekly_recap")
            node("weekly_tab_recap").assertIsSelected()
            node("weekly_tab_letter").performClick()
            waitFor("weekly_letter_body")
            assertEquals(offset, main.fetchSemanticsNode().positionInRoot)
            assertEquals(anchor, back.fetchSemanticsNode().boundsInRoot)
            assertEquals(0, exits)
            snap("03-return-same-letter-scroll-200")
        } finally {
            runBlocking { ErrorJournalStore.clear(application.errorJournalDataStore) }
            db.close()
        }
    }

    @Test fun corruptRecordedEvidenceIsNotReadAsAnEmptySource() {
        val ctx = compose.activity.application
        val fast = ctx.getSharedPreferences("fast_speech_log", Context.MODE_PRIVATE)
        val phrases = ctx.getSharedPreferences("alltag_progress", Context.MODE_PRIVATE)
        try {
            fast.edit().putString("entries", "not a result\n123,1.0,5,5").commit()
            phrases.edit().putString("old", "5,broken,20000,20000").commit()
            assertTrue(runCatching { FastSpeechLog.loadStrict(ctx) }.isFailure)
            assertTrue(runCatching { AlltagUseReader.loadStrict(ctx) }.isFailure)
            fast.edit().clear().commit()
            phrases.edit().clear().commit()
            assertTrue(FastSpeechLog.loadStrict(ctx).isEmpty())
            assertTrue(AlltagUseReader.loadStrict(ctx).isEmpty())
        } finally {
            fast.edit().clear().commit()
            phrases.edit().clear().commit()
        }
    }

    @Test fun independentFailureAndRetryNeverReplaceTheAvailableLetterWithZeros() {
        var recapReads = 0
        val letter = WeeklyLetter("Dein Wochenbrief (${week.label})", "Vorhandener lokaler Brief.", true, "")
        compose.setContent {
            GermanC1Theme {
                WeeklyBriefRoom({}, { letter }, readRecap = {
                    if (recapReads++ == 0) error("test broken evidence source")
                    WeeklyRecapComposer.compose(emptyList(), emptyList(), emptyList(), emptyList(), week.startMs, now)
                }, now = { now }, zone = { zone })
            }
        }
        waitFor("weekly_letter_body")
        node("weekly_tab_recap").performClick()
        waitFor("weekly_recap_error")
        node("weekly_recap_empty").assertDoesNotExist()
        snap("04-recap-read-failure")
        node("weekly_tab_letter").performClick()
        compose.onNodeWithText(letter.body).assertIsDisplayed()
        node("weekly_tab_recap").performClick()
        node("weekly_recap_error_retry").performScrollTo().performClick()
        waitFor("weekly_recap_empty")
        assertEquals(2, recapReads)
    }
}
