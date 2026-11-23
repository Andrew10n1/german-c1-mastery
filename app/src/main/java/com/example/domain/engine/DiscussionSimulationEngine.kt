package com.example.domain.engine

/** Discussion engine (§19): argumentative moves + multi-perspective topics. */
enum class ArgumentMove(val id: String, val labelDe: String) {
    EXPRESS_OPINION("opinion", "Meinung äußern"),
    SUPPORT("support", "Begründen"),
    COUNTER("counter", "Widersprechen"),
    AGREE("agree", "Zustimmen"),
    QUALIFY("qualify", "Einschränken"),
    UNCERTAINTY("uncertainty", "Unsicherheit äußern"),
    CONCEDE("concede", "Zugeben"),
    CLARIFY("clarify", "Nachfragen"),
    INTERRUPT("interrupt", "Höflich unterbrechen"),
    SUMMARIZE("summarize", "Zusammenfassen"),
    RECONSIDER("reconsider", "Überdenken"),
}

data class Perspective(val id: String, val labelDe: String, val claimDe: String)

data class DiscussionTopic(val id: String, val titleDe: String, val perspectives: List<Perspective>)

object DiscussionEngine {
    val topics = listOf(
        DiscussionTopic("ai", "Künstliche Intelligenz am Arbeitsplatz", listOf(
            Perspective("efficiency", "Effizienz", "KI übernimmt Routineaufgaben und schafft Zeit für anspruchsvolle Arbeit."),
            Perspective("risk", "Skepsis", "Automatisierung gefährdet Fachkräfte und verlagert Verantwortung."),
            Perspective("regulation", "Regulierung", "Nur klare Regeln schaffen Vertrauen und Rechtssicherheit."),
        )),
        DiscussionTopic("mobility", "Mobilität der Zukunft", listOf(
            Perspective("electric", "Elektromobilität", "Elektroautos sind der direkteste Weg, Emissionen im Verkehr zu senken."),
            Perspective("public", "ÖPNV", "Der Ausbau des Nahverkehrs wirkt stärker als individuelle Anschaffungen."),
            Perspective("urban", "Stadtplanung", "Kurze Wege und Radverkehr ersetzen viele Fahrten ganz."),
        )),
        DiscussionTopic("education", "Bildung und Chancengleichheit", listOf(
            Perspective("digital", "Digitale Bildung", "Digitale Werkzeuge individualisieren das Lernen."),
            Perspective("equity", "Chancen", "Ohne gerechte Ausstattung verstärkt Technologie bestehende Ungleichheit."),
            Perspective("standards", "Standards", "Vergleichbare Abschlüsse sind wichtiger als neue Formate."),
        )),
        DiscussionTopic("work", "Neue Arbeitsmodelle", listOf(
            Perspective("flexibility", "Flexibilität", "Homeoffice erhöht Zufriedenheit und Produktivität."),
            Perspective("team", "Teamkultur", "Kreativität entsteht im persönlichen Austausch."),
            Perspective("balance", "Grenzen", "Flexible Arbeit braucht klare Regeln gegen permanente Erreichbarkeit."),
        )),
    )

    val moveStems: Map<ArgumentMove, String> = mapOf(
        ArgumentMove.EXPRESS_OPINION to "Meiner Ansicht nach …",
        ArgumentMove.SUPPORT to "Ein Grund dafür ist …",
        ArgumentMove.COUNTER to "Da würde ich widersprechen, weil …",
        ArgumentMove.AGREE to "Dem würde ich zustimmen, allerdings …",
        ArgumentMove.QUALIFY to "Das gilt allerdings nur, wenn …",
        ArgumentMove.UNCERTAINTY to "Ich bin mir nicht sicher, ob …",
        ArgumentMove.CONCEDE to "Zugegebenermaßen …",
        ArgumentMove.CLARIFY to "Wie meinst du das genau, wenn du sagst …",
        ArgumentMove.INTERRUPT to "Entschuldige, kurz dazwischen …",
        ArgumentMove.SUMMARIZE to "Um zusammenzufassen: …",
        ArgumentMove.RECONSIDER to "Wenn ich das so höre, überdenke ich meine Position …",
    )

