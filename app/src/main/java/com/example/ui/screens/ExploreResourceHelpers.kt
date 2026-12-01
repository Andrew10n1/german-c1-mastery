package com.example.ui.screens

import com.example.data.resource.GermanLearningResource
import com.example.data.resource.GermanResourceFormat
import com.example.data.resource.ResourceOrigin
import com.example.ui.ds.DsMood
import com.example.ui.icons.AppIcon
import kotlin.math.ceil

/** Full metadata line for the featured story: source, format, then the
 *  quiet parts (reading time for text, date, provenance, difficulty). */
internal fun exploreMetaLine(resource: GermanLearningResource, includeReadingTime: Boolean): String =
    (listOf(resource.sourceName, resource.format.displayLabel()) +
        exploreMetaParts(resource, includeReadingTime)).joinToString(" · ")

/** Quiet metadata parts after the source/format kicker (directive §3.2):
 *  reading time for text (never for audio/video — the summary's word count
 *  is not an episode length), date, provenance, and the difficulty marker.
 *  Difficulty is one quiet word, never louder than the headline — and it
 *  only exists where the data has it: GermanLearningResource carries no
 *  CEFR field. practiceTier is a practice tier, not a difficulty level;
 *  only HARD_MODE is surfaced, as "Anspruchsvoll". No difficulty is
 *  invented for any other resource. */
internal fun exploreMetaParts(resource: GermanLearningResource, includeReadingTime: Boolean): List<String> {
    val parts = mutableListOf<String>()
    if (includeReadingTime && resource.format != GermanResourceFormat.VIDEO &&
        resource.format != GermanResourceFormat.PODCAST
    ) {
        parts += "${estimateReadingTime(resource.summaryDe)} Min Lesezeit"
    }
    resource.publishedAt?.takeIf { it.isNotBlank() }?.let { parts += it }
    when (resource.origin) {
        ResourceOrigin.LIVE_FEED -> parts += "Live"
        ResourceOrigin.CACHED_FEED, ResourceOrigin.STALE_FEED -> parts += "Zwischenspeicher"
        else -> Unit
    }
    if (resource.practiceTier == "HARD_MODE") parts += "Anspruchsvoll"
    return parts
}

/** Where an Entdecken card opens its source. In-app surfaces come first; the
 *  browser is the last resort (§47.19). */
internal enum class ExploreOpenRoute { AUDIO_SHEET, STUDY_CARD, READER, EXTERNAL }

/**
 * Routing contract for every catalogued format (see
 * [com.example.data.resource.NativeArticleRepository.load] for the rights rule
 * behind it). `preferOriginal` article-like sources carry graphics,
 * interactions or rights notes; the repository refuses a text-reduced copy of
 * them, so they open the in-app study card instead. Routing them to the reader
 * could only ever produce its failure state.
 */
internal fun exploreOpenRoute(resource: GermanLearningResource): ExploreOpenRoute =
    when (resource.format) {
        GermanResourceFormat.PODCAST ->
            if (resource.podcastFeedId.isNullOrBlank()) {
                ExploreOpenRoute.STUDY_CARD
            } else {
                ExploreOpenRoute.AUDIO_SHEET
            }
        GermanResourceFormat.VIDEO,
        GermanResourceFormat.NEWS_BRIEF,
        GermanResourceFormat.NEWS_ANALYSIS,
        GermanResourceFormat.SCIENCE_TALK,
        GermanResourceFormat.LEARNING_REFERENCE -> ExploreOpenRoute.STUDY_CARD
        GermanResourceFormat.ARTICLE,
        GermanResourceFormat.VISUAL_MAGAZINE ->
            if (resource.preferOriginal) ExploreOpenRoute.STUDY_CARD else ExploreOpenRoute.READER
        else -> ExploreOpenRoute.EXTERNAL
    }

/** Per-medium action (lane C, directive §3.2): video is watched, audio is
 *  listened to — only text is read. Shared by the featured story and the
 *  stream entries so the wording cannot drift between them. A rights-protected
 *  article-like source is not read in-app but studied as a card, so its label
 *  says so. */
internal fun actionLabelFor(resource: GermanLearningResource): String = when (resource.format) {
    GermanResourceFormat.VIDEO -> "Ansehen"
    GermanResourceFormat.PODCAST ->
        if (resource.podcastFeedId.isNullOrBlank()) "Quelle öffnen" else "Anhören"
    GermanResourceFormat.ARTICLE,
    GermanResourceFormat.VISUAL_MAGAZINE ->
        if (resource.preferOriginal) "Lernkarte" else "Lesen"
    else -> "Lesen"
}

