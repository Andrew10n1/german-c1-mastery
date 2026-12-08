package com.example.domain.engine

/**
 * Nacherzählen (8 Dec 2026): how much of a heard text's content a spoken retelling picks up. Rules only, no model.
 *
 * Key words are the content words of the original (5+ letters, not among the [COMMON_RANK] most frequent words, so function
 * words and very general verbs drop out), most repeated first, then rarer first. A key word counts as used when the retelling
 * contains a word with the same stem (first letters, so "Entscheidung" also matches "Entscheidungen"). It is a count of
 * content, not a grade of the learner's German; the UI says so.
 */
object RetellCoverage {
    const val COMMON_RANK = 400
    const val MAX_KEY_WORDS = 12
    private val WORD = Regex("[\\p{L}ÄÖÜäöüß]+")

    data class Result(val used: List<String>, val missed: List<String>, val retellWords: Int) {
        val percent: Int get() = if (used.size + missed.size == 0) 0 else used.size * 100 / (used.size + missed.size)
    }

    /** Stem used for matching: the word in lower case, cut to its first max(5, length - 3) letters. */
    fun stem(word: String): String {
        val w = word.lowercase()
        return w.take(maxOf(5, w.length - 3))
    }

    /** True when either word starts with the other's [stem] ("Entscheidung" / "Entscheidungen"). */
    fun sameStem(a: String, b: String): Boolean {
        val x = a.lowercase(); val y = b.lowercase()
        if (x.length < 4 || y.length < 4) return false // "die" must not match "Dienst"
        return y.startsWith(stem(x)) || x.startsWith(stem(y))
    }

    fun keyWords(original: String, ranks: Map<String, Int>, max: Int = MAX_KEY_WORDS): List<String> {
        val words = WORD.findAll(original).map { it.value }.filter { it.length >= 5 }
            .filter { (ranks[it.lowercase()] ?: Int.MAX_VALUE) > COMMON_RANK }.toList()
        val byStem = LinkedHashMap<String, MutableList<String>>()
        words.forEach { byStem.getOrPut(stem(it)) { mutableListOf() } += it }
        return byStem.values
            .sortedWith(compareByDescending<MutableList<String>> { it.size }.thenByDescending { ranks[it.first().lowercase()] ?: Int.MAX_VALUE })
            .take(max)
            .map { it.first() }
    }

    fun score(original: String, retelling: String, ranks: Map<String, Int>): Result {
        val keys = keyWords(original, ranks)
        val spoken = WORD.findAll(retelling).map { it.value.lowercase() }.toList()
        val (used, missed) = keys.partition { key -> spoken.any { sameStem(key, it) } }
        return Result(used, missed, spoken.size)
    }
}
