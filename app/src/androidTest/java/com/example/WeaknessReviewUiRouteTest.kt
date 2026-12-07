package com.example

import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.hasScrollAction
import androidx.compose.ui.test.hasText
import androidx.compose.ui.test.junit4.createAndroidComposeRule
import androidx.compose.ui.test.onAllNodesWithTag
import androidx.compose.ui.test.onAllNodesWithText
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.onRoot
import androidx.compose.ui.test.printToLog
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollTo
import androidx.compose.ui.test.performScrollToNode
import androidx.test.ext.junit.runners.AndroidJUnit4
import androidx.test.platform.app.InstrumentationRegistry
import com.example.data.local.AdaptiveLearningTaskEntity
import com.example.data.local.AppDatabase
import kotlinx.coroutines.runBlocking
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith

/**
 * On-screen seeded journey for the weakness-review route:
 * a PENDING, due adaptive review task for the SPEAKING skill is seeded into the
 * app's own Room database; the app's reactive control state must surface it as
 * the remediation objective on the Speak destination.
 *
 * Scope limit: proves the UI journey home -> Speak renders the seeded weakness
 * review objective from the real database. It does not cover the session
 * interrupt-resume walk, which remains open.
 */
@RunWith(AndroidJUnit4::class)
class WeaknessReviewUiRouteTest {

    @get:Rule
    val composeRule = createAndroidComposeRule<MainActivity>()

    @Test
    fun seededWeaknessReviewSurfacesOnSpeakDestination() {
        val context = InstrumentationRegistry.getInstrumentation().targetContext
        val db = AppDatabase.getInstance(context)
        val now = System.currentTimeMillis()
        val objective = "Artikel in der Wiederholung sicher bestimmen."
        runBlocking {
            // Hermetic seed: clear prior adaptive tasks (the app's own
            // remediation collector can create one during the pre-test app
            // walk; the controller picks the earliest-due PENDING task).
            db.openHelper.writableDatabase.execSQL("DELETE FROM adaptive_learning_tasks")
            db.openHelper.writableDatabase.execSQL("DELETE FROM adaptive_task_prompts")
            db.diagnosticDao().upsertAdaptiveLearningTask(
                AdaptiveLearningTaskEntity(
                    taskId = "task-ui-review-1",
                    planId = "plan-ui-1",
                    skillId = "SPEAKING",
                    targetPillarId = "nominalisierung",
                    evidenceCount = 2,
                    evidenceSummaryDe = "Zwei Fehler bei Artikelwahl.",
                    objectiveDe = objective,
                    scaffoldingLevel = 1,
                    taskConstraintDe = "Nur bestimmte Artikel.",
                    successCriteriaDe = "Mindestens 80 Prozent korrekt.",
                    minimumScorePercent = 80,
                    maxAttempts = 3,
                    retryRuleDe = "Bei Fehler erneut versuchen.",
                    delayedTransferTaskDe = "Transferaufgabe nach 24 Stunden.",
                    transferDelayHours = 24,
                    // Values mirror DiagnosticController's own remediation
                    // task rows: valid C1Pillar id, valid intervention enum
                    // name, stage REMEDIATE. toPlan() returns null otherwise.
                    interventionType = "VISUAL_EXPLANATION",
                    stage = "REMEDIATE",
                    cycleNumber = 1,
                    attemptedCount = 0,
                    correctCount = 0,
                    dueAt = now - 60_000L,
                    status = "PENDING",
                    sourceResourceTitle = null,
                    sourceResourceUrl = null,
                    sourceResourceSummary = null,
                    createdAt = now - 3_600_000L,
                    updatedAt = now - 3_600_000L
                )
            )
        }

        // Wait for the dock to compose (the app shows a startup skeleton while
        // control state loads), then navigate to the Speak destination by its
        // dock test tag.
        composeRule.waitUntil(timeoutMillis = 30_000) {
            composeRule.onAllNodesWithTag("nav_studio").fetchSemanticsNodes().isNotEmpty()
        }
        composeRule.onNodeWithTag("nav_studio").performClick()
        // §47.1: Studio → spontaneous speaking sub-surface.
        composeRule.waitUntil(timeoutMillis = 30_000) {
            composeRule.onAllNodesWithTag("studio_start_speaking").fetchSemanticsNodes().isNotEmpty()
        }
        // Studio is an editorial hub now: the Sprechen room sits below the fold (7 Dec 2026).
        composeRule.onNodeWithTag("studio_start_speaking").performScrollTo().performClick()
        try {
            composeRule.waitUntil(timeoutMillis = 30_000) {
                composeRule.onAllNodesWithText(objective).fetchSemanticsNodes().isNotEmpty()
            }
        } catch (e: Throwable) {
            // Diagnostics in the failure message itself (CI captures the gradle
            // test output): what the DAO sees for this task and what the Speak
            // destination actually rendered.
            val daoCheck = runBlocking {
                db.diagnosticDao().getAdaptiveLearningTask("task-ui-review-1")
                    ?.let { "present skill=${it.skillId} pillar=${it.targetPillarId} intervention=${it.interventionType} stage=${it.stage} status=${it.status} dueAt=${it.dueAt}" }
                    ?: "MISSING"
            }
            val tree = try {
                composeRule.onRoot(useUnmergedTree = true).printToLog("UITREE")
                "tree-dumped-to-logcat-tag-UITREE"
            } catch (t: Throwable) {
                "tree-unavailable: ${t.message}"
            }
            throw AssertionError("Objective not shown. dao=$daoCheck\n$tree", e)
        }
        // Bring the objective into view deterministically: the screen is
        // scrollable and a blind full-screen swipe can push an already
        // visible objective off screen (the failure mode seen on CI,
        // where the existence wait passed but display failed after swipe).
        if (composeRule.onAllNodes(hasScrollAction()).fetchSemanticsNodes().isNotEmpty()) {
            composeRule.onAllNodes(hasScrollAction())[0]
                .performScrollToNode(hasText(objective))
            composeRule.waitForIdle()
        }
        composeRule.onNodeWithText(objective).assertIsDisplayed()
    }
}
