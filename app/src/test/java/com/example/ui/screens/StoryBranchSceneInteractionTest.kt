package com.example.ui.screens

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.semantics.SemanticsActions
import androidx.activity.ComponentActivity
import androidx.compose.ui.test.junit4.createAndroidComposeRule
import androidx.compose.ui.test.onAllNodesWithText
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onRoot
import androidx.compose.ui.test.printToString
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performSemanticsAction
import androidx.compose.ui.test.performTextInput
import androidx.test.core.app.ApplicationProvider
import com.example.data.curriculum.C1CurriculumRepository
import com.example.domain.model.TrackBranchQuality
import com.example.ui.theme.GermanC1Theme
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import com.example.SonareRobolectricTestRunner
import org.robolectric.annotation.Config

/**
 * Branching roleplay scenes (quick replies + off-script own answer + arc
 * recap) actually render and interact, built from the REAL bundle data via
 * trackScenarioToStoryScenes.
 */
@RunWith(SonareRobolectricTestRunner::class)
@Config(sdk = [35])
class StoryBranchSceneInteractionTest {
    @get:Rule
    val compose = createAndroidComposeRule<ComponentActivity>()

    @Before
    fun freezeClock() {
        // The scene settles through animations; an auto-advancing clock makes
        // waitForIdle spin on them in a loaded run (Espresso's idling policy then
        // throws). Frames are pumped explicitly instead.
        compose.mainClock.autoAdvance = false
    }

    private fun firstBranchScenes(): Pair<List<StoryScene>, Int> {
        val repo = C1CurriculumRepository(ApplicationProvider.getApplicationContext())
        val scenario = repo.getTrackRoleplayScenarios().first { it.options.isNotEmpty() }
        val scenes = trackScenarioToStoryScenes(scenario)
        val branchIndex = scenes.indexOfFirst { it is StoryScene.BranchPrompt }
        return scenes to branchIndex
    }

    private fun qualityLabelDe(quality: TrackBranchQuality): String = when (quality) {
        TrackBranchQuality.EXECUTIVE_C1 -> "Stark – C1-Niveau"
        TrackBranchQuality.DEFENSIVE -> "Verteidigend"
        TrackBranchQuality.INFORMAL_WEAK -> "Zu locker"
    }

    @Test
    fun branchSceneRendersQuickRepliesAndShowsReactionAndQuality() {
        val (scenes, index) = firstBranchScenes()
        val branch = scenes[index] as StoryScene.BranchPrompt
        val option = branch.options.first()
        var tappedWords = mutableListOf<Pair<String, String>>()

        compose.setContent {
            GermanC1Theme {
                BranchSceneContent(
                    scene = branch,
                    onWordTapped = { word, sentence -> tappedWords.add(word to sentence) }
                )
            }
        }
        compose.mainClock.advanceTimeBy(500)
        compose.waitForIdle()

        // 2 Dec 2026 (redesign): the branch scene heads the fork with
        // "Die Geschichte gabelt sich." (Weg A / Weg B …); the old
        // "Wie antwortest du?" heading is gone.
        compose.onNodeWithText("Die Geschichte gabelt sich.").assertExists()
        // Frozen clock: performScrollTo smooth-scrolls and never finishes
        // without a ticking clock (2 Dec 2026 CI OOM via ShadowTrace), so
        // assert existence and click through the semantics action instead.
        compose.onNodeWithTag("story_branch_option_${option.id}").assertExists()
        // A tap issued while the scene is still settling is swallowed, so tap
        // again until the reaction really composes (bounded, never more than 3).
        val reactionShown = { compose.onAllNodesWithText(option.reactionDe, substring = true)
            .fetchSemanticsNodes().isNotEmpty() }
        repeat(3) {
            if (reactionShown()) return@repeat
            compose.onNodeWithTag("story_branch_option_${option.id}")
                .performClick()
            compose.mainClock.advanceTimeByFrame()
            compose.waitForIdle()
            repeat(120) {
                if (reactionShown()) return@repeat
                compose.mainClock.advanceTimeByFrame()
                compose.waitForIdle()
            }
        }
        if (!reactionShown()) {
            throw AssertionError(compose.onRoot(useUnmergedTree = true).printToString(maxDepth = 20).take(2000))
        }
        compose.onNodeWithText(option.reactionDe, substring = true).assertExists()
        compose.onNodeWithText(qualityLabelDe(option.quality), substring = true).assertExists()
        compose.onNodeWithText(option.rationaleDe, substring = true).assertExists()
    }

