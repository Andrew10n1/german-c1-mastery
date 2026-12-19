package com.example.domain.vocabulary

import android.content.Context
import androidx.test.core.app.ApplicationProvider
import androidx.test.ext.junit.runners.AndroidJUnit4
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.annotation.Config

/**
 * TRACK C (6 Dec 2026, Instinct): migration, restart and date-boundary pins for the
 * unified review write. The pre-unification format (id -> "box,dueDay" in
 * SharedPreferences flashcards_v1) must keep loading unchanged, state must survive a
 * fresh store instance (process restart), and due-day arithmetic must stay day-granular
 * across midnight boundaries.
 */
@RunWith(AndroidJUnit4::class)
@Config(sdk = [35], application = android.app.Application::class)
class FlashcardReviewMigrationTest {

    private lateinit var context: Context

    @Before
    fun setUp() {
        context = ApplicationProvider.getApplicationContext()
        context.getSharedPreferences("flashcards_v1", Context.MODE_PRIVATE).edit().clear().commit()
    }

    private fun card(id: String) = Flashcard(
        id = id, expression = "etwas in Angriff nehmen", meaningEn = "to tackle something",
        exampleDe = "Wir nehmen das Projekt in Angriff.", clozeSentence = null, clozeAnswer = null, mine = false
    )

    @Test
    fun legacyPreferencesFormatLoadsUnchanged() {
        // A state written by the pre-unification app (raw format) must still load.
        context.getSharedPreferences("flashcards_v1", Context.MODE_PRIVATE)
            .edit().putString("legacy-1", "3,200").commit()
        val repo = FlashcardReviewRepository(FlashcardStore(context)) { _, _ -> }
        assertEquals(CardState(box = 3, dueDay = 200), repo.load()["legacy-1"])
    }

    @Test
    fun stateSurvivesRestart() {
        val repo1 = FlashcardReviewRepository(FlashcardStore(context)) { _, _ -> }
        val written = repo1.recordReview(card("r1"), CardGrade.KNEW, 500L, emptyMap(), emptyMap())
        // Fresh instances, as after a process restart.
        val repo2 = FlashcardReviewRepository(FlashcardStore(context)) { _, _ -> }
        assertEquals(written, repo2.load()["r1"])
    }

    @Test
    fun dueDayArithmeticIsDayGranularAcrossMidnight() {
        val repo = FlashcardReviewRepository(FlashcardStore(context)) { _, _ -> }
        val knew = repo.recordReview(card("d1"), CardGrade.KNEW, 999L, emptyMap(), emptyMap())
        assertEquals(1000L, knew.dueDay)
        val missed = repo.recordReview(card("d2"), CardGrade.MISSED, 999L, emptyMap(), emptyMap())
        assertEquals(999L, missed.dueDay)
    }

    @Test
    fun corruptedEntriesAreDroppedNotFatal() {
        context.getSharedPreferences("flashcards_v1", Context.MODE_PRIVATE)
            .edit().putString("bad-1", "not,a,number").putString("ok-1", "2,42").commit()
        val repo = FlashcardReviewRepository(FlashcardStore(context)) { _, _ -> }
        assertNull(repo.load()["bad-1"])
        assertEquals(CardState(box = 2, dueDay = 42), repo.load()["ok-1"])
    }
}
