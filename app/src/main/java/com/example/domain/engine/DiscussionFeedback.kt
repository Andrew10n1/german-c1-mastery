package com.example.domain.engine

/**
 * Discussion-specific feedback and progression (worker B, completion run;
 * MASTER-SPEC §19; eight-track audit §7: Discussion is the thinnest track
 * — no own visual, progression, or feedback).
 *
 * What the engine can actually evaluate — and what it cannot:
 * - `DiscussionEngine` curates 10 topics × 3 perspectives and 11
 *   [ArgumentMove]s with sentence starters (`moveStems`). This file scores
 *   a learner's turns ONLY against those starters: a move counts as
 *   DETECTED when the reply contains the starter's distinctive phrase
 *   (case-insensitive, word-boundary). That is a deterministic, explainable
 *   heuristic — not a language model and not a judgement of quality.
 * - It does NOT grade grammar, pronunciation, or overall German: the
 *   generic 5-dimension production feedback (`SpontaneousCoachingEvaluation`)
 *   stays the place for that. This feedback scores DISCUSSION moves —
 *   concession and counter-argument use in particular — which the generic
 *   feedback never measured.
 * - Limitation, shown on every result ([DiscussionFeedback.limitationDe]):
 *   a move that is phrased differently from the starter is NOT detected.
 *   Absence from this report means "not detected in this form", never
 *   "not performed". The score measures detected moves only.
 * - Perspective coverage is UI-RECORDED, never inferred: the discussion
 *   visual lets the learner pick which perspective a turn argues, and the
 *   turn stores that choice ([DiscussionTurn.perspectiveId]). Free text is
 *   never mapped to a perspective by keyword guessing.
 */

/** One learner turn in a discussion: reply text + the perspective it argues. */
data class DiscussionTurn(
    val topicId: String,
    /** Perspective id the learner chose for this turn; null = none chosen. */
    val perspectiveId: String?,
    val replyText: String
)

/** A detected move: which move, which phrase matched, the verbatim excerpt. */
data class DiscussionMoveEvidence(
    val move: ArgumentMove,
    val matchedPhrase: String,
    /** Sentence from the learner's reply containing the match, verbatim. */
    val replyExcerpt: String
)

/**
 * Discussion-specific feedback for one topic. The score is a transparent
 * formula over DETECTED moves (see [DiscussionFeedbackEvaluator.evaluate]):
 * concession 30 + counter-argument 30 + other distinct moves 10 each
 * (max 30) + two or more perspectives addressed 10 = 100 max. It is a
 * discussion-move score, not a German-proficiency score, and it is not
 * comparable to the five-dimension production score.
 */
data class DiscussionFeedback(
    val topicId: String,
    val turnsEvaluated: Int,
    val detectedMoves: List<DiscussionMoveEvidence>,
    val concessionUsed: Boolean,
    val counterUsed: Boolean,
    val perspectivesAddressed: List<String>,
    val scorePercent: Int,
    /** One concrete next step, from what is missing — never generic praise. */
    val nextStepDe: String,
    /** Honesty note, shown on every result (see the header). */
    val limitationDe: String
)

/**
 * Per-topic discussion progression, held by the discussion feature.
 * Durably persisted since Room v25: turns live as one row per turn in
 * `discussion_turns` ([com.example.data.local.DiscussionTurnEntity], see
 * DiscussionProgressPersistence for the mapping), and completion is
 * always re-derived from the stored turns, never stored as a flag. The
 * exercise-level flag `PrioritizedPersonalizedExercise.discussionDone`
 * remains the integration point for marking a discussion done on an
 * exercise; this record is the working progression the discussion
 * visual renders.
 */
