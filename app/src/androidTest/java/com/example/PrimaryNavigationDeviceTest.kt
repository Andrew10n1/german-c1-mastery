package com.example

import android.content.ContentValues
import android.content.Intent
import android.graphics.Bitmap
import android.provider.MediaStore
import android.view.Choreographer
import java.util.concurrent.CountDownLatch
import java.util.concurrent.TimeUnit
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.hasTestTag
import androidx.compose.ui.test.assertIsSelected
import androidx.compose.ui.test.onAllNodesWithText
import androidx.compose.ui.test.junit4.createAndroidComposeRule
import androidx.compose.ui.test.onAllNodesWithTag
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performTouchInput
import androidx.compose.ui.test.longClick
import androidx.compose.ui.test.performTextInput
import androidx.compose.ui.test.performScrollTo
import androidx.compose.ui.test.performScrollToIndex
import androidx.compose.ui.test.performScrollToKey
import androidx.test.ext.junit.runners.AndroidJUnit4
import androidx.test.platform.app.InstrumentationRegistry
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith

/** Real MainActivity shell with only synthetic text; no dependence on upstream feed success. */
@RunWith(AndroidJUnit4::class)
class PrimaryNavigationDeviceTest {
    @get:Rule val compose = createAndroidComposeRule<MainActivity>()

    private fun await(tag: String) = compose.waitUntil(30_000) {
        compose.onAllNodesWithTag(tag).fetchSemanticsNodes().isNotEmpty()
    }

    private fun capture(name: String) {
        compose.waitForIdle()
        val instrumentation = InstrumentationRegistry.getInstrumentation()
        val frames = CountDownLatch(1)
        instrumentation.runOnMainSync {
            val choreographer = Choreographer.getInstance()
            choreographer.postFrameCallback { choreographer.postFrameCallback { frames.countDown() } }
        }
        assertTrue("No rendered frame for $name", frames.await(3, TimeUnit.SECONDS))
        instrumentation.waitForIdleSync()
        instrumentation.uiAutomation.waitForIdle(250, 3_000)
        android.os.SystemClock.sleep(500)
        val image = requireNotNull(instrumentation.uiAutomation.takeScreenshot())
        val resolver = instrumentation.targetContext.contentResolver
        val uri = requireNotNull(resolver.insert(MediaStore.Downloads.EXTERNAL_CONTENT_URI, ContentValues().apply {
            put(MediaStore.MediaColumns.DISPLAY_NAME, "nav-$name.png")
            put(MediaStore.MediaColumns.MIME_TYPE, "image/png")
            put(MediaStore.MediaColumns.RELATIVE_PATH, "Download/sonare-queue-evidence/")
            put(MediaStore.MediaColumns.IS_PENDING, 1)
        }))
        requireNotNull(resolver.openOutputStream(uri)).use { assertTrue(image.compress(Bitmap.CompressFormat.PNG, 100, it)) }
        resolver.update(uri, ContentValues().apply { put(MediaStore.MediaColumns.IS_PENDING, 0) }, null, null)
    }

    private fun back() = compose.activityRule.scenario.onActivity {
        it.onBackPressedDispatcher.onBackPressed()
    }

    @Test fun dailySessionOpensWithOneActionAndAnOptionalPlan() {
        await("nav_session")
        await("start_session_btn")
        compose.onNodeWithTag("start_session_btn").performScrollTo().performClick()
        await("session_cover_begin")
        compose.onNodeWithTag("nav_session").assertDoesNotExist()
        compose.onNodeWithTag("session_cover_hero").assertIsDisplayed()
        compose.onNodeWithTag("session_cover_begin").assertIsDisplayed()
        compose.onNodeWithTag("session_cover_why").assertDoesNotExist()
        capture("session-cover")
        compose.onNodeWithTag("session_cover_plan_toggle").performScrollTo().performClick()
        compose.onNodeWithTag("session_cover_why").performScrollTo().assertIsDisplayed()
        compose.onNodeWithTag("session_cover_begin").assertIsDisplayed()
        capture("session-cover-plan")
        compose.onNodeWithTag("session_cover_begin").performClick()
        await("session_phase_indicator")
        compose.onNodeWithTag("nav_session").assertDoesNotExist()
        capture("session-first-step")
        back()
        await("session_exit_dialog")
        compose.onNodeWithTag("session_exit_leave").performClick()
        await("nav_session")
        compose.onNodeWithTag("nav_session").assertIsSelected()
    }

