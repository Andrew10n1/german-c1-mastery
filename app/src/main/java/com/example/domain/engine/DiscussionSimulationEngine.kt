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
        DiscussionTopic("medien", "Soziale Medien und Öffentlichkeit", listOf(
            Perspective("dialog", "Öffentlicher Dialog", "Soziale Netzwerke demokratisieren Debatten und geben Laien eine Stimme."),
            Perspective("polarization", "Polarisierung", "Algorithmen belohnen Empörung statt Argumente."),
            Perspective("literacy", "Medienkompetenz", "Quellenbewertung muss wie Lesen und Schreiben früh geübt werden."),
        )),
        DiscussionTopic("gesundheit", "Gesundheitssystem und Prävention", listOf(
            Perspective("praevention", "Prävention", "Investitionen in Vorsicht sparen später Behandlungskosten."),
            Perspective("finanzierung", "Finanzierung", "Beitragssteigerungen allein lösen den Fachkräftemangel nicht."),
            Perspective("digital", "Digitale Sprechstunde", "Telemedizin entlastet Praxen, ersetzt aber keinen Befund vor Ort."),
        )),
        DiscussionTopic("klima", "Klimawandel und Verantwortung", listOf(
            Perspective("staat", "Staat", "Nur verbindliche Vorgaben ändern Infrastruktur und Preise wirksam."),
            Perspective("industrie", "Industrie", "Technologieführerschaft exportiert Klimaschutz und sichert Arbeitsplätze."),
            Perspective("einzeln", "Individuum", "Ohne Alltagsverhalten bleiben politische Ziele Symbolpolitik."),
        )),
        DiscussionTopic("stadtland", "Großstadt oder Land", listOf(
            Perspective("chance", "Stadtchance", "Ballungsräume bieten Karriere, Kultur und kurze Wege."),
            Perspective("lebenswert", "Landleben", "Fernarbeit macht Wohnungskosten und Lebensqualität neu abwägbar."),
            // D-55 (29 Nov 2026): the id is misspelled ("aueglich" for "ausgleich")
            // but intentionally left as-is — perspective ids are stable
            // identifiers stored in discussion progress; renaming needs a
            // migration. The label is correct and is what the user sees.
            Perspective("aueglich", "Ausgleich", "Flächendeckender Netzausbau entlastet Metropolen am stärksten."),
        )),
        DiscussionTopic("sprache", "Sprache und Identität", listOf(
            // D-55 (29 Nov 2026): the id is misspelled ("mehrspachig" for "mehrsprachig")
            // but intentionally left as-is — perspective ids are stable
            // identifiers stored in discussion progress; renaming needs a
            // migration. The label is correct and is what the user sees.
            Perspective("mehrspachig", "Mehrsprachigkeit", "Zwei Sprachen erweitern Denken und Karrierechancen."),
            Perspective("norm", "Norm", "Eine gemeinsame Standardsprache ist Voraussetzung für Bildungsgerechtigkeit."),
            Perspective("wandel", "Wandel", "Anglizismen zeigen Offenheit, solange der Kernwortschatz lebt."),
        )),
        DiscussionTopic("konsum", "Nachhaltiger Konsum", listOf(
            Perspective("verantwortung", "Kaufentscheidung", "Jeder Einkauf ist eine Stimme für Produktionsbedingungen."),
            Perspective("preis", "Wahrer Preis", "Billigpreise verlagern Kosten auf Umwelt und Lieferanten."),
            Perspective("politik", "Rahmen", "Ohne verbindliche Standards bleibt nachhaltiger Konsum Nische."),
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
    /** Track grouping for the chip row (§17 workplace depth). */
    val categoryDe: String = "Beruf & Alltag",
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
                "Er schlägt vor, deinen Vorschlag direkt dem Management zu präsentieren – spontan, in 5 Minuten."),
            "Arbeitswelt"),
        SimulationScenario("it_stoerung",
            "Dein Rechner stürzt seit heute Morgen regelmäßig ab und du meldest das Problem beim IT-Support.",
            "Der Support-Mitarbeiter fragt technisch präzise; du hast den Fehler nur vom Verhalten her beschrieben.",
            "das Problem so erklären, dass eine Hilfe kommt, ohne alle Details zu kennen",
            ScenarioCharacter("Frau Yildiz", "IT-Support",
                "freundlich, aber knapp; braucht konkrete Angaben, ratet ungern",
                "das Ticket schnell und richtig einordnen",
                "Um 9 Uhr startete ein Windows-Update; dein Fehlerbild passt zu einem bekannten Treiberproblem.",
                listOf("Wann genau tritt der Absturz auf – bei welcher Aktion?",
                    "Was steht in der Meldung, die kurz aufblitzt?",
                    "Können Sie den Rechner am Netz lassen? Dann spiele ich die Korrektur remote auf."),
                "Sie fragt nach den exakten Gerätetyp, weil dein Modell nicht im Inventar auftaucht.")),
        SimulationScenario("kollege_nicht_verstanden",
            "Ein Kollege gibt dir am Telefon eine mündliche Anweisung; du hast die Hälfte nicht verstanden.",
            "Die Leitung rauscht; der Kollege redet schnell. Höfliches Nachfragen ist ausdrücklich erwünscht.",
            "höflich nachfragen und die Aufgabe am Ende in eigenen Worten zusammenfassen",
            ScenarioCharacter("Herr Nguyen", "Projektkollege",
                "schnell, verspielt, reagiert geduldig auf Rückfragen",
                "die Aufgabe abgeben und weiter zum nächsten Thema",
                "Der Termin verschiebt sich um eine Woche; das hatte er zu Beginn erwähnt, aber du hast es nicht gehört.",
                listOf("Sagen wir 14 Uhr statt 10 Uhr – passt das?",
                    "Ich schicke dir das zusätzlich per Mail; welche Adresse?",
                    "Können Sie mir kurz zurückgeben, was Sie übernehmen?"),
                "Er will am Ende noch eine kurze Notiz von dir in der Gruppe sehen.")),
        SimulationScenario("kaffeekueche_smalltalk",
            "Vor dem Meeting stehst du in der Kaffeeküche neben einer Kollegin, die du kaum kennst.",
            "Smalltalk ist hier die Eintrittskarte ins Team; Fachthemen wirken darauf aufdringlich.",
            "natürlich Smalltalk halten, auf ihre Signale reagieren und zum Meeting überleiten",
            ScenarioCharacter("Frau Sommer", "Marketing-Kollegin",
                "offen, plauderfreudig, testet ob du mitläuft oder starr bleibst",
                "das Eis brechen, ohne zu lange im Flur zu stehen",
                "Sie war beim Halbmarathon; das Thema Sport öffnet die Unterhaltung sofort.",
                listOf("Du bist doch neu hier, oder? Wie gefällt dir die Stadt?",
                    "Hattest du ein schönes Wochenende?",
                    "Sollen wir zusammen reingehen? Ich muss um halb vor."),
                "Sie fragt, ob du am Freitag zum Teamabendessen kommst – eine spontane Zusage oder höfliche Absage ist gefragt.")),
        SimulationScenario("krankenkasse_leistung",
            "Deine Krankenkasse hat eine Rechnung nicht übernommen; du rufst dort an.",
            "Die Kasse verweist auf Formales; du vermutest, dass nur ein Code falsch übermittelt wurde.",
            "ruhig deinen Fall schildern, den Fehler eingrenzen und einen klaren nächsten Schritt bekommen",
            ScenarioCharacter("Herr Wagner", "Kassenmitarbeiter",
                "vorschriftsgemäß, wird bei klarer Sachlage kooperativ",
                "den Vorgang korrekt erfassen, ohne Selbstaufgabe",
                "Der Arzt hat den falschen Diagnoseschlüssel übermittelt; das ist häufig und korrigierbar.",
                listOf("Liegt Ihnen die Rechnungsnummer vor?",
                    "Wurde die Rechnung eingereicht oder von Ihnen selbst eingereicht?",
                    "Soll ich den Klärfall an die Fehlerstelle weitergeben?"),
                "Er bittet dich, die Korrektur des Arztes einzuholen – du sollst also aktiv werden.")),
        SimulationScenario("vermieter_mangel",
            "Die Heizung in deiner Wohnung fällt seit drei Tagen aus; du sprichst deine Vermieterin an.",
            "Sie ist erfahren und abwägend; vereinbarte Fristen galten bislang zuverlässig.",
            "den Mangel sachlich melden und eine konkrete Reparaturzusage mit Termin erhalten",
            ScenarioCharacter("Frau Lehmann", "Vermieterin",
                "direkt, sympathisch, mag präzise Angaben statt Beschuldigungen",
                "den Mangel beheben, ohne Rechtsstreit",
                "Ein Nachbar hat dieselbe Störung; es liegt wohl an der zentralen Anlage, nicht an deiner Wohnung.",
                listOf("Seit wann genau ist die Heizung aus?",
                    "Haben Sie schon am Thermostat gedreht?",
                    "Kann der Handwerker morgen früh rein?"),
                "Sie bittet dich, das schriftlich zu bestätigen, damit die Versicherung zahlen kann.")),
        SimulationScenario("arzttermin_verordnung",
            "Beim Arzttermin bittest du um eine Überweisung zum Physiotherapeuten.",
            "Der Arzt hat nur wenig Zeit und stellt Gegenfragen; ohne ärztliche Begründung gibt es keine Überweisung.",
            "deine Beschwerden präzise schildern und die Überweisung mit Begründung bekommen",
            ScenarioCharacter("Dr. Hartmann", "Hausarzt",
                "sachlich, geübt im Zuhören, fragt nach konkreten Symptomen",
                "richtig behandeln und Übertherapie vermeiden",
                "Die Beschwerden bestehen seit vier Wochen und verschlimmern sich bei bestimmten Bewegungen.",
                listOf("Seit wann bestehen die Beschwerden?",
                    "Was verstärkt die Schmerzen?",
                "Haben Sie schon selbst etwas dagegen unternommen?"),
                "Er empfiehlt erst eine Krankengymnastik im Haus statt einer Überweisung – spontan einschätzen, ob das passt.")),
        SimulationScenario("vorstellungsgespraech_gehalt",
            "Im Vorstellungsgespräch kommt das Thema Gehalt auf; deine Vorstellung liegt über der Angebotsspanne.",
            "Die Führungskraft verhandelt routiniert; Floskeln kosten dich hier bares Geld.",
            "deine Vorstellung mit Begründung nennen und eine verbindliche Rückmeldung erreichen",
            ScenarioCharacter("Frau Behrens", "Bereichsleiterin",
                "analytisch, schätzt Selbstbewusstsein mit Belegen",
                "die Stelle richtig besetzen, kein Poker",
                "Das Budget reicht bis zur oberen Spanne, wenn dokumentierte Erfahrung die Anforderung übersteigt.",
                listOf("Wo sehen Sie sich in zwei Jahren?",
                    "Was ist Ihr aktuelles Gehalt?",
                    "Was müsste Ihr Gehalt abdecken, damit Sie zusagen?"),
                "Sie bietet einen Probevertrag mit späterer Anpassung – du sollst nachfragen, wann und woran geknüpft.")),
        SimulationScenario("paket_zoll_erklaerung",
            "Am Schalter der Post sollst du ein Paket aus dem Ausland deklarieren, deren Inhalt unklar benannt ist.",
            "Der Beamte arbeitet formularbezogen; du musst für einen Empfänger in Erfahrung bringen, was fehlt.",
            "die Formalien klären und eine praktische Lösung für die Übergabe finden",
            ScenarioCharacter("Herr Krause", "Zollschalter-Mitarbeiter",
                "sachlich, an Regeln orientiert, hilfsbereit bei klaren Fragen",
                "die Deklaration abschließen",
                "Der Absender hat den Inhalt zu niedrig angegeben; die Höhe entscheidet über Zoll und Steuer.",
                listOf("Was ist der Inhalt des Pakets?",
                    "Kennen Sie den ungefähren Wert?",
                    "Soll das Paket zurückgehen oder beim Zollamt liegen bleiben?"),
                "Er verweist dich an das online nachverfolgbare Formular, das du erst ausfüllen musst.")),
        SimulationScenario("kollege_zeitdruck",
            "Eine Kollegin bittet dich kurz vor Feierabend, spontan ihre Präsentation zu prüfen.",
            "Du hast selbst noch eigene Aufgaben; direkte, respektvolle Kommunikation ist gefragt.",
            "deine Grenzen sagen und trotzdem eine tragfähige Lösung für beide anbieten",
            ScenarioCharacter("Frau Dietz", "Kollegin",
                "gestresst, höflich, reagiert erleichtert auf klare Zusagen oder Absagen",
                "rechtzeitig Feierabend erreichen und dir Hilfe sichern",
                "Ihr Chef erwartet die Folien morgen 8 Uhr; nur die Grafik-Seiten sind unsicher.",
                listOf("Geht das? Es sind nur die Grafikseiten.",
                    "Wann hättest du denn Zeit für einen Blick?",
                    "Soll ich sonst wen fragen?"),
                "Sie bittet dich, morgen früh 5 Minuten vor dem Termin live mitzulesen.")),
    )

    /** Realer Kollegenalltag (§17): situations, on which a spontaneous, idiomatic
     *  short reply is trained and scored against natural reply stems. */
    data class QuickReplyDrill(
        val id: String,
        val situationDe: String,
        val acceptableRepliesDe: List<String>,
        val registerNoteDe: String,
    )

    val quickReplyDrills = listOf(
        QuickReplyDrill("nicht_verstanden",
            "Dein Kollege erklärt am Telefon etwas Wichtiges – du hast es nicht gehört.",
            listOf("Entschuldigung, Könntest du das bitte wiederholen?",
                "Da habe ich etwas nicht verstanden – können Sie das noch einmal sagen?",
                "Sorry, die Leitung war kurz weg – wie war das nochmal?"),
            "Höflich nachfragen ist normal und wird erwartet; nicht schweigen und nichts raten."),
        QuickReplyDrill("schnelle_zusage",
            "Eine Kollegin fragt: „Kannst du morgen früh kurz Bescheid geben, ob die Folien fertig sind?“",
            listOf("Ja, mache ich – ich melde mich vor neun.",
                "Klar, ich schicke dir morgen früh eine kurze Nachricht.",
                "Alles klar, das kriegen wir hin."),
            "Kurz, verbindlich, mit Zeitangabe – nicht nur „ja“."),
        QuickReplyDrill("hoefliche_absage",
            "Ein Kollege fragt, ob du heute noch beim spontanen Teamabendessen mitkommst.",
            listOf("Danke der Einladung, heute schaffe ich es leider nicht. Nächstes Mal gerne!",
                "Es tut mir leid, ich habe heute schon etwas vor – viel Spaß euch!",
                "Heute klappt es leider nicht, aber danke fürs Fragen."),
            "Absage plus Dank plus Alternative wirkt höflich statt schroff."),
        QuickReplyDrill("fehler_zugeben",
            "Dein Chef fragt nach einem Bericht, den du vergessen hast zu schicken.",
            listOf("Das ist mein Fehler – ich schicke ihn sofort. In zehn Minuten ist er bei Ihnen.",
                "Entschuldigung, da bin ich nicht dran gekommen. Ich hole es sofort nach.",
                "Mein Fehler, ich habe ihn vorbereitet, aber nicht abgesendet. Kommt sofort."),
            "Fehler zugeben, sofortige Lösung nennen – keine langen Entschuldigungen."),
        QuickReplyDrill("smalltalk_wochenende",
            "In der Kaffeeküche fragt eine Kollegin: „Na, wie war dein Wochenende?“",
            listOf("Sehr gut, danke – ich war wandern. Und bei dir?",
                "Kurz und gut, ein bisschen Fahrrad und Familie. Was hast du gemacht?",
                "Ganz entspannt, endlich mal geschlafen. Wie war deins?"),
            "Kurz antworten und zurückfragen – das ist der Kern des Smalltalks."),
        QuickReplyDrill("problem_erklaeren",
            "Dein Rechner friert dauernd ein; du meldest dich beim IT-Support.",
            listOf("Mein Rechner stürzt seit heute Morgen mehrfach ab, vor allem wenn ich Dateien öffne.",
                "Ich habe ein Problem: Der Bildschirm friert ein und dann startet er neu.",
                "Bei mir geht nichts mehr: der Rechner hängt sich seit heute mehrfach auf."),
            "Problem plus wann es auftritt – konkret statt nur „es geht nicht“."),
        QuickReplyDrill("zeit_bitten",
            "Im Meeting bittet man dich um eine Entscheidung, für die du noch Zahlen brauchst.",
            listOf("Kann ich dazu bis morgen früh eine Antwort geben? Ich brauche erst die aktuellen Zahlen.",
                "Ich möchte das nicht blind entscheiden – geben Sie mir bis morgen, dann habe ich die Daten.",
                "Dazu brauche ich kurz die Zahlen von Finance; ich sage Ihnen heute Nachmittag Bescheid."),
            "Aufschub mit Grund und konkretem Termin statt ausweichen."),
        QuickReplyDrill("dank_ablehnen",
            "Eine Kollegin bietet dir Hilfe an, die du gar nicht brauchst.",
            listOf("Danke, das ist sehr nett – aber ich kriege das allein hin.",
                "Vielen Dank, das Angebot nehme ich gerne an, falls es klemmt. Momentan läuft es.",
                "Gut gemeint, aber nicht nötig – ich melde mich, wenn ich Hilfe brauche."),
            "Dankbar ablehnen und die Tür offen halten."),
    )

    /** Scores a spontaneous quick reply against the natural stems (order-aware
     *  coverage via ShadowingCoverageScorer) and returns the best match. */
    fun checkQuickReply(drill: QuickReplyDrill, learnerReply: String): Int =
        drill.acceptableRepliesDe.maxOfOrNull { ShadowingCoverageScorer.score(it, learnerReply).coveragePercent } ?: 0

    fun scenario(id: String): SimulationScenario? = scenarios.find { it.id == id }

    fun turns(scenario: SimulationScenario): List<SimulationTurn> {
        val c = scenario.character
        return listOf(
            // D-56 (29 Nov 2026): turn 1 opens from the character's side —
            // name, role, and an open question. The old line narrated the
            // learner's situation back at them ("Guten Tag. <situation> ..."),
            // which the character cannot know and which reads as narration,
            // not conversation. The situation/goal stay visible to the learner
            // in the scenario UI; the character just never says them.
            SimulationTurn(1, "Guten Tag, ich bin ${c.name}, ${c.roleDe}. Worum geht es?"),
            SimulationTurn(2, c.followUpsDe.getOrNull(0) ?: "Können Sie das genauer erklären?"),
            SimulationTurn(3, c.followUpsDe.getOrNull(1) ?: "Was brauchen Sie von mir?"),
            SimulationTurn(4, c.followUpsDe.getOrNull(2) ?: "Dann sind wir uns einig.",
                c.unexpectedDevelopmentDe, true),
        )
    }
}