data class DiscussionProgress(
    val turnsByTopic: Map<String, List<DiscussionTurn>> = emptyMap()
) {
    companion object {
        val EMPTY = DiscussionProgress()
    }

    fun turnsFor(topicId: String): List<DiscussionTurn> = turnsByTopic[topicId].orEmpty()

    /** Record one turn; returns the updated progress (immutable). */
    fun recordTurn(turn: DiscussionTurn): DiscussionProgress {
        val updated = turnsFor(turn.topicId) + turn
        return copy(turnsByTopic = turnsByTopic + (turn.topicId to updated))
    }

    /** Distinct moves detected across all turns on one topic. */
    fun detectedMovesFor(topicId: String): Set<ArgumentMove> =
        turnsFor(topicId).flatMap { DiscussionFeedbackEvaluator.detectMoves(it.replyText) }
            .map { it.move }.toSet()

    /**
     * A topic counts as discussed when the learner took at least 3 turns,
     * used at least 2 distinct moves, and at least one of them was a
     * concession or a counter-argument — i.e. they actually argued, not
     * merely opined. The bar is the documented rule, not a feeling.
     */
    fun isTopicComplete(topicId: String): Boolean {
        val turns = turnsFor(topicId)
        if (turns.size < 3) return false
        val moves = detectedMovesFor(topicId)
        if (moves.size < 2) return false
        return ArgumentMove.CONCEDE in moves || ArgumentMove.COUNTER in moves
    }

    val completedTopicCount: Int
        get() = turnsByTopic.keys.count { isTopicComplete(it) }

    val discussedTopicCount: Int
        get() = turnsByTopic.keys.size
}

object DiscussionFeedbackEvaluator {

    const val LIMITATION_DE =
        "Bewertet werden nur nachgewiesene Moves (Satzanfänge aus " +
            "DiscussionEngine.moveStems). Fehlt ein Move hier, heißt das nicht, " +
            "dass er nicht verwendet wurde — nur, dass er nicht in dieser Form " +
            "nachgewiesen ist. Keine Aussprache- oder Grammatikbewertung."

    /**
     * Distinctive phrases per move, taken from the engine's own
     * `moveStems` (the part before the "…"), plus the standard first-person
     * variant where the stem is third-person-conditional (`würde ich
     * zustimmen` → also `stimme zu`; `zugegebenermaßen` → also `zugegeben`;
     * `um zusammenzufassen` → also `zusammenfassend`). Variants are
     * standard forms of the same starter, never invented phrases.
     */
    internal val MOVE_PHRASES: Map<ArgumentMove, List<String>> = mapOf(
        ArgumentMove.EXPRESS_OPINION to listOf("meiner ansicht nach"),
        ArgumentMove.SUPPORT to listOf("ein grund dafür ist"),
        ArgumentMove.COUNTER to listOf("würde ich widersprechen", "ich widerspreche"),
        ArgumentMove.AGREE to listOf("würde ich zustimmen", "stimme zu"),
        ArgumentMove.QUALIFY to listOf("allerdings nur"),
        ArgumentMove.UNCERTAINTY to listOf("bin mir nicht sicher"),
        ArgumentMove.CONCEDE to listOf("zugegebenermaßen", "zugegeben"),
        ArgumentMove.CLARIFY to listOf("wie meinst du das genau"),
        ArgumentMove.INTERRUPT to listOf("kurz dazwischen"),
        ArgumentMove.SUMMARIZE to listOf("um zusammenzufassen", "zusammenfassend"),
        ArgumentMove.RECONSIDER to listOf("überdenke ich meine position")
    )

    private fun excerptAround(text: String, matchStart: Int, matchEnd: Int): String {
        val spaces = Regex("\\s+")
        val flattened = text.replace(spaces, " ")
        val collapsed = flattened.trim()
        if (collapsed.isEmpty()) return ""
        // N-D-01: matchStart/matchEnd index the ORIGINAL text, not the
        // whitespace-collapsed copy. Using them directly read the wrong
        // sentence and could run past the end of `collapsed`
        // (IndexOutOfBoundsException). Translate the offsets first.
        val leadingTrim = flattened.length - flattened.trimStart().length
        val matchStartC = (
            text.take(matchStart.coerceIn(0, text.length)).replace(spaces, " ").length - leadingTrim
            ).coerceIn(0, collapsed.length)
        val matchEndC = (
            text.take(matchEnd.coerceIn(0, text.length)).replace(spaces, " ").length - leadingTrim
            ).coerceIn(matchStartC, collapsed.length)
        // The sentence containing the match (verbatim, truncated at 140 chars).
        val sentenceStart = collapsed.lastIndexOfAny(charArrayOf('.', '!', '?'), matchStartC - 1)
            .let { if (it < 0) 0 else it + 1 }
        val sentenceEnd = collapsed.indexOfAny(charArrayOf('.', '!', '?'), matchEndC)
            .let { if (it < 0) collapsed.length else it + 1 }
        val sentence = collapsed.substring(sentenceStart, sentenceEnd).trim()
        return if (sentence.length <= 140) sentence else sentence.take(139).trimEnd() + "…"
    }

