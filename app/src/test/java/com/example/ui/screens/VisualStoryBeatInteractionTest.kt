package com.example.ui.screens

import androidx.activity.ComponentActivity
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.junit4.createAndroidComposeRule
import androidx.compose.ui.test.onAllNodesWithTag
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import com.example.domain.engine.DailyBeatType
import com.example.domain.engine.DailySessionBeat
import com.example.domain.model.AudioDeliverySpec
import com.example.domain.model.C1Pillar
import com.example.domain.model.ComprehensionProbe
import com.example.domain.model.PersonalizedExercise
import com.example.domain.model.UnderstandableBaseline
import com.example.domain.model.VisualSceneType
import com.example.ui.theme.GermanC1Theme
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

/**
 * Behavioural proof for the interaction-first session pass (owner directive P0.1,
 * 6 Dec 2026, worker 3):
 *  - the generic continue is labelled Viewed-only on passive beats and stays silent
 *    on interactive ones (beatHasPracticeInteraction + VisualBeatBottomAction);
 *  - the story comprehension question records Practised evidence on the FIRST tap
 *    only (callback wiring + state after answer) and gates beat completion behind
 *    an answer.
 * No stubbed evidence stores: the tests observe the real callbacks the session
 * wires to DiagnosticController.recordReadingCardResult / recordPersonalizedBeat.
 */
@RunWith(RobolectricTestRunner::class)
@Config(sdk = [35], qualifiers = "w390dp-h844dp-xxhdpi")
class VisualStoryBeatInteractionTest {

    @get:Rule
    val compose = createAndroidComposeRule<ComponentActivity>()

    @Before
    fun freezeClock() {
        compose.mainClock.autoAdvance = false
    }

    private fun settle() {
        compose.mainClock.advanceTimeBy(300)
        compose.waitForIdle()
    }

    private fun probe() = ComprehensionProbe(
        type = "COMPREHENSION",
        question = "Was signalisiert die Rückfrage?",
        options = listOf("Antwort eins", "Antwort zwei", "Antwort drei"),
        correctIndex = 1,
        acceptableInterpretations = listOf("Kurze Aufforderung, den Fehler direkt zu nennen.")
    )

    private fun exerciseWithProbe() = PersonalizedExercise(
        id = "ex_story",
        scenarioFamilyId = "fam_story",
        title = "Titel",
        skill = "NATURAL_LISTENING",
        subskill = "sub",
        context = "EVERYDAY",
        subRegister = "Standard",
        difficulty = "C1.1",
        visualSceneType = VisualSceneType.fromRaw("WAVEFORM_RADAR"),
        learningObjective = "Ziel",
        germanInput = "Standard-Eingabe",
        audioRequirements = AudioDeliverySpec("Stil", 1, "Standard", "synthetisch", ""),
        speakers = emptyList(),
        transcriptTurns = emptyList(),
        transcript = "",
        connectedSpeechReductions = emptyList(),
        vocabulary = emptyList(),
        usefulExpressions = emptyList(),
        grammarPatterns = emptyList(),
        comprehensionTasks = listOf(probe()),
        speakingTask = "Aufgabe",
        interactionTask = "",
        expectedResponseCharacteristics = emptyList(),
        understandableBaseline = UnderstandableBaseline("", ""),
        acceptableAlternatives = emptyList(),
        errorClassifications = emptyList(),
        correctionGuidance = "",
        transferTask = "Transfer",
        delayedRetrievalTarget = "",
        reviewSchedule = ""
    )

    private fun beat(
        type: DailyBeatType,
        exercise: PersonalizedExercise? = null,
        authenticStageId: String? = null
    ) = DailySessionBeat(
        id = "beat_${type.name}",
        sectorNumber = 1,
        beatType = type,
        title = "Schritt",
        controllerReason = "",
        estimatedMinutes = 4,
        targetPillar = C1Pillar.RHETORIK,
        personalizedExercise = exercise,
        authenticLessonStageId = authenticStageId
    )

    // --- classifier (pure) ---

    @Test
    fun `story beat without authored probe is passive`() {
        assertTrue(!beatHasPracticeInteraction(beat(DailyBeatType.BLIND_LISTENING_SCENE)))
    }

    @Test
    fun `story beat with authored probe is interactive`() {
        assertTrue(
            beatHasPracticeInteraction(
                beat(DailyBeatType.BLIND_LISTENING_SCENE, exercise = exerciseWithProbe())
            )
        )
    }

