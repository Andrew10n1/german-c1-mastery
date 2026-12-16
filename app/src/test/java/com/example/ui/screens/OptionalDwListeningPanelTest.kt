package com.example.ui.screens

import android.content.ActivityNotFoundException
import androidx.activity.ComponentActivity
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalUriHandler
import androidx.compose.ui.platform.UriHandler
import androidx.compose.ui.test.assertIsSelected
import androidx.compose.ui.test.junit4.createAndroidComposeRule
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollTo
import androidx.compose.ui.test.performScrollToIndex
import androidx.compose.ui.test.performScrollToKey
import androidx.lifecycle.Lifecycle
import androidx.room.Room
import com.example.SonareRobolectricTestRunner
import com.example.data.local.AppDatabase
import com.example.data.local.LearningObservationEntity
import com.example.ui.ExploreUiState
import com.example.ui.theme.GermanC1Theme
import kotlinx.coroutines.runBlocking
import org.junit.Assert.assertEquals
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.annotation.Config

@RunWith(SonareRobolectricTestRunner::class)
@Config(sdk = [35], qualifiers = "w390dp-h844dp-xxhdpi")
class OptionalDwListeningPanelTest {
    @get:Rule val compose = createAndroidComposeRule<ComponentActivity>()

    @Test fun linksStayOptionalAndThePodcastsTabAndEvidenceSurviveReturn() {
        val context = compose.activity.applicationContext
        val db = Room.inMemoryDatabaseBuilder(context, AppDatabase::class.java).allowMainThreadQueries().build()
        val dao = db.diagnosticDao()
        val lessonEvidence = LearningObservationEntity(
            observationId = "current-lesson:answer", sessionId = "current-lesson", taskType = "LOCAL_EXERCISE",
            itemVersion = "test-v1", pillarId = null, scorePercent = 75, dimensionsJson = "{}",
            rawEvidenceJson = "{}", evaluatorVersion = "test-fixture", confidence = 1f, isValid = true,
            validityReason = null, promptId = "current-task", recordingUri = null, createdAt = 100L, skillId = "listening"
        )
        val requests = mutableListOf<String>()
        val opts = ExploreUiState(completedUrls = setOf("https://example.org/already-completed"))
        var saveClicks = 0
        var completeClicks = 0
        val browser = object : UriHandler { override fun openUri(uri: String) { requests.add(uri) } }
        try {
            runBlocking { dao.upsertLearningObservation(lessonEvidence) }
            compose.mainClock.autoAdvance = false
            compose.setContent {
                GermanC1Theme {
                    CompositionLocalProvider(LocalUriHandler provides browser) {
                        ExploreScreen(state = opts, interestTopics = emptySet(), onRefresh = {},
                            onToggleSave = { saveClicks++ }, isSaved = { false }, onToggleCompleted = { completeClicks++ })
                    }
                }
            }
            fun settle() { compose.mainClock.advanceTimeBy(1400); compose.waitForIdle() }
            fun click(tag: String) { compose.onNodeWithTag(tag).performScrollTo().performClick(); settle() }
            settle()
            compose.onNodeWithTag("explore_dw_panel").assertDoesNotExist()
            compose.onNodeWithTag("explore_section_index").performScrollToKey("tab:PODCASTS")
            compose.onNodeWithTag("explore_tab_PODCASTS").performClick()
            settle()
            fun scrollToPanel() { compose.onNodeWithTag("explore_feed").performScrollToKey("optional_dw_listening"); settle() }
            scrollToPanel()
            compose.onNodeWithTag("explore_dw_taxi_lesson").assertDoesNotExist()
            assertEquals(emptyList<String>(), requests)
            click("explore_dw_toggle")
            click("explore_dw_taxi_lesson")
            // Model the Activity stopping while the external browser is foregrounded and returning.
            compose.activityRule.scenario.moveToState(Lifecycle.State.CREATED)
            compose.activityRule.scenario.moveToState(Lifecycle.State.RESUMED)
            settle()
            compose.onNodeWithTag("explore_feed").performScrollToIndex(0)
            settle()
            compose.onNodeWithTag("explore_tab_PODCASTS").assertIsSelected()
            scrollToPanel()
            compose.onNodeWithTag("explore_dw_taxi_lesson").assertExists()
            click("explore_dw_taxi_task")
            click("explore_dw_family_lesson")
            click("explore_dw_family_task")
            click("explore_dw_answers")
            assertEquals(listOf(
                "https://learngerman.dw.com/de/als-taxifahrer-unterwegs/l-49623623",
                "https://static.dw.com/downloads/79459563/alltagsdeutsch-2026-10-06-als-taxifahrer-unterwegs-aufgaben.pdf",
                "https://learngerman.dw.com/de/wer-%C3%BCbernimmt-den-familienbetrieb/l-18902578",
                "https://static.dw.com/downloads/79435535/alltagsdeutsch-2026-09-22-wer-uebernimmt-den-familienbetrieb-aufgaben.pdf",
                "https://learngerman.dw.com/de/alltagsdeutsch-l%C3%B6sungen-2026/a-75361328"
            ), requests)
            assertEquals(0, saveClicks)
            assertEquals(0, completeClicks)
            assertEquals(listOf(lessonEvidence), runBlocking { dao.getRecentLearningObservations(10) })
        } finally {
            db.close()
        }
    }

    @Test fun missingBrowserDoesNotCloseThePanel() {
        compose.setContent {
            GermanC1Theme {
                Column(Modifier.verticalScroll(rememberScrollState())) {
                    OptionalDwListeningPanel { throw ActivityNotFoundException() }
                }
            }
        }
        compose.onNodeWithTag("explore_dw_toggle").performScrollTo().performClick()
        compose.onNodeWithTag("explore_dw_taxi_lesson").performScrollTo().performClick()
        compose.onNodeWithTag("explore_dw_link_error").performScrollTo().assertExists()
        compose.onNodeWithTag("explore_dw_taxi_lesson").assertExists()
    }
}
