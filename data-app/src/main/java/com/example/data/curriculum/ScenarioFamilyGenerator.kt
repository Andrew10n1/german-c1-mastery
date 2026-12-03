package com.example.data.curriculum

import com.example.domain.engine.ContentTrustGate
import com.example.domain.model.AuthenticListeningMission
import com.example.domain.model.C1Pillar
import com.example.domain.model.C1QuizItem
import com.example.domain.model.ContextTrack
import com.example.domain.model.PersonalizedExercise
import com.example.domain.model.ScenarioFamily
import com.example.domain.model.VisualSceneType

/**
 * Generates ScenarioFamilies and PersonalizedExercises from AuthenticListeningMissions
 * Feeds the adaptive loop: exercises → IRT probes → remediation → retrieval
 */
object ScenarioFamilyGenerator {

    private val DOMAIN_TEMPLATES = mapOf(
        ContextTrack.GENERAL to DomainTemplate(
            contextTrack = ContextTrack.GENERAL,
            visualTheme = VisualSceneType.MULTI_SPEAKER_TABLE,
            situationTypes = listOf("Talkshow-Diskussion", "Bürgerversammlung", "Wahlkampf-Statement", "Experten-Interview"),
            defaultPillars = listOf(C1Pillar.RHETORIK, C1Pillar.KONJUNKTIV, C1Pillar.NOMINALISIERUNG)
        ),
        ContextTrack.ENGINEERING to DomainTemplate(
            contextTrack = ContextTrack.ENGINEERING,
            visualTheme = VisualSceneType.POWERTRAIN_SIGNAL_FLOW,
            situationTypes = listOf("Entwicklungsreview", "8D-Taskforce", "Lieferanten-Audit", "Safety-Review (ISO 26262)"),
            defaultPillars = listOf(C1Pillar.NOMEN_VERB, C1Pillar.SATZGEFUEGE, C1Pillar.NOMINALISIERUNG)
        ),
        ContextTrack.COACHING to DomainTemplate(
            contextTrack = ContextTrack.COACHING,
            visualTheme = VisualSceneType.FUNINO_PITCH_SPLIT,
            situationTypes = listOf("Trainerteam-Taktikbesprechung", "DFB-Lizenz-Prüfung", "Elterngespräch", "Umschalt-Training"),
            defaultPillars = listOf(C1Pillar.SATZGEFUEGE, C1Pillar.MODALPARTIKELN, C1Pillar.RHETORIK)
        ),
        ContextTrack.SOCIAL to DomainTemplate(
            contextTrack = ContextTrack.SOCIAL,
            visualTheme = VisualSceneType.RECEIPT_REGISTER_MORPH,
            situationTypes = listOf("Nachbarschaftsstreit", "Behördengang", "Vereinsvorstand", "Kantinenrunde"),
            defaultPillars = listOf(C1Pillar.MODALPARTIKELN, C1Pillar.KONJUNKTIV, C1Pillar.NOMEN_VERB)
        )
    )

    data class DomainTemplate(
        val contextTrack: ContextTrack,
        val visualTheme: VisualSceneType,
        val situationTypes: List<String>,
        val defaultPillars: List<C1Pillar>
    )

    /**
     * Generates 1-2 ScenarioFamilies per mission, each with 3-4 exercises
     */
    fun generateFromMission(mission: AuthenticListeningMission): List<ScenarioFamily> {
        // Never derive learner-facing content from a mission that did not pass
        // the same provenance gate used by the daily-session source selector.
        if (ContentTrustGate.gate(emptyList(), listOf(mission)).passedListening.isEmpty()) {
            return emptyList()
        }
        val template = DOMAIN_TEMPLATES[mission.contextTrack] ?: DOMAIN_TEMPLATES[ContextTrack.GENERAL]!!
        val baseId = mission.id.replace("auth_", "fam_gen_")
        val families = mutableListOf<ScenarioFamily>()

        // A comprehension exercise may use only an actual publisher transcript.
        // AI_GENERATED, UNKNOWN and NONE never become reading/listening text.
        if (hasPublisherTranscriptAndGroundedTargets(mission)) {
            families += ScenarioFamily(
                id = "${baseId}_comprehension",
                title = "${mission.title} – Originaltranskript verstehen",
                priorityRank = 10,
                targetWeakness = "Listening comprehension and source-based interpretation",
                environment = mission.contextTrack.titleDe,
                visualTheme = template.visualTheme,
                description = "Verständnisarbeit am veröffentlichten Transkript von ${mission.sourceName}; das Transkript wird nicht ergänzt oder nacherzählt."
            )
        }
        families += ScenarioFamily(
            id = "${baseId}_production",
            title = "${mission.title} – Mündliche & Schriftliche Produktion",
            priorityRank = 11,
            targetWeakness = "Speaking and writing transfer from an authentic listening source",
            environment = mission.contextTrack.titleDe,
            visualTheme = template.visualTheme,
            description = "Eigenständige Sprech- und Schreibpraxis zum Thema der verifizierten Quelle. Antworten und Beispiele sind Lernübungen, keine Aussagen des Originalbeitrags."
        )
        return families
    }

