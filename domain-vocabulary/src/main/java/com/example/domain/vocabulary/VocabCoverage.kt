package com.example.domain.vocabulary

/**
 * Lingvist-style coverage maths (Lane M, 3 Dec 2026, Instinct): how much of a real text a
 * vocabulary covers. Pure Kotlin. The corpus is the app's own authored example sentences.
 */
object VocabCoverage {
    private val TOKEN = Regex("[\\p{L}\\p{M}]+")
    private val skip = setOf("etwas", "jdn", "jdm", "jmdn", "jmdm", "jemanden", "jemandem", "jemand", "sich", "jmd")

    fun tokenize(text: String): List<String> = TOKEN.findAll(text).map { it.value.lowercase() }.toList()

    /** Share (0..1) of tokens whose frequency rank is within the n most frequent words. */
    fun coverageAtRank(tokens: List<String>, rankOf: (String) -> Int, n: Int): Double =
        if (tokens.isEmpty()) 0.0 else tokens.count { rankOf(it) <= n }.toDouble() / tokens.size

    fun curve(tokens: List<String>, rankOf: (String) -> Int, points: List<Int>): List<Pair<Int, Double>> =
        points.map { it to coverageAtRank(tokens, rankOf, it) }

    /** Linear interpolation of a curve at x (clamped). */
    fun interpolate(curve: List<Pair<Int, Double>>, x: Int): Double {
        if (curve.isEmpty()) return 0.0
        if (x <= curve.first().first) return curve.first().second
        if (x >= curve.last().first) return curve.last().second
        val i = curve.indexOfLast { it.first <= x }
        val (x0, y0) = curve[i]
        val (x1, y1) = curve[i + 1]
        return y0 + (y1 - y0) * (x - x0).toDouble() / (x1 - x0)
    }

    /** Words of the given expressions that count as known (lowercase, 3+ letters, no filler). */
    fun knownTokens(expressions: Collection<String>): Set<String> =
        expressions.flatMap { tokenize(it) }.filter { it.length >= 3 && it !in skip }.toSet()

    /** Share (0..1) of a text's tokens that are in the known set. */
    fun knownCoverage(tokens: List<String>, known: Set<String>): Double =
        if (tokens.isEmpty()) 0.0 else tokens.count { it in known }.toDouble() / tokens.size

    /** Character ranges of known words in the text. */
    fun highlightSpans(text: String, known: Set<String>): List<IntRange> =
        TOKEN.findAll(text).filter { it.value.lowercase() in known }.map { it.range }.toList()
}
