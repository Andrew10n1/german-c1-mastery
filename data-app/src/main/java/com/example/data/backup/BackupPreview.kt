package com.example.data.backup

/** One row of the "Vorschau": what this device holds now versus what the file would put there. */
data class PreviewLine(val labelDe: String, val current: Int, val incoming: Int)

/**
 * The dry run shown before an import. Built from two payloads (device now, file), touches nothing.
 * Import REPLACES every area; there is no merge, so every line is a before/after pair.
 */
data class BackupPreview(
    val header: BackupHeader,
    val lines: List<PreviewLine>,
    /** Areas that are replaced without a countable number (settings, reading state, journal ...). */
    val otherAreasDe: List<String>,
    val incomingProfileName: String,
    val currentProfileName: String
)

object BackupPreviewBuilder {

    private class Area(val labelDe: String, val tables: List<String>)

    private val COUNTED = listOf(
        Area("Gespeicherte Wörter", listOf("saved_word_senses")),
        Area("Wiederholungskarten", listOf("srs_card_state")),
        Area("Lerntage", listOf("daily_activity")),
        Area("Übungsergebnisse", listOf("assessment_results", "learning_observations", "mastery_events")),
        Area("Schreibabgaben", listOf("writing_submissions")),
        Area("Lektionen", listOf("authentic_lessons")),
        Area("Gesprächsrunden", listOf("discussion_turns"))
    )

    val OTHER_AREAS_DE: List<String> = listOf(
        "Einstellungen und Profil",
        "Lesezeichen, Notizen und Leseposition",
        "Fehler-Journal",
        "Karteikarten-Boxen und Sammlungen",
        "Hör- und Videoposition",
        "FSRS-Personalisierung",
        // 12 Dec 2026: filesDir/progress (level history, check-in skills, weekly mistake-pattern counts).
        "Verlauf: Niveau, Check-ins und Fehlermuster"
    )

    private fun count(payload: BackupPayload, tables: List<String>): Int =
        tables.sumOf { payload.roomTables[it]?.rows?.size ?: 0 }

    fun profileOf(payload: BackupPayload): LocalProfile {
        val content = payload.dataStores["german_c1_content"].orEmpty()
        return LocalProfile.fromValues(
            (content[LocalProfile.KEY_NAME] as? PrefValue.Str)?.value,
            (content[LocalProfile.KEY_INITIALS] as? PrefValue.Str)?.value,
            (content[LocalProfile.KEY_CREATED_AT] as? PrefValue.Int64)?.value
        )
    }

    fun build(header: BackupHeader, current: BackupPayload, incoming: BackupPayload): BackupPreview =
        BackupPreview(
            header = header,
            lines = COUNTED.map { PreviewLine(it.labelDe, count(current, it.tables), count(incoming, it.tables)) },
            otherAreasDe = OTHER_AREAS_DE,
            incomingProfileName = profileOf(incoming).displayName,
            currentProfileName = profileOf(current).displayName
        )
}