    private fun hasPublisherTranscriptAndGroundedTargets(mission: AuthenticListeningMission): Boolean {
        if (mission.transcriptOrigin != "PUBLISHER") return false
        if (mission.transcriptDe.trim().split(Regex("\\s+")).count { it.isNotBlank() } < 80) return false
        if (sourceGroundedProbes(mission).isEmpty()) return false
        return collocationsPresentInTranscript(mission).size >= 2
    }

    private fun normalizedSourceText(text: String): String =
        " " + text.lowercase()
            .replace(Regex("[^\\p{L}\\p{M}\\p{N}]+"), " ").trim() + " "

    /**
     * A quiz item is source-grounded only when its context snippet is a
     * substantial verbatim span of the publisher transcript. Generic prompts
     * about "the current episode" do not establish that the answer is present.
     */
    private fun sourceGroundedProbes(mission: AuthenticListeningMission): List<C1QuizItem> {
        val transcript = normalizedSourceText(mission.transcriptDe)
        return mission.comprehensionProbes.filter { probe ->
            val snippet = normalizedSourceText(probe.contextSnippet)
            snippet.trim().length >= 24 && transcript.contains(snippet)
        }
    }

    private fun collocationsPresentInTranscript(mission: AuthenticListeningMission): List<String> {
        val source = normalizedSourceText(mission.transcriptDe)
        return mission.keyCollocationsToCatch.filter { raw ->
            val term = normalizedSourceText(raw)
            term.trim().length > 2 && source.contains(term)
        }.distinct()
    }

    /**
     * Generates PersonalizedExercises from a mission for a given family
     */
    fun generateExercisesForFamily(
        mission: AuthenticListeningMission,
        family: ScenarioFamily,
        template: DomainTemplate
    ): List<PersonalizedExercise> {
        if (ContentTrustGate.gate(emptyList(), listOf(mission)).passedListening.isEmpty()) return emptyList()
        return when {
            family.id.endsWith("_comprehension") && hasPublisherTranscriptAndGroundedTargets(mission) ->
                generateComprehensionExercises(mission, family, template)
            family.id.endsWith("_production") ->
                generateProductionExercises(mission, family)
            else -> emptyList()
        }
    }

