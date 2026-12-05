package com.example.domain.engine

import com.example.domain.model.C1SkillDomain
import com.example.domain.model.ContextTrack
import com.example.domain.model.ErrorArchetype
import org.json.JSONException
import org.json.JSONObject

data class PatternObservation(
    val observationId: String,
    val scorePercent: Int?,
    val rawEvidenceJson: String,
    val isValid: Boolean
)

data class PatternMistake(
    val sourceItemId: String,
    val archetypeId: String,
    val occurrences: Int,
    val isResolved: Boolean
)

data class ErrorPatternDiagnosis(
    val archetypeId: String,
    val observationCount: Int,
    val ledgerOccurrenceCount: Int,
    val evidenceObservationIds: List<String>,
    val statement: String,
    val contextSpecificInsights: Map<ContextTrack, String> = emptyMap(),
    val personaRemediationStrategy: Map<ContextTrack, PersonaRemediationStrategy> = emptyMap()
)

data class SkillHypothesisEdge(
    val fromSkillId: String,
    val toSkillId: String,
    val label: String
)

data class PersonaRemediationStrategy(
    val contextTrack: ContextTrack,
    val primaryFocus: String,
    val interventionType: String,
    val scaffoldedExamples: List<String>,
    val transferSituations: List<String>,
    val redFlags: List<String>,
    val visualDiagramHint: String
)

/** A targeted, deterministic repair drill for one diagnosed error pattern. */
data class ErrorMicroDrill(
    val drillId: String,
    val archetypeId: String,
    val instructionDe: String,
    val exampleWrong: String,
    val exampleRight: String,
    val retrievalPromptDe: String
)

object ErrorPatternEngine {

    /**
     * Targeted micro-drills derived from real diagnosed error patterns. Each
     * drill presents a contrast (wrong vs. right) and a retrieval prompt, so
     * revision targets the exact archetype the learner keeps missing.
     */
    fun generateMicroDrills(diagnoses: List<ErrorPatternDiagnosis>): List<ErrorMicroDrill> =
        diagnoses.sortedByDescending { it.ledgerOccurrenceCount }.mapNotNull { diagnosis ->
            val template = MICRO_DRILL_TEMPLATES[diagnosis.archetypeId] ?: return@mapNotNull null
            ErrorMicroDrill(
                drillId = "micro_${diagnosis.archetypeId.lowercase()}",
                archetypeId = diagnosis.archetypeId,
                instructionDe = template.instructionDe,
                exampleWrong = template.exampleWrong,
                exampleRight = template.exampleRight,
                retrievalPromptDe = template.retrievalPromptDe
            )
        }

    private data class MicroDrillTemplate(
        val instructionDe: String,
        val exampleWrong: String,
        val exampleRight: String,
        val retrievalPromptDe: String
    )

    private val MICRO_DRILL_TEMPLATES = mapOf(
        ErrorArchetype.CASE_GOVERNMENT.id to MicroDrillTemplate(
            "Korrigiere die Rektion: Wähle die richtige Präposition mit dem richtigen Kasus.",
            "Wir haben uns über dem Ergebnis geärgert.",
            "Wir haben uns über das Ergebnis geärgert. („sich ärgern über“ + Akkusativ)",
            "Bilde einen neuen Satz mit „angesichts“ + Genitiv."
        ),
        ErrorArchetype.WORD_ORDER_KLAMMER.id to MicroDrillTemplate(
            "Stelle die Satzklammer korrekt: Verb und Hilfsverb gehören an die richtigen Positionen.",
            "Ich habe den Bericht gelesen gestern.",
            "Ich habe den Bericht gestern gelesen.",
            "Bilde einen Nebensatz mit „weil“ und korrekter Verbendstellung."
        ),
        ErrorArchetype.REGISTER_COLLOCATION.id to MicroDrillTemplate(
            "Ersetze die umgangssprachliche Wendung durch die passende C1-Kollokation.",
            "Wir haben uns das Problem mal kurz angeschaut.",
            "Wir haben das Problem einer kritischen Prüfung unterzogen.",
            "Bilde einen Satz mit „in Betracht ziehen“ im formellen Register."
        ),
        ErrorArchetype.MOOD_MODALITY.id to MicroDrillTemplate(
            "Wähle den korrekten Modus für die indirekte Rede oder die Vermutung.",
            "Er sagte, er hat die Zahlen geprüft.",
            "Er sagte, er habe die Zahlen geprüft. (Konjunktiv I)",
            "Formuliere eine Vermutung mit „dürfte“ und Begründung."
        ),
        ErrorArchetype.PARTICIPLE_AGREEMENT.id to MicroDrillTemplate(
            "Korrigiere das Partizip und seine Kongruenz im erweiterten Attribut.",
            "Die von der Kommission geprüften Bericht wurde veröffentlicht.",
            "Der von der Kommission geprüfte Bericht wurde veröffentlicht.",
            "Bilde ein erweitertes Partizipialattribut mit „die Ergebnisse“."
        )
    )

