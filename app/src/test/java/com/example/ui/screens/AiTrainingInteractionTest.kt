package com.example.ui.screens

import androidx.compose.runtime.mutableStateOf
import androidx.compose.ui.test.assertCountEquals
import androidx.compose.ui.test.assertIsDisplayed
import androidx.activity.ComponentActivity
import androidx.compose.ui.test.junit4.createAndroidComposeRule
import androidx.compose.ui.test.onAllNodesWithText
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollTo
import androidx.compose.ui.test.performTextInput
import androidx.test.ext.junit.runners.AndroidJUnit4
import com.example.domain.engine.CoachDebrief
import com.example.domain.engine.CoachFeedback
import com.example.domain.engine.CoachFeedbackRequest
import com.example.domain.engine.CoachPlanItem
import com.example.domain.engine.CoachPlanKind
import com.example.domain.model.C1Pillar
import com.example.domain.model.C1QuizItem
import com.example.domain.model.C1SkillDomain
import com.example.domain.model.ErrorArchetype
import com.example.domain.model.VisualDiagramType
import com.example.ui.ArenaUiState
import com.example.ui.DrillGenUiState
import com.example.ui.TutorStreamUiState
import com.example.ui.theme.GermanC1Theme
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.annotation.Config
import androidx.compose.runtime.getValue
import androidx.compose.runtime.setValue

/** Robolectric interaction tests for the AI training surface and coach debrief. */
@RunWith(AndroidJUnit4::class)
@Config(sdk = [35])
class AiTrainingInteractionTest {

    @get:Rule
    val compose = createAndroidComposeRule<ComponentActivity>()

    private fun quizItem() = C1QuizItem(
        id = "q1",
        pillar = C1Pillar.NOMINALISIERUNG,
        difficulty = 3,
        archetype = ErrorArchetype.CASE_GOVERNMENT,
        promptDe = "Wegen ___ des Prozesses verschob sich der Termin.",
        contextSnippet = "E-Mail an das Projektteam",
        options = listOf(
            "die Verschiebung",
            "der Verschiebung",
            "den Verschiebungen"
        ),
        correctIndex = 1,
        visualDiagram = VisualDiagramType.NOMINAL_TRANSFORM_FLOW,
        explanationDe = "Genitiv nach „wegen“.",
        explanationEn = "Genitive after wegen.",
        trapNote = "Dativ-Falle"
    )

    private fun arena(item: C1QuizItem? = quizItem()) = ArenaUiState(
        mode = com.example.ui.ArenaMode.AI_CUSTOM_DRILLS,
        currentItem = item,
        questionNumber = 2,
        totalQuestions = 6,
        correctInSession = 1
    )

    @Test
    fun idleState_showsEntry_andGenerateFires() {
        var generateCalls = 0
        compose.setContent {
            GermanC1Theme {
                AiTrainingScreen(
                    drillGenState = DrillGenUiState.Idle,
                    tutorState = TutorStreamUiState.Idle,
                    arenaState = ArenaUiState(),
                    onGenerateDrills = { generateCalls++ },
                    onAskCoach = {},
                    onSelectArenaOption = {},
                    onSubmitArenaAnswer = {},
                    onAdvanceArena = {},
                    onExit = {}
                )
            }
        }
        compose.onNodeWithText("KI-TRAINING").assertIsDisplayed()
        compose.onNodeWithText("Übungen generieren").performClick()
        compose.runOnIdle { assertEquals(1, generateCalls) }
    }

    @Test
    fun errorState_showsMessage_andRetryFires() {
        var generateCalls = 0
        compose.setContent {
            GermanC1Theme {
                AiTrainingScreen(
                    drillGenState = DrillGenUiState.Error("Netzwerk nicht erreichbar"),
                    tutorState = TutorStreamUiState.Idle,
                    arenaState = ArenaUiState(),
                    onGenerateDrills = { generateCalls++ },
                    onAskCoach = {},
                    onSelectArenaOption = {},
                    onSubmitArenaAnswer = {},
                    onAdvanceArena = {},
                    onExit = {}
                )
            }
        }
        compose.onNodeWithText("Netzwerk nicht erreichbar").assertExists()
        compose.onNodeWithText("Erneut versuchen").performClick()
        compose.runOnIdle { assertEquals(1, generateCalls) }
    }