    private fun generateComprehensionExercises(
        mission: AuthenticListeningMission,
        family: ScenarioFamily,
        template: DomainTemplate
    ): List<PersonalizedExercise> {
        // The text is copied verbatim from the provider field and is never
        // split into invented speakers or rewritten as a fictional reading.
        val sourceTerms = collocationsPresentInTranscript(mission)
        if (!hasPublisherTranscriptAndGroundedTargets(mission)) return emptyList()
        val probes = sourceGroundedProbes(mission).map { probe ->
            com.example.domain.model.ComprehensionProbe(
                type = "COMPREHENSION",
                question = probe.promptDe,
                options = probe.options,
                correctIndex = probe.correctIndex,
                acceptableInterpretations = listOf(probe.explanationDe)
            )
        }
        if (probes.isEmpty()) return emptyList()
        val exercise = PersonalizedExercise(
            id = "${family.id}_publisher_transcript",
            scenarioFamilyId = family.id,
            title = "Originaltranskript: Kernaussagen & Haltung",
            skill = "LISTENING_COMPREHENSION",
            subskill = "Aussagen, Belege und Sprecherhaltung im veröffentlichten Transkript erschließen",
            context = mission.contextTrack.id,
            subRegister = "Veröffentlichtes Transkript · ${mission.sourceName}",
            difficulty = mission.difficulty,
            visualSceneType = template.visualTheme,
            learningObjective = "Den Inhalt des echten Beitrags anhand des Anbietertranskripts prüfen und eigenständig zusammenfassen.",
            germanInput = "Höre zuerst das Originalaudio ohne Transkript. Öffne den Text erst nach deinem Hörversuch. Der folgende Wortlaut stammt unverändert aus dem als PUBLISHER gekennzeichneten Transkript.",
            audioRequirements = com.example.domain.model.AudioDeliverySpec(
                deliveryStyle = "Originalaudio des Publishers; Transkript erst nach dem Hörversuch",
                speakerCount = mission.speakerCount.coerceAtLeast(1),
                regionalVariety = mission.voiceVariety,
                ttsDisclosure = "Originalaudio und Anbietertranskript. Keine erfundenen Sprecher oder synthetische Abschrift.",
                nativeAudioAsset = ""
            ),
            speakers = emptyList(),
            transcriptTurns = emptyList(),
            transcript = mission.transcriptDe,
            connectedSpeechReductions = extractReductions(mission.transcriptDe),
            vocabulary = sourceTerms,
            usefulExpressions = sourceTerms.map { "„$it“ – im veröffentlichten Transkript auffindbar" },
            grammarPatterns = emptyList(),
            comprehensionTasks = probes,
            speakingTask = mission.speakingReactionPromptDe,
            interactionTask = "Gib die zentrale Aussage wieder und trenne ausdrücklich zwischen belegter Information und deiner eigenen Schlussfolgerung.",
            expectedResponseCharacteristics = listOf(
                "Die Hauptaussage ohne zusätzliche Behauptungen wiedergeben",
                "Mindestens zwei konkrete Informationen aus dem Beitrag nennen",
                "Quellenangaben und eigene Bewertung sprachlich unterscheiden"
            ),
            understandableBaseline = com.example.domain.model.UnderstandableBaseline(
                userPhrase = "Der Beitrag sagt, dass …",
                verdict = "Verständlich; die Zusammenfassung braucht konkrete Belege und eine klare Trennung zwischen Quelle und eigener Position."
            ),
            acceptableAlternatives = listOf(
                com.example.domain.model.RegisterAlternative(
                    "Präzise Quellenwiedergabe",
                    "Laut dem Beitrag …; als Beleg wird … genannt. Daraus lässt sich ableiten, dass …"
                ),
                com.example.domain.model.RegisterAlternative(
                    "Abgewogene Einordnung",
                    "Zwar spricht … für …, allerdings bleibt offen, ob …"
                )
            ),
            errorClassifications = listOf(
                "LISTENING_COMPREHENSION: Hauptaussage oder Beleg verwechselt",
                "SOURCE_ATTRIBUTION: Aussage der Quelle und eigene Schlussfolgerung vermischt",
                "PRECISION: Aussage ohne ausreichenden Beleg verallgemeinert"
            ),
            correctionGuidance = "Vergleiche deine Notizen mit dem Anbietertranskript. Markiere nur Informationen, die tatsächlich im Beitrag stehen. Formuliere anschließend eine präzisere Zusammenfassung.",
            transferTask = "Höre einen weiteren Beitrag desselben Publishers. Notiere Hauptaussage, zwei Belege und einen offenen Punkt, bevor du ein Transkript öffnest.",
            delayedRetrievalTarget = "Abruf-Anker: „Laut dem Beitrag …; belegt wird dies durch …; offen bleibt …“",
            reviewSchedule = "10 Min. → 1 Tag → 3 Tage → 7 Tage → 21 Tage"
        )
        return listOf(exercise)
    }

    private fun generateProductionExercises(
        mission: AuthenticListeningMission,
        family: ScenarioFamily
    ): List<PersonalizedExercise> {
        val exercises = mutableListOf<PersonalizedExercise>()

        // Exercise 1: Goethe Speaking T1 Transfer
        exercises.add(buildSpeakingT1Exercise(mission, family))

        // Exercise 2: Goethe Writing T1 Transfer
        exercises.add(buildWritingT1Exercise(mission, family))

        // Exercise 3: Goethe Speaking T2 Transfer (if context allows)
        if (mission.contextTrack != ContextTrack.SOCIAL) {
            exercises.add(buildSpeakingT2Exercise(mission, family))
        }

        return exercises
    }

