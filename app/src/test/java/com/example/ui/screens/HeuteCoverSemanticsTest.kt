package com.example.ui.screens

import android.content.res.Configuration
import androidx.activity.ComponentActivity
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.width
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.test.assertHeightIsAtLeast
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.assertWidthIsEqualTo
import androidx.compose.ui.test.assertWidthIsAtLeast
import androidx.compose.ui.text.TextLayoutResult
import androidx.compose.ui.unit.Density
import androidx.compose.ui.unit.dp
import androidx.compose.ui.semantics.SemanticsActions
import androidx.compose.ui.test.assertContentDescriptionEquals
import androidx.compose.ui.test.assertIsSelected
import androidx.compose.ui.test.assertTextContains
import androidx.compose.ui.test.junit4.createAndroidComposeRule
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performSemanticsAction
import com.example.data.local.DailyActivityEntity
import com.example.domain.engine.DailyBeatType
import com.example.domain.engine.DailySessionBeat
import com.example.domain.engine.ProficiencyProfileSnapshot
import com.example.ui.theme.GermanC1Theme
import org.junit.Assert.assertEquals
import androidx.compose.ui.test.hasTestTag
import androidx.compose.ui.test.isSelected
import androidx.compose.ui.test.isNotSelected
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import com.example.SonareRobolectricTestRunner
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode
import org.robolectric.shadows.ShadowLooper

/**
 * Semantics of the editorial Heute cover, the Fortschritt rhythm chart and the Welcome goal card
 * (7 Dec 2026, UX slice B2/B8). Frozen clock: the entrance animations are stepped by hand. Clicks go through
 * the semantics action so they do not depend on the node being inside the test window.
 */
@RunWith(SonareRobolectricTestRunner::class)
@Config(sdk = [35])
class HeuteCoverSemanticsTest {
    @get:Rule
    val compose = createAndroidComposeRule<ComponentActivity>()

    @Before
    fun freezeClock() {
        // AmbientVibeBackdrop (inside DsScreen) pumps an infinite transition; step time by hand.
        compose.mainClock.autoAdvance = false
    }

    private fun step(ms: Long = 1000) {
        compose.mainClock.advanceTimeBy(ms)
        // Static-rendering harness (10 Dec 2026): with every ambient animation frozen, nothing
        // drains the main looper any more, so posted click callbacks and the sheet's window
        // attach/detach tasks would sit unprocessed (the sheet's close lingered as a stale
        // semantics node after heute_duration_done). Drain in-test, before and after the idle
        // wait; the runner's post-test drain stays removed (it wedged the next test's main
        // section). This is the alternation ambient animations used to force implicitly.
        ShadowLooper.shadowMainLooper().idle()
        compose.waitForIdle()
        ShadowLooper.shadowMainLooper().idle()
    }

    /** The ring is spoken as "Tagesziel: ..."; fails with the actual semantics so a mismatch is diagnosable. */
    private fun assertRingDescription(prefix: String) {
        val nodes = compose.onAllNodes(hasTestTag("heute_goal_ring"), useUnmergedTree = true).fetchSemanticsNodes()
        assertTrue("heute_goal_ring nodes=${nodes.size}", nodes.isNotEmpty())
        val cfg = nodes.first().config
        val key = androidx.compose.ui.semantics.SemanticsProperties.ContentDescription
        val desc: String? = if (cfg.contains(key)) cfg[key].joinToString() else null
        assertTrue("ring description=$desc config=${nodes.first().config}", desc != null && desc.startsWith(prefix))
    }

    private fun click(tag: String) {
        compose.onNodeWithTag(tag).performSemanticsAction(SemanticsActions.OnClick)
        step(600)
    }

    private fun showHeute(
        queueEmpty: Boolean = false,
        resume: Boolean = false,
        onStart: (Int?) -> Unit = {},
        onResume: () -> Unit = {},
        onProfile: () -> Unit = {},
        opened: MutableList<String> = mutableListOf(),
        customQueue: List<DailySessionBeat>? = null,
        completed: Set<String> = emptySet(),
        skipped: Set<String> = emptySet()
    ) {
        val queue = customQueue ?: if (queueEmpty) emptyList() else listOf(ExamStageTestState.leadBeat())
        compose.setContent {
            GermanC1Theme {
                CoachHomeScreen(
                    openSubScreen = { opened.add(it) },
                    controlState = ExamStageTestState.controlState(queue, minutesToday = 10, goalMinutes = 25),
                    learningObservations = emptyList(),
                    onStartSession = onStart,
                    onOpenProfile = onProfile,
                    resumeAvailable = resume,
                    onResumeSession = onResume,
                    completedBeatIds = completed,
                    skippedBeatIds = skipped
                )
            }
        }
        step()
    }

    private val narrowDate = "Donnerstag · 17. Dezember"

