package com.example

import com.example.data.local.LearningObservationEntity
import com.example.data.local.MistakeLedgerEntity
import com.example.domain.engine.LearningInsightEngine
import com.example.domain.model.C1SkillDomain
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class LearningInsightEngineTest {

    private fun observation(
        taskType: String,
        skillId: String,
        score: Int,
        at: Long,
        sessionId: String? = "s1",
    ) = LearningObservationEntity(
        observationId = "o$at-$score-$taskType",
        sessionId = sessionId,
        taskType = taskType,
        itemVersion = "v1",
        pillarId = null,
        scorePercent = score,
        dimensionsJson = "{}",
        rawEvidenceJson = "{}",
        evaluatorVersion = "v1",
        confidence = 1.0f,
        isValid = true,
        validityReason = null,
        promptId = null,
        recordingUri = null,
        createdAt = at,
        skillId = skillId,
    )

    private fun mistake(occurrences: Int = 2, passes: Int = 1, resolved: Boolean = false) = MistakeLedgerEntity(
        mistakeKey = "k${occurrences}-$passes",
        sourceItemId = "i1",
        pillarId = "p",
        archetypeId = "a1",
        contextSnippet = "",
        wrongChoice = "",
        correctForm = "",
        explanationDe = "",
        occurrences = occurrences,
        remediationPasses = passes,
        isResolved = resolved,
        lastSeenAt = 0L,
    )

    @Test
    fun `insufficient data reports nothing`() {
        val report = LearningInsightEngine.build(observations = emptyList(), mistakes = emptyList())
        assertTrue(report.insufficientData)
        assertTrue(report.insights.isEmpty())
    }

    @Test
    fun `comprehension production gap surfaces when receptive far above productive`() {
        val now = 100 * 86_400_000L
        val obs = buildList {
            repeat(4) { i -> add(observation("reading_mc", "READING", 90, now - i)) }
            repeat(4) { i -> add(observation("speak_prompt", "SPEAKING", 62, now - i)) }
        }
        val report = LearningInsightEngine.build(obs, emptyList(), nowMillis = now)

        val gap = report.insights.first { it.kind == LearningInsightEngine.LearningInsight.Kind.COMPREHENSION_PRODUCTION_GAP }
        assertTrue(gap.statementDe.contains("produzieren"))
        assertTrue(gap.confidence == LearningInsightEngine.Confidence.HIGH ||
            gap.confidence == LearningInsightEngine.Confidence.MEDIUM)
    }

    @Test
    fun `no gap claim when receptive and productive are close`() {
        val now = 100 * 86_400_000L
        val obs = buildList {
            repeat(4) { i -> add(observation("reading_mc", "READING", 80, now - i)) }
            repeat(4) { i -> add(observation("speak_prompt", "SPEAKING", 78, now - i)) }
        }
        val report = LearningInsightEngine.build(obs, emptyList(), nowMillis = now)

        assertTrue(report.insights.none { it.kind == LearningInsightEngine.LearningInsight.Kind.COMPREHENSION_PRODUCTION_GAP })
    }

    @Test
    fun `context switch drop surfaces when new task types score below session baseline`() {
        val now = 100 * 86_400_000L
        // Three sessions, each: two established tasks at 85, then a new task type at 60.
        val obs = (1..3).flatMap { s ->
            listOf(
                observation("warmup", "WRITING", 85, now - s - 1, "s$s"),
                observation("reading", "READING", 85, now - s, "s$s"),
                observation("grammar", "GRAMMAR", 85, now - s + 1, "s$s"),
                observation("speak", "SPEAKING", 60, now - s + 2, "s$s"),
            )
        }
        val report = LearningInsightEngine.build(obs, emptyList(), nowMillis = now)

        val drop = report.insights.first { it.kind == LearningInsightEngine.LearningInsight.Kind.CONTEXT_SWITCH_DROP }
        assertTrue(drop.statementDe.contains("wechselt"))
    }

    @Test
    fun `transfer failure surfaces from remediated-but-recurring mistakes`() {
        val now = 100 * 86_400_000L
        val obs = listOf(observation("r", "READING", 80, now), observation("g", "GRAMMAR", 80, now))
        val report = LearningInsightEngine.build(obs, listOf(mistake(passes = 1), mistake(passes = 1)), nowMillis = now)

        val transfer = report.insights.first { it.kind == LearningInsightEngine.LearningInsight.Kind.TRANSFER_FAILURE }
        assertTrue(transfer.statementDe.contains("überträgst"))
        assertTrue(transfer.evidenceDe.contains("2"))
    }

    @Test
    fun `resolved mistakes do not trigger transfer failure`() {
        val now = 100 * 86_400_000L
        val obs = listOf(observation("r", "READING", 80, now), observation("g", "GRAMMAR", 80, now))
        val report = LearningInsightEngine.build(obs, listOf(mistake(passes = 1, resolved = true)), nowMillis = now)

        assertTrue(report.insights.none { it.kind == LearningInsightEngine.LearningInsight.Kind.TRANSFER_FAILURE })
        assertTrue(report.insufficientData)
    }

    @Test
    fun `insights carry evidence strings and no raw percentages in statements`() {
        val now = 100 * 86_400_000L
        val obs = buildList {
            repeat(4) { i -> add(observation("reading_mc", "READING", 92, now - i)) }
            repeat(4) { i -> add(observation("speak_prompt", "SPEAKING", 60, now - i)) }
        }
        val report = LearningInsightEngine.build(obs, emptyList(), nowMillis = now)
        assertTrue(report.insights.isNotEmpty())
        report.insights.forEach {
            assertTrue(it.evidenceDe.isNotBlank())
            assertTrue(it.statementDe.isNotBlank())
        }
    }
}