    private fun buildSpeakingT1Exercise(
        mission: AuthenticListeningMission,
        family: ScenarioFamily
    ): PersonalizedExercise = PersonalizedExercise(
            id = "${family.id}_ex01_speaking_t1",
            scenarioFamilyId = family.id,
            title = "Goethe Sprechen T1: Monolog aus Gehörtem entwickeln",
            skill = "SPONTANEOUS_SPEAKING",
            subskill = "3-Minuten-Vortrag mit C1-Struktur aus Audio-Input generieren",
            context = mission.contextTrack.id,
            subRegister = "Goethe-Prüfungssimulation – Monolog",
            difficulty = "C1",
            visualSceneType = VisualSceneType.MULTI_SPEAKER_TABLE,
            learningObjective = "Gehörtes Thema in eigene Angesichts-Einleitung + These + Argumente + Konzession + Fazit überführen",
            germanInput = mission.speakingReactionPromptDe,
            audioRequirements = com.example.domain.model.AudioDeliverySpec(
                deliveryStyle = "Selbstproduktion (kein Input-Audio)",
                speakerCount = 1,
                regionalVariety = "Standarddeutsch, Prüfungssituation",
                ttsDisclosure = "Eigene Aufnahme → ASR → WritingDiagnostic",
                nativeAudioAsset = ""
            ),
            speakers = listOf(),
            transcriptTurns = listOf(),
            transcript = "",
            connectedSpeechReductions = emptyList(),
            vocabulary = mission.keyCollocationsToCatch,
            usefulExpressions = listOf(
                "Angesichts [Thema] lässt sich [These] nicht von der Hand weisen.",
                "Zwar [Gegenpunkt], allerdings [Hauptargument].",
                "Infolge [Ursache] [Folge]. / Zwecks [Ziel] [Maßnahme].",
                "Unter dem Strich überwiegt [Fazit]."
            ),
            grammarPatterns = listOf(
                "Angesichts + Genitiv (Themenaufriß)",
                "Konjunktiv II für Empfehlungen (Wäre es nicht sinnvoll… / böte sich an…)",
                "Konzessivklammer: Zwar … allerdings / Insofern … als",
                "Je-Desto-Konstruktion für Proportionalität"
            ),
            comprehensionTasks = emptyList(),
            speakingTask = mission.speakingReactionPromptDe,
            interactionTask = "Prüfer-Nachfrage simulieren: Wählen Sie eine followUpQuestion aus dem Goethe-Szenario. Antworten Sie spontan (Konj. II, nominalisiert).",
            expectedResponseCharacteristics = listOf(
                "Struktur: Angesichts-Einleitung → These → 2 Argumente (nominalisiert) → Konzession → Entgegnung → Fazit",
                "Mind. 4 der Ziel-Kollokationen aktiv eingebaut",
                "Konjunktiv I bei Quellen, Konjunktiv II bei eigener Position",
                "Satzklammer stabil (V2), keine englischen Lehnübersetzungen"
            ),
            understandableBaseline = com.example.domain.model.UnderstandableBaseline(
                userPhrase = "Ich finde, man sollte [Thema] machen, weil [Grund]. Aber manche sagen [Gegenargument]. Ich denke aber [Eigene Meinung].",
                verdict = "Verständlich, aber B2: ‚ich finde/man sollte/weil/aber/ich denke‘ – keine C1-Strukturen"
            ),
            acceptableAlternatives = listOf(
                com.example.domain.model.RegisterAlternative("C1-Ziel (Goethe T1)", mission.speakingReactionPromptDe),
                com.example.domain.model.RegisterAlternative("C1.1", "Angesichts [Thema] lässt sich [These] nicht von der Hand weisen. Zwar [Gegenargument], allerdings [Hauptargument]. Infolge [Ursache] [Folge]. Unter dem Strich überwiegt [Fazit].")
            ),
            errorClassifications = listOf(
                "SENTENCE_FORMULATION: Angesichts-Einleitung fehlt, These unklar",
                "VOCABULARY: Ziel-Kollokationen nicht abgerufen (Rechnung tragen, in Einklang bringen, auf den Prüfstand stellen)",
                "GRAMMAR_UNDER_PRESSURE: Konjunktiv I/II verwechselt, V2-Verstöße",
                "KOHÄRENZ: Keine Je-Desto, keine nominalisierten Kausalketten"
            ),
            correctionGuidance = "1. Struktur-Skeleton auswendig: Angesichts → These → Arg1/2 → Zwar/Allerdings → Fazit. 2. 4 Kollokationen pro Thema vorbereiten (Anki). 3. Täglich 1 Thema: 3 Min sprechen → ASR → WritingDiagnostic → Upgraded Version shadowing. 4. Wöchentlich: Prüfer-Simulation mit Follow-ups.",
            transferTask = "Wenden Sie dieselbe Struktur auf ein neues Thema an (Tagesschau 100s vom Vortag). Keine Vorbereitung – cold start.",
            delayedRetrievalTarget = "Abruf-Anker: ‚Angesichts [X] lässt sich [Y] nicht von der Hand weisen. Zwar [Z] – allerdings [A]. Infolge [B] [C]. Unter dem Strich [D].‘",
            reviewSchedule = "10 Min. → 1 Tag → 3 Tage → 7 Tage → 21 Tage"
        )

