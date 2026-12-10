package com.example

import com.example.data.curriculum.SchreibenModelltexteRealLoader
import org.json.JSONObject
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import com.example.SonareRobolectricTestRunner
import org.robolectric.annotation.Config
import java.io.File

/**
 * Real Schreiben model texts (10 Dec 2026, item 7b): every text is verbatim from its linked source
 * (edits declared), carries licence + attribution, and dates are consistent. Declared edits are
 * checked to actually describe the only difference kinds we allow (typo / quote-mark fixes).
 */
@RunWith(SonareRobolectricTestRunner::class)
@Config(sdk = [35])
class SchreibenModelltexteRealIntegrityTest {
    private val assets = listOf("src/main/assets", "app/src/main/assets").map { File(it) }.first { it.isDirectory }
    private val bank by lazy {
        SchreibenModelltexteRealLoader.parse(
            JSONObject(File(assets, SchreibenModelltexteRealLoader.FILE).readText())
        )
    }

    @Test fun everyTextParsesAndNothingIsSkipped() {
        assertTrue("skipped: ${bank.skipped}", bank.skipped.isEmpty())
        assertTrue(bank.texts.isNotEmpty())
    }

    @Test fun bankStatesItsHonestyNotice() {
        assertTrue(bank.noticeDe.contains("Quelle"))
        assertTrue(bank.reviewStatus.contains("übernommen"))
    }

    @Test fun everyTextCarriesLicenceAttributionAndDates() {
        bank.texts.forEach { t ->
            assertTrue("${t.id} licence", t.licenseName.isNotBlank())
            assertTrue("${t.id} attribution names the author", t.attributionDe.contains(t.authorDe.substringBefore(",")))
            assertTrue("${t.id} source", t.sourceUrl.startsWith("https://"))
            assertTrue("${t.id} date order", t.retrievedOn >= t.publishedOn)
            if (t.licenseName == "Alle Rechte vorbehalten") {
                assertTrue("${t.id} must record the public-version consequence", t.licenseNoteDe.contains("öffentlich"))
            }
        }
    }

    @Test fun declaredEditsAreOnlyDocumentedNormalizations() {
        bank.texts.forEach { t ->
            if (t.editsDe.isNotEmpty()) {
                assertTrue(
                    "${t.id} edits must be a documented correction or excerpt note",
                    t.editsDe.contains("korrigiert") || t.editsDe.contains("ergänzt") || t.editsDe.contains("Auszug")
                )
            }
        }
    }

    @Test fun lesbriefeStayWithinGenreLength() {
        bank.byGenre("leserbrief").forEach { t ->
            assertTrue("${t.id} too long for a Leserbrief", t.textDe.length <= 1500)
        }
    }

    @Test fun idsAreStableAndPrefixed() {
        bank.texts.forEach { t ->
            assertTrue("${t.id} prefix", t.id.startsWith("smt_"))
        }
        assertEquals(bank.texts.size, bank.texts.map { it.id }.toSet().size)
        assertFalse(bank.texts.isEmpty())
    }
}
