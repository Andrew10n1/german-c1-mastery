package com.example.ui.screens

import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import androidx.compose.ui.test.onAllNodesWithTag
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollToIndex
import com.example.data.curriculum.HoerbuchClip
import com.example.data.curriculum.HoerbuchLabels
import com.example.data.curriculum.HoerbuchLibrary
import com.example.data.curriculum.HoerbuchSentence
import com.example.data.curriculum.HoerbuchWork
import com.example.data.curriculum.LeseLabels
import com.example.data.curriculum.LeseSource
import com.example.data.curriculum.LeseText
import com.example.data.curriculum.LesetexteLibrary
import com.example.domain.engine.ShadowingCue
import com.example.domain.engine.ShadowingCueAttempt
import com.example.domain.engine.ShadowingSessionEngine
import com.example.ui.ds.HeroDecor
import com.example.ui.ds.ImmersiveBackdrop
import com.example.ui.ds.SkillAccent
import com.example.ui.theme.GermanC1Theme
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import com.example.SonareRobolectricTestRunner
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode

/**
 * Preview renders for the 7 Dec 2026 audio / shadowing / flashcards / reading pass (workflow
 * visual-preview.yml). Not a gate: it writes PNGs only, gated behind BEAT_SCREENSHOTS like the other
 * shot tests. The texts below are test fixtures that exist only to fill the layouts; they are never
 * shipped and never shown to a learner.
 */
