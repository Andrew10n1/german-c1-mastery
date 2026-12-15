package com.example

import android.content.ContentValues
import android.graphics.Bitmap
import android.provider.MediaStore
import android.view.Choreographer
import androidx.activity.ComponentActivity
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.assertTextContains
import androidx.compose.ui.test.onAllNodesWithText
import androidx.compose.ui.test.junit4.createAndroidComposeRule
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performScrollToIndex
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollTo
import androidx.test.ext.junit.runners.AndroidJUnit4
import androidx.test.platform.app.InstrumentationRegistry
import com.example.audio.PublishedTranscriptCue
import com.example.data.resource.GermanLearningResourceDiscovery
import com.example.data.resource.ResourceDiscoveryReport
import com.example.ui.ExploreUiState
import com.example.ui.screens.ExploreScreen
import com.example.domain.engine.PlacementCat
import com.example.domain.engine.SessionLength
import com.example.ui.screens.HeutePath
import com.example.ui.screens.HeutePathCard
import com.example.ui.screens.HeutePathStep
import com.example.ui.screens.PathStepState
import com.example.ui.screens.HeuteWhyTodayLine
import com.example.ui.screens.WhyTodayModel
import com.example.domain.engine.PlacementEngine
import com.example.ui.components.WatchModePanel
import com.example.ui.screens.HeuteDurationSheet
import com.example.ui.screens.LivingTranscriptExercises
import com.example.ui.screens.PlacementResultScreen
import com.example.ui.screens.RetentionSettingGroup
import com.example.ui.theme.GermanC1Theme
import com.example.ui.theme.LocalVibePalette
import java.util.concurrent.CountDownLatch
import java.util.concurrent.TimeUnit
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith

/** Android-emulator smoke using local fixtures. No Gemini key, YouTube, or paid services. */
@RunWith(AndroidJUnit4::class)
class SonareQueueDeviceTest {
    @get:Rule val compose = createAndroidComposeRule<ComponentActivity>()

    private fun capture(name: String) {
        val instrumentation = InstrumentationRegistry.getInstrumentation()
        compose.waitForIdle()
        // Matching semantics can precede the compositor's next visible buffer.
        val frames = CountDownLatch(1)
        instrumentation.runOnMainSync {
            val choreographer = Choreographer.getInstance()
            choreographer.postFrameCallback {
                choreographer.postFrameCallback { frames.countDown() }
            }
        }
        assertTrue("Android did not render two frames for $name", frames.await(3, TimeUnit.SECONDS))
        instrumentation.waitForIdleSync()
        instrumentation.uiAutomation.waitForIdle(250, 3_000)
        val bitmap = requireNotNull(instrumentation.uiAutomation.takeScreenshot())
        // connectedDebugAndroidTest may uninstall both APKs before adb can collect private files.
        // These synthetic fixture screenshots go into the disposable emulator's Downloads.
        val resolver = InstrumentationRegistry.getInstrumentation().targetContext.contentResolver
        val uri = requireNotNull(resolver.insert(MediaStore.Downloads.EXTERNAL_CONTENT_URI, ContentValues().apply {
            put(MediaStore.MediaColumns.DISPLAY_NAME, "$name.png")
            put(MediaStore.MediaColumns.MIME_TYPE, "image/png")
            put(MediaStore.MediaColumns.RELATIVE_PATH, "Download/sonare-queue-evidence/")
            put(MediaStore.MediaColumns.IS_PENDING, 1)
        }))
        requireNotNull(resolver.openOutputStream(uri)).use {
            assertTrue(bitmap.compress(Bitmap.CompressFormat.PNG, 100, it))
        }
        resolver.update(uri, ContentValues().apply { put(MediaStore.MediaColumns.IS_PENDING, 0) }, null, null)
    }

