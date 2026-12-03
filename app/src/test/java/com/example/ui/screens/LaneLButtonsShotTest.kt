package com.example.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.performClick
import androidx.compose.ui.unit.dp
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.PlayArrow
import com.example.ui.NaturalnessCoachUiState
import com.example.ui.ds.DsButton
import com.example.ui.ds.DsButtonTone
import com.example.ui.ds.DsChip
import com.example.ui.ds.DsFab
import com.example.ui.ds.DsGhostAction
import com.example.ui.ds.DsGlowButton
import com.example.ui.ds.DsIconButton
import com.example.ui.ds.DsSegmentedControl
import com.example.ui.ds.DsToggle
import com.example.ui.ds.PaletteB
import com.example.ui.icons.AppIcon
import androidx.compose.ui.semantics.SemanticsActions
import androidx.compose.ui.test.SemanticsMatcher
import androidx.compose.ui.semantics.SemanticsProperties
import androidx.compose.ui.semantics.getOrNull
import androidx.compose.ui.test.performScrollTo
import androidx.compose.ui.test.performSemanticsAction
import com.example.ui.theme.GermanC1Theme
import com.example.ui.theme.LocalVibePalette
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode

/**
 * Lane L button-system proof (3 Dec 2026, Instinct): the DsButton family kit plus the
 * three surfaces the parent named - Heute cover, Sprechen, setup flow - at 390x844.
 * Same shot names render before (base commit) and after (redesign tip) so the two
 * artifact sets line up 1:1.
 */
