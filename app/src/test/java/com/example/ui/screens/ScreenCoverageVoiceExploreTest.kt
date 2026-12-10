package com.example.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.ui.Modifier
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollTo
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import com.example.data.resource.GermanLearningResource
import com.example.data.resource.GermanResourceFormat
import com.example.data.resource.ResourceDiscoveryReport
import com.example.ui.ExploreUiState
import com.example.ui.NaturalnessCoachUiState
import com.example.ui.theme.GermanC1Theme
import com.example.ui.theme.LocalVibePalette
import org.junit.Test
import org.junit.runner.RunWith
import com.example.SonareRobolectricTestRunner
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode

/**
 * Real-state coverage for Sprechen and Entdecken (26 Nov 2026, Instinct),
 * closing the gap the worker flagged: SpeakHomeScreen needs only
 * NaturalnessCoachUiState.Idle (the voice controllers are remembered lazily
 * and safe under Robolectric, as in the SessionPlayerScreen renders), and
 * ExploreScreen takes a plain ExploreUiState fixture (same pattern as
 * ExploreTabsShotTest).
 */
@RunWith(SonareRobolectricTestRunner::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(sdk = [35], qualifiers = "w390dp-h844dp-xxhdpi")
class ScreenCoverageVoiceExploreTest : RealContentBase() {

    @Test fun sprechenRealState() = runTestBlock {
        val state = realState(returning = true)
        compose.setContent {
            GermanC1Theme {
                Box(Modifier.fillMaxSize().background(LocalVibePalette.current.canvasBg)) {
                    SpeakHomeScreen(
                        controlState = state,
                        naturalnessState = NaturalnessCoachUiState.Idle,
                        onCoachNaturalness = { _, _ -> },
                        onSaveCorrection = { _, _ -> },
                        onResetCoach = {}
                    )
                }
            }
        }
        settle()
        // 2 Dec 2026 (redesign): Szenarien + the coach sit behind the
        // collapsed "Mehr Uebungen" toggle - expand it first.
        // 3 Dec 2026 (Instinct, lane I): performScrollTo's animated scroll never settles
        // under the hand-stepped clock; the toggle click needs no viewport, and the
        // verticalScroll page composes every child, so existence is the assertion.
        expandToggleUntilExists("speak_more_btn", androidx.compose.ui.test.hasText("Szenarien", substring = true), "Szenarien section")
        compose.onNodeWithText("Szenarien", substring = true).assertExists()
        shot("redesign_sprechen_real_390")
    }

    @Test fun sprechenHatKeinTextfeld() = runTestBlock {
        // §06 (29 Nov 2026, UNRUN — no JDK/SDK in this workspace; Codemagic/CI
        // is the arbiter): the speaking experience has no text field and no
        // answer button — the coach and discussion cards take spoken turns
        // only. The back-action assertion needs the nav-design lane's
        // DsBackAction (DesignSystem.kt) to have landed first.
        val state = realState(returning = true)
        compose.setContent {
            GermanC1Theme {
                Box(Modifier.fillMaxSize().background(LocalVibePalette.current.canvasBg)) {
                    SpeakHomeScreen(
                        controlState = state,
                        naturalnessState = NaturalnessCoachUiState.Idle,
                        onCoachNaturalness = { _, _ -> },
                        onSaveCorrection = { _, _ -> },
                        onResetCoach = {}
                    )
                }
            }
        }
        settle()
        compose.onNodeWithText("Dein Satz auf Deutsch").assertDoesNotExist()
        compose.onNodeWithText("Dein Beitrag zur Diskussion").assertDoesNotExist()
        compose.onNodeWithText("Deine Reaktion auf Deutsch").assertDoesNotExist()
        compose.onNodeWithText("Deine Vermittlung für den Adressaten").assertDoesNotExist()
        // 2 Dec 2026 (redesign): the coach sits behind the collapsed
        // "Mehr Uebungen" toggle - expand it, then check it is there.
        // 3 Dec 2026 (Instinct, lane I): this test hung the pilot-b shard for 39
        // minutes (run 47021791629) because performScrollTo's animated scroll never
        // settles under the frozen clock. Semantics click + retry pump instead; the
        // verticalScroll page composes all children, so existence assertions suffice
        // for below-the-fold content. The back action sits at the top and stays
        // assertIsDisplayed.
        expandToggleUntilExists("speak_more_btn", androidx.compose.ui.test.hasText("Natürlichkeits-Coach", substring = true), "Natürlichkeits-Coach")
        compose.onNodeWithText("Natürlichkeits-Coach", substring = true).assertExists()
        compose.onNodeWithTag("speak_back_btn").assertIsDisplayed()
    }

    @Test fun entdeckenRealState() = runTestBlock {
        val state = ExploreUiState(
            report = ResourceDiscoveryReport(
                resources = listOf(
                    GermanLearningResource(
                        id = "a1", title = "Offener Artikel", sourceName = "Süddeutsche Zeitung",
                        url = "https://example.org/a1", format = GermanResourceFormat.ARTICLE,
                        summaryDe = "Hintergrund und Einordnung zum Thema des Tages.", publishedAt = null,
                        relatedSkills = emptySet(), accessNoteDe = ""
                    )
                ),
                feedFailures = emptyList()
            )
        )
        compose.setContent {
            GermanC1Theme {
                Box(Modifier.fillMaxSize().background(LocalVibePalette.current.canvasBg)) {
                    ExploreScreen(
                        state = state, interestTopics = emptySet(), onRefresh = {},
                        onToggleSave = {}, isSaved = { false }
                    )
                }
            }
        }
        settle()
        compose.onNodeWithText("Offener Artikel", substring = true).assertIsDisplayed()
        shot("redesign_entdecken_real_390")
    }
}