    val skillHypotheses = listOf(
        SkillHypothesisEdge(C1SkillDomain.GRAMMAR.id, C1SkillDomain.WRITING.id, "Hypothesis: grammar practice may support writing accuracy."),
        SkillHypothesisEdge(C1SkillDomain.VOCABULARY.id, C1SkillDomain.SPEAKING.id, "Hypothesis: retrieval may support spoken lexical access."),
        SkillHypothesisEdge(C1SkillDomain.READING.id, C1SkillDomain.WRITING.id, "Hypothesis: argument analysis may support written coherence."),
        SkillHypothesisEdge(C1SkillDomain.LISTENING.id, C1SkillDomain.PRAGMATICS.id, "Hypothesis: listening practice may support interaction.")
    )

    fun diagnose(
        observations: List<PatternObservation>,
        mistakes: List<PatternMistake>
    ): List<ErrorPatternDiagnosis> {
        return mistakes.asSequence()
            .filter { !it.isResolved && it.occurrences > 0 && it.archetypeId.isNotBlank() }
            .groupBy { it.archetypeId }
            .mapNotNull { (archetypeId, relatedMistakes) ->
                val relatedObservations = observations.filter { observation ->
                    observation.isValid &&
                        observation.scorePercent != null &&
                        observation.scorePercent < 70 &&
                        relatedMistakes.any { mistake ->
                        linkedToItem(observation, mistake.sourceItemId)
                        }
                }.distinctBy { it.observationId }
                val evidenceIds = relatedObservations.map { it.observationId }.sorted()
                val occurrenceCount = relatedMistakes.sumOf { it.occurrences }
                if (evidenceIds.isEmpty() || (evidenceIds.size < 2 && occurrenceCount < 2)) {
                    null
                } else {
                    ErrorPatternDiagnosis(
                        archetypeId = archetypeId,
                        observationCount = evidenceIds.size,
                        ledgerOccurrenceCount = occurrenceCount,
                        evidenceObservationIds = evidenceIds,
                        statement = "${evidenceIds.size} valid scored observations below 70% are linked to " +
                            "$occurrenceCount unresolved ledger occurrence(s).",
                        contextSpecificInsights = generateContextInsights(archetypeId, relatedMistakes, observations),
                        personaRemediationStrategy = generatePersonaRemediation(archetypeId, relatedMistakes)
                    )
                }
            }
            .sortedWith(
                compareByDescending<ErrorPatternDiagnosis> { it.observationCount }
                    .thenByDescending { it.ledgerOccurrenceCount }
                    .thenBy { it.archetypeId }
            )
    }

    private fun linkedToItem(observation: PatternObservation, itemId: String): Boolean =
        try {
            JSONObject(observation.rawEvidenceJson).optString("itemId") == itemId
        } catch (_: JSONException) {
            false
        }

