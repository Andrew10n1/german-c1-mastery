package com.example.ui.screens

import androidx.activity.ComponentActivity
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.ui.Modifier
import androidx.compose.ui.semantics.SemanticsActions
import androidx.compose.ui.test.assertCountEquals
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.junit4.createAndroidComposeRule
import androidx.compose.ui.test.onAllNodesWithText
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performSemanticsAction
import com.example.domain.model.C1SkillDomain
import com.example.domain.model.SkillEvidenceSnapshot
import com.example.ui.theme.GermanC1Theme
import com.example.ui.theme.LocalVibePalette
import org.junit.Before
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import com.example.SonareRobolectricTestRunner
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode
import java.util.concurrent.TimeUnit

/**
 * Real-state regression for the Coach hub (MASTER-SPEC §47.7).
 *
 * - Lernprofil: each dimension says what the coach knows, on what evidence, with what
 *   confidence, and what is being trained — never nine blank tracks.
 * - Lernplan: transparent priorities for the next 3 sessions; the five-day paths are
 *   labelled separately so they cannot be read as the plan.
 * - Gespräch: the current priority carries a "Warum das wichtig ist" explanation.
 *
 * Deliberately standalone (not on BeatShotTestBase) so it runs in every normal test run:
 * that base skips itself unless BEAT_SCREENSHOTS is set.
 */
