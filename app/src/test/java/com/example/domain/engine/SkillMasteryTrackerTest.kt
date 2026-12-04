package com.example.domain.engine

import com.example.data.local.LearningObservationEntity
import com.example.domain.model.C1SkillDomain
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

/**
 * Per-skill EMA mastery tracker (approved 2026-12-03, Instinct): display + plan
 * only, never review timing.
 */
class SkillMasteryTrackerTest {

    private val now = 1_800_000_000_000L
    private val day = 86_400_000L

    private fun observation(
        id: String,
        skill: C1SkillDomain,
        score: Int?,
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
        createdAt = now - ageDays * day,
        skillId = skill.id
    )

    @Test
    fun emptyInputYieldsNoMasteries() {
        assertTrue(SkillMasteryTracker.update(emptyList(), now).isEmpty())
    }

    @Test
    fun invalidAndUnscoredObservationsAreIgnored() {
        val obs = listOf(
            observation("a", C1SkillDomain.GRAMMAR, 40, 1, valid = false),
            observation("b", C1SkillDomain.GRAMMAR, null, 1)
        )
        assertTrue(SkillMasteryTracker.update(obs, now).isEmpty())
    }

    @Test
    fun singleObservationSeedsMasteryAtThatScoreWithLowConfidence() {
        val m = SkillMasteryTracker.update(
            listOf(observation("a", C1SkillDomain.SPEAKING, 55, 0)), now
        ).getValue(C1SkillDomain.SPEAKING)
        assertEquals(55, m.mastery)
        assertEquals(1, m.observations)
        assertTrue(m.confidence > 0.0 && m.confidence < 0.5)
        assertEquals(SkillMasteryTracker.Trend.STABLE, m.trend)
    }

    @Test
    fun recentScoresDominateOldOnesUnlikeAWindowAverage() {
        // Ten old 100s, then three fresh 30s. A plain average would sit near 82;
        // the EMA must follow the recent slump well below that.
        val obs = (1..10).map { observation("old$it", C1SkillDomain.WRITING, 100, 30L - it) } +
            (1..3).map { observation("new$it", C1SkillDomain.WRITING, 30, 3L - it) }
        val m = SkillMasteryTracker.update(obs, now).getValue(C1SkillDomain.WRITING)
        assertTrue("mastery ${m.mastery} should track the recent slump", (m.mastery ?: 100) < 60)
        assertEquals(SkillMasteryTracker.Trend.DECLINING, m.trend)
    }

    @Test
    fun improvingSequenceReportsImproving() {
        val obs = (1..3).map { observation("old$it", C1SkillDomain.READING, 40, 20L - it) } +
            (1..3).map { observation("new$it", C1SkillDomain.READING, 85, 3L - it) }
        val m = SkillMasteryTracker.update(obs, now).getValue(C1SkillDomain.READING)
        assertEquals(SkillMasteryTracker.Trend.IMPROVING, m.trend)
        assertTrue((m.mastery ?: 0) > 60)
    }

    @Test
    fun steadyScoresStayStable() {
        val obs = (1..8).map { observation("o$it", C1SkillDomain.LISTENING, 70 + (it % 2), 10L - it) }
        val m = SkillMasteryTracker.update(obs, now).getValue(C1SkillDomain.LISTENING)
        assertEquals(SkillMasteryTracker.Trend.STABLE, m.trend)
    }

    @Test
    fun irregularSpacingStillDecaysOldEvidence() {
        // One perfect score a month ago, one poor score today: no daily cadence,
        // but the month gap must nearly erase the old score.
        val obs = listOf(
            observation("old", C1SkillDomain.VOCABULARY, 95, 30),
            observation("new", C1SkillDomain.VOCABULARY, 35, 0)
        )
        val m = SkillMasteryTracker.update(obs, now).getValue(C1SkillDomain.VOCABULARY)
        assertTrue("mastery ${m.mastery} should be near the fresh 35", (m.mastery ?: 100) < 50)
    }

    @Test
    fun skillsAreTrackedIndependently() {
        val obs = listOf(
            observation("g1", C1SkillDomain.GRAMMAR, 30, 1),
            observation("g2", C1SkillDomain.GRAMMAR, 32, 0),
            observation("s1", C1SkillDomain.SPEAKING, 90, 1),
            observation("s2", C1SkillDomain.SPEAKING, 92, 0)
        )
        val r = SkillMasteryTracker.update(obs, now)
        assertTrue((r.getValue(C1SkillDomain.GRAMMAR).mastery ?: 100) < 40)
        assertTrue((r.getValue(C1SkillDomain.SPEAKING).mastery ?: 0) > 85)
        assertNull(r[C1SkillDomain.WRITING])
    }

    @Test
    fun confidenceGrowsWithEvidenceAndWeaknessWeightFollows() {
        val few = SkillMasteryTracker.update(
            listOf(observation("a", C1SkillDomain.PRAGMATICS, 40, 0)), now
        ).getValue(C1SkillDomain.PRAGMATICS)
        val many = SkillMasteryTracker.update(
            (1..12).map { observation("o$it", C1SkillDomain.PRAGMATICS, 40, 12L - it) }, now
        ).getValue(C1SkillDomain.PRAGMATICS)
        assertTrue(many.confidence > few.confidence)
        assertTrue(SkillMasteryTracker.weaknessWeight(many) > SkillMasteryTracker.weaknessWeight(few))
        // Strong skill carries almost no weakness weight.
        val strong = SkillMasteryTracker.update(
            (1..12).map { observation("s$it", C1SkillDomain.COLLOCATIONS, 95, 12L - it) }, now
        ).getValue(C1SkillDomain.COLLOCATIONS)
        assertTrue(SkillMasteryTracker.weaknessWeight(strong) < 0.1)
    }

    @Test
    fun sameTimestampObservationsDoNotProduceNaN() {
        val obs = (1..5).map { observation("o$it", C1SkillDomain.TRANSFER, 50 + it, 0) }
        val m = SkillMasteryTracker.update(obs, now).getValue(C1SkillDomain.TRANSFER)
        val mastery = m.mastery ?: error("mastery must be present")
        assertTrue(mastery in 0..100)
        assertTrue(m.confidence in 0.0..1.0)
    }
}
