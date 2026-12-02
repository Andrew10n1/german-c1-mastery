package com.example.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.ui.Modifier
import androidx.compose.ui.semantics.SemanticsActions
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.onNodeWithTag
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

    protected fun checkUeben(tag: String) = runTestBlock {
        val opened = mutableListOf<String>()
        compose.setContent {
            GermanC1Theme {
                Box(Modifier.fillMaxSize().background(LocalVibePalette.current.canvasBg)) {
                    UebenHubScreen(
                        onSpontaneousSpeaking = { opened.add("speak") },
                        onListening = { opened.add("listen") },
                        onReading = { opened.add("read") },
                        onWriting = { opened.add("write") },
                        onGrammar = { opened.add("grammar") },
                        onDialogue = { opened.add("dialogue") },
                        onStartDrill = { opened.add("drill") },
                        onBack = {},
                        onQuizAnswer = { _, _ -> },
                        onCheckpointAnswer = { _, _, _ -> }
                    )
                }
            }
        }
        settle()
        compose.onNodeWithText("Wähle deinen Fokus").assertIsDisplayed()
        compose.onNodeWithTag("uben_spontaneous_speaking").assertIsDisplayed()
        shot("redesign_ueben_$tag")
        compose.onNodeWithTag("uben_listening").performSemanticsAction(SemanticsActions.OnClick)
        compose.onNodeWithTag("uben_spontaneous_speaking").performSemanticsAction(SemanticsActions.OnClick)
        compose.runOnIdle { assertEquals(listOf("listen", "speak"), opened) }
    }

    protected fun checkCoach(tag: String) = runTestBlock {
        compose.setContent {
            GermanC1Theme {
                Box(Modifier.fillMaxSize().background(LocalVibePalette.current.canvasBg)) {
                    CoachHubScreen()
                }
            }
        }
        settle()
        compose.onNodeWithText("Dein nächster Schritt.").assertIsDisplayed()
        shot("redesign_coach_$tag")
        compose.onNodeWithTag("coach_section_1").performSemanticsAction(SemanticsActions.OnClick)
        settle()
        shot("redesign_coach_lernprofil_$tag")
    }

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
        // 2 Dec 2026 (profile archive reveal): library areas sit behind the
        // archive toggle; expand it first.
        compose.onNodeWithTag("archive_library_toggle").performSemanticsAction(SemanticsActions.OnClick)
        settle()
        // Library tile callback semantics: the tile is one clickable node carrying its label.
        compose.onNodeWithText("Wiederholung").performSemanticsAction(SemanticsActions.OnClick)
        compose.runOnIdle { assertEquals(listOf("Wiederholung"), opened) }
    }
}

@RunWith(RobolectricTestRunner::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(sdk = [35], qualifiers = "w390dp-h844dp-xxhdpi")
class ScreenCoverageShotTest : ScreenCoverageBase() {
    @Test fun fortschritt() = checkFortschritt("390")
    @Test fun profile() = checkProfile("390")
    @Test fun ueben() = checkUeben("390")
    @Test fun coach() = checkCoach("390")
}

@RunWith(RobolectricTestRunner::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(sdk = [35], qualifiers = "w320dp-h640dp-xxhdpi")
class ScreenCoverageNarrowShotTest : ScreenCoverageBase() {
    @Test fun fortschrittNarrow() = checkFortschritt("narrow_320")
    @Test fun profileNarrow() = checkProfile("narrow_320")
    @Test fun uebenNarrow() = checkUeben("narrow_320")
    @Test fun coachNarrow() = checkCoach("narrow_320")
}

@RunWith(RobolectricTestRunner::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(sdk = [35], qualifiers = "w840dp-h1000dp-xxhdpi")
class ScreenCoverageWideShotTest : ScreenCoverageBase() {
    @Test fun fortschrittWide() = checkFortschritt("wide_840")
    @Test fun profileWide() = checkProfile("wide_840")
    @Test fun uebenWide() = checkUeben("wide_840")
    @Test fun coachWide() = checkCoach("wide_840")
}
