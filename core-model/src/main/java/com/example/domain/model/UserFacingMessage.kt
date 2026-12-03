package com.example.domain.model

/**
 * 3 Dec 2026 (Instinct, lane L bug scan): screens showed `throwable.localizedMessage`
 * verbatim, so a network or database failure leaked English library text such as
 * "Unable to resolve host" or "no such table" into the German UI. Only a message that
 * is clearly one of the app's own short German lines is passed through; anything else
 * (library text, stack-style text, URLs, very long text) is replaced by [fallback].
 */
private val GERMAN_MARKER = Regex(
    "[äöüÄÖÜß]|\\b(nicht|konnte|wurde|bitte|erneut|kein|keine|Die|Der|Das|Dein|Deine|Versuch|gerade)\\b"
)
private val TECHNICAL_MARKER = Regex(
    "fehlgeschlagen|konnte nicht|konnten nicht|Exception|java\\.|kotlin\\.|android\\.|androidx\\.|https?://|\\bat [a-z]+\\.|SQLite|errno|Unable to|failed|timeout",
    RegexOption.IGNORE_CASE
)

fun Throwable?.userFacingGerman(fallback: String): String {
    val raw = this?.localizedMessage?.trim().orEmpty()
    if (raw.isEmpty() || raw.length > 160) return fallback
    if (TECHNICAL_MARKER.containsMatchIn(raw)) return fallback
    return if (GERMAN_MARKER.containsMatchIn(raw)) raw else fallback
}