    /** Moves detected in one reply (each move at most once, first match wins). */
    fun detectMoves(replyText: String): List<DiscussionMoveEvidence> {
        if (replyText.isBlank()) return emptyList()
        val found = mutableListOf<DiscussionMoveEvidence>()
        for ((move, phrases) in MOVE_PHRASES) {
            for (phrase in phrases) {
                val pattern = Regex(
                    "\\b" + phrase.split(" ").joinToString("\\s+") { Regex.escape(it) } + "\\b",
                    RegexOption.IGNORE_CASE
                )
                val match = pattern.find(replyText) ?: continue
                found += DiscussionMoveEvidence(
                    move = move,
                    matchedPhrase = phrase,
                    replyExcerpt = excerptAround(replyText, match.range.first, match.range.last + 1)
                )
                break
            }
        }
        return found
    }

    /**
     * Discussion feedback for one topic from the learner's turns.
     * Score (max 100): concession 30 + counter-argument 30 + other
     * distinct detected moves 10 each (max 30) + ≥2 perspectives
     * addressed 10. The next step names the single most valuable missing
     * move, in priority order: concession → counter → second perspective →
     * more moves → hold the level.
     */
    fun evaluate(topic: DiscussionTopic, turns: List<DiscussionTurn>): DiscussionFeedback {
        val topicTurns = turns.filter { it.topicId == topic.id }
        val detected = topicTurns.flatMap { detectMoves(it.replyText) }
            .distinctBy { it.move }
        val moves = detected.map { it.move }.toSet()
        val concessionUsed = ArgumentMove.CONCEDE in moves
        val counterUsed = ArgumentMove.COUNTER in moves
        // D-57 (29 Nov 2026): only the topic's own perspectives count — the
        // old code counted any distinct perspectiveId on the turns, so two
        // foreign ids (from another topic, or a typo) earned the "≥2
        // perspectives" 10 points.
        val ownPerspectiveIds = topic.perspectives.map { it.id }.toSet()
        val perspectives = topicTurns.mapNotNull { it.perspectiveId }
            .filter { it in ownPerspectiveIds }.distinct()
        val otherMoves = (moves - setOf(ArgumentMove.CONCEDE, ArgumentMove.COUNTER)).size
        val score = (
            (if (concessionUsed) 30 else 0) +
                (if (counterUsed) 30 else 0) +
                minOf(otherMoves * 10, 30) +
                (if (perspectives.size >= 2) 10 else 0)
            ).coerceIn(0, 100)
        val nextStep = when {
            !concessionUsed -> "Versuche ein Zugeständnis: „Zugegebenermaßen …“ — " +
                "ein Einwand wird stärker, wenn du ihn erst einräumst."
            !counterUsed -> "Widersprich einer Perspektive begründet: " +
                "„Da würde ich widersprechen, weil …“"
            perspectives.size < 2 -> "Vertrete bewusst auch eine zweite Perspektive — " +
                "eine Diskussion lebt vom Seitenwechsel."
            moves.size < 4 -> "Nutze weitere Moves: begründen, einschränken, " +
                "zusammenfassen — die Satzanfänge stehen in der Karte."
            else -> "Starke Diskussion — halte das Niveau und fasse am Ende " +
                "mit eigenen Worten zusammen."
        }
        return DiscussionFeedback(
            topicId = topic.id,
            turnsEvaluated = topicTurns.size,
            detectedMoves = detected,
            concessionUsed = concessionUsed,
            counterUsed = counterUsed,
            perspectivesAddressed = perspectives,
            scorePercent = score,
            nextStepDe = nextStep,
            limitationDe = LIMITATION_DE
        )
    }
}