    @Test fun approvedVocabClozeOnAndroid() {
        var typed by mutableStateOf("")
        var checked = false
        var revealed = false
        compose.setContent {
            GermanC1Theme {
                com.example.ui.screens.VocabClozeCard(
                    content = com.example.ui.screens.VocabClozeContent(
                        "Das ___ mein Zug.", "ist", "is (he, she, it)", "verb, singular",
                        "That is my train.", "Ich bin bereit. Du bist dran.", "I am ready. It is your turn."
                    ), position = 7, total = 10, typed = typed, onTyped = { typed = it },
                    onCheck = { checked = true }, onLearn = { revealed = true }, onHome = {}, onMic = {},
                    modifier = Modifier.statusBarsPadding()
                )
            }
        }
        compose.onNodeWithText("7/10").assertIsDisplayed()
        compose.onNodeWithTag("vocab_grammar").assertIsDisplayed()
        compose.onNodeWithTag("vocab_toggle_context").assertIsDisplayed()
        compose.onNodeWithText("Ich bin bereit. Du bist dran.").assertDoesNotExist()
        compose.onNodeWithTag("vocab_script").assertIsDisplayed().performClick().performClick()
        capture("vocab-cloze-approved")
        compose.onNodeWithTag("vocab_toggle_context").performClick()
        compose.onNodeWithText("Ich bin bereit. Du bist dran.").assertIsDisplayed()
        compose.onNodeWithTag("vocab_toggle_context").performClick()
        compose.onNodeWithText("Ich bin bereit. Du bist dran.").assertDoesNotExist()
        compose.onNodeWithTag("vocab_toggle_translation").performClick()
        compose.onNodeWithText("That is my train.").assertDoesNotExist()
        compose.onNodeWithText("is (he, she, it)").assertIsDisplayed()
        compose.onNodeWithTag("vocab_toggle_translation").performClick()
        compose.onNodeWithText("That is my train.").assertIsDisplayed()
        compose.onNodeWithTag("vocab_learn").performClick()
        compose.runOnIdle { assertTrue(revealed); typed = "ist" }
        compose.onNodeWithTag("vocab_learn").performClick()
        compose.runOnIdle { assertTrue(checked) }
    }

    @Test fun vocabBandBarsDistinguishUncertaintyFromZeroKnown() {
        val bands = com.example.domain.vocabulary.VocabPlacement.BANDS
        val counts = listOf(4 to 4, 6 to 3, 7 to 1, 4 to 0, 0 to 0)
        val signals = listOf(
            com.example.domain.vocabulary.VocabPlacement.Signal.MoreKnown,
            com.example.domain.vocabulary.VocabPlacement.Signal.Unclear,
            com.example.domain.vocabulary.VocabPlacement.Signal.MoreUnknown,
            com.example.domain.vocabulary.VocabPlacement.Signal.MoreUnknown,
            com.example.domain.vocabulary.VocabPlacement.Signal.NoData,
        )
        compose.setContent {
            GermanC1Theme {
                Box(Modifier.fillMaxSize().statusBarsPadding()) {
                    com.example.ui.screens.VocabPlacementResults(
                        bands.mapIndexed { i, band -> com.example.domain.vocabulary.VocabPlacement.BandResult(band, counts[i].first, counts[i].second, signals[i]) },
                        saving = false, failed = false, onApply = {}, onDiscard = {},
                    )
                }
            }
        }
        compose.onNodeWithTag("vocab_band_count_1").assertTextContains("3/6 bekannt · unsicher")
        compose.onNodeWithTag("vocab_band_count_3").assertTextContains("0/4 bekannt")
        compose.onNodeWithTag("vocab_band_segments_3").assertIsDisplayed()
        compose.onNodeWithTag("vocab_band_no_data_4").assertTextContains("?  Zu wenig Daten")
        compose.onNodeWithTag("vocab_band_segments_4").assertDoesNotExist()
        compose.onNodeWithTag("vocab_placement_apply").assertIsDisplayed()
        capture("vocab-placement-visual-bands")
    }

    @Test fun exploreHasRealVideoSourcesWhileOtherFeedsAreLoading() {
        val context = InstrumentationRegistry.getInstrumentation().targetContext
        val curated = GermanLearningResourceDiscovery.curatedForExplore(context)
        var opened: String? = null
        compose.setContent {
            GermanC1Theme {
                ExploreScreen(
                    state = ExploreUiState(isLoading = true, report = ResourceDiscoveryReport(curated, emptyList())),
                    interestTopics = emptySet(), onRefresh = {}, onToggleSave = {}, isSaved = { false },
                    onOpenYouTubeChannel = { opened = it }
                )
            }
        }
        compose.onNodeWithText("Videos", ignoreCase = true).performClick()
        compose.onNodeWithText("3 Ressourcen").assertExists()
        capture("explore-video-sources")
        compose.onNodeWithTag("explore_feed").performScrollToIndex(1)
        compose.onNodeWithTag("explore_card_easy-german").performClick()
        compose.runOnIdle { assertEquals("yt_easy_german", opened) }
    }

