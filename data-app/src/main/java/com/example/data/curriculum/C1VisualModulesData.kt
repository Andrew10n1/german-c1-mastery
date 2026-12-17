package com.example.data.curriculum

import com.example.domain.model.C1Pillar
import com.example.domain.model.SlideCheckpoint
import com.example.domain.model.VisualDiagramType
import com.example.domain.model.VisualLessonModule
import com.example.domain.model.VisualSlide

object C1VisualModulesData {
    val modules: List<VisualLessonModule> by lazy { baseModules + C1GrammarTopicModulesData.modules }

    private val baseModules: List<VisualLessonModule> = listOf(
        VisualLessonModule(
            id = "mod_nominalisierung",
            pillar = C1Pillar.NOMINALISIERUNG,
            title = "Nominalstil & Präzisions-Genitiv",
            germanSubtitle = "Nebensätze in kompakte C1-Signalblöcke verdichten",
            estimatedMinutes = 5,
            keyVisualDiagram = VisualDiagramType.NOMINAL_TRANSFORM_FLOW,
            slides = listOf(
                VisualSlide(
                    id = "sl_nom_1",
                    pillar = C1Pillar.NOMINALISIERUNG,
                    slideIndex = 1,
                    totalSlides = 2,
                    headline = "Kausal-Verdichtung auf einen Blick",
                    subheadline = "‚Weil‘ kann durch ‚infolge + Genitiv‘ verdichtet werden",
                    diagramType = VisualDiagramType.NOMINAL_TRANSFORM_FLOW,
                    formulaBefore = "weil die Batterietemperatur steigt",
                    formulaAfter = "infolge steigender Batterietemperatur",
                    highlightRule = "infolge + Genitiv",
                    keyInsight = "Spart ein ganzes Verb-Ende und bündelt die Ursache am Satzanfang.",
                    microExampleDe = "Infolge steigender Lastanforderungen regelt das Steuergerät nach.",
                    microExampleGloss = "Due to rising load demands, the ECU adjusts.",
                    commonTrap = "‚Infolge‘ nennt eine Folge; ‚angesichts‘ nennt einen berücksichtigten Umstand und behauptet nicht notwendig eine Ursache. Im formellen Standard: Genitiv.",
                    checkpoint = SlideCheckpoint(
                        prompt = "Welche Form verdichtet ‚weil die Messdaten schwanken‘ korrekt?",
                        options = listOf(
                            "Infolge schwankender Messdaten",
                            "Infolge dass die Messdaten schwanken",
                            "Infolge schwankenden Messdaten"
                        ),
                        correctIndex = 0,
                        feedback = "‚infolge + Genitiv‘ verdichtet den Kausalsatz: Aus ‚weil … schwanken‘ wird ‚infolge schwankender Messdaten‘. ‚Infolge dass‘ ist kein Nebensatzeinleiter, ‚schwankenden‘ wäre Dativ statt Genitiv.",
                    )
                ),
                VisualSlide(
                    id = "sl_nom_2",
                    pillar = C1Pillar.NOMINALISIERUNG,
                    slideIndex = 2,
                    totalSlides = 2,
                    headline = "Final- & Konditional-Blöcke",
                    subheadline = "‚damit / um … zu‘ → ‚zwecks / zur + -ung‘",
                    diagramType = VisualDiagramType.NOMINAL_TRANSFORM_FLOW,
                    formulaBefore = "um die Drehmomentlücke zu glätten",
                    formulaAfter = "zur Glättung der Drehmomentlücke",
                    highlightRule = "zur + Nominalisierung + Genitiv",
                    keyInsight = "Macht technische Berichte und Präsentationen sofort prägnant.",
                    microExampleDe = "Zur Absicherung der Diagnose fahren wir zwei Gegenversuche.",
                    microExampleGloss = "To validate the diagnostics, we run two counter-tests.",
                    commonTrap = "Artikelverschmelzung beachten: zu + der = zur."
                )
            )
        ),
        VisualLessonModule(
            id = "mod_konjunktiv",
            pillar = C1Pillar.KONJUNKTIV,
            title = "Konjunktiv-Spektrum & Distanz",
            germanSubtitle = "Referieren (Konj. I) vs. Abwägen & Höflichkeit (Konj. II)",
            estimatedMinutes = 5,
            keyVisualDiagram = VisualDiagramType.KONJUNKTIV_SPECTRUM,
            slides = listOf(
                VisualSlide(
                    id = "sl_konj_1",
                    pillar = C1Pillar.KONJUNKTIV,
                    slideIndex = 1,
                    totalSlides = 2,
                    headline = "Neutrale Quellen-Distanz",
                    subheadline = "Konjunktiv I zeigt fremde Aussage ohne Zustimmung",
                    diagramType = VisualDiagramType.KONJUNKTIV_SPECTRUM,
                    formulaBefore = "Der Zulieferer sagt, das Signal ist stabil.",
                    formulaAfter = "Laut Zulieferer sei das Signal stabil.",
                    highlightRule = "sei / habe / liege vor",
                    keyInsight = "Im Statusbericht trennen Sie Messung und Behauptung glasklar.",
                    microExampleDe = "Der Prüfbericht hält fest, die Abweichung trete nur kalt auf.",
                    microExampleGloss = "The test report states the deviation only occurs cold.",
                    commonTrap = "Bei Formgleichheit mit dem Indikativ kann zur Markierung indirekter Rede Konjunktiv II stehen: ‚sie hätten‘ statt ‚sie haben‘. Auch Indikativ ist je nach Kontext möglich.",
                    checkpoint = SlideCheckpoint(
                        prompt = "Welche Form markiert in ‚Der Bericht erklärt, die Sensoren …‘ die indirekte Rede ausdrücklich?",
                        options = listOf(
                            "Die Sensoren hätten keine Aussetzer gezeigt.",
                            "Die Sensoren haben keine Aussetzer gezeigt.",
                            "Die Sensoren zeigen wohl keine Aussetzer."
                        ),
                        correctIndex = 0,
                        feedback = "Da ‚haben‘ mit dem Indikativ zusammenfällt, springt Konjunktiv II (‚hätten‘) ein."
                    )
                ),
                VisualSlide(
                    id = "sl_konj_2",
                    pillar = C1Pillar.KONJUNKTIV,
                    slideIndex = 2,
                    totalSlides = 2,
                    headline = "Diplomatischer Konjunktiv II",
                    subheadline = "Annahmen höflich hinterfragen statt frontal widersprechen",
                    diagramType = VisualDiagramType.KONJUNKTIV_SPECTRUM,
                    formulaBefore = "Der Schwellenwert ist zu niedrig.",
                    formulaAfter = "Wäre hier nicht etwas mehr Hysterese sinnvoll?",
                    highlightRule = "wäre / ließe sich / könnte",
                    keyInsight = "Öffnet im Engineering-Review den Raum für gemeinsame Korrektur.",
                    microExampleDe = "Könnten wir den Übergang im Teillastbereich noch einmal gegenprüfen?",
                    microExampleGloss = "Could we cross-check the transition at part load once more?",
                    commonTrap = "Vermeiden Sie doppeltes ‚würde‘ im selben Nebensatz."
                )
            )
        ),
        VisualLessonModule(
            id = "mod_satzgefuege",
            pillar = C1Pillar.SATZGEFUEGE,
            title = "Satzklammer & Partizipial-Bäume",
            germanSubtitle = "Linksattribute entpacken & Satzspannung sauber halten",
            estimatedMinutes = 5,
            keyVisualDiagram = VisualDiagramType.PARTICIPLE_UNPACK_TREE,
            slides = listOf(
                VisualSlide(
                    id = "sl_satz_1",
                    pillar = C1Pillar.SATZGEFUEGE,
                    slideIndex = 1,
                    totalSlides = 2,
                    headline = "Partizipialattribut im Schnellscan",
                    subheadline = "Artikel → Kernnomen finden → Modifikatoren dazwischen lesen",
                    diagramType = VisualDiagramType.PARTICIPLE_UNPACK_TREE,
                    formulaBefore = "die Kennlinie, die gestern am Prüfstand bedatet wurde",
                    formulaAfter = "die gestern am Prüfstand bedatete Kennlinie",
                    highlightRule = "[Artikel] + [Kontext + Partizip] + [Nomen]",
                    keyInsight = "Beim Hören und Lesen springen Sie zuerst vom Artikel zum Nomen.",
                    microExampleDe = "Das im Warmlauf auftretende Ruckeln ließ sich reproduzieren.",
                    microExampleGloss = "The judder occurring during warm-up was reproducible.",
                    commonTrap = "Oft beschreibt Partizip I einen aktiven Vorgang, Partizip II bei transitiven Verben ein betroffenes Objekt. Bei manchen intransitiven Verben ist Partizip II aktiv: ‚der angekommene Zug‘.",
                    checkpoint = SlideCheckpoint(
                        prompt = "Welche Form beschreibt eine laufende aktive Messung korrekt?",
                        options = listOf(
                            "die aktuell laufende Messung",
                            "die aktuell gelaufene Messung",
                            "die aktuell laufen Messung"
                        ),
                        correctIndex = 0,
                        feedback = "Partizip I + Adjektivendung (-ende) markiert den aktiven Vorgang."
                    )
                ),
                VisualSlide(
                    id = "sl_satz_2",
                    pillar = C1Pillar.SATZGEFUEGE,
                    slideIndex = 2,
                    totalSlides = 2,
                    headline = "Satzklammer unter Sprechdruck",
                    subheadline = "Vorfeld für das Thema nutzen, Verb-Klammer früh schließen",
                    diagramType = VisualDiagramType.SENTENCE_BRACKET_ARCH,
                    formulaBefore = "Wir müssen heute im Team wegen der Freigabe sprechen.",
                    formulaAfter = "Über die Freigabe sprechen wir gleich kurz im Team.",
                    highlightRule = "[Fokus im Vorfeld] + [Verb 2] + [Mittelfeld]",
                    keyInsight = "Im gesprochenen C1 hält eine kurze Klammer den Zuhörer sofort im Bild.",
                    microExampleDe = "Im Halbraum drehst du mit dem ersten Kontakt sofort auf!",
                    microExampleGloss = "In the half-space, turn open immediately with your first touch!",
                    commonTrap = "Im Hauptsatz bleibt das konjugierte Verb strikt auf Position 2."
                )
            )
        ),
        VisualLessonModule(
            id = "mod_nomen_verb",
            pillar = C1Pillar.NOMEN_VERB,
            title = "Funktionsverbgefüge & Kollokationen",
            germanSubtitle = "Feste Verb-Nomen-Anker statt blasser Einzelverben",
            estimatedMinutes = 5,
            keyVisualDiagram = VisualDiagramType.COLLOCATION_NETWORK,
            slides = listOf(
                VisualSlide(
                    id = "sl_nvv_1",
                    pillar = C1Pillar.NOMEN_VERB,
                    slideIndex = 1,
                    totalSlides = 2,
                    headline = "Präzise Aktionsart durch NVV",
                    subheadline = "In Gang setzen · in Frage stellen · Rechnung tragen",
                    diagramType = VisualDiagramType.COLLOCATION_NETWORK,
                    formulaBefore = "Wir berücksichtigen die Toleranzen.",
                    formulaAfter = "Wir tragen den Toleranzen Rechnung.",
                    highlightRule = "Dativ + Rechnung tragen",
                    keyInsight = "NVV liefern feste Satzrahmen, die beim freien Sprechen Zeit kaufen.",
                    microExampleDe = "Wir sollten eine gestufte Freigabe in Betracht ziehen.",
                    microExampleGloss = "We should consider a staged release.",
                    commonTrap = "‚in Betracht ziehen‘ (nicht: nehmen) · ‚außer Frage stehen‘ (nicht: liegen).",
                    checkpoint = SlideCheckpoint(
                        prompt = "Ergänzen Sie das passende Funktionsverb: ‚Kritik an der Methodik ___‘",
                        options = listOf("üben", "machen", "tun"),
                        correctIndex = 0,
                        feedback = "Die feste C1-Kollokation lautet ‚Kritik üben an (+ Dat.)‘."
                    )
                ),
                VisualSlide(
                    id = "sl_nvv_2",
                    pillar = C1Pillar.NOMEN_VERB,
                    slideIndex = 2,
                    totalSlides = 2,
                    headline = "Alltags- & Technik-Anker",
                    subheadline = "Auf den Punkt bringen · Bescheid geben · unter Druck geraten",
                    diagramType = VisualDiagramType.COLLOCATION_NETWORK,
                    formulaBefore = "Sag mir kurz, wenn du fertig bist.",
                    formulaAfter = "Gib mir kurz Bescheid, sobald du durch bist.",
                    highlightRule = "jdm. kurz Bescheid geben",
                    keyInsight = "Natürliche Chunks verhindern wörtliches Übersetzen aus dem Englischen.",
                    microExampleDe = "Im Zentrum geraten wir nach Ballverlust zu schnell unter Druck.",
                    microExampleGloss = "In the center we come under pressure too quickly after losing the ball.",
                    commonTrap = "‚Bescheid geben/sagen‘ immer ohne Artikel."
                )
            )
        ),
        VisualLessonModule(
            id = "mod_modalpartikeln",
            pillar = C1Pillar.MODALPARTIKELN,
            title = "Modalpartikeln & Zwischentöne",
            germanSubtitle = "doch, halt, eben, mal, wohl, eigentlich & schwäbisch ‚fei‘",
            estimatedMinutes = 5,
            keyVisualDiagram = VisualDiagramType.MODAL_PARTICLE_MATRIX,
            slides = listOf(
                VisualSlide(
                    id = "sl_mp_1",
                    pillar = C1Pillar.MODALPARTIKELN,
                    slideIndex = 1,
                    totalSlides = 2,
                    headline = "Ton-Weichzeichner im Alltag",
                    subheadline = "Wie ‚mal‘, ‚doch‘ und ‚wohl‘ Schärfe aus Bitten nehmen",
                    diagramType = VisualDiagramType.MODAL_PARTICLE_MATRIX,
                    formulaBefore = "Prüfen Sie den Kassenbon!",
                    formulaAfter = "Könnten Sie da bitte kurz mal drüberschauen?",
                    highlightRule = "mal: entschärft die Bitte\ndoch: Appell ohne Druck\nwohl: vermutend, nicht sicher",
                    keyInsight = "Ohne Abtönung wirken grammatisch korrekte Sätze im Deutschen oft schroff.",
                    microExampleDe = "Da ist der Artikel wohl zweimal drübergegangen.",
                    microExampleGloss = "Looks like the item probably got scanned twice.",
                    commonTrap = "‚wohl‘ markiert eine höfliche Vermutung ohne direkte Schuldzuweisung.",
                    checkpoint = SlideCheckpoint(
                        prompt = "Welche Partikel mildert eine Vermutung an der Kasse diplomatisch ab?",
                        options = listOf(
                            "Der Joghurt wurde wohl doppelt gescannt.",
                            "Der Joghurt wurde bloß doppelt gescannt!",
                            "Der Joghurt wurde sowieso doppelt gescannt."
                        ),
                        correctIndex = 0,
                        feedback = "‚wohl‘ signalisiert eine ruhige, nicht vorwurfsvolle Annahme."
                    )
                ),
                VisualSlide(
                    id = "sl_mp_2",
                    pillar = C1Pillar.MODALPARTIKELN,
                    slideIndex = 2,
                    totalSlides = 2,
                    headline = "Süddeutsch & Esslingen verstehen",
                    subheadline = "‚fei‘, ‚gell‘ und ‚halt‘ richtig einordnen",
                    diagramType = VisualDiagramType.MODAL_PARTICLE_MATRIX,
                    formulaBefore = "Unterschätz die Glätte heute nicht!",
                    formulaAfter = "Des isch heut fei glatt draußen, gell!",
                    highlightRule = "fei: wichtiger Hinweis / Überraschung\ngell: sucht Zustimmung\nhalt: nun mal, Fakt",
                    keyInsight = "Regionale Ausdrücke sind vielfältig; erschließen Sie ihre Bedeutung aus Kontext und Tonfall und fragen Sie bei Bedarf nach.",
                    microExampleDe = "Des hat fei schon noch e Gschmäckle bei der Freigabe.",
                    microExampleGloss = "That still leaves a dubious aftertaste regarding the sign-off.",
                    commonTrap = "‚Net gschimpft isch globt gnug‘ ist ein bekanntes Sprichwort, keine verlässliche Regel für das Urteil einzelner Personen. Fragen Sie konkret nach."
                )
            )
        ),
        VisualLessonModule(
            id = "mod_rhetorik",
            pillar = C1Pillar.RHETORIK,
            title = "Konzessive Rhetorik & Gegenwind",
            germanSubtitle = "Zwar … allerdings · Einwände aufgreifen & umlenken",
            estimatedMinutes = 5,
            keyVisualDiagram = VisualDiagramType.ARGUMENT_PYRAMID,
            slides = listOf(
                VisualSlide(
                    id = "sl_rhet_1",
                    pillar = C1Pillar.RHETORIK,
                    slideIndex = 1,
                    totalSlides = 2,
                    headline = "Die Zwar-Allerdings-Wippe",
                    subheadline = "Gegenargument anerkennen und das eigene Gewicht nach hinten legen",
                    diagramType = VisualDiagramType.ARGUMENT_PYRAMID,
                    formulaBefore = "Der Termin ist eng, aber die Sicherheit ist wichtiger.",
                    formulaAfter = "Zwar drängt der Termin, allerdings geht die Betriebssicherheit vor.",
                    highlightRule = "Zwar [Punkt A], allerdings [Kernpunkt B]",
                    keyInsight = "Der Nachsatz nach ‚allerdings‘ bleibt im Gedächtnis des Gesprächspartners.",
                    microExampleDe = "Zwar stimmt die Simulation stationär, im Übergang kippt jedoch das Moment.",
                    microExampleGloss = "While steady-state simulation matches, torque tips during transients.",
                    commonTrap = "Nach ‚allerdings‘ im Mittelfeld oder Vorfeld auf die Verbposition achten.",
                    checkpoint = SlideCheckpoint(
                        prompt = "Register im Meeting: Jemand unterbricht Sie. Sie möchten Ihren Gedanken beenden und danach auf den Einwand eingehen. Welche Antwort passt?",
                        options = listOf(
                            "Guter Punkt – lassen Sie mich den Gedanken kurz zu Ende führen, dann gehe ich direkt darauf ein.",
                            "Unterbrechen Sie mich jetzt nicht, ich rede noch.",
                            "Okay, dann vergesse ich meinen Punkt."
                        ),
                        correctIndex = 0,
                        feedback = "Diese Antwort erkennt den Einwand an, hält den eigenen Gesprächsbeitrag offen und kündigt an, wann Sie darauf eingehen.",
                        assessedSkill = com.example.domain.model.C1SkillDomain.PRAGMATICS
                    )
                ),
                VisualSlide(
                    id = "sl_rhet_2",
                    pillar = C1Pillar.RHETORIK,
                    slideIndex = 2,
                    totalSlides = 2,
                    headline = "Zwei-Register-Führung auf dem Platz",
                    subheadline = "Kindgerechtes Bild (F-Jugend) vs. Taktik-Analyse (Trainerteam)",
                    diagramType = VisualDiagramType.ARGUMENT_PYRAMID,
                    formulaBefore = "Ihr müsst die Tiefe belaufen!",
                    formulaAfter = "U9: ‚Such das freie Tor!‘ · Lizenz: ‚Vororientierung im Halbraum‘",
                    highlightRule = "Adressat steuert Wortwahl & Satzlänge",
                    keyInsight = "Echte C1-Kompetenz zeigt sich im mühelosen Umschalten zwischen beiden Welten.",
                    microExampleDe = "Kopf hoch, mutig geschossen – hol dir sofort den nächsten Ball!",
                    microExampleGloss = "Heads up, brave shot — grab the next ball right away!",
                    commonTrap = "Keine abstrakte Taktik-Terminologie gegenüber 8-jährigen F-Jugend-Kindern!"
                )
            )
        ),
        VisualLessonModule(
            id = "mod_relativsatz",
            pillar = C1Pillar.SATZGEFUEGE,
            title = "Relativsätze & Klammerbildung",
            germanSubtitle = "Der, die, das – was … für ein eindeutiger Bezug",
            estimatedMinutes = 5,
            keyVisualDiagram = VisualDiagramType.SENTENCE_BRACKET_ARCH,
            slides = listOf(
                VisualSlide(
                    id = "sl_rel_1",
                    pillar = C1Pillar.SATZGEFUEGE,
                    slideIndex = 1,
                    totalSlides = 2,
                    headline = "Der Relativsatz als eingeschobene Klammer",
                    subheadline = "Relativpronomen richtet sich nach Bezugswort, das Verb steht am Ende",
                    diagramType = VisualDiagramType.SENTENCE_BRACKET_ARCH,
                    formulaBefore = "Der Kollege. Er hat den Bericht geschrieben. Er ist heute da.",
                    formulaAfter = "Der Kollege, der den Bericht geschrieben hat, ist heute da.",
                    highlightRule = "Bezugswort, Relativpronomen … Verb am Ende, Fortsetzung",
                    keyInsight = "Zwischen Bezugswort und Verbklammer steht der ganze Nebensatz – das Hauptsatzverb wartet.",
                    microExampleDe = "Die Entscheidung, die wir gestern getroffen haben, bleibt gültig.",
                    microExampleGloss = "The decision we made yesterday remains valid.",
                    commonTrap = "Nach ‚alles / etwas / nichts‘ nur ‚was‘; nach Zahlwörtern oft ‚was … für‘.",
                    checkpoint = SlideCheckpoint(
                        prompt = "Welche Form ist korrekt? „Die Daten, … wir gestern geprüft haben.“",
                        options = listOf("die", "was", "dessen"),
                        correctIndex = 0,
                        feedback = "Bezugswort ‚die Daten‘ (Plural) → Akkusativobjekt ‚die‘. ‚dessen‘ wäre Genitiv und passt hier nicht.",
                    )
                ),
                VisualSlide(
                    id = "sl_rel_2",
                    pillar = C1Pillar.SATZGEFUEGE,
                    slideIndex = 2,
                    totalSlides = 2,
                    headline = "Präposition + Relativpronomen",
                    subheadline = "Worauf … / worüber … als C1-Signal",
                    diagramType = VisualDiagramType.SENTENCE_BRACKET_ARCH,
                    formulaBefore = "Das ist das Thema. Wir haben darüber diskutiert.",
                    formulaAfter = "Das ist das Thema, über das wir diskutiert haben.",
                    highlightRule = "Präposition + Relativpronomen (oder ‚worüber/worauf‘)",
                    keyInsight = "„worüber“ klingt gehoben und fasst das ganze Bezugswort zusammen – typisch für C1-Texte.",
                    microExampleDe = "Der Punkt, auf den ich hinauswill, ist die Haftungsfrage.",
                    microExampleGloss = "The point I'm getting at is the liability question.",
                    commonTrap = "„worüber“ nur mit sächlichem / undefiniertem Bezug; bei Personen: „über den/die“."
                )
            )
        ),
        VisualLessonModule(
            id = "mod_passiv",
            pillar = C1Pillar.SATZGEFUEGE,
            title = "Passiv & Partizipialkonstruktionen",
            germanSubtitle = "Vorgang und Ergebnis – werden + Partizip II, sein + Partizip II",
            estimatedMinutes = 5,
            keyVisualDiagram = VisualDiagramType.PARTICIPLE_UNPACK_TREE,
            slides = listOf(
                VisualSlide(
                    id = "sl_pass_1",
                    pillar = C1Pillar.SATZGEFUEGE,
                    slideIndex = 1,
                    totalSlides = 2,
                    headline = "Vorgangspassiv vs. Zustandspassiv",
                    subheadline = "werden + Partizip II (Vorgang) · sein + Partizip II (Zustand)",
                    diagramType = VisualDiagramType.PARTICIPLE_UNPACK_TREE,
                    formulaBefore = "Jemand prüft die Anlage. / Die Anlage ist geprüft.",
                    formulaAfter = "Die Anlage wird geprüft. / Die Anlage ist geprüft.",
                    highlightRule = "werden + Partizip II = Vorgang · sein + Partizip II = Ergebnis",
                    keyInsight = "Das Passiv rückt die Handlung oder das Ergebnis in den Vordergrund, nicht den Täter.",
                    microExampleDe = "Der Bericht wird erstellt; die Freigabe ist bereits erteilt.",
                    microExampleGloss = "The report is being prepared; approval has already been granted.",
                    commonTrap = "„worden“ (Vorgang, ohne ge-) vs. „geworden“ (nur bei werden + Infinitiv/Adjektiv)."
                ),
                VisualSlide(
                    id = "sl_pass_2",
                    pillar = C1Pillar.SATZGEFUEGE,
                    slideIndex = 2,
                    totalSlides = 2,
                    headline = "Partizipialkonstruktion statt Nebensatz",
                    subheadline = "Vom Relativsatz zur prägnanten C1-Apposition",
                    diagramType = VisualDiagramType.PARTICIPLE_UNPACK_TREE,
                    formulaBefore = "Die Maßnahmen, die letzte Woche beschlossen wurden, greifen.",
                    formulaAfter = "Die letzte Woche beschlossenen Maßnahmen greifen.",
                    highlightRule = "Partizip II + Adjektivendung vor dem Nomen",
                    keyInsight = "Partizipialattribute verdichten – wie Nominalstil, nur mit Bezug auf ein Nomen.",
                    microExampleDe = "Die bereits validierten Messwerte liegen vor.",
                    microExampleGloss = "The already validated measurement values are available.",
                    commonTrap = "Partizip mit Adjektivendung deklinieren: ‚die beschlossenen Maßnahmen‘.",
                    checkpoint = SlideCheckpoint(
                        prompt = "Welches Satzpaar unterscheidet Vorgang und Zustand korrekt?",
                        options = listOf(
                            "Der Bericht ist erstellt. / Der Bericht wird erstellt.",
                            "Der Bericht wird erstellt. / Der Bericht ist erstellt.",
                            "Der Bericht wird erstellt. / Der Bericht wird fertig."
                        ),
                        correctIndex = 1,
                        feedback = "‚werden + Partizip II‘ nennt den Vorgang (etwas passiert gerade), ‚sein + Partizip II‘ den Zustand als Ergebnis. Satz 1 dreht die Reihenfolge um, Satz 3 verwechselt werden und sein.",
                    )
                )
            )
        ),
        VisualLessonModule(
            id = "mod_adjektiv",
            pillar = C1Pillar.SATZGEFUEGE,
            title = "Adjektivdeklination: stark, schwach, gemischt",
            germanSubtitle = "Welche Endung? Es entscheidet der Artikel vor dem Nomen",
            estimatedMinutes = 6,
            keyVisualDiagram = VisualDiagramType.NOMINAL_TRANSFORM_FLOW,
            slides = listOf(
                VisualSlide(
                    id = "sl_adj_1",
                    pillar = C1Pillar.SATZGEFUEGE,
                    slideIndex = 1,
                    totalSlides = 2,
                    headline = "Nach bestimmtem Artikel: die schwache Endung",
                    subheadline = "Der Artikel zeigt schon Kasus – das Adjektiv braucht nur -e / -en",
                    diagramType = VisualDiagramType.NOMINAL_TRANSFORM_FLOW,
                    formulaBefore = "das neue Konzept → Ich sehe das neue Konzept.",
                    formulaAfter = "mit dem neuen Konzept · für die neue Kollegin",
                    highlightRule = "der/die/das → Adjektiv: -e (Nom/Akk Sg) · -en (sonst)",
                    keyInsight = "Schwach heißt: Der Artikel trägt die Kasusinformation, das Adjektiv darf bescheiden bleiben.",
                    microExampleDe = "Die ausführliche Analyse überzeugt; wir arbeiten mit der ausführlichen Analyse weiter.",
                    microExampleGloss = "The detailed analysis convinces; we continue working with the detailed analysis.",
                    commonTrap = "Nach „dem“ nie die starke Endung anhängen: ‚mit dem neuen Konzept‘ bleibt schwach dekliniert."
                ),
                VisualSlide(
                    id = "sl_adj_2",
                    pillar = C1Pillar.SATZGEFUEGE,
                    slideIndex = 2,
                    totalSlides = 2,
                    headline = "Ohne Artikel: stark – und im Gemisch: genau hinsehen",
                    subheadline = "Ohne Artikel übernimmt das Adjektiv die Endung; nach ein/kein/possessiv wird gemischt",
                    diagramType = VisualDiagramType.NOMINAL_TRANSFORM_FLOW,
                    formulaBefore = "Frische Daten liegen vor. · ein frisches Datum",
                    formulaAfter = "mit frischen Daten · keins der frischen Daten",
                    highlightRule = "ohne Artikel → starke Endung · nach ein/kein → gemischt",
                    keyInsight = "Gemischt heißt: Der unbestimmte Artikel verrät den Kasus nicht vollständig, deshalb greift das Adjektiv ein.",
                    microExampleDe = "Reine Daten brauchen keine mühsame Nachbereitung; ein reines Protokoll genügt.",
                    microExampleGloss = "Clean data need no tedious follow-up; a clean log suffices.",
                    commonTrap = "Plural ohne Artikel ist stark: ‚frische Daten‘ – nicht ‚frischen Daten‘ im Nominativ.",
                    checkpoint = SlideCheckpoint(
                        prompt = "Welche Form ist korrekt?",
                        options = listOf(
                            "Wir analysieren verlässliche Daten mit einem zuverlässigen Verfahren.",
                            "Wir analysieren verlässliches Daten mit einem zuverlässiges Verfahren.",
                            "Wir analysieren verlässliche Daten mit einem zuverlässiges Verfahren."
                        ),
                        correctIndex = 0,
                        feedback = "Akkusativ Plural ohne Artikel → starke Endung ‚verlässliche Daten‘; ‚mit einem … Verfahren‘ ist gemischt (Dativ nach ‚einem‘) → schwach ‚zuverlässigen Verfahren‘. Die anderen Optionen mischen die Paradigmen.",
                    )
                )
            )
        ),
        VisualLessonModule(
            id = "mod_verben_praepositionen",
            pillar = C1Pillar.SATZGEFUEGE,
            title = "Verben mit Präpositionen",
            germanSubtitle = "Verb, Präposition und Kasus als feste Verbindung lernen",
            estimatedMinutes = 6,
            keyVisualDiagram = VisualDiagramType.NOMINAL_TRANSFORM_FLOW,
            slides = listOf(
                VisualSlide(
                    id = "sl_vp_1",
                    pillar = C1Pillar.SATZGEFUEGE,
                    slideIndex = 1,
                    totalSlides = 3,
                    headline = "Die Präposition gehört zum Verb",
                    subheadline = "Lerne die Verbindung samt Kasus, nicht das Verb allein",
                    diagramType = VisualDiagramType.NOMINAL_TRANSFORM_FLOW,
                    formulaBefore = "sich konzentrieren + auf + Akkusativ",
                    formulaAfter = "Sie konzentriert sich auf die Auswertung.",
                    highlightRule = "sich auf etwas konzentrieren · an etwas arbeiten · von etwas abhängen",
                    keyInsight = "Die Verb-Präposition-Verbindung legt häufig fest, welcher Kasus folgt.",
                    microExampleDe = "Das Team arbeitet an einer tragfähigen Lösung.",
                    microExampleGloss = "The team is working on a viable solution.",
                    commonTrap = "Nicht „an eine Lösung arbeiten“: arbeiten an + Dativ.",
                    checkpoint = SlideCheckpoint(
                        prompt = "Welche Ergänzung ist richtig?",
                        options = listOf(
                            "Wir konzentrieren uns auf die entscheidende Frage.",
                            "Wir konzentrieren uns auf der entscheidenden Frage.",
                            "Wir konzentrieren uns an die entscheidende Frage."
                        ),
                        correctIndex = 0,
                        feedback = "sich konzentrieren auf verlangt hier den Akkusativ: auf die Frage."
                    )
                ),
                VisualSlide(
                    id = "sl_vp_2",
                    pillar = C1Pillar.SATZGEFUEGE,
                    slideIndex = 2,
                    totalSlides = 3,
                    headline = "Sache oder Person? Fragewort passend bilden",
                    subheadline = "wo(r)+Präposition fragt nach Sachen; bei Personen steht die Präposition vor dem Fragewort",
                    diagramType = VisualDiagramType.NOMINAL_TRANSFORM_FLOW,
                    formulaBefore = "auf die Entscheidung warten → Worauf wartest du?",
                    formulaAfter = "auf den Kollegen warten → Auf wen wartest du?",
                    highlightRule = "Sache: worauf / darauf · Person: auf wen / auf ihn",
                    keyInsight = "da(r)+Präposition nimmt eine Sache wieder auf; Personen werden nicht mit „darauf“ ersetzt.",
                    microExampleDe = "Worauf stützt sich die Prognose? – Sie stützt sich auf aktuelle Daten.",
                    microExampleGloss = "What is the forecast based on? – It is based on current data.",
                    commonTrap = "Vor Vokal steht oft ein r: worauf, darauf, worüber, darüber.",
                    checkpoint = SlideCheckpoint(
                        prompt = "Wie fragst du nach der Person in „Sie wartet auf den Referenten“?",
                        options = listOf(
                            "Worauf wartet sie?",
                            "Auf wen wartet sie?",
                            "Worüber wartet sie?"
                        ),
                        correctIndex = 1,
                        feedback = "Bei Personen bleibt die Präposition vor dem Fragewort: auf wen."
                    )
                ),
                VisualSlide(
                    id = "sl_vp_3",
                    pillar = C1Pillar.SATZGEFUEGE,
                    slideIndex = 3,
                    totalSlides = 3,
                    headline = "In Argumenten sicher verwenden",
                    subheadline = "Verbindung, Kasus und Satzklammer gemeinsam prüfen",
                    diagramType = VisualDiagramType.NOMINAL_TRANSFORM_FLOW,
                    formulaBefore = "von Daten ausgehen · für einen Vorschlag plädieren",
                    formulaAfter = "Davon ausgehend plädiert sie für einen gestuften Versuch.",
                    highlightRule = "Verb + Präposition + Kasus bleibt auch im Nebensatz erhalten",
                    keyInsight = "In C1-Argumentationen machen präzise Rektion und passende Wiederaufnahme die Begründung klar.",
                    microExampleDe = "Obwohl der Entwurf auf älteren Zahlen beruht, hält das Gremium an ihm fest.",
                    microExampleGloss = "Although the draft is based on older figures, the committee stands by it.",
                    commonTrap = "„beruhen auf“ verlangt Dativ (auf älteren Zahlen), nicht Akkusativ; „an etwas festhalten“ verlangt ebenfalls Dativ (an ihm).",
                    checkpoint = SlideCheckpoint(
                        prompt = "Welche Fassung ist standardsprachlich korrekt?",
                        options = listOf(
                            "Obwohl der Entwurf auf älteren Zahlen beruht, hält das Gremium an ihm fest.",
                            "Obwohl der Entwurf auf älteren Zahlen beruht, hält das Gremium an ihn fest.",
                            "Obwohl der Entwurf auf älteren Zahlen beruht, hält das Gremium an dem fest."
                        ),
                        correctIndex = 0,
                        feedback = "an etwas festhalten verlangt den Dativ: an ihm."
                    )
                )
            )
        )
    )
}
