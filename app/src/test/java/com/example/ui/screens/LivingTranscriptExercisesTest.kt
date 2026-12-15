package com.example.ui.screens

import androidx.activity.ComponentActivity
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.verticalScroll
import androidx.compose.foundation.rememberScrollState
import androidx.compose.ui.Modifier
import androidx.compose.runtime.getValue
import androidx.compose.runtime.setValue
import androidx.compose.ui.test.assertTextContains
import androidx.compose.ui.test.junit4.createAndroidComposeRule
import androidx.compose.ui.test.onAllNodesWithTag
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.performClick
import com.example.SonareRobolectricTestRunner
import com.example.TranscriptExercise
import com.example.TranscriptExerciseKind
import com.example.audio.PodcastVerification
import com.example.ui.theme.GermanC1Theme
import java.util.concurrent.atomic.AtomicInteger
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.annotation.Config

@RunWith(SonareRobolectricTestRunner::class)
@Config(sdk = [35], qualifiers = "w390dp-h840dp-normal-notlong-notround-420dpi")
class LivingTranscriptExercisesTest {
    @get:Rule val compose = createAndroidComposeRule<ComponentActivity>()

    private val transcript = "Das ist ein fiktives Gespräch, das nur im Test benutzt wird. ".repeat(20)

    @Test fun onlyLivingCatalogueEntriesOfferTheExtraSlot() {
        assertNotNull(livingPodcastTranscriptExtras(PodcastVerification.RSS_STREAM))
        assertNull(livingPodcastTranscriptExtras(PodcastVerification.VERIFIED))
        assertNull(livingPodcastTranscriptExtras(PodcastVerification.NEEDS_VERIFICATION))
    }

    @Test fun noKeyAndNoRequestBeforeOrAfterTap() {
        val requests = AtomicInteger()
        compose.setContent {
            GermanC1Theme {
                LivingTranscriptExercises(transcript, true, readSaved = { null }, generate = { requests.incrementAndGet(); "{}" }, hasKey = { false })
            }
        }
        compose.waitForIdle()
        assertEquals(0, requests.get())
        compose.onNodeWithTag("living_exercise_generate").performClick()
        compose.waitForIdle()
        compose.onNodeWithTag("living_exercise_error").assertTextContains("Kein Gemini-Key", substring = true)
        assertEquals(0, requests.get())
    }

    @Test fun validatedSavedSetCanBeAnsweredWithoutAnApiKeyOrNewRequest() {
        val exercise = TranscriptExercise(
            TranscriptExerciseKind.VOCAB, "Wie wird das Gespräch beschrieben?",
            listOf("fiktiv", "bezahlt", "unverständlich"), 0,
            "Das ist ein fiktives Gespräch, das nur im Test benutzt wird.", "fiktives"
        )
        val requests = AtomicInteger()
        compose.setContent {
            GermanC1Theme {
                Box(Modifier.verticalScroll(rememberScrollState())) {
                    LivingTranscriptExercises(transcript, true, readSaved = { List(3) { exercise } }, generate = { requests.incrementAndGet(); "{}" }, hasKey = { false })
                }
            }
        }
        compose.waitForIdle()
        compose.onNodeWithTag("living_exercise_generate").assertDoesNotExist()
        compose.onNodeWithTag("living_exercise_0_option_0").performClick()
        compose.onNodeWithTag("living_exercise_result_0").assertTextContains("Richtig. Beleg im Transkript", substring = true)
        assertEquals(0, requests.get())
    }

    /** 12 Dec 2026 engine wave 2: rule-made exercises from the transcript's own sentences, answers reach the host. */
    @Test fun transcriptSentencesGiveRuleMadeExercisesWhoseAnswersReachTheHost() {
        val cues = listOf(
            "Die Regierung hat die Entscheidung gestern lange", "besprochen und am Abend beschlossen. Die Gesellschaft erwartet",
            "von der Wirtschaft mehr Verantwortung für die Entwicklung. Nach Ansicht vieler Fachleute bleibt die Möglichkeit",
            "einer Einigung bestehen, wenn die Bedeutung der Forschung anerkannt wird.",
            "Die Gemeinde hat die Ergebnisse veröffentlicht und weiter beraten."
        ).map { com.example.audio.PublishedTranscriptCue(it) }
        val published = com.example.audio.PublishedTranscript("https://example.org/t.vtt", cues)
        val answers = mutableListOf<Boolean>()
        val extras = livingPodcastTranscriptExtras(PodcastVerification.RSS_STREAM)!!
        compose.setContent {
            GermanC1Theme {
                androidx.compose.runtime.CompositionLocalProvider(
                    LocalTranscriptExerciseAnswered provides { _, _, ok -> answers += ok }
                ) {
                    Box(Modifier.verticalScroll(rememberScrollState())) { extras(published) }
                }
            }
        }
        compose.onNodeWithTag("article_exercises_note").assertTextContains("veröffentlichten Transkript", substring = true)
        compose.onNodeWithTag("article_exercises_start").performClick()
        compose.onNodeWithTag("article_exercise_option_0").performClick()
        assertEquals(1, answers.size)
        compose.onNodeWithTag("living_transcript_exercises").assertExists()
    }

