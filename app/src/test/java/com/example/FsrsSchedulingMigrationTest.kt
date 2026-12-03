package com.example

import com.example.data.local.SrsCardStateEntity
import com.example.domain.engine.FsrsScheduler
import com.example.domain.engine.SrsSchedulingConfig
import com.example.domain.engine.VocabularySrsRollout
import com.example.domain.engine.prioritizeSrsCards
import com.example.domain.model.C1VocabCard
import com.example.domain.model.C1Pillar
import com.example.domain.model.VisualDiagramType
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

/**
 * 3 Dec 2026, Instinct — FSRS migration (owner decision: FSRS with per-learner
 * target retention decides review timing; SHSVL evidence: the legacy law is
 * over-optimistic for faster-forgetting learners and target retention is a
 * workload dial, default 0.90 with a lower option for low-time learners).
 *
 * Pins:
 *  - an existing legacy row seeds FSRS without a table migration: stability and
 *    difficulty stay in their shared ranges, the next interval is positive, and
 *    rows written before lastReviewedAt existed use the due-date reconstruction
 *  - a lapse (grade 1) shrinks stability and increments the lapse counter
 *  - the due-cliff follows the learner's target retention instead of the
 *    hardcoded 0.90 (SrsCardPrioritizer); the default stays 0.90
 *
 * Pure JVM, no Robolectric; CI is the compile/test proof.
 */
class FsrsSchedulingMigrationTest {

    private val dayMs = 86_400_000L
    private val now = 1_800_000_000_000L

    private fun legacyRow(
        stability: Float,
        difficulty: Float,
        lastReviewedAt: Long,
        nextReviewAt: Long,
        lapses: Int = 0
    ) = SrsCardStateEntity(
        cardId = "card-1",
        stabilityDays = stability,
        difficulty = difficulty,
        repetitions = 3,
        lapses = lapses,
        nextReviewAt = nextReviewAt,
        lastQuality = 3,
        lastReviewedAt = lastReviewedAt
    )

    @Test
    fun legacyRowSeedsFsrsWithoutMigration() {
        // A row written by the legacy model: stability in days, difficulty 1-10.
        val prev = legacyRow(
            stability = 8f, difficulty = 5.2f,
            lastReviewedAt = now - 6 * dayMs, nextReviewAt = now - 1 * dayMs
        )
        val next = VocabularySrsRollout.nextState(prev, quality = 3, nowMs = now, targetRetention = 0.90f)
        assertTrue(next.stabilityDays in 0.1f..120f)
        assertTrue(next.difficulty in 1f..10f)
        assertTrue(next.optimalIntervalDays > 0f)
        // A good recall after a full interval grows stability.
        assertTrue(next.stabilityDays > 8f)
        assertEquals(0, next.lapses)
    }

    @Test
    fun legacyRowWithoutLastReviewedAtUsesDueDateReconstruction() {
        val prev = legacyRow(
            stability = 4f, difficulty = 6f,
            lastReviewedAt = 0L, nextReviewAt = now - 2 * dayMs
        )
        val next = VocabularySrsRollout.nextState(prev, quality = 2, nowMs = now, targetRetention = 0.90f)
        assertTrue(next.stabilityDays in 0.1f..120f)
        assertTrue(next.optimalIntervalDays > 0f)
    }

    @Test
    fun lapseShrinksStabilityAndCounts() {
        val prev = legacyRow(
            stability = 20f, difficulty = 4f,
            lastReviewedAt = now - 10 * dayMs, nextReviewAt = now - 1 * dayMs, lapses = 1
        )
        val next = VocabularySrsRollout.nextState(prev, quality = 1, nowMs = now, targetRetention = 0.90f)
        assertTrue(next.stabilityDays < 20f)
        assertEquals(2, next.lapses)
    }

    @Test
    fun targetRetentionWidensIntervals() {
        val prev = legacyRow(
            stability = 8f, difficulty = 5f,
            lastReviewedAt = now - 6 * dayMs, nextReviewAt = now - 1 * dayMs
        )
        val busy = VocabularySrsRollout.nextState(prev, quality = 3, nowMs = now, targetRetention = 0.80f)
        val thorough = VocabularySrsRollout.nextState(prev, quality = 3, nowMs = now, targetRetention = 0.95f)
        // The workload dial: lower target retention spaces reviews wider.
        assertTrue(busy.optimalIntervalDays > thorough.optimalIntervalDays)
    }

    private fun card(id: String) = C1VocabCard(
        id = id, pillar = C1Pillar.NOMINALISIERUNG, expression = "Ausdruck $id",
        grammarTag = "Verb+Akk", register = "formell", meaningEn = "meaning",
        exampleDe = "Beispielsatz $id", trapWarning = "Tücke", visualHint = "Hinweis",
        diagramType = VisualDiagramType.COLLOCATION_NETWORK
    )

    @Test
    fun dueCliffFollowsTheLearnersTargetRetention() {
        // Legacy retrievability law: r = (1 + (19/81) * elapsed/s) ^ -0.5.
        // s = 10d, elapsed = 13.055d -> r ~= 0.875: due at the 0.90 cliff, fresh at 0.85.
        val state = SrsCardStateEntity(
            cardId = "card-1",
            stabilityDays = 10f,
            difficulty = 5f,
            repetitions = 4,
            lapses = 0,
            nextReviewAt = now + dayMs, // not yet scheduled-due
            lastQuality = 3,
            lastReviewedAt = now - (13.055f * dayMs).toLong()
        )
        val dueAtDefault = prioritizeSrsCards(
            mergedVocab = listOf(card("card-1")),
            srsStates = listOf(state),
            snapshots = emptyList(),
            now = now,
            vocabularyRanker = null,
            learningObservations = emptyList(),
            unresolvedMistakes = emptyList()
        )
        assertTrue("r ~= 0.875 is due at the default 0.90 cliff", dueAtDefault.orderedSrs.first().isDue)

        val freshAtLower = prioritizeSrsCards(
            mergedVocab = listOf(card("card-1")),
            srsStates = listOf(state),
            snapshots = emptyList(),
            now = now,
            vocabularyRanker = null,
            learningObservations = emptyList(),
            unresolvedMistakes = emptyList(),
            targetRetention = 0.85f
        )
        assertFalse("r ~= 0.875 is NOT due for a learner targeting 0.85", freshAtLower.orderedSrs.first().isDue)
    }

    @Test
    fun schedulingConfigDefaultsKeepLegacyBehavior() {
        val config = SrsSchedulingConfig()
        assertFalse(config.useFsrs)
        assertEquals(0.90f, config.targetRetention)
    }
}
