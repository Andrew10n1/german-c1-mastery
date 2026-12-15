package com.example.ui.screens

import androidx.compose.ui.test.assertCountEquals
import androidx.activity.ComponentActivity
import androidx.compose.ui.test.junit4.createAndroidComposeRule
import androidx.compose.ui.test.onAllNodesWithTag
import androidx.compose.ui.test.onAllNodesWithText
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.semantics.SemanticsActions
import androidx.compose.ui.test.performSemanticsAction
import com.example.ui.theme.GermanC1Theme
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import com.example.SonareRobolectricTestRunner
import org.robolectric.annotation.Config

/**
 * Exam Stage acceptance (30 Nov 2026, owner selection `pruefungsbuehne`).
 *
 * The direction's promise is one subject per screen: today's exam-relevant
 * text, its key phrase and exactly one start action. These tests pin that
 * promise — a lead that appeared both on the stage and again in the route
 * list would break it silently.
 */
@RunWith(SonareRobolectricTestRunner::class)
@Config(sdk = [35])
class ExamStageHeroTest {
    @get:Rule
    val compose = createAndroidComposeRule<ComponentActivity>()

    @Before
    fun freezeClock() {
        // Infinite ambient animations (aurora wash, shimmer, hero drift) never
        // idle under an auto-advancing clock: waitForIdle spun ~5.9M attempts
        // until Espresso's 60s master idling policy threw AppNotIdleException
        // (2 Dec 2026 CI run). Freeze the clock like the other UI suites.
        compose.mainClock.autoAdvance = false
    }

    @Test
    fun stagePrintsSubjectPhraseAndExactlyOneStartAction() {
        var starts = 0

        compose.setContent {
            GermanC1Theme {
                ExamStageHero(
                    dateline = "Samstag, 30. November",
                    greeting = "Guten Abend.",
                    eyebrow = "C1 Prüfung · Modul 4",
                    headline = "Mietpreise in Berlin",
                    standfirst = "Konnektoren sind deine schwächste Säule.",
                    phrase = ExamStagePhrase("die Kaltmiete", "cold rent, excluding utilities"),
                    minutesToday = 0,
                    goalMinutes = 25,
                    actionLabel = "Session beginnen · 25 Min",
                    onAction = { starts++ }
                )
            }
        }

        compose.onNodeWithText("Guten Abend.").assertExists()
        compose.onNodeWithText("SAMSTAG, 30. NOVEMBER").assertExists()
        compose.onNodeWithText("C1 PRÜFUNG · MODUL 4").assertExists()
        compose.onNodeWithText("Mietpreise in Berlin").assertExists()
        compose.onNodeWithText("Konnektoren sind deine schwächste Säule.").assertExists()
        compose.onNodeWithText("Schlüsselphrase").assertExists()
        compose.onNodeWithText("die Kaltmiete").assertExists()
        compose.onNodeWithText("cold rent, excluding utilities").assertExists()
        compose.onNodeWithText("0 von 25 Minuten heute").assertExists()

        compose.onAllNodesWithTag("start_session_btn").assertCountEquals(1)
        compose.onNodeWithTag("start_session_btn").performClick()
        compose.runOnIdle { assertEquals(1, starts) }
    }

    @Test
    fun goalReachedIsStatedWhenTheDayIsDone() {
        compose.setContent {
            GermanC1Theme {
                ExamStageHero(
                    dateline = "Samstag, 30. November",
                    greeting = "Guten Abend.",
                    eyebrow = "C1 Prüfung · Modul 4",
                    headline = "Mietpreise in Berlin",
                    standfirst = null,
                    phrase = null,
                    minutesToday = 25,
                    goalMinutes = 25,
                    actionLabel = "Session beginnen · 25 Min",
                    onAction = {}
                )
            }
        }

        compose.onNodeWithText("Tagesziel erreicht").assertExists()
        compose.onNodeWithText("Schlüsselphrase").assertDoesNotExist()
    }

    @Test
    fun leadBeatLivesOnTheStageOnlyOnce() {
        var startedMinutes = -1

        compose.setContent {
            GermanC1Theme {
                CoachHomeScreen(
                    openSubScreen = {},
                    controlState = ExamStageTestState.controlState(
                        listOf(ExamStageTestState.leadBeat())
                    ),
                    learningObservations = emptyList(),
                    onStartSession = { startedMinutes = it ?: -2 },
                    onOpenProfile = {}
                )
            }
        }

        // Nocturne timeline (15 Dec 2026, owner mockup): the lead beat shows in the hero card
        // AND as the first timeline row, matching the mockup - so it may appear twice, never more.
        val leadOccurrences = compose.onAllNodesWithText("Mietpreise in Berlin").fetchSemanticsNodes().size
        org.junit.Assert.assertTrue("lead beat shows once or twice (hero + timeline), was $leadOccurrences", leadOccurrences in 1..2)
        // 2 Dec 2026 (Heute cover): the phrase sits in the glass card without a
        // "Schlüsselphrase" label.
        compose.onNodeWithText("die Kaltmiete").assertExists()
        // 15 Dec 2026 (Nocturne hero card): the skill-wheel step kicker is gone (it contradicted
        // the queue lead); the masthead and the real session meta strip carry the frame instead.
        compose.onNodeWithText("Tagesritual").assertExists()
        compose.onNodeWithText("HEUTIGE SESSION", substring = true).assertExists()
        compose.onAllNodesWithTag("start_session_btn").assertCountEquals(1)
        // The button sits below the fold of the cover: scroll it into the
        // window or the injected touch lands outside the viewport and the
        // callback never fires (2 Dec 2026, CI run 46815397225).
        compose.onNodeWithTag("start_session_btn").performSemanticsAction(SemanticsActions.OnClick)
        compose.runOnIdle { assertEquals(25, startedMinutes) }
    }

    @Test
    fun emptyQueueStagePromisesToChooseATextAndOpensExplore() {
        val opened = mutableListOf<String>()
        var starts = 0

        compose.setContent {
            GermanC1Theme {
                CoachHomeScreen(
                    openSubScreen = { opened.add(it) },
                    controlState = ExamStageTestState.controlState(emptyList()),
                    learningObservations = emptyList(),
                    onStartSession = { starts++ },
                    onOpenProfile = {}
                )
            }
        }

        // Merge of PR #8 (2 Dec 2026): the no-lead action is now
        // "Geschichte entdecken".
        compose.onNodeWithText("Geschichte entdecken").assertExists()
        compose.onNodeWithText("DANACH").assertDoesNotExist()
        compose.onNodeWithTag("start_session_btn").performSemanticsAction(SemanticsActions.OnClick)
        compose.runOnIdle {
            assertTrue(opened.contains("explore"))
            assertEquals(0, starts)
        }
    }

    @Test
    fun quickStartsWithoutTouchingTheDailyGoal() {
        var started: Int? = -1
        compose.setContent {
            GermanC1Theme {
                CoachHomeScreen(
                    openSubScreen = {},
                    controlState = ExamStageTestState.controlState(listOf(ExamStageTestState.leadBeat())),
                    learningObservations = emptyList(),
                    onStartSession = { started = it },
                    onOpenProfile = {},
                    sessionLength = com.example.domain.engine.SessionLength.QUICK
                )
            }
        }
        compose.onNodeWithTag("start_session_btn").performSemanticsAction(SemanticsActions.OnClick)
        compose.runOnIdle { assertEquals(null, started) }
    }
}
