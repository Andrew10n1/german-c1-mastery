package com.example.ui.screens

import androidx.activity.ComponentActivity
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.assertTextContains
import androidx.compose.ui.test.junit4.createAndroidComposeRule
import androidx.compose.ui.test.onAllNodesWithTag
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollTo
import androidx.compose.ui.test.performTextInput
import com.example.PartnerBackend
import com.example.SonareRobolectricTestRunner
import com.example.domain.alltag.AlltagExample
import com.example.domain.alltag.AlltagExpression
import com.example.domain.alltag.AlltagFunction
import com.example.domain.alltag.AlltagLibrary
import com.example.domain.alltag.AlltagPack
import com.example.domain.alltag.AlltagSense
import com.example.domain.alltag.AlltagSituation
import com.example.domain.lebenstag.GistCheck
import com.example.domain.lebenstag.LifeDay
import com.example.domain.lebenstag.LifeDayBook
import com.example.domain.lebenstag.LifeScene
import com.example.domain.lebenstag.SceneLine
import com.example.ui.theme.GermanC1Theme
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.annotation.Config

/** Lebenstage (13 Dec 2026): pick a day, listen, check the gist, answer, use the phrase, talk on with the KI, next scene. */
@RunWith(SonareRobolectricTestRunner::class)
@Config(sdk = [35], qualifiers = "w390dp-h2400dp-normal-notlong-notround-420dpi")
class LebenstageScreenTest {
    @get:Rule val compose = createAndroidComposeRule<ComponentActivity>()

    @Before fun clearProgress() {
        java.io.File(compose.activity.filesDir, LifeDayProgressStorage.DIR).deleteRecursively()
        listOf(LifeDayProgressStorage.LEGACY_PREFS, "alltag_progress").forEach {
            compose.activity.getSharedPreferences(it, android.content.Context.MODE_PRIVATE).edit().clear().commit()
        }
    }

    private val lib = AlltagLibrary(
        packs = listOf(AlltagPack("arbeit", "Arbeit", listOf(AlltagSituation("arbeit_chef", "Chef")))),
        functions = listOf(AlltagFunction("ablehnen", "Ablehnen")),
        expressions = listOf(
            AlltagExpression(
                "ad-reden", "mit sich reden lassen", "redewendung", "Redewendung", "ugs.", listOf("arbeit"),
                listOf("arbeit_chef"), listOf("ablehnen"), "https://de.wiktionary.org/wiki/mit_sich_reden_lassen",
                listOf(AlltagSense("zu Kompromissen bereit sein", listOf("nachgeben"), listOf(AlltagExample("Über den Preis lässt er mit sich reden."))))
            )
        )
    )

    private fun scene(id: String, time: String) = LifeScene(
        id = id, kind = "szene", time = time, place = "Halle 4", pack = "arbeit", situation = "arbeit_chef",
        functions = listOf("ablehnen"), setup = "Der Meister hält dich auf.",
        lines = listOf(SceneLine("Meister Kraus", "Kannst du morgen 'ne Stunde dranhängen?"), SceneLine("Ralf", "Des wär klasse, gell?", "Das wäre klasse, oder?")),
        gist = GistCheck("Was will er?", listOf("Dass du länger bleibst.", "Dass du gehst."), 0),
        task = "Lehn freundlich ab.", partnerRole = "Meister Kraus", phrases = listOf("mit sich reden lassen")
    )

    private val book = LifeDayBook(
        "ki", "Szenen KI-geschrieben (modellgeschätzt).",
        listOf(
            LifeDay("schicht", "Schichttag", "Werk", listOf(1, 3, 5), "Frühschicht.", listOf(scene("s1", "14:10"), scene("s2", "15:00"))),
            LifeDay("stuttgart", "Stuttgart", "Kessel", listOf(7), "Frei.", listOf(scene("s3", "08:30")))
        )
    )

    @Test fun pickerMarksTodaysDayAndSaysTheScenesAreKiWritten() {
        compose.setContent { GermanC1Theme { LebenstageScreen(onBack = {}, isoWeekday = 7, backend = null, loadBook = { book }, loadLibrary = { lib }) } }
        compose.waitForIdle()
        compose.onNodeWithTag("lebenstag_day_schicht").assertIsDisplayed()
        compose.onNodeWithText("HEUTE · KESSEL", useUnmergedTree = true).assertExists()
        compose.onNodeWithTag("lebenstag_provenance").performScrollTo().assertTextContains("KI-geschrieben", substring = true)
    }

