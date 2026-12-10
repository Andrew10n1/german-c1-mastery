package com.example.ui.screens

import androidx.test.core.app.ApplicationProvider
import com.example.data.local.AppDatabase
import com.example.data.local.SavedWordReviewItem
import com.example.data.local.SavedWordSenseEntity
import com.example.domain.engine.AnkiExport
import com.example.export.AnkiApkgImport
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import java.io.File

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [35])
class WortschatzExportTest {
    /** Each test starts with an empty saved-word table; nothing here depends on run order. */
    @Before fun wipeSavedWords() {
        ApplicationProvider.getApplicationContext<android.content.Context>()
            .let { AppDatabase.getInstance(it).openHelper.writableDatabase.execSQL("DELETE FROM saved_word_senses") }
    }

    private fun word(provenance: String = "", url: String? = "https://example.org/a", register: String = "gehoben", lemma: String = "Vorhaben") =
        SavedWordSenseEntity("id1", "k", "Vorhabens", lemma, "etwas, das man plant", "plan", "en", register, "", "Das Vorhaben scheitert.", "Beispielzeitung", url, provenance, 1L)

    @Test fun zstdCollectionErrorsStaySpecificAndUnexpectedErrorsStayGeneric() {
        val corrupt = "Die Sammlung in diesem Paket ist beschädigt und kann nicht gelesen werden."
        val oversized = "Die entpackte Sammlung ist zu groß (über 256 MB)."
        val generic = "Der Import hat nicht geklappt. Ist das eine Anki-Datei (.apkg)?"
        assertEquals(corrupt, ankiImportErrorDe(corrupt))
        assertEquals(oversized, ankiImportErrorDe(oversized))
        assertEquals(generic, ankiImportErrorDe("unexpected SQLite error"))
        assertEquals(generic, ankiImportErrorDe(null))
    }

    @Test fun cardKeepsSourceCreditExampleAndFsrsDue() {
        val c = SavedWordReviewItem(word(), 86_400_000L).toAnkiCard()
        assertEquals("Vorhaben", c.front)
        assertEquals("plan\netwas, das man plant", c.back)
        assertEquals("Das Vorhaben scheitert.", c.example)
        assertEquals("Beispielzeitung · https://example.org/a", c.sourceCredit)
        val cols = AnkiExport.row(c).split("\t")
        assertEquals("1970-01-02", cols[4])
        assertEquals("Sonare gehoben", cols[5])
    }

    @Test fun modelMadeEntriesAreLabelledAndUnscheduledCardsHaveNoDue() {
        val c = SavedWordReviewItem(word(provenance = "gemini", url = null), null).toAnkiCard()
        assertEquals("Beispielzeitung · modellgeschätzt", c.sourceCredit)
        assertTrue(c.tags.contains("modellgeschaetzt"))
        assertEquals("", AnkiExport.row(c).split("\t")[4])
    }

    @Test fun lemmaFallsBackToTheTappedWord() {
        assertEquals("Vorhabens", SavedWordReviewItem(word(lemma = ""), null).toAnkiCard().front)
    }

    // Anki .apkg import (10 Dec 2026, item 10; owner reversed the direction: Sonare imports decks).
    // Fixtures are genanki-produced packages, both opened successfully by the official Anki python
    // backend before landing here.

    private fun fixture(name: String): File {
        val f = File.createTempFile("apkg-fixture", ".apkg")
        javaClass.getResourceAsStream("/apkg/$name")!!.use { input -> f.outputStream().use { input.copyTo(it) } }
        return f
    }

    @Test fun importGenericDeckMapsFieldsStripsHtmlAndSkipsBlankFronts() = runTest {
        val context = ApplicationProvider.getApplicationContext<android.content.Context>()
        val r = AnkiApkgImport.importApkgFile(context, fixture("generic-model.apkg"))
        assertEquals(2, r.imported)
        assertEquals(0, r.duplicates)
        assertEquals(2, r.skipped)
        val words = AppDatabase.getInstance(context).savedVocabularyDao().getAllOnce().associateBy { it.word }
        val gelassenheit = words.getValue("die Gelassenheit")
        assertEquals("composure\nruhig bleiben", gelassenheit.translation)
        assertEquals("anki-import", gelassenheit.provenance)
        assertEquals("English", gelassenheit.targetLanguage)
        assertEquals("", gelassenheit.registerDe)
        assertEquals("to get on someone's nerves", words.getValue("jdm. auf die Nerven gehen").translation)
    }

