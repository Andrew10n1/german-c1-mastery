package com.example.ui.screens

import androidx.activity.ComponentActivity
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.assertTextContains
import androidx.compose.ui.test.junit4.createAndroidComposeRule
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.performClick
import com.example.audio.PodcastClipCutter
import com.example.audio.PodcastEpisodeItem
import com.example.audio.PublishedTranscriptCue
import com.example.ui.theme.GermanC1Theme
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import com.example.SonareRobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(SonareRobolectricTestRunner::class)
@Config(sdk = [35], qualifiers = "w411dp-h891dp-xxhdpi")
class PodcastClipsSectionTest {
    @get:Rule
    val compose = createAndroidComposeRule<ComponentActivity>()

    private val episode = PodcastEpisodeItem(
        feedId = "t", sourceName = "Test", title = "Folge", audioUrl = "https://example.org/clips-test-none.mp3",
        pubDate = "", durationLabel = "10:00", summaryDe = ""
    )
    private val cues = (0 until 40).map {
        PublishedTranscriptCue("Das ist der Satz Nummer $it und wir haben heute darüber ausführlich gesprochen.", it * 5_300L, it * 5_300L + 5_000L)
    }

    private fun show(c: List<PublishedTranscriptCue>?, played: MutableList<PodcastClipCutter.Clip> = mutableListOf()) {
        compose.setContent {
            GermanC1Theme {
                PodcastClipsSection(episode, cues = c, ranks = mapOf("und" to 1, "das" to 2, "ist" to 3), onPlay = { played += it })
            }
        }
        compose.waitForIdle()
    }

    @Test fun noTranscriptShowsTheHonestEmptyState() {
        // No override and nothing cached on this fresh Robolectric device.
        show(null)
        compose.waitUntil(5_000) { compose.onAllNodesWithTagCount("podcast_clips_empty") > 0 }
        compose.onNodeWithTag("podcast_clips_empty").assertIsDisplayed()
        compose.onNodeWithTag("podcast_clip_1").assertDoesNotExist()
    }

    @Test fun tooShortTranscriptShowsNoClipsMessage() {
        show(cues.take(4))
        compose.waitUntil(5_000) { compose.onAllNodesWithTagCount("podcast_clips_none") > 0 }
        compose.onNodeWithTag("podcast_clips_none").assertIsDisplayed()
    }

    @Test fun listenFirstThenRevealTranscriptWithItsLabel() {
        val played = mutableListOf<PodcastClipCutter.Clip>()
        show(cues, played)
        compose.waitUntil(5_000) { compose.onAllNodesWithTagCount("podcast_clip_1") > 0 }
        compose.onNodeWithTag("podcast_clip_1_title").assertIsDisplayed()
        // Before listening: no reveal button and no text.
        compose.onNodeWithTag("podcast_clip_1_reveal").assertDoesNotExist()
        compose.onNodeWithTag("podcast_clip_1_text").assertDoesNotExist()
        compose.onNodeWithTag("podcast_clip_1_play").performClick()
        assertEquals(1, played.size)
        assertTrue(played[0].durationMs in 45_000L..120_500L)
        compose.onNodeWithTag("podcast_clip_1_reveal").performClick()
        compose.onNodeWithTag("podcast_clip_1_text").assertIsDisplayed()
        compose.onNodeWithTag("podcast_clip_1_notice").assertIsDisplayed()
    }

    private fun showWithQuestions(dir: java.io.File, generate: suspend (String) -> String, hasKey: Boolean = true) {
        compose.setContent {
            GermanC1Theme {
                PodcastClipsSection(
                    episode, cues = cues, ranks = mapOf("und" to 1, "das" to 2, "ist" to 3), onPlay = { },
                    questionGenerate = generate, questionHasKey = { hasKey }, questionCacheDir = dir
                )
            }
        }
        compose.waitForIdle()
    }

    /** A model reply whose evidence is the first 45 characters of the clip text it was given. */
    private val fakeModel: suspend (String) -> String = { prompt ->
        val text = prompt.substringAfter("---TRANSKRIPT---").substringBefore("---ENDE---").trim()
        val q = org.json.JSONObject()
            .put("question", "Wovon handelt der Anfang des Clips?")
            .put("options", org.json.JSONArray(listOf("Der Satz mit der Nummer", "Das Wetter heute", "Der Zug nach Berlin")))
            .put("answerIndex", 0)
            .put("evidence", text.take(45))
        org.json.JSONObject().put("questions", org.json.JSONArray().put(q)).toString()
    }