    @Test
    fun arenaFlow_select_check_submit_advance() {
        var arena by mutableStateOf(arena())
        var advanced = false
        compose.setContent {
            GermanC1Theme {
                AiTrainingScreen(
                    drillGenState = DrillGenUiState.Success(emptyList()),
                    tutorState = TutorStreamUiState.Idle,
                    arenaState = arena,
                    onGenerateDrills = {},
                    onAskCoach = {},
                    onSelectArenaOption = { arena = arena.copy(selectedOptionIndex = it) },
                    onSubmitArenaAnswer = { arena = arena.copy(isSubmitted = true) },
                    onAdvanceArena = { advanced = true },
                    onExit = {}
                )
            }
        }
        compose.onNodeWithText("Aufgabe 2/6 · 1 richtig").assertExists()
        compose.onNodeWithText("Wegen ___ des Prozesses verschob sich der Termin.").assertExists()
        compose.onNodeWithText("der Verschiebung").performScrollTo().performClick()
        compose.onNodeWithText("Antwort prüfen").performScrollTo().performClick()
        compose.onNodeWithText("Genitiv nach „wegen“.").performScrollTo().assertExists()
        compose.onNodeWithText("Weiter").performScrollTo().performClick()
        compose.runOnIdle { assertTrue(advanced) }
    }

    @Test
    fun tutor_questionIsSent_andInputCleared() {
        val asked = mutableListOf<String>()
        compose.setContent {
            GermanC1Theme {
                AiTrainingScreen(
                    drillGenState = DrillGenUiState.Idle,
                    tutorState = TutorStreamUiState.Idle,
                    arenaState = ArenaUiState(),
                    onGenerateDrills = {},
                    onAskCoach = { asked.add(it) },
                    onSelectArenaOption = {},
                    onSubmitArenaAnswer = {},
                    onAdvanceArena = {},
                    onExit = {}
                )
            }
        }
        // De-text redesign (29 Nov 2026): the tutor field is the learner's
        // answer box, not a chat input; its placeholder and button changed.
        compose.onNodeWithText("Deine Antwort …").performScrollTo()
        compose.onNodeWithText("Deine Antwort …").performTextInput("Warum Genitiv hier?")
        compose.onNodeWithText("Antworten").performScrollTo()
        compose.onNodeWithText("Antworten").performClick()
        compose.runOnIdle { assertEquals(listOf("Warum Genitiv hier?"), asked) }
    }

    @Test
    fun tutorError_isVisible() {
        compose.setContent {
            GermanC1Theme {
                AiTrainingScreen(
                    drillGenState = DrillGenUiState.Idle,
                    tutorState = TutorStreamUiState.Error("Coach gerade nicht erreichbar"),
                    arenaState = ArenaUiState(),
                    onGenerateDrills = {},
                    onAskCoach = {},
                    onSelectArenaOption = {},
                    onSubmitArenaAnswer = {},
                    onAdvanceArena = {},
                    onExit = {}
                )
            }
        }
        compose.onNodeWithText("Coach gerade nicht erreichbar").assertExists()
    }

    @Test
    fun debrief_showsFeedback_acceptFires() {
        var accepted = false
        var closed = false
        val debrief = CoachDebrief(
            sessionTitleDe = "Sprachgefühl · Sprechfokus",
            durationMinutes = 14,
            feedback = CoachFeedback(
                strength = "Wortschatz-Nuancen sauber getroffen",
                weakness = "Konnektoren im Schreiben",
                pattern = "Doppelte Nominalisierungen",
                correction = "deshalb statt aus diesem Grund",
                retention = "stabil",
                action = "Morgen: Konnektoren variieren"
            ),
            plan = listOf(
                CoachPlanItem(CoachPlanKind.MORE_WRITING, "Wiederholung", "12 Karten fällig"),
                CoachPlanItem(CoachPlanKind.MORE_SPEAKING, "Lektüre", "Feuilleton-Text, 6 Min.")
            ),
            assessedSkills = listOf(C1SkillDomain.READING, C1SkillDomain.LISTENING),
            nextSessionSummaryDe = "Nächste Session: 15 Min, Schreibfokus"
        )
        compose.setContent {
            GermanC1Theme {
                CoachDebriefScreen(
                    debrief = debrief,
                    onAccept = { accepted = true },
                    onAdjust = {},
                    onDisagree = {},
                    onClose = { closed = true }
                )
            }
        }
        // Debrief overhaul (29 Nov 2026): the feedback block is headed
        // "VIER LESARTEN DEINER SESSION", not "DEIN COACH-FEEDBACK".
        compose.onNodeWithText("FEHLER UND KORREKTUR").assertExists()
        // 2 Dec 2026 (29 Nov debrief overhaul): CoachDebriefScreen renders the
        // four readings (correction/pattern/weakness/retention) plus the plan
        // items ("1. Wiederholung" numbered rows) — feedback.action ("Morgen: ...") is no longer displayed, so
        // the old assert on it was stale; removed rather than weakened.
        compose.onNodeWithText("1. Wiederholung").assertExists()
        compose.onNodeWithText("Coach-Vorschlag: Nächste Session: 15 Min, Schreibfokus").assertExists()
        compose.onNodeWithTag("debrief_continue").performScrollTo().assertIsDisplayed()
        compose.onNodeWithText("Zurück").assertExists()
        compose.onNodeWithTag("debrief_continue").performScrollTo().performClick()
        compose.runOnIdle {
            assertTrue(closed)
            assertTrue(!accepted)
            closed = false
        }
        compose.onNodeWithText("Ja, klingt gut").performScrollTo().assertIsDisplayed().performClick()
        compose.waitForIdle()
        compose.runOnIdle { assertTrue(accepted) }
        compose.onNodeWithText("Coach-Vorschlag: Nächste Session: 15 Min, Schreibfokus (Plan bestätigt)").assertExists()
        compose.onNodeWithTag("debrief_continue").performScrollTo().performClick()
        compose.runOnIdle { assertTrue(closed) }
    }