    @Test fun sceneRunsFromListeningToReplyPhraseKiTurnAndNextScene() {
        val used = mutableListOf<String>()
        val prompts = mutableListOf<String>()
        val backend = PartnerBackend { p -> prompts += p; """{"reply":"Schade, aber passt. Dann frag ich halt den Dennis.","correction":null}""" }
        compose.setContent {
            GermanC1Theme {
                LebenstageScreen(
                    onBack = {}, isoWeekday = 1, onUsedPhrase = { used += it }, backend = backend, hasKey = { true },
                    loadBook = { book }, loadLibrary = { lib }
                )
            }
        }
        compose.waitForIdle()
        compose.onNodeWithTag("lebenstag_day_schicht").performClick()
        compose.waitForIdle()
        compose.onNodeWithTag("lebenstag_scene_time").assertTextContains("14:10")
        compose.onNodeWithTag("lebenstag_ki_tag").assertExists()
        // Without a voice the lines are shown at once; the Swabian line has its Hochdeutsch on demand.
        compose.onNodeWithText("Kannst du morgen 'ne Stunde dranhängen?", useUnmergedTree = true).assertExists()
        compose.onNodeWithTag("lebenstag_standard_toggle").performScrollTo().performClick()
        compose.onNodeWithTag("lebenstag_line_std_1").assertTextContains("Das wäre klasse", substring = true)
        // Gist check.
        compose.onNodeWithTag("lebenstag_gist_0").performScrollTo().performClick()
        compose.onNodeWithTag("lebenstag_gist_result").assertTextContains("Genau.")
        // Reply, rule-based check, the phrase card.
        compose.onNodeWithTag("lebenstag_reply").performScrollTo().performTextInput("Ich kann jedoch morgen nicht, ich habe Training.")
        compose.onNodeWithTag("lebenstag_answer").performScrollTo().performClick()
        compose.waitForIdle()
        compose.onNodeWithText("Klingt geschrieben: jedoch", substring = true).assertExists()
        compose.onNodeWithTag("lebenstag_phrase_expr_0").performScrollTo().assertTextContains("mit sich reden lassen")
        compose.onNodeWithTag("lebenstag_again_0").performScrollTo().performTextInput("Morgen echt nicht, aber übermorgen lass ich mit mir reden.")
        compose.onNodeWithTag("lebenstag_again_check_0").performScrollTo().performClick()
        compose.waitForIdle()
        compose.onNodeWithTag("lebenstag_again_result_0").performScrollTo().assertTextContains("Sitzt drin", substring = true)
        assertEquals(listOf("mit sich reden lassen"), used)
        // KI continuation: the character answers, labelled KI; the scene lines went in as the conversation so far.
        compose.onNodeWithTag("lebenstag_ki_start").performScrollTo().performClick()
        compose.onNodeWithTag("lebenstag_ki_preview").performScrollTo().assertTextContains("Ich kann jedoch morgen nicht", substring = true)
        assertTrue(prompts.isEmpty())
        compose.onNodeWithTag("lebenstag_ki_keep_private").performScrollTo().performClick()
        assertTrue(prompts.isEmpty())
        compose.onNodeWithTag("lebenstag_ki_start").performScrollTo().performClick()
        compose.onNodeWithTag("lebenstag_ki_confirm").performScrollTo().performClick()
        // The key check runs on Dispatchers.IO, outside the Compose idle clock.
        compose.waitUntil(10_000) { compose.onAllNodesWithTag("lebenstag_ki_turn_1").fetchSemanticsNodes().isNotEmpty() }
        compose.onNodeWithTag("lebenstag_ki_turn_1").performScrollTo().assertIsDisplayed()
        compose.onNodeWithText("KI · Meister Kraus", useUnmergedTree = true).assertExists()
        assertTrue(prompts.single().contains("dranhängen"))
        // Next scene.
        compose.onNodeWithTag("lebenstag_next").performClick()
        compose.waitUntil(10_000) { compose.onAllNodes(androidx.compose.ui.test.hasText("15:00")).fetchSemanticsNodes().isNotEmpty() }
        compose.onNodeWithTag("lebenstag_scene_time").assertTextContains("15:00")
    }

    @Test fun lastSceneEndsInARecapWithRealCounts() {
        compose.setContent { GermanC1Theme { LebenstageScreen(onBack = {}, isoWeekday = 7, backend = null, loadBook = { book }, loadLibrary = { lib }) } }
        compose.waitForIdle()
        compose.onNodeWithTag("lebenstag_day_stuttgart").performClick()
        compose.waitForIdle()
        compose.onNodeWithTag("lebenstag_reply").performScrollTo().performTextInput("Sorry, ich hab's halt total verpennt.")
        compose.onNodeWithTag("lebenstag_answer").performScrollTo().performClick()
        compose.onNodeWithTag("lebenstag_next").performClick()
        compose.waitUntil(10_000) { compose.onAllNodesWithTag("lebenstag_recap").fetchSemanticsNodes().isNotEmpty() }
        compose.onNodeWithTag("lebenstag_recap").assertExists()
        compose.onNodeWithText("1 von 1 Szenen geübt").assertExists()
        compose.onNodeWithText("1 Antwort in diesem Besuch").assertExists()
    }

    @Test fun aSkippedSceneIsOnlyNavigationAndRestartClearsTheCurrentRun() {
        compose.setContent {
            GermanC1Theme { LebenstageScreen(onBack = {}, backend = null, loadBook = { book }, loadLibrary = { lib }) }
        }
        compose.onNodeWithTag("lebenstag_day_stuttgart").performClick()
        compose.onNodeWithTag("lebenstag_skip").performClick()
        compose.waitUntil(10_000) { compose.onAllNodesWithTag("lebenstag_recap").fetchSemanticsNodes().isNotEmpty() }
        compose.onNodeWithText("0 von 1 Szenen geübt").assertExists()
        compose.onNodeWithText("1 ohne gewertete Übung").assertExists()
        val previous = readLifeDayProgress(compose.activity, "stuttgart")
        assertEquals(setOf("s3"), previous.skipped)
        assertTrue(previous.practiced.isEmpty())
        compose.onNodeWithTag("lebenstag_again").performClick()
        compose.waitUntil(10_000) { compose.onAllNodesWithTag("lebenstag_scene_time").fetchSemanticsNodes().isNotEmpty() }
        val reopened = readLifeDayProgress(compose.activity, "stuttgart")
        assertTrue(reopened.doneScenes.isEmpty())
        assertEquals(previous.finishedRuns, reopened.finishedRuns)
    }

}