    @Test
    fun offScriptReplyGivesDeterministicFeedback() {
        val (scenes, index) = firstBranchScenes()
        val branch = scenes[index] as StoryScene.BranchPrompt

        compose.setContent {
            GermanC1Theme {
                Box(Modifier.fillMaxSize()) {
                    BranchSceneContent(
                        scene = branch,
                        onWordTapped = { _, _ -> },
                        modifier = Modifier.align(Alignment.BottomStart).padding(top = 96.dp)
                    )
                }
            }
        }

        compose.onNodeWithTag("story_branch_own_input").performTextInput(
            "Guten Tag, ich bitte Sie um eine kurze Erklärung und schlage einen Termin vor."
        )
        compose.mainClock.advanceTimeBy(300)
        compose.waitForIdle()
        // The check action sits below the fold of the scrollable scene column.
        // Frozen clock: performScrollTo and performScrollToNode both animate
        // the scroll and spin the frozen clock into an OutOfMemoryError
        // (2 Dec 2026 CI). Invoke the click semantics action directly.
        compose.onNodeWithTag("story_branch_own_check").performSemanticsAction(SemanticsActions.OnClick)
        // Frozen clock: every click's state change needs a manual frame or
        // the next finder spins against a pending recomposition (2 Dec OOM).
        compose.mainClock.advanceTimeBy(300)
        compose.waitForIdle()
        compose.onNodeWithText("Antwort prüfen").performClick()
        compose.mainClock.advanceTimeBy(300)
        compose.waitForIdle()
        compose.onNodeWithTag("story_branch_own_feedback").assertExists()
        compose.onNodeWithText("keine CEFR-Einschätzung", substring = true).assertExists()
    }

    @Test
    fun secondArcBeatPrependsRecapScene() {
        val repo = C1CurriculumRepository(ApplicationProvider.getApplicationContext())
        val arc = repo.getTrackStoryArcs().firstOrNull { it.beats.size >= 2 }
        if (arc == null) {
            // Arc data absent: the recap feature must degrade to plain scenes.
            val scenario = repo.getTrackRoleplayScenarios().first { it.options.isNotEmpty() }
            assertTrue(
                trackScenarioToStoryScenes(scenario)
                    .none { (it as? StoryScene.Narration)?.id?.endsWith("_arc_recap") == true }
            )
            return
        }
        val beats = repo.getTrackRoleplayScenarios().filter { it.id in arc.beats }
        val scenes = trackScenarioToStoryScenes(beats[1], arc = arc)
        val recap = scenes.first() as StoryScene.Narration
        assertTrue(recap.id.endsWith("_arc_recap"))
        assertTrue(recap.lines.first().text.contains("Szene 2 von"))
    }

    @Test
    fun characterColourStaysInThePoolForEveryHash() {
        // N-A-11: the pool index was abs(hashCode) % size, and abs(Int.MIN_VALUE)
        // stays negative -> IndexOutOfBoundsException. "polygenelubricants" is the
        // canonical Java string with hashCode Int.MIN_VALUE.
        val ids = listOf("polygenelubricants", "anna", "bernd", "", "ẞ")
        ids.forEach { id ->
            val colour = stableColorForCharacter(id).value
            org.junit.Assert.assertEquals(
                "colour for '${id}' must be stable across calls",
                colour,
                stableColorForCharacter(id).value
            )
        }
    }
}

