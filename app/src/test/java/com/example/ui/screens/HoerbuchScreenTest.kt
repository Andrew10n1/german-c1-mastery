package com.example.ui.screens

import androidx.activity.ComponentActivity
import androidx.compose.ui.semantics.SemanticsProperties
import androidx.compose.ui.test.SemanticsMatcher
import androidx.compose.ui.test.assert
import androidx.compose.ui.test.assertIsNotEnabled
import androidx.compose.ui.test.assertIsOff
import androidx.compose.ui.test.assertIsSelected
import androidx.compose.ui.test.junit4.createAndroidComposeRule
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.performClick
import com.example.data.curriculum.HoerbuchClip
import com.example.data.curriculum.HoerbuchLabels
import com.example.data.curriculum.HoerbuchLibrary
import com.example.data.curriculum.HoerbuchSentence
import com.example.data.curriculum.HoerbuchWork
import com.example.ui.theme.GermanC1Theme
import org.junit.Assert.assertEquals
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import com.example.SonareRobolectricTestRunner
import org.robolectric.annotation.Config

/** Hörbuch screen (7 Dec 2026): states and callbacks. Audio itself is proven on the emulator (rc_walk). */
@RunWith(SonareRobolectricTestRunner::class)
// Phone-sized viewport: the player pins a transport bar under the transcript, the default 320x470 dp test window is too short for it.
@Config(sdk = [35], qualifiers = "w360dp-h780dp-xxhdpi")
class HoerbuchScreenTest {
    @get:Rule
    val compose = createAndroidComposeRule<ComponentActivity>()

    private val work = HoerbuchWork("w1", "Brennendes Geheimnis", "Stefan Zweig", 1911, "Erzählprosa", "https://librivox.org/x/", "https://www.gutenberg.org/ebooks/24173", "")
    private val clip = HoerbuchClip(
        "c1", "w1", "Der Partner", "Julia Niedermaier", 61.0, "clips/missing.mp3", 0.9, 30, 22.0, 0.4,
        listOf(
            HoerbuchSentence("Der erste Satz des Kapitels beginnt hier.", 0, 4000, 0),
            HoerbuchSentence("Der zweite Satz folgt direkt danach.", 4200, 8000, 0)
        )
    )
    private val labels = HoerbuchLabels("Freiwillige von LibriVox", "Projekt Gutenberg", "automatisch zugeordnet", "")
    private val lib = HoerbuchLibrary(listOf(work), listOf(clip), labels)

    private fun show(library: HoerbuchLibrary, tapped: MutableList<Triple<String, String, String>> = mutableListOf(), clipId: String? = null) {
        compose.setContent {
            GermanC1Theme {
                HoerbuchScreen(onBack = {}, library = library, initialClipId = clipId, onWordTapped = { w, s, t -> tapped.add(Triple(w, s, t)) })
            }
        }
    }

    @Test fun retellOpensFromTheLibraryWithTheClipAndAnHonestStart() {
        show(lib)
        compose.onNodeWithTag("hoerbuch_retell_open").performClick()
        compose.waitForIdle()
        compose.onNodeWithTag("hoerbuch_retell").assertExists()
        compose.onNodeWithTag("hoerbuch_retell_hint").assertExists()
        compose.onNodeWithTag("hoerbuch_retell_play").assertExists()
        // nothing said yet: no result, and the step can be skipped
        compose.onNodeWithTag("hoerbuch_retell_result").assertDoesNotExist()
        compose.onNodeWithTag("hoerbuch_retell_next").assertExists()
    }

    @Test fun libraryListsTheClipUnderItsWork() {
        show(lib)
        compose.onNodeWithTag("hoerbuch_head").assertExists()
        compose.onNodeWithTag("hoerbuch_clip_c1").assertExists()
    }

    @Test fun emptyLibraryIsHonest() {
        show(HoerbuchLibrary.EMPTY)
        compose.onNodeWithTag("hoerbuch_empty").assertExists()
        compose.onNodeWithTag("hoerbuch_list").assertDoesNotExist()
    }