    private fun generateContextInsights(
        archetypeId: String,
        mistakes: List<PatternMistake>,
        observations: List<PatternObservation>
    ): Map<ContextTrack, String> {
        val archetype = ErrorArchetype.entries.firstOrNull { it.id == archetypeId } ?: return emptyMap()
        return ContextTrack.entries.associateWith { track ->
            when (archetype) {
                ErrorArchetype.CASE_GOVERNMENT -> when (track) {
                    ContextTrack.ENGINEERING ->
                        "Präzise Genitiv-Rektion bei technischen Präpositionen (angesichts der Thermodynamik, infolge der FMEA, trotz Toleranzabweichung)."
                    ContextTrack.COACHING ->
                        "Kontrastive Kasussteuerung im Taktik-Coaching (wegen des Pressings, trotz Gegenwindes, angesichts der Spielminute)."
                    ContextTrack.SOCIAL ->
                        "Alltagsnahe Genitiv-Präpositionen im Kollegenkreis (trotz des Staus, mangels Zeit, anlässlich des Termins)."
                    ContextTrack.GENERAL ->
                        "Standard-C1 Genitiv-Präpositionen in Verträgen, Debatten und formeller Korrespondenz."
                    ContextTrack.UNIVERSITY ->
                        "Genitiv-Präpositionen in Ordnungen und Anträgen (trotz der Anmeldefrist, wegen der Krankmeldung, angesichts der Bewerbungsfrist)."
                    ContextTrack.WORKPLACE ->
                        "Genitiv-Präpositionen in Berichten und Verträgen (trotz der Verzögerung, wegen des Lieferengpasses, angesichts der Budgetkürzung)."
                }
                ErrorArchetype.WORD_ORDER_KLAMMER -> when (track) {
                    ContextTrack.ENGINEERING ->
                        "Komplexe Mittelfeld-Ordnung (TeKaMoLo) bei verschachtelten technischen Erklärungen: Zeitlich → Kausal → Modal → Lokal."
                    ContextTrack.COACHING ->
                        "Direkte Trainer-Sprache: Verbklammer unter Zeitdruck stabil halten, klare Befehlsstruktur (Vorfeld) vor Begründung (Nachfeld)."
                    ContextTrack.SOCIAL ->
                        "Natürlicher Gesprächfluss mit Partikeln: 'Ich bin halt gerade noch dabei, das zu prüfen' vs. formale Struktur."
                    ContextTrack.GENERAL ->
                        "Standard-Satzklammer & TeKaMoLo in argumentativen Texten und Präsentationen."
                    ContextTrack.UNIVERSITY ->
                        "Stabile Satzklammer trotz langer Attribute in Amtssprache und Nominalstil ('Die nachträglich wegen Krankheit eingereichte Bescheinigung wurde akzeptiert')."
                    ContextTrack.WORKPLACE ->
                        "Stabile Satzklammer in Protokollen und Statusmails ('Der nach der Freigabe durch die Fachabteilung ausgelöste Auftrag wurde bestätigt')."
                }
                ErrorArchetype.REGISTER_COLLOCATION -> when (track) {
                    ContextTrack.ENGINEERING ->
                        "Nomen-Verb-Verbindungen statt B2-Verben: 'eine Inbetriebnahme durchführen' statt 'in Betrieb nehmen', 'eine FMEA erstellen' statt 'machen'."
                    ContextTrack.COACHING ->
                        "Fachsprache Jugend-Training: 'ein Pressing etablieren', 'einen Spielzug initiieren', 'die Raumaufteilung optimieren'."
                    ContextTrack.SOCIAL ->
                        "Alltagskollokationen: 'einen Termin wahrnehmen', 'eine Entscheidung treffen', 'einen Eindruck hinterlassen'."
                    ContextTrack.GENERAL ->
                        "Bildungssprache: 'eine Analyse durchführen', 'zu einem Ergebnis gelangen', 'in Kraft treten'."
                    ContextTrack.UNIVERSITY ->
                        "Uni- und Amtskollokationen: 'einen Antrag einreichen' statt 'abgeben', 'eine Frist einhalten' statt 'schaffen', 'ein Thema eingrenzen' statt 'kleiner machen'."
                    ContextTrack.WORKPLACE ->
                        "Berufskollokationen: 'einen Termin anberaumen' statt 'machen', 'eine Stellungnahme abgeben' statt 'sagen', 'eine Absprache treffen' statt 'ausmachen'."
                }
                ErrorArchetype.MOOD_MODALITY -> when (track) {
                    ContextTrack.ENGINEERING ->
                        "Konjunktiv I für distanzierte Berichte (Testprotokoll), Konjunktiv II für Spezifikations-Änderungen (würde/hätte-Form)."
                    ContextTrack.COACHING ->
                        "Konjunktiv II für taktische Optionen ('wir könnten pressen'), Konjunktiv I für Spielberichte ('er habe entschieden')."
                    ContextTrack.SOCIAL ->
                        "Modalpartikeln für Zwischentöne: 'Das ist ja gerade der Punkt', 'Wäre das nicht vielleicht besser?'"
                    ContextTrack.GENERAL ->
                        "Wissenschaftliche Rhetorik: Konjunktiv I für Zitate, Konjunktiv II für Konjunktivale Argumente."
                    ContextTrack.UNIVERSITY ->
                        "Konjunktiv II für höfliche Anliegen am Amt ('Ich wäre Ihnen dankbar'), Konjunktiv I für Quellenwiedergabe in der Hausarbeit."
                    ContextTrack.WORKPLACE ->
                        "Konjunktiv II für Diplomatie im Meeting ('Ich würde vorschlagen'), Konjunktiv I für die Wiedergabe von Kundenaussagen."
                }
                ErrorArchetype.PARTICIPLE_AGREEMENT -> when (track) {
                    ContextTrack.ENGINEERING ->
                        "Technische Partizipialattribute: 'der auf dem Prüfstand validierte Parameter', 'die aus der Simulation resultierende Abweichung'."
                    ContextTrack.COACHING ->
                        "Handlungsbezogene Partizipien: 'der den Ball führende Spieler', 'die in den Halbraum einrückende Achter'."
                    ContextTrack.SOCIAL ->
                        "Alltägliche Partizipialkonstruktionen: 'die gerade anrufende Kollegin', 'die noch fehlenden Unterlagen'."
                    ContextTrack.GENERAL ->
                        "Standard Partizip I/II Kongruenz in geschriebenen C1-Texten (Attributsatz-Ersatz)."
                    ContextTrack.UNIVERSITY ->
                        "Akademische Partizipialattribute: 'die in der Ordnung festgelegte Frist', 'der nachträglich eingereichte Antrag'."
                    ContextTrack.WORKPLACE ->
                        "Berufliche Partizipialattribute: 'die im Vertrag vereinbarte Frist', 'der vom Kunden freigegebene Entwurf'."
                }
                else -> "Context-spezifische Analyse für ${track.titleDe} verfügbar."
            }
        }
    }

