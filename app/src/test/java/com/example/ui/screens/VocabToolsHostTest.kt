package com.example.ui.screens

import android.app.Application
import android.graphics.Bitmap
import androidx.activity.ComponentActivity
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.getValue
import androidx.compose.runtime.setValue
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.test.*
import androidx.compose.ui.test.junit4.createAndroidComposeRule
import androidx.compose.ui.unit.Density
import androidx.room.Room
import com.example.SonareRobolectricTestRunner
import com.example.data.local.AppDatabase
import com.example.domain.engine.createDiagnosticController
import com.example.domain.engine.enrollVocabularyCards
import com.example.domain.vocabulary.Flashcard
import com.example.domain.vocabulary.VocabularyFrequencyRanker
import com.example.ui.theme.GermanC1Theme
import java.io.File
import java.io.IOException
import kotlinx.coroutines.CompletableDeferred
import kotlinx.coroutines.runBlocking
import org.junit.Assert.*
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode

@RunWith(SonareRobolectricTestRunner::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(sdk = [35], application = Application::class, qualifiers = "w360dp-h820dp-xxhdpi")
class VocabToolsHostTest {
    @get:Rule val compose = createAndroidComposeRule<ComponentActivity>()
    private fun card(id: String, expr: String, meaning: String) = Flashcard(id, expr, meaning, "Lokaler Testsatz.", null, null)
    private fun byTag(tag: String) = compose.onNodeWithTag(tag)
    private fun await(tag: String) = compose.waitUntil(8_000) { compose.onAllNodesWithTag(tag).fetchSemanticsNodes().isNotEmpty() }

    @Test fun importPresentsMeaningBeforeSavingAndRetriesExactCardsWithoutResettingExistingDueDate() {
        val deck = listOf(card("volume", "der Band", "book volume"), card("ribbon", "das Band", "ribbon"),
            card("cat", "die Katze", "cat"), card("pumpkin", "der Kürbis", "pumpkin"))
        val context = compose.activity.application
        val db = Room.inMemoryDatabaseBuilder(context, AppDatabase::class.java).allowMainThreadQueries().build()
        val controller = createDiagnosticController(context = context, database = db)
        val base = 1_810_000_000_000L
        val start = runBlocking {
            controller.enrollVocabularyCards(setOf("cat"), 2, now = base)
            db.diagnosticDao().getSrsState("cat")
        }
        val releaseWrite = CompletableDeferred<Unit>()
        val calls = mutableListOf<Pair<Set<String>, Int>>()
        var returned = 0
        var closed = 0
        try {
            compose.setContent {
                GermanC1Theme {
                    val d = LocalDensity.current
                    CompositionLocalProvider(LocalDensity provides Density(d.density, 2f)) {
                        var chapter by androidx.compose.runtime.remember { androidx.compose.runtime.mutableFloatStateOf(.57f) }
                        Box(Modifier.fillMaxSize().background(com.example.ui.ds.Immersive.Base)) {
                            val focus = rememberSonareCinematicChapter(chapter)
                            SonareCinematicBay(focus, 178.dp, .33f, modifier = Modifier.padding(start = 14.dp, end = 14.dp, top = 48.dp),
                                surfaceTag = "fixture_vocab_tool_stage")
                            VocabImportScreen(deck, enroll = { ids, days ->
                                calls += ids to days
                                if (calls.size == 1) { releaseWrite.await(); throw IOException("host storage error") }
                                controller.enrollVocabularyCards(ids, days, now = base + 5000)
                            }, onDone = { returned++ }, onBack = { closed++ }, onChapter = { chapter = it.position })
                        }
                    }
                }
            }
            byTag("vocab_import_input").performScrollTo().performTextReplacement("Band, Kürbis, Katze, unbekannteswort")
            byTag("vocab_import_check").performScrollTo().performClick()
            await("vocab_import_choice_ribbon")
            byTag("vocab_import_matched").performScrollTo().assertTextEquals("2 Karten ausgewählt")
            byTag("vocab_import_choice_ribbon").performScrollTo().assertIsDisplayed()
            byTag("vocab_import_choice_volume").performScrollTo().assertIsDisplayed()
            snap("01-word-import-choice-200")
            byTag("vocab_import_choice_ribbon").performScrollTo().performClick()
            byTag("vocab_import_matched").assertTextEquals("3 Karten ausgewählt")
            byTag("vocab_import_apply").performScrollTo().performClick().assertIsNotEnabled()
            byTag("vocab_import_check").assertIsNotEnabled()
            byTag("vocab_import_back").assertIsNotEnabled()
            assertEquals(listOf(requireNotNull(start)), runBlocking { db.diagnosticDao().getAllSrsStatesOnce() })
            compose.runOnIdle { releaseWrite.complete(Unit) }
            await("vocab_import_error")
            byTag("vocab_import_done").assertDoesNotExist()
            byTag("vocab_import_apply").performScrollTo().performClick()
            await("vocab_tool_receipt")
            byTag("vocab_tool_receipt").performScrollTo().assertTextEquals("2 neue Karten hinzugefügt.")
            byTag("vocab_import_done").performScrollTo().assertIsDisplayed()
            snap("02-word-import-receipt-200")
            val after = runBlocking { db.diagnosticDao().getAllSrsStatesOnce().associateBy { it.cardId } }
            assertEquals(start, after["cat"])
            assertEquals(setOf("cat", "pumpkin", "ribbon"), after.keys)
            assertEquals(base + 5000, after["ribbon"]?.nextReviewAt)
            assertTrue(after.values.all { it.repetitions == 0 && it.lastQuality == 0 && it.lastReviewedAt == 0L })
            assertTrue(runBlocking { db.diagnosticDao().getRecentLearningObservations(20).isEmpty() })
            byTag("vocab_import_done").performClick()
            compose.runOnIdle { assertEquals(listOf(setOf("ribbon", "cat", "pumpkin") to 0, setOf("ribbon", "cat", "pumpkin") to 0), calls); assertEquals(1, returned); assertEquals(0, closed) }
            println("SONARE_IMPORT_HOST_OK explicitSense=true exactRetry=true inserted=2 evidence=none font=200")
        } finally { db.close() }
    }

    @Test fun placementRecordsOnlyMarkedCardsAndAReceiptIsNotALevelClaim() {
        val deck = listOf(card("dog", "Hund", "dog"), card("cat", "Katze", "cat"), card("horse", "Pferd", "horse"), card("fish", "Fisch", "fish"))
        val ranker = VocabularyFrequencyRanker(mapOf("hund" to 105, "katze" to 192, "pferd" to 280, "fisch" to 355))
        val context = compose.activity.application
        val db = Room.inMemoryDatabaseBuilder(context, AppDatabase::class.java).allowMainThreadQueries().build()
        val controller = createDiagnosticController(context = context, database = db)
        val base = 1_810_000_000_000L
        var dueDays = -1
        val saved = mutableListOf<String>()
        try {
            compose.setContent {
                GermanC1Theme {
                    val d = LocalDensity.current
                    CompositionLocalProvider(LocalDensity provides Density(d.density, 2f)) {
                        var chapter by androidx.compose.runtime.remember { androidx.compose.runtime.mutableFloatStateOf(.57f) }
                        Box(Modifier.fillMaxSize().background(com.example.ui.ds.Immersive.Base)) {
                            val focus = rememberSonareCinematicChapter(chapter)
                            SonareCinematicBay(focus, 178.dp, .33f, modifier = Modifier.padding(start = 14.dp, end = 14.dp, top = 48.dp),
                                surfaceTag = "fixture_vocab_placement_stage")
                            VocabPlacementScreen(deck, ranker, enroll = { ids, days ->
                                saved += ids; dueDays = days
                                controller.enrollVocabularyCards(ids, days, now = base)
                            }, onDone = {}, onBack = {}, onChapter = { chapter = it.position })
                        }
                    }
                }
            }
            await("vocab_placement_word")
            repeat(4) { index -> byTag(if (index == 0) "vocab_placement_known" else "vocab_placement_unknown").performScrollTo().performClick() }
            byTag("vocab_placement_result").assertIsDisplayed()
            byTag("vocab_placement_apply").assertIsDisplayed()
            snap("03-vocab-placement-sample-200")
            byTag("vocab_placement_apply").performClick()
            await("vocab_tool_receipt")
            byTag("vocab_tool_receipt").performScrollTo().assertTextEquals("Eine neue Karte hinzugefügt.")
            val row = runBlocking { db.diagnosticDao().getAllSrsStatesOnce().single() }
            assertEquals(saved.single(), row.cardId)
            assertEquals(2, dueDays)
            assertEquals(base + 2 * 86_400_000L, row.nextReviewAt)
            assertEquals(0, row.repetitions)
            assertEquals(0L, row.lastReviewedAt)
            assertTrue(runBlocking { db.diagnosticDao().getRecentLearningObservations(20).isEmpty() })
            byTag("vocab_placement_done").performScrollTo().assertIsDisplayed()
            snap("04-vocab-placement-receipt-200")
        } finally { db.close() }
    }

    private fun snap(name: String) {
        val out = System.getProperty("sonare.host.vocabToolFrames") ?: return
        compose.runOnIdle {
            val view = compose.activity.window.decorView
            val frame = Bitmap.createBitmap(view.width, view.height, Bitmap.Config.ARGB_8888)
            view.draw(android.graphics.Canvas(frame))
            File(out, "$name.png").outputStream().use { check(frame.compress(Bitmap.CompressFormat.PNG, 100, it)) }
            frame.recycle()
        }
    }
}