@RunWith(RobolectricTestRunner::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(sdk = [35], qualifiers = "w390dp-h844dp-xxhdpi")
class LaneLButtonsShotTest : ScreenCoverageBase() {

    @Test
    fun buttonKit() {
        compose.setContent {
            GermanC1Theme {
                Column(
                    Modifier
                        .fillMaxSize()
                        .background(PaletteB.BgBase)
                        .verticalScroll(rememberScrollState())
                        .padding(24.dp),
                    verticalArrangement = Arrangement.spacedBy(16.dp)
                ) {
                    Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                        DsButton(text = "Weiter", onClick = {})
                        DsButton(text = "Weiter", onClick = {}, enabled = false)
                    }
                    Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                        DsButton(text = "Details", onClick = {}, tone = DsButtonTone.Secondary)
                        DsButton(text = "Details", onClick = {}, tone = DsButtonTone.Secondary, enabled = false)
                    }
                    Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                        DsButton(text = "Später", onClick = {}, tone = DsButtonTone.Chip)
                        DsButton(text = "Abbrechen", onClick = {}, tone = DsButtonTone.Text)
                    }
                    Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                        DsChip(text = "Lesen", selected = true, onClick = {})
                        DsChip(text = "Hören", selected = false, onClick = {})
                        DsChip(text = "Schreiben", selected = false, onClick = {}, enabled = false)
                    }
                    Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                        DsIconButton(icon = AppIcon.PLAY, contentDescription = "Abspielen", onClick = {}, tone = DsButtonTone.Primary)
                        DsIconButton(icon = AppIcon.SEARCH, contentDescription = "Suchen", onClick = {}, tone = DsButtonTone.Secondary)
                        DsIconButton(imageVector = Icons.Rounded.PlayArrow, contentDescription = "Aufnahme", onClick = {}, tone = DsButtonTone.Text)
                        DsIconButton(icon = AppIcon.SETTINGS, contentDescription = "Einstellungen", onClick = {}, enabled = false)
                    }
                    Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                        DsToggle(checked = true, onCheckedChange = {}, label = "Ton an")
                        DsToggle(checked = false, onCheckedChange = {})
                        DsToggle(checked = false, onCheckedChange = {}, enabled = false)
                    }
                    DsSegmentedControl(options = listOf("Woche", "Monat", "Jahr"), selectedIndex = 1, onSelect = {})
                    DsGlowButton(text = "Session starten", onClick = {})
                    DsGlowButton(text = "Session starten", onClick = {}, enabled = false)
                    DsGhostAction(text = "Zurück", onClick = {})
                    Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                        DsFab(icon = AppIcon.CONVERSATION, contentDescription = "Sprechen", onClick = {})
                        DsFab(icon = AppIcon.MISSION, contentDescription = "Hinzufügen", onClick = {}, enabled = false)
                    }
                }
            }
        }
        settle()
        shot("lane_l_buttons_kit")
    }

    @Test
    fun heuteCover() {
        compose.setContent {
            GermanC1Theme {
                Box(Modifier.fillMaxSize()) {
                    HeuteCover(
                        dateline = "Donnerstag, 3. Dezember",
                        headline = "Der Hafen erwacht vor der Stadt.",
                        standfirst = "Ein ruhiger Morgen in der Speicherstadt.",
                        actionLabel = "Heute starten",
                        onAction = {},
                        onOpenProfile = {},
                        onOpenCoach = {},
                        onOpenFortschritt = {}
                    )
                }
            }
        }
        settle()
        shot("lane_l_heute_cover")
    }

    @Test
    fun sprechen() = runTestBlock {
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
        shot("lane_l_sprechen")
    }

    /**
     * Day-mode A/B for the owner's decision (Main, 3 Dec 2026, 6:07 PM): the REAL
     * Register-Leiter screen (Tageslicht) with (A) the current cream/ink
     * DaylightPrimaryButton and (B) the new violet/blue DsCta on the same surface.
     * Uses the quiz state so a primary button sits above the fold.
     */
    private fun driveToQuizButton() {
        compose.setContent {
            GermanC1Theme {
                RegisterLeiterScreen(onBack = {})
            }
        }
        // Drive with the auto-advancing clock: under the frozen shot clock the
        // quizMode state change never recomposes, so no register-option nodes
        // ever exist (runs 47165795991 and 47171014526). RegisterLeiterScreenTest
        // proves this screen idles with auto-advance on; the clock is frozen
        // again before the shot for a deterministic frame.
        compose.mainClock.autoAdvance = true
        compose.waitForIdle()
        compose.onNodeWithTag("register-start-quiz").performScrollTo().performClick()
        compose.waitForIdle()
        val optionMatcher = SemanticsMatcher("register-option prefix") {
            (it.config.getOrNull(SemanticsProperties.TestTag) ?: "").startsWith("register-option-")
        }
        compose.onAllNodes(optionMatcher)[0].performScrollTo().performSemanticsAction(SemanticsActions.OnClick)
        compose.waitForIdle()
        compose.onNodeWithTag("register-next").assertExists()
        compose.mainClock.autoAdvance = false
        compose.mainClock.advanceTimeBy(700)
        compose.waitForIdle()
    }

    // One setContent per test (AndroidComposeTestRule rule), so A and B are two tests.
    @Test
    fun daylightButtonsA() {
        daylightPrimaryButtonABRenderer = null
        try {
            driveToQuizButton()
            shot("lane_l_daylight_buttons_A")
        } finally {
            daylightPrimaryButtonABRenderer = null
        }
    }

    @Test
    fun daylightButtonsB() {
        daylightPrimaryButtonABRenderer = { text, onClick, modifier, enabled, tag ->
            com.example.ui.ds.DsCta(text = text, onClick = onClick, modifier = modifier, enabled = enabled, tag = tag)
        }
        try {
            driveToQuizButton()
            shot("lane_l_daylight_buttons_B")
        } finally {
            daylightPrimaryButtonABRenderer = null
        }
    }

    @Test
    fun setupFlow() {
        val ids = listOf("MEDICINE", "ENGINEERING_AUTOMOTIVE", "FOOTBALL_COACHING", "LAW", "IT_SOFTWARE", "EDUCATION")
        val labels = listOf("Medizin", "Automobil", "Fußballtraining", "Recht", "IT", "Bildung")
        val options = ids.indices.map {
            LensOption(ids[it], labels[it], "", LensPhotoPool[it % LensPhotoPool.size])
        }
        compose.setContent {
            GermanC1Theme {
                var sel by remember { mutableStateOf(setOf("ENGINEERING_AUTOMOTIVE", "IT_SOFTWARE", "MEDICINE")) }
                var w by remember { mutableStateOf(mapOf("ENGINEERING_AUTOMOTIVE" to 90, "IT_SOFTWARE" to 55, "MEDICINE" to 15)) }
                PersonalisationFlow(
                    options = options,
                    selected = sel,
                    weights = w,
                    onToggle = { id -> sel = if (id in sel) sel - id else sel + id },
                    onWeight = { id, v -> w = w + (id to v) },
                    dayLines = listOf(
                        DayLine("08:10", "Lies: Neuer Takt im Elektroauto-Werk", "Lesen"),
                        DayLine("12:30", "Hör: Wie klingt ein Arztbrief?", "Hören"),
                        DayLine("19:00", "Sprich: Dein Training in 60 Sekunden", "Sprechen")
                    ),
                    onFinish = {},
                    openingPlace = "Hamburg · 06:40",
                    sentence = "Du lernst Deutsch für IT und Medizin, klar und professionell.",
                    payoff = { "Heute: 2 Lesetexte zu ${it.label}" }
                )
            }
        }
        compose.mainClock.advanceTimeBy(1500)
        compose.onNodeWithTag("flow_opening").assertExists()
        compose.onNodeWithTag("flow_start").performClick()
        compose.mainClock.advanceTimeBy(1500)
        compose.onNodeWithTag("objektiv_dial").assertExists()
        compose.onNodeWithTag("objektiv_done").performClick()
        compose.mainClock.advanceTimeBy(1500)
        compose.onNodeWithTag("flow_mix").assertExists()
        settle()
        shot("lane_l_setup_flow")
    }
}