@RunWith(SonareRobolectricTestRunner::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(sdk = [35], qualifiers = "w411dp-h891dp-xxhdpi")
class AudioReadingPreviewShotTest : BeatShotTestBase() {

    private val work = HoerbuchWork("w1", "Brennendes Geheimnis", "Stefan Zweig", 1911, "Erzählprosa", "https://librivox.org/x/", "https://www.gutenberg.org/ebooks/24173", "")
    private val clip = HoerbuchClip(
        "c1", "w1", "Der Partner", "Julia Niedermaier", 61.0, "clips/missing.mp3", 0.9, 30, 22.0, 0.4,
        listOf(
            HoerbuchSentence("Der erste Satz des Kapitels beginnt hier.", 0, 4000, 0),
            HoerbuchSentence("Der zweite Satz folgt direkt danach.", 4200, 8000, 0),
            HoerbuchSentence("Und ein dritter Satz schließt den Ausschnitt ab.", 8200, 12000, 0)
        )
    )
    private val labels = HoerbuchLabels("Freiwillige von LibriVox", "Projekt Gutenberg", "automatisch zugeordnet", "")
    private val hoerbuch = HoerbuchLibrary(listOf(work), listOf(clip), labels)

    @Test
    fun hoerbuchLibrary() {
        compose.setContent { GermanC1Theme { HoerbuchScreen(onBack = {}, library = hoerbuch) } }
        settle()
        shot("audio_reading_hoerbuch_library")
    }

    @Test
    fun hoerbuchPlayer() {
        compose.setContent { GermanC1Theme { HoerbuchScreen(onBack = {}, library = hoerbuch) } }
        settle()
        compose.onNodeWithTag("hoerbuch_clip_c1").performClick()
        settle()
        shot("audio_reading_hoerbuch_player_blind")
        compose.onNodeWithTag("hoerbuch_text_toggle").performClick()
        settle()
        shot("audio_reading_hoerbuch_player_text")
    }

    /** The transport on its own in a live-looking state (the fixture clip has no audio file). */
    @Test
    fun audioTransportPlaying() {
        compose.setContent {
            GermanC1Theme {
                ImmersiveBackdrop(SkillAccent.Hoeren, decor = HeroDecor.Dots) {
                    Column(Modifier.fillMaxWidth().padding(top = 120.dp, start = 20.dp, end = 20.dp)) {
                        AudioTransportBar(
                            playing = true, positionMs = 12_000, durationMs = 61_000, speedIndex = 1, looping = true, enabled = true,
                            onTogglePlay = {}, onSeek = {}, onSkip = {}, onPreviousSentence = {}, onNextSentence = {},
                            onToggleLoop = {}, onSpeedIndex = {}
                        )
                    }
                }
            }
        }
        settle()
        shot("audio_reading_transport_playing")
    }

    @Test
    fun nachsprechenResult() {
        val sentence = "Der Brief kam am Montag, kurz vor dem Mittag."
        val spoken = "der brief am montag kurz vor dem"
        val result = ShadowingSessionEngine.scoreCue(ShadowingCue("c", sentence, "x.mp3", "LibriVox"), ShadowingCueAttempt("c", spoken))
        val words = ShadowingResultLogic.markWords(sentence, spoken)
        compose.setContent {
            GermanC1Theme {
                ImmersiveBackdrop(SkillAccent.Hoeren, decor = HeroDecor.Dots) {
                    Column(Modifier.fillMaxWidth().padding(top = 64.dp, start = 20.dp, end = 20.dp)) {
                        MarkedSentenceText(words)
                        Spacer(Modifier.height(16.dp))
                        ShadowingResultCard(result, words)
                        Spacer(Modifier.height(16.dp))
                        MicLevelMeter(level = 0.6f, listening = true)
                    }
                }
            }
        }
        settle()
        shot("audio_reading_nachsprechen_result")
    }

    @Test
    fun nachsprechenSummary() {
        compose.setContent {
            GermanC1Theme {
                ImmersiveBackdrop(SkillAccent.Hoeren, decor = HeroDecor.Dots) {
                    Column(Modifier.fillMaxWidth().padding(top = 96.dp, start = 20.dp, end = 20.dp)) {
                        ShadowingSummaryCard(86, 4, 5, listOf("Mittag", "kurz"), "Die Bewertung ist modellgeschätzt.")
                    }
                }
            }
        }
        settle()
        shot("audio_reading_nachsprechen_summary")
    }

    @Test
    fun flashcardsFrontBackAndSummary() {
        val store = com.example.domain.vocabulary.FlashcardStore(androidx.test.core.app.ApplicationProvider.getApplicationContext())
        val today = System.currentTimeMillis() / 86_400_000L
        (1..30).forEach { store.save("voc_$it", com.example.domain.vocabulary.CardState(2, today + 3)) }
        compose.setContent { GermanC1Theme { FlashcardScreen(onBack = {}) } }
        var tries = 0
        while (compose.onAllNodesWithTag("flashcards_overview").fetchSemanticsNodes().isEmpty() && tries < 100) {
            Thread.sleep(100); settle(); tries++
        }
        assertTrue("overview loaded", compose.onAllNodesWithTag("flashcards_overview").fetchSemanticsNodes().isNotEmpty())
        shot("audio_reading_flashcards_overview")
        compose.onNodeWithTag("flashcards_start").performClick()
        settle()
        shot("audio_reading_flashcards_front")
        compose.onNodeWithTag("vocab_learn").performClick()
        settle()
        shot("audio_reading_flashcards_back")
    }

    @Test
    fun flashcardsSummary() {
        compose.setContent {
            GermanC1Theme {
                ImmersiveBackdrop(SkillAccent.Lesen, decor = HeroDecor.Dots) {
                    SessionSummary(
                        queueWasEmpty = false, newWords = 3, cards = 12, retention = 83, elapsedMs = 252_000,
                        before = "40 %", after = "43 %", onFinished = {}
                    )
                }
            }
        }
        settle()
        shot("audio_reading_flashcards_summary")
    }

    private val para = "Fixture: ein längerer Absatz, der nur dazu dient, das Layout des Lesers zu zeigen. Er läuft über mehrere Zeilen, damit Satzbild, Zeilenabstand und Spaltenbreite beurteilt werden können."

    private fun leseLibrary() = LesetexteLibrary(
        listOf(
            LeseText(
                id = "t1", title = "Fixture: Über das Lesen", author = "Fixture Autorin", year = 1911, genre = "Essay", register = "", note = "",
                source = LeseSource("Wikisource", "https://example.org/t1", "Gemeinfrei", "Fixture", "2026-12-07"),
                wordCount = 540, paragraphs = List(14) { "$para ($it)" }
            )
        ),
        LeseLabels("Fixture", "", "")
    )

    @Test
    fun lesetexteReader() {
        compose.setContent { GermanC1Theme { LesetexteScreen(onBack = {}, library = leseLibrary(), initialTextId = "t1") } }
        settle()
        shot("audio_reading_lesetexte_reader_top")
        compose.onNodeWithTag("lesetexte_reader").performScrollToIndex(7)
        settle()
        shot("audio_reading_lesetexte_reader_middle")
    }

    @Test
    fun lesetexteList() {
        compose.setContent { GermanC1Theme { LesetexteScreen(onBack = {}, library = leseLibrary()) } }
        settle()
        shot("audio_reading_lesetexte_list")
    }

    /** Editorial pass (12 Dec 2026): the reader at system font scale 1.3 (drop cap, size slider, 42 sp title). */
    @Test
    fun lesetexteReaderFontScale13() {
        compose.setContent {
            val base = androidx.compose.ui.platform.LocalDensity.current
            androidx.compose.runtime.CompositionLocalProvider(
                androidx.compose.ui.platform.LocalDensity provides androidx.compose.ui.unit.Density(base.density, 1.3f)
            ) { GermanC1Theme { LesetexteScreen(onBack = {}, library = leseLibrary(), initialTextId = "t1") } }
        }
        settle()
        shot("audio_reading_lesetexte_reader_fs13")
    }
}
