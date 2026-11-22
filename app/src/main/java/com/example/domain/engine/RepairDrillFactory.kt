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
            situationDe = "Sie erklären einer Kollegin, warum sich ein Projekt verzögert.",
            interruptionDe = "Sie unterbricht Sie nach zwei Sätzen: \"Wie meinen Sie das genau - verzögert heißt um Tage oder um Wochen?\"",
            repairTaskDe = "Antworten Sie sofort und präzisieren Sie Ihre Aussage, ohne den Faden zu verlieren. " +
                "Führen Sie danach Ihre Erklärung in eigenen Worten fort.",
            objectiveDe = "Auf Unterbrechungen ohne Vorbereitung reagieren und präzisieren."
        ),
        DrillTemplate(
            titleDe = "Missverständnis aufklären",
            situationDe = "Ein Bekannter hat Sie falsch verstanden und glaubt, Sie würden nächsten Monat nach Berlin ziehen.",
            interruptionDe = "Er sagt: \"Also, dann viel Spaß in Berlin! Schick mir deine neue Adresse.\"",
            repairTaskDe = "Klären Sie das Missverständnis freundlich aber bestimmt auf und erklären Sie, " +
                "was Sie tatsächlich gesagt haben, mit anderen Worten als beim ersten Mal.",
            objectiveDe = "Missverständnisse erkennen und durch Umformulierung auflösen."
        ),
        DrillTemplate(
            titleDe = "Höflich widersprechen",
            situationDe = "In einer Diskussion über Homeoffice behauptet Ihr Gegenüber: " +
                "\"Alle Studien zeigen doch, dass Menschen zu Hause weniger leisten.\"",
            interruptionDe = "Er schaut Sie erwartungsvoll an und wartet auf Ihre Reaktion.",
            repairTaskDe = "Widersprechen Sie differenziert: Relativieren Sie die Verallgemeinerung, " +
                "nennen Sie mindestens einen Gegenpunkt und bleiben Sie dabei sachlich und freundlich.",
            objectiveDe = "Natürlich und diplomatisch widersprechen, ohne auszuweichen."
        ),
        DrillTemplate(
            titleDe = "Laut denken unter Druck",
            situationDe = "In einem Gespräch werden Sie gefragt: " +
                "\"Was halten Sie davon, dass immer mehr Stellen durch KI ersetzt werden?\"",
            interruptionDe = "Sie haben noch keine fertige Meinung - und genau das ist der Punkt der Übung.",
            repairTaskDe = "Denken Sie laut nach: Skizzieren Sie Ihren Gedankengang mit sichtbarer Struktur " +
                "(\"einerseits\", \"was mich dabei stört\", \"ich tendiere zu\"), statt eine fertige Antwort vorzutäuschen.",
            objectiveDe = "Unvorbereitet strukturiert laut denken statt zu blockieren."
        ),
        DrillTemplate(
            titleDe = "Umschreiben statt aufgeben",
            situationDe = "Sie beschreiben einem Handwerker ein Problem an Ihrem Auto. " +
                "Ihnen fällt das Fachwort für das Bauteil nicht ein.",
            interruptionDe = "Er fragt ungeduldig: \"Was genau ist denn kaputt?\"",
            repairTaskDe = "Umschreiben Sie das Bauteil und das Problem so, dass ein Fachmann Sie versteht - " +
                "ohne ins Englische zu wechseln und ohne aufzugeben.",
            objectiveDe = "Fehlende Wörter durch Umschreibung kompensieren (Zirkumlokution)."
        ),
        DrillTemplate(
            titleDe = "Zugehakt im Meeting",
            situationDe = "Sie präsentieren eine Idee. Ein Kollege fährt Ihnen dazwischen: " +
                "\"Das haben wir doch 2019 schon probiert, das klappt nicht.\"",
            interruptionDe = "Alle schauen zu Ihnen.",
            repairTaskDe = "Nehmen Sie den Einwand ernst, ohne Ihre Position aufzugeben: Greifen Sie den " +
                "Einwand kurz auf, benennen Sie einen Unterschied zu damals und führen Sie Ihren Punkt zu Ende.",
            objectiveDe = "Unterbrechungen souverän aufnehmen und den roten Faden behalten."
        ),
        DrillTemplate(
            titleDe = "Zurückfragen statt nicken",
            situationDe = "Ihre Vermieterin erklärt Ihnen etwas Kompliziertes zur Nebenkostenabrechnung. " +
                "Sie verstehen nur die Hälfte.",
            interruptionDe = "Sie fragt: \"Ist das so weit klar?\"",
            repairTaskDe = "Nicken Sie nicht nur: Stellen Sie zwei gezielte Rückfragen zu den Teilen, " +
                "die Sie nicht verstanden haben, und fassen Sie zur Kontrolle mit eigenen Worten zusammen, was Sie verstanden haben.",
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