    private fun buildWritingT1Exercise(
        mission: AuthenticListeningMission,
        family: ScenarioFamily
    ): PersonalizedExercise = PersonalizedExercise(
            id = "${family.id}_ex02_writing_t1",
            scenarioFamilyId = family.id,
            title = "Goethe Schreiben T1: Leserbrief/Stellungnahme aus Gehörtem",
            skill = "WRITING",
            subskill = "180-Wörter-Text mit C1-Struktur aus Audio-Input schreiben",
            context = mission.contextTrack.id,
            subRegister = "Goethe-Prüfungssimulation – Schreiben T1",
            difficulty = "C1",
            visualSceneType = VisualSceneType.MULTI_SPEAKER_TABLE,
            learningObjective = mission.writingTransferPromptDe,
            germanInput = mission.writingTransferPromptDe,
            audioRequirements = com.example.domain.model.AudioDeliverySpec(
                deliveryStyle = "Schriftliche Produktion (kein Audio)",
                speakerCount = 1,
                regionalVariety = "Standarddeutsch, formell",
                ttsDisclosure = "Eigener Text → WritingDiagnostic Engine",
                nativeAudioAsset = ""
            ),
            speakers = listOf(),
            transcriptTurns = listOf(),
            transcript = "",
            connectedSpeechReductions = emptyList(),
            vocabulary = mission.keyCollocationsToCatch,
            usefulExpressions = listOf(
                "Angesichts [Thema] lässt sich [These] nicht von der Hand weisen.",
                "Zwar [Gegenpunkt], allerdings [Hauptargument].",
                "Infolge [Ursache] [Folge]. / Zwecks [Ziel] [Maßnahme].",
                "Rechnung tragen [Dativ].",
                "Unter dem Strich überwiegt [Fazit]."
            ),
            grammarPatterns = listOf(
                "Nominalstil durchgängig (keine ‚weil/da‘-Sätze, sondern ‚infolge/angesichts/zwecks/mangels + Genitiv‘)",
                "Konjunktiv I bei Quellenangaben (laut Studie sei… / wie es hieß…) ",
                "Konjunktiv II für eigene Position (würde empfehlen / böte sich an / überwiege)",
                "Konzessivklammer: Zwar … allerdings / Insofern … als",
                "Je-Desto für Proportionalität"
            ),
            comprehensionTasks = emptyList(),
            speakingTask = "Lesen Sie Ihren fertigen Text laut vor (Shadowing für Sprechen T1).",
            interactionTask = "Peer-Review: Tauschen Sie mit Partner. Nutzen Sie WritingDiagnostic-Checkliste: Angesichts? Zwar/Allerdings? 4 Kollokationen? Konj. I/II korrekt? Je-Desto?",
            expectedResponseCharacteristics = listOf(
                "180-220 Wörter, formeller Register",
                "Angesichts-Einleitung im ersten Satz",
                "Mind. 4 Ziel-Kollokationen (Rechnung tragen, in Einklang bringen, auf den Prüfstand stellen, zwecks, infolge, ungeachtet)",
                "Korrekte Konjunktiv I/II Verteilung",
                "Mind. 1 Je-Desto, 1 nominalisierte Kausalkette (infolge/zwecks/mangels)",
                "Keine B2-Fallen (ich denke, meiner Meinung nach, weil, man sollte)"
            ),
            understandableBaseline = com.example.domain.model.UnderstandableBaseline(
                userPhrase = "Sehr geehrte Damen und Herren, ich schreibe Ihnen wegen [Thema]. Meiner Meinung nach ist [These] richtig, weil [Grund]. Manche sagen [Gegenargument], aber ich finde [Eigene Meinung]. Mit freundlichen Grüßen",
                verdict = "B2-Niveau: ‚meiner Meinung nach/weil/aber/ich finde‘ – keine C1-Strukturen, keine Kollokationen"
            ),
            acceptableAlternatives = listOf(
                com.example.domain.model.RegisterAlternative("C1-Ziel (Goethe T1)", mission.speakingReactionPromptDe),
                com.example.domain.model.RegisterAlternative("C1.1", "Angesichts [Thema] lässt sich [These] nicht von der Hand weisen. Zwar [Gegenargument], allerdings [Hauptargument]. Infolge [Ursache] [Folge]. Rechnung zu tragen ist [Aspekt]. Unter dem Strich überwiegt [Fazit].")
            ),
            errorClassifications = listOf(
                "VOCABULARY: Ziel-Kollokationen fehlen (Rechnung tragen, in Einklang bringen, auf den Prüfstand stellen)",
                "GRAMMAR_UNDER_PRESSURE: Konjunktiv I bei Quellen fehlt, Konjunktiv II bei eigener Position fehlt",
                "SENTENCE_FORMULATION: ‚weil/da‘ statt nominalisierter Kausalketten",
                "KOHÄRENZ: Keine Konzessionsklammer, keine Je-Desto, Struktur linear statt pyramidal"
            ),
            correctionGuidance = "1. WritingDiagnostic auf eigenen Text laufen lassen → 2. Jede Transformation (Original→Optimiert) 3x nachschreiben → 3. Upgraded Version als Muster für nächstes Thema speichern → 4. Nächstes Thema cold-start schreiben → 5. Vergleichen: Welche Archetypes wiederholen sich?",
            transferTask = "Schreiben Sie zu einem Tagesschau-Thema vom Vortag einen Leserbrief (180 Wörter). Zeitlimit: 25 Min. Danach WritingDiagnostic.",
            delayedRetrievalTarget = "Abruf-Anker: ‚Angesichts [X] lässt sich [Y] nicht von der Hand weisen. Zwar [Z] – allerdings [A]. Infolge [B] [C]. Rechnung tragen [D]. Unter dem Strich [E].‘",
            reviewSchedule = "10 Min. → 1 Tag → 3 Tage → 7 Tage → 21 Tage"
        )

