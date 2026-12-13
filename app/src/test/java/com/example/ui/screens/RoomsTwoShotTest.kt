package com.example.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.ui.Modifier
import androidx.compose.ui.test.junit4.createAndroidComposeRule
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.performClick
import com.example.SonareRobolectricTestRunner
import com.example.data.curriculum.AussprachePracticeItem
import com.example.data.curriculum.BundestagPrompt
import com.example.data.curriculum.DiktatItem
import com.example.data.curriculum.SpokenClip
import com.example.domain.engine.MySourceStore
import com.example.ui.ArenaUiState
import com.example.ui.DrillGenUiState
import com.example.ui.TutorStreamUiState
import com.example.ui.components.WordLookupUiState
import com.example.ui.theme.GermanC1Theme
import com.example.ui.theme.LocalVibePalette
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode
import java.io.File

/** Render proof for the second practice-room redesign slice (11 Dec 2026): hubs, stories, speaking and reading rooms. */
@RunWith(SonareRobolectricTestRunner::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(sdk = [35], qualifiers = "w390dp-h844dp-xxhdpi")
class RoomsTwoShotTest : BeatShotTestBase() {

    private fun show(content: @androidx.compose.runtime.Composable () -> Unit) {
        compose.setContent {
            GermanC1Theme { Box(Modifier.fillMaxSize().background(LocalVibePalette.current.canvasBg)) { content() } }
        }
        settle()
    }

    @Test fun ueben() {
        show { UebenHubScreen(onGrammar = {}, onStartDrill = {}, onBack = {}, onQuizAnswer = { _, _ -> }, onCheckpointAnswer = { _, _, _ -> }) }
        shot("r2_ueben")
    }

    @Test fun storyNarration() {
        val scenes = listOf(
            StoryScene.Narration("s1", null, listOf(
                StoryLine("Anna", "Guten Morgen, haben Sie den Bericht schon gelesen?", "anna"),
                StoryLine("Jonas", "Noch nicht ganz. Die Zahlen im dritten Kapitel überraschen mich.", "jonas"))),
            StoryScene.SpeakPrompt("s2", null, "Ich hätte gern etwas mehr Zeit für die Auswertung.", null, null)
        )
        show {
            StoryPlayerScreen(scenes, false, WordLookupUiState.Idle, onSceneActive = {}, onToggleAudio = {}, onWordTapped = { _, _ -> },
                onSaveTappedWord = {}, onDismissWordSheet = {}, onClose = {})
        }
        shot("r2_story_narration")
    }

    @Test fun aiTraining() {
        show {
            AiTrainingScreen(DrillGenUiState.Idle, TutorStreamUiState.Idle, ArenaUiState(), {}, {}, {}, {}, {}, {})
        }
        shot("r2_ai_training")
    }

    @Test fun bundestag() {
        val p = BundestagPrompt("b1", "Wir müssen die Verwaltung schneller und digitaler machen, damit Bürgerinnen und Bürger nicht monatelang auf Bescheide warten.",
            "Lies den Auszug laut und achte auf die Satzmelodie.", "Erika Muster", "Fraktion", "Plenarprotokoll 20/100", "12.5.2023", "https://www.bundestag.de", "gemeinfrei (§ 5 UrhG)", "Deutscher Bundestag, Plenarprotokoll", "Parteipolitische Rede, als echte Sprache gezeigt.")
        show { BundestagSprechenScreen(onBack = {}, prompts = listOf(p)) }
        shot("r2_bundestag")
    }

    @Test fun aussprache() {
        val items = listOf("Bücherei" to "ˌbyːçɐˈʁaɪ̯", "Streichholzschächtelchen" to "ˈʃtʁaɪ̯çhɔlt͡sˌʃɛçtl̩çən", "ichlaut" to "ˈɪçlaʊ̯t").mapIndexed { i, (w, ipa) ->
            AussprachePracticeItem("a$i", w, ipa, if (i == 2) "ch-Laut" else "Umlaute", "aussprache/mp3/x$i.mp3", 1.2f, "2026-12-01", "Autor", "CC BY-SA 4.0", "Wiktionary", "Wiktionary", false)
        }
        show { AussprachePracticeScreen(items = items, onBack = {}) }
        shot("r2_aussprache")
    }

    @Test fun diktat() {
        val d = DiktatItem("d1", "d1.mp3", 6.0, "Die Zahl der Radfahrer in den Städten nimmt seit Jahren deutlich zu.", 12, "https://example.org", "CC BY-SA", "CC BY-SA", "Autor", "Sprecherin", "Wikipedia, CC BY-SA")
        show { DiktatBankScreen(onBack = {}, items = listOf(d)) }
        shot("r2_diktat")
    }

    @Test fun satzordnung() {
        val c = SpokenClip("c1", "Radverkehr", "Die Zahl der Radfahrer in den Städten nimmt seit Jahren deutlich zu", "c1.mp3", 5.0, "https://example.org", "https://example.org", "CC BY-SA", "CC BY-SA", "geschnitten", "2026-12-01")
        show { SatzordnungScreen(onBack = {}, clips = listOf(c)) }
        shot("r2_satzordnung")
    }

    @Test fun meineQuellenEmptyAndFilled() {
        val dir = File(System.getProperty("java.io.tmpdir"), "r2_quellen_${System.nanoTime()}")
        val store = MySourceStore(File(dir, "my-sources"))
        show { MeineQuellenScreen(onBack = {}, store = store) }
        shot("r2_quellen_empty")
    }

    @Test fun conversationList() {
        show { ConversationPartnerScreen(onBack = {}, backend = { "" }, hasKey = { true }, onJournal = { _, _, _, _ -> }) }
        shot("r2_partner_list")
    }

    @Test fun conversationChat() {
        show { ConversationPartnerScreen(onBack = {}, backend = { "" }, hasKey = { false }, onJournal = { _, _, _, _ -> }) }
        compose.onNodeWithTag("kipartner_scenario_werk_pause", useUnmergedTree = true).performClick()
        settle()
        shot("r2_partner_chat")
    }
}
