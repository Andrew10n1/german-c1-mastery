package com.example.ui.screens

import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.ui.test.assertDoesNotExist
import androidx.compose.ui.test.assertExists
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollTo
import androidx.test.ext.junit.runners.AndroidJUnit4
import com.example.domain.model.ContextTrack
import com.example.ui.theme.GermanC1Theme
import com.example.ui.theme.LocalReducedMotion
import org.junit.Rule
import org.junit.Test
import org.junit.Assert.assertTrue
import org.junit.runner.RunWith
import org.robolectric.annotation.Config

/**
 * Robolectric interaction tests for the §09 progressively revealed
 * archive (29 Nov 2026, move 11). Pattern follows
 * `AiTrainingInteractionTest`: `createComposeRule`, content inside
 * `GermanC1Theme`. The content runs under reduced motion so Fux's
 * typing loop never launches (see `MascotTypingTest`) — the reveal
 * behaviour has no motion of its own, so this changes nothing under
 * test. Assertions are on composition (`assertExists` /
 * `assertDoesNotExist`): a collapsed section is not composed at all,
 * not merely off-screen.
 *
 * UNRUN — no JDK/SDK/device in this environment; run on desktop/CI.
 */
@RunWith(AndroidJUnit4::class)
@Config(sdk = [34])
class ProfileArchiveRevealTest {

    @get:Rule
    val compose = createComposeRule()

    private fun setProfile(
        pendingOfflineAssessmentCount: Int = 0,
        offlineAssessmentQueueError: String? = null,
        onOpenProgress: () -> Unit = {},
    ) {
        compose.setContent {
            CompositionLocalProvider(LocalReducedMotion provides true) {
                GermanC1Theme {
                    ProfileScreen(
                        dailyGoalMinutes = 20,
                        selectedTrack = ContextTrack.GENERAL,
                        isAutoRotateTrack = true,
                        selectedInterests = emptySet(),
                        learnerProfile = "",
                        onOpenProgress = onOpenProgress,
                        learnerDataDeletionError = null,
                        pendingOfflineAssessmentCount = pendingOfflineAssessmentCount,
                        offlineAssessmentQueueError = offlineAssessmentQueueError,
                        onSelectGoal = {},
                        onSelectTrack = {},
                        onToggleInterest = {},
                        onSaveLearnerProfile = {},
                        onRetryOfflineAssessments = {},
                        onDeleteAllLearnerData = {},
                    )
                }
            }
        }
    }

    @Test
    fun archive_opensWithSavedWords_libraryAndSettingsCollapsed() {
        setProfile()

        // The archive opens with the journey + the saved words: the
        // Wortschatz section is composed, and Fux keeps the empty list
        // company (mascot lane's placement, merged here).
        compose.onNodeWithText("Mein Wortschatz").assertExists()
        compose.onNodeWithTag("mascot_typing").assertExists()
        // The collection and the settings start closed: their rows and
        // controls are not composed at all — only the headers show.
        compose.onNodeWithText("Meine Bibliothek").assertExists()
        compose.onNodeWithText("Verlauf").assertDoesNotExist()
        compose.onNodeWithText("Einstellungen").assertExists()
        compose.onNodeWithText("Gemini API").assertDoesNotExist()
        compose.onNodeWithText("Dein Stil").assertDoesNotExist()
    }

    @Test
    fun profileProgressLinkOpensTheCentralProgressSurface() {
        var opened = false
        setProfile(onOpenProgress = { opened = true })

        compose.onNodeWithTag("profile_open_progress_btn")
            .performScrollTo()
            .performClick()
        compose.runOnIdle { assertTrue(opened) }
    }

    @Test
    fun archive_libraryToggleRevealsCollection() {
        setProfile()

        compose.onNodeWithTag("archive_library_toggle")
            .performScrollTo().performClick()
        compose.onNodeWithText("Verlauf").assertExists()
        compose.onNodeWithText("Meine Notizen").assertExists()
        compose.onNodeWithText("Wiederholung").assertExists()

        compose.onNodeWithTag("archive_library_toggle")
            .performScrollTo().performClick()
        compose.onNodeWithText("Verlauf").assertDoesNotExist()
    }

    @Test
    fun archive_settingsToggleRevealsSettings() {
        setProfile()

        compose.onNodeWithTag("archive_settings_toggle")
            .performScrollTo().performClick()
        compose.onNodeWithText("Gemini API").assertExists()
        compose.onNodeWithText("Dein Stil").assertExists()
        compose.onNodeWithText("Deine Interessen").assertExists()

        compose.onNodeWithTag("archive_settings_toggle")
            .performScrollTo().performClick()
        compose.onNodeWithText("Gemini API").assertDoesNotExist()
    }

    @Test
    fun archive_pendingAssessmentsStayVisibleWhileSettingsCollapsed() {
        setProfile(pendingOfflineAssessmentCount = 1)

        // The alert is not a setting: it stays composed above the
        // closed Einstellungen, while the settings themselves stay shut.
        compose.onNodeWithText("Ausstehende KI-Bewertungen").assertExists()
        compose.onNodeWithText("Bewertungen erneut versuchen").assertExists()
        compose.onNodeWithText("Gemini API").assertDoesNotExist()
    }
}
