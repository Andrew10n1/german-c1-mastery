package com.example.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.ui.Modifier
import androidx.compose.ui.semantics.SemanticsActions
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performSemanticsAction
import com.example.domain.engine.toProficiencyProfile
import com.example.domain.model.ContextTrack
import com.example.ui.theme.GermanC1Theme
import com.example.ui.theme.LocalVibePalette
import org.junit.Assert.assertEquals
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode

/**
 * Real-state coverage for Fortschritt and Profil (26 Nov 2026, Instinct).
 * ScreenCoverageShotTest (390dp) and ScreenCoverageNarrowShotTest (320dp).
 * Sprechen and Entdecken are not covered here: their entry points need live voice
 * controllers / view-model state that these tests do not build.
 */
abstract class ScreenCoverageBase : RealContentBase() {

    protected fun checkFortschritt(tag: String) = runTestBlock {
        val state = realState(returning = true)
        compose.setContent {
            GermanC1Theme {
                Box(Modifier.fillMaxSize().background(LocalVibePalette.current.canvasBg)) {
                    FortschrittScreen(
                        proficiencyProfile = state.toProficiencyProfile(),
                        streakDays = state.streakDays
                    )
                }
            }
        }
        settle()
        compose.onNodeWithText("Wo du gerade stehst.").assertIsDisplayed()
        shot("redesign_fortschritt_real_$tag")
    }

    protected fun checkProfile(tag: String) = runTestBlock {
        val opened = mutableListOf<String>()
        compose.setContent {
            GermanC1Theme {
                Box(Modifier.fillMaxSize().background(LocalVibePalette.current.canvasBg)) {
                    ProfileScreen(
                        dailyGoalMinutes = 30,
                        selectedTrack = ContextTrack.GENERAL,
                        isAutoRotateTrack = true,
                        selectedInterests = emptySet(),
                        learnerProfile = "",
                        learnerDataDeletionError = null,
                        pendingOfflineAssessmentCount = 0,
                        offlineAssessmentQueueError = null,
                        onSelectGoal = {},
                        onSelectTrack = {},
                        onOpenLibraryArea = { opened.add(it) },
                        onToggleInterest = {},
                        onSaveLearnerProfile = {},
                        onRetryOfflineAssessments = {},
                        onDeleteAllLearnerData = {}
                    )
                }
            }
        }
        settle()
        compose.onNodeWithText("Dein Profil.").assertIsDisplayed()
        shot("redesign_profile_real_$tag")
        // Library tile callback semantics: the tile is one clickable node carrying its label.
        compose.onNodeWithText("Verlauf").performSemanticsAction(SemanticsActions.OnClick)
        compose.runOnIdle { assertEquals(listOf("Verlauf"), opened) }
    }
}

@RunWith(RobolectricTestRunner::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(sdk = [35], qualifiers = "w390dp-h844dp-xxhdpi")
class ScreenCoverageShotTest : ScreenCoverageBase() {
    @Test fun fortschritt() = checkFortschritt("390")
    @Test fun profile() = checkProfile("390")
}

@RunWith(RobolectricTestRunner::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(sdk = [35], qualifiers = "w320dp-h640dp-xxhdpi")
class ScreenCoverageNarrowShotTest : ScreenCoverageBase() {
    @Test fun fortschrittNarrow() = checkFortschritt("narrow_320")
    @Test fun profileNarrow() = checkProfile("narrow_320")
}
