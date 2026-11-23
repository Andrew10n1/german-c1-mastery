package com.example.domain.engine

import com.example.domain.model.AdaptiveProductionPrompt
import com.example.domain.model.C1SkillDomain

/**
 * Interruption and repair drilling for the speak tab (Module 4: interruptions,
 * clarifying misunderstandings, disagreeing naturally, thinking aloud).
 *
 * Deterministic, day-rotated drills: no AI generation, no invented content.
 * Each drill interrupts the learner mid-flow in a realistic way and asks for
 * a spoken repair - rephrase, clarify, or defend - under time pressure.
 */
object RepairDrillFactory {

    private data class DrillTemplate(
        val titleDe: String,
        val situationDe: String,
        val interruptionDe: String,
        val repairTaskDe: String,
        val objectiveDe: String
    )

    private val templates = listOf(
        DrillTemplate(
            titleDe = "Nachfrage parieren",
            situationDe = "Du erklärst einer Kollegin, warum sich ein Projekt verzögert.",
            interruptionDe = "Sie unterbricht dich nach zwei Sätzen: \"Wie meinst du das genau - verzögert heißt um Tage oder um Wochen?\"",
            repairTaskDe = "Antworte sofort und präzisiere deine Aussage, ohne den Faden zu verlieren. " +
                "Führe danach deine Erklärung in eigenen Worten fort.",
            objectiveDe = "Auf Unterbrechungen ohne Vorbereitung reagieren und präzisieren."
        ),
        DrillTemplate(
            titleDe = "Missverständnis aufklären",
            situationDe = "Ein Bekannter hat dich falsch verstanden und glaubt, du würdest nächsten Monat nach Berlin ziehen.",
            interruptionDe = "Er sagt: \"Also, dann viel Spaß in Berlin! Schick mir deine neue Adresse.\"",
            repairTaskDe = "Kläre das Missverständnis freundlich aber bestimmt auf und erkläre, " +
                "was du tatsächlich gesagt hast, mit anderen Worten als beim ersten Mal.",
            objectiveDe = "Missverständnisse erkennen und durch Umformulierung auflösen."
        ),
        DrillTemplate(
            titleDe = "Höflich widersprechen",
            situationDe = "In einer Diskussion über Homeoffice behauptet dein Gegenüber: " +
                "\"Alle Studien zeigen doch, dass Menschen zu Hause weniger leisten.\"",
            interruptionDe = "Er schaut dich erwartungsvoll an und wartet auf deine Reaktion.",
            repairTaskDe = "Widersprich differenziert: Relativiere die Verallgemeinerung, " +
                "nenne mindestens einen Gegenpunkt und bleibe dabei sachlich und freundlich.",
            objectiveDe = "Natürlich und diplomatisch widersprechen, ohne auszuweichen."
        ),
        DrillTemplate(
            titleDe = "Laut denken unter Druck",
            situationDe = "In einem Gespräch wirst du gefragt: " +
                "\"Was hältst du davon, dass immer mehr Stellen durch KI ersetzt werden?\"",
            interruptionDe = "Du hast noch keine fertige Meinung - und genau das ist der Punkt der Übung.",
            repairTaskDe = "Denke laut nach: Skizziere deinen Gedankengang mit sichtbarer Struktur " +
                "(\"einerseits\", \"was mich dabei stört\", \"ich tendiere zu\"), statt eine fertige Antwort vorzutäuschen.",
            objectiveDe = "Unvorbereitet strukturiert laut denken statt zu blockieren."
        ),
        DrillTemplate(
            titleDe = "Umschreiben statt aufgeben",
            situationDe = "Du beschreibst einem Handwerker ein Problem an deinem Auto. " +
                "Dir fällt das Fachwort für das Bauteil nicht ein.",
            interruptionDe = "Er fragt ungeduldig: \"Was genau ist denn kaputt?\"",
            repairTaskDe = "Umschreibe das Bauteil und das Problem so, dass ein Fachmann dich versteht - " +
                "ohne ins Englische zu wechseln und ohne aufzugeben.",
            objectiveDe = "Fehlende Wörter durch Umschreibung kompensieren (Zirkumlokution)."
        ),
        DrillTemplate(
            titleDe = "Zugehakt im Meeting",
            situationDe = "Du präsentierst eine Idee. Ein Kollege fährt dir dazwischen: " +
                "\"Das haben wir doch 2019 schon probiert, das klappt nicht.\"",
            interruptionDe = "Alle schauen zu dir.",
            repairTaskDe = "Nimm den Einwand ernst, ohne deine Position aufzugeben: Greife den " +
                "Einwand kurz auf, benenne einen Unterschied zu damals und führe deinen Punkt zu Ende.",
            objectiveDe = "Unterbrechungen souverän aufnehmen und den roten Faden behalten."
        ),
        DrillTemplate(
            titleDe = "Zurückfragen statt nicken",
            situationDe = "Deine Vermieterin erklärt dir etwas Kompliziertes zur Nebenkostenabrechnung. " +
                "Du verstehst nur die Hälfte.",
            interruptionDe = "Sie fragt: \"Ist das so weit klar?\"",
            repairTaskDe = "Nicke nicht nur: Stelle zwei gezielte Rückfragen zu den Teilen, " +
                "die du nicht verstanden hast, und fasse zur Kontrolle mit eigenen Worten zusammen, was du verstanden hast.",
            objectiveDe = "Verständnislücken aktiv durch Rückfragen und Zusammenfassen schließen."
        )
    )

    /**
     * One deterministic drill per day: adjacent days reshuffle via Fibonacci
     * hashing instead of shifting every learner by the same delta.
     */
    fun todaysDrill(epochDay: Long): AdaptiveProductionPrompt {
        val index = (Math.floorMod(
            epochDay * 0x9E3779B97F4A7C15uL.toLong(),
            templates.size.toLong()
        )).toInt()
        val template = templates[index]
        return AdaptiveProductionPrompt(
            promptId = "repairdrill_${epochDay}_$index",
            promptIndex = 0,
            skill = C1SkillDomain.SPEAKING,
            titleDe = "Reparatur-Training: ${template.titleDe}",
            contextDe = "${template.situationDe} ${template.interruptionDe}",
            instructionDe = template.repairTaskDe,
            targetObjectiveDe = template.objectiveDe,
            sourceResourceTitle = "Reparatur-Training (kuratiert)",
            sourceResourceUrl = null
        )
    }
}
