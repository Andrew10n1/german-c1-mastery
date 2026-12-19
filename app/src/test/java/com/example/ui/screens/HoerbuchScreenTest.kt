package com.example.ui.screens

import androidx.activity.ComponentActivity
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.unit.Density
import androidx.compose.ui.unit.dp
import androidx.compose.ui.test.junit4.createAndroidComposeRule
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollToNode
import androidx.compose.ui.test.hasTestTag
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.assertIsSelected
import androidx.compose.ui.test.performScrollTo
import androidx.compose.ui.test.assertTextContains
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

    private fun show(library: HoerbuchLibrary, clipId: String? = null, fontScale: Float = 1f) {
        compose.setContent {
            val density = LocalDensity.current
            CompositionLocalProvider(LocalDensity provides Density(density.density, fontScale)) {
                GermanC1Theme { HoerbuchScreen(onBack = {}, library = library, initialClipId = clipId) }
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

    @Test fun openingAClipKeepsTheTextHiddenUntilRequested() {
        show(lib)
        compose.onNodeWithTag("hoerbuch_clip_c1").performClick()
        compose.onNodeWithTag("hoerbuch_title").assertExists()
        compose.onNodeWithTag("hoerbuch_text_toggle").assertExists()
        compose.onNodeWithTag("hoerbuch_sentence_0").assertDoesNotExist()
        compose.onNodeWithTag("hoerbuch_text_toggle").performClick()
        compose.onNodeWithTag("hoerbuch_sentence_0").assertExists()
        // the transcript is a LazyColumn: only the sentences that fit the test viewport are composed
        compose.onNodeWithTag("hoerbuch_blind_hint").assertDoesNotExist()
    }

    @Test fun retryOnMissingAudioDoesNotStartPlaybackOrHideTranscript() {
        show(lib, clipId = "c1")
        compose.onNodeWithTag("hoerbuch_failed").assertExists()
        compose.onNodeWithTag("hoerbuch_play").assertDoesNotExist()
        compose.onNodeWithTag("hoerbuch_text_toggle").performClick()
        compose.onNodeWithTag("hoerbuch_retry").performClick()
        compose.onNodeWithTag("hoerbuch_failed").assertExists()
        compose.onNodeWithTag("hoerbuch_seek").assertDoesNotExist()
        compose.onNodeWithTag("hoerbuch_sentence_0").assertExists()
    }

    @Test fun sourceSheetKeepsReaderTextAndAlignmentCredits() {
        show(lib, clipId = "c1")
        compose.onNodeWithTag("hoerbuch_info_btn").performClick()
        compose.onNodeWithTag("hoerbuch_info_line_0").assertTextContains("LibriVox", substring = true)
        compose.onNodeWithTag("hoerbuch_info_line_1").assertTextContains("Projekt Gutenberg", substring = true)
        compose.onNodeWithTag("hoerbuch_info_line_2").assertTextContains("automatisch zugeordnet", substring = true)
        compose.onNodeWithTag("hoerbuch_info_line_4").assertExists()
    }

    @Test
    @Config(qualifiers = "w320dp-h620dp-xxhdpi")
    fun compactAt200PercentKeepsFailureTextAndReturnReachable() {
        show(lib, clipId = "c1", fontScale = 2f)
        val chapter = compose.onNodeWithTag("hoerbuch_compact_player")
        chapter.performScrollToNode(hasTestTag("hoerbuch_retry"))
        compose.onNodeWithTag("hoerbuch_retry").assertIsDisplayed()
        chapter.performScrollToNode(hasTestTag("hoerbuch_text_toggle"))
        compose.onNodeWithTag("hoerbuch_text_toggle").performClick()
        chapter.performScrollToNode(hasTestTag("hoerbuch_sentence_0"))
        compose.onNodeWithTag("hoerbuch_sentence_0").assertIsDisplayed()
        compose.onNodeWithTag("hoerbuch_player_back").performClick()
        compose.onNodeWithTag("hoerbuch_list").assertExists()
    }

    @Test
    @Config(qualifiers = "w320dp-h620dp-xxhdpi")
    fun compactTransportWrapsChoicesAndKeepsPlayAndSkipUsableAt200Percent() {
        var plays = 0
        var skip = 0L
        val speed = mutableIntStateOf(AudioTransportLogic.DEFAULT_SPEED_INDEX)
        compose.setContent {
            val density = LocalDensity.current
            CompositionLocalProvider(LocalDensity provides Density(density.density, 2f)) {
                GermanC1Theme {
                    Box(Modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(horizontal = 18.dp)) {
                        CompactChapterTransport(false, 7_000L, 61_000L, speed.intValue, false, true, true, 0, 0,
                            onPlay = { plays++ }, onSeek = {}, onSkip = { skip = it }, onPrevious = {}, onNext = {},
                            onLoop = {}, onSpeed = { speed.intValue = it }, onRepeats = {})
                    }
                }
            }
        }
        compose.onNodeWithTag("hoerbuch_play").performClick()
        compose.onNodeWithTag("hoerbuch_back5").performScrollTo().performClick()
        compose.onNodeWithTag("hoerbuch_speed_1_25").performScrollTo().performClick().assertIsSelected()
        assertEquals(1, plays)
        assertEquals(-AudioTransportLogic.SKIP_MS, skip)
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
