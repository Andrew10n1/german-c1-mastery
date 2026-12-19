package com.example.ui.screens

import androidx.activity.ComponentActivity
import androidx.compose.ui.test.assertIsEnabled
import androidx.compose.ui.test.assertIsNotEnabled
import androidx.compose.ui.test.assertTextContains
import androidx.compose.ui.test.junit4.createAndroidComposeRule
import androidx.compose.ui.test.hasTestTag
import androidx.compose.ui.test.performScrollToNode
import androidx.compose.ui.test.performScrollTo
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performTextInput
import com.example.domain.engine.MySourceStore
import com.example.domain.engine.MySourceText
import com.example.ui.theme.GermanC1Theme
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.rules.TemporaryFolder
import org.junit.runner.RunWith
import com.example.SonareRobolectricTestRunner
import org.robolectric.annotation.Config
import java.io.File

/** Meine Quellen (8 Dec 2026): list, add, provenance, reader open, delete, honest rejections. */
@RunWith(SonareRobolectricTestRunner::class)
@Config(sdk = [35], qualifiers = "w360dp-h780dp-xxhdpi")
class MeineQuellenScreenTest {
    @get:Rule val compose = createAndroidComposeRule<ComponentActivity>()
    @get:Rule val tmp = TemporaryFolder()

    private val german = "Die Regierung hat gestern beschlossen, dass die Städte mehr Geld für den Ausbau der Radwege bekommen. " +
        "Nach Ansicht der Fachleute ist das nicht genug, weil der Verkehr in den Städten sehr stark zunimmt und die Menschen " +
        "auch auf dem Land mit dem Rad zur Arbeit fahren wollen. Es wird noch lange darüber gesprochen werden, ob die Mittel reichen."

    private fun store() = MySourceStore(File(tmp.root, "my-sources"))

    private fun show(store: MySourceStore, importer: suspend (String) -> MySourceImporter.Prepared = { MySourceImporter.fromInput(it) }) {
        compose.setContent { GermanC1Theme { MeineQuellenScreen(onBack = {}, store = store, importer = importer) } }
        compose.waitForIdle()
        // The screen loads the list in a LaunchedEffect on Dispatchers.IO, which waitForIdle does not await.
        // On a loaded shard the read can land after the test's first assertion; wait until the load has
        // settled (either the empty hint or an item row is composed) before any caller asserts.
        compose.waitUntil(10_000) {
            compose.onAllNodes(androidx.compose.ui.test.hasTestTag("meine_quellen_empty")).fetchSemanticsNodes().isNotEmpty() ||
                compose.onAllNodes(androidx.compose.ui.test.hasTestTag("meine_quellen_list")).fetchSemanticsNodes().isNotEmpty() ||
                compose.onAllNodes(androidx.compose.ui.test.hasTestTag("meine_quellen_import")).fetchSemanticsNodes().isNotEmpty() ||
                compose.onAllNodes(androidx.compose.ui.test.hasTestTag("meine_quellen_message")).fetchSemanticsNodes().isNotEmpty()
        }
        compose.waitForIdle()
    }

    @Test fun sharedTextPrefillsTheInputOnceAndWaitsForATap() {
        val s = store()
        var consumed = 0
        compose.setContent {
            GermanC1Theme { MeineQuellenScreen(onBack = {}, store = s, initialInput = "https://example.org/a", onInitialInputConsumed = { consumed++ }) }
        }
        compose.waitUntil(5_000) { compose.onAllNodes(hasTestTag("meine_quellen_input")).fetchSemanticsNodes().isNotEmpty() }
        compose.onNodeWithTag("meine_quellen_input").assertTextContains("https://example.org/a")
        compose.onNodeWithTag("meine_quellen_message").assertExists()
        compose.onNodeWithTag("meine_quellen_add").assertIsEnabled()
        assertEquals(1, consumed)
        assertEquals(0, s.list().size)
    }

    @Test fun emptyListShowsTheHintAndAddIsDisabledUntilThereIsInput() {
        show(store())
        compose.onNodeWithTag("meine_quellen_empty").assertExists()
        compose.onNodeWithTag("meine_quellen_add").assertIsNotEnabled()
        compose.onNodeWithTag("meine_quellen_input").performTextInput("x")
        compose.onNodeWithTag("meine_quellen_add").assertIsEnabled()
    }

    @Test fun pastedGermanTextIsStoredAndOpensInTheReaderWithProvenance() {
        val s = store()
        show(s)
        compose.onNodeWithTag("meine_quellen_input").performTextInput(german)
        compose.onNodeWithTag("meine_quellen_add").performClick()
        compose.waitUntil(5_000) { compose.onAllNodes(androidx.compose.ui.test.hasTestTag("meine_quellen_reader")).fetchSemanticsNodes().isNotEmpty() }
        compose.onNodeWithTag("meine_quellen_provenance").assertExists()
        compose.onNodeWithText("QUELLE: EINGEFÜGTER TEXT · VOM LERNENDEN HINZUGEFÜGT").assertExists()
        compose.onNodeWithTag("meine_quellen_paragraph_0").assertExists()
        assertEquals(1, s.list().size)
        assertTrue(s.list().single().isPasted)
    }