    @Test fun todayRendersCompactPathAndDeduplicatedReasonsOnAndroid() {
        val summary = "Schreiben ist dein schwächster Bereich."
        compose.setContent {
            GermanC1Theme {
                Column(Modifier.fillMaxSize().verticalScroll(rememberScrollState())) {
                    HeutePathCard(
                        path = HeutePath("Heute: Lesen · Schreiben, ca. 8 Min",
                            listOf(HeutePathStep("Lesen", PathStepState.NEXT)), 0, 8, "1 Schritt", false),
                        streakLine = null, streakRules = "Ein Übungstag zählt für deine Serie.",
                        length = SessionLength.STANDARD, lengthNote = null, onSelectLength = {}
                    )
                    HeuteWhyTodayLine(WhyTodayModel(summary, listOf("Produzieren" to summary,
                        "Wortschatz wiederholen" to "4.559 im Vorrat. 3 Karten im heutigen Plan."), null), onOpenHoerbuch = {})
                }
            }
        }
        compose.onNodeWithTag("heute_path_streak_rules").assertDoesNotExist()
        compose.onNodeWithTag("heute_path_headline").assertTextContains("Als Nächstes: Lesen")
        compose.onNodeWithText("1 weiterer Grund").assertExists()
        capture("heute-compact-path")
        compose.onNodeWithTag("heute_path_streak").performScrollTo().performClick()
        compose.onNodeWithTag("heute_path_streak_rules").performScrollTo().assertExists()
        compose.onNodeWithTag("heute_path_streak").performScrollTo().performClick()
        compose.onNodeWithTag("heute_path_streak_rules").assertDoesNotExist()
        compose.onNodeWithTag("heute_whytoday_toggle").performScrollTo().performClick()
        compose.onNodeWithText("4.559 im Vorrat. 3 Karten im heutigen Plan.").performScrollTo().assertExists()
        assertEquals(1, compose.onAllNodesWithText(summary).fetchSemanticsNodes().size)
        capture("heute-reasons")
    }

    @Test fun debriefFeedbackAndContinueCanBothScrollIntoView() {
        var continued = false
        compose.setContent {
            GermanC1Theme {
                com.example.ui.screens.CoachDebriefScreen(
                    debrief = com.example.domain.engine.CoachDebrief(
                        sessionTitleDe = "Mein Lernrückblick", durationMinutes = 15,
                        feedback = com.example.domain.engine.CoachFeedback("Gut erklärt.", null, "Klar aufgebaut.", null, null, "Morgen weiterüben."),
                        plan = listOf(com.example.domain.engine.CoachPlanItem(com.example.domain.engine.CoachPlanKind.MORE_SPEAKING, "Mehr sprechen", "Begründe deine Entscheidung.")),
                        assessedSkills = emptyList(), nextSessionSummaryDe = "Ein Plan für morgen."
                    ),
                    onAccept = {}, onAdjust = {}, onDisagree = {}, onClose = { continued = true }
                )
            }
        }
        compose.onNodeWithTag("debrief_continue").performScrollTo().assertIsDisplayed()
        compose.onNodeWithTag("debrief_feedback").performScrollTo().assertIsDisplayed().performClick()
        compose.onNodeWithText("Feedback senden").performScrollTo().assertIsDisplayed()
        capture("debrief-feedback")
        compose.onNodeWithTag("debrief_continue").performScrollTo().assertIsDisplayed().performClick()
        compose.runOnIdle { assertTrue(continued) }
    }

    @Test fun retentionCanBeChangedOnAndroid() {
        compose.setContent {
            GermanC1Theme {
                var retention by remember { mutableStateOf(0.90f) }
                RetentionSettingGroup(retention = retention, onChange = { retention = it })
            }
        }
        compose.onNodeWithTag("retention_preset_95").performClick()
        compose.onNodeWithTag("retention_headline").assertTextContains("95 %", substring = true)
        capture("retention-95")
    }

