package com.example.ui.screens

import android.app.Application
import android.graphics.Bitmap
import androidx.activity.ComponentActivity
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.assertIsNotEnabled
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
import com.example.data.curriculum.C1CurriculumRepository
import com.example.data.local.AppDatabase
import com.example.domain.engine.FsrsPersonalizationStore
import com.example.domain.engine.LeechAction
import com.example.domain.engine.SrsSchedulingConfig
import com.example.domain.engine.createDiagnosticController
import com.example.domain.engine.recordConfirmedFlashcardReview
import com.example.domain.engine.LeechStore
import com.example.ui.theme.GermanC1Theme
import java.io.File
import java.util.concurrent.CopyOnWriteArrayList
import java.util.concurrent.CountDownLatch
import java.util.concurrent.TimeUnit
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.runBlocking
import kotlinx.coroutines.withContext
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.After
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.RuntimeEnvironment
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode

@RunWith(RobolectricTestRunner::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(sdk = [35], application = Application::class, qualifiers = "w355dp-h809dp-xxhdpi")
class LeechRoomHostTest {
    @get:Rule val compose = createAndroidComposeRule<ComponentActivity>()
    private val directory get() = File(RuntimeEnvironment.getApplication().filesDir, "fsrs")
    private val file get() = File(directory, "leeches.tsv")
    private fun node(tag: String) = compose.onNodeWithTag(tag)
    private fun waitFor(tag: String) = compose.waitUntil(10_000) { compose.onAllNodesWithTag(tag).fetchSemanticsNodes().isNotEmpty() }
    @After fun removeTestFiles() { directory.deleteRecursively() }

    private fun snap(name: String) {
        val dest = System.getProperty("sonare.host.leechFrames")?.let(::File) ?: return
        check(dest.isDirectory || dest.mkdirs())
        compose.runOnIdle {
            val view = compose.activity.window.decorView
            val image = Bitmap.createBitmap(view.width, view.height, Bitmap.Config.ARGB_8888)
            view.draw(android.graphics.Canvas(image))
            File(dest, "$name.png").outputStream().use { check(image.compress(Bitmap.CompressFormat.PNG, 100, it)) }
            image.recycle()
        }
    }

    @Test fun actualVocabularyThreeAcknowledgedRecallsAndAnUnmatchedPause() {
        val ctx = RuntimeEnvironment.getApplication()
        val item = C1CurriculumRepository(ctx).getAllVocabCards().first { it.expression.isNotBlank() && it.meaningEn.isNotBlank() && it.exampleDe.isNotBlank() }
        val id = item.id
        directory.mkdirs()
        file.writeText("$id\t900\t6\t0\nunknown_witness\t900\t6\t1\n")
        val real = LocalLeechRoomData(ctx)
        val commands = CopyOnWriteArrayList<LeechStore.Attempt>()
        val started = CountDownLatch(1)
        val finish = CountDownLatch(1)
        val wrapped = object : LeechRoomData by real {
            override suspend fun apply(attempt: LeechStore.Attempt): LeechStore.Receipt {
                commands += attempt
                if (commands.size == 1) {
                    withContext(Dispatchers.IO) { started.countDown(); check(finish.await(15, TimeUnit.SECONDS)) }
                    real.apply(attempt)
                    error("Test: lost acknowledgement")
                }
                return real.apply(attempt)
            }
        }
        var exited = 0
        var returned = 0
        compose.setContent {
            val d = LocalDensity.current
            CompositionLocalProvider(LocalDensity provides Density(d.density, 2f)) {
                GermanC1Theme { LeechPracticeRoom(wrapped, { exited++ }, { returned++ }) }
            }
        }
        waitFor("leech_reveal_$id")
        val back = node("laneh-back").assertIsDisplayed()
        val anchor = back.fetchSemanticsNode().boundsInRoot
        snap("01-paused-word-200")
        node("leech_reveal_$id").assertIsDisplayed().performClick()
        compose.onNodeWithText(item.meaningEn).performScrollTo().assertIsDisplayed()
        node("leech_hit_$id").assertIsDisplayed()
        node("leech_miss_$id").assertIsDisplayed()
        snap("02-recalled-answer-200")
        compose.onNodeWithText("„${item.exampleDe}“").performScrollTo().assertIsDisplayed()
        node("leech_hit_$id").assertIsDisplayed()
        snap("06-scroll-example-200")
        compose.onNodeWithText(item.meaningEn).performScrollTo().assertIsDisplayed()
        node("leech_hit_$id").performClick()
        assertTrue(started.await(8, TimeUnit.SECONDS))
        try {
            node("leech_hit_$id").assertDoesNotExist()
            node("leech_release_$id").assertIsNotEnabled()
            back.performClick()
            compose.runOnIdle { compose.activity.onBackPressedDispatcher.onBackPressed() }
            assertEquals(0, exited)
            assertEquals(0, LeechStore(directory).suspended().first().streak)
        } finally { finish.countDown() }
        waitFor("leech_retry")
        node("leech_streak_$id").assertTextEquals("0 von 3 in Folge erinnert")
        snap("03-retry-200")
        node("leech_retry").assertIsDisplayed().performClick()
        waitFor("leech_reveal_$id")
        assertEquals(commands[0], commands[1])
        node("leech_streak_$id").assertTextEquals("1 von 3 in Folge erinnert")
        repeat(2) {
            node("leech_reveal_$id").assertIsDisplayed().performClick()
            node("leech_hit_$id").assertIsDisplayed().performClick()
            waitFor(if (it == 0) "leech_reveal_$id" else "leech_card_unknown_witness")
        }
        node("leech_status").assertTextEquals("Vorige Pause beendet. Termin bleibt gleich.")
        assertEquals(1, returned)
        assertEquals(anchor, back.fetchSemanticsNode().boundsInRoot)
        assertEquals(setOf("unknown_witness"), LeechStore(directory).suspendedIds())
        node("leech_reveal_unknown_witness").assertDoesNotExist()
        snap("04-unmatched-pause-200")
        node("leech_release_unknown_witness").assertIsDisplayed().performClick()
        node("leech_cancel_release").assertIsDisplayed().performClick()
        assertEquals(setOf("unknown_witness"), LeechStore(directory).suspendedIds())
        node("leech_release_unknown_witness").assertIsDisplayed().performClick()
        snap("05-release-confirmation-200")
        node("leech_confirm_release_unknown_witness").assertIsDisplayed().performClick()
        waitFor("leech_empty")
        assertTrue(LeechStore(directory).suspended().isEmpty())
        assertEquals(2, returned)
    }

    @OptIn(androidx.compose.ui.test.ExperimentalTestApi::class)
    @Test fun recreationReadsTheAcknowledgementWithoutRepeatingTheAction() {
        val ctx = RuntimeEnvironment.getApplication()
        val real = LocalLeechRoomData(ctx)
        val id = C1CurriculumRepository(ctx).getAllVocabCards().first { it.expression.isNotBlank() && it.meaningEn.isNotBlank() }.id
        directory.mkdirs()
        file.writeText("$id\t900\t6\t0\n")
        var writes = 0
        val wrapped = object : LeechRoomData by real {
            override suspend fun apply(attempt: LeechStore.Attempt): LeechStore.Receipt {
                writes++
                real.apply(attempt)
                error("Test: acknowledgement unavailable")
            }
        }
        val restore = StateRestorationTester(compose)
        restore.setContent { GermanC1Theme { LeechPracticeRoom(wrapped, {}) } }
        waitFor("leech_reveal_$id")
        node("leech_reveal_$id").performClick()
        node("leech_hit_$id").performClick()
        waitFor("leech_retry")
        restore.emulateSavedInstanceStateRestore()
        waitFor("leech_reveal_$id")
        node("leech_status").assertTextEquals("Gespeichert: 1 von 3 erinnert.")
        assertEquals(1, writes)
        assertEquals(1, LeechStore(directory).suspended().single().streak)
    }

    @Test fun realRoomReviewsReachTheLapseStoreOnceAndReturningDoesNotChangeTheirDueTime() = runBlocking {
        val ctx = RuntimeEnvironment.getApplication()
        val card = C1CurriculumRepository(ctx).getAllVocabCards().first()
        val leeches = LeechStore(directory)
        val log = FsrsPersonalizationStore(directory)
        val db = Room.inMemoryDatabaseBuilder(ctx, AppDatabase::class.java).allowMainThreadQueries().build()
        val diagnostics = createDiagnosticController(context = ctx, database = db, srsSchedulingConfigProvider = {
            SrsSchedulingConfig(useFsrs = true, reviewObserver = { id, t, grade ->
                log.appendReview(id, t, grade)
                if (grade == 1) leeches.refresh(log.loadReviews(), t)
            }, suspendedCardIds = leeches::suspendedIds)
        })
        try {
            val due = diagnostics.recordConfirmedFlashcardReview(db, card, 1, "intro")
            assertEquals(due, diagnostics.recordConfirmedFlashcardReview(db, card, 1, "intro"))
            assertTrue(leeches.suspended().isEmpty())
            repeat(4) { i -> diagnostics.recordConfirmedFlashcardReview(db, card, 1, "lapse-$i") }
            assertEquals(5, log.loadReviews().size)
            val before = requireNotNull(db.diagnosticDao().getSrsState(card.id))
            val paused = leeches.suspended().single()
            assertEquals(card.id, paused.cardId)
            assertEquals(4, paused.lapses)
            val release = LeechStore.Attempt("manual", paused, LeechAction.RETURN, System.currentTimeMillis())
            assertTrue(leeches.apply(release).returned)
            assertEquals(before, db.diagnosticDao().getSrsState(card.id))
            assertTrue(leeches.refresh(log.loadReviews()).isEmpty())
            assertEquals(5, log.loadReviews().size)
        } finally { db.close() }
    }

    @Test fun unreadablePauseDoesNotDisplayAnEmptyQueue() {
        directory.mkdirs()
        file.writeText("broken\n")
        compose.setContent { GermanC1Theme { LeechRemediationRoute({}) } }
        waitFor("leech_load_error")
        node("leech_empty").assertDoesNotExist()
        file.writeText("")
        compose.onNodeWithText("Erneut versuchen").performClick()
        waitFor("leech_empty")
    }
}