    @Test fun readerOffersLevelEstimateExercisesAndWordsFromTheLearnersOwnText() {
        val s = store()
        val long = (1..4).joinToString("\n\n") {
            "Die Regierung hat die Entscheidung gestern lange besprochen und am Abend beschlossen, weil die Gesellschaft mehr Verantwortung von der Wirtschaft erwartet. " +
                "Nach Ansicht vieler Fachleute bleibt die Möglichkeit einer Einigung bestehen, wenn die Bedeutung der Forschung anerkannt wird und die Gemeinde die Ergebnisse veröffentlicht."
        }
        val item = (s.add("Eigener Text", null, "eingefügter Text", long, false) as MySourceStore.AddResult.Added).source
        show(s)
        compose.onNodeWithTag("meine_quellen_list").performScrollToNode(hasTestTag("meine_quellen_item_${item.id}"))
        compose.onNodeWithTag("meine_quellen_item_${item.id}").performClick()
        compose.onNodeWithTag("meine_quellen_reader").assertExists()
        compose.onNodeWithTag("meine_quellen_reader").performScrollToNode(hasTestTag("article_exercises_note"))
        compose.onNodeWithTag("article_exercises_note").assertExists()
        compose.onNodeWithTag("article_exercises_note").assertTextContains("Ohne KI, nach festen Regeln erstellt.", substring = true)
    }

    @Test fun listShowsOriginAndAddedByLearnerAndRequiresNamedDeleteConfirmation() {
        val s = store()
        val a = (s.add("Radwege", "https://www.zeit.de/a", "zeit.de", german, false) as MySourceStore.AddResult.Added).source
        show(s)
        compose.onNodeWithTag("meine_quellen_list").performScrollToNode(hasTestTag("meine_quellen_item_${a.id}"))
        compose.onNodeWithText("ZEIT.DE").assertExists()
        compose.onNodeWithText("Vom Lernenden hinzugefügt", substring = true).assertExists()
        compose.onNodeWithTag("meine_quellen_delete_${a.id}").performClick()
        assertEquals(1, s.list().size)
        compose.onNodeWithTag("meine_quellen_delete_title").assertTextContains("Radwege")
        compose.onNodeWithTag("meine_quellen_delete_review_close").performClick()
        assertEquals(1, s.list().size)
        compose.onNodeWithTag("meine_quellen_delete_${a.id}").performClick()
        compose.onNodeWithTag("meine_quellen_delete_confirm").performScrollTo().performClick()
        compose.waitUntil(5_000) { s.list().isEmpty() }
        // The store empties first; the screen recomposes a frame later, so wait for the node itself.
        compose.waitUntil(5_000) { compose.onAllNodes(androidx.compose.ui.test.hasTestTag("meine_quellen_empty")).fetchSemanticsNodes().isNotEmpty() }
        compose.onNodeWithTag("meine_quellen_empty").assertExists()
    }

    @Test fun rejectedInputShowsTheReasonAndStoresNothing() {
        val s = store()
        show(s)
        compose.onNodeWithTag("meine_quellen_input").performTextInput("Zu kurz.")
        compose.onNodeWithTag("meine_quellen_add").performClick()
        compose.waitUntil(5_000) { compose.onAllNodes(androidx.compose.ui.test.hasTestTag("meine_quellen_message")).fetchSemanticsNodes().isNotEmpty() }
        compose.onNodeWithText("zu kurz", substring = true).assertExists()
        assertTrue(s.list().isEmpty())
    }

    @Test fun linkInputGoesThroughTheImporterAndKeepsTheHostAsOrigin() {
        val s = store()
        show(s, importer = { MySourceImporter.Prepared.Ready("Aus dem Netz", "https://example.de/a", "example.de", german, false) })
        compose.onNodeWithTag("meine_quellen_input").performTextInput("https://example.de/a")
        compose.onNodeWithTag("meine_quellen_add").performClick()
        compose.waitUntil(5_000) { s.list().isNotEmpty() }
        assertEquals("example.de", s.list().single().origin)
        assertEquals("https://example.de/a", s.list().single().url)
    }

    @Test fun backupDisclosureMatchesTheSourceDirectoryAndDeletionScope() {
        assertTrue("my-sources" in com.example.data.backup.BackupScope.ALL_FILE_DIRS)
        assertTrue(com.example.data.backup.BackupScope.includesFile("my-sources", "reading-copy.src"))
        val s = store()
        val item = (s.add("Private Lesekopie", null, "eingefügter Text", german, false) as MySourceStore.AddResult.Added).source
        show(s)
        compose.onNodeWithTag("meine_quellen_open_import").performClick()
        compose.onNodeWithTag("meine_quellen_privacy").performScrollTo().assertTextContains("auch über Android", substring = true)
        compose.onNodeWithTag("meine_quellen_back").performClick()
        compose.onNodeWithTag("meine_quellen_list").performScrollToNode(hasTestTag("meine_quellen_item_${item.id}"))
        compose.onNodeWithTag("meine_quellen_delete_${item.id}").performClick()
        compose.onNodeWithTag("meine_quellen_delete_disclosure").assertTextContains("Vorhandene Sicherungen", substring = true)
        compose.onNodeWithTag("meine_quellen_delete_review_close").performClick()
        compose.onNodeWithTag("meine_quellen_item_${item.id}").performClick()
        compose.onNodeWithTag("meine_quellen_info_btn").performClick()
        compose.onNodeWithTag("meine_quellen_info_line_2").assertTextContains("Android-Sicherung oder Gerätewechsel", substring = true)
    }