    @Test fun placementEstimatesShowReadingAndListeningOnAndroid() {
        val band = PlacementCat.Band.B2_2
        val summary = PlacementCat.Summary(
            theta = 0.15f, standardError = 0.5f, band = band, bandProbability = 0.5f,
            neighbourBand = null, bandProbabilities = listOf(0f, 0.1f, 0.5f, 0.4f, 0f),
            answered = 14, realItems = 10, modelDraftedItems = 4, stopReason = PlacementCat.StopReason.BUDGET,
            skills = PlacementEngine.PlacementSkill.entries.map { PlacementCat.SkillEstimate(it, 0.15, 0.5, 3, 2, band) }
        )
        compose.setContent {
            GermanC1Theme {
                PlacementResultScreen(PlacementEngine.PlacementResult(emptyList(), 50f, true, summary), LocalVibePalette.current, {})
            }
        }
        compose.onNodeWithTag("placement_skill_lesen", useUnmergedTree = true).performScrollTo().assertExists()
        compose.onNodeWithTag("placement_skill_hoeren", useUnmergedTree = true).performScrollTo().assertExists()
        capture("placement-skills")
    }

    @Test fun watchNextSentenceCallsSeekOnAndroid() {
        val playhead = mutableStateOf(-1)
        val sought = mutableListOf<Int>()
        val cues = listOf(PublishedTranscriptCue("Erster Beispielsatz.", 0, 1_000), PublishedTranscriptCue("Zweiter Beispielsatz.", 2_000, 3_000))
        compose.setContent {
            GermanC1Theme {
                WatchModePanel(cues, playhead, isPlaying = false, canSeek = true,
                    onSeek = { sought += it }, mediaUrl = "fixture", clipSourceUrl = null, title = "Testaufnahme")
            }
        }
        // No actual translation backend call or media playback is needed for this controls fixture.
        compose.onNodeWithTag("watch_translation_toggle").performClick()
        compose.runOnIdle { playhead.value = 500 }
        compose.onNodeWithTag("watch_next").performClick()
        compose.runOnIdle { assertEquals(listOf(2_000), sought) }
        capture("watch-controls")
    }

    @Test fun transcriptCachedAnswersNeedNoKeyOnAndroid() {
        val text = "Das ist ein erfundenes Gespräch, das wir nur im Test benutzen. ".repeat(15)
        val exercise = TranscriptExercise(TranscriptExerciseKind.VOCAB, "Wie wird das Gespräch beschrieben?",
            listOf("erfunden", "bezahlt", "unverständlich"), 0, "Das ist ein erfundenes Gespräch, das wir nur im Test benutzen.", "erfundenes")
        compose.setContent {
            GermanC1Theme {
                Box(Modifier.fillMaxSize().verticalScroll(rememberScrollState())) {
                    LivingTranscriptExercises(text, true, readSaved = { List(3) { exercise } }, hasKey = { false },
                        generate = { error("A cached set must not trigger Gemini") })
                }
            }
        }
        compose.onNodeWithTag("living_exercise_generate").assertDoesNotExist()
        compose.onNodeWithTag("living_exercise_0_option_0").performScrollTo().performClick()
        compose.onNodeWithTag("living_exercise_result_0").assertTextContains("Richtig. Beleg", substring = true)
        capture("transcript-exercise")
    }

    @Test fun fatigueSuggestionDoesNotSelectTheDurationOnAndroid() {
        var selected = 25
        compose.setContent {
            GermanC1Theme {
                HeuteDurationSheet(listOf(15, 25, 35, 45, 60), 25, 25, 10, 25,
                    onSelect = { selected = it }, onDismiss = {})
            }
        }
        compose.onNodeWithTag("heute_duration_tired").performClick()
        compose.onNodeWithTag("heute_duration_suggestion").assertTextContains("Vorschlag: 15 Min.", substring = true)
        compose.runOnIdle { assertEquals(25, selected) }
        capture("fatigue-suggestion")
        compose.onNodeWithTag("heute_duration_tired").performClick()
        compose.onNodeWithTag("heute_duration_suggestion").assertDoesNotExist()
        compose.runOnIdle { assertEquals(25, selected) }
        compose.onNodeWithTag("duration_15").performClick()
        compose.runOnIdle { assertEquals(15, selected) }
    }
}
