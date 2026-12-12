package com.example.domain.engine

import com.example.data.local.LearningObservationEntity
import com.example.data.local.MistakeLedgerEntity
import com.example.data.local.SrsCardStateEntity
import com.example.domain.model.C1VocabCard
import com.example.domain.vocabulary.VocabularyFrequencyRanker
import kotlin.math.roundToInt

/** Historic short-session threshold (minutes). No longer gates the floor (applies at every length since 4 Dec 2026). 25 per the SHSVL floor sweep (4 Dec 2026, release spec v1 item 3; 28 also tested safe; model-only). */
const val SHORT_SESSION_MINUTES = 25

/** Below-floor scheduled cards at or above this count are a backlog and go ahead of new introductions (12 Dec 2026). */
const val BELOW_FLOOR_BACKLOG = 8

data class SrsCardProjection(
    val orderedSrs: List<PrioritizedSrsCard>,
    val dueCount: Int,
    val reviewDueCount: Int,
    val newCardsCount: Int
)

fun prioritizeSrsCards(
    mergedVocab: List<C1VocabCard>,
    srsStates: List<SrsCardStateEntity>,
    snapshots: List<PillarDiagnosticSnapshot>,
    now: Long,
    vocabularyRanker: VocabularyFrequencyRanker?,
    learningObservations: List<LearningObservationEntity>,
    unresolvedMistakes: List<MistakeLedgerEntity>,
    // 3 Dec 2026, Instinct: the due-cliff follows the learner's target retention
    // (was hardcoded 0.90 — a learner targeting 0.85 saw no change in due cards).
    targetRetention: Float = 0.90f,
    // Recall-floor mode (SHSVL release spec v1 items 3+4, 4 Dec 2026, Instinct;
    // model-only, OFF unless shortSessionRecallFloor is set): scheduled cards
    // rank by recall ASCENDING (nearly-lost first - the card closest to the
    // floor has the highest marginal value; matches VocabSrsSlice
    // NEARLY_LOST_FIRST, the only winning arm in the model) and cards below
    // the floor defer to the end. New-card introductions keep their middle
    // tier. Applies at every session length since 4 Dec 2026 (the 25-minute
    // gate lost to today's scheduler at 25-30 min, model-only).
    shortSessionRecallFloor: Float? = null
): SrsCardProjection {
        val retentionCliff = targetRetention.coerceIn(0.72f, 0.97f)
        // Recall-floor mode (SHSVL release spec v1 items 3+4, 4 Dec 2026,
        // Instinct; model-only, OFF unless the floor parameter is set): DUE
        // scheduled cards rank nearly-lost-first and below-floor cards defer
        // to the end. This OVERRIDES the reviewPriorityTier sort on purpose -
        // the spec's ordering replaces it.
        val shortSessionFloorPct = shortSessionRecallFloor
            ?.let { (it * 100f).roundToInt().coerceIn(0, 100) }
        val srsMap = srsStates.associateBy { it.cardId }
        val pillarSnapMap = snapshots.associateBy { it.pillar }

        val prioritized = mergedVocab.map { card ->
            val st = srsMap[card.id]
            val snap = pillarSnapMap[card.pillar]
            val retrievability = PsychometricMathEngine.computeCustomSrsRetrievability(st, now)
            val retrievabilityPct = (retrievability * 100f).roundToInt().coerceIn(5, 100)
            val srsUrgency = PsychometricMathEngine.computeCustomSrsUrgency(st, retrievability)
            val isDue = st == null || st.nextReviewAt <= now || retrievability <= retentionCliff

            val pillarRoi = snap?.roiScore ?: 20f
            val aiBoost = if (card.isAiGenerated) 24f else 0f
            val vitalBoost = if (snap?.isParetoVital20 == true) 22f else 0f
            // Frequency backbone: only NEW cards (st == null) get the boost,
            // so due cards keep outranking introduction candidates.
            val freqBoost = if (st == null) {
                vocabularyRanker?.introductionBoost(card.expression) ?: 0f
            } else 0f
            // Module 1 is Critical priority: typed collocation cards enter
            // slightly before other new cards of the same frequency. Total
            // new-card boost stays below any due card's urgency (48f).
            // 10 Dec 2026 (Andrew): practical speech/work/sport cards enter first. 9f beats the
            // whole frequency range (max 8), so frequency orders within each group; the tier
            // structure below still keeps every due card ahead.
            val practicalBoost = if (st == null &&
                com.example.domain.vocabulary.PracticalVocabulary.isPractical(card.register)
            ) 9f else 0f
            val collocationBoost = if (st == null &&
                card.diagramType == com.example.domain.model.VisualDiagramType.COLLOCATION_NETWORK
            ) 2f else 0f
            // Due reviews outrank introductions STRUCTURALLY, not by numeric
            // coincidence: tier 1 is every scheduled card due now, tier 2 the new
            // introductions (base 38 + frequency <= 8 + collocation 2), tier 3 the
            // scheduled cards not yet due. Pillar ROI, vital and AI boosts reorder
            // only within a tier. A pure numeric cap was not enough: adding pillarRoi
            // to new cards let high-ROI-pillar introductions leapfrog due reviews of
            // a lower-ROI pillar (caught by SavedWordSessionInjectionTest), and an
            // exact-48 tie would have kept a new card ahead by list order.
            val scheduledAndDue = st != null && (st.nextReviewAt <= now || retrievability <= retentionCliff)
            val priority = when {
                scheduledAndDue -> 1000f + srsUrgency + pillarRoi * 0.78f + aiBoost + vitalBoost
                st == null -> 38f + freqBoost + collocationBoost + practicalBoost
                else -> srsUrgency + pillarRoi * 0.78f + aiBoost + vitalBoost
            }

            val tag = when {
                card.isAiGenerated -> "AI Custom ROI"
                (st?.lapses ?: 0) >= 2 || (st != null && retrievabilityPct < 75) -> "Retention Rescue ($retrievabilityPct% R)"
                snap?.isParetoVital20 == true -> "80/20 Vital ($retrievabilityPct% R)"
                st == null -> "High-Yield C1"
                isDue -> "${(retentionCliff * 100f).roundToInt()}%-Cliff Due ($retrievabilityPct% R)"
                else -> "Stabil ($retrievabilityPct% R)"
            }
            val masteryStage = com.example.domain.vocabulary.VocabularyMasteryPolicy.stage(card.id, learningObservations, now)
            PrioritizedSrsCard(
                card = card,
                state = st,
                isDue = isDue,
                retrievabilityPercent = retrievabilityPct,
                roiScore = pillarRoi,
                priorityScore = priority,
                controllerTag = tag,
                masteryStage = masteryStage,
                reviewPriorityTier = com.example.domain.vocabulary.VocabularyMasteryPolicy.reviewTier(
                    st,
                    unresolvedMistakes.any { it.sourceItemId == card.id && it.occurrences >= 2 },
                    st != null && retrievabilityPct < 75 && snap?.isParetoVital20 == true,
                    now,
                    masteryStage
                )
            )
        }
        // 12 Dec 2026 engine audit, finding 5: after a break many young cards sit below the floor. Deferring all of
        // them behind every new introduction let the backlog grow while new words kept entering. Once
        // [BELOW_FLOOR_BACKLOG] or more are waiting, below-floor cards come right after the due ones (most
        // salvageable, i.e. highest recall, first) and new cards wait. A few below-floor cards keep the 4 Dec order.
        val belowFloorBacklog = shortSessionFloorPct != null && prioritized.count {
            it.state != null && it.retrievabilityPercent < shortSessionFloorPct
        } >= BELOW_FLOOR_BACKLOG
        val orderedSrs = prioritized.sortedWith(
            if (shortSessionFloorPct == null) {
                compareBy<PrioritizedSrsCard> { it.reviewPriorityTier }.thenByDescending { it.priorityScore }
            } else {
                // Nearly-lost-first (VocabSrsSlice NEARLY_LOST_FIRST) WITHOUT
                // starving introductions (5 Dec 2026 audit fix): DUE scheduled
                // cards ascending by recall, then new introductions, then
                // scheduled cards that are NOT yet due (previously they ranked
                // ahead of every introduction, so a card at 98% recall blocked
                // new vocabulary), then the deferred below-floor tail,
                // ascending there too.
                compareBy<PrioritizedSrsCard> {
                    when {
                        it.state != null && it.retrievabilityPercent < shortSessionFloorPct ->
                            if (belowFloorBacklog) 1 else 4
                        it.state != null && it.isDue -> 0
                        it.state == null -> 2
                        else -> 3
                    }
                }.thenBy {
                    // Backlog tier: most salvageable (highest recall) first; every other tier ascending as before.
                    if (belowFloorBacklog && it.state != null && it.retrievabilityPercent < shortSessionFloorPct) {
                        -it.retrievabilityPercent
                    } else it.retrievabilityPercent
                }
            }
        )

        val dueCount = orderedSrs.count { it.isDue }
        // Display split (26 Nov 2026): genuinely due reviews (SRS row exists) vs
        // first-time introductions, so fresh profiles do not surface as overdue.
        val reviewDueCount = orderedSrs.count { it.isDue && it.state != null }
        val newCardsCount = orderedSrs.count { it.isDue && it.state == null }

    return SrsCardProjection(
        orderedSrs = orderedSrs,
        dueCount = dueCount,
        reviewDueCount = reviewDueCount,
        newCardsCount = newCardsCount
    )
}
