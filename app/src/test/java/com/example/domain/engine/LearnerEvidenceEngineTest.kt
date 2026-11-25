package com.example.domain.engine

import com.example.data.local.LearningObservationEntity
import com.example.data.local.MistakeLedgerEntity
import com.example.domain.model.C1SkillDomain
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

/**
 * Learner-state and evidence pipeline (spec 25 Nov 2026): the engine must answer
 * the coach's seven questions from longitudinal evidence only, draw conclusions
 * only above stated sample-size thresholds, and carry the evidence behind each
 * claim in the answer itself.
 */
class LearnerEvidenceEngineTest {

    private val now = 1_800_000_000_000L

    private fun observation(
        id: String,
        skill: C1SkillDomain,
        score: Int,
        ageDays: Long,
        valid: Boolean = true
    ) = LearningObservationEntity(
        observationId = id,
        sessionId = "s-$id",
        taskType = skill.id,
        itemVersion = "v1",
        pillarId = null,
        scorePercent = score,
        dimensionsJson = "{}",
        rawEvidenceJson = "{}",
        evaluatorVersion = "test",
        confidence = 0.9f,
        isValid = valid,
        validityReason = null,
        promptId = null,
        recordingUri = null,
        createdAt = now - ageDays * 86_400_000L,
        skillId = skill.id
    )

    private fun mistake(
        key: String,
        occurrences: Int,
        remediationPasses: Int = 0,
        resolved: Boolean = false
    ) = MistakeLedgerEntity(
        mistakeKey = key,
        sourceItemId = "item-$key",
        pillarId = "praxis",
        archetypeId = "tempus-$key",
        contextSnippet = "Ich $key gestern",
        wrongChoice = "gehe",
        correctForm = "ging",
        explanationDe = "Präteritum verwenden.",
        occurrences = occurrences,
        remediationPasses = remediationPasses,
        isResolved = resolved,
        lastSeenAt = now
    )

    @Test
    fun `insufficient data flag when fewer than three scored observations`() {
        val report = LearnerEvidenceEngine.build(
            observations = listOf(observation("a", C1SkillDomain.TRANSFER, 40, 1)),
            mistakes = emptyList(),
            nowMillis = now
        )
        assertTrue(report.insufficientData)
        assertTrue(report.struggles.isEmpty())
    }

    @Test
    fun `struggle only claimed with enough recent observations below threshold`() {
        val weak = (1..3).map { observation("w$it", C1SkillDomain.READING, 50, 1) }
        val strong = (1..3).map { observation("s$it", C1SkillDomain.LISTENING, 90, 1) }
        val report = LearnerEvidenceEngine.build(weak + strong, emptyList(), now)
        assertEquals(listOf(C1SkillDomain.READING), report.struggles.map { it.skill })
        assertTrue(report.struggles.first().basisDe.contains("3 bewertete Beobachtungen"))
    }

    @Test
    fun `repeated mistakes after remediation diagnose knowledge gap`() {
        val report = LearnerEvidenceEngine.build(
            observations = (1..4).map { observation("o$it", C1SkillDomain.TRANSFER, 80, 1) },
            mistakes = listOf(mistake("tempus", occurrences = 3, remediationPasses = 2)),
            nowMillis = now
        )
        assertNotNull(report.diagnosis)
        assertTrue(report.diagnosis!!.answerDe.contains("Wissenslücke"))
        assertEquals(1, report.recurringMistakes.size)
        assertTrue(report.recurringMistakes.first().basisDe.contains("ging"))
    }

    @Test
    fun `fresh unremediated mistakes diagnose retrieval problem`() {
        val report = LearnerEvidenceEngine.build(
            observations = (1..4).map { observation("o$it", C1SkillDomain.TRANSFER, 80, 1) },
            mistakes = listOf(mistake("kasus", occurrences = 2)),
            nowMillis = now
        )
        assertTrue(report.diagnosis!!.answerDe.contains("Abrufproblem"))
    }

    @Test
    fun `month improvement reported only when recent beats month average`() {
        val improving = (1..3).map { observation("r$it", C1SkillDomain.WRITING, 85, 2) } +
            (1..3).map { observation("m$it", C1SkillDomain.WRITING, 60, 20) }
        val report = LearnerEvidenceEngine.build(improving, emptyList(), now)
        assertEquals(1, report.improvements.size)
        assertTrue(report.improvements.first().answerDe.contains("WRITING") ||
            report.improvements.first().answerDe.contains("WRITING") ||
            report.improvements.first().answerDe.contains("Schreiben"))
    }

    @Test
    fun `over-practice and stop-practicing only for dominant well-scored skill`() {
        val dominant = (1..9).map { observation("d$it", C1SkillDomain.VOCABULARY, 90, 2) }
        val other = (1..3).map { observation("t$it", C1SkillDomain.TRANSFER, 60, 2) }
        val report = LearnerEvidenceEngine.build(dominant + other, emptyList(), now)
        assertEquals(C1SkillDomain.VOCABULARY, report.overPracticed?.skill)
        assertEquals(C1SkillDomain.VOCABULARY, report.stopPracticing?.skill)
    }

    @Test
    fun `no over-practice claim while skill still weak`() {
        val dominant = (1..9).map { observation("d$it", C1SkillDomain.VOCABULARY, 55, 2) }
        val other = (1..3).map { observation("t$it", C1SkillDomain.TRANSFER, 60, 2) }
        val report = LearnerEvidenceEngine.build(dominant + other, emptyList(), now)
        assertNull(report.overPracticed)
        assertNull(report.stopPracticing)
    }

    @Test
    fun `tomorrow rationale cites evidence not randomness`() {
        val weak = (1..3).map { observation("w$it", C1SkillDomain.READING, 40, 1) }
        val strong = (1..3).map { observation("s$it", C1SkillDomain.LISTENING, 90, 1) }
        val report = LearnerEvidenceEngine.build(
            weak + strong, emptyList(), now,
            plannedSkillMix = listOf(C1SkillDomain.READING)
        )
        assertTrue(report.tomorrowRationaleDe.contains("READING") || report.tomorrowRationaleDe.contains("Leseverstehen"))
        assertFalse(report.tomorrowRationaleDe.isBlank())
    }

    @Test
    fun `tomorrow rationale stays honest without evidence`() {
        val report = LearnerEvidenceEngine.build(emptyList(), emptyList(), now)
        assertTrue(report.tomorrowRationaleDe.contains("noch nicht"))
    }

    @Test
    fun `invalid observations never count as evidence`() {
        val invalid = (1..4).map { observation("i$it", C1SkillDomain.READING, 20, 1, valid = false) }
        val report = LearnerEvidenceEngine.build(invalid, emptyList(), now)
        assertTrue(report.insufficientData)
        assertTrue(report.struggles.isEmpty())
    }
}
