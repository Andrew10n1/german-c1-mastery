package com.example.ui.screens

import androidx.activity.ComponentActivity
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.junit4.createAndroidComposeRule
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.performClick
import com.example.audio.HoerenClipExerciseMc
import com.example.audio.HoerenClipExerciseRegister
import com.example.audio.HoerenClipVocab
import com.example.audio.HoerenUmgangClip
import com.example.audio.PodcastCatalogueEntry
import com.example.audio.PodcastEpisodeItem
import com.example.audio.PodcastMediaKind
import com.example.audio.PodcastTranscriptStatus
import com.example.audio.PodcastVerification
import com.example.ui.theme.GermanC1Theme
import org.junit.Assert.assertEquals
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import com.example.SonareRobolectricTestRunner
import org.robolectric.annotation.Config

/** The curated colloquial clip section on the podcast detail (10 Dec 2026): listen-first, labels, exercise flow. */
@RunWith(SonareRobolectricTestRunner::class)
@Config(sdk = [35], qualifiers = "w411dp-h891dp-xxhdpi")
class HoerenUebungClipsSectionTest {
    @get:Rule
    val compose = createAndroidComposeRule<ComponentActivity>()

    private val entry = PodcastCatalogueEntry(
        id = "e1", showId = "s1", title = "Folge", publisher = "P", language = "de",
        durationSec = 3000, audioBytes = 30_000_000L,
        licenseName = "Alle Rechte vorbehalten", licenseUrl = null,
        attributionDe = "Folge, P. Quelle: https://example.org/folge",
        verification = PodcastVerification.RSS_STREAM,
        verificationNoteDe = "Aus dem RSS-Feed des Anbieters; nur für diese private Version freigegeben.",
        verifiedOn = null, mediaKind = PodcastMediaKind.AUDIO,
        audioUrl = "https://example.org/folge.mp3", pageUrl = "https://example.org/folge",
        publishedOn = "2026-12-01", topicDe = null,
        transcript = PodcastTranscriptStatus.ASR_POSSIBLE, transcriptUrl = null, transcriptMimeType = null,
        levelNoteDe = "C1, Einschätzung.", warningDe = null
    )
    private val episode = PodcastEpisodeItem(
        feedId = "s1", sourceName = "Show", title = "Folge", audioUrl = "https://example.org/folge.mp3",
        pubDate = "", durationLabel = "50:00", summaryDe = ""
    )
    private val clip = HoerenUmgangClip(
        id = "c1", catalogueEntryId = "e1", showId = "s1", titleDe = "Folge", publisher = "P",
        audioUrl = "https://example.org/folge.mp3", startSec = 60, durationSec = 90,
        licenseName = "Alle Rechte vorbehalten", attributionDe = "Quelle: P.", levelDe = "C1",
        transcriptDe = "das ist das maschinelle transkript des ausschnitts",
        transcriptStatusDe = "KI-Transkript per Spracherkennung, kann Fehler enthalten",
        exerciseLabelDe = "Übungen von Instinct aus dem KI-Transkript erzeugt, nicht von Menschen geprüft",
        mc = listOf(
            HoerenClipExerciseMc("m1", "Worum geht es?", listOf("Um A", "Um B", "Um C", "Um D"), 1, "Er sagt B.")
        ),
        register = listOf(
            HoerenClipExerciseRegister("r1", "Was heißt „nee“?", "Gesprochenes „nein“.", "Nur umgangssprachlich.")
        ),
        vocab = listOf(
            HoerenClipVocab("v1", "nee", "nee also findet man mich", "Gesprochenes nein.", "nein", "Nee, heute nicht.")
        )
    )

    private fun show(clips: List<HoerenUmgangClip>, played: MutableList<HoerenUmgangClip> = mutableListOf()) {
        compose.setContent {
            GermanC1Theme { HoerenUebungClipsSection(entry, episode, clips = clips, onPlay = { played += it }) }
        }
        compose.waitForIdle()
    }

    @Test fun anEpisodeWithoutCuratedClipsRendersNoSection() {
        show(emptyList())
        compose.onNodeWithTag("hoeren_umgang_clips").assertDoesNotExist()
    }

    @Test fun clipsForOtherEpisodesAreFilteredOut() {
        show(listOf(clip.copy(id = "cX", catalogueEntryId = "andere")))
        compose.onNodeWithTag("hoeren_umgang_clips").assertDoesNotExist()
    }

    @Test fun listenFirstThenTranscriptAndExercisesUnlockWithLabels() {
        val played = mutableListOf<HoerenUmgangClip>()
        show(listOf(clip), played)
        compose.onNodeWithTag("huc_title").assertIsDisplayed()
        // Before listening: neither transcript nor exercises.
        compose.onNodeWithTag("huc_clip_c1_text").assertDoesNotExist()
        compose.onNodeWithTag("huc_q_m1_q").assertDoesNotExist()
        compose.onNodeWithTag("huc_clip_c1_play").performClick()
        assertEquals(1, played.size)
        assertEquals("c1", played[0].id)
        compose.onNodeWithTag("huc_clip_c1_reveal").performClick()
        compose.onNodeWithTag("huc_clip_c1_text").assertIsDisplayed()
        compose.onNodeWithTag("huc_clip_c1_tstatus").assertIsDisplayed()
        // Exercises: MC answer flow with feedback.
        compose.onNodeWithTag("huc_q_m1_opt_0").performClick()
        compose.onNodeWithTag("huc_q_m1_feedback").assertIsDisplayed()
        // Register reveal.
        compose.onNodeWithTag("huc_r_r1_show").performClick()
        compose.onNodeWithTag("huc_r_r1_a").assertIsDisplayed()
        // Vocab with its ASR quote and the machine label.
        compose.onNodeWithTag("huc_v_v1_quote").assertIsDisplayed()
        compose.onNodeWithTag("huc_clip_c1_elabel").assertIsDisplayed()
    }
}