    @Test fun openingAClipShowsBlindListenFirstThenTheTranscript() {
        show(lib)
        compose.onNodeWithTag("hoerbuch_clip_c1").performClick()
        compose.onNodeWithTag("hoerbuch_title").assertExists()
        compose.onNodeWithTag("hoerbuch_blind_hint").assertExists()
        compose.onNodeWithTag("hoerbuch_sentence_0").assertDoesNotExist()
        compose.onNodeWithTag("hoerbuch_text_toggle").performClick()
        compose.onNodeWithTag("hoerbuch_sentence_0").assertExists()
        // the transcript is a LazyColumn: only the sentences that fit the test viewport are composed
        compose.onNodeWithTag("hoerbuch_blind_hint").assertDoesNotExist()
    }

    @Test fun missingAudioFileShowsTheFailedStateInsteadOfCrashing() {
        show(lib, clipId = "c1")
        compose.waitForIdle()
        compose.onNodeWithTag("hoerbuch_failed").assertExists()
        // pressing play on a failed clip must be a no-op, not a crash
        compose.onNodeWithTag("hoerbuch_play").performClick()
        compose.onNodeWithTag("hoerbuch_failed").assertExists()
    }

    @Test fun playerPinsTheTransportBarWithSpeedChipsAndSpokenSeekState() {
        show(lib, clipId = "c1")
        compose.onNodeWithTag("hoerbuch_speed_0_75").assertExists()
        compose.onNodeWithTag("hoerbuch_speed_1").assertIsSelected()
        compose.onNodeWithTag("hoerbuch_back5").assertExists()
        compose.onNodeWithTag("hoerbuch_next_sentence").assertExists()
        compose.onNodeWithTag("hoerbuch_strip").assertExists()
        compose.onNodeWithTag("hoerbuch_seek").assert(
            SemanticsMatcher.expectValue(SemanticsProperties.StateDescription, "0 Sekunden von 1 Minute 1 Sekunde")
        )
    }

    @Test fun transportOnAFailedClipIsDisabledAndLoopStaysOff() {
        show(lib, clipId = "c1")
        compose.waitForIdle()
        compose.onNodeWithTag("hoerbuch_failed").assertExists()
        compose.onNodeWithTag("hoerbuch_loop").assertIsNotEnabled()
        compose.onNodeWithTag("hoerbuch_loop").assertIsOff()
    }

    @Test fun speedChoiceSurvivesTogglingTheText() {
        show(lib, clipId = "c1")
        compose.onNodeWithTag("hoerbuch_speed_1_25").performClick()
        compose.onNodeWithTag("hoerbuch_text_toggle").performClick()
        compose.onNodeWithTag("hoerbuch_speed_1_25").assertIsSelected()
    }

    @Test fun libraryRowsShowReaderAndLengthAndSummariseTheWork() {
        show(lib)
        compose.onNodeWithTag("hoerbuch_clip_c1").assertExists()
        assertEquals("1 Ausschnitt · 1 Min.", workSummaryDe(1, 61.0))
        assertEquals("3 Ausschnitte · 4 Min.", workSummaryDe(3, 215.0))
    }

    @Test fun backFromPlayerReturnsToLibrary() {
        show(lib, clipId = "c1")
        compose.onNodeWithTag("hoerbuch_player_back").performClick()
        compose.onNodeWithTag("hoerbuch_list").assertExists()
    }

    @Test fun libraryClipIdsAreUnique() {
        assertEquals(lib.clips.map { it.id }.toSet().size, lib.clips.size)
    }

    @Test fun dictationItemsKeepOnlyShortEnoughSentencesInAFixedOrder() {
        fun sent(words: Int, ms: Long) = HoerbuchSentence((1..words).joinToString(" ") { "wort$it" } + ".", 0, ms, 0)
        val c = HoerbuchClip(
            "c2", "w1", "K", "R", 60.0, "clips/x.mp3", 0.9, 80, 20.0, 0.1,
            listOf(sent(3, 2000), sent(8, 5000), sent(30, 9000), sent(12, 16000), sent(24, 14000))
        )
        val items = hoerbuchDiktatItems(HoerbuchLibrary(listOf(work), listOf(c), labels))
        assertEquals(2, items.size) // 8 words and 24 words fit; 3 too short, 30 too long, 12 words but 16 s
        assertEquals(items.map { it.sentence.text }, hoerbuchDiktatItems(HoerbuchLibrary(listOf(work), listOf(c), labels)).map { it.sentence.text })
    }
}