    private fun buildSpeakingT2Exercise(
        mission: AuthenticListeningMission,
        family: ScenarioFamily
    ): PersonalizedExercise = PersonalizedExercise(
                id = "${family.id}_ex03_speaking_t2",
                scenarioFamilyId = family.id,
                title = "Goethe Sprechen T2: Verhandlung aus Gehörtem",
                skill = "SPONTANEOUS_SPEAKING",
                subskill = "Kompromiss-Verhandlung mit Prüfungssimulation",
                context = mission.contextTrack.id,
                subRegister = "Goethe-Prüfungssimulation – Verhandlung",
                difficulty = "C1",
                visualSceneType = VisualSceneType.MULTI_SPEAKER_TABLE,
                learningObjective = "Gehörtes Konfliktpotenzial in Verhandlungssituation überführen (Konj. II, nominalisiert, diplomatisch)",
                germanInput = "Verhandeln Sie basierend auf dem Gehörten: Sie vertreten Position A, Prüfer Position B. Finden Sie Kompromiss.",
                audioRequirements = com.example.domain.model.AudioDeliverySpec(
                    deliveryStyle = "Rollenspiel (2 Personen)",
                    speakerCount = 2,
                    regionalVariety = "Standarddeutsch, formell",
                    ttsDisclosure = "Eigene Produktion → ASR → WritingDiagnostic",
                    nativeAudioAsset = ""
                ),
                speakers = listOf(
                    com.example.domain.model.SpeakerPersona("Sie", "Verhandlungspartner/in", "Sachlich, lösungsorientiert", "Standarddeutsch"),
                    com.example.domain.model.SpeakerPersona("Prüfer", "Gegenüber", "Kritisch, fordernd", "Standarddeutsch")
                ),
                transcriptTurns = listOf(),
                transcript = "",
                connectedSpeechReductions = emptyList(),
                vocabulary = listOf(
                    "Angesichts der aktuellen Datenlage…",
                    "Wäre es denkbar, dass…",
                    "Zwar … allerdings …",
                    "Unter der Voraussetzung, dass…",
                    "in Einklang bringen mit…",
                    "Rechnung tragen den Interessen beider Seiten"
                ),
                usefulExpressions = listOf(
                    "Angesichts [Fakten] bitte ich um [Anliegen].",
                    "Zwar verstehe ich [Gegenposition], allerdings [Eigene Position].",
                    "Wäre es nicht sinnvoll, [Kompromiss] vorzuschlagen?",
                    "Unter der Voraussetzung, dass [Bedingung], könnte ich [Zugeständnis] machen."
                ),
                grammarPatterns = listOf(
                    "Konjunktiv II für Vorschläge/Kompromisse (Wäre es denkbar / böte sich an / könnte man)",
                    "Konzessivklammer für diplomatische Validierung (Zwar… allerdings)",
                    "Bedingungskonstruktionen: Unter der Voraussetzung, dass / Falls / Sofern + Konjunktiv II",
                    "Nominalisierte Interessenausgleiche: in Einklang bringen / Rechnung tragen"
                ),
                comprehensionTasks = emptyList(),
                speakingTask = "Führen Sie die Verhandlung (5 Min). Starten Sie mit: ‚Angesichts der aktuellen Situation…‘",
                interactionTask = "Prüfer unterbricht: ‚Das geht so nicht.‘ Antworten Sie: ‚Zwar [Validierung], allerdings [Beharren auf Kernpunkt]. Wäre [Alternative] denkbar?‘",
                expectedResponseCharacteristics = listOf(
                    "Einstieg: Angesichts + Faktenlage",
                    "Validierung der Gegenposition (Zwar…)",
                    "Eigene Position mit Konjunktiv II (Wäre es denkbar / böte sich an)",
                    "Konkretes Kompromissangebot mit Bedingung (Unter der Voraussetzung, dass…)",
                    "Abschluss: Nächste Schritte, Zeitrahmen"
                ),
                understandableBaseline = com.example.domain.model.UnderstandableBaseline(
                    userPhrase = "Ich möchte [X]. Aber Sie wollen [Y]. Können wir [Z] machen? Wenn nicht, dann [W].",
                    verdict = "B2: Linear, kein ‚Zwar…‘, kein Konjunktiv II, keine nominalisierten Interessen"
                ),
                acceptableAlternatives = listOf(
                    com.example.domain.model.RegisterAlternative("C1-Ziel", "Angesichts der aktuellen Produktivitätsdaten bitte ich um Rechnung tragen der Team-Präferenz. Zwar verstehe ich den Wunsch nach Präsenzkultur, allerdings zeigt die Erfahrung: Zwang erzeugt Widerstand. Wäre es denkbar, ein Pilotmodell zu starten: 1 fester Bürotag für Team-Sync, 4 freie Wahl, unter der Voraussetzung, dass die KPIs halten? Das brächte beide Seiten in Einklang. Lassen Sie uns in 3 Monaten evaluieren."),
                    com.example.domain.model.RegisterAlternative("C1.1", "Angesichts [Fakten] [Anliegen]. Zwar [Gegenposition], allerdings [Eigene Position]. Wäre [Kompromiss] denkbar? Unter der Voraussetzung, dass [Bedingung] [Zugeständnis]. Nächster Schritt: [Zeitrahmen].")
                ),
                errorClassifications = listOf(
                    "REGISTER: Kein ‚Zwar… allerdings‘, keine diplomatische Validierung",
                    "GRAMMAR_UNDER_PRESSURE: Konjunktiv II fehlt (Indikativ statt ‚Wäre es denkbar‘)",
                    "INTERACTION: Auf Unterbrechung nicht mit Konzession reagiert",
                    "KOHÄRENZ: Kein strukturierter Abschluss (Zeitrahmen, nächster Schritt)"
                ),
                correctionGuidance = "Verhandlungs-Skeleton auswendig: Angesichts → Zwar/Allerdings → Wäre es denkbar → Unter der Voraussetzung → Nächster Schritt. Täglich 1 Verhandlung (5 Min) mit Partner/ASR. WritingDiagnostic auf Transkript.",
                transferTask = "Nehmen Sie ein aktuelles Konflikt-Thema aus Ihrem Arbeitsalltag (Projektverzögerung, Ressourcenkonflikt, Terminverschiebung). Führen Sie dieselbe Verhandlung.",
                delayedRetrievalTarget = "Abruf-Anker: ‚Angesichts [Fakten] [Anliegen]. Zwar [Gegenposition] – allerdings [Eigene Position]. Wäre [Kompromiss] denkbar? Unter der Voraussetzung, dass [Bedingung] [Zugeständnis].‘",
                reviewSchedule = "10 Min. → 1 Tag → 4 Tage → 14 Tage"
            )


