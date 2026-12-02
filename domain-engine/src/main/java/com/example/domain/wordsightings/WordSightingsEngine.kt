package com.example.domain.wordsightings

/**
 * Wort-Sichtungen ("your words in the wild") — Lane H new feature, 2 Dec 2026 (Instinct).
 *
 * Matches the learner's saved vocabulary against authentic feed content
 * (articles, podcast transcripts) and returns fresh real-press sentences that
 * contain their words. Pure domain logic: callers supply saved words and real
 * feed items; this engine never fabricates sentences.
 */

/** One saved vocabulary item. [forms] are all known surface forms, including the lemma. */
data class SavedWord(
    val lemma: String,
    val forms: List<String> = listOf(lemma),
)

/** One authentic content item from a feed (article or transcript). */
data class FeedItem(
    val id: String,
    val source: String,
    val title: String,
    val text: String,
    val publishedEpochSec: Long,
)

/** A single sighting: one saved word found inside one real sentence. */
data class WordSighting(
    val lemma: String,
    val matchedForm: String,
    val sentence: String,
    val source: String,
    val title: String,
    val feedItemId: String,
    val publishedEpochSec: Long,
)

object WordSightingsEngine {

    /**
     * Whole-word matcher, case-insensitive on the first letter only is NOT used:
     * German capitalization carries meaning (nominalization), so matching is
     * fully case-insensitive but always on word boundaries — "Wert" must not
     * match inside "Wertpapier".
     */
    private fun formRegex(form: String): Regex {
        val escaped = Regex.escape(form.trim())
        // Unicode-aware boundaries: not preceded/followed by a letter.
        return Regex("(?<![\\p{L}])$escaped(?![\\p{L}])", RegexOption.IGNORE_CASE)
    }

    /**
     * Naive German sentence splitter: splits after . ! ? when followed by
     * whitespace and an uppercase letter or quote. Good enough for locating a
     * readable context window; never throws away content silently (falls back
     * to the whole text when no split matches).
     */
    fun splitSentences(text: String): List<String> {
        val parts = Regex("(?<=[.!?])\\s+(?=[\\p{Lu}ÄÖÜ\"„'])").split(text.trim())
        return parts.map { it.trim() }.filter { it.isNotEmpty() }.ifEmpty { listOf(text.trim()) }
    }

    /** All sentences of [item] that contain at least one form of [word]. */
    fun sentencesContaining(word: SavedWord, item: FeedItem): List<Pair<String, String>> {
        val forms = (word.forms + word.lemma).map { it.trim() }.filter { it.isNotEmpty() }.distinct()
        if (forms.isEmpty()) return emptyList()
        val regexes = forms.map { it to formRegex(it) }
        val out = mutableListOf<Pair<String, String>>()
        for (sentence in splitSentences(item.text)) {
            val hit = regexes.firstOrNull { it.second.containsMatchIn(sentence) } ?: continue
            out += sentence to hit.first
        }
        return out
    }

    /**
     * Find sightings of every saved word across the feed.
     *
     * - At most [perWordLimit] sightings per word, newest first.
     * - Prefers source diversity: after the newest sighting, later picks skip
     *   sources already shown for that word while alternatives exist.
     * - Items with blank text are ignored.
     */
    fun findSightings(
        words: List<SavedWord>,
        feed: List<FeedItem>,
        perWordLimit: Int = 3,
    ): Map<String, List<WordSighting>> {
        val usable = feed.filter { it.text.isNotBlank() }.sortedByDescending { it.publishedEpochSec }
        val result = LinkedHashMap<String, List<WordSighting>>()
        for (word in words) {
            val candidates = mutableListOf<WordSighting>()
            for (item in usable) {
                for ((sentence, form) in sentencesContaining(word, item)) {
                    candidates += WordSighting(
                        lemma = word.lemma,
                        matchedForm = form,
                        sentence = sentence,
                        source = item.source,
                        title = item.title,
                        feedItemId = item.id,
                        publishedEpochSec = item.publishedEpochSec,
                    )
                }
            }
            if (candidates.isEmpty()) continue
            val picked = mutableListOf<WordSighting>()
            val usedSources = mutableSetOf<String>()
            // Newest first; prefer a source we have not shown yet for this word.
            var remaining = candidates.toList()
            while (picked.size < perWordLimit && remaining.isNotEmpty()) {
                val next = remaining.firstOrNull { it.source !in usedSources } ?: remaining.first()
                picked += next
                usedSources += next.source
                remaining = remaining - next
            }
            result[word.lemma] = picked
        }
        return result
    }

    /** Flat, newest-first list across all words, for a "Heute in der Presse" strip. */
    fun latestAcrossWords(
        words: List<SavedWord>,
        feed: List<FeedItem>,
        perWordLimit: Int = 3,
        totalLimit: Int = 10,
    ): List<WordSighting> =
        findSightings(words, feed, perWordLimit).values.flatten()
            .sortedByDescending { it.publishedEpochSec }
            .take(totalLimit)
}
