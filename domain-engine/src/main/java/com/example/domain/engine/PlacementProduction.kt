package com.example.domain.engine

/**
 * Scoring of the Schreiben and Sprechen placement items (15 Dec 2026, scored four/five-skill placement).
 * The learner produces a short guided text — typed (SCHREIBEN: an Umformung or guided sentence) or spoken
 * (SPRECHEN: a read-aloud sentence or a short guided answer, transcribed by the on-device recogniser before
 * this scorer ever runs). The response is compared to a small set of acceptable answers written for the task.
 *
 * This is deliberately the same honest, deterministic pattern as the Hören dictation scorer
 * ([PlacementDictation]): word-based, forgiving of case, punctuation, ß/ss and one letter in long words,
 * never model-judged, and the result feeds the CAT as one right/wrong answer so the adaptive state stays a
 * plain (item, chosen index) pair: index [RIGHT] when the response passes, else [WRONG].
 *
 * Three guards keep the score honest about what it measures:
 *  - recall: the best acceptable answer must reach [PASS_SHARE] of its words, in order (LCS), so a partial or
 *    scrambled answer fails;
 *  - precision: at least [MIN_PRECISION] of the response's own words must belong to that match, so reciting a
 *    much longer text that merely contains the answer words (keyword stuffing) fails;
 *  - required forms: every word in `requiredWordsDe` (the task's target structure, e.g. the nominalised word)
 *    must appear, so a fluent answer that dodges the target structure fails.
 *
 * Pass marks are uncalibrated priors (as with the dictation scorer); the placement response log records every
 * answer so they can be checked against real learners later. Pure and deterministic.
 */
object PlacementProduction {
    const val WRONG = 0
    const val RIGHT = 1

    /** Share of the best acceptable answer's words that must be found, in order. Same mark as the dictation. */
    const val PASS_SHARE = 0.75

    /** Share of the response's own words that must belong to the match: a much longer answer cannot pass. */
    const val MIN_PRECISION = 0.5

    /** A response below this many words never passes (guards degenerate one-word matches). */
    const val MIN_RESPONSE_WORDS = 3

    /** Answer labels for the two-option adaptive state (the screen shows a text field or a record button). */
    val OPTIONS: List<String> = listOf("nicht bestanden", "bestanden")

    /** The scored outcome of one response, with the evidence the UI shows back. */
    data class Verdict(
        /** Word share of the best-matching acceptable answer (0..1). */
        val share: Double,
        /** Share of the response's own words belonging to that match (0..1). */
        val precision: Double,
        /** True when every required target form was found. */
        val requiredPresent: Boolean,
        val passed: Boolean
    )

    /** True when every required word occurs in the response (normalised, with [PlacementDictation.sameWord]). */
    fun requiredPresent(requiredWords: List<String>, response: String): Boolean {
        if (requiredWords.isEmpty()) return true
        val got = PlacementDictation.words(response)
        if (got.isEmpty()) return false
        return requiredWords.all { req ->
            val want = PlacementDictation.words(req)
            want.isNotEmpty() && want.all { w -> got.any { PlacementDictation.sameWord(w, it) } }
        }
    }

    private fun negations(words: List<String>): List<String> = words.filter {
        it == "nicht" || it == "nie" || it == "niemals" || it == "weder" || it == "ohne" ||
            it in setOf("kein", "keine", "keinen", "keiner", "keinem", "keines")
    }

    /** A final matching transcript is evidence of the named task, not of pronunciation or fluency. */
    fun confirmedTranscript(item: PlacementEngine.PlacementItem, transcript: String?, recognitionError: String?): Int? {
        if (item.skill != PlacementEngine.PlacementSkill.SPRECHEN || recognitionError != null) return null
        val got = PlacementDictation.words(transcript.orEmpty())
        if (got.size < MIN_RESPONSE_WORDS) return null
        val accepted = item.referenceTextDe?.let(::listOf) ?: item.acceptableAnswersDe
        return RIGHT.takeIf { accepted.any { PlacementDictation.words(it) == got } }
    }

    private fun bestMatch(acceptableAnswers: List<String>, responseWords: List<String>): Pair<Double, Int> {
        var bestShare = 0.0
        var bestCount = 0
        for (answer in acceptableAnswers) {
            val ref = PlacementDictation.words(answer)
            if (ref.isEmpty() || negations(ref) != negations(responseWords)) continue
            val count = PlacementDictation.matchCount(ref, responseWords)
            val share = count.toDouble() / ref.size
            if (share > bestShare) {
                bestShare = share
                bestCount = count
            }
        }
        return bestShare to bestCount
    }

    /** Score a response against the acceptable answers and required forms. Empty answers never pass. */
    fun verdict(acceptableAnswers: List<String>, requiredWords: List<String>, response: String): Verdict {
        val got = PlacementDictation.words(response)
        if (got.size < MIN_RESPONSE_WORDS || acceptableAnswers.isEmpty()) {
            return Verdict(0.0, 0.0, requiredPresent(requiredWords, response), passed = false)
        }
        val (share, matched) = bestMatch(acceptableAnswers, got)
        val precision = matched.toDouble() / got.size
        val required = requiredPresent(requiredWords, response)
        val passed = share >= PASS_SHARE && precision >= MIN_PRECISION && required
        return Verdict(share, precision, required, passed)
    }

    /** The adaptive-state answer for a produced text: [RIGHT] when it passes, else [WRONG]. */
    fun chosenIndex(acceptableAnswers: List<String>, requiredWords: List<String>, response: String): Int =
        if (verdict(acceptableAnswers, requiredWords, response).passed) RIGHT else WRONG

    /**
     * Convenience for read-aloud SPRECHEN items (format VORLESEN): the reference sentence is the single
     * acceptable answer and no extra target form is required. ASR transcripts drop and mishear words, so the
     * same forgiving word match applies.
     */
    fun chosenIndexReadAloud(referenceTextDe: String, transcript: String): Int =
        chosenIndex(listOf(referenceTextDe), emptyList(), transcript)
}
