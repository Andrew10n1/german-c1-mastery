package com.example.domain.engine

import com.example.domain.model.TranscriptTurn

/**
 * Listening reconstruction (§15.3/§15.4): rebuild speech from a transcript by
 * restoring removed words or re-ordering scrambled segments. Pure domain logic;
 * the UI supplies real transcript turns from authentic media, never fabricated ones.
 */
data class ReconstructionGap(
    val turnIndex: Int,
    val originalLine: String,
    val maskedLine: String,
    val hiddenWords: List<String>,
)

data class ReconstructionResult(
    val gap: ReconstructionGap,
    val learnerAnswer: String,
    val correct: Boolean,
    val matchedWords: List<String>,
)

object ListeningReconstructionEngine {

    /** Build a gap-fill exercise: hide up to 2 content words per selected turn. */
    fun buildGaps(turns: List<TranscriptTurn>, perTurn: Int = 2): List<ReconstructionGap> =
        turns.mapIndexed { index, turn ->
            val words = turn.line.split(Regex("\\s+")).filter { it.isNotBlank() }
            // Prefer longer words (content words), skip very short function words.
            val candidates = words.indices
                .filter { words[it].length >= 4 }
                .sortedByDescending { words[it].length }
                .take(perTurn)
            val hidden = candidates.map { words[it] }
            val masked = words.mapIndexed { i, w -> if (i in candidates) "____" else w }.joinToString(" ")
            ReconstructionGap(index, turn.line, masked, hidden)
        }.filter { it.hiddenWords.isNotEmpty() }

    /**
     * Honest scoring: a word counts only when it appears as a standalone token,
     * and repeated hidden words require repeated learner tokens. A set-based
     * check would let one occurrence satisfy two gaps and inflate the score.
     */
    fun score(gap: ReconstructionGap, answer: String): ReconstructionResult {
        val remaining = answer.lowercase()
            .replace(Regex("[,.;:!?„“”\"']"), " ")
            .split(Regex("\\s+"))
            .filter { it.isNotBlank() }
            .groupingBy { it }
            .eachCount()
            .toMutableMap()
        val matched = mutableListOf<String>()
        gap.hiddenWords.forEach { word ->
            val key = word.lowercase()
            val available = remaining[key] ?: 0
            if (available > 0) {
                matched += word
                remaining[key] = available - 1
            }
        }
        return ReconstructionResult(
            gap = gap,
            learnerAnswer = answer,
            correct = matched.size == gap.hiddenWords.size,
            matchedWords = matched,
        )
    }
}