    @Test fun livePublisherTranscriptGivesFreeExercisesAndTimedDictationWithoutAiControls() {
        val cues = listOf(
            "Die Regierung hat die Entscheidung gestern lange besprochen und am Abend beschlossen.",
            "Die Gesellschaft erwartet von der Wirtschaft mehr Verantwortung für die Entwicklung.",
            "Nach Ansicht vieler Fachleute bleibt die Möglichkeit einer Einigung bestehen.",
            "Die Gemeinde hat die Ergebnisse veröffentlicht und weiter beraten."
        ).mapIndexed { index, text ->
            com.example.audio.PublishedTranscriptCue(text, 3_000L * index, 3_000L * index + 2_000L)
        }
        val published = com.example.audio.PublishedTranscript("https://example.org/live.vtt", cues)
        val answers = mutableListOf<Boolean>()
        val extras = liveFeedLearningExtras("https://example.org/live.mp3", onLookup = { _, _ -> })
        compose.setContent {
            GermanC1Theme {
                androidx.compose.runtime.CompositionLocalProvider(
                    LocalTranscriptExerciseAnswered provides { _, _, ok -> answers += ok }
                ) {
                    Box(Modifier.verticalScroll(rememberScrollState())) { extras(published) }
                }
            }
        }
        compose.waitUntil(10_000) { compose.onAllNodesWithTag("article_exercises_start").fetchSemanticsNodes().isNotEmpty() }
        compose.onNodeWithTag("article_exercises_note").assertTextContains("Transkript des Anbieters", substring = true)
        compose.onNodeWithTag("article_exercises_start").performClick()
        compose.onNodeWithTag("article_exercise_option_0").performClick()
        assertEquals(1, answers.size)
        compose.onNodeWithTag("fast_diktat_start").assertExists()
        compose.onNodeWithTag("transcript_questions").assertDoesNotExist()
        compose.onNodeWithTag("living_exercise_generate").assertDoesNotExist()
    }

    @Test fun liveFeedNeverTurnsMachineTranscriptIntoAnswers() {
        val machine = com.example.audio.PublishedTranscript(
            "https://example.org/machine.vtt",
            listOf(com.example.audio.PublishedTranscriptCue(transcript, 0, 2_000)),
            provenance = "AI_GENERATED"
        )
        val extras = liveFeedLearningExtras("https://example.org/live.mp3", onLookup = { _, _ -> })
        compose.setContent { GermanC1Theme { extras(machine) } }
        compose.onNodeWithTag("article_exercises_start").assertDoesNotExist()
        compose.onNodeWithTag("fast_diktat_start").assertDoesNotExist()
        compose.onNodeWithTag("podcast_transcript_words").assertDoesNotExist()
    }

    /** 12 Dec 2026: with the episode's audio, timed fast lines offer the Schnell-Diktat; without audio it stays hidden. */
    @Test fun fastSpeechDictationNeedsEpisodeAudioAndTimedFastLines() {
        val cues = listOf(
            com.example.audio.PublishedTranscriptCue("Na ja, das hab ich mir halt so gedacht, ne?", 0, 2_500),
            com.example.audio.PublishedTranscriptCue("Und dann sind wir einfach los, weißte?", 3_000, 5_000)
        )
        val published = com.example.audio.PublishedTranscript("https://example.org/t.vtt", cues)
        var withAudio by androidx.compose.runtime.mutableStateOf(true)
        compose.setContent {
            GermanC1Theme {
                val extras = livingPodcastTranscriptExtras(PodcastVerification.RSS_STREAM, if (withAudio) "https://example.org/a.mp3" else null)!!
                Box(Modifier.verticalScroll(rememberScrollState())) { extras(published) }
            }
        }
        compose.onNodeWithTag("fast_diktat_note").assertExists()
        compose.onNodeWithTag("fast_diktat_start").assertExists()
        withAudio = false
        compose.waitForIdle()
        compose.onNodeWithTag("fast_diktat").assertDoesNotExist()
    }
}
