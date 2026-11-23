package com.example.domain.engine

import java.util.Locale

/**
 * Record-and-compare shadowing scorer (steal #5, active-listening system,
 * doc 1 §9 P0). Compares the ASR transcript of the learner's repetition
 * against the reference sentence.
 *
 * Honesty boundary: this measures which words the recognizer heard, in
 * order. It is NOT a pronunciation score - pronunciation assessment stays
 * with time-aligned acoustic evidence (GermanPhonemeAnalyzer), and this
 * report says so on every result.
 */
data class ShadowingCoverageReport(
    val referenceTokenCount: Int,
    val matchedTokenCount: Int,
    val coveragePercent: Int,
    /** Reference words the recognizer did not hear (capped, in order). */
    val missedWords: List<String>,
    /** Recognized words that are not part of the reference (insertions). */
    val insertedCount: Int,
    val noteDe: String
)

object ShadowingCoverageScorer {
    private const val NOTE_DE =
        "Transkript-Abdeckung: Welche Wörter die Spracherkennung gehört hat. " +
            "Keine Aussprachebewertung - die erfordert zeitlich ausgerichtete Audioevidenz."
    private val PUNCT = Regex("[.,!?;:\\u201E\\u201C\"'()\\[\\]-]")

    internal fun tokenize(text: String): List<String> = text
        .trim()
        .split(Regex("\\s+"))
        .map { PUNCT.replace(it, "").lowercase(Locale.GERMANY) }
        .filter { it.isNotBlank() }

    fun score(reference: String, hypothesis: String): ShadowingCoverageReport {
        val ref = tokenize(reference)
        val hyp = tokenize(hypothesis)
        if (ref.isEmpty()) {
            return ShadowingCoverageReport(0, 0, 0, emptyList(), hyp.size, NOTE_DE)
        }
        if (hyp.isEmpty()) {
            return ShadowingCoverageReport(ref.size, 0, 0, ref.take(14), 0, NOTE_DE)
        }
        // Order-aware alignment: longest common subsequence tolerates small
        // insertions and restarts without punishing them as misses.
        val lcs = Array(ref.size + 1) { IntArray(hyp.size + 1) }
        for (i in ref.indices.reversed()) {
            for (j in hyp.indices.reversed()) {
                lcs[i][j] = if (ref[i] == hyp[j]) {
                    lcs[i + 1][j + 1] + 1
                } else {
                    maxOf(lcs[i + 1][j], lcs[i][j + 1])
                }
            }
        }
        // Walk the alignment to collect missed reference words in order.
        val missed = mutableListOf<String>()
        var i = 0
        var j = 0
        while (i < ref.size) {
            when {
                j >= hyp.size -> { missed.add(ref[i]); i++ }
                ref[i] == hyp[j] && lcs[i][j] == lcs[i + 1][j + 1] + 1 -> { i++; j++ }
                lcs[i + 1][j] >= lcs[i][j + 1] -> { missed.add(ref[i]); i++ }
                else -> j++
            }
        }
        val matched = lcs[0][0]
        return ShadowingCoverageReport(
            referenceTokenCount = ref.size,
            matchedTokenCount = matched,
            coveragePercent = (matched * 100) / ref.size,
            missedWords = missed.take(14),
            insertedCount = (hyp.size - matched).coerceAtLeast(0),
            noteDe = NOTE_DE
        )
    }
}