@RunWith(SonareRobolectricTestRunner::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(sdk = [35], qualifiers = "w390dp-h2400dp-xxhdpi")
class LernprofilEvidenceTest {

    @get:Rule
    val compose = createAndroidComposeRule<ComponentActivity>()

    @Before
    fun handStepClock() {
        compose.mainClock.autoAdvance = false
    }

    private fun settle() {
        compose.mainClock.advanceTimeBy(3000)
        compose.waitForIdle()
    }

    private fun snapshot(
        skill: C1SkillDomain,
        count: Int = 0,
        score: Int? = null,
        confidence: Float? = null,
        lastObservedAt: Long? = null,
        weakest: String? = null,
        weakestScore: Int? = null
    ) = SkillEvidenceSnapshot(
        skill = skill,
        assessmentCount = count,
        averageScorePercent = score,
        latestScorePercent = score,
        recentChangePoints = null,
        meanConfidence = confidence,
        lastObservedAt = lastObservedAt,
        primaryPillar = null,
        weakestDimension = weakest,
        weakestDimensionScorePercent = weakestScore
    )

    private fun openSection(
        sectionIndex: Int,
        evidence: List<SkillEvidenceSnapshot>,
        currentPriorityDe: String = ""
    ) {
        compose.setContent {
            GermanC1Theme {
                Box(Modifier.fillMaxSize().background(LocalVibePalette.current.canvasBg)) {
                    CoachHubScreen(skillEvidence = evidence, currentPriorityDe = currentPriorityDe)
                }
            }
        }
        settle()
        compose.onNodeWithTag("coach_section_$sectionIndex").performSemanticsAction(SemanticsActions.OnClick)
        settle()
        // The tab switch lands a few frames (and some real time) after the click on the
        // Daylight coach page; pump the frozen clock until the tab reports selected.
        val tabSelected = androidx.compose.ui.test.hasTestTag("coach_section_$sectionIndex") and
            androidx.compose.ui.test.isSelected()
        var guard = 0
        while (compose.onAllNodes(tabSelected).fetchSemanticsNodes().isEmpty() && guard++ < 40) {
            compose.mainClock.advanceTimeBy(250)
            compose.waitForIdle()
            Thread.sleep(50)
        }
        settle()
    }

    @Test
    fun unscoredSkillsShowTheHonestEmptyState() {
        openSection(1, C1SkillDomain.entries.map { snapshot(it) })
        compose.onNodeWithText("Dein Profil entsteht", substring = true).assertIsDisplayed()
        compose.onNodeWithText("Sobald du Antworten bewertest", substring = true).assertIsDisplayed()
        compose.onAllNodesWithText("noch keine Daten").assertCountEquals(0)
        compose.onAllNodesWithText(C1SkillDomain.entries.first().labelDe).assertCountEquals(0)
    }

    @Test
    fun scoredSkillShowsEvidenceConfidenceAndWhatIsTrained() {
        val skills = C1SkillDomain.entries
        val evidence = skills.mapIndexed { index, skill ->
            if (index == 0) {
                snapshot(
                    skill,
                    count = 12,
                    score = 63,
                    confidence = 0.7f,
                    lastObservedAt = System.currentTimeMillis() - TimeUnit.DAYS.toMillis(3) - TimeUnit.HOURS.toMillis(1),
                    weakest = "Konnektoren",
                    weakestScore = 41
                )
            } else {
                snapshot(skill)
            }
        }
        openSection(1, evidence)
        // The numeric score tile was removed from the profile list (evidence lines carry the standing).
        compose.onNodeWithText("12 Bewertungen · Konfidenz 70% · zuletzt vor 3 Tagen").assertIsDisplayed()
        compose.onNodeWithText("Wird trainiert: Konnektoren (41%)").assertIsDisplayed()
        compose.onAllNodesWithText("Noch keine Bewertung – was hier zählt, entsteht aus deinen Antworten.")
            .assertCountEquals(skills.size - 1)
        compose.onAllNodesWithText("noch keine Daten").assertCountEquals(skills.size - 1)
    }

    @Test
    fun everyDocumentedDimensionIsPresent() {
        // The spec names ten dimensions; the tenth (Kollokationen) must exist as a real domain,
        // not be folded into Wortschatz. One rated skill so the rows actually render.
        check(C1SkillDomain.entries.size == 10) {
            "expected ten documented dimensions, found ${C1SkillDomain.entries.size}"
        }
        val evidence = C1SkillDomain.entries.map { skill ->
            if (skill == C1SkillDomain.SPEAKING) snapshot(skill, count = 2, score = 70) else snapshot(skill)
        }
        openSection(1, evidence)
        compose.onAllNodesWithText("Kollokationen").assertCountEquals(1)
    }

    @Test
    fun planShowsThreeSessionsAndKeepsThePathsSeparate() {
        val evidence = C1SkillDomain.entries.map { skill ->
            if (skill == C1SkillDomain.GRAMMAR) snapshot(skill, count = 3, score = 41) else snapshot(skill)
        }
        openSection(2, evidence)
        compose.onNodeWithText("NÄCHSTE 3 SESSIONS").assertIsDisplayed()
        compose.onNodeWithText("1. Fokus Grammatik").assertIsDisplayed()
        compose.onNodeWithText("2. Fokus Sprechen").assertIsDisplayed()
        compose.onNodeWithText("3. Fokus Hörverstehen").assertIsDisplayed()
        compose.onAllNodesWithText("THEMENPFADE").assertCountEquals(1)
        compose.onNodeWithText("Das sind Prioritäten, keine festen Termine – du kannst den Plan jederzeit anpassen.")
            .assertIsDisplayed()
    }

    @Test
    fun coachPriorityExplainsWhyItMatters() {
        openSection(3, C1SkillDomain.entries.map { snapshot(it) }, currentPriorityDe = "Argumentation schärfen")
        compose.onNodeWithText("AKTUELLE PRIORITÄT").assertIsDisplayed()
        compose.onNodeWithText("Argumentation schärfen").assertIsDisplayed()
        compose.onNodeWithText("WARUM DAS WICHTIG IST").assertIsDisplayed()
    }

    @Test
    fun coachPriorityWithoutStandingPriorityUsesRealEvidence() {
        val evidence = C1SkillDomain.entries.map { skill ->
            if (skill == C1SkillDomain.WRITING) {
                snapshot(skill, count = 5, score = 38, confidence = 0.6f)
            } else {
                snapshot(skill)
            }
        }
        openSection(3, evidence)
        compose.onNodeWithText("Fokus Schreiben").assertIsDisplayed()
        compose.onNodeWithText("WARUM DAS WICHTIG IST").assertIsDisplayed()
        compose.onNodeWithText("5 Bewertungen · Konfidenz 60%", substring = true).assertIsDisplayed()
    }
}