    @Test fun dailySessionWalkAnswersARealTaskAndReachesCoach() {
        fun has(tag: String) = compose.onAllNodesWithTag(tag).fetchSemanticsNodes().isNotEmpty()
        fun tap(tag: String) = compose.onNodeWithTag(tag).performScrollTo().performClick()
        await("nav_session")
        await("start_session_btn")
        compose.onNodeWithTag("start_session_btn").performScrollTo().performClick()
        await("session_cover_begin")
        capture("journey-session-01-cover")
        compose.onNodeWithTag("session_cover_begin").performClick()
        await("session_activity_host")
        capture("journey-session-02-active")
        var interacted = false
        for (attempt in 1..44) {
            if (has("debrief_title")) break
            when {
                has("session_prompt_note_toggle") && !interacted -> {
                    tap("session_prompt_note_toggle")
                    val note = "Ich vermute, dass mehrere Ursachen eine Rolle spielen. Welche davon nennt die Quelle zuerst?"
                    compose.onNodeWithTag("session_prompt_note").performScrollTo().performTextInput(note)
                    compose.onNodeWithText(note).assertExists()
                    val keyboard = InstrumentationRegistry.getInstrumentation().targetContext
                        .getSystemService(android.view.inputmethod.InputMethodManager::class.java)
                    compose.activityRule.scenario.onActivity { activity ->
                        keyboard?.hideSoftInputFromWindow(activity.window.decorView.windowToken, 0)
                    }
                    capture("journey-session-03-answered")
                    interacted = true
                }
                has("visual_recall_0") && !interacted -> {
                    tap("visual_recall_0")
                    capture("journey-session-03-answered")
                    interacted = true
                }
                has("visual_comparison_0") && !has("visual_to_recall") && !interacted -> tap("visual_comparison_0")
                has("visual_to_recall") && !interacted -> tap("visual_to_recall")
                has("visual_next_idea") && !interacted -> tap("visual_next_idea")
                has("transfer_input") -> {
                    compose.onNodeWithTag("transfer_input").performScrollTo().performTextInput("Zwar ist die Lage komplex, doch ein Vergleich macht den Unterschied deutlich.")
                    tap("transfer_reveal_btn")
                    if (has("transfer_check_unsure")) tap("transfer_check_unsure")
                    interacted = true
                    capture("journey-session-03-answered")
                }
                has("beat_continue_btn") -> compose.onNodeWithTag("beat_continue_btn").performClick()
                has("beat_empty_advance") -> tap("beat_empty_advance")
                has("beat_unknown_advance") -> tap("beat_unknown_advance")
                else -> android.os.SystemClock.sleep(400)
            }
        }
        assertTrue("No actual learner response was submitted in the daily session", interacted)
        await("debrief_title")
        compose.onNodeWithText("du hast zugestimmt", substring = true).assertDoesNotExist()
        capture("journey-session-04-coach")
        compose.onNodeWithTag("debrief_continue").performScrollTo().performClick()
        await("nav_session")
        compose.onNodeWithTag("nav_session").assertIsSelected()
        capture("journey-session-06-home")
    }

    @Test fun dockSwitchesAndKeepsExploreSelectionAndChannelBackStack() {
        await("nav_session")
        compose.onNodeWithTag("nav_session").assertIsSelected()
        compose.onNodeWithTag("nav_explore").performClick()
        compose.onNodeWithTag("explore_tab_VIDEOS").performClick().assertIsSelected()
        compose.onNodeWithTag("nav_studio").performClick().assertIsSelected()
        compose.onNodeWithTag("studio_header").assertExists()
        compose.onNodeWithTag("nav_library").performClick().assertIsSelected()
        compose.onNodeWithTag("nav_explore").performClick().assertIsSelected()
        compose.onNodeWithTag("explore_tab_VIDEOS").assertIsSelected()
        compose.onNodeWithTag("explore_feed").performScrollToIndex(1)
        compose.onNodeWithTag("explore_card_easy-german").performClick()
        compose.waitUntil(30_000) {
            listOf("yt_detail_yt_easy_german", "yt_error").any { tag ->
                compose.onAllNodesWithTag(tag).fetchSemanticsNodes().isNotEmpty()
            }
        }
        capture("video-channel")
        compose.onNodeWithTag("nav_explore").assertIsSelected()
        back()
        await("explore_feed")
        compose.onNodeWithTag("nav_session").performClick().assertIsSelected()
        compose.onNodeWithTag("heute_action_profil").assertExists()
    }

