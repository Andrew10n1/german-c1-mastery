package com.example.ui.screens

import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.test.assertTextContains
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.performClick
import com.example.ui.theme.GermanC1Theme
import org.junit.Assert.assertEquals
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode

/**
 * Das Objektiv picker (3 Dec 2026, Instinct, lane I). Render + behaviour: tapping the lens
 * adds and removes the focused option, the list fallback shows the same options.
 */
@RunWith(RobolectricTestRunner::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(sdk = [35], qualifiers = "w390dp-h844dp-xxhdpi")
class ObjektivShotTest : BeatShotTestBase() {

    private val ids = listOf("MEDICINE", "ENGINEERING_AUTOMOTIVE", "FOOTBALL_COACHING", "LAW", "IT_SOFTWARE", "EDUCATION")
    private val labels = listOf("Medizin", "Automobil", "Fußballtraining", "Recht", "IT", "Bildung")
    private val options = ids.indices.map {
        LensOption(ids[it], labels[it], "", LensPhotoPool[it % LensPhotoPool.size])
    }

    private fun show(initial: Set<String>, chosen: (Set<String>) -> Unit = {}) {
        compose.setContent {
            GermanC1Theme {
                var sel by remember { mutableStateOf(initial) }
                ObjektivPicker(
                    kicker = "Dein Feld",
                    headline = "Drehe, bis es passt.",
                    options = options,
                    selected = sel,
                    onToggle = { id ->
                        sel = if (id in sel) sel - id else sel + id
                        chosen(sel)
                    },
                    onDone = {}
                )
            }
        }
    }

    @Test
    fun objektivPhone() {
        show(setOf("ENGINEERING_AUTOMOTIVE", "IT_SOFTWARE"))
        compose.waitForIdle()
        compose.onNodeWithTag("objektiv_dial").assertExists()
        shot("objektiv_phone")
    }

    @Test
    fun objektivListFallback() {
        show(setOf("LAW"))
        compose.onNodeWithTag("objektiv_list_toggle").performClick()
        compose.mainClock.advanceTimeBy(500)
        compose.waitForIdle()
        compose.onNodeWithTag("objektiv_list").assertExists()
        shot("objektiv_list")
    }

    @Test
    fun tapLensTogglesFocusedOption() {
        var last: Set<String> = emptySet()
        show(emptySet()) { last = it }
        compose.onNodeWithTag("objektiv_primary").assertTextContains("Medizin hinzufügen")
        compose.onNodeWithTag("objektiv_lens").performClick()
        compose.mainClock.advanceTimeBy(500)
        assertEquals(setOf("MEDICINE"), last)
        compose.onNodeWithTag("objektiv_primary").assertTextContains("Medizin entfernen")
        compose.onNodeWithTag("objektiv_primary").performClick()
        compose.mainClock.advanceTimeBy(500)
        assertEquals(emptySet<String>(), last)
    }

    @Test
    fun flowAllStages() {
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
                    sentence = personalSentence(listOf("IT", "Medizin"), listOf("Technologie"), "klar und professionell"),
                    payoff = { "Heute: 2 Lesetexte zu ${it.label}" }
                )
            }
        }
        compose.mainClock.advanceTimeBy(1500)
        compose.onNodeWithTag("flow_opening").assertExists()
        shot("flow_1_opening")
        compose.onNodeWithTag("flow_start").performClick()
        compose.mainClock.advanceTimeBy(1500)
        compose.onNodeWithTag("objektiv_dial").assertExists()
        shot("flow_2_dial")
        compose.onNodeWithTag("objektiv_done").performClick()
        compose.mainClock.advanceTimeBy(1500)
        compose.onNodeWithTag("flow_mix").assertExists()
        shot("flow_3_mix")
        compose.onNodeWithTag("mix_next").performClick()
        compose.mainClock.advanceTimeBy(4000)
        compose.onNodeWithTag("flow_reveal").assertExists()
        shot("flow_4_reveal")
    }

    // 3 Dec 2026 (Instinct, lane I): first-run setup between mix and reveal.
    @Test
    fun flowWithSetupSteps() {
        compose.setContent {
            GermanC1Theme {
                var sel by remember { mutableStateOf(setOf("ENGINEERING_AUTOMOTIVE", "IT_SOFTWARE", "MEDICINE")) }
                var goal by remember { mutableStateOf(20) }
                var hour by remember { mutableStateOf(19) }
                var scale by remember { mutableStateOf(1f) }
                var tick by remember { mutableStateOf(false) }
                PersonalisationFlow(
                    options = options,
                    selected = sel,
                    weights = emptyMap(),
                    onToggle = { id -> sel = if (id in sel) sel - id else sel + id },
                    onWeight = { _, _ -> },
                    dayLines = listOf(DayLine("08:10", "Lies: Neuer Takt", "Lesen")),
                    onFinish = {},
                    sentence = personalSentence(listOf("IT", "Medizin"), emptyList(), null),
                    setupContent = { done ->
                        FirstRunSetup(
                            roomPhoto = options.first().photo, fieldWord = "IT",
                            examEpochDay = null, onExamEpochDay = {},
                            goalMinutes = goal, onGoalMinutes = { goal = it },
                            remindersEnabled = true, reminderHour = hour,
                            onReminder = { _, h -> hour = h },
                            textScale = scale, onTextScale = { scale = it },
                            tickSound = tick, onTickSound = { tick = it },
                            onOpenPlacement = {}, onFinish = done, showProgress = false
                        )
                    }
                )
            }
        }
        compose.mainClock.advanceTimeBy(1500)
        compose.onNodeWithTag("flow_start").performClick()
        compose.mainClock.advanceTimeBy(1500)
        compose.onNodeWithTag("objektiv_done").performClick()
        compose.mainClock.advanceTimeBy(1500)
        compose.onNodeWithTag("mix_next").performClick()
        compose.mainClock.advanceTimeBy(2500)
        compose.onNodeWithTag("setup_ziel").assertExists()
        shot("setup_1_ziel")
        compose.onNodeWithTag("setup_ziel_next").performClick()
        compose.mainClock.advanceTimeBy(2500)
        shot("setup_2_zeit")
        compose.onNodeWithTag("setup_zeit_next").performClick()
        compose.mainClock.advanceTimeBy(2500)
        shot("setup_3_start")
        compose.onNodeWithTag("setup_start_test").assertExists()
        compose.onNodeWithTag("setup_start_test").performClick()
        compose.mainClock.advanceTimeBy(2500)
        compose.onNodeWithTag("setup_ton").assertExists()
        shot("setup_4_ton")
    }
}