    private fun showNarrowMasthead(opened: MutableList<String> = mutableListOf()) {
        compose.setContent {
            val narrowConfig = Configuration(LocalConfiguration.current).apply {
                screenWidthDp = 320
                fontScale = 2f
            }
            val density = LocalDensity.current.density
            CompositionLocalProvider(LocalConfiguration provides narrowConfig, LocalDensity provides Density(density, 2f)) {
                GermanC1Theme {
                    Box(Modifier.width(320.dp).testTag("test_320dp_viewport")) {
                        HeuteCover(
                            dateline = narrowDate,
                            headline = "Rhetorik",
                            standfirst = null,
                            actionLabel = "Beginnen",
                            onAction = {},
                            onOpenProfile = { opened += "Profil" },
                            onOpenCoach = {},
                            onOpenFortschritt = { opened += "Fortschritt" },
                        )
                    }
                }
            }
        }
        step()
        compose.onNodeWithTag("test_320dp_viewport").assertWidthIsEqualTo(320.dp)
    }

    @Test
    @Config(qualifiers = "w320dp-h700dp-xxhdpi")
    @GraphicsMode(GraphicsMode.Mode.NATIVE)
    fun narrowMastheadAtDoubleFontScaleLaysOutTheWholeDate() {
        showNarrowMasthead()
        val layouts = mutableListOf<TextLayoutResult>()
        var actionReturnedLayout = false
        compose.onNodeWithTag("heute_date", useUnmergedTree = true)
            .assertIsDisplayed()
            .assertTextContains(narrowDate, substring = false)
            .performSemanticsAction(SemanticsActions.GetTextLayoutResult) { layout ->
                actionReturnedLayout = layout(layouts)
            }
        // Missing layout evidence is a failed verification, not evidence of visual overflow.
        assertTrue("Date node returned no measured text layout at 320dp/2x: action=$actionReturnedLayout count=${layouts.size}",
            actionReturnedLayout && layouts.isNotEmpty())
        layouts.forEach { layout ->
            val detail = "size=${layout.size} constraints=${layout.layoutInput.constraints} lines=${layout.lineCount} " +
                "widthOverflow=${layout.didOverflowWidth} heightOverflow=${layout.didOverflowHeight}"
            assertEquals(narrowDate, layout.layoutInput.text.text)
            assertTrue("Date did not lay out at 2x: actual=${layout.layoutInput.density.fontScale}",
                layout.layoutInput.density.fontScale == 2f)
            assertTrue("Date has no rendered lines: $detail", layout.lineCount > 0)
            assertTrue("Rendered date is clipped horizontally: $detail", !layout.didOverflowWidth)
            assertTrue("Rendered date is clipped vertically: $detail", !layout.didOverflowHeight)
            assertTrue("Rendered date is ellipsized: $detail", (0 until layout.lineCount).none { layout.isLineEllipsized(it) })
            assertEquals("Rendered date stopped before the final letter: $detail", narrowDate.length,
                layout.getLineEnd(layout.lineCount - 1, visibleEnd = false))
        }
    }

    @Test
    @Config(qualifiers = "w320dp-h700dp-xxhdpi")
    @GraphicsMode(GraphicsMode.Mode.NATIVE)
    fun narrowMastheadAtDoubleFontScaleKeepsBothRoutesIndependent() {
        val opened = mutableListOf<String>()
        showNarrowMasthead(opened)
        listOf("heute_action_fortschritt", "heute_action_profil").forEach { tag ->
            compose.onNodeWithTag(tag).assertIsDisplayed().assertWidthIsAtLeast(48.dp).assertHeightIsAtLeast(48.dp)
        }
        compose.onNodeWithTag("heute_action_fortschritt").assertContentDescriptionEquals("Fortschritt öffnen")
        compose.onNodeWithTag("heute_action_profil").assertContentDescriptionEquals("Profil öffnen")
        click("heute_action_fortschritt")
        click("heute_action_profil")
        compose.runOnIdle { assertEquals(listOf("Fortschritt", "Profil"), opened) }
    }

    @Test
    fun explicitFatigueSuggestsShorterDurationWithoutChangingSelection() {
        showHeute()
        click("heute_duration_chip")
        assertFatigueStateAfterFrames(false)
        compose.onNodeWithTag("heute_duration_tired").performSemanticsAction(SemanticsActions.OnClick)
        assertFatigueStateAfterFrames(true)
        compose.onNodeWithTag("heute_duration_suggestion").assertTextContains("Vorschlag: 15 Min.", substring = true)
        compose.onNodeWithText("Jetzt eintauchen · 25 Min", substring = true).assertExists()
        compose.onNodeWithTag("heute_duration_tired").performSemanticsAction(SemanticsActions.OnClick)
        assertFatigueStateAfterFrames(false)
        compose.onNodeWithText("Jetzt eintauchen · 25 Min", substring = true).assertExists()
    }