    @Test fun reminderAndShareOpenTheirDetailsAndBackReturnsToTheRightRoot() {
        await("nav_session")
        // Deliver warm intents to the activity owned by this rule. Starting a second
        // task here leaves ActivityScenario closing the wrong Android instance.
        val instrumentation = InstrumentationRegistry.getInstrumentation()
        fun deliver(intent: Intent) = compose.activityRule.scenario.onActivity { activity ->
            // ActivityScenario matches lifecycle callbacks against its launch intent.
            // MainActivity stores the delivered intent; restore the test's launch
            // intent after the synchronous handoff to its pending flows.
            val launchIntent = activity.intent
            try {
                instrumentation.callActivityOnNewIntent(activity, intent)
            } finally {
                activity.intent = launchIntent
            }
        }
        deliver(Intent().apply {
            action = NavRoutes.ACTION_OPEN_REVIEWS
            putExtra(EXTRA_OPEN_DESTINATION, DEST_REVIEWS)
        })
        await("flashcards_overview")
        capture("reminder")
        compose.onNodeWithTag("nav_session").assertDoesNotExist()
        back()
        await("nav_session")
        compose.onNodeWithTag("nav_session").assertIsSelected()

        deliver(Intent().apply {
            action = Intent.ACTION_SEND
            type = "text/plain"
            putExtra(Intent.EXTRA_TEXT, "Ein Testsatz für die Navigation.")
        })
        await("meine_quellen_input")
        capture("shared-text")
        compose.onNodeWithTag("nav_explore").assertIsSelected()
        back()
        await("explore_feed")
    }