    @Test
    fun singleTaskDebriefShowsTakeawayWithoutSkillOrCorrectionCards() {
        val takeaway = "Eine bewertete Aufgabe: passende Gesprächsreaktion erkannt (100 %)."
        val debrief = CoachDebrief(
            sessionTitleDe = "Rhetorik",
            durationMinutes = 14,
            feedback = CoachFeedback(takeaway, null, "Keine dauerhafte Aussage.", "Musterbeispiel", null, ""),
            plan = emptyList(),
            assessedSkills = listOf(C1SkillDomain.PRAGMATICS),
            skillScores = mapOf(C1SkillDomain.PRAGMATICS to 100),
            nextSessionSummaryDe = "",
            scoredTaskCount = 1
        )
        compose.setContent {
            GermanC1Theme {
                CoachDebriefScreen(debrief, onAccept = {}, onAdjust = {}, onDisagree = {}, onClose = {},
                    resolvedNextLessonTitle = "Grammatik: Rhetorik")
            }
        }
        compose.onNodeWithText("EINE BEWERTETE AUFGABE").assertExists()
        compose.onNodeWithText(takeaway).performScrollTo().assertIsDisplayed()
        compose.onNodeWithText("Musterbeispiel").assertDoesNotExist()
        compose.onNodeWithText("FEHLER UND KORREKTUR").assertDoesNotExist()
        compose.onNodeWithText("Als Nächstes: Grammatik: Rhetorik").assertExists()
    }

    @Test
    fun debrief_restoredAfterRestart_showsSavedAnswer_notTheQuestionAgain() {
        val debrief = CoachDebrief(
            sessionTitleDe = "Sprachgefühl · Sprechfokus",
            durationMinutes = 14,
            feedback = CoachFeedback(
                strength = "Wortschatz-Nuancen sauber getroffen",
                weakness = "Konnektoren im Schreiben",
                pattern = "Doppelte Nominalisierungen",
                correction = "deshalb statt aus diesem Grund",
                retention = "stabil",
                action = "Morgen: Konnektoren variieren"
            ),
            plan = listOf(CoachPlanItem(CoachPlanKind.MORE_WRITING, "Wiederholung", "12 Karten fällig")),
            assessedSkills = listOf(C1SkillDomain.READING),
            nextSessionSummaryDe = "Nächste Session: 15 Min, Schreibfokus",
            sessionId = "session-42"
        )
        // What MainViewModel restores from DataStore after process death. The saved
        // answer is linked to its session (CoachFeedbackRequest.sessionId), so only a
        // debrief of the same session shows it as already answered.
        val saved = CoachFeedbackRequest(
            recordedAtMs = 1_700_000_000_000L,
            accepted = false,
            requestedChanges = listOf("mehr Sprechen", "kürzere Sessions"),
            sessionId = "session-42"
        )
        compose.setContent {
            GermanC1Theme {
                CoachDebriefScreen(
                    debrief = debrief,
                    onAccept = {},
                    onAdjust = {},
                    onDisagree = {},
                    onClose = {},
                    savedResponse = saved
                )
            }
        }
        compose.onNodeWithText("Anpassung gespeichert: mehr Sprechen, kürzere Sessions")
            .performScrollTo().assertExists()
        compose.onAllNodesWithText("Ja, klingt gut").assertCountEquals(0)

        compose.onNodeWithText("Antwort ändern").performScrollTo().performClick()
        compose.waitForIdle()
        compose.onNodeWithText("Ja, klingt gut").performScrollTo().assertExists()
    }

