package com.example.ui.screens

import android.app.Application
import android.graphics.Bitmap
import androidx.activity.ComponentActivity
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.assertTextContains
import androidx.compose.ui.test.hasTestTag
import androidx.compose.ui.test.junit4.StateRestorationTester
import androidx.compose.ui.test.junit4.createAndroidComposeRule
import androidx.compose.ui.test.onAllNodesWithTag
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollTo
import androidx.compose.ui.test.performTextClearance
import androidx.compose.ui.test.performTextInput
import androidx.compose.ui.unit.Density
import com.example.OwnTextFeedbackCache
import com.example.data.curriculum.SchreibenTaskLoader
import com.example.data.settings.ErrorJournalStore
import com.example.data.settings.errorJournalDataStore
import com.example.ui.theme.GermanC1Theme
import java.io.File
import java.util.concurrent.CopyOnWriteArrayList
import kotlinx.coroutines.CompletableDeferred
import kotlinx.coroutines.NonCancellable
import kotlinx.coroutines.runBlocking
import kotlinx.coroutines.withContext
import org.json.JSONObject
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.rules.TemporaryFolder
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.RuntimeEnvironment
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode

@RunWith(RobolectricTestRunner::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(sdk = [35], application = Application::class, qualifiers = "w355dp-h809dp-xxhdpi")
class OwnTextDeskHostTest {
    @get:Rule val compose = createAndroidComposeRule<ComponentActivity>()
    @get:Rule val temp = TemporaryFolder()
    private fun node(tag: String) = compose.onNodeWithTag(tag)
    private fun waitFor(tag: String) = compose.waitUntil(10_000) { compose.onAllNodesWithTag(tag).fetchSemanticsNodes().isNotEmpty() }
    private val draft = "Die neue Radstrecke könnte mehr Menschen zur Arbeit bringen, obwohl der Anschluss am Bahnhof noch fehlt. " +
        "Deshalb möchte ich die Vorschläge vergleichen und mit dem Verkehrsausschuss sprechen. Zuerst sollten wir die Kreuzung prüfen. " +
        "Außerdem muss man die Schule bei der Planung berücksichtigen, damit die Kinder auf dem Weg in den Unterricht geschützt sind."
    private val quoted = "obwohl der Anschluss am Bahnhof noch fehlt"
    private fun reply() = """{"criteria":[${listOf("aufgabenerfuellung", "kohaerenz", "wortschatz", "grammatik").joinToString(",") {
        """{"key":"$it","estimate":"solide","comment":"Der Gedankengang ist nachvollziehbar.","quotes":["$quoted"]}"""
    }}],"mistakes":[{"quote":"mehr Menschen zur Arbeit bringen","correction":"mehr Menschen die Fahrt zur Arbeit erleichtern","category":"WORD_CHOICE","explanation":"Der zweite Ausdruck ist genauer."}]}"""
    private fun snap(name: String) {
        val out = System.getProperty("sonare.host.ownWritingFrames")?.let(::File) ?: return
        check(out.isDirectory || out.mkdirs())
        compose.runOnIdle {
            val view = compose.activity.window.decorView
            val frame = Bitmap.createBitmap(view.width, view.height, Bitmap.Config.ARGB_8888)
            view.draw(android.graphics.Canvas(frame))
            File(out, "$name.png").outputStream().use { check(frame.compress(Bitmap.CompressFormat.PNG, 100, it)) }
            frame.recycle()
        }
    }
    private fun readyToSend() {
        waitFor("own_text_ai_start")
        compose.waitUntil(10_000) {
            val nodes = compose.onAllNodesWithTag("own_text_ai_start").fetchSemanticsNodes()
            nodes.isNotEmpty() && !nodes.single().config.contains(androidx.compose.ui.semantics.SemanticsProperties.Disabled)
        }
    }

    @Test fun genuineTaskBankDraftReturnsAndRestoresBeforeEnteringTheOtherDesk() {
        val app = RuntimeEnvironment.getApplication()
        System.getProperty("sonare.host.writingAssets")?.let { path ->
            check((android.content.res.AssetManager::class.java.getDeclaredMethod("addAssetPath", String::class.java)
                .invoke(app.assets, path) as Int) > 0)
        }
        val actual = SchreibenTaskLoader.load(app)
        assertTrue(actual.size >= 40)
        val real = actual.first { it.format == "LESERBRIEF" }
        val restore = StateRestorationTester(compose)
        restore.setContent {
            val density = LocalDensity.current
            CompositionLocalProvider(LocalDensity provides Density(density.density, 2f)) {
                GermanC1Theme { SchreibenAufgabenScreen(onBack = {}) }
            }
        }
        compose.waitUntil(12_000) {
            val target = compose.onAllNodesWithTag("schreiben_filter_LESERBRIEF").fetchSemanticsNodes()
            target.isNotEmpty() && !target.single().config.contains(androidx.compose.ui.semantics.SemanticsProperties.Disabled)
        }
        node("schreiben_filter_LESERBRIEF").performScrollTo().performClick()
        node("schreiben_situation").assertTextContains(real.situationDe)
        node("schreiben_start").performClick()
        node("schreiben_input").performScrollTo().performTextInput("Mein Entwurf zur echten Aufgabe.")
        node("schreiben_fold_criteria").performClick()
        node("schreiben_sheet_criteria_title").assertIsDisplayed()
        snap("01-real-checklist-200")
        node("schreiben_sheet_criteria_close").performClick()
        restore.emulateSavedInstanceStateRestore()
        waitFor("schreiben_input")
        node("schreiben_input").assertTextContains("Mein Entwurf zur echten Aufgabe.")
        node("schreiben_back").performClick()
        node("schreiben_back").performClick()
        node("schreiben_own_text").performScrollTo().performClick()
        node("own_text_title").assertTextContains("Dein Entwurf")
        node("own_text_back").performClick()
        node("schreiben_resume").performScrollTo().performClick()
        node("schreiben_input").assertTextContains("Mein Entwurf zur echten Aufgabe.")
        node("schreiben_next").performClick()
        node("schreiben_next_dialog_title").assertIsDisplayed()
        node("schreiben_next_stay").performScrollTo().performClick()
        node("schreiben_input").assertTextContains("Mein Entwurf zur echten Aufgabe.")
    }

    @Test fun exactSendCacheAndRealJournalReceiptDoNotTreatTheModelAsAGrade() {
        val app = RuntimeEnvironment.getApplication()
        val cache = temp.newFolder("cache")
        val sent = CopyOnWriteArrayList<String>()
        compose.setContent {
            GermanC1Theme {
                OwnTextFeedbackScreen(onBack = {}, initialText = draft, weakSpots = emptyList(), hasKey = { true }, cacheDir = cache,
                    aiCall = { prompt -> sent.add(JSONObject(prompt.substringAfterLast("\n").trim()).getString("lerntext")); reply() })
            }
        }
        snap("02-free-draft-normal")
        node("own_text_check").performClick()
        readyToSend()
        snap("03-local-rules-normal")
        node("own_text_ai_start").performClick()
        node("own_text_send_preview").assertTextContains(draft)
        snap("04-send-review-normal")
        assertTrue(sent.isEmpty())
        node("own_text_send_confirm").performScrollTo().performClick()
        waitFor("own_text_ai_label")
        assertEquals(listOf(draft), sent.toList())
        assertNotNull(OwnTextFeedbackCache(cache).load(draft))
        node("own_text_ai_label").performScrollTo().assertTextContains("Keine Note.", substring = true)
        snap("05-model-feedback-normal")
        node("own_text_journal_0").performScrollTo().performClick()
        assertTrue(runBlocking { ErrorJournalStore.load(app.errorJournalDataStore) }.isEmpty())
        node("own_text_journal_confirm").performScrollTo().performClick()
        compose.waitUntil(10_000) { runBlocking { ErrorJournalStore.load(app.errorJournalDataStore) }.isNotEmpty() }
        compose.waitForIdle()
        node("own_text_journal_receipt_0").assertTextContains("Im Journal")
        val row = runBlocking { ErrorJournalStore.load(app.errorJournalDataStore) }.single()
        assertEquals(1, row.occurrences)
        assertTrue(row.exampleContext.startsWith("KI-Vorschlag"))
        assertTrue(!row.exampleContext.contains(draft))
        snap("06-journal-receipt-normal")
    }

    @Test fun anOldModelAnswerCannotLandAfterEditingAndChangingBack() {
        val result = CompletableDeferred<String>()
        val calls = CopyOnWriteArrayList<String>()
        val cache = temp.newFolder("stale")
        compose.setContent {
            GermanC1Theme { OwnTextFeedbackScreen(onBack = {}, initialText = draft, weakSpots = emptyList(), hasKey = { true }, cacheDir = cache,
                aiCall = { calls.add(it); withContext(NonCancellable) { result.await() } }) }
        }
        node("own_text_check").performClick()
        readyToSend()
        node("own_text_ai_start").performClick()
        node("own_text_send_confirm").performScrollTo().performClick()
        compose.waitUntil(10_000) { calls.size == 1 }
        node("own_text_edit").performClick()
        node("own_text_input").performTextClearance()
        node("own_text_input").performTextInput("Nicht mehr der erste Text. $draft")
        node("own_text_input").performTextClearance()
        node("own_text_input").performTextInput(draft)
        node("own_text_check").performClick()
        readyToSend()
        result.complete(reply())
        compose.waitForIdle()
        node("own_text_ai_label").assertDoesNotExist()
        assertNull(OwnTextFeedbackCache(cache).load(draft))
        assertEquals(1, calls.size)
    }
}