    @Test fun journeyReadListenPracticeAndReturnFromSettings() {
        await("nav_session")
        capture("journey-01-home")
        compose.onNodeWithTag("nav_explore").performClick()
        await("explore_feed")
        compose.onNodeWithTag("explore_tab_ARTIKEL").performClick()
        compose.onNodeWithTag("explore_shelves").performScrollToIndex(1)
        compose.onNodeWithTag("explore_shelf_Originaltexte").performClick()
        await("lesetexte_list")
        compose.onNodeWithTag("lesetexte_list").performScrollToIndex(1)
        val textCard = androidx.compose.ui.test.SemanticsMatcher("original text card") {
            it.config.getOrElse(androidx.compose.ui.semantics.SemanticsProperties.TestTag) { "" }.startsWith("lesetexte_text_")
        }
        compose.onAllNodes(textCard)[0].performClick()
        await("lesetexte_paragraph_0")
        capture("journey-02-reader")
        compose.onNodeWithTag("lesetexte_size_up").performScrollTo().performClick()
        back()
        await("lesetexte_list")
        back()
        await("explore_feed")
        compose.onNodeWithTag("explore_section_index").performScrollToIndex(3)
        compose.onNodeWithTag("explore_tab_PODCASTS").performClick()
        compose.onNodeWithTag("explore_shelves").performScrollToIndex(0)
        compose.onNodeWithTag("explore_shelf_Podcast-Mediathek").performClick()
        await("podcasts_list")
        compose.onNodeWithTag("podcasts_list").performScrollToKey("ep_fg073")
        compose.onNodeWithTag("podcast_row_fg073").performClick()
        await("podcast_play_pause")
        compose.onNodeWithTag("podcast_play_pause_circle").performScrollTo().performClick()
        val playbackAdvanced = hasTestTag("podcast_elapsed") and androidx.compose.ui.test.SemanticsMatcher("playback advanced") { node ->
            node.config.getOrElse(androidx.compose.ui.semantics.SemanticsProperties.Text) { emptyList() }
                .any { entry -> entry.text.split(':').any { (it.toIntOrNull() ?: 0) > 0 } }
        }
        compose.waitUntil(45_000) { compose.onAllNodes(playbackAdvanced).fetchSemanticsNodes().isNotEmpty() }
        capture("journey-03-podcast-playing")
        compose.onNodeWithTag("podcast_play_pause_circle").performClick()
        back()
        await("podcasts_list")
        back()
        await("explore_feed")
        compose.onNodeWithTag("explore_section_index").performScrollToIndex(2)
        compose.onNodeWithTag("explore_tab_VIDEOS").performClick()
        compose.onNodeWithTag("explore_feed").performScrollToIndex(1)
        compose.onNodeWithTag("explore_card_easy-german").performTouchInput { longClick() }
        await("explore_card_save_easy-german")
        compose.onNodeWithTag("explore_card_save_easy-german").performClick()
        compose.onNodeWithTag("nav_studio").performClick()
        compose.onNodeWithTag("studio_start_reading").performScrollTo().performClick()
        compose.waitUntil(30_000) { compose.onAllNodesWithText("Lesetraining").fetchSemanticsNodes().isNotEmpty() }
        capture("journey-04-studio-reading")
        back()
        await("nav_studio")
        compose.onNodeWithTag("nav_library").performClick()
        compose.onNodeWithTag("library_filter_1").performClick().assertIsSelected()
        await("library_source_easy-german")
        compose.onNodeWithTag("library_source_easy-german").performScrollTo().assertIsDisplayed()
        capture("journey-05-library-texts")
        compose.onNodeWithTag("library_source_easy-german").performClick()
        compose.waitUntil(30_000) {
            listOf("yt_detail_yt_easy_german", "yt_error").any { tag -> compose.onAllNodesWithTag(tag).fetchSemanticsNodes().isNotEmpty() }
        }
        capture("journey-05b-reopened-source")
        back()
        await("nav_studio")
        compose.onNodeWithTag("nav_studio").performClick()
        compose.onNodeWithTag("studio_tool_profile").performScrollTo().performClick()
        await("archive_settings_toggle")
        compose.onNodeWithTag("archive_settings_toggle").performScrollTo().performClick()
        val liveAudio = "Stumm schalten"
        val mutedAudio = "Stumm — wieder einschalten"
        compose.onNodeWithText(liveAudio).performScrollTo().performClick()
        compose.onNodeWithText(mutedAudio).assertIsDisplayed()
        capture("journey-06-settings")
        back()
        await("studio_header")
        compose.onNodeWithTag("studio_tool_profile").performClick()
        await("archive_settings_toggle")
        compose.onNodeWithTag("archive_settings_toggle").performScrollTo().performClick()
        compose.onNodeWithText(mutedAudio).performScrollTo().assertIsDisplayed().performClick()
        compose.onNodeWithText(liveAudio).assertIsDisplayed()
        back()
        await("studio_header")
        compose.onNodeWithTag("nav_studio").assertIsSelected()
        capture("journey-07-return")
    }

    @Test fun placementWalkAnswersThroughTheActualMeasuredSkills() {
        fun has(tag: String) = compose.onAllNodesWithTag(tag).fetchSemanticsNodes().isNotEmpty()
        fun tap(tag: String) = compose.onNodeWithTag(tag).performScrollTo().performClick()
        await("nav_studio")
        compose.onNodeWithTag("nav_studio").performClick()
        tap("studio_tool_coach")
        await("coach_placement_btn")
        tap("coach_placement_btn")
        await("placement_prompt")
        capture("placement-journey-01-start")
        var audioSeen = false
        for (question in 1..28) {
            compose.waitUntil(30_000) { has("placement_prompt") || has("placement_band") }
            if (has("placement_band")) break
            if (has("placement_audio_play")) {
                tap("placement_audio_play")
                if (!audioSeen) capture("placement-journey-02-dictation")
                audioSeen = true
                compose.onNodeWithTag("placement_dictation_input").performScrollTo().performTextInput("Das ist mein erster Versuch.")
                val keyboard = InstrumentationRegistry.getInstrumentation().targetContext
                    .getSystemService(android.view.inputmethod.InputMethodManager::class.java)
                compose.activityRule.scenario.onActivity { activity ->
                    keyboard?.hideSoftInputFromWindow(activity.window.decorView.windowToken, 0)
                }
                tap("placement_dictation_submit")
            } else {
                tap("placement_option_0")
            }
            await("placement_verdict")
            tap("placement_next")
        }
        assertTrue("No listening dictation was offered", audioSeen)
        await("placement_band")
        val reading = compose.onNodeWithTag("placement_skill_lesen", useUnmergedTree = true)
        val listening = compose.onNodeWithTag("placement_skill_hoeren", useUnmergedTree = true)
        compose.onNodeWithTag("placement_skill_grammatik", useUnmergedTree = true).assertExists()
        reading.performScrollTo().assertIsDisplayed()
        listening.assertExists()
        capture("placement-journey-03-measured")
        compose.onNodeWithText("Nicht bewertet: Schreiben, Sprechen.").performScrollTo().assertIsDisplayed()
        capture("placement-journey-04-not-measured")
        tap("placement_continue")
        await("nav_session")
    }

