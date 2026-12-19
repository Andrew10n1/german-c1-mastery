package com.example.ui.screens

import androidx.activity.ComponentActivity
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalUriHandler
import androidx.compose.ui.platform.UriHandler
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.click
import androidx.compose.ui.test.junit4.createAndroidComposeRule
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollTo
import androidx.compose.ui.test.performTouchInput
import com.example.data.curriculum.SchreibenModelltext
import com.example.data.curriculum.SchreibenModelltexteReal
import com.example.ui.theme.GermanC1Theme
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import com.example.SonareRobolectricTestRunner
import org.robolectric.annotation.Config

/** Real model texts in the Schreiben UI (10 Dec 2026, item 7b): collapsed by default, full text and
 * attribution behind the fold, honest genre mapping (no misleading match). */
@RunWith(SonareRobolectricTestRunner::class)
@Config(sdk = [35], qualifiers = "w411dp-h891dp-xxhdpi")
class SchreibenModelltexteSectionTest {
    @get:Rule
    val compose = createAndroidComposeRule<ComponentActivity>()

    private fun text(id: String, genre: String) = SchreibenModelltext(
        id = id, genre = genre, titleDe = "Modell $id", topicDe = "Thema",
        textDe = "Das ist der vollständige Modelltext von $id. " + "Er hat mehrere Sätze. ".repeat(20),
        authorDe = "A. Autorin, Ort", sourceDe = "Quelle", sourceUrl = "https://example.org/$id",
        publishedOn = "2026-01-01", retrievedOn = "2026-12-10",
        licenseName = "Alle Rechte vorbehalten",
        licenseNoteDe = "Private Version; vor einer öffentlichen Version klären oder ersetzen.",
        attributionDe = "A. Autorin, Ort, in: Quelle, 2026.", editsDe = "", examFitDe = "Klare These."
    )

    private val bank = SchreibenModelltexteReal(
        noticeDe = "Echte Texte mit Quellenangabe.", reviewStatus = "übernommen",
        texts = listOf(text("smt_a", "leserbrief"), text("smt_b", "eroerterung")), skipped = emptyList()
    )

    @Test fun formatMappingIsHonest() {
        assertEquals("leserbrief", schreibenGenreForFormat("LESERBRIEF"))
        assertEquals("eroerterung", schreibenGenreForFormat("FORUMSBEITRAG"))
        assertNull(schreibenGenreForFormat("UEBUNG_BRIEF_FREI"))
        assertNull(schreibenGenreForFormat(null))
    }

    @Test fun listShowsTextAndAttributionBehindTheFold() {
        compose.setContent { GermanC1Theme { SchreibenModelltexteList(bank.byGenre("leserbrief")) } }
        compose.onNodeWithTag("schreiben_modelltext_smt_a").assertIsDisplayed()
        compose.onNodeWithTag("schreiben_modelltext_text_smt_a").assertDoesNotExist()
        // The fold tag is on the wrapper; the clickable row is inside it, so tap with a real touch.
        compose.onNodeWithTag("schreiben_modelltext_smt_a").performTouchInput { click(center) }
        compose.onNodeWithTag("schreiben_modelltext_text_smt_a").assertIsDisplayed()
        compose.onNodeWithTag("schreiben_modelltext_quelle_smt_a").assertIsDisplayed()
    }

    @Test fun alleGroupsByGenreAndShowsTheNotice() {
        compose.setContent { GermanC1Theme { SchreibenModelltexteAlle(bank) } }
        compose.onNodeWithTag("schreiben_modelltexte_notice").assertIsDisplayed()
        compose.onNodeWithTag("schreiben_modelltexte_genre_leserbrief").assertIsDisplayed()
        compose.onNodeWithTag("schreiben_modelltexte_genre_eroerterung").assertIsDisplayed()
        compose.onNodeWithTag("schreiben_modelltext_smt_a").assertIsDisplayed()
        compose.onNodeWithTag("schreiben_modelltext_smt_b").assertIsDisplayed()
    }

    @Test fun aSourceOpenFailureKeepsTheTextAndAllowsAnotherTry() {
        val uriHandler = object : UriHandler {
            override fun openUri(uri: String) { error("No handler for this test link") }
        }
        compose.setContent {
            GermanC1Theme {
                CompositionLocalProvider(LocalUriHandler provides uriHandler) {
                    Column(Modifier.verticalScroll(rememberScrollState())) {
                        SchreibenModelltexteList(bank.byGenre("leserbrief"))
                    }
                }
            }
        }
        compose.onNodeWithTag("schreiben_modelltext_smt_a").performTouchInput { click(center) }
        val link = compose.onNodeWithTag("schreiben_modelltext_link_smt_a")
        link.performScrollTo().performClick()
        compose.onNodeWithTag("schreiben_modelltext_link_error_smt_a").performScrollTo().assertIsDisplayed()
        compose.onNodeWithTag("schreiben_modelltext_text_smt_a").assertExists()
        link.assertExists()
    }

}
