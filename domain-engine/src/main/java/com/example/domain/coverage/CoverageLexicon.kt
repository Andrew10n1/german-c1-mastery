package com.example.domain.coverage

import java.io.InputStream

/**
 * German form -> lemma -> frequency-rank lookup for coverage targeting.
 *
 * Data comes from `de_coverage_lexicon.tsv` (built by tools/coverage/build_lexicon.py from
 * FrequencyWords/OpenSubtitles CC-BY-SA-4.0 and michmech lemmatization-lists ODbL-1.0; see
 * docs/engine/coverage-targeting.md). Pure JVM, no Android types.
 *
 * Unknown forms get a conservative fallback lemma guess (suffix stripping against the lexicon),
 * and otherwise rank [UNKNOWN_RANK].
 */
class CoverageLexicon private constructor(
    private val lemmaOfForm: Map<String, String>,
    private val rankOfLemma: Map<String, Int>
) {
    val lemmaCount: Int get() = rankOfLemma.size

    /** Lemma of [token] (any case). Falls back to suffix stripping, then the lowercased token. */
    fun lemmaOf(token: String): String {
        val t = token.lowercase()
        lemmaOfForm[t]?.let { return it }
        for (c in strippedCandidates(t)) lemmaOfForm[c]?.let { return it }
        return t
    }

    /** Frequency rank of the lemma of [token] (1 = most frequent), [UNKNOWN_RANK] if not in the lexicon. */
    fun rankOf(token: String): Int = rankOfLemma[lemmaOf(token)] ?: UNKNOWN_RANK

    fun contains(token: String): Boolean = rankOf(token) != UNKNOWN_RANK

    private fun strippedCandidates(t: String): Sequence<String> = sequence {
        if (t.length < 5) return@sequence
        for (suffix in SUFFIXES) {
            if (t.endsWith(suffix) && t.length - suffix.length >= 3) {
                val stem = t.dropLast(suffix.length)
                yield(stem)
                yield(stem + "e")
                yield(stem + "en")
            }
        }
        if (t.startsWith("ge") && t.endsWith("t") && t.length > 6) {
            val stem = t.removePrefix("ge").dropLast(1)
            yield(stem + "en")
        }
    }

    companion object {
        const val UNKNOWN_RANK = Int.MAX_VALUE
        private val SUFFIXES = listOf("ern", "en", "es", "er", "em", "st", "et", "te", "e", "n", "s", "t")

        /** Parses `form<TAB>lemma<TAB>rank` lines; malformed lines are skipped. */
        fun parse(lines: Sequence<String>): CoverageLexicon {
            val forms = HashMap<String, String>(65_536)
            val ranks = HashMap<String, Int>(40_000)
            for (raw in lines) {
                val p = raw.trimEnd('\r', '\n').split('\t')
                if (p.size != 3) continue
                val rank = p[2].toIntOrNull() ?: continue
                forms[p[0]] = p[1]
                ranks[p[1]] = rank
            }
            return CoverageLexicon(forms, ranks)
        }

        fun parse(stream: InputStream): CoverageLexicon =
            stream.bufferedReader(Charsets.UTF_8).use { parse(it.lineSequence()) }
    }
}
