package com.example

import com.example.data.local.MistakeLedgerEntity
import com.example.domain.engine.ControllerDirective
import com.example.domain.engine.DirectiveActionType
import com.example.domain.engine.MasterControlState
import com.example.domain.engine.PillarDiagnosticSnapshot
import com.example.domain.engine.ParetoSummary
import com.example.domain.engine.toProficiencyProfile
import com.example.domain.model.BatchValidationReport
import com.example.domain.model.C1Pillar
import com.example.domain.model.C1SkillDomain
import com.example.domain.model.CognitiveLoadLevel
import com.example.domain.model.ContentAuditReport
import com.example.domain.model.ContextTrack
import com.example.domain.model.ControllerStrategyMode
import com.example.domain.model.PersonalizedLibraryBundle
import com.example.domain.model.SkillEvidenceSnapshot
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

/**
 * The profile/stats surface must show demonstrated proficiency, retired error
 * patterns and remaining weaknesses with evidence - never practice completion.
 * These tests pin the projection contract for the screens build.
 */
class ProficiencyProfileTest {

    private fun mistake(
        key: String,
        pillar: C1Pillar,
        resolved: Boolean,
        passes: Int
    ) = MistakeLedgerEntity(
        mistakeKey = key,
        sourceItemId = "src_$key",
        pillarId = pillar.id,
        archetypeId = "CASE_GOVERNMENT",
        contextSnippet = "Kontext $key",
        wrongChoice = "falsch $key",
        correctForm = "richtig $key",
        explanationDe = "Erklärung $key",
        occurrences = 2,
        remediationPasses = passes,
        isResolved = resolved,
        lastSeenAt = 1000L
    )

    private fun snapshot(pillar: C1Pillar, mastery: Float, attempts: Int) = PillarDiagnosticSnapshot(
        pillar = pillar,
        mastery = mastery,
        confidenceSigma = 8f,
        targetDifficultyTier = 2,
        roiScore = 40f,
        roiSharePercent = 20,
        isParetoVital20 = true,
        urgencyScore = 30f,
        statusTag = com.example.domain.engine.PillarStatusTag.DEVELOPING,
        attemptsCount = attempts,
        accuracyPercent = 61,
        visualSlidesCompleted = 3,
        unresolvedMistakesCount = 1,
        aiSlidesAddedCount = 0
    )

    private fun state(
        skillEvidence: List<SkillEvidenceSnapshot>,
        resolved: List<MistakeLedgerEntity>,
        unresolved: List<MistakeLedgerEntity>,
        pillars: List<PillarDiagnosticSnapshot>
    ) = MasterControlState(
        overallC1Index = 0f,
        cefrLevel = "",
        functionalC1ReadinessPercent = 0,
        examReadinessPercent = 0,
        selectedContextTrack = ContextTrack.GENERAL,
        strategyMode = ControllerStrategyMode.BALANCED_GROWTH,
        cognitiveLoad = CognitiveLoadLevel.UNKNOWN,
        calibrated = false,
        paretoSummary = ParetoSummary(
            vitalPillars = emptyList(),
            vitalGainSharePercent = 0,
            activeMistakesCount = unresolved.size,
            resolvedMistakesCount = resolved.size,
            prunedItemsCount = 0,
            minutesSavedByPruning = 0,
            aiAddedContentCount = 0,
            headlineSummary = ""
        ),
        pillarSnapshots = pillars,
        stagesRoadmap = emptyList(),
        prioritizedRepoUnits = emptyList(),
        personalizedLibrary = PersonalizedLibraryBundle(
            contentAudit = ContentAuditReport("", "", emptyList(), emptyList(), emptyList()),
            validationReport = BatchValidationReport(
                batchName = "",
                totalExercises = 0,
                scenarioFamiliesCount = 0,
                skillsCovered = emptyMap(),
                contextDistribution = emptyMap(),
                difficultyDistribution = emptyMap(),
                duplicatesDetected = 0,
                qualityChecksCompleted = emptyList(),
                missingAudioAssets = emptyList(),
                integrationStatus = ""
            ),
            scenarioFamilies = emptyList(),
            exercises = emptyList()
        ),
        prioritizedPersonalizedExercises = emptyList(),
        conversations = emptyList(),
        mediations = emptyList(),
        footballScenarios = emptyList(),
        errorStats = emptyList(),
        dominantErrorArchetype = null,
        unresolvedMistakes = unresolved,
        resolvedMistakes = resolved,
        prunedItems = emptyList(),
        directive = ControllerDirective(
            actionType = DirectiveActionType.LAUNCH_TARGETED_DRILL,
            headline = "t",
            rationale = "r",
            badgeText = "",
            roiBadgeText = "",
            targetPillar = C1Pillar.RHETORIK,
            targetModuleId = null,
            estimatedMinutes = 15
        ),
        orderedModules = emptyList(),
        orderedSrsCards = emptyList(),
        dueSrsCount = 0,
        dailyGoalMinutes = 15,
        minutesToday = 0,
        streakDays = 0,
        totalXp = 0,
        aiDiagnosticBriefing = "",
        skillEvidence = skillEvidence
    )

