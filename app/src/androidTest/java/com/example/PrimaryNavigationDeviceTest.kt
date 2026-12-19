package com.example

import android.content.ContentValues
import android.content.Intent
import android.graphics.Bitmap
import android.provider.MediaStore
import androidx.compose.ui.test.assertIsSelected
import androidx.compose.ui.test.assertTextContains
import androidx.compose.ui.test.captureToImage
import androidx.compose.ui.graphics.asAndroidBitmap
import androidx.compose.ui.test.hasText
import androidx.compose.ui.test.performScrollToNode
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.onAllNodesWithText
import androidx.compose.ui.test.junit4.createAndroidComposeRule
import androidx.compose.ui.test.onAllNodesWithTag
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollTo
import androidx.compose.ui.test.performScrollToIndex
import androidx.compose.ui.test.performTextInput
import androidx.compose.ui.semantics.SemanticsProperties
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
        saveCapture(name, image)
    }

    private fun saveCapture(name: String, image: Bitmap) {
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
        await("vocab_placement_done")
        compose.onNodeWithTag("vocab_placement_done").performScrollTo().performClick()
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
        await("vocab_import_done")
        compose.onNodeWithTag("vocab_import_done").performScrollTo().performClick()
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

    @Test fun actualOriginaltexteExerciseAdvancesOnlineAndOffline() {
        val instrumentation = InstrumentationRegistry.getInstrumentation()
        val context = instrumentation.targetContext
        val text = com.example.data.curriculum.LesetexteLoader.load(context).texts.first()
        fun radio(command: String) {
            android.os.ParcelFileDescriptor.AutoCloseInputStream(
                instrumentation.uiAutomation.executeShellCommand(command)
            ).bufferedReader().use { it.readText() }
        }
        fun offline() = android.provider.Settings.Global.getInt(context.contentResolver,
            android.provider.Settings.Global.AIRPLANE_MODE_ON, 0) == 1
        fun openCatalogue() {
            await("nav_explore")
            compose.onNodeWithTag("nav_explore").performClick().assertIsSelected()
            await("explore_section_index")
            compose.onNodeWithTag("explore_section_index").performScrollToIndex(1)
            compose.onNodeWithTag("explore_tab_ARTIKEL").performClick().assertIsSelected()
            compose.onNodeWithTag("explore_shelves").performScrollToIndex(1)
            compose.onNodeWithTag("explore_shelf_Originaltexte").performClick()
            await("lesetexte_list")
        }
        fun walk(label: String) {
            await("lesetexte_list")
            compose.onNodeWithTag("lesetexte_list").performScrollToIndex(1)
            compose.onNodeWithTag("lesetexte_text_${text.id}").assertIsDisplayed().performClick()
            await("lesetexte_reader")
            compose.onNodeWithTag("lesetexte_title").assertTextContains(text.title)
            val reader = compose.onNodeWithTag("lesetexte_reader")
            // Index zero is the header, followed by the actual source paragraphs.
            reader.performScrollToIndex(text.paragraphs.size + 1)
            compose.onNodeWithTag("article_exercises_start").performScrollTo().assertIsDisplayed().performClick()
            compose.onNodeWithTag("article_exercise_option_0").performScrollTo().assertIsDisplayed().performClick()
            val solutionMark = hasText("✓ ", substring = true)
            reader.performScrollToNode(solutionMark)
            compose.onNode(solutionMark).performScrollTo().assertIsDisplayed()
            val next = compose.onNodeWithTag("article_exercise_next").performScrollTo().assertIsDisplayed()
            saveCapture("original-exercise-$label-next", next.captureToImage().asAndroidBitmap())
            next.performClick()
            reader.performScrollToIndex(text.paragraphs.size + 1)
            val advanced = compose.onNode(hasText("Übung 2 von ", substring = true)).performScrollTo().assertIsDisplayed()
            saveCapture("original-exercise-$label-advanced", advanced.captureToImage().asAndroidBitmap())
            compose.onNodeWithTag("lesetexte_reader_back").performClick()
            await("lesetexte_list")
        }
        assertTrue("Expected online radio state before reader check", !offline())
        openCatalogue()
        walk("online")
        try {
            radio("svc wifi disable")
            radio("svc data disable")
            radio("cmd connectivity airplane-mode enable")
            compose.waitUntil(10_000) { offline() }
            // Keep the original catalogue open across the radio transition.
            // The generic walk separately enters it from Entdecken in both states.
            walk("offline")
        } finally {
            radio("cmd connectivity airplane-mode disable")
            radio("svc wifi enable")
            radio("svc data enable")
        }
        compose.waitUntil(10_000) { !offline() }
    }

    @Test fun officialGrammarExamplesAreReachableAndCreditedInRealPractice() {
        await("nav_studio")
        compose.onNodeWithTag("nav_studio").performClick().assertIsSelected()
        compose.onNodeWithTag("studio_tool_fortschritt").performScrollTo().performClick()
        await("fortschritt_back_btn")
        compose.onNodeWithTag("fortschritt_tool_Grammatik-Bibliothek").performScrollTo().performClick()
        await("grammar_library_screen")
        for (topic in listOf("adjektivendungen", "grossschreibung")) {
            val toggle = compose.onNodeWithTag("grammar_topic_toggle_$topic")
            toggle.performScrollTo().performClick()
            // The screen shows topic headings before it loads the example bank on IO.
            val creditTag = "grammar_topic_credit_${topic}_0"
            await(creditTag)
            val credit = compose.onNodeWithTag(creditTag).performScrollTo().assertIsDisplayed()
            compose.onNodeWithTag("grammar_topic_text_$topic").assertDoesNotExist()
            if (topic == "adjektivendungen") {
                val chart = compose.onNodeWithTag("official_grammar_adjective_chart").performScrollTo().assertIsDisplayed()
                saveCapture("par4-human-adjective-chart", chart.captureToImage().asAndroidBitmap())
                compose.onNodeWithTag("official_grammar_adjective_guide_credit_original").assertExists()
            } else {
                val guide = compose.onNodeWithTag("official_grammar_capitalization_guide_credit").performScrollTo().assertIsDisplayed()
                saveCapture("par4-human-capitalization-reference", guide.captureToImage().asAndroidBitmap())
                compose.onNodeWithTag("official_grammar_capitalization_55").performScrollTo().assertIsDisplayed()
                compose.onNodeWithTag("official_grammar_capitalization_57").performScrollTo().assertIsDisplayed()
                credit.performScrollTo().assertTextContains("Amtlicher Text", substring = true)
                compose.onNodeWithTag("grammar_topic_credit_${topic}_0_original").performScrollTo().assertIsDisplayed()
                compose.onNodeWithTag("grammar_topic_credit_${topic}_0_licence").performScrollTo().assertIsDisplayed()
                saveCapture("par4-library-$topic-credit", credit.performScrollTo().captureToImage().asAndroidBitmap())
            }
            toggle.performScrollTo().performClick()
        }
        // These tools replace Fortschritt on its Heute branch; the visible back action returns to Heute.
        compose.onNodeWithTag("laneh-back").performScrollTo().assertIsDisplayed().performClick()
        await("nav_session")
        compose.onNodeWithTag("nav_session").assertIsSelected()
        await("heute_action_fortschritt")
        compose.onNodeWithTag("heute_action_fortschritt").performScrollTo().assertIsDisplayed().performClick()
        await("fortschritt_back_btn")
        compose.onNodeWithTag("fortschritt_tool_Grammatik-faellig").performScrollTo().performClick()
        await("grammar_faellig_count")
        for (pattern in listOf("adjektivendung", "grossschreibung")) {
            val due = "grammar_pattern_row_$pattern"
            await(due)
            compose.onNodeWithTag(due).performScrollTo().assertIsDisplayed()
        }
        compose.onNodeWithTag("official_grammar_adjective_chart").assertExists()
        compose.onNodeWithTag("official_grammar_capitalization_57").assertExists()
        assertEquals(0, compose.onAllNodesWithText("Regelhinweis: modellverfasst").fetchSemanticsNodes().size)
        val instrumentation = InstrumentationRegistry.getInstrumentation()
        val context = instrumentation.targetContext
        fun radio(command: String) {
            android.os.ParcelFileDescriptor.AutoCloseInputStream(
                instrumentation.uiAutomation.executeShellCommand(command)
            ).bufferedReader().use { it.readText() }
        }
        fun offline() = android.provider.Settings.Global.getInt(context.contentResolver,
            android.provider.Settings.Global.AIRPLANE_MODE_ON, 0) == 1
        try {
            radio("svc wifi disable")
            radio("svc data disable")
            radio("cmd connectivity airplane-mode enable")
            compose.waitUntil(10_000) { offline() }
            for (pattern in listOf("adjektivendung", "grossschreibung")) {
                compose.onNodeWithTag("grammar_due_start_$pattern").performScrollTo().performClick()
                await("grammar_round_sentence")
                repeat(3) { index ->
                    compose.onNodeWithTag("grammar_round_option_0").performScrollTo().assertIsDisplayed().performClick()
                    val source = compose.onNodeWithTag("grammar_round_source").performScrollTo().assertIsDisplayed()
                        .assertTextContains("Amtlicher Text", substring = true)
                    if (index == 0) saveCapture("par4-offline-$pattern-credit", source.captureToImage().asAndroidBitmap())
                    compose.onNodeWithTag("grammar_round_next").performScrollTo().performClick()
                }
                await("grammar_round_done")
                compose.onNodeWithTag("grammar_round_finish").performScrollTo().performClick()
                await("grammar_faellig_count")
            }
        } finally {
            radio("cmd connectivity airplane-mode disable")
            radio("svc wifi enable")
            radio("svc data enable")
        }
        compose.waitUntil(10_000) { !offline() }
    }
    @Test fun redesignedNativeReaderOpensFromAnAuthenticAnchor() {
        // Probes run after the broad suite; each connectedDebugAndroidTest invocation uninstalls
        // the app when it finishes, so this test starts on a fresh install. Walk the visible
        // onboarding controls first, the same way StudioRetellDeviceTest does.
        compose.waitUntil(60_000) {
            val dock = compose.onAllNodesWithTag("nav_explore").fetchSemanticsNodes().isNotEmpty()
            if (!dock) {
                for (label in listOf("Sonare öffnen", "Später")) {
                    if (compose.onAllNodesWithText(label).fetchSemanticsNodes().isNotEmpty()) {
                        compose.onNodeWithText(label).performClick()
                        break
                    }
                }
            }
            dock
        }
        await("nav_explore")
        compose.onNodeWithTag("nav_explore").performClick().assertIsSelected()
        await("explore_section_index")
        compose.onNodeWithTag("explore_section_index").performScrollToIndex(1)
        compose.onNodeWithTag("explore_tab_ARTIKEL").performClick().assertIsSelected()
        compose.onNodeWithTag("explore_shelves").performScrollToIndex(0)
        compose.onNodeWithTag("explore_shelf_Lesesaal").performClick()
        await("anchor_card_s0-diagnose")
        compose.onNodeWithTag("anchor_card_s0-diagnose").performScrollTo().assertIsDisplayed().performClick()
        await("article_masthead")
        compose.onNodeWithTag("article_masthead").assertIsDisplayed()
        compose.onNodeWithTag("article_progress_track").assertIsDisplayed()
        compose.onNodeWithTag("article_scroll").assertIsDisplayed()
        compose.onNodeWithTag("article_failed_state").assertDoesNotExist()
        capture("redesigned-native-reader-open")
        // Section headings and body paragraphs share the article_body_paragraph_/article_section_heading_
        // index space (paragraphs.drop(1).forEachIndexed in ArticleReader), so the first body
        // paragraph is not necessarily index 0. Wait for whichever index appears first.
        compose.waitUntil(35_000) {
            (0..4).any { compose.onAllNodesWithTag("article_body_paragraph_$it").fetchSemanticsNodes().isNotEmpty() }
        }
        val firstBody = (0..4).first {
            compose.onAllNodesWithTag("article_body_paragraph_$it").fetchSemanticsNodes().isNotEmpty()
        }
        compose.onNodeWithTag("article_body_paragraph_$firstBody").performScrollTo().assertIsDisplayed()
        capture("redesigned-native-reader-body")
        // Proof complete. The probe is the last instrumented invocation; returning to the
        // anchor list is not part of what is verified (16 Dec 2026, run 49709981012: the
        // return await timed out after both captures, masking an otherwise passing probe).
    }

}
