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
 * Structural ordering invariants of the SRS prioritizer (master-spec §14 vocabulary
 * engine, lane G scheduling). The tiered priority scheme is documented in
 * SrsCardPrioritizer: due reviews outrank new introductions structurally (priority
 * 1000+ vs at most 48), and frequency/collocation boosts apply to new cards only.
 * These tests pin the structure, not the exact tuning numbers - except where the
 * comment contract names them.
 */
class SrsPrioritizerOrderingTest {

    private val now = 1_800_000_000_000L

    private fun card(id: String, diagram: VisualDiagramType = VisualDiagramType.ARGUMENT_PYRAMID) =
        C1VocabCard(
            id = id,
            pillar = C1Pillar.NOMEN_VERB,
            expression = "Ausdruck $id",
            grammarTag = "Nomen-Verb",
            register = "formell",
            meaningEn = "expression $id",
            exampleDe = "Beispielsatz für $id.",
            trapWarning = "",
            visualHint = "",
            diagramType = diagram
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

    private fun dueState(cardId: String) = SrsCardStateEntity(
        cardId = cardId,
        stabilityDays = 3f,
        difficulty = 5f,
        repetitions = 2,
        lapses = 0,
        nextReviewAt = now - 60_000L,
        lastQuality = 3,
        lastReviewedAt = now - 3 * 86_400_000L
    )

    private fun futureState(cardId: String) = SrsCardStateEntity(
        cardId = cardId,
        stabilityDays = 30f,
        difficulty = 3f,
        repetitions = 5,
        lapses = 0,
        nextReviewAt = now + 30 * 86_400_000L,
        lastQuality = 4,
        lastReviewedAt = now - 86_400_000L
    )

    private fun project(cards: List<C1VocabCard>, states: List<SrsCardStateEntity>) =
        prioritizeSrsCards(
            mergedVocab = cards,
            srsStates = states,
            snapshots = listOf(snapshot()),
            now = now,
            vocabularyRanker = null,
            learningObservations = emptyList(),
            unresolvedMistakes = emptyList()
        )

    @Test
    fun `due review outranks every new introduction structurally`() {
        val due = card("due")
        val fresh = card("fresh", VisualDiagramType.COLLOCATION_NETWORK)
        val p = project(listOf(fresh, due), listOf(dueState("due")))
        val dueCard = p.orderedSrs.first { it.card.id == "due" }
        val newCard = p.orderedSrs.first { it.card.id == "fresh" }
        assertTrue("due review priority ${dueCard.priorityScore} must sit in the 1000+ tier", dueCard.priorityScore >= 1000f)
        assertTrue("new introduction priority ${newCard.priorityScore} must stay in the low tier", newCard.priorityScore <= 48f)
    }

    @Test
    fun `due and new counts split reviews from introductions`() {
        val due = card("due")
        val fresh = card("fresh")
        val future = card("future")
        val p = project(listOf(due, fresh, future), listOf(dueState("due"), futureState("future")))
        assertEquals(2, p.dueCount)
        assertEquals("only cards with an SRS row count as overdue reviews", 1, p.reviewDueCount)
        assertEquals("fresh profile cards are introductions, not overdue", 1, p.newCardsCount)
        assertEquals("scheduled card not yet due is counted nowhere", 3, p.orderedSrs.size)
    }

    @Test
    fun `collocation boost applies to new cards only`() {
        val plain = card("plain")
        val colloc = card("colloc", VisualDiagramType.COLLOCATION_NETWORK)
        val p = project(listOf(plain, colloc), emptyList())
        val plainScore = p.orderedSrs.first { it.card.id == "plain" }.priorityScore
        val collocScore = p.orderedSrs.first { it.card.id == "colloc" }.priorityScore
        assertEquals("collocation network cards enter 2 points ahead", plainScore + 2f, collocScore, 0.001f)
    }

    @Test
    fun `output is sorted by review tier then descending priority`() {
        val cards = (1..6).map { card("c$it") }
        val states = listOf(dueState("c2"), futureState("c4"))
        val p = project(cards, states).orderedSrs
        for (i in 0 until p.size - 1) {
            val a = p[i]
            val b = p[i + 1]
            assertTrue(
                "tier must not increase: ${a.reviewPriorityTier} -> ${b.reviewPriorityTier}",
                a.reviewPriorityTier <= b.reviewPriorityTier
            )
            if (a.reviewPriorityTier == b.reviewPriorityTier) {
                assertTrue(
                    "within a tier priority must not rise: ${a.priorityScore} -> ${b.priorityScore}",
                    a.priorityScore >= b.priorityScore
                )
            }
        }
    }
}