    @Test
    fun `demonstrated competencies require repeated valid scored evidence`() {
        val strong = SkillEvidenceSnapshot(
            skill = C1SkillDomain.LISTENING,
            assessmentCount = 3,
            averageScorePercent = 82,
            latestScorePercent = 85,
            recentChangePoints = 4,
            meanConfidence = 0.8f,
            lastObservedAt = 500L,
            primaryPillar = C1Pillar.SATZGEFUEGE,
            weakestDimension = null,
            weakestDimensionScorePercent = null
        )
        val thin = strong.copy(
            skill = C1SkillDomain.SPEAKING,
            assessmentCount = 1,
            averageScorePercent = 95
        )
        val weak = strong.copy(
            skill = C1SkillDomain.WRITING,
            assessmentCount = 4,
            averageScorePercent = 55
        )
        val profile = state(listOf(strong, thin, weak), emptyList(), emptyList(), emptyList())
            .toProficiencyProfile(now = 42L)

        assertEquals(1, profile.demonstratedCompetencies.size)
        val comp = profile.demonstratedCompetencies.first()
        assertEquals(C1SkillDomain.LISTENING, comp.skill)
        assertTrue(comp.competencyLabelDe.isNotBlank())
        assertEquals(82, comp.averageScorePercent)
        assertEquals(42L, profile.generatedAt)
    }

    @Test
    fun `retired patterns come only from resolved remediated mistakes`() {
        val retired = mistake("m1", C1Pillar.NOMINALISIERUNG, resolved = true, passes = 2)
        val resolvedNotRemediated = mistake("m2", C1Pillar.KONJUNKTIV, resolved = true, passes = 0)
        val open = mistake("m3", C1Pillar.KONJUNKTIV, resolved = false, passes = 1)
        val profile = state(
            skillEvidence = emptyList(),
            resolved = listOf(retired, resolvedNotRemediated),
            unresolved = listOf(open),
            pillars = emptyList()
        ).toProficiencyProfile()

        assertEquals(1, profile.retiredErrorPatterns.size)
        assertEquals("falsch m1", profile.retiredErrorPatterns.first().wrongExample)
        assertEquals("richtig m1", profile.retiredErrorPatterns.first().correctForm)
    }

    @Test
    fun `remaining weaknesses carry evidence and never completion counts`() {
        val open = mistake("m9", C1Pillar.MODALPARTIKELN, resolved = false, passes = 0)
        val pillars = listOf(
            snapshot(C1Pillar.MODALPARTIKELN, mastery = 58f, attempts = 7),
            snapshot(C1Pillar.RHETORIK, mastery = 91f, attempts = 12)
        )
        val profile = state(emptyList(), emptyList(), listOf(open), pillars).toProficiencyProfile()

        assertEquals(1, profile.remainingWeaknesses.size)
        val w = profile.remainingWeaknesses.first()
        assertEquals(C1Pillar.MODALPARTIKELN, w.pillar)
        assertEquals(1, w.openMistakeExamples.size)
        assertEquals("falsch m9", w.openMistakeExamples.first().wrongChoice)
        assertTrue(w.evidenceSummaryDe.contains("ungelöster Fehler"))
        assertTrue(w.evidenceSummaryDe.contains("61 %"))
    }

    @Test
    fun `zero-attempt weakness carries no invented percentage`() {
        val pillars = listOf(
            snapshot(C1Pillar.MODALPARTIKELN, mastery = 52f, attempts = 0)
        )
        val profile = state(emptyList(), emptyList(), emptyList(), pillars).toProficiencyProfile()
        val w = profile.remainingWeaknesses.single()
        assertEquals(0, w.attemptsCount)
        assertFalse(w.evidenceSummaryDe.contains("Schätzung"))
        assertFalse(w.evidenceSummaryDe.contains("%"))
        assertTrue(w.evidenceSummaryDe.contains("noch keine bewerteten Belege"))
        assertFalse(w.evidenceSummaryDe.contains("Genauigkeit"))
    }

    @Test
    fun `assessed weakness keeps demonstrated accuracy label`() {
        val pillars = listOf(
            snapshot(C1Pillar.MODALPARTIKELN, mastery = 52f, attempts = 4)
        )
        val profile = state(emptyList(), emptyList(), emptyList(), pillars).toProficiencyProfile()
        val w = profile.remainingWeaknesses.single()
        assertEquals(4, w.attemptsCount)
        assertTrue(w.evidenceSummaryDe.contains("Genauigkeit 61 %"))
        assertTrue(w.evidenceSummaryDe.contains("4 gültige Belege"))
    }

    @Test
    fun `profile ignores practice-only activity entirely`() {
        val profile = state(emptyList(), emptyList(), emptyList(), emptyList()).toProficiencyProfile()
        assertTrue(profile.demonstratedCompetencies.isEmpty())
        assertTrue(profile.retiredErrorPatterns.isEmpty())
        assertTrue(profile.remainingWeaknesses.isEmpty())
        assertEquals(0, profile.validScoredSkillCount)
    }
}
