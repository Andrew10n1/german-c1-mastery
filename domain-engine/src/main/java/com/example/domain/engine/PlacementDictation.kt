package com.example.domain.engine

/**
 * Scoring of the Hören placement items (10 Dec 2026). The learner hears one real sentence and types it. This is
 * a listening measure, not a spelling test, so the comparison is word based and forgiving: case, punctuation and
 * ß/ss are ignored, and a word with one wrong, missing or extra letter still counts (only for words of five or more
 * letters, so "den" and "dem" stay different). The result feeds the CAT as one right/wrong answer, which keeps the
 * adaptive state a plain (item, chosen index) pair: index [RIGHT] when the typed sentence reaches [PASS_SHARE] of the
 * reference words in order, else [WRONG].
 *
 * Pure and deterministic. Pass mark 0.75 is an uncalibrated prior; the response log records every answer so it can be
 * checked against real learners later.
 */
object PlacementDictation {
    const val WRONG = 0
    const val RIGHT = 1
    const val PASS_SHARE = 0.75

    /** Answer labels for the two-option adaptive state (the screen shows a text field, not these). */
    val OPTIONS: List<String> = listOf("nicht verstanden", "verstanden")

    fun words(text: String): List<String> =
        text.lowercase()
            .replace("ß", "ss")
            .map { if (it.isLetterOrDigit()) it else ' ' }
            .joinToString("")
            .split(' ')
            .filter { it.isNotEmpty() }

    /** Same normalised word, with one wrong/missing/extra letter forgiven in words of five or more letters. */
    internal fun sameWord(a: String, b: String): Boolean {
        if (a == b) return true
        if (a.length < 5 || b.length < 5) return false
        return editDistanceAtMostOne(a, b)
    }

    private fun editDistanceAtMostOne(a: String, b: String): Boolean {
        if (kotlin.math.abs(a.length - b.length) > 1) return false
        var i = 0
        var j = 0
        var edits = 0
        while (i < a.length && j < b.length) {
            if (a[i] == b[j]) { i++; j++; continue }
            edits++
            if (edits > 1) return false
            when {
                a.length > b.length -> i++
                a.length < b.length -> j++
                else -> { i++; j++ }
            }
        }
        edits += (a.length - i) + (b.length - j)
        return edits <= 1
    }

    /**
     * How many of the (already normalised) reference words occur in the response, in order (longest common
     * subsequence with [sameWord] matching). Shared with [PlacementProduction], which also needs the raw count
     * for its precision guard.
     */
    internal fun matchCount(ref: List<String>, got: List<String>): Int {
        if (ref.isEmpty() || got.isEmpty()) return 0
        val dp = Array(ref.size + 1) { IntArray(got.size + 1) }
        for (i in 1..ref.size) for (j in 1..got.size) {
            dp[i][j] = if (sameWord(ref[i - 1], got[j - 1])) dp[i - 1][j - 1] + 1 else maxOf(dp[i - 1][j], dp[i][j - 1])
        }
        return dp[ref.size][got.size]
    }

    /** Share of the reference words found in the typed text, in order (longest common subsequence). 0.0 for empty input. */
    fun wordShare(reference: String, typed: String): Double {
        val ref = words(reference)
        val got = words(typed)
        if (ref.isEmpty() || got.isEmpty()) return 0.0
        return matchCount(ref, got).toDouble() / ref.size
    }

    /** The adaptive-state answer for a typed sentence: [RIGHT] when it reaches [PASS_SHARE], else [WRONG]. */
    fun chosenIndex(reference: String, typed: String): Int =
        if (wordShare(reference, typed) >= PASS_SHARE) RIGHT else WRONG
}