    @Test fun questionsAreHiddenWhileTheFlagIsOff() {
        com.example.FeatureFlags.resetOverrides()
        showWithQuestions(java.io.File(compose.activity.cacheDir, "cq_off"), fakeModel)
        compose.waitUntil(5_000) { compose.onAllNodesWithTagCount("podcast_clip_1") > 0 }
        compose.onNodeWithTag("podcast_clip_1_play").performClick()
        compose.onNodeWithTag("clip_questions_1").assertDoesNotExist()
    }

    @Test fun productionDoesNotOfferQuestionsEvenIfTheLocalFlagIsOverridden() {
        val feature = com.example.Feature.CLIP_QUESTIONS
        val previous = com.example.FeatureFlags.isEnabled(feature)
        com.example.FeatureFlags.override(feature, true)
        try {
            compose.setContent {
                GermanC1Theme {
                    PodcastClipsSection(episode, cues = cues, ranks = mapOf("und" to 1, "das" to 2, "ist" to 3), onPlay = {})
                }
            }
            compose.waitUntil(5_000) { compose.onAllNodesWithTagCount("podcast_clip_1") > 0 }
            compose.onNodeWithTag("podcast_clip_1_play").performClick()
            compose.onNodeWithTag("clip_questions_1").assertDoesNotExist()
        } finally {
            com.example.FeatureFlags.override(feature, previous)
        }
    }

    @Test fun questionsAreLabelledAndShowTheirEvidenceAfterAnswering() {
        com.example.FeatureFlags.override(com.example.Feature.CLIP_QUESTIONS, true)
        try {
            showWithQuestions(java.io.File(compose.activity.cacheDir, "cq_on_" + System.nanoTime()), fakeModel)
            compose.waitUntil(5_000) { compose.onAllNodesWithTagCount("podcast_clip_1") > 0 }
            compose.onNodeWithTag("clip_questions_1").assertDoesNotExist() // not before the clip was heard
            compose.onNodeWithTag("podcast_clip_1_play").performClick()
            compose.onNodeWithTag("clip_questions_1_start").performClick()
            compose.waitUntil(5_000) { compose.onAllNodesWithTagCount("clip_question_1_0_label") > 0 }
            compose.onNodeWithTag("clip_question_1_0_label").assertTextContains("KI-Entwurf (modellgeschätzt)", substring = true)
            compose.onNodeWithTag("clip_question_1_0_evidence").assertDoesNotExist()
            // The shuffled position of the answer is unknown; click the option showing no mark until one reveals evidence.
            (0..2).first {
                compose.onNodeWithTag("clip_question_1_0_option_$it").performClick()
                compose.onAllNodesWithTagCount("clip_question_1_0_evidence") > 0
            }
            compose.onNodeWithTag("clip_question_1_0_evidence").assertTextContains("Das ist der Satz Nummer", substring = true)
        } finally {
            com.example.FeatureFlags.resetOverrides()
        }
    }

    @Test fun missingKeyShowsOneMessageAndNoQuestions() {
        com.example.FeatureFlags.override(com.example.Feature.CLIP_QUESTIONS, true)
        try {
            showWithQuestions(java.io.File(compose.activity.cacheDir, "cq_nokey_" + System.nanoTime()), fakeModel, hasKey = false)
            compose.waitUntil(5_000) { compose.onAllNodesWithTagCount("podcast_clip_1") > 0 }
            compose.onNodeWithTag("podcast_clip_1_play").performClick()
            compose.onNodeWithTag("clip_questions_1_start").performClick()
            compose.waitUntil(5_000) { compose.onAllNodesWithTagCount("clip_questions_1_error") > 0 }
            compose.onNodeWithTag("clip_question_1_0").assertDoesNotExist()
        } finally {
            com.example.FeatureFlags.resetOverrides()
        }
    }

    private fun androidx.compose.ui.test.junit4.AndroidComposeTestRule<*, *>.onAllNodesWithTagCount(tag: String): Int =
        onAllNodes(androidx.compose.ui.test.hasTestTag(tag)).fetchSemanticsNodes().size
}
