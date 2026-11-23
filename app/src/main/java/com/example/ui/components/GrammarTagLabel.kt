package com.example.ui.components

/**
 * Maps machine-style vocabulary category tokens (e.g. NOUN_ENGINEERING from the
 * content bundle) to a learner-facing German label. Tags that are already
 * human-readable (spaces, umlauts, punctuation) pass through unchanged.
 */
private val wordClassLabels = mapOf(
    "NOUN" to "Substantiv",
    "VERB" to "Verb",
    "ADJ" to "Adjektiv",
    "PHRASE" to "Redemittel"
)

private val topicLabels = mapOf(
    "ENGINEERING" to "Engineering",
    "COACHING" to "Coaching",
    "AMT" to "Amt",
    "UNI" to "Uni",
    "UNI_ADMIN" to "Uni-Verwaltung",
    "UNIVERSITY" to "Uni",
    "WORKPLACE" to "Arbeitsplatz",
    "HOUSING" to "Wohnen",
    "MEETING" to "Besprechung",
    "FORMAL" to "Formeller Kontext",
    "TEAM" to "Team",
    "FEEDBACK" to "Feedback",
    "DEADLINE" to "Frist",
    "SOCIAL" to "Soziales",
    "GENERAL" to "Allgemein"
)

private val machineToken = Regex("[A-Z][A-Z0-9_]*")

fun grammarTagDisplayLabel(tag: String): String {
    if (tag.isBlank()) return tag
    if (!machineToken.matches(tag)) return tag
    val segments = tag.split('_')
    val wordClass = wordClassLabels[segments.first()]
    val topicSegments = if (wordClass != null) segments.drop(1) else segments
    val topicKey = topicSegments.joinToString("_")
    val topic = topicLabels[topicKey]
        ?: topicSegments.joinToString(" ") { part ->
            part.lowercase().replaceFirstChar { it.uppercase() }
        }
    return if (wordClass != null && topic.isNotBlank()) "$wordClass · $topic" else topic
}