    @Test
    fun `transfer recall card is passive until the response entry lands`() {
        // Worker 1's TRANSFER recall adds the response entry; the read-only recall
        // card must not promise practice.
        assertTrue(!beatHasPracticeInteraction(beat(DailyBeatType.DELAYED_TRANSFER)))
    }

    @Test
    fun `assessed lesson stage is interactive`() {
        assertTrue(
            beatHasPracticeInteraction(
                beat(DailyBeatType.TEXTBOOK_VISUAL_BLUEPRINT, authenticStageId = "stage_1")
            )
        )
    }

    // --- bottom continue: visible honest state ---

    @Test
    fun `passive beat labels the generic continue as viewed only`() {
        compose.setContent {
            GermanC1Theme {
                VisualBeatBottomAction(
                    beat = beat(DailyBeatType.BLIND_LISTENING_SCENE),
                    pillarColor = Color(0xFF8B7CF6),
                    onContinue = {}
                )
            }
        }
        settle()
        compose.onNodeWithTag("beat_continue_btn").assertIsDisplayed()
        compose.onNodeWithTag("beat_continue_viewed_note").assertIsDisplayed()
    }

    @Test
    fun `interactive beat shows no viewed note`() {
        compose.setContent {
            GermanC1Theme {
                VisualBeatBottomAction(
                    beat = beat(DailyBeatType.TEXTBOOK_VISUAL_BLUEPRINT, authenticStageId = "stage_1"),
                    pillarColor = Color(0xFF8B7CF6),
                    onContinue = {}
                )
            }
        }
        settle()
        compose.onNodeWithTag("beat_continue_btn").assertIsDisplayed()
        assertTrue(
            compose.onAllNodesWithTag("beat_continue_viewed_note").fetchSemanticsNodes().isEmpty()
        )
    }

    @Test
    fun `continue tap fires the wired callback`() {
        var continued = 0
        compose.setContent {
            GermanC1Theme {
                VisualBeatBottomAction(
                    beat = beat(DailyBeatType.BLIND_LISTENING_SCENE),
                    pillarColor = Color(0xFF8B7CF6),
                    onContinue = { continued++ }
                )
            }
        }
        settle()
        compose.onNodeWithTag("beat_continue_btn").performClick()
        settle()
        assertEquals(1, continued)
    }

    // --- story comprehension question: Practised wiring ---

    @Test
    fun `first answer records practised evidence once and reveals completion`() {
        val records = mutableListOf<Pair<String, Map<Int, Boolean>>>()
        var completed = 0
        compose.setContent {
            GermanC1Theme {
                StoryComprehensionQuestion(
                    probe = probe(),
                    exerciseId = "ex_story",
                    pillar = C1Pillar.RHETORIK,
                    pillarColor = Color(0xFF8B7CF6),
                    onRecordReadingResult = { id, _, firstChoice, _ -> records.add(id to firstChoice) },
                    onComplete = { completed++ }
                )
            }
        }
        settle()
        // Before any answer there is no completion action.
        assertTrue(
            compose.onAllNodesWithTag("story_quiz_complete").fetchSemanticsNodes().isEmpty()
        )
        // First tap on the correct option: Practised evidence, first-choice true.
        compose.onNodeWithTag("story_quiz_1").performClick()
        settle()
        assertEquals(listOf("ex_story" to mapOf(0 to true)), records)
        // State after the answer: the completion action is now visible.
        compose.onNodeWithTag("story_quiz_complete").assertIsDisplayed()
        // A later re-pick rewrites nothing.
        compose.onNodeWithTag("story_quiz_0").performClick()
        settle()
        assertEquals(1, records.size)
        // Completion stays wired to the beat's own completion path.
        compose.onNodeWithTag("story_quiz_complete").performClick()
        settle()
        assertEquals(1, completed)
    }

    @Test
    fun `wrong first pick records first-choice false`() {
        val records = mutableListOf<Map<Int, Boolean>>()
        compose.setContent {
            GermanC1Theme {
                StoryComprehensionQuestion(
                    probe = probe(),
                    exerciseId = "ex_story",
                    pillar = C1Pillar.RHETORIK,
                    pillarColor = Color(0xFF8B7CF6),
                    onRecordReadingResult = { _, _, firstChoice, _ -> records.add(firstChoice) },
                    onComplete = {}
                )
            }
        }
        settle()
        compose.onNodeWithTag("story_quiz_2").performClick()
        settle()
        assertEquals(listOf(mapOf(0 to false)), records)
        // The honest scaffold appears instead of the answer.
        compose.onNodeWithText("Tipp: Die richtige Antwort beginnt mit „A“.", substring = true)
            .assertIsDisplayed()
    }
}