internal fun actionIconFor(resource: GermanLearningResource): AppIcon = when (resource.format) {
    GermanResourceFormat.VIDEO -> AppIcon.PLAY
    GermanResourceFormat.PODCAST -> AppIcon.LISTENING
    GermanResourceFormat.ARTICLE,
    GermanResourceFormat.VISUAL_MAGAZINE ->
        if (resource.preferOriginal) AppIcon.LEARN else AppIcon.READING
    else -> AppIcon.READING
}

/** First real German sentence from the resource's own authored text, in
 *  priority order: how a session should use it, its curriculum role, its
 *  summary. Nothing is invented: the sentence is taken verbatim from the
 *  content-bank entry (or the live feed item) and shown with its source.
 *  The collocation bank (CollocationRegistry) cannot supply this section:
 *  it needs vocab cards + listening missions, which ExploreScreen never
 *  receives — wiring a new data flow is outside this screen's files. */
internal fun expressionSentenceFor(resource: GermanLearningResource): String? {
    for (text in listOf(resource.sessionUseDe, resource.roleDe, resource.summaryDe)) {
        val clean = text?.trim().orEmpty()
        if (clean.isBlank()) continue
        val sentences = Regex(".*?[.!?…](?=\\s|$)", RegexOption.DOT_MATCHES_ALL)
            .findAll(clean).map { it.value.trim() }.toList()
        val sentence = sentences.firstOrNull { it.length >= 12 } ?: sentences.firstOrNull() ?: clean
        val shown = if (sentence.length > 220) sentence.take(220).trimEnd() + "…" else sentence
        if (shown.isNotBlank()) return shown
    }
    return null
}
internal fun iconForFormat(format: GermanResourceFormat): AppIcon = when (format) {
    GermanResourceFormat.ARTICLE -> AppIcon.READING
    GermanResourceFormat.VISUAL_MAGAZINE -> AppIcon.EXPLORE
    GermanResourceFormat.VIDEO -> AppIcon.PLAY
    GermanResourceFormat.PODCAST -> AppIcon.LISTENING
    else -> AppIcon.READING
}

internal fun moodForFormat(format: GermanResourceFormat): DsMood = when (format) {
    GermanResourceFormat.ARTICLE -> DsMood.PRIMARY
    GermanResourceFormat.VISUAL_MAGAZINE -> DsMood.SECONDARY
    GermanResourceFormat.VIDEO -> DsMood.SUCCESS
    GermanResourceFormat.PODCAST -> DsMood.GOLD
    else -> DsMood.NEUTRAL
}

private val exploreInterestTokenSeparator = Regex("[^\\p{L}\\p{M}]+")

/** Scores a resource using the existing title/summary/source prefix-match rules. */
internal fun exploreInterestScore(resource: GermanLearningResource, interestTopics: Set<String>): Int {
    val contentTerms = "${resource.title} ${resource.summaryDe} ${resource.sourceName}"
        .lowercase()
        .split(exploreInterestTokenSeparator)
        .filter(String::isNotBlank)
    return interestTopics.sumOf { topic ->
        val topicTerms = topic.lowercase().split(exploreInterestTokenSeparator)
        topicTerms.count { target ->
            contentTerms.any { content -> content.startsWith(target) || target.startsWith(content) }
        }
    }
}

internal fun estimateReadingTime(text: String): Int {
    val words = text.split(Regex("\\s+")).count { it.isNotBlank() }
    return maxOf(1, ceil(words / 200.0).toInt()) // ~200 words/min for C1 German
}

internal fun GermanResourceFormat.displayLabel(): String = when (this) {
    GermanResourceFormat.ARTICLE -> "ARTIKEL"
    GermanResourceFormat.VISUAL_MAGAZINE -> "MAGAZIN"
    GermanResourceFormat.VIDEO -> "VIDEO"
    GermanResourceFormat.PODCAST -> "PODCAST"
    GermanResourceFormat.NEWS_BRIEF -> "NEWS"
    GermanResourceFormat.NEWS_ANALYSIS -> "ANALYSE"
    GermanResourceFormat.SCIENCE_TALK -> "WISSEN"
    GermanResourceFormat.LEARNING_REFERENCE -> "LERNWISSEN"
}