    @Test fun importSonareDeckCarriesExampleAndSource() = runTest {
        val context = ApplicationProvider.getApplicationContext<android.content.Context>()
        val r = AnkiApkgImport.importApkgFile(context, fixture("sonare-model.apkg"))
        assertEquals(1, r.imported)
        val words = AppDatabase.getInstance(context).savedVocabularyDao().getAllOnce().associateBy { it.word }
        val w = words.getValue("die Abkürzung")
        assertEquals("shortcut", w.translation)
        assertEquals("Nimm die Abkürzung.", w.exampleDe)
        assertEquals("Quelle X", w.sourceTitle)
    }

    @Test fun reimportingTheSameDeckSkipsDuplicatesHonestly() = runTest {
        val context = ApplicationProvider.getApplicationContext<android.content.Context>()
        AnkiApkgImport.importApkgFile(context, fixture("generic-model.apkg"))
        val second = AnkiApkgImport.importApkgFile(context, fixture("generic-model.apkg"))
        assertEquals(0, second.imported)
        assertEquals(2, second.duplicates)
        assertEquals(2, second.skipped)
    }

    @Test fun importRejectsANonAnkiFile() = runTest {
        val context = ApplicationProvider.getApplicationContext<android.content.Context>()
        val junk = File.createTempFile("not-anki", ".txt").apply { writeText("kein paket") }
        try {
            AnkiApkgImport.importApkgFile(context, junk)
            throw AssertionError("import of a text file must fail")
        } catch (expected: Exception) {
            assertTrue(true)
        }
    }

    @Test fun stripHtmlKeepsTextAndDecodesEntities() {
        assertEquals("a\nb", AnkiApkgImport.stripHtml("a<br>b"))
        assertEquals("Tom & Jerry", AnkiApkgImport.stripHtml("Tom &amp; Jerry"))
        assertEquals("s'Müller", AnkiApkgImport.stripHtml("s&#39;M&uuml;ller"))
        assertEquals("fett", AnkiApkgImport.stripHtml("<b>fett</b>"))
    }

    @Test fun importCurrentAnkiFormatReadsFieldsTable() = runTest {
        val context = ApplicationProvider.getApplicationContext<android.content.Context>()
        // Byte-for-byte legacy-mode export of the official 26.11 backend ("Ältere Anki-Versionen
        // unterstützen"): plain collection.anki21, field names in the fields table.
        val r = AnkiApkgImport.importApkgFile(context, fixture("current-format.apkg"), "English")
        assertEquals(2, r.imported)
        assertEquals(0, r.skipped)
        val words = AppDatabase.getInstance(context).savedVocabularyDao().getAllOnce().associateBy { it.word }
        assertEquals("stamina\ndie Ausdauer trainieren", words.getValue("die Ausdauer").translation)
        assertEquals("to accuse someone of something", words.getValue("jdm. etwas unterstellen").translation)
    }

    @Test fun importRejectsAZipAZipWithoutACollection() = runTest {
        val context = ApplicationProvider.getApplicationContext<android.content.Context>()
        val noCollection = File.createTempFile("no-collection", ".apkg")
        java.util.zip.ZipOutputStream(noCollection.outputStream()).use { zip ->
            zip.putNextEntry(java.util.zip.ZipEntry("media"))
            zip.write("{}".toByteArray())
            zip.closeEntry()
        }
        try {
            AnkiApkgImport.importApkgFile(context, noCollection, "English")
            throw AssertionError("a zip without a collection must fail")
        } catch (expected: Exception) {
            assertTrue(true)
        }
    }

