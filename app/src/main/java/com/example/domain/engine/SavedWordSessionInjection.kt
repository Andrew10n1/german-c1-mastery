package com.example.domain.engine

import com.example.data.local.SavedWordSenseEntity
import com.example.domain.model.C1Pillar
import com.example.domain.model.C1VocabCard
import com.example.domain.model.VisualDiagramType

/**
 * Item 23 wiring: a word the learner explicitly saved (Personal Vocabulary) enters
 * the shared session SRS queue so future practice actually resurfaces it.
 *
 * Before this hook, saved words were captured and self-reviewed only on the
 * Profile screen; nothing ever put them into the daily session queue, so "saved"
 * vocabulary silently decayed outside every adaptive cycle.
 *
 * Mapping notes (kept honest):
 * - The card id IS the saved-word id ("saved-word:..."), the same key the Profile
 *   self-review path already uses in srs_card_state, so both review surfaces share
 *   one SRS state per saved sense instead of forking two schedules.
 * - C1VocabCard requires one of the five curriculum pillars; none is a generic
 *   "personal vocabulary" pillar, so saved cards are attributed to NOMEN_VERB as
 *   the closest vocabulary/collocation pillar. This makes their ROI contribution
 *   show up under that pillar's snapshot - an approximation, never a claim that
 *   the word belongs to the noun-verb curriculum.
 * - isAiGenerated stays false: saving is the learner's own curation, and the
 *   AI-custom priority boost must keep meaning "generated for this learner by the
 *   model". New saved words still get the frequency-backbone introduction boost
 *   when the ranker knows the expression; reviewed ones are ordered purely by
 *   their shared SRS urgency.
 */
object SavedWordSessionInjection {

    fun practiceCard(word: SavedWordSenseEntity): C1VocabCard = C1VocabCard(
        id = word.id,
        pillar = C1Pillar.NOMEN_VERB,
        expression = word.word,
        grammarTag = "Eigenes Wort",
        register = word.registerDe,
        meaningEn = word.translation,
        exampleDe = word.exampleDe,
        trapWarning = "",
        visualHint = word.meaningDe,
        diagramType = VisualDiagramType.COLLOCATION_NETWORK,
        isAiGenerated = false,
        sourceTitle = word.sourceTitle.takeIf { it.isNotBlank() },
        sourceUrl = word.sourceUrl
    )

    fun practiceCards(words: List<SavedWordSenseEntity>): List<C1VocabCard> =
        words.map(::practiceCard)

    /**
     * Neutral taxonomy bucket for pillar-carrying writes of learner-saved cards
     * (mistake ledger, pruned content). Matches no C1Pillar id, so per-pillar ROI,
     * urgency and repair aggregation never attribute saved-word practice to an
     * unrelated curriculum pillar, while global repair counts and the retirement
     * signal stay intact. All pillar-id lookups in the codebase use firstOrNull.
     */
    const val PERSONAL_VOCABULARY_PILLAR_ID = "personal_vocabulary"

    /**
     * Queue cards of saved words carry the saved-word id, assigned in
     * PersonalVocabularyRepository.save() as "saved-word:<fingerprint>".
     */
    fun isSavedWordCardId(cardId: String): Boolean = cardId.startsWith("saved-word:")
}
