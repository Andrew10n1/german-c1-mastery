package com.example.domain.model

/**
 * Authentic-content-first curriculum (owner directive, 1 Dec 2026): every one of the
 * 46 units is anchored on a deliberately selected, verified authentic German source.
 * The AI-generated unit reading stays in the app as explicitly labeled learning
 * support ("KI-Lerntext"); it is never presented as publisher content and, once a
 * unit's anchor is verified, never the default primary reading.
 *
 * Data lives in `assets/c1_authentic_readings.json`; loading and validation are in
 * `data/curriculum/AuthenticReadingLoader.kt`. The reader/player integration goes
 * through the existing GermanLearningResource -> NativeArticleRepository pipeline,
 * never a second reader.
 */

enum class AuthenticAnchorAvailability {
    /** Live-checked: reachable, German, main text extractable without any bypass. */
    VERIFIED,

    /** Only part of the text is legitimately accessible; tasks use that part only. */
    PARTIAL,

    /** Paywalled: no bypass. The reader offers the publisher link and the fallback. */
    PAYWALLED,

    /**
     * No verified source yet. The unit must say so honestly instead of silently
     * keeping its AI passage as the primary reading.
     */
    UNRESOLVED;

    companion object {
        fun from(value: String?): AuthenticAnchorAvailability = entries.firstOrNull {
            it.name.equals(value?.trim(), ignoreCase = true)
        } ?: UNRESOLVED
    }
}

/** One authentic source: the anchor itself or its fallback. */
data class AuthenticSourceRef(
    val title: String,
    val publisher: String,
    val url: String,
    val publishedAt: String? = null,
    /** Word count of the extracted body as measured at research time; 0 = unknown. */
    val wordCount: Int = 0
) {
    val isStructurallyUsable: Boolean
        get() = title.isNotBlank() && publisher.isNotBlank() && url.startsWith("https://")
}

/** A C1 expression taken from the source, with a short verbatim quote as context. */
data class SourceVocabularyItem(
    val expression: String,
    /** Short verbatim quote (a clause, not paragraphs) from the source text. */
    val contextSentenceDe: String,
    val meaningDe: String,
    val registerDe: String = ""
)

/** A grammar/rhetoric pattern actually present in the source. */
data class SourceGrammarPattern(
    val pattern: String,
    /** Short verbatim quote demonstrating the pattern, when legally quotable. */
    val exampleDe: String = ""
)

/**
 * A comprehension task written at research time and grounded in the extracted
 * source text. Never generated at runtime and never about content the learner
 * could not read.
 */
data class SourceComprehensionItem(
    val type: String = "Verständnis",
    val question: String,
    val options: List<String>,
    val correctIndex: Int,
    val explanationDe: String
) {
    val isStructurallyValid: Boolean
        get() = question.isNotBlank() && options.size >= 2 &&
            correctIndex in options.indices && explanationDe.isNotBlank()
}

data class AuthenticReadingAnchor(
    val unitId: String,
    /** article | report | interview | essay | analysis; other media stay in their own paths. */
    val anchorType: String = "article",
    val primary: AuthenticSourceRef,
    val fallback: AuthenticSourceRef? = null,
    val availability: AuthenticAnchorAvailability,
    /** 1-2 sentence German teaser written from the actual source at research time. */
    val summaryDe: String = "",
    val objectives: List<String> = emptyList(),
    val vocabulary: List<SourceVocabularyItem> = emptyList(),
    val grammarPatterns: List<SourceGrammarPattern> = emptyList(),
    val comprehension: List<SourceComprehensionItem> = emptyList(),
    val speakingPromptDe: String = "",
    val writingPromptDe: String = "",
    /** ISO date of the live availability check; null = not yet checked. */
    val verifiedAt: String? = null
) {
    /** True only when in-app reading of real publisher text is expected to work. */
    val readableInApp: Boolean
        get() = availability == AuthenticAnchorAvailability.VERIFIED ||
            availability == AuthenticAnchorAvailability.PARTIAL
}