    private fun generatePersonaRemediation(
        archetypeId: String,
        mistakes: List<PatternMistake>
    ): Map<ContextTrack, PersonaRemediationStrategy> {
        val archetype = ErrorArchetype.entries.firstOrNull { it.id == archetypeId } ?: return emptyMap()
        return ContextTrack.entries.associateWith { track ->
            when (archetype) {
                ErrorArchetype.CASE_GOVERNMENT -> PersonaRemediationStrategy(
                    contextTrack = track,
                    primaryFocus = when (track) {
                        ContextTrack.ENGINEERING -> "Technische Genitiv-Präpositionen & verbale Rektion (ECU/TCU-Applikation)"
                        ContextTrack.COACHING -> "Taktik-Coaching Kasussteuerung (Pressing-Gegenpressing-Dynamik)"
                        ContextTrack.SOCIAL -> "Alltagsnahe Genitiv-Verwendung in Team-Kommunikation"
                        ContextTrack.GENERAL -> "Standard C1 Genitiv-Präpositionen in formellen Kontexten"
                        ContextTrack.UNIVERSITY -> "Genitiv in Amtssprache: Fristen, Anträge, Bescheide präzise verbinden"
                        ContextTrack.WORKPLACE -> "Genitiv in Berichten und Verträgen: Verzögerungen, Engpässe, Freigaben"
                    },
                    interventionType = "CONTRASTIVE_REPAIR",
                    scaffoldedExamples = when (track) {
                        ContextTrack.ENGINEERING ->
                            listOf(
                                "Trotz der Toleranzabweichung wurde das Bauteil freigegeben.",
                                "Angesichts der thermodynamischen Belastung prüfen wir die Kühlung.",
                                "Infolge der FMEA-Ergebnisse ändern wir die Spezifikation."
                            )
                        ContextTrack.COACHING ->
                            listOf(
                                "Wegen des hohen Pressings verlieren wir den Ball im Aufbau.",
                                "Trotz des Rückstands halten wir an der Formation fest.",
                                "Anlässlich der Halbzeitanalyse justieren wir die Raumaufteilung."
                            )
                        ContextTrack.SOCIAL ->
                            listOf(
                                "Trotz des Staus kommen wir pünktlich zum Termin.",
                                "Mangels Alternativen nehmen wir den Zug.",
                                "Angesichts der Wetterlage verschieben wir das Treffen."
                            )
                        ContextTrack.GENERAL ->
                            listOf(
                                "Trotz aller Bedenken wurde der Vertrag unterschrieben.",
                                "Infolge der Prüfung treten die neuen Regelungen in Kraft.",
                                "Kraft seiner Vollmacht entscheidet der Geschäftsführer."
                            )
                        ContextTrack.UNIVERSITY ->
                            listOf(
                                "Trotz der Krankmeldung verstrich die Anmeldefrist.",
                                "Wegen des Umzugs beantragte sie eine Fristverlängerung.",
                                "Angesichts der Beleglage entschied der Prüfungsausschuss anders."
                            )
                        ContextTrack.WORKPLACE ->
                            listOf(
                                "Trotz der Verzögerung wurde die Deadline gehalten.",
                                "Wegen des Lieferengpasses verschob sich der Produktionsstart.",
                                "Angesichts der Budgetkürzung priorisierte die Leitung anders."
                            )
                    },
                    transferSituations = when (track) {
                        ContextTrack.ENGINEERING ->
                            listOf(
                                "Erklären Sie einem Kollegen, warum trotz Toleranzabweichung freigegeben wurde.",
                                "Schreiben Sie eine kurze Meldung: 'Angesichts der Ergebnisse empfehlen wir...'"
                            )
                        ContextTrack.COACHING ->
                            listOf(
                                "Coachen Sie einen Spieler: 'Wegen des Pressings musst du...'",
                                "Analysieren Sie: 'Trotz der Führung haben wir...'"
                            )
                        ContextTrack.SOCIAL ->
                            listOf(
                                "Erklären Sie am Telefon: 'Mangels Parkplatz nehme ich den Bus.'",
                                "Reagieren Sie spontan: 'Angesichts der Zeit müssen wir...'"
                            )
                        ContextTrack.GENERAL ->
                            listOf(
                                "Formulieren Sie eine E-Mail: 'Infolge der Prüfung...'",
                                "Diskutieren Sie: 'Trotz der Einwände...'"
                            )
                        ContextTrack.UNIVERSITY ->
                            listOf(
                                "Formulieren Sie am Prüfungsamt: 'Wegen der Krankmeldung bitte ich um...'",
                                "Schreiben Sie in die Hausarbeit: 'Angesichts der Beleglage lässt sich...'"
                            )
                        ContextTrack.WORKPLACE ->
                            listOf(
                                "Informieren Sie den Kunden: 'Wegen des Lieferengpasses verschiebt sich...'",
                                "Schreiben Sie in den Report: 'Angesichts der Zahlen empfehlen wir...'"
                            )
                    },
                    redFlags = listOf(
                        "Verwechslung Genitiv/Dativ nach 'trotz', 'wegen', 'während'",
                        "Fehlende Genitiv-Endung bei Namen ('wegen Annas Verspätung', nicht 'wegen Anna Verspätung')",
                        "Falsche Rektion: 'abhängig von' (nicht 'abhängig auf'), 'sich beschränken auf' (nicht 'sich beschränken an')"
                    ),
                    visualDiagramHint = "CASE_GOVERNMENT_MATRIX: Präposition × Kasus × Kontext-Track"
                )
                ErrorArchetype.WORD_ORDER_KLAMMER -> PersonaRemediationStrategy(
                    contextTrack = track,
                    primaryFocus = when (track) {
                        ContextTrack.ENGINEERING -> "TeKaMoLo in verschachtelten technischen Erklärungen (Satzklammer stabilisieren)"
                        ContextTrack.COACHING -> "Direkte Befehlsstruktur unter Zeitdruck (Vorfeld = Handlung, Nachfeld = Begründung)"
                        ContextTrack.SOCIAL -> "Natürlicher Fluss mit Modalpartikeln vs. formale Struktur"
                        ContextTrack.GENERAL -> "Standard TeKaMoLo & Satzklammer in Argumentation"
                        ContextTrack.UNIVERSITY -> "Stabile Satzklammer mit langen Attributen in Amtssprache und wissenschaftlichem Stil"
                        ContextTrack.WORKPLACE -> "Stabile Satzklammer in Protokollen, Statusmails und Vertragsklauseln"
                    },
                    interventionType = "VISUAL_EXPLANATION",
                    scaffoldedExamples = when (track) {
                        ContextTrack.ENGINEERING ->
                            listOf(
                                "Der Ingenieur prüft [heute] [auf dem Prüfstand] [genau] [den Parameter].",
                                "Weil [die Toleranz] [gestern] [wegen der Hitze] [überschritten] wurde, [muss] [wir] [nachjustieren].",
                                "Das Bauteil [wurde] [infolge der FMEA] [komplett] [neu konstruiert]."
                            )
                        ContextTrack.COACHING ->
                            listOf(
                                "Presse [jetzt] [hoch] [aggressiv] [den Gegner]!",
                                "Wir [müssen] [in der 2. Halbzeit] [anders] [pressen].",
                                "Der Trainer [fordert] [trotz Führung] [weiterhin] [Intensität]."
                            )
                        ContextTrack.SOCIAL ->
                            listOf(
                                "Ich [bin] [halt] [gerade] [noch dabei] [zu prüfen].",
                                "Das [ist] [eigentlich] [gar nicht] [so einfach].",
                                "Wir [könnten] [vielleicht] [morgen] [zusammen] [gehen]."
                            )
                        ContextTrack.GENERAL ->
                            listOf(
                                "Die Kommission [hat] [gestern] [nach langer Debatte] [endlich] [entschieden].",
                                "Obwohl [das Risiko] [bekannt] [war] [,] [wurde] [es] [ignoriert].",
                                "Man [muss] [zwar] [die Kosten] [sehen] [,] [aber] [der Nutzen] [überwiegt]."
                            )
                        ContextTrack.UNIVERSITY ->
                            listOf(
                                "Die [nachträglich] [wegen Krankheit] [eingereichte] Bescheinigung [wurde] [akzeptiert].",
                                "Weil [die Frist] [bereits] [verstrichen] war, [musste] [ich] [einen Antrag] [stellen].",
                                "Das Thema [wurde] [nach der Sprechstunde] [deutlich] [eingegrenzt]."
                            )
                        ContextTrack.WORKPLACE ->
                            listOf(
                                "Der [nach der Freigabe] [durch die Fachabteilung] [ausgelöste] Auftrag [wurde] [bestätigt].",
                                "Weil [der Lieferant] [erneut] [verspätet] lieferte, [mussten] [wir] [die Deadline] [verhandeln].",
                                "Das Protokoll [wurde] [nach dem Meeting] [zügig] [verschickt]."
                            )
                    },
                    transferSituations = when (track) {
                        ContextTrack.ENGINEERING ->
                            listOf(
                                "Erklären Sie in 30 Sekunden: Warum wurde der Parameter nachjustiert?",
                                "Diktieren Sie eine kurze Änderung: 'Der Wert muss wegen...'"
                            )
                        ContextTrack.COACHING ->
                            listOf(
                                "Rufen Sie einem Spieler zu: 'Jetzt pressen, hoch stehen!'",
                                "Erklären Sie der Assistentin: 'Wir wechseln weil...'"
                            )
                        ContextTrack.SOCIAL ->
                            listOf(
                                "Sagen Sie spontan: 'Ich bin gerade noch dabei...'",
                                "Reagieren Sie: 'Das ist eigentlich nicht so einfach.'"
                            )
                        ContextTrack.GENERAL ->
                            listOf(
                                "Formulieren Sie: 'Obwohl bekannt, wurde entschieden...'",
                                "Argumentieren Sie: 'Man muss die Kosten sehen, aber...'"
                            )
                        ContextTrack.UNIVERSITY ->
                            listOf(
                                "Erklären Sie der Sachbearbeiterin in einem Satz, warum der Antrag verspätet ist.",
                                "Formulieren Sie die Einladung zur Lerngruppe: 'Wir treffen uns [morgen] [wegen der Prüfung] [in der Bibliothek].'"
                            )
                        ContextTrack.WORKPLACE ->
                            listOf(
                                "Erklären Sie der Projektleitung in einem Satz, warum der Termin gerückt ist.",
                                "Formulieren Sie die Einladung zur Retro: 'Wir treffen uns [freitags] [wegen des Abschlusses] [im großen Raum].'"
                            )
                    },
                    redFlags = listOf(
                        "Verbklammer bricht auseinander: 'Der Parameter wurde... geprüft' (Lücke zu groß)",
                        "TeKaMoLo-Verstöße: Lokal vor Temporal ('auf dem Prüfstand heute' statt 'heute auf dem Prüfstand')",
                        "Nachfeld-Überladung: zu viele Inhalte nach dem Partizip/Infinitiv"
                    ),
                    visualDiagramHint = "SENTENCE_BRACKET_ARCH: Vorfeld – Mittelfeld (TeKaMoLo) – Nachfeld"
                )
                ErrorArchetype.REGISTER_COLLOCATION -> PersonaRemediationStrategy(
                    contextTrack = track,
                    primaryFocus = when (track) {
                        ContextTrack.ENGINEERING -> "Nomen-Verb-Verbindungen & technische Kollokationen (Bildungssprache)"
                        ContextTrack.COACHING -> "Fußball-Fachsprache: Pressing, Raumaufteilung, Spielaufbau"
                        ContextTrack.SOCIAL -> "Alltagskollokationen: Termine wahrnehmen, Entscheidungen treffen"
                        ContextTrack.GENERAL -> "Standard C1 Bildungssprache & Funktionsverbgefüge"
                        ContextTrack.UNIVERSITY -> "Uni- und Amtskollokationen: Anträge, Fristen, Themen sauber verbinden"
                        ContextTrack.WORKPLACE -> "Berufskollokationen: Termine anberaumen, Stellungnahmen abgeben, Absprachen treffen"
                    },
                    interventionType = "AUTHENTIC_CONTEXT",
                    scaffoldedExamples = when (track) {
                        ContextTrack.ENGINEERING ->
                            listOf(
                                "eine Inbetriebnahme durchführen (nicht: in Betrieb nehmen)",
                                "eine FMEA erstellen (nicht: machen)",
                                "eine Spezifikation anpassen (nicht: ändern)",
                                "eine Abweichung feststellen (nicht: finden)"
                            )
                        ContextTrack.COACHING ->
                            listOf(
                                "ein Pressing etablieren (nicht: pressen machen)",
                                "einen Spielzug initiieren (nicht: anfangen)",
                                "die Raumaufteilung optimieren (nicht: verbessern)",
                                "einen Konter fahren (nicht: machen)"
                            )
                        ContextTrack.SOCIAL ->
                            listOf(
                                "einen Termin wahrnehmen (nicht: machen/haben)",
                                "eine Entscheidung treffen (nicht: machen)",
                                "einen Eindruck hinterlassen (nicht: machen)",
                                "in Betracht ziehen (nicht: denken über)"
                            )
                        ContextTrack.GENERAL ->
                            listOf(
                                "eine Analyse durchführen",
                                "zu einem Ergebnis gelangen",
                                "in Kraft treten",
                                "Geltung beanspruchen"
                            )
                        ContextTrack.UNIVERSITY ->
                            listOf(
                                "einen Antrag einreichen (nicht: abgeben)",
                                "eine Frist einhalten (nicht: schaffen)",
                                "ein Thema eingrenzen (nicht: kleiner machen)",
                                "eine Prüfung ablegen (nicht: machen)"
                            )
                        ContextTrack.WORKPLACE ->
                            listOf(
                                "einen Termin anberaumen (nicht: machen)",
                                "eine Stellungnahme abgeben (nicht: sagen)",
                                "eine Absprache treffen (nicht: ausmachen)",
                                "eine Rückmeldung geben (nicht: Bescheid sagen)"
                            )
                    },
                    transferSituations = when (track) {
                        ContextTrack.ENGINEERING ->
                            listOf(
                                "Formulieren Sie einen Prüfstand-Bericht nur mit NV-Verbindungen.",
                                "Erklären Sie einem Kunden: 'Wir führen die Inbetriebnahme durch...'"
                            )
                        ContextTrack.COACHING ->
                            listOf(
                                "Coachen Sie 2 Minuten nur mit Fachvokabular (Pressing, Raumaufteilung, etc.).",
                                "Analysieren Sie schriftlich: 'Das Pressing wurde etabliert...'"
                            )
                        ContextTrack.SOCIAL ->
                            listOf(
                                "Telefonat simulieren: 'Ich nehme den Termin wahr...'",
                                "E-Mail: 'Wir ziehen die Option in Betracht...'"
                            )
                        ContextTrack.GENERAL ->
                            listOf(
                                "Bericht: 'Die Analyse wurde durchgeführt, das Ergebnis liegt vor.'",
                                "Argumentation: 'Die Regelung tritt in Kraft...'"
                            )
                        ContextTrack.UNIVERSITY ->
                            listOf(
                                "E-Mail ans Prüfungsamt nur mit NV-Verbindungen: 'Ich reiche den Antrag ein...'",
                                "Erklären Sie in der Lerngruppe: 'Ich habe das Thema eingegrenzt...'"
                            )
                        ContextTrack.WORKPLACE ->
                            listOf(
                                "E-Mail an die Geschäftsführung nur mit NV-Verbindungen: 'Ich gebe folgende Stellungnahme ab...'",
                                "Erklären Sie im Weekly: 'Wir haben eine Absprache getroffen...'"
                            )
                    },
                    redFlags = listOf(
                        "B2-Verben statt NV-Verbindungen: 'machen', 'tun', 'haben', 'geben'",
                        "Falsche Präposition: 'warten für' (statt 'auf'), 'abhängig auf' (statt 'von')",
                        "Registerbruch: Umgangssprache in formellem Kontext ('cool', 'geil', 'klappt')"
                    ),
                    visualDiagramHint = "COLLOCATION_NETWORK: NV-Verbindung × Register × Kontext-Track"
                )
                ErrorArchetype.MOOD_MODALITY -> PersonaRemediationStrategy(
                    contextTrack = track,
                    primaryFocus = when (track) {
                        ContextTrack.ENGINEERING -> "Konjunktiv I (Bericht) vs. II (Spezifikation/Option) in technischen Dokumenten"
                        ContextTrack.COACHING -> "Konjunktiv II für taktische Optionen, Konjunktiv I für Spielberichte"
                        ContextTrack.SOCIAL -> "Modalpartikeln für Zwischentöne & Abtönung im Gespräch"
                        ContextTrack.GENERAL -> "Wissenschaftliche Rhetorik: Distanzierung, Irrealität, Höflichkeit"
                        ContextTrack.UNIVERSITY -> "Konjunktiv II für höfliche Anliegen am Amt, Konjunktiv I für Quellenwiedergabe"
                        ContextTrack.WORKPLACE -> "Konjunktiv II für Diplomatie im Meeting, Konjunktiv I für Kundenaussagen"
                    },
                    interventionType = "VISUAL_EXPLANATION",
                    scaffoldedExamples = when (track) {
                        ContextTrack.ENGINEERING ->
                            listOf(
                                "Der Hersteller gibt an, das Bauteil *halte* (KI) der Belastung stand.",
                                "Wir *würden* (KII) die Spezifikation anpassen, *wenn* die Toleranz enger *wäre*.",
                                "Es *sei* (KI) *festzustellen*, dass die Abweichung *infolge* der Hitze *entstanden* *sei*."
                            )
                        ContextTrack.COACHING ->
                            listOf(
                                "Der Trainer *habe* (KI) gesagt, wir *sollten* (KII) höher pressen.",
                                "Wir *könnten* (KII) das Pressing *variieren*, *wäre* (KII) der Gegner schwächer.",
                                "Er *habe* (KI) *entschieden*, die Formation *beizubehalten*."
                            )
                        ContextTrack.SOCIAL ->
                            listOf(
                                "Das *ist* ja *gerade* der Punkt, *worauf* ich *hinauswolle*.",
                                "*Wäre* (KII) *das* *nicht* *vielleicht* *besser* *gewesen*?",
                                "Ich *glaube* *halt*, *dass* *wir* *das* *so* *machen* *sollten*."
                            )
                        ContextTrack.GENERAL ->
                            listOf(
                                "Es *lasse* (KI) *sich* *zeigen*, *dass* die These *haltbar* *sei*.",
                                "Man *könnte* (KII) *einwenden*, *dass* das Risiko *zu* *hoch* *wäre*.",
                                "*Zwar* *sei* (KI) *das* *Risiko* *bekannt*, *dennoch* *überwiege* (KI) *der* *Nutzen*."
                            )
                        ContextTrack.UNIVERSITY ->
                            listOf(
                                "Ich *wäre* (KII) Ihnen *dankbar*, *wenn* Sie mir die Bescheinigung *zukommen* *ließen*.",
                                "Müller *argumentiert*, die Bedingungen *seien* (KI) prekär.",
                                "*Hätte* (KII) ich die Frist *gekannt*, *hätte* ich mich früher *angemeldet*."
                            )
                        ContextTrack.WORKPLACE ->
                            listOf(
                                "Ich *würde* (KII) *vorschlagen*, den Termin *vorzuziehen*.",
                                "Der Kunde *gab* *an*, die Daten *seien* (KI) *vollständig*.",
                                "*Wäre* (KII) das Budget *größer*, *könnten* wir die zweite Option *prüfen*."
                            )
                    },
                    transferSituations = when (track) {
                        ContextTrack.ENGINEERING ->
                            listOf(
                                "Berichten Sie distanziert: 'Der Lieferant gab an, das Teil halte...'",
                                "Formulieren Sie eine Option: 'Wir würden anpassen, wenn...'"
                            )
                        ContextTrack.COACHING ->
                            listOf(
                                "Berichten Sie: 'Der Trainer habe entschieden...'",
                                "Option: 'Wir könnten variieren, wäre der Gegner...'"
                            )
                        ContextTrack.SOCIAL ->
                            listOf(
                                "Reagieren Sie mit Partikeln: 'Das ist ja gerade der Punkt...'",
                                "Vorschlag: 'Wäre das nicht vielleicht besser?'"
                            )
                        ContextTrack.GENERAL ->
                            listOf(
                                "Distanzieren Sie: 'Es lasse sich zeigen, dass...'",
                                "Konzedieren: 'Zwar sei das Risiko bekannt, dennoch...'"
                            )
                        ContextTrack.UNIVERSITY ->
                            listOf(
                                "Formulieren Sie drei höfliche Bitten ans Amt mit Konjunktiv II.",
                                "Geben Sie die Kernaussage eines Artikels in indirekter Rede wieder."
                            )
                        ContextTrack.WORKPLACE ->
                            listOf(
                                "Formulieren Sie drei diplomatische Vorschläge fürs Meeting mit Konjunktiv II.",
                                "Geben Sie die Kritik eines Kunden in indirekter Rede wieder."
                            )
                    },
                    redFlags = listOf(
                        "Konjunktiv I statt II bei Irrealität: 'wäre' (nicht 'ist')",
                        "Fehlende Konjunktiv-Form bei indirekter Rede: 'er sagte, er kommt' (statt 'käme')",
                        "Übermäßige 'würde'-Form statt eigentlicher KII-Formen ('hätte', 'wäre', 'ginge')"
                    ),
                    visualDiagramHint = "KONJUNKTIV_SPECTRUM: KI (Bericht) ←→ KII (Irrealität/Option) × Kontext"
                )
                ErrorArchetype.PARTICIPLE_AGREEMENT -> PersonaRemediationStrategy(
                    contextTrack = track,
                    primaryFocus = when (track) {
                        ContextTrack.ENGINEERING -> "Technische Partizipialattribute (Partizip I = aktiv, Partizip II = passiv) mit Kongruenz"
                        ContextTrack.COACHING -> "Handlungsbezogene Partizipien im Spielgeschehen (führend, einrückend, pressend)"
                        ContextTrack.SOCIAL -> "Alltägliche Partizipialkonstruktionen als Attributsatz-Ersatz"
                        ContextTrack.GENERAL -> "Standard Partizip I/II Kongruenz in geschriebenen C1-Texten"
                        ContextTrack.UNIVERSITY -> "Akademische Partizipialattribute in Ordnungen und wissenschaftlichen Texten"
                        ContextTrack.WORKPLACE -> "Berufliche Partizipialattribute in Verträgen, Reports und Protokollen"
                    },
                    interventionType = "CONTRASTIVE_REPAIR",
                    scaffoldedExamples = when (track) {
                        ContextTrack.ENGINEERING ->
                            listOf(
                                "der [auf dem Prüfstand] [validierte] Parameter (Partizip II, passiv, maskulin)",
                                "die [aus der Simulation] [resultierende] Abweichung (Partizip I, aktiv, feminin)",
                                "das [unter Last] [getestete] Bauteil (Partizip II, passiv, neutrum)"
                            )
                        ContextTrack.COACHING ->
                            listOf(
                                "der [den Ball] [führende] Stürmer (Partizip I, aktiv, maskulin)",
                                "die [in den Halbraum] [einrückende] Achter (Partizip I, aktiv, feminin)",
                                "das [hoch] [pressende] Team (Partizip I, aktiv, neutrum)"
                            )
                        ContextTrack.SOCIAL ->
                            listOf(
                                "die [gerade] [anrufende] Kollegin (Partizip I, aktiv, feminin)",
                                "der [noch] [fehlende] Unterlagen (Partizip II, passiv, maskulin)",
                                "das [bereits] [erledigte] Thema (Partizip II, passiv, neutrum)"
                            )
                        ContextTrack.GENERAL ->
                            listOf(
                                "die [vorliegende] Studie (Partizip I, aktiv)",
                                "das [untersuchte] Phänomen (Partizip II, passiv)",
                                "die [entsprechende] Regelung (Partizip I, aktiv)"
                            )
                        ContextTrack.UNIVERSITY ->
                            listOf(
                                "die [in der Ordnung] [festgelegte] Frist (Partizip II, passiv, feminin)",
                                "der [nachträglich] [eingereichte] Antrag (Partizip II, passiv, maskulin)",
                                "die [das Thema] [einengende] Fragestellung (Partizip I, aktiv, feminin)"
                            )
                        ContextTrack.WORKPLACE ->
                            listOf(
                                "die [im Vertrag] [vereinbarte] Frist (Partizip II, passiv, feminin)",
                                "der [vom Kunden] [freigegebene] Entwurf (Partizip II, passiv, maskulin)",
                                "die [das Budget] [übersteigende] Position (Partizip I, aktiv, feminin)"
                            )
                    },
                    transferSituations = when (track) {
                        ContextTrack.ENGINEERING ->
                            listOf(
                                "Beschreiben Sie: 'Der validierte Parameter zeigt...'",
                                "Erklären Sie: 'Die resultierende Abweichung beträgt...'"
                            )
                        ContextTrack.COACHING ->
                            listOf(
                                "Kommentieren Sie: 'Der führende Stürmer zieht...'",
                                "Analysieren Sie: 'Die einrückende Achter schafft Raum...'"
                            )
                        ContextTrack.SOCIAL ->
                            listOf(
                                "Sagen Sie: 'Die anrufende Kollegin wartet...'",
                                "Notieren Sie: 'Die fehlenden Unterlagen liegen vor...'"
                            )
                        ContextTrack.GENERAL ->
                            listOf(
                                "Formulieren Sie: 'Die vorliegende Analyse zeigt...'",
                                "Argumentieren Sie: 'Das untersuchte Phänomen deutet auf...'"
                            )
                        ContextTrack.UNIVERSITY ->
                            listOf(
                                "Übersetzen Sie einen Satz der Prüfungsordnung in Klartext.",
                                "Formulieren Sie: 'Die eingereichte Bescheinigung wurde...'"
                            )
                        ContextTrack.WORKPLACE ->
                            listOf(
                                "Übersetzen Sie eine Vertragsklausel in Klartext.",
                                "Formulieren Sie: 'Der freigegebene Entwurf geht heute an...'"
                            )
                    },
                    redFlags = listOf(
                        "Partizip I vs. II Verwechslung: 'der führende Parameter' (aktiv?) vs. 'der geführte Parameter' (passiv)",
                        "Kongruenzfehler: 'die validierte Parameter' (statt 'der validierte Parameter')",
                        "Falsche Endung: 'ein geprüftes Bauteil' (nicht 'ein geprüfter Bauteil' bei maskulin)"
                    ),
                    visualDiagramHint = "PARTICIPLE_UNPACK_TREE: Attributsatz → Partizipialkonstruktion (I/II) × Kongruenz"
                )
                else -> PersonaRemediationStrategy(
                    contextTrack = track,
                    primaryFocus = "General C1 remediation for ${archetype.labelDe}",
                    interventionType = "CONTRASTIVE_REPAIR",
                    scaffoldedExamples = emptyList(),
                    transferSituations = emptyList(),
                    redFlags = emptyList(),
                    visualDiagramHint = "GENERAL_DIAGRAM"
                )
            }
        }
    }

    fun constellationEdgesAreExplicitHypotheses(): Boolean =
        skillHypotheses.all { it.label.startsWith("Hypothesis:") }
}