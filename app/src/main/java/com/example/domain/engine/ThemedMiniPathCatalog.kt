package com.example.domain.engine

/**
 * Short workplace-themed 5-day paths (feature review #5). A presentation and
 * ordering layer over already-authored, already-graded curriculum content —
 * no new scenarios, no new schema, no fake completion.
 *
 * Each path has exactly five existing unit/scenario ids. Completion is derived
 * from the existing four-step repo progress (`completedStepsCount >= 4`) or the
 * existing story-arc progress, never from a tap.
 */
data class MiniPathDay(
    val contentId: String,
    val titleDe: String,
    val isRoleplay: Boolean = false
)

data class ThemedMiniPath(
    val id: String,
    val titleDe: String,
    val subtitleDe: String,
    val days: List<MiniPathDay>
) {
    val size: Int get() = days.size
}

object ThemedMiniPathCatalog {

    val paths: List<ThemedMiniPath> = listOf(
        ThemedMiniPath(
            id = "path_disagree_meeting",
            titleDe = "Differenziert widersprechen im Meeting",
            subtitleDe = "Fünf kurze Tage: Einwand, Konzession, Deeskalation, Moderation, Verhandlung.",
            days = listOf(
                MiniPathDay("s3-disagree", "Sachlich widersprechen"),
                MiniPathDay("c1x-argument-concession", "Einwand aufnehmen, Logik behalten"),
                MiniPathDay("s3-deescalate", "Spannung im Gespräch abbauen"),
                MiniPathDay("s5-facilitate", "Diskussion souverän moderieren"),
                MiniPathDay("s3-negotiate", "Zu einer Lösung verhandeln")
            )
        ),
        ThemedMiniPath(
            id = "path_explain_fault",
            titleDe = "Einen Fehler souverän erklären",
            subtitleDe = "Fünf kurze Tage: Ablauf, Feedback, Evidenz, Hypothese, Ergebnis verteidigen.",
            days = listOf(
                MiniPathDay("s1-explain", "Ablauf verständlich erklären"),
                MiniPathDay("s1-feedback", "Konstruktiv Rückmeldung geben"),
                MiniPathDay("c1x-data-evidence", "Daten und Evidenzgrenzen benennen"),
                MiniPathDay("eng_review_hypothese", "Hypothese im Review vertreten", isRoleplay = true),
                MiniPathDay("eng_abschluss_ergebnis", "Ergebnis und Grenzen erklären", isRoleplay = true)
            )
        )
    )

    fun path(id: String): ThemedMiniPath? = paths.find { it.id == id }

    /** Day completion from the existing four-step unit progress contract. */
    fun dayDone(day: MiniPathDay, completedUnitIds: Set<String>, completedStoryIds: Set<String>): Boolean =
        if (day.isRoleplay) day.contentId in completedStoryIds else day.contentId in completedUnitIds

    fun nextDayIndex(path: ThemedMiniPath, completedUnitIds: Set<String>, completedStoryIds: Set<String>): Int =
        path.days.indexOfFirst { !dayDone(it, completedUnitIds, completedStoryIds) }
            .takeIf { it >= 0 } ?: path.days.lastIndex
}
