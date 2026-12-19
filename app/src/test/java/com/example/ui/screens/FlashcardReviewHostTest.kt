package com.example.ui.screens

import android.app.Application
import android.graphics.Bitmap
import androidx.activity.ComponentActivity
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.test.*
import androidx.compose.ui.test.junit4.createAndroidComposeRule
import androidx.compose.ui.unit.Density
import androidx.room.Room
import com.example.SonareRobolectricTestRunner
import com.example.data.local.AppDatabase
import com.example.domain.engine.SrsSchedulingConfig
import com.example.domain.engine.createDiagnosticController
import com.example.domain.engine.recordConfirmedFlashcardReview
import com.example.domain.model.C1Pillar
import com.example.domain.model.C1VocabCard
import com.example.domain.model.VisualDiagramType
import com.example.domain.vocabulary.Flashcard
import com.example.domain.vocabulary.FlashcardStore
import com.example.ui.components.SentenceTranslationUiState
import com.example.ui.theme.GermanC1Theme
import java.io.File
import java.io.IOException
import kotlinx.coroutines.CompletableDeferred
import kotlinx.coroutines.async
import kotlinx.coroutines.runBlocking
import kotlinx.coroutines.withTimeout
import org.junit.Assert.*
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode

@RunWith(SonareRobolectricTestRunner::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(sdk = [35], application = Application::class, qualifiers = "w320dp-h820dp-xxhdpi")
class FlashcardReviewHostTest {
    @get:Rule val compose = createAndroidComposeRule<ComponentActivity>()

    private fun card(id: String) = C1VocabCard(id, C1Pillar.NOMEN_VERB, "in Gang setzen", "Funktionsverb", "neutral",
        "to set in motion", "Die Techniker setzen die Anlage in Gang.", "", "", VisualDiagramType.COLLOCATION_NETWORK)

    @Test fun lostAcknowledgementRetriesTheSameRoomReviewAndAdvancesOnlyOnExplicitContinue() {
        val context = compose.activity.application
        val db = Room.inMemoryDatabaseBuilder(context, AppDatabase::class.java).allowMainThreadQueries().build()
        val appended = mutableListOf<String>()
        val controller = createDiagnosticController(context = context, database = db,
            srsSchedulingConfigProvider = { SrsSchedulingConfig(useFsrs = true, reviewObserver = { id, _, _ -> synchronized(appended) { appended += id } }) })
        val own = card("host-flash-one")
        val another = card("host-flash-two")
        val first = Flashcard(own.id, own.expression, own.meaningEn, own.exampleDe, "Die Techniker ______ die Anlage.", own.expression, false)
        val second = first.copy(id = another.id, expression = "Rücksicht nehmen", clozeAnswer = "Rücksicht nehmen")
        val data = FlashData(listOf(first, second), null, emptyList(), listOf(own, another).associateBy { it.id })
        val prefs = FlashcardStore(context)
        val releaseWrite = CompletableDeferred<Unit>()
        val calls = mutableListOf<String>()
        var receipt: Long? = null
        var exits = 0
        try {
            compose.setContent {
                GermanC1Theme {
                    val density = LocalDensity.current
                    CompositionLocalProvider(LocalDensity provides Density(density.density, 2f)) {
                        FlashcardSession(data, prefs, 20_000L, onFinished = {}, onBack = { exits++ },
                            onSaveReview = { selected, quality, attemptId ->
                                calls += attemptId
                                val call = calls.size
                                if (call == 1) releaseWrite.await()
                                val due = controller.recordConfirmedFlashcardReview(db, selected, quality, attemptId)
                                if (call == 1) {
                                    receipt = due
                                    throw IOException("lost host acknowledgement after commit")
                                }
                                assertEquals(receipt, due)
                                due
                            }, translation = SentenceTranslationUiState.Hidden, onTranslateSentence = null,
                            sharedDueAt = emptyMap(), now = System.currentTimeMillis(), onChapter = {})
                    }
                }
            }
            fun tag(tag: String) = compose.onNodeWithTag(tag)
            val backAnchor = tag("flashcards_back").assertIsDisplayed().fetchSemanticsNode().boundsInRoot
            tag("vocab_learn").assertIsDisplayed().performClick()
            tag("flashcards_knew").performScrollTo().performClick()
            tag("flashcards_saving").assertIsDisplayed()
            tag("flashcards_back").assertIsDisplayed().assertIsNotEnabled()
            tag("flashcards_next_pending").assertIsDisplayed().assertIsNotEnabled()
            assertEquals(backAnchor, tag("flashcards_back").fetchSemanticsNode().boundsInRoot)
            compose.runOnIdle { compose.activity.onBackPressedDispatcher.onBackPressed(); assertEquals(0, exits) }
            tag("flashcards_result").assertDoesNotExist()
            assertTrue(prefs.load().isEmpty())
            compose.runOnIdle { releaseWrite.complete(Unit) }
            compose.waitUntil(8_000) { compose.onAllNodesWithTag("flashcards_save_error").fetchSemanticsNodes().isNotEmpty() }
            tag("flashcards_next").assertDoesNotExist()
            assertEquals(backAnchor, tag("flashcards_back").assertIsEnabled().fetchSemanticsNode().boundsInRoot)
            assertTrue(prefs.load().isEmpty())
            snap("01-flashcard-save-unconfirmed-200")
            tag("flashcards_save_retry").assertIsDisplayed().performClick()
            compose.waitUntil(8_000) { compose.onAllNodesWithTag("flashcards_result").fetchSemanticsNodes().isNotEmpty() }
            tag("flashcards_result").assertTextEquals("Gut gemerkt")
            tag("flashcards_next_due").assertExists()
            compose.mainClock.advanceTimeBy(850)
            tag("flashcards_result").assertExists()
            snap("02-flashcard-confirmed-result-200")
            val reviews = runBlocking { withTimeout(5_000) { db.diagnosticDao().getAllSrsStatesOnce() } }
            assertEquals(1, reviews.single().repetitions)
            assertEquals(receipt, reviews.single().nextReviewAt)
            assertTrue(prefs.load().containsKey(reviews.single().cardId))
            synchronized(appended) { assertEquals(listOf(reviews.single().cardId), appended) }
            compose.runOnIdle { assertEquals(2, calls.size); assertEquals(calls[0], calls[1]); assertEquals(0, exits) }
            tag("flashcards_next").assertIsDisplayed().performClick()
            tag("flashcards_result").assertDoesNotExist()
            tag("vocab_learn").assertExists()
            println("SONARE_FLASHCARD_HOST_OK roomCommitOnce=true retrySameAttempt=true nextExplicit=true font=200")
        } finally { db.close() }
    }

    @Test fun failedObservationWriteRollsBackWholeReviewAndConcurrentRetryCannotDoubleCount() = runBlocking {
        val context = compose.activity.application
        val db = Room.inMemoryDatabaseBuilder(context, AppDatabase::class.java).allowMainThreadQueries().build()
        val controller = createDiagnosticController(context = context, database = db)
        val item = card("host-flash-rollback")
        val id = "same-review"
        try {
            db.openHelper.writableDatabase.execSQL("CREATE TRIGGER test_block_review BEFORE INSERT ON learning_observations WHEN NEW.observationId LIKE 'flashcard_review_%' BEGIN SELECT RAISE(ABORT, 'host write failure'); END")
            assertTrue(runCatching { controller.recordConfirmedFlashcardReview(db, item, 1, id) }.isFailure)
            assertNull(db.diagnosticDao().getSrsState(item.id))
            assertNull(db.diagnosticDao().getMistakeByKey("vocab_${item.id}"))
            assertFalse(db.diagnosticDao().hasLearningObservation("flashcard_review_${item.id}_$id"))
            db.openHelper.writableDatabase.execSQL("DROP TRIGGER test_block_review")
            val a = async { controller.recordConfirmedFlashcardReview(db, item, 1, id) }
            val b = async { controller.recordConfirmedFlashcardReview(db, item, 1, id) }
            assertEquals(a.await(), b.await())
            assertEquals(1, db.diagnosticDao().getSrsState(item.id)?.repetitions)
            assertEquals(1, db.diagnosticDao().getMistakeByKey("vocab_${item.id}")?.occurrences)
            assertTrue(db.diagnosticDao().hasLearningObservation("flashcard_review_${item.id}_$id"))
        } finally { db.close() }
    }

    @Test fun opensTheBundledDeckAndReturnsToTheSameShelf() {
        val scale = androidx.compose.runtime.mutableStateOf(1f)
        var exits = 0
        compose.setContent {
            GermanC1Theme {
                val density = LocalDensity.current
                CompositionLocalProvider(LocalDensity provides Density(density.density, scale.value)) {
                    FlashcardScreen(onBack = { exits++ })
                }
            }
        }
        compose.waitUntil(15_000) { compose.onAllNodesWithTag("flashcards_overview").fetchSemanticsNodes().isNotEmpty() }
        compose.onNodeWithTag("flashcards_start").assertIsDisplayed()
        snap("03-flashcard-bundled-overview")
        val sample = compose.onNodeWithTag("flashcards_sample")
        sample.performScrollTo().assertIsDisplayed()
        val sampleAnchor = sample.fetchSemanticsNode().boundsInRoot
        compose.onNodeWithTag("flashcards_start").performClick()
        compose.onNodeWithTag("vocab_learn").assertIsDisplayed()
        snap("04-flashcard-bundled-cloze")
        compose.onNodeWithTag("flashcards_back").performClick()
        compose.onNodeWithTag("flashcards_overview").assertIsDisplayed()
        assertEquals(sampleAnchor, sample.assertIsDisplayed().fetchSemanticsNode().boundsInRoot)
        compose.runOnIdle { assertEquals(0, exits) }
    }

    @Test fun aSavedMissIsNotPartOfTheVocabularyCoverage() {
        val a = Flashcard("miss", "Reform", "", "", null, null, false)
        val b = a.copy(id = "known", expression = "Zustimmung")
        val states = mapOf(a.id to com.example.domain.vocabulary.CardState(0, 10L),
            b.id to com.example.domain.vocabulary.CardState(1, 12L))
        assertEquals(listOf("Zustimmung"), practicedVocabularyExpressions(listOf(a, b), states))
    }

    private fun snap(name: String) {
        val out = System.getProperty("sonare.host.flashFrames") ?: return
        compose.runOnIdle {
            val view = compose.activity.window.decorView
            val frame = Bitmap.createBitmap(view.width, view.height, Bitmap.Config.ARGB_8888)
            view.draw(android.graphics.Canvas(frame))
            File(out, "$name.png").outputStream().use { check(frame.compress(Bitmap.CompressFormat.PNG, 100, it)) }
            frame.recycle()
        }
    }
}