    @Test fun coreScreensStayReachableAtLargeTextAndNarrowWidth() {
        val configuration = InstrumentationRegistry.getInstrumentation().targetContext.resources.configuration
        val narrow = configuration.screenWidthDp <= 340 && configuration.fontScale >= 1.6f
        org.junit.Assume.assumeTrue("Dedicated narrow run is required", narrow)
        await("nav_session")
        compose.onNodeWithTag("nav_studio").performClick().assertIsSelected()
        compose.onNodeWithTag("studio_start_reading").performScrollTo().assertIsDisplayed()
        capture("a11y-01-studio")
        compose.onNodeWithTag("nav_library").performClick().assertIsSelected()
        compose.onNodeWithTag("library_filter_1").performScrollTo().performClick().assertIsSelected()
        capture("a11y-02-library")
        compose.onNodeWithTag("nav_explore").performClick().assertIsSelected()
        compose.onNodeWithTag("explore_section_index").performScrollToIndex(1)
        compose.onNodeWithTag("explore_tab_ARTIKEL").performClick().assertIsSelected()
        compose.onNodeWithTag("explore_shelves").performScrollToIndex(1)
        compose.onNodeWithTag("explore_shelf_Originaltexte").performClick()
        await("lesetexte_list")
        capture("a11y-03-originals")
        back()
        await("explore_feed")
        compose.onNodeWithTag("nav_explore").assertIsSelected()
    }

    @Test fun walkReadingAndAudioCataloguesFromTheirNewHomes() {
        await("nav_studio")
        compose.onNodeWithTag("nav_studio").performClick()
        compose.onNodeWithTag("studio_start_reading").performScrollTo().performClick()
        compose.waitUntil(30_000) { compose.onAllNodesWithText("Lesetraining").fetchSemanticsNodes().isNotEmpty() }
        compose.onNodeWithTag("lesesaal_anchor_header").assertDoesNotExist()
        capture("reading-practice")
        back()
        await("nav_studio")
        compose.onNodeWithTag("nav_studio").assertIsSelected()

        compose.onNodeWithTag("nav_library").performClick()
        compose.onNodeWithTag("library_reading_room").performClick()
        compose.onNodeWithTag("nav_explore").assertIsSelected()

        fun tab(index: Int, id: String) {
            compose.onNodeWithTag("explore_section_index").performScrollToIndex(index)
            compose.onNodeWithTag("explore_tab_$id").performClick().assertIsSelected()
        }
        fun openShelf(index: Int, label: String, destination: String, image: String) {
            compose.onNodeWithTag("explore_shelves").performScrollToIndex(index)
            compose.onNodeWithTag("explore_shelf_$label").performClick()
            await(destination)
            capture(image)
            back()
            await("explore_feed")
        }
        tab(1, "ARTIKEL")
        openShelf(0, "Lesesaal", "lesesaal_anchor_header", "reading-room")
        openShelf(1, "Originaltexte", "lesetexte", "original-texts")
        openShelf(2, "Meine Quellen", "meine_quellen_input", "my-sources")
        tab(3, "PODCASTS")
        openShelf(0, "Podcast-Mediathek", "podcasts", "podcasts")
        openShelf(1, "Hörbuch", "hoerbuch", "audiobooks")
        compose.onNodeWithTag("explore_tab_PODCASTS").assertIsSelected()
    }

}
