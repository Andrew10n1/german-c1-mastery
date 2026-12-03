package com.example.data.resource

/**
 * Fachgebiet (field of work/study), 3 Dec 2026, Instinct. Data, not an enum: the Profil
 * picker, the feed topics and the Tagesplan context rotation all read this list. A user
 * selects several; each selected field adds its [topics] to the effective interests, so feed
 * ranking, "Für dich" and the Tagesplan article pick follow with no extra wiring, and
 * [contextTrackIds] steer the unit context rotation across the selected fields.
 */
data class Fachgebiet(
    val id: String,
    val labelDe: String,
    /** One word for strips and lines (Heute mix, payoff). */
    val shortDe: String,
    val descriptionDe: String,
    val topics: Set<String>,
    /** ContextTrack ids (core-model) this field maps to; empty = none dedicated yet. */
    val contextTrackIds: List<String> = emptyList()
) {
    companion object {
        val ALL: List<Fachgebiet> = listOf(
            Fachgebiet("ENGINEERING_AUTOMOTIVE", "Ingenieurwesen & Automotive", "Automotive", "Technik, Fertigung, Elektromobilität", setOf("Technologie", "Wirtschaft"), listOf("ENGINEERING")),
            Fachgebiet("FOOTBALL_COACHING", "Fußball-Coaching", "Coaching", "Training, Taktik, Teamführung", setOf("Sport", "Gesellschaft"), listOf("COACHING")),
            Fachgebiet("MEDICINE", "Medizin", "Medizin", "Klinik, Forschung, Gesundheitswesen", setOf("Wissenschaft", "Gesellschaft")),
            Fachgebiet("LAW", "Recht", "Recht", "Verträge, Gesetze, Verwaltung", setOf("Gesellschaft", "Wirtschaft"), listOf("WORKPLACE")),
            Fachgebiet("IT_SOFTWARE", "IT & Software", "IT", "Entwicklung, Daten, digitale Produkte", setOf("Technologie", "Wissenschaft")),
            Fachgebiet("EDUCATION", "Bildung", "Bildung", "Schule, Hochschule, Lehre", setOf("Gesellschaft", "Kultur"), listOf("UNIVERSITY"))
        )

        fun byId(id: String): Fachgebiet? = ALL.firstOrNull { it.id == id }

        fun selected(ids: Set<String>): List<Fachgebiet> = ALL.filter { it.id in ids }

        /** User interests plus the topics of the selected fields. */
        fun effectiveInterests(interests: Set<String>, fieldIds: Set<String>): Set<String> =
            interests + selected(fieldIds).flatMap { it.topics }
    }
}
