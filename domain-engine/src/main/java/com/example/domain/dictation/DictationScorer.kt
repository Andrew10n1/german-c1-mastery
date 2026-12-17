package com.example.domain.dictation

/**
 * Diktat-Modus (dictation scoring) — Lane H new feature, 2 Dec 2026 (Instinct).
 *
 * Scores a learner's typed transcription of a real audio segment against the
 * reference transcript. Pure domain logic, no audio handling: the media layer
 * supplies the reference sentence; this scorer compares text only.
 *
 * Tolerance model: comparison is punctuation-free; capitalization is scored
 * when [Options.caseSensitive] is on (the Diktat surface turns it on, since
 * Groß-/Kleinschreibung is part of C1 writing); optionally umlaut-tolerant
 * (ä/a, ö/o, ü/u, ß/ss) for typing on non-German keyboards, which the surface
 * can toggle per learner setting. Case scoring added 3 Dec 2026 (Instinct).
 */

/** Word-level outcome for one aligned position. */
enum class DictationWordStatus {
    CORRECT,
    WRONG,
    MISSING,
    EXTRA,
    /** Letters match but capitalization differs; only occurs in case-sensitive mode. */
    CASE,
}

data class DictationWordResult(
    val reference: String?,
    val answer: String?,
    val status: DictationWordStatus,
)

data class DictationResult(
    /** 0.0–1.0 match share; extra words count against the score. */
    val score: Double,
    val correctWords: Int,
    val referenceWordCount: Int,
    val wordResults: List<DictationWordResult>,
    /** True when every reference word is correct. */
    val perfect: Boolean,
)

object DictationScorer {

    data class Options(
        /** Allow ä→a, ö→o, ü→u, ß→ss substitutions (foreign keyboard typing). */
        val umlautTolerant: Boolean = false,
        /**
         * Score Groß-/Kleinschreibung: words differing only in case align as
         * [DictationWordStatus.CASE] and count as mistakes, not correct words.
         */
        val caseSensitive: Boolean = false,
    )

    /** Strip punctuation and collapse whitespace; lowercase unless case is scored. */
    fun normalize(text: String, options: Options = Options()): List<String> {
        var t = text.trim()
        if (!options.caseSensitive) t = t.lowercase()
        t = t.replace(Regex("[^\\p{L}\\p{N} ]"), " ")
        if (options.umlautTolerant) {
            t = t.replace('ä', 'a').replace('ö', 'o').replace('ü', 'u').replace("ß", "ss")
        }
        return t.split(Regex("\\s+")).filter { it.isNotEmpty() }
    }

    /** Case-fold (plus umlaut fold when tolerant) to detect case-only differences. */
    private fun foldCase(word: String, options: Options): String {
        var t = word.lowercase()
        if (options.umlautTolerant) {
            t = t.replace('ä', 'a').replace('ö', 'o').replace('ü', 'u').replace("ß", "ss")
        }
        return t
    }

    /**
     * Levenshtein alignment over the word sequence, so insertions and
     * deletions are localized instead of shifting every later word.
     */
    private fun align(reference: List<String>, answer: List<String>): List<DictationWordResult> {
        val n = reference.size
        val m = answer.size
        val dp = Array(n + 1) { IntArray(m + 1) }
        for (i in 0..n) dp[i][0] = i
        for (j in 0..m) dp[0][j] = j
        for (i in 1..n) {
            for (j in 1..m) {
                val sub = dp[i - 1][j - 1] + if (reference[i - 1] == answer[j - 1]) 0 else 1
                dp[i][j] = minOf(sub, dp[i - 1][j] + 1, dp[i][j - 1] + 1)
            }
        }
        val out = ArrayDeque<DictationWordResult>()
        var i = n
        var j = m
        while (i > 0 || j > 0) {
            when {
                i > 0 && j > 0 && dp[i][j] == dp[i - 1][j - 1] && reference[i - 1] == answer[j - 1] -> {
                    out.addFirst(DictationWordResult(reference[i - 1], answer[j - 1], DictationWordStatus.CORRECT))
                    i--; j--
                }
                i > 0 && j > 0 && dp[i][j] == dp[i - 1][j - 1] + 1 -> {
                    out.addFirst(DictationWordResult(reference[i - 1], answer[j - 1], DictationWordStatus.WRONG))
                    i--; j--
                }
                i > 0 && dp[i][j] == dp[i - 1][j] + 1 -> {
                    out.addFirst(DictationWordResult(reference[i - 1], null, DictationWordStatus.MISSING))
                    i--
                }
                else -> {
                    out.addFirst(DictationWordResult(null, answer[j - 1], DictationWordStatus.EXTRA))
                    j--
                }
            }
        }
        return out.toList()
    }

    /** Score [answer] against the [reference] sentence. Empty reference scores 1.0. */
    fun score(reference: String, answer: String, options: Options = Options()): DictationResult {
        val ref = normalize(reference, options)
        val ans = normalize(answer, options)
        if (ref.isEmpty()) {
            return DictationResult(1.0, 0, 0, emptyList(), perfect = ans.isEmpty())
        }
        var wordResults = align(ref, ans)
        if (options.caseSensitive) {
            wordResults = wordResults.map { w ->
                if (w.status == DictationWordStatus.WRONG && w.reference != null && w.answer != null &&
                    foldCase(w.reference, options) == foldCase(w.answer, options)
                ) {
                    w.copy(status = DictationWordStatus.CASE)
                } else {
                    w
                }
            }
        }
        val correct = wordResults.count { it.status == DictationWordStatus.CORRECT }
        val score = correct.toDouble() / wordResults.size
        return DictationResult(
            score = score,
            correctWords = correct,
            referenceWordCount = ref.size,
            wordResults = wordResults,
            perfect = correct == ref.size && wordResults.none { it.status != DictationWordStatus.CORRECT },
        )
    }
}
