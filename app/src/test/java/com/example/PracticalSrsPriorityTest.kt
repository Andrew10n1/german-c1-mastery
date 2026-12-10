package com.example

import com.example.data.local.SrsCardStateEntity
import com.example.domain.engine.PillarDiagnosticSnapshot
import com.example.domain.engine.PillarStatusTag
import com.example.domain.engine.prioritizeSrsCards
import com.example.domain.model.C1Pillar
import com.example.domain.model.C1VocabCard
import com.example.domain.model.VisualDiagramType
import com.example.domain.vocabulary.VocabularyFrequencyRanker
import org.junit.Assert.assertEquals
import org.junit.Test

/** 10 Dec 2026: due > practical new > more frequent non-practical new; frequency orders inside each group. Synthetic cards and ranks. */
class PracticalSrsPriorityTest {
    private val now = 1_800_000_000_000L

    private fun card(id: String, word: String, register: String) = C1VocabCard(
        id = id, pillar = C1Pillar.NOMEN_VERB, expression = word, grammarTag = "Nomen", register = register,
        meaningEn = "m", exampleDe = "Beispiel $word.", trapWarning = "", visualHint = "",
        diagramType = VisualDiagramType.ARGUMENT_PYRAMID
    )

    private fun snapshot() = PillarDiagnosticSnapshot(
        pillar = C1Pillar.NOMEN_VERB, mastery = 55f, confidenceSigma = 12f, targetDifficultyTier = 2, roiScore = 30f,
        roiSharePercent = 10, isParetoVital20 = false, urgencyScore = 10f, statusTag = PillarStatusTag.DEVELOPING,
        attemptsCount = 12, accuracyPercent = 70, visualSlidesCompleted = 3, unresolvedMistakesCount = 0, aiSlidesAddedCount = 0
    )

    private fun dueState(id: String) = SrsCardStateEntity(
        cardId = id, stabilityDays = 3f, difficulty = 5f, repetitions = 2, lapses = 0,
        nextReviewAt = now - 60_000L, lastQuality = 3, lastReviewedAt = now - 3 * 86_400_000L
    )

    private fun order(cards: List<C1VocabCard>, states: List<SrsCardStateEntity>, ranker: VocabularyFrequencyRanker?) =
        prioritizeSrsCards(cards, states, listOf(snapshot()), now, ranker, emptyList(), emptyList()).orderedSrs.map { it.card.id }

    private val ranker = VocabularyFrequencyRanker(mapOf("haeufig" to 100, "mittel" to 3000, "selten" to 9000))

    @Test fun dueThenPracticalNewThenMoreFrequentNonPractical() {
        val cards = listOf(
            card("plain_freq", "haeufig", "neutral / Recht"),
            card("practical_rare", "selten", "umgangssprachlich / Alltag"),
            card("due", "mittel", "neutral / Recht")
        )
        assertEquals(listOf("due", "practical_rare", "plain_freq"), order(cards, listOf(dueState("due")), ranker))
    }

    @Test fun frequencyOrdersInsideThePracticalGroup() {
        val cards = listOf(
            card("p_rare", "selten", "formell / Arbeit"),
            card("p_freq", "haeufig", "neutral / Sport"),
            card("plain", "mittel", "neutral / Recht")
        )
        assertEquals(listOf("p_freq", "p_rare", "plain"), order(cards, emptyList(), ranker))
    }

    @Test fun withoutPracticalCardsFrequencyOrderIsUnchanged() {
        val cards = listOf(card("b", "selten", "neutral / Recht"), card("a", "haeufig", "neutral / Recht"))
        assertEquals(listOf("a", "b"), order(cards, emptyList(), ranker))
    }

    @Test fun practicalDueCardGetsNoBoostOverOtherDueCards() {
        val cards = listOf(card("due_plain", "mittel", "neutral / Recht"), card("due_practical", "mittel", "neutral / Sport"))
        val p = prioritizeSrsCards(cards, listOf(dueState("due_plain"), dueState("due_practical")), listOf(snapshot()), now, ranker, emptyList(), emptyList()).orderedSrs
        assertEquals(p[0].priorityScore, p[1].priorityScore, 0.001f)
    }
}
