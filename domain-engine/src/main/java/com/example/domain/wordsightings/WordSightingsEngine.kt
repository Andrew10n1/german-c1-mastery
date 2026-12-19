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
    /** Link back to the original item; null when the source has no URL. */
    val url: String? = null,
)

/** A single sighting: one saved word found inside one real sentence. */
data class WordSighting(
    val lemma: String,
    /** The surface form actually matched in the sentence. */
    val matchedForm: String,
    val sentence: String,
    val source: String,
    val title: String,
    val feedItemId: String,
    val publishedEpochSec: Long,
    /** Link back to the original item; null when the source has no URL. */
    val sourceUrl: String? = null,
)

object WordSightingsEngine {

    /**
     * Whole-word matcher, case-insensitive on the first letter only is NOT used:
     * German capitalization carries meaning (nominalization), so matching is
     * fully case-insensitive but always on word boundaries — "Wert" must not
     * match inside "Wertpapier". All forms of one word are combined into a
     * single alternation regex so each sentence is scanned once per word.
     */
    private fun formsRegex(forms: List<String>): Regex {
        val alternation = forms.joinToString("|") { Regex.escape(it) }
        // Unicode-aware boundaries: not preceded/followed by a letter.
        return Regex("(?<![\\p{L}])(?:$alternation)(?![\\p{L}])", RegexOption.IGNORE_CASE)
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

    /**
     * All sentences of [item] that contain at least one form of [word].
     * The saved forms are expanded with [GermanInflection] so conjugated verbs
     * (including separated prefixes), noun plurals and declined adjectives
     * match too. The returned pair is sentence to the surface form as it
     * actually appears in the text.
     */
    fun sentencesContaining(word: SavedWord, item: FeedItem): List<Pair<String, String>> =
        matchingForms(word)?.let { findMatches(it, splitSentences(item.text)) }.orEmpty()

    private fun matchingForms(word: SavedWord): Regex? {
        val forms = (word.forms + word.lemma)
            .flatMap { GermanInflection.formsFor(it) }
            .map { it.trim() }
            .filter { it.isNotEmpty() }
            .distinct()
        return forms.takeIf { it.isNotEmpty() }?.let(::formsRegex)
    }

    private fun findMatches(regex: Regex, sentences: List<String>): List<Pair<String, String>> =
        sentences.mapNotNull { sentence -> regex.find(sentence)?.let { sentence to it.value } }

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
            .map { item -> item to splitSentences(item.text) }
        val result = LinkedHashMap<String, List<WordSighting>>()
        for (word in words) {
            val regex = matchingForms(word) ?: continue
            val candidates = mutableListOf<WordSighting>()
            for ((item, sentences) in usable) {
                for ((sentence, form) in findMatches(regex, sentences)) {
                    candidates += WordSighting(
                        lemma = word.lemma,
                        matchedForm = form,
                        sentence = sentence,
                        source = item.source,
                        title = item.title,
                        feedItemId = item.id,
                        publishedEpochSec = item.publishedEpochSec,
                        sourceUrl = item.url,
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