    @Test fun importerRejectsEnglishShortAndBadLinksWithGermanMessages() {
        val english = "The government decided yesterday that the cities will receive more money for the expansion of cycle paths. " +
            "According to the experts this is not enough, because the traffic in the cities is growing very fast and the people " +
            "in the countryside also want to cycle to work. It will be discussed for a long time whether the funds are sufficient."
        assertTrue((MySourceImporter.fromPasted(english) as MySourceImporter.Prepared.Rejected).messageDe.contains("nicht auf Deutsch"))
        assertTrue((MySourceImporter.fromPasted("Kurz") as MySourceImporter.Prepared.Rejected).messageDe.contains("zu kurz"))
        assertTrue((MySourceImporter.fromPasted("  ") as MySourceImporter.Prepared.Rejected).messageDe.contains("einfügen"))
        val ready = MySourceImporter.fromPasted(german) as MySourceImporter.Prepared.Ready
        assertEquals(MySourceImporter.PASTED_ORIGIN, ready.origin)
        assertEquals(null, ready.url)
    }

    @Test fun importerReadsAnArticleFromHtmlAndRejectsAPageWithoutText() {
        val html = "<html><body><article><h1>Radwege im Aufwind</h1><p>$german</p><p>$german</p></article></body></html>"
        val ok = MySourceImporter.fromHtml(html, "https://www.example.de/a", "example.de") as MySourceImporter.Prepared.Ready
        assertEquals("Radwege im Aufwind", ok.title)
        assertEquals("example.de", ok.origin)
        assertTrue(MySourceText.wordCount(ok.text) > 80)
        val none = MySourceImporter.fromHtml("<html><body><div>nichts</div></body></html>", "https://www.example.de/a", "example.de")
        assertTrue(none is MySourceImporter.Prepared.Rejected)
    }

    @Test fun localReadFailureIsNotEmptyAndRetryRecoversTheSameCopies() {
        val s = store()
        val saved = (s.add("Lokale Lesekopie", null, "eingefügter Text", german, false) as MySourceStore.AddResult.Added).source
        var attempts = 0
        var imports = 0
        compose.setContent {
            GermanC1Theme {
                MeineQuellenScreen(onBack = {}, store = s, importer = {
                    imports++
                    error("Retry must not invoke import")
                }, listSources = {
                    if (++attempts == 1) throw java.io.IOException("Synthetic local read failure")
                    it.list()
                })
            }
        }
        compose.onNodeWithTag("meine_quellen_load_error").assertExists()
        compose.onNodeWithTag("meine_quellen_empty").assertDoesNotExist()
        compose.onNodeWithTag("meine_quellen_add").assertDoesNotExist()
        compose.onNodeWithTag("meine_quellen_load_retry").performScrollTo().performClick()
        val tag = "meine_quellen_item_${saved.id}"
        compose.onNodeWithTag("meine_quellen_list").performScrollToNode(hasTestTag(tag))
        compose.onNodeWithTag(tag).performClick()
        compose.onNodeWithTag("meine_quellen_provenance").assertExists()
        compose.runOnIdle { compose.activity.onBackPressedDispatcher.onBackPressed() }
        compose.onNodeWithTag(tag).assertExists()
        compose.runOnIdle { assertEquals(2, attempts); assertEquals(0, imports) }
        assertEquals(saved.id, s.list().single().id)
    }

    @Test fun systemBackAndReaderReturnKeepAnUnsubmittedLocalDraft() {
        val s = store()
        val saved = (s.add("Andere Lesekopie", null, "eingefügter Text", german, false) as MySourceStore.AddResult.Added).source
        show(s, importer = { error("The unsubmitted draft must stay local") })
        val draft = "Dies bleibt mein Entwurf."
        val openForm = compose.onNodeWithTag("meine_quellen_open_import")
        val input = compose.onNodeWithTag("meine_quellen_input")
        openForm.performClick()
        input.performTextInput(draft)
        compose.runOnIdle { compose.activity.onBackPressedDispatcher.onBackPressed() }
        val tag = "meine_quellen_item_${saved.id}"
        compose.onNodeWithTag("meine_quellen_list").performScrollToNode(hasTestTag(tag))
        compose.onNodeWithTag(tag).performClick()
        compose.onNodeWithTag("meine_quellen_provenance").assertExists()
        compose.runOnIdle { compose.activity.onBackPressedDispatcher.onBackPressed() }
        openForm.performClick()
        input.assertTextContains(draft)
        assertEquals(saved.id, s.list().single().id)
    }

}
