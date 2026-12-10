package com.example.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.ui.Modifier
import androidx.compose.ui.test.onNodeWithTag
import com.example.data.curriculum.HoerenPassageLoader
import com.example.data.curriculum.HoerenPracticeLoader
import com.example.data.curriculum.HoerenPracticeSet
import com.example.ui.theme.GermanC1Theme
import com.example.ui.theme.LocalVibePalette
import org.json.JSONArray
import org.json.JSONObject
import org.junit.Test
import org.junit.runner.RunWith
import com.example.SonareRobolectricTestRunner
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode
import java.io.File

/**
 * Preview renders of the revised Hören-üben screen (7 Dec 2026): the "modellgeschätzt" chip, the question
 * type chip, the evidence line and "Frage melden". Not a gate; PNGs only, gated behind BEAT_SCREENSHOTS
 * like the other shot suites. Uses the real asset (a Haltung question and a Ja/Nein/nicht-im-Text question).
 */
@RunWith(SonareRobolectricTestRunner::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(sdk = [35], qualifiers = "w411dp-h891dp-xxhdpi")
class HoerenUebungPreviewShotTest : BeatShotTestBase() {
    private val dir = listOf("src/main/assets", "app/src/main/assets").map { File(it) }.first { it.isDirectory }

    private fun sets(): List<HoerenPracticeSet> = HoerenPracticeLoader.parse(JSONObject(File(dir, HoerenPracticeLoader.FILE).readText()))

    /** The first passage that has a question of [type]; the screen starts there and [step] is that question's 1-based position. */
    private fun passageWith(type: String): Pair<List<HoerenPracticeSet>, Int> {
        val all = sets()
        val set = all.first { s -> s.items.any { it.type == type } }
        val step = set.items.indexOfFirst { it.type == type } + 1
        return listOf(set) to step
    }

    private fun state(name: String, type: String?, pickRight: Boolean?, info: Boolean = false, tag: String) {
        val (list, step) = if (type == null) sets().take(1) to 0 else passageWith(type)
        val item = list[0].items.getOrNull(step - 1)
        val picks = when {
            item == null || pickRight == null -> emptyMap()
            pickRight -> mapOf(item.n to item.answer)
            else -> mapOf(item.n to item.options.keys.first { it != item.answer })
        }
        val passages = HoerenPassageLoader.parse(JSONArray(File(dir, HoerenPassageLoader.FILE).readText()))
        compose.setContent {
            GermanC1Theme {
                Box(Modifier.fillMaxSize().background(LocalVibePalette.current.canvasBg)) {
                    HoerenUebungScreen(onBack = {}, sets = list, passages = passages, initialStep = step, previewPicks = picks, infoOpen = info)
                }
            }
        }
        compose.waitForIdle()
        compose.onNodeWithTag(tag).assertExists()
        shot(name)
    }

    @Test fun listen() = state("hoeren_uebung_preview_1_listen", null, null, tag = "hoeren_uebung_play")

    @Test fun haltungQuestionOpen() = state("hoeren_uebung_preview_2_haltung", "haltung", null, tag = "hoeren_uebung_question")

    @Test fun haltungQuestionAnsweredWrongShowsEvidence() = state("hoeren_uebung_preview_3_haltung_beleg", "haltung", false, tag = "hoeren_uebung_evidence")

    @Test fun jaNeinNichtImTextAnsweredRight() = state("hoeren_uebung_preview_4_jnn", "jnn", true, tag = "hoeren_uebung_evidence")

    @Test fun info() = state("hoeren_uebung_preview_5_info", null, null, info = true, tag = "hoeren_uebung_info")
}