    @Test fun importedAnkiWordsAreNotLabelledModelMadeOnReexport() = runTest {
        val context = ApplicationProvider.getApplicationContext<android.content.Context>()
        AnkiApkgImport.importApkgFile(context, fixture("sonare-model.apkg"), "English")
        val entity = AppDatabase.getInstance(context).savedVocabularyDao().getAllOnce().single { it.word == "die Abkürzung" }
        val card = SavedWordReviewItem(entity, null).toAnkiCard()
        assertTrue(!card.tags.contains("modellgeschaetzt"))
        assertTrue(!card.sourceCredit.contains("modellgeschätzt"))
        assertEquals("Quelle X", card.sourceCredit)
    }

    @Test fun currentDefaultExportImportsItsRealNotes() = runTest {
        // Fixture is a byte-for-byte default export produced by the official 26.11 backend: the
        // collection is zstd-compressed (collection.anki21b) and the compat collection.anki2 holds
        // only an upgrade placeholder. Sonare decodes the compressed collection and must import
        // exactly its two real notes, never the placeholder.
        val context = ApplicationProvider.getApplicationContext<android.content.Context>()
        val r = AnkiApkgImport.importApkgFile(context, fixture("current-default-export.apkg"), "English")
        assertEquals(2, r.imported)
        assertEquals(0, r.duplicates)
        assertEquals(0, r.skipped)
        val words = AppDatabase.getInstance(context).savedVocabularyDao().getAllOnce().map { it.word }.toSet()
        assertEquals(setOf("die Ausdauer", "jdm. etwas unterstellen"), words)
    }

    @Test fun lessonSavedWordIsNotCollapsedByImport() = runTest {
        // A word already saved through lessons carries its own AI gloss in meaningDe, so its sense
        // key differs from an imported card's. The import must NOT treat it as a duplicate: senses
        // are never merged by word alone (merge-lane review, 10 Dec 2026).
        val context = ApplicationProvider.getApplicationContext<android.content.Context>()
        AppDatabase.getInstance(context).savedVocabularyDao().insert(
            SavedWordSenseEntity(
                id = "saved-word:lesson", senseKey = "die ausdauer|die ausdauer|gloss|english",
                word = "die Ausdauer", lemma = "die Ausdauer", meaningDe = "gloss", translation = "stamina",
                targetLanguage = "English", registerDe = "", exampleDe = "", contextSentence = "",
                sourceTitle = "Lektion", sourceUrl = null, provenance = "AI_CONTEXTUAL_GLOSS_V1", createdAt = 1L
            )
        )
        val r = AnkiApkgImport.importApkgFile(context, fixture("current-default-export.apkg"), "English")
        assertEquals(2, r.imported)
        assertEquals(0, r.duplicates)
        val all = AppDatabase.getInstance(context).savedVocabularyDao().getAllOnce()
        assertEquals(3, all.size)
        assertEquals(1, all.count { it.id == "saved-word:lesson" && it.meaningDe == "gloss" })
    }

    @Test fun corruptCompressedCollectionIsRejectedClearly() = runTest {
        // zstd magic followed by garbage: the failure must be the honest "beschädigt" message,
        // not a crash and never a silent placeholder import.
        val context = ApplicationProvider.getApplicationContext<android.content.Context>()
        val broken = File.createTempFile("anki-broken", ".apkg").apply {
            java.util.zip.ZipOutputStream(outputStream()).use { z ->
                z.putNextEntry(java.util.zip.ZipEntry("collection.anki21b"))
                z.write(byteArrayOf(0x28, 0xb5.toByte(), 0x2f, 0xfd.toByte(), 1, 2, 3, 4, 5, 6, 7, 8))
                z.closeEntry()
            }
        }
        try {
            AnkiApkgImport.importApkgFile(context, broken, "English")
            throw AssertionError("a corrupt compressed collection must be refused")
        } catch (expected: IllegalStateException) {
            assertTrue(expected.message!!.contains("beschädigt"))
        } finally {
            broken.delete()
        }
        assertTrue(AppDatabase.getInstance(context).savedVocabularyDao().getAllOnce().isEmpty())
    }
}
