package com.example.ui.screens

import androidx.activity.ComponentActivity
import androidx.compose.runtime.mutableStateOf
import androidx.compose.foundation.verticalScroll
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.performScrollTo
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

/** The curated colloquial clip section on the podcast detail (10 Dec 2026): listen-first, exact source, exercise flow. */
@RunWith(SonareRobolectricTestRunner::class)
@Config(sdk = [35], application = android.app.Application::class, qualifiers = "w411dp-h891dp-xxhdpi")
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
        focusDe = "Eine Antwort im Gespräch einordnen",
        exerciseLabelDe = "Übungen von Instinct aus dem KI-Transkript erzeugt, nicht von Menschen geprüft",
        mc = listOf(
            HoerenClipExerciseMc("m1", "Worum geht es?", listOf("Um A", "Um B", "Um C", "Um D"), 1, "Er sagt B.")
        ),
        register = listOf(
            HoerenClipExerciseRegister("r1", "Was heißt „nee“?", "Gesprochenes „nein“.", "Nur umgangssprachlich.")
        ),
        vocab = listOf(
            HoerenClipVocab("v1", "nee", "Die Sprecherin korrigiert eine Vermutung.", "Gesprochenes nein.", "nein", "Nee, heute nicht.")
        )
    )

    private val sample = mutableStateOf(ClipPlaybackSample())

    private fun show(clips: List<HoerenUmgangClip>, played: MutableList<HoerenUmgangClip> = mutableListOf()) {
        compose.setContent {
            GermanC1Theme {
                androidx.compose.foundation.layout.Column(androidx.compose.ui.Modifier.verticalScroll(androidx.compose.foundation.rememberScrollState())) {
                    HoerenUebungClipsSection(entry, episode, clips = clips, onPlay = { sample.value = ClipPlaybackSample(); played += it }, playback = sample.value)
                }
            }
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

    @Test fun aClipWithADifferentUrlIsNotOffered() {
        show(listOf(clip.copy(audioUrl = "https://example.org/unreviewed.mp3")))
        compose.onNodeWithTag("hoeren_umgang_clips").assertDoesNotExist()
    }

    private fun emit(position: Int, playing: Boolean = true, loading: Boolean = false, error: String? = null) {
        compose.runOnIdle { sample.value = ClipPlaybackSample(position, playing, loading, error) }
        compose.waitForIdle()
    }

    @Test fun startingStoppingAndFailureNeverUnlockQuestions() {
        val played = mutableListOf<HoerenUmgangClip>()
        show(listOf(clip), played)
        val play = compose.onNodeWithTag("huc_clip_c1_play")
        play.performClick()
        emit(60_000, playing = false, loading = true)
        compose.onNodeWithTag("huc_q_m1_q").assertDoesNotExist()
        emit(60_000)
        emit(60_250)
        play.performClick()
        emit(150_000)
        compose.onNodeWithTag("huc_q_m1_q").assertDoesNotExist()
        play.performClick()
        emit(60_250)
        emit(60_250, playing = false, error = "Netz nicht verfügbar.")
        compose.onNodeWithTag("huc_clip_c1_error").assertIsDisplayed()
        compose.onNodeWithTag("huc_q_m1_q").assertDoesNotExist()
        assertEquals(2, played.size)
    }

    @Test fun seekAndResetAreNotCompletePlayback() {
        val take = ClipWindowCoverage(60_000L, 150_000L)
        assertEquals(ClipCoverage.WAITING, take.observe(60_000L))
        assertEquals(ClipCoverage.ADVANCING, take.observe(60_250L))
        assertEquals(ClipCoverage.INVALID, take.observe(150_000L))
        assertEquals(ClipCoverage.INVALID, take.observe(150_250L))
        val earlyReset = ClipWindowCoverage(60_000L, 150_000L)
        assertEquals(ClipCoverage.WAITING, earlyReset.observe(60_000L))
        assertEquals(ClipCoverage.WAITING, earlyReset.observe(0L))
        assertEquals(ClipCoverage.WAITING, earlyReset.observe(60_000L))
        assertEquals(ClipCoverage.ADVANCING, earlyReset.observe(60_250L))
    }

    @Test fun listenFirstThenExercisesUnlockWithLabels() {
        val played = mutableListOf<HoerenUmgangClip>()
        show(listOf(clip), played)
        compose.onNodeWithTag("huc_title").assertIsDisplayed()
        // Before listening: exercises stay hidden.
        compose.onNodeWithTag("huc_clip_c1_focus").assertIsDisplayed()
        compose.onNodeWithTag("huc_q_m1_q").assertDoesNotExist()
        compose.onNodeWithTag("huc_clip_c1_play").performClick()
        assertEquals(1, played.size)
        assertEquals("c1", played[0].id)
        compose.onNodeWithTag("huc_q_m1_q").assertDoesNotExist()
        emit(60_000)
        emit(60_250)
        compose.onNodeWithTag("huc_q_m1_q").assertDoesNotExist()
        for (position in 61_000..150_000 step 1000) emit(position)
        // Exercises: MC answer flow with feedback.
        compose.onNodeWithTag("huc_q_m1_opt_0").performScrollTo().performClick()
        compose.onNodeWithTag("huc_q_m1_feedback").performScrollTo().assertIsDisplayed()
        // Register reveal.
        compose.onNodeWithTag("huc_r_r1_show").performScrollTo().performClick()
        compose.onNodeWithTag("huc_r_r1_a").performScrollTo().assertIsDisplayed()
        // Vocab with its own context and the machine label.
        compose.onNodeWithTag("huc_v_v1_quote").performScrollTo().assertIsDisplayed()
        compose.onNodeWithTag("huc_clip_c1_elabel").performScrollTo().assertIsDisplayed()
    }
}
