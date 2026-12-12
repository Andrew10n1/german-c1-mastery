package com.example

import com.example.data.local.SrsCardStateEntity
import com.example.domain.engine.PillarDiagnosticSnapshot
import com.example.domain.engine.PillarStatusTag
import com.example.domain.engine.prioritizeSrsCards
import com.example.domain.model.C1Pillar
import com.example.domain.model.C1VocabCard
import com.example.domain.model.VisualDiagramType
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

/**
 * Short-session recall floor (3 Dec 2026, Instinct; SHSVL release spec v1
 * items 3+4, model-only, weak-to-medium evidence): sessions under 25 minutes
 * rank scheduled cards NEARLY-LOST-FIRST (recall ascending, matching VocabSrsSlice
 * NEARLY_LOST_FIRST - the model's only winning arm) and defer cards below the
 * floor to the end.
 * The floor is a parameter and defaults OFF until the SHSVL sweep lands.
 */
class ShortSessionRecallFloorTest {

    private val now = 1_800_000_000_000L
    private val day = 86_400_000L

    private fun card(id: String) = C1VocabCard(
        id = id,
        pillar = C1Pillar.NOMEN_VERB,
        expression = "Ausdruck $id",
        grammarTag = "Nomen-Verb",
        register = "formell",
        meaningEn = "expression $id",
        exampleDe = "Beispielsatz für $id.",
        trapWarning = "",
        visualHint = "",
        diagramType = VisualDiagramType.ARGUMENT_PYRAMID
    )

    private fun snapshot() = PillarDiagnosticSnapshot(
        pillar = C1Pillar.NOMEN_VERB,
        mastery = 55f,
        confidenceSigma = 12f,
        targetDifficultyTier = 2,
        roiScore = 30f,
        roiSharePercent = 10,
        isParetoVital20 = false,
        urgencyScore = 10f,
        statusTag = PillarStatusTag.DEVELOPING,
        attemptsCount = 12,
        accuracyPercent = 70,
        visualSlidesCompleted = 3,
        unresolvedMistakesCount = 0,
        aiSlidesAddedCount = 0
    )

    /** Due card with high stability, reviewed yesterday: high recall. */
    private fun highRecallState(cardId: String) = SrsCardStateEntity(
        cardId = cardId,
        stabilityDays = 60f,
        difficulty = 4f,
        repetitions = 6,
        lapses = 0,
        nextReviewAt = now - 60_000L,
        lastQuality = 4,
        lastReviewedAt = now - day
    )

    /** Due card with medium stability, 20 days out: recall about 0.75. */
    private fun midRecallState(cardId: String) = SrsCardStateEntity(
        cardId = cardId,
        stabilityDays = 6f,
        difficulty = 5f,
        repetitions = 3,
        lapses = 0,
        nextReviewAt = now - 14 * day,
        lastQuality = 4,
        lastReviewedAt = now - 20 * day
    )

    /** Due card with tiny stability, unreviewed for a month: recall far below 0.6. */
    private fun lowRecallState(cardId: String) = SrsCardStateEntity(
        cardId = cardId,
        stabilityDays = 1f,
        difficulty = 8f,
        repetitions = 1,
        lapses = 2,
        nextReviewAt = now - 60_000L,
        lastQuality = 1,
        lastReviewedAt = now - 30 * day
    )

    private fun order(
        floor: Float?
    ): List<String> {
        val cards = listOf(card("low"), card("new"), card("high"))
        val states = listOf(lowRecallState("low"), highRecallState("high"))
        return prioritizeSrsCards(
            mergedVocab = cards,
            srsStates = states,
            snapshots = listOf(snapshot()),
            now = now,
            vocabularyRanker = null,
            learningObservations = emptyList(),
            unresolvedMistakes = emptyList(),
            shortSessionRecallFloor = floor
        ).orderedSrs.map { it.card.id }
    }

    @Test
    fun floorDefaultsToTheSweepValue() {
        // SHSVL floor sweep (4 Dec 2026, model-only): 0.7, still a config parameter.
        assertEquals(0.7f, com.example.domain.engine.SrsSchedulingConfig().shortSessionRecallFloor!!, 0.001f)
    }