    fun topic(id: String): DiscussionTopic? = topics.find { it.id == id }
}

/** Simulation (§20): dynamic character + deterministic turn script. */
data class ScenarioCharacter(
    val name: String,
    val roleDe: String,
    val personalityDe: String,
    val goalDe: String,
    val relevantInfoDe: String,
    val followUpsDe: List<String>,
    val unexpectedDevelopmentDe: String,
    val difficulty: Int = 2,
    val paceDe: String = "ruhig",
)

data class SimulationScenario(
    val id: String,
    val situationDe: String,
    val contextDe: String,
    val goalDe: String,
    val character: ScenarioCharacter,
)

data class SimulationTurn(
    val turnNumber: Int,
    val characterLineDe: String,
    val unexpectedDevelopmentDe: String? = null,
    val isFinal: Boolean = false,
)

object SimulationEngine {
    val scenarios = listOf(
        SimulationScenario("authority_complaint",
            "Du meldest dich beim Bürgeramt, weil dein Antrag nicht bearbeitet wurde.",
            "Der Sachbearbeiter ist freundlich, aber überlastet. Du hast eine Frist verpasst.",
            "eine Nachfrist und eine verbindliche Auskunft erreichen",
            ScenarioCharacter("Frau Keller", "Sachbearbeiterin",
                "sachlich, leicht gestresst, hilfsbereit wenn du klar bleibst",
                "den Vorgang korrekt abschließen, ohne Überstunden",
                "Die Bearbeitung dauert regulär 6 Wochen; eine Nachfrist ist möglich.",
                listOf("Können Sie mir sagen, welche Frist Sie genau meinen?",
                    "Haben Sie die Bestätigung noch? Dann können wir das heute klären.",
                    "Eine Nachfrist können wir eintragen – möchten Sie das?"),
                "Sie bittet dich, eine E-Mail-Adresse zu nennen, weil das System die Unterlage erneut anfordern wird.")),
        SimulationScenario("work_disagreement",
            "Im Team-Meeting lehnt eine Kollegin deinen Vorschlag mit scharfen Worten ab.",
            "Du hast die Zahlen vorbereitet; die Kollegin fürchtet Mehraufwand.",
            "sachlich bleiben, deinen Vorschlag verteidigen und eine Einigung finden",
            ScenarioCharacter("Herr Brandt", "Teamleiter",
                "ergebnisorientiert, schätzt klare Argumente, mag keine Emotionen",
                "eine Entscheidung ohne langen Diskurs",
                "Das Budget ist knapp; dein Vorschlag spart aber 2 Tage pro Monat.",
                listOf("Was kostet uns das genau?", "Und wie sichern Sie die Qualität?",
                    "Wenn wir das pilotieren – was brauchen Sie von mir?"),
                "Er schlägt vor, deinen Vorschlag direkt dem Management zu präsentieren – spontan, in 5 Minuten.")),
    )

    fun scenario(id: String): SimulationScenario? = scenarios.find { it.id == id }

    fun turns(scenario: SimulationScenario): List<SimulationTurn> {
        val c = scenario.character
        return listOf(
            SimulationTurn(1, "Guten Tag. ${scenario.situationDe} Was führt Sie zu mir?"),
            SimulationTurn(2, c.followUpsDe.getOrNull(0) ?: "Können Sie das genauer erklären?"),
            SimulationTurn(3, c.followUpsDe.getOrNull(1) ?: "Was brauchen Sie von mir?"),
            SimulationTurn(4, c.followUpsDe.getOrNull(2) ?: "Dann sind wir uns einig.",
                c.unexpectedDevelopmentDe, true),
        )
    }
}