    private fun assertFatigueStateAfterFrames(tired: Boolean) {
        val chipMatcher = hasTestTag("heute_duration_tired") and (if (tired) isSelected() else isNotSelected())
        val suggestionTag = hasTestTag("heute_duration_suggestion")
        // The dialog can queue a recomposition on its next frame after the looper is drained.
        // Advance frame by frame, without repeating the click, and check both pieces of state.
        repeat(120) {
            val chipMatches = compose.onAllNodes(chipMatcher).fetchSemanticsNodes().size == 1
            val suggestionShown = compose.onAllNodes(suggestionTag).fetchSemanticsNodes().isNotEmpty()
            if (chipMatches && suggestionShown == tired) return
            compose.mainClock.advanceTimeByFrame()
            ShadowLooper.shadowMainLooper().idle()
            compose.waitForIdle()
        }
        compose.onNode(chipMatcher).assertExists()
        if (tired) compose.onNodeWithTag("heute_duration_suggestion").assertExists()
        else compose.onNodeWithTag("heute_duration_suggestion").assertDoesNotExist()
    }

    @Test
    fun durationSheetOpensFromTheChipChangesTheCtaAndCloses() {
        val started = mutableListOf<Int?>()
        showHeute(onStart = { started.add(it) })

        // First viewport is calm: the chooser is not on the page, only its trigger.
        compose.onNodeWithTag("heute_duration_sheet").assertDoesNotExist()
        compose.onNodeWithTag("duration_35").assertDoesNotExist()
        compose.onNodeWithText("Jetzt eintauchen · 25 Min", substring = true).assertExists()

        click("heute_duration_chip")
        compose.onNodeWithTag("heute_duration_sheet").assertExists()
        compose.onNodeWithTag("duration_35").assertExists()

        click("duration_35")
        // The plan says 25, the learner chose 35: the honest note appears in the sheet.
        compose.onNodeWithTag("duration_plan_note").assertExists()
        compose.onNodeWithText("Jetzt eintauchen · 35 Min", substring = true).assertExists()

        click("heute_duration_done")
        // Static-rendering harness (10 Dec 2026): the sheet's close is a multi-frame chain too
        // (recompose removes the call, the dialog detaches, semantics unregister). The proven
        // shape (isolation 48540950187 green vs 48543043729 red): a full step AFTER the click -
        // waitUntil alone only advances the clock and does not run the recompositions the
        // detach needs - then a bounded wait with looper drains as insurance.
        step(1000)
        compose.waitUntil(10_000) {
            ShadowLooper.shadowMainLooper().idle()
            compose.onAllNodes(hasTestTag("heute_duration_sheet"), useUnmergedTree = true).fetchSemanticsNodes().isEmpty()
        }
        compose.onNodeWithTag("heute_duration_sheet").assertDoesNotExist()

        compose.onNodeWithTag("start_session_btn").performSemanticsAction(SemanticsActions.OnClick)
        compose.runOnIdle { assertEquals(listOf(35), started) }
    }

    @Test
    fun emptyQueueHasNoDurationChip() {
        showHeute(queueEmpty = true)
        compose.onNodeWithTag("heute_duration_chip").assertDoesNotExist()
        compose.onNodeWithText("Geschichte entdecken").assertExists()
    }

    @Test
    fun profilAndFortschrittAreReachableFromTheCover() {
        var profile = 0
        val opened = mutableListOf<String>()
        showHeute(onProfile = { profile++ }, opened = opened)

        click("heute_action_profil")
        click("heute_action_fortschritt")
        compose.runOnIdle {
            assertEquals(1, profile)
            assertTrue(opened.toString(), opened.contains(com.example.ROUTE_FORTSCHRITT))
        }
    }

    @Test
    fun noResumeRowWithoutAnInterruptedSession() {
        showHeute(resume = false)
        compose.onNodeWithTag("resume_session_btn").assertDoesNotExist()
    }

    @Test
    fun resumeRowAppearsForAnInterruptedSessionAndResumes() {
        var resumed = 0
        showHeute(resume = true, onResume = { resumed++ })
        compose.onNodeWithTag("resume_session_btn").assertExists()
        click("resume_session_btn")
        compose.runOnIdle { assertEquals(1, resumed) }
    }

    private fun listeningFirstQueue() = listOf(
        ExamStageTestState.leadBeat("Im Zug zuhören").copy(id = "listen", beatType = DailyBeatType.BLIND_LISTENING_SCENE, srsCards = emptyList()),
        ExamStageTestState.leadBeat("Mietpreise in Berlin").copy(id = "phrase"),
        ExamStageTestState.leadBeat("Im Alltag frei sprechen").copy(id = "speak", beatType = DailyBeatType.SPONTANEOUS_SPEAKING, srsCards = emptyList())
    )

