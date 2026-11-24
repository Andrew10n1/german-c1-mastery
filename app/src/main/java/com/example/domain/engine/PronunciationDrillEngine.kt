package com.example.domain.engine

import com.example.audio.GermanPhonemeCategory
import com.example.audio.PhonemeStatus

/**
 * Closes the pronunciation loop (item 3): collects the words whose phonemes came
 * back weak from the shadowing analyzer and turns them into first-class drill
 * items. Each weak word keeps its phoneme target and the coaching tip, so the
 * next session can drill the *sound*, not just repeat the sentence.
 */
data class PronunciationDrillItem(
    val word: String,
    val ipaSymbol: String,
    val targetPhonemeSpan: String,
    val category: GermanPhonemeCategory,
    val tipDe: String,
    val weakestScorePercent: Int,
    val attempts: Int,
    val lastPracticedAtMs: Long
)

object PronunciationDrillEngine {

    private const val DRILL_THRESHOLD_PERCENT = 80
    private const val MAX_ACTIVE_DRILLS = 12

    /** Extracts drill items from one shadowing result; keeps the worst score per word. */
    fun fromWordFeedback(
        wordFeedback: List<PhonemeWordFeedbackLite>,
        existing: List<PronunciationDrillItem>,
        nowMs: Long
    ): List<PronunciationDrillItem> {
        val byWord = existing.associateBy { it.word }.toMutableMap()
        for (fb in wordFeedback) {
            val score = fb.scorePercent ?: continue
            if (score >= DRILL_THRESHOLD_PERCENT) continue
            val prior = byWord[fb.word]
            byWord[fb.word] = PronunciationDrillItem(
                word = fb.word,
                ipaSymbol = fb.ipaSymbol,
                targetPhonemeSpan = fb.targetPhonemeSpan,
                category = fb.category,
                tipDe = fb.tipDe,
                weakestScorePercent = minOf(score, prior?.weakestScorePercent ?: score),
                attempts = (prior?.attempts ?: 0) + 1,
                lastPracticedAtMs = nowMs
            )
        }
        return byWord.values
            .sortedBy { it.weakestScorePercent }
            .take(MAX_ACTIVE_DRILLS)
    }

    /** Weak words ranked for the next session: weakest and least-recently practiced first. */
    fun nextDrillQueue(active: List<PronunciationDrillItem>): List<PronunciationDrillItem> =
        active.sortedWith(
            compareBy({ it.weakestScorePercent }, { it.lastPracticedAtMs })
        )

    /** A word leaves the drill list only after a confirmed strong attempt. */
    fun markMastered(active: List<PronunciationDrillItem>, word: String, scorePercent: Int): List<PronunciationDrillItem> {
        if (scorePercent < DRILL_THRESHOLD_PERCENT) return active
        return active.filterNot { it.word == word }
    }

    /** UI summary for the Sprech screen: what to practice and why. */
    fun coachingSummary(active: List<PronunciationDrillItem>): String? {
        if (active.isEmpty()) return null
        val top = active.first()
        return "Fokuswort: „${top.word}“ [${top.ipaSymbol}] — ${top.tipDe}"
    }

    /** Lightweight carrier so the engine stays testable without android deps beyond enums. */
    data class PhonemeWordFeedbackLite(
        val word: String,
        val ipaSymbol: String,
        val targetPhonemeSpan: String,
        val category: GermanPhonemeCategory,
        val tipDe: String,
        val scorePercent: Int?
    )
}

fun GermanPhonemeWordFeedbackToLite(fb: com.example.audio.PhonemeWordFeedback): com.example.domain.engine.PronunciationDrillEngine.PhonemeWordFeedbackLite =
    com.example.domain.engine.PronunciationDrillEngine.PhonemeWordFeedbackLite(
        fb.word, fb.ipaSymbol, fb.targetPhonemeSpan, fb.category, fb.tipDe, fb.scorePercent
    )
