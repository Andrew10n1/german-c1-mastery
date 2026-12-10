package com.example.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.ui.Modifier
import androidx.compose.ui.test.onNodeWithTag
import com.example.data.curriculum.GoetheMock
import com.example.data.curriculum.GoetheMockLoader
import com.example.data.curriculum.HoerenPassageLoader
import com.example.data.curriculum.HoerenPracticeLoader
import com.example.data.curriculum.SchreibenTaskLoader
import org.json.JSONArray
import org.json.JSONObject
import com.example.ui.theme.GermanC1Theme
import com.example.ui.theme.LocalVibePalette
import org.junit.Test
import org.junit.runner.RunWith
import com.example.SonareRobolectricTestRunner
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode
import java.io.File

/**
 * Render proof for the Goethe-Struktur Modelltest (4 Dec 2026, Instinct). Uses the real asset files
 * (Wikipedia texts, Instinct-written questions, labelled). Gated behind BEAT_SCREENSHOTS like the
 * other shot suites; PNGs land in app/build/screenshots/.
 */
@RunWith(SonareRobolectricTestRunner::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(sdk = [35], qualifiers = "w411dp-h891dp-xxhdpi")
class GoetheMockShotTest : BeatShotTestBase() {
    private fun mock(): GoetheMock {
        val dir = listOf("src/main/assets", "app/src/main/assets").map { File(it) }.first { it.isDirectory }
        return GoetheMockLoader.parse(
            File(dir, GoetheMockLoader.LESEN_FILE).readText(),
            File(dir, GoetheMockLoader.SCHREIBEN_SPRECHEN_FILE).readText()
        )!!
    }

    private fun assets() = listOf("src/main/assets", "app/src/main/assets").map { File(it) }.first { it.isDirectory }

    @Test fun goetheHoerenMockPhone() {
        val m = GoetheMockLoader.parse(null, null, File(assets(), GoetheMockLoader.HOEREN_FILES[0]).readText())!!
        compose.setContent {
            GermanC1Theme {
                Box(Modifier.fillMaxSize().background(LocalVibePalette.current.canvasBg)) {
                    GoetheModelltestScreen(onBack = {}, mocks = listOf(m), passages = emptyList(), initialMockId = m.id, initialSection = "hoeren")
                }
            }
        }
        compose.waitForIdle()
        compose.onNodeWithTag("goethe_h1_play").assertExists()
        shot("goethe_modelltest_hoeren_mock_phone")
    }

    @Test fun goetheHoerenPhone() {
        val m = mock()
        val p = HoerenPassageLoader.parse(JSONArray(File(assets(), HoerenPassageLoader.FILE).readText()))
        compose.setContent {
            GermanC1Theme {
                Box(Modifier.fillMaxSize().background(LocalVibePalette.current.canvasBg)) {
                    GoetheModelltestScreen(onBack = {}, mocks = listOf(m), passages = p, initialMockId = m.id, initialSection = "hoeren")
                }
            }
        }
        compose.waitForIdle()
        compose.onNodeWithTag("goethe_h_play").assertExists()
        shot("goethe_modelltest_hoeren_phone")
    }

    private fun hoerenState(name: String, step: Int, picks: Map<Int, String>, info: Boolean, tag: String) {
        val sets = HoerenPracticeLoader.parse(JSONObject(File(assets(), HoerenPracticeLoader.FILE).readText()))
        val p = HoerenPassageLoader.parse(JSONArray(File(assets(), HoerenPassageLoader.FILE).readText()))
        compose.setContent {
            GermanC1Theme {
                Box(Modifier.fillMaxSize().background(LocalVibePalette.current.canvasBg)) {
                    HoerenUebungScreen(onBack = {}, sets = sets, passages = p, initialStep = step, previewPicks = picks, infoOpen = info)
                }
            }
        }
        compose.waitForIdle()
        compose.onNodeWithTag(tag).assertExists()
        shot(name)
    }

    @Test fun hoerenUebungListen() = hoerenState("hoeren_uebung_1_listen", 0, emptyMap(), false, "hoeren_uebung_play")
    @Test fun hoerenUebungFrage() = hoerenState("hoeren_uebung_2_frage", 1, mapOf(1 to "a"), false, "hoeren_uebung_question")
    @Test fun hoerenUebungErgebnisInfo() = hoerenState("hoeren_uebung_3_ergebnis_info", 99, emptyMap(), true, "hoeren_uebung_info")

    private fun schreibenState(name: String, step: Int, text: String, info: Boolean, tag: String) {
        val t = SchreibenTaskLoader.parse(JSONArray(File(assets(), SchreibenTaskLoader.FILE).readText()))
        compose.setContent {
            GermanC1Theme {
                Box(Modifier.fillMaxSize().background(LocalVibePalette.current.canvasBg)) {
                    SchreibenAufgabenScreen(onBack = {}, tasks = t, initialStep = step, initialText = text, infoOpen = info)
                }
            }
        }
        compose.waitForIdle()
        compose.onNodeWithTag(tag).assertExists()
        shot(name)
    }

    @Test fun schreibenWahl() = schreibenState("schreiben_1_wahl", 0, "", false, "schreiben_title")
    @Test fun schreibenAufgabe() = schreibenState("schreiben_2_aufgabe", 1, "", false, "schreiben_situation")
    @Test fun schreibenSchreiben() = schreibenState("schreiben_3_schreiben", 2, "Sehr geehrte Damen und Herren, die Vier-Tage-Woche hat viele Vorteile für Beschäftigte, weil sie mehr Zeit für Familie und Erholung bietet. " .repeat(6), true, "schreiben_ring")

    private fun render(section: String?, tag: String, name: String, sub: String? = null) {
        val m = mock()
        compose.setContent {
            GermanC1Theme {
                Box(Modifier.fillMaxSize().background(LocalVibePalette.current.canvasBg)) {
                    GoetheModelltestScreen(onBack = {}, mocks = listOf(m), initialMockId = if (section == null && tag == "goethe_tile_${m.id}") null else m.id, initialSection = section, initialSub = sub)
                }
            }
        }
        compose.waitForIdle()
        compose.onNodeWithTag(tag).assertExists()
        shot(name)
    }

    @Test fun goetheListPhone() = render(null, "goethe_tile_c1_lesen_mock_01", "goethe_modelltest_list_phone")
    @Test fun goetheHubPhone() = render(null, "goethe_skill_lesen", "goethe_modelltest_hub_phone")
    @Test fun goetheLesenPhone() = render("lesen", "goethe_l1_text", "goethe_modelltest_lesen_phone")
    @Test fun goetheSchreibenPhone() = render("schreiben", "goethe_s1_card", "goethe_modelltest_schreiben_phone")
    @Test fun goetheSchreibenBrief() = render("schreiben", "goethe_s1_context", "goethe_modelltest_schreiben_2_brief_phone", "t1_brief")
    @Test fun goetheSchreibenWrite() = render("schreiben", "goethe_s1_ring", "goethe_modelltest_schreiben_3_write_phone", "t1_write")
    @Test fun goetheSprechenPhone() = render("sprechen", "goethe_sp1_stimulus", "goethe_modelltest_sprechen_phone")
}