    @Test
    fun noFloorKeepsLegacyOrder() {
        // Legacy: both due cards outrank the new introduction.
        val ids = order(floor = null)
        assertEquals("new", ids.last())
    }

    @Test
    fun floorAppliesAtEverySessionLength() {
        // The 25-minute gate was removed 4 Dec 2026 and the dead
        // plannedSessionMinutes parameter with it (5 Dec 2026 audit): the floor
        // no longer takes any session-length input, so it cannot gate.
        val ids = order(floor = 0.6f)
        assertEquals("high first", "high", ids.first())
        assertEquals("low last", "low", ids.last())
    }

    @Test
    fun shortSessionDefersBelowFloorCardsToTheEnd() {
        val ids = order(floor = 0.6f)
        assertEquals("high", ids.first())
        assertEquals("low", ids.last())
        assertTrue(ids.indexOf("new") < ids.indexOf("low"))
    }

    @Test
    fun notYetDueScheduledCardsDoNotStarveNewIntroductions() {
        // Regression (5 Dec 2026, lane G audit): in recall-floor mode a
        // scheduled card that was NOT yet due used to outrank every new
        // introduction, so a card at 98% recall blocked new vocabulary.
        // Due reviews stay first, introductions second, not-yet-due third.
        val notDue = SrsCardStateEntity(
            cardId = "notdue",
            stabilityDays = 60f,
            difficulty = 4f,
            repetitions = 6,
            lapses = 0,
            nextReviewAt = now + 30 * day,
            lastQuality = 4,
            lastReviewedAt = now - day
        )
        val ids = prioritizeSrsCards(
            mergedVocab = listOf(card("notdue"), card("new"), card("high")),
            srsStates = listOf(notDue, highRecallState("high")),
            snapshots = listOf(snapshot()),
            now = now,
            vocabularyRanker = null,
            learningObservations = emptyList(),
            unresolvedMistakes = emptyList(),
            shortSessionRecallFloor = 0.6f
        ).orderedSrs.map { it.card.id }
        assertEquals("due review first", "high", ids.first())
        assertEquals("new introduction before the not-yet-due card",
            listOf("high", "new", "notdue"), ids)
    }

    @Test
    fun shortSessionServesNearlyLostBeforeSecure() {
        // Above the floor the card CLOSEST to being lost comes first
        // (NEARLY_LOST_FIRST): mid (about 75%) before high (about 100%).
        val cards = listOf(card("low"), card("new"), card("high"), card("mid"))
        val states = listOf(lowRecallState("low"), highRecallState("high"), midRecallState("mid"))
        val ids = prioritizeSrsCards(
            mergedVocab = cards,
            srsStates = states,
            snapshots = listOf(snapshot()),
            now = now,
            vocabularyRanker = null,
            learningObservations = emptyList(),
            unresolvedMistakes = emptyList(),
            shortSessionRecallFloor = 0.5f
        ).orderedSrs.map { it.card.id }
        assertEquals("mid", ids.first())
        assertTrue(ids.indexOf("mid") < ids.indexOf("high"))
        assertEquals("low", ids.last())
    }

    @Test
    fun belowFloorBacklogAfterABreakGoesAheadOfNewCards() {
        // 12 Dec 2026 engine audit, finding 5: eight or more lost cards are a backlog, not a tail.
        val lost = (1..com.example.domain.engine.BELOW_FLOOR_BACKLOG).map { "lost$it" }
        val cards = lost.map { card(it) } + card("new") + card("high")
        val states = lost.mapIndexed { i, id ->
            lowRecallState(id).copy(lastReviewedAt = now - (10L + i) * day)
        } + highRecallState("high")
        val ids = prioritizeSrsCards(
            mergedVocab = cards,
            srsStates = states,
            snapshots = listOf(snapshot()),
            now = now,
            vocabularyRanker = null,
            learningObservations = emptyList(),
            unresolvedMistakes = emptyList(),
            shortSessionRecallFloor = 0.7f
        ).orderedSrs.map { it.card.id }
        assertEquals("due above-floor review still first", "high", ids.first())
        assertEquals("new card waits behind the backlog", "new", ids.last())
        // Most salvageable first: the most recently reviewed lost card has the highest recall.
        assertEquals("lost1", ids[1])
    }
}