    private fun extractReductions(transcript: String): List<com.example.domain.model.SpeechReductionPair> {
        val reductions = mutableListOf<com.example.domain.model.SpeechReductionPair>()
        val patterns = mapOf(
            "sei " to "ist ",
            "habe " to "hat ",
            "würde " to "wird ",
            "könnte " to "kann ",
            "müsste " to "muss ",
            "solle " to "soll ",
            "wäre " to "ist ",
            "hätte " to "hat ",
            "gemacht " to "gemacht ",
            "gesagt " to "gesagt "
        )
        patterns.forEach { (spoken, standard) ->
            if (transcript.contains(spoken)) {
                reductions.add(com.example.domain.model.SpeechReductionPair(
                    spoken = spoken.trim(),
                    standard = standard.trim(),
                    note = "Konjunktiv I/II Form im schnellen Sprechen"
                ))
            }
        }
        // Common reductions
        if (transcript.contains("dass ")) reductions.add(com.example.domain.model.SpeechReductionPair("dass", "dass", "Konjunktion, oft unbetont"))
        if (transcript.contains("wie es ")) reductions.add(com.example.domain.model.SpeechReductionPair("wie es", "wie es", "Einleitung indirekte Rede"))
        return reductions.distinctBy { it.spoken }
    }

    /**
     * Batch-generate families and exercises for all missions
     */

