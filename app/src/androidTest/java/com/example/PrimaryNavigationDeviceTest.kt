package com.example

import android.content.ContentValues
import android.content.Intent
import android.graphics.Bitmap
import android.provider.MediaStore
import androidx.compose.ui.test.assertIsSelected
import androidx.compose.ui.test.assertIsEnabled
import androidx.compose.ui.test.assertTextContains
import androidx.compose.ui.test.hasText
import androidx.compose.ui.test.hasTestTag
import androidx.compose.ui.test.captureToImage
import androidx.compose.ui.graphics.asAndroidBitmap
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.onAllNodesWithText
import androidx.compose.ui.test.junit4.createAndroidComposeRule
import androidx.compose.ui.test.onAllNodesWithTag
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollTo
import androidx.compose.ui.test.performScrollToIndex
import androidx.compose.ui.test.performTextInput
import androidx.compose.ui.semantics.SemanticsProperties
import com.example.audio.NativeSpeedClipsLoader
import com.example.data.local.AppDatabase
import com.example.domain.vocabulary.FlashcardStore
import kotlinx.coroutines.runBlocking
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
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
        instrumentation.uiAutomation.waitForIdle(250, 3_000)
        val image = requireNotNull(instrumentation.uiAutomation.takeScreenshot())
        saveEvidence(name, image)
    }

    private fun saveEvidence(name: String, image: Bitmap) {
        val resolver = InstrumentationRegistry.getInstrumentation().targetContext.contentResolver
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

    @Test fun openTheRealVocabDeckFromStudio() {
        await("nav_studio")
        compose.onNodeWithTag("nav_studio").performClick()
        compose.onNodeWithTag("studio_tool_review").performScrollTo().performClick()
        await("flashcards_start")
        compose.onNodeWithTag("flashcards_start").performClick()
        await("flashcards_card")
        compose.onNodeWithTag("flashcards_input").assertIsDisplayed()
        compose.waitForIdle()
        val automation = InstrumentationRegistry.getInstrumentation().uiAutomation
        // Semantics reach the new state before the compositor paints it. Wait
        // for actual accessibility content, then a settled Android frame.
        compose.waitUntil(10_000) {
            fun containsLearn(node: android.view.accessibility.AccessibilityNodeInfo?): Boolean {
                if (node == null) return false
                if (node.text?.toString() == "Learn word") return true
                return (0 until node.childCount).any { containsLearn(node.getChild(it)) }
            }
            containsLearn(automation.rootInActiveWindow)
        }
        android.os.SystemClock.sleep(700)
        capture("vocab-cloze-live-deck")
        compose.onNodeWithTag("vocab_learn").performClick()
        await("flashcards_answer")
    }

    @Test fun placementAndImportEnrollWithoutReviewsAndKeepTheirDueTimesAfterRestart() {
        val context = InstrumentationRegistry.getInstrumentation().targetContext
        val dao = AppDatabase.getInstance(context).diagnosticDao()
        val original = runBlocking { dao.getAllSrsStatesOnce().associateBy { it.cardId } }
        val localOriginal = FlashcardStore(context).load()
        val evidenceBefore = runBlocking { dao.getMasteryEvents().map { it.eventId }.toSet() }
        fun enter() {
            await("nav_studio")
            compose.onNodeWithTag("nav_studio").performClick()
            compose.onNodeWithTag("studio_tool_review").performScrollTo().performClick()
            await("flashcards_start")
        }
        enter()
        compose.onNodeWithTag("flashcards_placement").performScrollTo().performClick()
        await("vocab_placement_word")
        val sample = mutableListOf<String>()
        val placementStart = System.currentTimeMillis()
        while (compose.onAllNodesWithTag("vocab_placement_result").fetchSemanticsNodes().isEmpty()) {
            assertTrue(sample.size < 30)
            await("vocab_placement_word")
            sample.add(compose.onNodeWithTag("vocab_placement_word").fetchSemanticsNode().config[SemanticsProperties.Text].first().text)
            compose.onNodeWithTag(if (sample.size == 1) "vocab_placement_known" else "vocab_placement_unknown").performClick()
        }
        await("vocab_placement_result")
        compose.onNodeWithTag("vocab_band_0").assertExists()
        android.os.SystemClock.sleep(500)
        capture("vocab-adaptive-placement-result")
        compose.onNodeWithTag("vocab_placement_apply").performClick()
        await("flashcards_start")
        val afterPlacement = runBlocking { dao.getAllSrsStatesOnce().associateBy { it.cardId } }
        val seeded = (afterPlacement - original.keys).values.single()
        assertTrue(seeded.nextReviewAt >= placementStart + 2 * 86_400_000L)
        assertTrue(seeded.nextReviewAt <= System.currentTimeMillis() + 2 * 86_400_000L)
        assertEquals(0, seeded.repetitions)
        assertEquals(0, seeded.lastQuality)
        assertEquals(0L, seeded.lastReviewedAt)
        assertNull(FlashcardStore(context).load()[seeded.cardId])
        compose.onNodeWithTag("flashcards_import").performScrollTo().performClick()
        await("vocab_import_input")
        compose.onNodeWithTag("vocab_import_input").performTextInput(sample[0] + "\n" + sample.first { it != sample[0] })
        compose.onNodeWithTag("vocab_import_check").performScrollTo().performClick()
        await("vocab_import_apply")
        val importStart = System.currentTimeMillis()
        compose.onNodeWithTag("vocab_import_apply").performScrollTo().performClick()
        await("flashcards_start")
        val afterImport = runBlocking { dao.getAllSrsStatesOnce().associateBy { it.cardId } }
        val imported = (afterImport - afterPlacement.keys).values.single()
        assertTrue(imported.nextReviewAt in importStart..System.currentTimeMillis())
        assertEquals(seeded, afterImport[seeded.cardId])
        original.forEach { (id, row) -> assertEquals(row, afterImport[id]) }
        assertEquals(localOriginal, FlashcardStore(context).load())
        assertEquals(evidenceBefore, runBlocking { dao.getMasteryEvents().map { it.eventId }.toSet() })
        back()
        compose.activityRule.scenario.recreate()
        enter()
        val reopened = runBlocking { dao.getAllSrsStatesOnce().associateBy { it.cardId } }
        assertEquals(afterImport, reopened)
        val now = System.currentTimeMillis()
        assertTrue(imported.nextReviewAt <= now && seeded.nextReviewAt > now)
        compose.onNodeWithTag("flashcards_start").performClick()
        await("flashcards_card")
        compose.onNodeWithTag("flashcards_input").assertIsDisplayed()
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

    @Test fun heuteReplayStartsTheRealPublisherClipAndReturnsToHeute() {
        await("nav_session")
        compose.onNodeWithTag("nav_session").assertIsSelected()
        compose.onNodeWithTag("heute_quick_tempo").performScrollTo().performClick()
        await("schnell_hoeren_title")
        val context = InstrumentationRegistry.getInstrumentation().targetContext
        val catalogue = NativeSpeedClipsLoader.load(context).getOrThrow()
        val firstRanked = NativeSpeedClipsLoader.byTempo(catalogue.clips).first()
        val clip = "schnell_hoeren_clip_${firstRanked.id}"
        await(clip)
        compose.onNodeWithTag(clip).performScrollTo().performClick()
        val original = "schnell_hoeren_original"
        val play = hasTestTag(original) and hasText("Original hören")
        val pause = hasTestTag(original) and hasText("Original pausieren")
        // The existing cue auto-plays once prepared. Wait for its settled Replay state,
        // then trigger a new real play from the learner's control, with no fake media seam.
        compose.waitUntil(50_000) { compose.onAllNodes(play).fetchSemanticsNodes().isNotEmpty() }
        compose.onNode(play).assertIsEnabled().assertIsDisplayed()
        compose.onNodeWithTag("schnell_hoeren_line").assertDoesNotExist()
        compose.onNodeWithTag("schnell_hoeren_consent_card").assertDoesNotExist()
        saveEvidence("redesign-publisher-ready", compose.onNode(play).captureToImage().asAndroidBitmap())
        compose.onNode(play).performClick()
        compose.waitUntil(8_000) { compose.onAllNodes(pause).fetchSemanticsNodes().isNotEmpty() }
        compose.onNode(pause).assertIsDisplayed()
        saveEvidence("redesign-publisher-playing", compose.onNode(pause).captureToImage().asAndroidBitmap())
        compose.waitUntil(12_000) { compose.onAllNodes(play).fetchSemanticsNodes().isNotEmpty() }
        compose.onNodeWithTag("schnell_hoeren_transcript_toggle").performScrollTo().performClick()
        await("schnell_hoeren_line")
        val line = compose.onNodeWithTag("schnell_hoeren_line").performScrollTo().assertIsDisplayed()
        saveEvidence("redesign-publisher-transcript", line.captureToImage().asAndroidBitmap())
        back()
        await("schnell_hoeren_title")
        back()
        await("heute_quick_tempo")
        compose.onNodeWithTag("nav_session").assertIsSelected()
    }

    @Test fun discoverSaveReopensTheSameCuratedSourceFromLibrary() {
        val id = "bpb-zahlen-fakten"
        val options = "explore_card_options_$id"
        val save = "explore_card_save_$id"
        await("nav_explore")
        compose.onNodeWithTag("nav_explore").performClick().assertIsSelected()
        await("explore_tab_MAGAZIN")
        compose.onNodeWithTag("explore_tab_MAGAZIN").performClick().assertIsSelected()
        compose.onNodeWithTag("explore_feed").performScrollToIndex(1)
        await(options)
        compose.onNodeWithTag(options).performScrollTo().assertIsDisplayed().performClick()
        await(save)
        // Confirm the menu's actual starting state, then check that it flips.
        compose.onNode(hasTestTag(save) and hasText("Für später merken")).assertIsDisplayed().performClick()
        compose.onNodeWithTag(options).performScrollTo().performClick()
        val unsave = hasTestTag(save) and hasText("Nicht mehr merken")
        compose.waitUntil(8_000) { compose.onAllNodes(unsave).fetchSemanticsNodes().isNotEmpty() }
        compose.onNode(unsave).assertIsDisplayed()
        capture("redesign-discovery-saved")
        back()
        compose.onNodeWithTag("nav_library").performClick().assertIsSelected()
        await("library_filter_1")
        compose.onNodeWithTag("library_filter_1").performClick().assertIsSelected()
        val source = "library_source_$id"
        await(source)
        compose.onNodeWithTag(source).assertIsDisplayed()
        capture("redesign-library-saved-source")
        compose.onNodeWithTag(source).performClick()
        await("explore_open_original")
        compose.onNodeWithTag("nav_explore").assertIsSelected()
        compose.onNodeWithTag("explore_study_title").assertIsDisplayed().assertTextContains("bpb · Zahlen und Fakten")
        compose.onNodeWithTag("explore_open_original").assertIsDisplayed()
        compose.onNodeWithTag("explore_study_web_preview").assertIsDisplayed()
        compose.onNodeWithTag("explore_study_web_content").assertDoesNotExist()
        // A route can already expose its Compose semantics while Android's
        // full-screen capture still shows the outgoing Bibliothek frame.
        val original = compose.onNodeWithTag("explore_open_original")
        saveEvidence("redesign-source-original-action", original.captureToImage().asAndroidBitmap())
        val automation = InstrumentationRegistry.getInstrumentation().uiAutomation
        compose.waitUntil(10_000) {
            fun containsOriginal(node: android.view.accessibility.AccessibilityNodeInfo?): Boolean {
                if (node == null) return false
                if (node.text?.toString() == "Original öffnen (extern)") return true
                return (0 until node.childCount).any { containsOriginal(node.getChild(it)) }
            }
            containsOriginal(automation.rootInActiveWindow)
        }
        android.os.SystemClock.sleep(700)
        capture("redesign-source-reopened")
    }

    @Test fun writingWorkspaceKeepsDraftWhenLearnerCancelsNextTask() {
        await("nav_studio")
        compose.onNodeWithTag("nav_studio").performClick().assertIsSelected()
        compose.onNodeWithTag("studio_tool_schreiben").performScrollTo().performClick()
        val format = "schreiben_filter_LESERBRIEF"
        compose.waitUntil(30_000) {
            runCatching { compose.onNodeWithTag(format).assertIsEnabled() }.isSuccess
        }
        compose.onNodeWithTag(format).performScrollTo().assertIsDisplayed()
        capture("redesign-writing-entry")
        compose.onNodeWithTag(format).performClick()
        await("schreiben_start")
        val briefing = compose.onNodeWithTag("schreiben_situation").assertIsDisplayed()
        saveEvidence("redesign-writing-brief", briefing.captureToImage().asAndroidBitmap())
        compose.onNodeWithTag("schreiben_start").performClick()
        await("schreiben_input")
        val draft = "Entwurf für die Prüfung der Schreiboberfläche."
        compose.onNodeWithTag("schreiben_input").performScrollTo().performTextInput(draft)
        compose.onNodeWithTag("schreiben_input").assertTextContains(draft)
        // Hide only the keyboard, not the activity; Next is a fixed action, not part of the scroller.
        compose.activityRule.scenario.onActivity { activity ->
            androidx.core.view.WindowInsetsControllerCompat(activity.window, activity.window.decorView)
                .hide(androidx.core.view.WindowInsetsCompat.Type.ime())
        }
        compose.onNodeWithTag("schreiben_next").assertIsDisplayed().performClick()
        await("schreiben_next_stay")
        val stay = compose.onNodeWithTag("schreiben_next_stay").assertIsDisplayed()
        saveEvidence("redesign-writing-discard-confirmation", stay.captureToImage().asAndroidBitmap())
        stay.performClick()
        val retained = compose.onNodeWithTag("schreiben_input").assertTextContains(draft).assertIsDisplayed()
        saveEvidence("redesign-writing-draft-preserved", retained.captureToImage().asAndroidBitmap())
    }

    @Test fun redesignedShellRetainsFocusAndTabReturn() {
        await("nav_session")
        await("heute_cover_headline")
        compose.onNodeWithTag("nav_session").assertIsSelected()
        compose.onNodeWithTag("start_session_btn").assertExists()
        capture("redesign-heute")
        compose.onNodeWithTag("nav_explore").performClick().assertIsSelected()
        await("explore_section_index")
        compose.onNodeWithTag("explore_search_toggle").assertIsDisplayed()
        capture("redesign-entdecken")
        compose.onNodeWithTag("nav_library").performClick().assertIsSelected()
        await("library_filter_0")
        capture("redesign-bibliothek")
        compose.onNodeWithTag("nav_studio").performClick().assertIsSelected()
        compose.onNodeWithTag("studio_start_speaking").performScrollTo().performClick()
        await("speak_back_btn")
        compose.onNodeWithTag("nav_studio").assertDoesNotExist()
        capture("redesign-sprechen")
        compose.onNodeWithTag("speak_bundestag_btn").performScrollTo().performClick()
        await("bundestag-text")
        capture("redesign-bundestag")
        back()
        await("speak_bundestag_btn")
        compose.onNodeWithTag("speak_lebenstage_btn").performScrollTo().performClick()
        await("lebenstag_provenance")
        capture("redesign-lebenstage")
        back()
        await("live_voice_toggle_btn")
        compose.onNodeWithTag("speak_back_btn").performScrollTo().performClick()
        await("nav_studio")
        compose.onNodeWithTag("nav_studio").assertIsSelected()
        compose.onNodeWithTag("nav_session").performClick().assertIsSelected()
        compose.onNodeWithTag("heute_action_profil").performClick()
        await("profile_numerals")
        compose.onNodeWithTag("nav_studio").assertIsSelected()
        capture("redesign-profil")
        back()
        await("heute_cover_headline")
        compose.onNodeWithTag("nav_session").assertIsSelected()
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

    @Test fun studioCoachProgressAndProfileReturnToPracticeRoot() {
        await("nav_studio")
        compose.onNodeWithTag("nav_studio").performClick().assertIsSelected()
        compose.onNodeWithTag("studio_tool_coach").performScrollTo().performClick()
        await("coach_back")
        compose.onNodeWithTag("coach_section_0").assertIsSelected()
        capture("redesign-coach-retrospective")
        compose.onNodeWithTag("coach_section_2").performClick().assertIsSelected()
        await("next_sessions_card")
        compose.onNodeWithTag("next_sessions_card").assertIsDisplayed()
        capture("redesign-coach-plan")
        back()
        await("studio_tool_coach")
        compose.onNodeWithTag("nav_studio").assertIsSelected()

        compose.onNodeWithTag("studio_tool_fortschritt").performScrollTo().performClick()
        await("fortschritt_back_btn")
        compose.onNodeWithTag("fortschritt_streak_numeral").assertExists()
        capture("redesign-progress")
        back()
        await("studio_tool_fortschritt")
        compose.onNodeWithTag("nav_studio").assertIsSelected()

        compose.onNodeWithTag("studio_tool_profile").performScrollTo().performClick()
        await("profile_numerals")
        capture("redesign-profile-from-studio")
        back()
        await("studio_tool_profile")
        compose.onNodeWithTag("nav_studio").assertIsSelected()
    }
}
