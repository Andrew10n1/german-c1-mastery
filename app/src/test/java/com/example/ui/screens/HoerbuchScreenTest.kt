package com.example.ui.screens

import androidx.activity.ComponentActivity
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
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

/** Hörbuch screen (7 Dec 2026): states and callbacks. Audio itself is proven on the emulator (rc_walk). */
@RunWith(RobolectricTestRunner::class)
@Config(sdk = [35])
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
        compose.onNodeWithTag("hoerbuch_sentence_1").assertExists()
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

    @Test fun backFromPlayerReturnsToLibrary() {
        show(lib, clipId = "c1")
        compose.onNodeWithTag("hoerbuch_player_back").performClick()
        compose.onNodeWithTag("hoerbuch_list").assertExists()
    }

    @Test fun libraryClipIdsAreUnique() {
        assertEquals(lib.clips.map { it.id }.toSet().size, lib.clips.size)
    }
}