    fun generateAllFamiliesAndExercises(
        missions: List<AuthenticListeningMission>,
        profile: com.example.data.resource.PersonalisationProfile = com.example.data.resource.PersonalisationProfile()
    ): Pair<List<ScenarioFamily>, List<PersonalizedExercise>> {
        val allFamilies = mutableListOf<ScenarioFamily>()
        val allExercises = mutableListOf<PersonalizedExercise>()

        // Fachgebiete (3 Dec 2026, Instinct): missions whose context track belongs to a
        // selected field generate first, weighted by field share. Stable sort, and an
        // empty profile keeps the input order, so neutral setups are unchanged.
        val orderedMissions = if (profile.isEmpty) missions else missions.sortedByDescending { mission ->
            com.example.data.resource.Fachgebiet.selected(profile.fieldIds)
                .filter { mission.contextTrack.id in it.contextTrackIds }
                .fold(0f) { acc, f -> acc + profile.fieldShare(f.id) }
        }

        orderedMissions.forEach { mission ->
            val families = generateFromMission(mission)
            allFamilies.addAll(families)
            families.forEach { family ->
                val template = DOMAIN_TEMPLATES[mission.contextTrack] ?: DOMAIN_TEMPLATES[ContextTrack.GENERAL]!!
                val exercises = generateExercisesForFamily(mission, family, template)
                allExercises.addAll(exercises)
            }
        }

        return allFamilies.distinctBy { it.id } to allExercises.distinctBy { it.id }
    }
}