package com.example.ui.screens

import android.content.Context
import androidx.activity.ComponentActivity
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.ui.Modifier
import androidx.compose.ui.semantics.SemanticsActions
import androidx.compose.ui.test.junit4.createAndroidComposeRule
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.performSemanticsAction
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollTo
import androidx.compose.ui.test.assertIsSelected
import androidx.compose.ui.test.assertIsNotSelected
import com.example.domain.engine.DailyBeatType
import com.example.domain.engine.DailySessionBeat
import com.example.domain.engine.SessionLength
import com.example.domain.engine.StreakPolicy
import com.example.domain.model.C1Pillar
import com.example.ui.theme.GermanC1Theme
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import com.example.SonareRobolectricTestRunner
import org.robolectric.RuntimeEnvironment
import org.robolectric.annotation.Config

/** The Heute daily path: pure decisions, the card's semantics and the length preference file (8 Dec 2026). */
@RunWith(SonareRobolectricTestRunner::class)
@Config(sdk = [35])
class HeutePathTest {
    @get:Rule
    val compose = createAndroidComposeRule<ComponentActivity>()

    @Before
    fun freezeClock() {
        compose.mainClock.autoAdvance = false
    }

    private fun beat(id: String, type: DailyBeatType, minutes: Int) = DailySessionBeat(
        id = id, sectorNumber = 1, beatType = type, title = id, controllerReason = "r",
        estimatedMinutes = minutes, targetPillar = C1Pillar.MODALPARTIKELN
    )

    private val queue = listOf(
        beat("a", DailyBeatType.BLIND_LISTENING_SCENE, 6),
        beat("b", DailyBeatType.SPONTANEOUS_SPEAKING, 7),
        beat("c", DailyBeatType.SRS_VOCAB_BURST, 5),
        beat("d", DailyBeatType.SRS_VOCAB_BURST, 4)
    )

    @Test fun emptyQueueHasNoPath() {
        assertNull(heutePath(emptyList(), emptySet()))
    }

    @Test fun freshDayNamesTheKindsAndTheWholeMinutes() {
        val p = heutePath(queue, emptySet())!!
        assertEquals("Heute: Hören · Spontan · Satzrahmen, ca. 22 Min", p.headline)
        assertEquals("4 Schritte", p.progressLine)
        assertEquals(PathStepState.NEXT, p.steps[0].state)
        assertEquals(listOf(PathStepState.NEXT, PathStepState.OPEN, PathStepState.OPEN, PathStepState.OPEN), p.steps.map { it.state })
        assertFalse(p.allDone)
    }

    @Test fun progressCountsFinishedBeatsAndRemainingMinutesShrink() {
        val p = heutePath(queue, setOf("a", "b", "unknown-id"))!!
        assertEquals(2, p.doneCount)
        assertEquals(9, p.remainingMinutes)
        assertEquals("2 von 4 Schritten erledigt", p.progressLine)
        assertEquals("Heute: Satzrahmen, ca. 9 Min", p.headline)
        assertEquals(PathStepState.DONE, p.steps[1].state)
        assertEquals(PathStepState.NEXT, p.steps[2].state)
    }

    @Test fun finishedDayIsHonestAndShowsNoMinutes() {
        val p = heutePath(queue, queue.map { it.id }.toSet())!!
        assertTrue(p.allDone)
        assertEquals(0, p.remainingMinutes)
        assertEquals("Alle 4 Schritte erledigt", p.progressLine)
        assertTrue(p.headline.startsWith("Heute geschafft"))
    }

    @Test fun cardShowsHeadlineProgressStreakRulesAndLengthChoice() {
        val picked = mutableListOf<SessionLength>()
        val path = heutePath(queue, setOf("a"))!!
        val status = StreakPolicy.evaluate(setOf(98L, 99L), 100L)
        compose.setContent {
            GermanC1Theme {
              Column(Modifier.fillMaxSize().verticalScroll(rememberScrollState())) {
                HeutePathCard(
                    path = path,
                    streakLine = StreakPolicy.lineDe(status),
                    streakRules = StreakPolicy.rulesDe,
                    length = SessionLength.STANDARD,
                    lengthNote = "Kurz: 2 wichtigste Schritte, mit Wiederholung.",
                    onSelectLength = { picked += it }
                )
              }
            }
        }
        compose.mainClock.advanceTimeBy(500)
        compose.waitForIdle()
        compose.onNodeWithTag("heute_path_headline").assertExists()
        compose.onNodeWithTag("heute_path_progress").assertExists()
        compose.onNodeWithTag("heute_path_streak").assertExists()
        compose.onNodeWithTag("heute_path_streak_rules").assertDoesNotExist()
        compose.mainClock.autoAdvance = true
        compose.onNodeWithTag("heute_path_streak").performScrollTo().performClick()
        compose.onNodeWithTag("heute_path_streak_rules").assertExists()
        compose.onNodeWithTag("heute_length_note").assertExists()
        compose.onNodeWithTag("heute_length_standard").assertIsSelected()
        compose.onNodeWithTag("heute_length_quick").assertIsNotSelected()
        compose.onNodeWithTag("heute_length_quick").performSemanticsAction(SemanticsActions.OnClick)
        compose.onNodeWithTag("heute_length_long").performSemanticsAction(SemanticsActions.OnClick)
        compose.runOnIdle { assertEquals(listOf(SessionLength.QUICK, SessionLength.LONG), picked) }
    }

    @Test fun lengthPreferenceRoundTripsInItsOwnFileAndDefaultsToStandard() {
        val context: Context = RuntimeEnvironment.getApplication()
        context.getSharedPreferences(SessionLengthPrefs.FILE, Context.MODE_PRIVATE).edit().clear().commit()
        assertEquals(SessionLength.STANDARD, SessionLengthPrefs.load(context))
        SessionLengthPrefs.save(context, SessionLength.QUICK)
        assertEquals(SessionLength.QUICK, SessionLengthPrefs.load(context))
        context.getSharedPreferences(SessionLengthPrefs.FILE, Context.MODE_PRIVATE).edit().putString("length_v1", "garbage").commit()
        assertEquals(SessionLength.STANDARD, SessionLengthPrefs.load(context))
    }
}
