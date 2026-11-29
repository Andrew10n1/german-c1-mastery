package com.example.domain.engine

import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import java.util.UUID

/**
 * In-app report for AI-generated content (Play: apps with AI-generated content
 * must offer an in-app way to report inappropriate AI-generated content).
 * The app's AI content is the "Illustration: KI-generiert" artwork and the
 * AI Coach feedback; this report covers both, plus anything else the learner
 * flags. Reports are stored on-device in DataStore (ContentPrefs
 * .AI_CONTENT_REPORTS) with the same pipe-delimited encoding as
 * CoachFeedbackRequest, and can be forwarded via the system share sheet.
 * There is no backend and no developer e-mail in the app yet (the Impressum
 * contact is still the "[E-Mail wird ergänzt]" placeholder) — once the owner
 * provides it, the share should become a mailto: to that address.
 */
enum class AiReportKind(val labelDe: String) {
    IMAGE("KI-Bild"),
    FEEDBACK("KI-Rückmeldung"),
    OTHER("Sonstiges")
}

enum class AiReportReason(val labelDe: String) {
    INAPPROPRIATE("Unangemessen"),
    MISLEADING("Irreführend / falsch"),
    OFFENSIVE("Beleidigend"),
    OTHER("Sonstiges")
}

data class AiContentReport(
    val id: String,
    val recordedAtMs: Long,
    val kind: AiReportKind,
    val reason: AiReportReason,
    val note: String = ""
) {
    fun encode(): String = listOf(
        FORMAT_VERSION.toString(),
        sanitize(id),
        recordedAtMs.toString(),
        kind.name,
        reason.name,
        sanitize(note)
    ).joinToString(FIELD_SEP)

    private fun sanitize(text: String) =
        text.replace(FIELD_SEP, " ").replace(LIST_SEP, " ").replace(RECORD_SEP, " ")

    companion object {
        private const val FORMAT_VERSION = 1
        private const val FIELD_SEP = "|"
        private const val LIST_SEP = ";"
        private const val RECORD_SEP = "~"

        fun create(kind: AiReportKind, reason: AiReportReason, note: String): AiContentReport =
            AiContentReport(
                id = UUID.randomUUID().toString(),
                recordedAtMs = System.currentTimeMillis(),
                kind = kind,
                reason = reason,
                note = note
            )

        fun decode(raw: String?): AiContentReport? {
            if (raw.isNullOrBlank()) return null
            val parts = raw.split(FIELD_SEP)
            if (parts.size < 5) return null
            val at = parts[2].toLongOrNull() ?: return null
            return AiContentReport(
                id = parts[1],
                recordedAtMs = at,
                kind = AiReportKind.entries.firstOrNull { it.name == parts[3] } ?: AiReportKind.OTHER,
                reason = AiReportReason.entries.firstOrNull { it.name == parts[4] } ?: AiReportReason.OTHER,
                note = parts.getOrNull(5).orEmpty()
            )
        }

        fun encodeAll(reports: List<AiContentReport>): String =
            reports.joinToString(RECORD_SEP) { it.encode() }

        fun decodeAll(raw: String?): List<AiContentReport> =
            raw?.split(RECORD_SEP)?.mapNotNull { decode(it) }.orEmpty()

        /** German share text for one report (system share sheet). */
        fun toShareText(report: AiContentReport): String {
            val date = SimpleDateFormat("dd.MM.yyyy, HH:mm", Locale.GERMANY)
                .format(Date(report.recordedAtMs))
            return listOf(
                "Meldung zu KI-generierten Inhalten (Sonare)",
                "Art: ${report.kind.labelDe}",
                "Grund: ${report.reason.labelDe}",
                "Zeit: $date",
                "Hinweis: ${report.note.ifBlank { "–" }}",
                "Meldungs-ID: ${report.id}"
            ).joinToString("\n")
        }
    }
}
