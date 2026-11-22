package com.example.domain.vocabulary

import java.util.Locale

/**
 * Inline key-term highlighting for the reading surface: computes the exact
 * UTF-16 spans at which a passage's glossed key terms occur, so the UI can
 * mark them inside the text instead of only listing them below it.
 *
 * Tokenization is shared with [GermanWordTapTargets] so a highlighted span is
 * always exactly one tap target (or a consecutive run of tap targets for a
 * multi-word term) — a highlight never starts or ends mid-word, and a term
 * never matches inside a longer word ("Einschränkung" does not light up the
 * "schränk" of another token; "überhören" does not light up "hören").
 */
object ReadingHighlights {

    data class Span(val term: String, val start: Int, val endExclusive: Int)

    /**
     * Every occurrence of each term in [terms], as spans in [text], ordered by
     * position. Matching is case-insensitive on whole tokens; a multi-word
     * term matches a consecutive run of whole tokens. Unknown or absent terms
     * simply yield no spans — highlighting is additive and never fails.
     */
    fun spans(text: String, terms: List<String>): List<Span> {
        if (text.isEmpty() || terms.isEmpty()) return emptyList()
        val wanted = terms.map { it.trim() }.filter { it.isNotEmpty() }
            .map { term -> term to term.lowercase(Locale.ROOT).split(Regex("\\s+")) }
        val tokens = GermanWordTapTargets.inText(text)
        val lowered = tokens.map { it.word.lowercase(Locale.ROOT) }
        val result = mutableListOf<Span>()
        for ((term, parts) in wanted) {
            if (parts.size > tokens.size) continue
            for (i in 0..tokens.size - parts.size) {
                var matches = true
                for (j in parts.indices) {
                    if (lowered[i + j] != parts[j]) { matches = false; break }
                }
                if (matches) {
                    result.add(Span(term, tokens[i].start, tokens[i + parts.size - 1].endExclusive))
                }
            }
        }
        return result.sortedBy { it.start }
    }

    /**
     * The index of the curated gloss a tapped word belongs to, or -1 when the
     * word is not one of the highlighted terms. Single source of truth for the
     * "tap a marked word → open its curated annotation" wiring.
     */
    fun termIndex(word: String, terms: List<String>): Int {
        val needle = word.trim().lowercase(Locale.ROOT)
        if (needle.isEmpty()) return -1
        return terms.indexOfFirst { it.trim().lowercase(Locale.ROOT) == needle }
    }
}
