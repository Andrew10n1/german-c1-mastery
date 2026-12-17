package com.example.domain.engine

/**
 * Exact word-order comparison for a controlled transcription, not a listening-level estimate.
 * Case, punctuation, whitespace and German keyboard spellings of reference letters are ignored.
 * Shared fuzzy helpers below are used by writing tasks only; they cannot make a changed word pass here.
 */
object PlacementDictation {
    const val WRONG = 0
    const val RIGHT = 1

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

    private fun dictationWords(text: String): List<String> =
        java.text.Normalizer.normalize(text, java.text.Normalizer.Form.NFC).lowercase()
            .split(Regex("[^\\p{L}\\p{N}]+")).filter { it.isNotEmpty() }

    /** Accept conventional keyboard digraphs only when the reference uses the corresponding letter. */
    private fun sameDictationWord(expected: String, heard: String): Boolean {
        if (expected == heard) return true
        var i = 0
        for (letter in expected) {
            if (heard.getOrNull(i) == letter) {
                i++
            } else {
                val alternative = when (letter) {
                    'ä' -> "ae"
                    'ö' -> "oe"
                    'ü' -> "ue"
                    'ß' -> "ss"
                    else -> return false
                }
                if (!heard.startsWith(alternative, i)) return false
                i += alternative.length
            }
        }
        return i == heard.length
    }

    /** Ordered match share against the longer response/reference, so extra words cannot get 100%. */
    fun wordShare(reference: String, typed: String): Double {
        val ref = dictationWords(reference)
        val got = dictationWords(typed)
        if (ref.isEmpty() || got.isEmpty()) return 0.0
        // One rolling row keeps space bounded for pasted responses.
        val counts = IntArray(ref.size + 1)
        for (heard in got) {
            var diagonal = 0
            for (j in ref.indices) {
                val previous = counts[j + 1]
                counts[j + 1] = if (sameDictationWord(ref[j], heard)) diagonal + 1 else maxOf(previous, counts[j])
                diagonal = previous
            }
        }
        return counts.last().toDouble() / maxOf(ref.size, got.size)
    }

    /** A changed, missing or extra word can change the meaning. Partial match feedback is not a pass. */
    fun chosenIndex(reference: String, typed: String): Int {
        val ref = dictationWords(reference)
        val got = dictationWords(typed)
        return if (ref.isNotEmpty() && ref.size == got.size && ref.indices.all { sameDictationWord(ref[it], got[it]) }) RIGHT else WRONG
    }
}
