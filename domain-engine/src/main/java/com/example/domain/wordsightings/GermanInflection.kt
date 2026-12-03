package com.example.domain.wordsightings

/**
 * Heuristic German inflection for Wort-Sichtungen — Lane H audit fix,
 * 3 Dec 2026 (Instinct).
 *
 * A saved word rarely shows up in the press as the exact dictionary form:
 * verbs are conjugated (and separable prefixes split off to the end of the
 * clause), nouns are pluralized or declined, adjectives take endings. This
 * expander generates the regular surface forms of a lemma so the matcher can
 * find them. It is deliberately conservative (word-boundary matching stays in
 * the engine, candidates shorter than 3 letters are dropped) and honest about
 * its limits: irregular stems (ging, kam, ist) are NOT generated, those still
 * need to be in the saved word's form list.
 */
object GermanInflection {

    // Longest first so "heraus" wins over "her".
    private val SEPARABLE_PREFIXES = listOf(
        "zusammen", "entgegen", "zurück", "weiter", "heraus", "hinein", "hervor",
        "ab", "an", "auf", "aus", "bei", "da", "ein", "empor", "fest", "fort",
        "her", "hin", "los", "mit", "nach", "nieder", "statt", "um", "vor",
        "weg", "wieder", "zu",
    )

    /** All regular surface forms of [base], including [base] itself. */
    fun formsFor(base0: String): List<String> {
        val base = base0.trim()
        if (base.isEmpty()) return emptyList()
        if (base.length < 3) return listOf(base)
        val lower = base.lowercase()
        val out = linkedSetOf(base)

        val verbStem = verbStem(lower)
        if (verbStem != null) {
            val (stem, prefix) = verbStem
            // One-word forms (subordinate clauses, participles): prefix attached.
            val finite = listOf(
                stem + "e", stem + "st", stem + "t", stem + "en", stem + "et",
                stem + "te", stem + "test", stem + "tet", stem + "ten",
            )
            val participle = listOf("ge" + stem + "t", "ge" + stem + "et")
            out += finite.map { prefix + it }
            out += participle.map { prefix + it }
            if (prefix.isNotEmpty()) {
                // Main-clause separation: the finite stem stands alone
                // ("Er hört jetzt auf."). Some false positives vs. the unprefixed
                // verb are accepted; the audit asked for prefix/stem matching.
                out += finite
            }
        } else if (base[0].isUpperCase()) {
            // Noun: regular plurals and genitive.
            out += listOf(base + "n", base + "en", base + "e", base + "er", base + "s", base + "es")
            // Umlaut plural (Haus -> Häuser, Baum -> Bäume, Buch -> Bücher).
            // The umlaut lands on the last a/o/u that is not the second half of
            // a diphthong (au/eu umlaut to äu: Haus -> Häuser, not Haüser).
            val idx = lower.indices.lastOrNull { i ->
                lower[i] in "aou" && !(lower[i] == 'u' && i > 0 && (lower[i - 1] == 'a' || lower[i - 1] == 'e'))
            } ?: -1
            if (idx >= 0) {
                val umlauted = base.substring(0, idx) + when (lower[idx]) {
                    'a' -> 'ä'
                    'o' -> 'ö'
                    else -> 'ü'
                } + base.substring(idx + 1)
                out += umlauted + "e"
                out += umlauted + "er"
            }
        } else if (lower.last() != 'n' && lower.last() != 's') {
            // Adjective/adverb: comparison-free declension endings. Words ending
            // in -n/-s are left alone ("tun" must not spawn "Tuner").
            out += listOf(base + "e", base + "en", base + "er", base + "es", base + "em")
        }
        return out.filter { it.length >= 3 }.distinct()
    }

    /** (stem, separablePrefix) when [lower] looks like a regular verb, else null. */
    private fun verbStem(lower: String): Pair<String, String>? {
        fun stemOf(rest: String): String? = when {
            rest.endsWith("ern") || rest.endsWith("eln") -> rest.dropLast(1)
            rest.endsWith("en") && rest.length >= 4 -> rest.dropLast(2)
            else -> null
        }
        // Separable compound first: longest prefix whose remainder is a verb.
        for (prefix in SEPARABLE_PREFIXES) {
            if (lower.startsWith(prefix) && lower.length > prefix.length) {
                val rest = lower.substring(prefix.length)
                val stem = stemOf(rest)
                if (stem != null && stem.length >= 2) return stem to prefix
            }
        }
        val stem = stemOf(lower)
        return if (stem != null && stem.length >= 2) stem to "" else null
    }
}
