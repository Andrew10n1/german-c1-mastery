package com.example.ui.screens

import android.app.Application
import android.graphics.Bitmap
import androidx.activity.ComponentActivity
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.semantics.SemanticsActions
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.assertTextEquals
import androidx.compose.ui.test.hasTestTag
import androidx.compose.ui.test.junit4.StateRestorationTester
import androidx.compose.ui.test.junit4.createAndroidComposeRule
import androidx.compose.ui.test.onAllNodesWithTag
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollTo
import androidx.compose.ui.test.performScrollToNode
import androidx.compose.ui.test.performSemanticsAction
import androidx.compose.ui.test.performTextInput
import androidx.compose.ui.test.performTouchInput
import androidx.compose.ui.test.click
import androidx.compose.ui.text.TextLayoutResult
import androidx.compose.ui.unit.Density
import com.example.domain.engine.MySourceStore
import com.example.domain.vocabulary.ContextualWordMeaning
import com.example.ui.components.SentenceTranslationUiState
import com.example.ui.components.WordLookupUiState
import com.example.ui.theme.GermanC1Theme
import java.io.File
import java.util.concurrent.CopyOnWriteArrayList
import kotlinx.coroutines.CompletableDeferred
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.rules.TemporaryFolder
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode

@RunWith(RobolectricTestRunner::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(sdk = [35], application = Application::class, qualifiers = "w355dp-h809dp-xxhdpi")
class PrivateSourceRoomHostTest {
    @get:Rule val compose = createAndroidComposeRule<ComponentActivity>()
    @get:Rule val tmp = TemporaryFolder()
    private val sentence = "Die Stadtverwaltung beschließt neue Radwege für den nördlichen Stadtteil."
    private val body = "$sentence Nach Ansicht der Fachleute reicht das nicht aus. Die Menschen auf dem Land wollen mit dem Rad zur Arbeit fahren, wenn die Straßen sicher genug sind."
    private fun node(tag: String) = compose.onNodeWithTag(tag)
    private fun waitFor(tag: String) = compose.waitUntil(10_000) { compose.onAllNodesWithTag(tag).fetchSemanticsNodes().isNotEmpty() }
    private fun store() = MySourceStore(File(tmp.root, "private-sources"))
    private fun snap(name: String) {
        val out = System.getProperty("sonare.host.sourceFrames")?.let(::File) ?: return
        check(out.isDirectory || out.mkdirs())
        compose.runOnIdle {
            val view = compose.activity.window.decorView
            val image = Bitmap.createBitmap(view.width, view.height, Bitmap.Config.ARGB_8888)
            view.draw(android.graphics.Canvas(image))
            File(out, "$name.png").outputStream().use { check(image.compress(Bitmap.CompressFormat.PNG, 100, it)) }
            image.recycle()
        }
    }
    private fun open(id: String) {
        val tag = "meine_quellen_item_$id"
        waitFor("meine_quellen_list")
        node("meine_quellen_list").performScrollToNode(hasTestTag(tag))
        node(tag).performClick()
        waitFor("meine_quellen_reader")
    }
    private fun tapFirstParagraph(word: String) {
        val tag = "meine_quellen_paragraph_0"
        node("meine_quellen_reader").performScrollToNode(hasTestTag(tag))
        val layouts = mutableListOf<TextLayoutResult>()
        node(tag).performSemanticsAction(SemanticsActions.GetTextLayoutResult) { it(layouts) }
        val layout = layouts.single()
        val offset = layout.layoutInput.text.text.indexOf(word)
        check(offset >= 0)
        node(tag).performTouchInput { click(layout.getBoundingBox(offset + 1).center) }
    }

    @Test fun paragraphTapNeedsExactExcerptApprovalAndTranslationNeedsASeparateTap() {
        val store = store()
        val source = (store.add("Private Notiz", null, "eingefügter Text", body, false) as MySourceStore.AddResult.Added).source
        val calls = CopyOnWriteArrayList<List<String>>()
        val translations = CopyOnWriteArrayList<String>()
        val saves = CopyOnWriteArrayList<String>()
        var lookup by mutableStateOf<WordLookupUiState>(WordLookupUiState.Idle)
        compose.setContent {
            GermanC1Theme {
                MeineQuellenScreen(onBack = {}, store = store, wordLookupState = lookup,
                    sentenceTranslationState = SentenceTranslationUiState.Hidden,
                    onWordTapped = { word, context, title ->
                        calls.add(listOf(word, context, title))
                        lookup = WordLookupUiState.Ready(word, context, ContextualWordMeaning(word, word,
                            "Ein Amt vor Ort.", "municipal administration", "English", "neutral", "", context, title, null))
                    },
                    onDismissWordSheet = { lookup = WordLookupUiState.Idle },
                    onSaveTappedWord = { saves.add((lookup as WordLookupUiState.Ready).sentence) },
                    onTranslateSentence = { translations.add((lookup as WordLookupUiState.Ready).sentence) })
            }
        }
        waitFor("meine_quellen_list")
        snap("01-shelf-normal")
        open(source.id)
        snap("02-reader-normal")
        tapFirstParagraph("Stadtverwaltung")
        node("meine_quellen_lookup_excerpt").assertTextEquals(sentence)
        assertTrue(calls.isEmpty())
        snap("03-lookup-review-normal")
        node("meine_quellen_lookup_review_close").performClick()
        assertTrue(calls.isEmpty())
        tapFirstParagraph("Stadtverwaltung")
        node("meine_quellen_lookup_send").performScrollTo().performClick()
        assertEquals(listOf(listOf("Stadtverwaltung", sentence, "Private Notiz")), calls.toList())
        compose.onNodeWithText("Satz übersetzen").performScrollTo().performClick()
        assertTrue(translations.isEmpty())
        node("meine_quellen_translation_excerpt").assertTextEquals(sentence)
        node("meine_quellen_translation_review_close").performClick()
        assertTrue(translations.isEmpty())
        compose.onNodeWithText("Satz übersetzen").performScrollTo().performClick()
        node("meine_quellen_translation_send").performScrollTo().performClick()
        assertEquals(listOf(sentence), translations.toList())
        compose.onNodeWithText("Zu meinem Wortschatz").performScrollTo().performClick()
        assertTrue(saves.isEmpty())
        node("meine_quellen_save_excerpt").assertTextEquals(sentence)
        snap("06-vocabulary-backup-review-normal")
        node("meine_quellen_save_review_close").performClick()
        assertTrue(saves.isEmpty())
        compose.onNodeWithText("Zu meinem Wortschatz").performScrollTo().performClick()
        node("meine_quellen_save_confirm").performScrollTo().performClick()
        assertEquals(listOf(sentence), saves.toList())
        assertEquals(body, store.get(source.id)?.text)
    }

    @Test fun shelfAndExactReaderReturnKeepPlaceAtTwoHundredPercent() {
        val store = store()
        val text = (1..12).joinToString("\n\n") { "Abschnitt $it. $body" }
        val source = (store.add("Eine private Lesekopie", null, "eingefügter Text", text, false) as MySourceStore.AddResult.Added).source
        val restoration = StateRestorationTester(compose)
        restoration.setContent {
            val density = LocalDensity.current
            CompositionLocalProvider(LocalDensity provides Density(density.density, 2f)) {
                GermanC1Theme { MeineQuellenScreen(onBack = {}, store = store) }
            }
        }
        open(source.id)
        val target = "meine_quellen_paragraph_7"
        node("meine_quellen_reader").performScrollToNode(hasTestTag(target))
        node(target).assertIsDisplayed()
        snap("04-reader-place-200")
        restoration.emulateSavedInstanceStateRestore()
        waitFor(target)
        node(target).assertIsDisplayed()
        node("meine_quellen_reader_back").performClick()
        val row = "meine_quellen_item_${source.id}"
        node(row).assertIsDisplayed()
        snap("05-shelf-return-200")
        node(row).performClick()
        node(target).assertIsDisplayed()
    }

    @Test fun aShareArrivingDuringARejectedImportDoesNotReplaceTheDraftSilently() {
        val store = store()
        var shared by mutableStateOf<String?>(null)
        val gate = CompletableDeferred<MySourceImporter.Prepared>()
        val submitted = CopyOnWriteArrayList<String>()
        compose.setContent {
            GermanC1Theme { MeineQuellenScreen(onBack = {}, store = store, initialInput = shared,
                onInitialInputConsumed = { shared = null }, importer = { submitted.add(it); gate.await() }) }
        }
        waitFor("meine_quellen_input")
        node("meine_quellen_input").performTextInput("Mein erster Entwurf")
        node("meine_quellen_add").performScrollTo().performClick()
        compose.waitUntil(8_000) { submitted.isNotEmpty() }
        compose.runOnIdle { shared = "Ein neuer geteilter Inhalt" }
        compose.waitForIdle()
        node("meine_quellen_share_review").assertDoesNotExist()
        gate.complete(MySourceImporter.Prepared.Rejected("Dieser Entwurf konnte nicht gelesen werden."))
        waitFor("meine_quellen_share_review")
        node("meine_quellen_share_review_close").performClick()
        node("meine_quellen_input").assertIsDisplayed()
        compose.onNodeWithText("Mein erster Entwurf").assertExists()
        compose.runOnIdle { shared = "Ein bewusst übernommener Inhalt" }
        waitFor("meine_quellen_share_review")
        node("meine_quellen_share_apply").performScrollTo().performClick()
        compose.onNodeWithText("Ein bewusst übernommener Inhalt").assertExists()
        assertEquals(listOf("Mein erster Entwurf"), submitted.toList())
        assertTrue(store.list().isEmpty())
    }

    @Test fun fullShelfDoesNotDropAnySourceOrLoseTheFailedDraft() {
        val shelf = store()
        repeat(MySourceStore.MAX_ITEMS) { i ->
            check(shelf.add("Notiz ${i + 1}", null, "eingefügter Text", body, false, now = i.toLong()) is MySourceStore.AddResult.Added)
        }
        val original = shelf.list().map { it.id }
        val draft = "$body Die Regierung hat gestern beschlossen, dass die Städte mehr Geld für sichere Radwege bekommen."
        compose.setContent {
            val density = LocalDensity.current
            CompositionLocalProvider(LocalDensity provides Density(density.density, 2f)) {
                GermanC1Theme { MeineQuellenScreen(onBack = {}, store = shelf) }
            }
        }
        waitFor("meine_quellen_open_import")
        node("meine_quellen_open_import").performClick()
        waitFor("meine_quellen_input")
        node("meine_quellen_head").assertDoesNotExist()
        node("meine_quellen_step").assertIsDisplayed()
        snap("08-source-backup-disclosure-200")
        node("meine_quellen_privacy").performScrollTo().assertIsDisplayed()
        snap("09-source-backup-disclosure-scrolled-200")
        node("meine_quellen_input").performScrollTo().performTextInput(draft)
        node("meine_quellen_add").performScrollTo().performClick()
        waitFor("meine_quellen_message")
        node("meine_quellen_message").performScrollTo().assertTextEquals("Die Liste ist voll (30 Quellen). Lösche zuerst eine Quelle.")
        snap("07-full-shelf-200")
        assertEquals(original, shelf.list().map { it.id })
        node("meine_quellen_back").performClick()
        node("meine_quellen_open_import").assertTextEquals("Entwurf bearbeiten")
        node("meine_quellen_open_import").performClick()
        compose.onNodeWithText(draft).assertExists()
    }

}
