package com.example.ui.screens

import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.semantics.SemanticsActions
import androidx.compose.ui.test.assertDoesNotExist
import androidx.compose.ui.test.assertExists
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performSemanticsAction
import androidx.compose.ui.unit.Density
import androidx.compose.ui.unit.dp
import com.example.SonareRobolectricTestRunner
import com.example.ui.theme.GermanC1Theme
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode

@RunWith(SonareRobolectricTestRunner::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(sdk = [35], qualifiers = "w320dp-h640dp-xhdpi")
class HeuteTaskFirstShotTest : BeatShotTestBase() {
    private val title = "Am Telefon nachfragen und eine Antwort zusammenfassen"
    private val phrase = "Könntest du das noch einmal wiederholen?"
    private val actions = mutableListOf<String>()

    private fun show(resume: Boolean = false, empty: Boolean = false, reached: Boolean = false, font: Float = 1f) {
        compose.setContent {
            val currentDensity = LocalDensity.current
            CompositionLocalProvider(LocalDensity provides Density(currentDensity.density, fontScale = font)) {
                GermanC1Theme {
                    Column(Modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(18.dp)) {
                        HeuteCover(
                            dateline = "Montag, 14. Dezember",
                            headline = if (empty) "Deutsch. Mit Haltung." else title,
                            standfirst = if (empty) "Entdecke eine neue Perspektive." else null,
                            actionLabel = when { empty -> "Geschichte entdecken"; reached -> "Ziel erreicht · weiter üben?"; else -> "Jetzt eintauchen · 25 Min" },
                            onAction = { actions += if (empty) "explore" else "start" },
                            onOpenProfile = { actions += "profile" }, onOpenCoach = {},
                            onOpenFortschritt = { actions += "progress" },
                            phrase = if (empty) null else ExamStagePhrase(phrase, null),
                            resumeAvailable = resume, onResume = { actions += "resume" },
                            startFreshLabel = if (empty) null else "Neu starten",
                            durationMinutes = if (empty) null else 25,
                            onChooseDuration = { actions += "duration" },
                            quickLabel = if (empty) null else "Echtes Tempo · 2 Min",
                            onQuick = { actions += "tempo" },
                            goalMinutes = if (empty) 0 else 25,
                            minutesToday = if (reached) 25 else 10
                        )
                    }
                }
            }
        }
        settle()
    }

    private fun top(tag: String): Float = compose.onNodeWithTag(tag).fetchSemanticsNode().boundsInRoot.top
    private fun tap(tag: String) {
        compose.onNodeWithTag(tag).performSemanticsAction(SemanticsActions.OnClick)
        settle()
    }

    @Test fun taskStartAndNativeTempoAreAheadOfGoalOnSmallPhones() {
        show()
        compose.onNodeWithText(title).assertIsDisplayed()
        compose.onNodeWithTag("start_session_btn").assertIsDisplayed()
        compose.onNodeWithTag("heute_quick_tempo").assertIsDisplayed()
        assertTrue(top("heute_cover_headline") < top("start_session_btn"))
        assertTrue(top("start_session_btn") < top("heute_quick_tempo"))
        assertTrue(top("heute_quick_tempo") < compose.onNodeWithText(phrase).fetchSemanticsNode().boundsInRoot.top)
        shot("heute_task_first_start_320")
        tap("start_session_btn")
        tap("heute_quick_tempo")
        tap("heute_duration_chip")
        assertEquals(listOf("start", "tempo", "duration"), actions)
    }

    @Test fun resumeRemainsTheLeadActionAndLargeTypeCanScroll() {
        show(resume = true, font = 1.45f)
        compose.onNodeWithText(title).assertIsDisplayed()
        compose.onNodeWithTag("resume_session_btn").assertIsDisplayed()
        assertTrue(top("resume_session_btn") < top("start_session_btn"))
        shot("heute_task_first_resume_320_large_text")
        tap("resume_session_btn")
        tap("start_session_btn")
        assertEquals(listOf("resume", "start"), actions)
    }

    @Test fun emptyDoesNotOfferAPlanOrDuration() {
        show(empty = true)
        compose.onNodeWithText("Geschichte entdecken").assertIsDisplayed()
        compose.onNodeWithTag("resume_session_btn").assertDoesNotExist()
        compose.onNodeWithTag("heute_duration_chip").assertDoesNotExist()
        compose.onNodeWithText("SCHRITT 1 VON 4 · LESEN").assertDoesNotExist()
        shot("heute_task_first_empty_320")
        tap("start_session_btn")
        assertEquals(listOf("explore"), actions)
    }

    @Test fun reachedStillOffersPracticeAndRetainsGoalEvidence() {
        show(reached = true)
        compose.onNodeWithText("Ziel erreicht · weiter üben?").assertIsDisplayed()
        compose.onNodeWithTag("heute_goal_ring", useUnmergedTree = true).assertExists()
        shot("heute_task_first_reached_320")
    }
}