    // 12 Dec 2026 (salvaged from qa/phase2-honest-debrief): before the learner answers,
    // the debrief must not claim the plan was adjusted, and a sub-minute session
    // reads "Unter 1 Min." rather than "0 Min".
    @Test
    fun debrief_beforeAnswer_hidesAdjustmentClaim_andSaysUnderOneMinute() {
        val debrief = CoachDebrief(
            sessionTitleDe = "Sprachgefühl · Sprechfokus",
            durationMinutes = 0,
            feedback = CoachFeedback(
                strength = "Wortschatz-Nuancen sauber getroffen",
                weakness = "Konnektoren im Schreiben",
                pattern = "Doppelte Nominalisierungen",
                correction = "deshalb statt aus diesem Grund",
                retention = "stabil",
                action = "Morgen: Konnektoren variieren"
            ),
            plan = listOf(CoachPlanItem(CoachPlanKind.MORE_WRITING, "Wiederholung", "12 Karten fällig")),
            assessedSkills = listOf(C1SkillDomain.READING),
            nextSessionSummaryDe = "Nächste Session: 15 Min, Schreibfokus",
            sessionId = "session-43",
            elapsedDurationMinutes = 0,
            plannedDurationMinutes = 20
        )
        compose.setContent {
            GermanC1Theme {
                CoachDebriefScreen(
                    debrief = debrief,
                    onAccept = {},
                    onAdjust = {},
                    onDisagree = {},
                    onClose = {},
                    adjustmentSummaryDe = "Plan angepasst: mehr Schreiben",
                    savedResponse = null
                )
            }
        }
        compose.onAllNodesWithText("Plan angepasst: mehr Schreiben").assertCountEquals(0)
        compose.onAllNodesWithText("0 von 20 Min", substring = true).assertCountEquals(0)
        compose.onAllNodesWithText("Unter 1 Min.", substring = true, useUnmergedTree = true).assertCountEquals(1)
    }

    // 29 Nov 2026 (lane 3a): Hörverstehen items render the audio-first
    // listening layout — kicker + play control, transcript hidden until
    // the learner has listened once.
    @Test
    fun listeningItem_showsAudioFirstLayout_andRevealsTranscriptAfterPlay() {
        val item = quizItem().copy(
            pillar = C1Pillar.SATZGEFUEGE,
            promptDe = "Was sagt die Sprecherin zu Beginn?",
            contextSnippet = "Gespräch im Radio",
            spokenAudioText = "Guten Morgen, liebe Zuhörerinnen und Zuhörer."
        )
        compose.setContent {
            GermanC1Theme {
                AiTrainingScreen(
                    drillGenState = DrillGenUiState.Success(emptyList()),
                    tutorState = TutorStreamUiState.Idle,
                    arenaState = arena(item),
                    onGenerateDrills = {},
                    onAskCoach = {},
                    onSelectArenaOption = {},
                    onSubmitArenaAnswer = {},
                    onAdvanceArena = {},
                    onExit = {}
                )
            }
        }
        compose.onNodeWithText("Hörverstehen").performScrollTo()
        compose.onNodeWithText("Hörverstehen").assertIsDisplayed()
        compose.onNodeWithText("Anhören").performScrollTo()
        compose.onNodeWithText("Anhören").assertIsDisplayed()
        compose.onNodeWithText("Guten Morgen, liebe Zuhörerinnen und Zuhörer.").assertDoesNotExist()
        compose.onNodeWithTag("listening_play").performScrollTo().performClick()
        compose.onNodeWithText("Guten Morgen, liebe Zuhörerinnen und Zuhörer.").performScrollTo().assertIsDisplayed()
    }

    // 29 Nov 2026 (lane 3a, D7 gap): the collocation pillars fell through
    // the per-type switch and rendered no task body at all.
    @Test
    fun adjektivNomenItem_rendersVocabularyBody() {
        val item = quizItem().copy(
            pillar = C1Pillar.ADJEKTIV_NOMEN,
            promptDe = "Welches Adjektiv passt?",
            contextSnippet = "eine ___ Entscheidung"
        )
        compose.setContent {
            GermanC1Theme {
                AiTrainingScreen(
                    drillGenState = DrillGenUiState.Success(emptyList()),
                    tutorState = TutorStreamUiState.Idle,
                    arenaState = arena(item),
                    onGenerateDrills = {},
                    onAskCoach = {},
                    onSelectArenaOption = {},
                    onSubmitArenaAnswer = {},
                    onAdvanceArena = {},
                    onExit = {}
                )
            }
        }
        compose.onNodeWithText("eine ___ Entscheidung").performScrollTo()
        compose.onNodeWithText("eine ___ Entscheidung").assertIsDisplayed()
        compose.onNodeWithText("Welches Adjektiv passt?").performScrollTo()
        compose.onNodeWithText("Welches Adjektiv passt?").assertIsDisplayed()
    }
}