    @Test
    fun freshListeningFirstPlanNamesTheSameLessonInItsHeroAndPath() {
        showHeute(customQueue = listeningFirstQueue())
        compose.onNodeWithText("SCHRITT 1 VON 3 · HÖREN").assertExists()
        compose.onNodeWithText("Im Zug zuhören").assertExists()
        compose.onNodeWithTag("heute_path_headline").assertTextContains("Als Nächstes: Im Zug zuhören")
    }

    @Test
    fun resumeNamesTheActualStepAfterACompletionAndASkip() {
        var resumed = 0
        showHeute(customQueue = listeningFirstQueue(), completed = setOf("listen"), skipped = setOf("phrase"), onResume = { resumed++ })
        compose.onNodeWithText("SCHRITT 3 VON 3 · SPRECHEN").assertExists()
        compose.onNodeWithTag("heute_path_headline").assertTextContains("Als Nächstes: Im Alltag frei sprechen")
        compose.onNodeWithTag("heute_path_progress").assertTextContains("1 übersprungen", substring = true)
        compose.onNodeWithText("Neu starten").assertDoesNotExist()
        click("resume_session_btn")
        compose.runOnIdle { assertEquals(1, resumed) }
    }

    @Test
    fun goalRingLivesOnTheCoverAndWeekStripMovedToThePath() {
        showHeute()
        assertRingDescription("Tagesziel: ")
        // Declutter (11 Dec 2026): the week strip is rendered with the daily path in CoachHomeScreen, not on the cover.
        compose.onNodeWithTag("heute_week_strip").assertDoesNotExist()
        // 10 of 25 minutes is not "reached": no claim of success anywhere on the cover.
        compose.onNodeWithText("geschafft", substring = true).assertDoesNotExist()
    }

    @Test
    fun fortschrittShowsTheWeeklyRhythmChartWithRealDays() {
        val today = currentLocalEpochDay()
        compose.setContent {
            GermanC1Theme {
                FortschrittScreen(
                    proficiencyProfile = ProficiencyProfileSnapshot(
                        demonstratedCompetencies = emptyList(),
                        retiredErrorPatterns = emptyList(),
                        remainingWeaknesses = emptyList(),
                        validScoredSkillCount = 0,
                        generatedAt = 0L
                    ),
                    streakDays = 3,
                    dailyActivity = listOf(
                        DailyActivityEntity(today, activityCount = 4, lastActivityAt = 0L),
                        DailyActivityEntity(today - 1, activityCount = 2, lastActivityAt = 0L),
                        DailyActivityEntity(today - 2, activityCount = 1, lastActivityAt = 0L)
                    ),
                    minutesToday = 12,
                    dailyGoalMinutes = 20
                )
            }
        }
        step()
        compose.onNodeWithTag("fortschritt_streak_numeral").assertExists()
        assertRingDescription("Tagesziel: ")
        compose.onNodeWithTag("fortschritt_rhythm_chart").assertExists()
        // Werkzeuge tiles keep their section header.
        compose.onNodeWithText("Werkzeuge").assertExists()
    }

    @Test
    fun welcomeGoalIsOptionalAndPersistsOnlyWhenChosen() {
        val goals = mutableListOf<Int>()
        var starts = 0
        compose.setContent {
            GermanC1Theme {
                SonareWelcomeScreen(onStart = { starts++ }, onGoalChosen = { goals.add(it) })
            }
        }
        step()
        compose.onNodeWithText("SPRACHEN FÜR DAS ECHTE LEBEN").assertExists()
        compose.onNodeWithTag("welcome_goal_card").assertExists()

        // Nothing chosen: start without a goal call.
        compose.onNodeWithTag("sonare_welcome_start").performSemanticsAction(SemanticsActions.OnClick)
        compose.runOnIdle { assertEquals(1, starts); assertTrue(goals.isEmpty()) }

        // Choose 20, then change to 30: only the last choice is reported, once, before onStart.
        compose.onNodeWithTag("welcome_goal_20").performSemanticsAction(SemanticsActions.OnClick)
        step(300)
        compose.onNodeWithTag("welcome_goal_30").performSemanticsAction(SemanticsActions.OnClick)
        step(300)
        compose.onNodeWithTag("sonare_welcome_start").performSemanticsAction(SemanticsActions.OnClick)
        compose.runOnIdle { assertEquals(2, starts); assertEquals(listOf(30), goals) }
    }

    @Test
    fun welcomeWithoutAGoalCallbackShowsNoGoalCard() {
        compose.setContent { GermanC1Theme { SonareWelcomeScreen(onStart = {}) } }
        step()
        compose.onNodeWithTag("welcome_goal_card").assertDoesNotExist()
        compose.onNodeWithTag("sonare_welcome_start").assertExists()
    }
}
