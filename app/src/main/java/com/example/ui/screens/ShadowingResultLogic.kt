package com.example.ui.screens

import com.example.audio.PhonemeStatus
import com.example.audio.PhonemeWordFeedback
import com.example.domain.engine.ShadowingCoverageScorer
import kotlin.math.abs
import kotlin.math.sin

/** How one word of the target sentence fared in the learner's attempt. */
internal enum class WordMark {
    /** The recogniser heard this word, in order. */
    HEARD,

    /** The recogniser did not hear this word. */
    MISSED,

    /** Not a word (a dash or a lone quote), shown plainly. */
    NEUTRAL
}

/**
 * One word of the target sentence as it is displayed (with its punctuation), its text-coverage
 * [mark] and, only when time-aligned evidence exists, the model-estimated [acoustic] status
 * (CLEAR, BORDERLINE or FOCUS; null otherwise).
 */
internal data class MarkedWord(val text: String, val mark: WordMark, val acoustic: PhonemeStatus? = null)

/** Haptic moment of a result. A weak attempt gets a tick, never a reject buzz. */
internal enum class ResultHaptic { CONFIRM, TICK }

/**
 * Pure logic of the Nachsprechen result UX (7 Dec 2026, UX audit B4): per-word marks from the
 * existing coverage alignment (same normalisation as [ShadowingCoverageScorer]) plus the optional
 * acoustic word breakdown, level-meter bar heights and the spoken texts. No Android imports.
 *
 * Honesty: the marks say what the recogniser heard. Acoustic statuses are only attached when the
 * word breakdown actually assessed the word, and the screen keeps the "modellgeschätzt" note.
 */
internal object ShadowingResultLogic {
    const val GOLD_THRESHOLD_PERCENT = 90
    const val CONFIRM_THRESHOLD_PERCENT = 75

    /**
     * Marks every whitespace-separated word of [reference]. The recognised words are aligned in
     * order with a longest common subsequence, so insertions and restarts are tolerated exactly
     * like [ShadowingCoverageScorer.score]; the number of HEARD words equals its matched count.
     */
    fun markWords(reference: String, spoken: String, feedback: List<PhonemeWordFeedback> = emptyList()): List<MarkedWord> {
        val display = reference.trim().split(Regex("\\s+")).filter { it.isNotEmpty() }
        val norm = display.map { ShadowingCoverageScorer.tokenize(it).firstOrNull() }
        val ref = norm.filterNotNull()
        val hyp = ShadowingCoverageScorer.tokenize(spoken)

        val matchedRef = mutableSetOf<Int>() // indices into [ref]
        if (ref.isNotEmpty() && hyp.isNotEmpty()) {
            val lcs = Array(ref.size + 1) { IntArray(hyp.size + 1) }
            for (i in ref.indices.reversed()) {
                for (j in hyp.indices.reversed()) {
                    lcs[i][j] = if (ref[i] == hyp[j]) lcs[i + 1][j + 1] + 1 else maxOf(lcs[i + 1][j], lcs[i][j + 1])
                }
            }
            var i = 0
            var j = 0
            while (i < ref.size && j < hyp.size) {
                when {
                    ref[i] == hyp[j] -> { matchedRef.add(i); i++; j++ }
                    lcs[i + 1][j] >= lcs[i][j + 1] -> i++
                    else -> j++
                }
            }
        }

        val assessed = feedback.filter { it.status != PhonemeStatus.UNASSESSED }.toMutableList()
        var refIndex = 0
        return display.mapIndexed { k, word ->
            val n = norm[k]
            if (n == null) {
                MarkedWord(word, WordMark.NEUTRAL)
            } else {
                val heard = refIndex in matchedRef
                refIndex++
                val hit = assessed.indexOfFirst { ShadowingCoverageScorer.tokenize(it.word).firstOrNull() == n }
                val acoustic = if (hit >= 0) assessed.removeAt(hit).status else null
                MarkedWord(word, if (heard) WordMark.HEARD else WordMark.MISSED, acoustic)
            }
        }
    }

    /** Words that count for the coverage (everything except NEUTRAL). */
    fun scoredWordCount(words: List<MarkedWord>): Int = words.count { it.mark != WordMark.NEUTRAL }

    fun heardCount(words: List<MarkedWord>): Int = words.count { it.mark == WordMark.HEARD }

    fun hasAcoustic(words: List<MarkedWord>): Boolean =
        words.any { it.acoustic == PhonemeStatus.FOCUS || it.acoustic == PhonemeStatus.BORDERLINE }

    /** Spoken summary of the marked sentence for TalkBack (colours are not the only carrier). */
    fun markedSummaryDe(words: List<MarkedWord>): String {
        val total = scoredWordCount(words)
        val heard = heardCount(words)
        val missed = words.filter { it.mark == WordMark.MISSED }.map { it.text.trim('.', ',', ';', ':', '!', '?', '„', '“', '"', '(', ')') }
        val head = if (total == 1) "$heard von 1 Wort erkannt." else "$heard von $total Wörtern erkannt."
        return if (missed.isEmpty()) head else "$head Nicht erkannt: ${missed.joinToString(", ")}."
    }

    fun ringDescriptionDe(label: String, percent: Int): String = "$label $percent Prozent"

    fun ringFraction(percent: Int): Float = (percent.coerceIn(0, 100)) / 100f

    /** Gold is the mastery highlight: only a round at or above [GOLD_THRESHOLD_PERCENT] earns it. */
    fun isMastery(percent: Int): Boolean = percent >= GOLD_THRESHOLD_PERCENT

    fun hapticFor(percent: Int): ResultHaptic = if (percent >= CONFIRM_THRESHOLD_PERCENT) ResultHaptic.CONFIRM else ResultHaptic.TICK

    /** Spoken state of the microphone level meter. [level] is the controller's rmsLevel (0.05..1). */
    fun micLevelLabelDe(level: Float, listening: Boolean): String = when {
        !listening -> "Mikrofon bereit"
        level < 0.2f -> "Kaum ein Signal, sprich lauter"
        level > 0.85f -> "Sehr laut"
        else -> "Pegel gut"
    }

    /**
     * Bar heights (0.08..1) of the level meter: the live [level] shaped by a fixed per-bar
     * envelope so the silhouette looks organic. Louder input never gives a lower bar.
     */
    fun meterBars(level: Float, listening: Boolean, count: Int = 18): List<Float> {
        val l = if (listening) level.coerceIn(0f, 1f) else 0f
        return List(count) { i ->
            val envelope = 0.55f + 0.45f * abs(sin(i * 1.7f))
            (0.08f + 0.92f * l * envelope).coerceIn(0.08f, 1f)
        }
    }
}
