package com.example.data.curriculum

import com.example.domain.model.AuthenticListeningMission
import com.example.domain.model.C1Pillar
import com.example.domain.model.C1QuizItem
import com.example.domain.model.C1VocabCard
import com.example.domain.model.ContextTrack
import com.example.domain.model.ErrorArchetype
import com.example.domain.model.PersonalizedExercise
import com.example.domain.model.ScenarioFamily
import com.example.domain.model.VisualDiagramType
import com.example.domain.model.VisualSceneType
import org.json.JSONArray
import org.json.JSONObject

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
        val template = DOMAIN_TEMPLATES[mission.contextTrack] ?: DOMAIN_TEMPLATES[ContextTrack.GENERAL]!!
        val baseId = mission.id.replace("auth_", "fam_gen_")

        return listOf(
            ScenarioFamily(
                id = "${baseId}_comprehension",
                title = "${mission.title} – Hörverstehen & Reaktion",
                priorityRank = 10,
                targetWeakness = "Authentic Listening Comprehension & Spontaneous Production",
                environment = mission.contextTrack.titleDe,
                visualTheme = template.visualTheme,
                description = "Basierend auf authentischem Audio: ${mission.sourceName}. Verstehen, Zusammenfassen, Reagieren."
            ),
            ScenarioFamily(
                id = "${baseId}_production",
                title = "${mission.title} – Mündliche & Schriftliche Produktion",
                priorityRank = 11,
                targetWeakness = "Goethe Speaking T1/T2 & Writing T1/T2 Transfer",
                environment = mission.contextTrack.titleDe,
                visualTheme = template.visualTheme,
                description = "Transfer der gehörten Strukturen in eigene Monologe, Verhandlungen und Texte."
            )
        )
    }

    /**
     * Generates PersonalizedExercises from a mission for a given family
     */
    fun generateExercisesForFamily(
        mission: AuthenticListeningMission,
        family: ScenarioFamily,
        template: DomainTemplate
    ): List<PersonalizedExercise> {
        return when {
            family.id.endsWith("_comprehension") -> generateComprehensionExercises(mission, family, template)
            family.id.endsWith("_production") -> generateProductionExercises(mission, family, template)
            else -> emptyList()
        }
    }

    private fun generateComprehensionExercises(
        mission: AuthenticListeningMission,
        family: ScenarioFamily,
        template: DomainTemplate
    ): List<PersonalizedExercise> {
        val exercises = mutableListOf<PersonalizedExercise>()
        val pillars = template.defaultPillars.shuffled()

        // Exercise 1: Detailed Listening Comprehension (C1.1)
        exercises.add(PersonalizedExercise(
            id = "${family.id}_ex01_detail",
            scenarioFamilyId = family.id,
            title = "Detailverstehen: Kerneinträge & Sprecherpositionen",
            skill = "NATURAL_LISTENING",
            subskill = "Spezifische Information aus schnellem Fachdiskurs extrahieren",
            context = mission.contextTrack.id,
            subRegister = "Authentisches ${mission.sourceName} – ${mission.spokenFeaturesNoteDe.take(60)}…",
            difficulty = mission.difficulty,
            visualSceneType = template.visualTheme,
            learningObjective = "3-4 Kernaussagen aus dem Audio identifizieren, Sprecherpositionen (Konjunktiv I) zuordnen",
            germanInput = mission.listeningMissionDe,
            audioRequirements = com.example.domain.model.AudioDeliverySpec(
                deliveryStyle = "Authentisches Originalaudio, ${mission.segmentEndSec - mission.segmentStartSec}s Ausschnitt",
                speakerCount = 2,
                regionalVariety = "Standarddeutsch + Fachjargon",
                ttsDisclosure = "Keine TTS – natives Audio aus ${mission.sourceName}",
                nativeAudioAsset = mission.audioUrl
            ),
            speakers = mission.transcriptDe.split("\n").take(3).mapIndexed { idx, line ->
                val parts = line.split(": ", limit = 2)
                com.example.domain.model.SpeakerPersona(
                    name = if (parts.size > 1) parts[0] else "Sprecher ${idx + 1}",
                    role = if (mission.contextTrack == ContextTrack.ENGINEERING) "Ingenieur/in" else "Experte/in",
                    personality = "Fachlich, schnell",
                    variety = "Standarddeutsch"
                )
            },
            transcriptTurns = mission.transcriptDe.split("\n").mapIndexed { idx, line ->
                val parts = line.split(": ", limit = 2)
                com.example.domain.model.TranscriptTurn(
                    speaker = if (parts.size > 1) parts[0] else "Sprecher ${idx + 1}",
                    line = if (parts.size > 1) parts[1] else line,
                    cue = if (idx == 0) "Eröffnung" else "Fortführung"
                )
            },
            transcript = mission.transcriptDe,
            connectedSpeechReductions = extractReductions(mission.transcriptDe),
            vocabulary = mission.keyCollocationsToCatch,
            usefulExpressions = mission.keyCollocationsToCatch.map { "„$it“ – im Originalkontext gehört" },
            grammarPatterns = listOf(
                "Konjunktiv I bei Quellenangaben (${mission.goetheExamPartTag})",
                "Nominalisierte Kausalketten (infolge, angesichts, zwecks + Genitiv)",
                "Partizipialattribute im Vorfeld (Partizip I/II)"
            ),
            comprehensionTasks = mission.comprehensionProbes.map { probe ->
                com.example.domain.model.ComprehensionProbe(
                    type = "COMPREHENSION",
                    question = probe.promptDe,
                    options = probe.options,
                    correctIndex = probe.correctIndex,
                    acceptableInterpretations = listOf(probe.explanationDe)
                )
            },
            speakingTask = mission.speakingReactionPromptDe,
            interactionTask = "Ein Folgesatz: Stellen Sie eine präzise Nachfrage zum Gehörten (Konjunktiv II höflich).",
            expectedResponseCharacteristics = listOf(
                "Kernaussagen korrekt wiedergeben (Indikativ für Fakten, Konjunktiv I für Quellen)",
                "Mind. 2 gehörter Kollokationen aktiv einbauen",
                "Satzklammer unter Sprechdruck halten (V2)"
            ),
            understandableBaseline = com.example.domain.model.UnderstandableBaseline(
                userPhrase = "Ich habe verstanden, dass… [eigene Worte, aber ohne C1-Strukturen]",
                verdict = "Verständlich, aber ohne nominalisierten Stil, ohne Konjunktiv-Disziplin, ohne Kollokationen"
            ),
            acceptableAlternatives = listOf(
                com.example.domain.model.RegisterAlternative("C1-Ziel", mission.sampleSovereignReactionDe),
                com.example.domain.model.RegisterAlternative("C1.1", "Die Kernthese lautet: … [nominalisiert]. Laut Quelle sei … [Konj. I]. Ich würde empfehlen … [Konj. II].")
            ),
            errorClassifications = listOf(
                "LISTENING_RECOGNITION: Konjunktiv I nicht als Quellenmarker erkannt",
                "VOCABULARY: Gehörte Kollokationen nicht aktiv abgerufen",
                "GRAMMAR_UNDER_PRESSURE: V2-Verstöße bei komplexen Sätzen"
            ),
            correctionGuidance = "1. Transkript mit Audio abgleichen → 2. Konjunktiv I Stellen markieren → 3. 3 Kollokationen in eigenen Satz einbauen → 4. Mündlich nachsprechen (Shadowing) → 5. Schriftlich zusammenfassen (150 Wörter, C1-Strukturen)",
            transferTask = "Hören Sie eine andere Folge desselben Podcasts. Wenden Sie dieselbe Struktur an: 3 Kernaussagen – Quellen konjunktivisch – eigene Stellungnahme (Konj. II).",
            delayedRetrievalTarget = "Abruf-Anker: ‚Die Kernthese: [nominalisiert]. Laut [Quelle] sei [Konj. I]. Meine Position: [Konj. II].‘",
            reviewSchedule = "10 Min. → 1 Tag → 3 Tage → 7 Tage → 21 Tage",
            mappedPillar = pillars.firstOrNull() ?: C1Pillar.KONJUNKTIV,
            subskill = "Detailverstehen & Quellenunterscheidung",
            visualSceneType = template.visualTheme,
            context = mission.contextTrack.id
        ))

        // Exercise 2: Implicit Meaning & Stance Detection (C1.2)
        exercises.add(PersonalizedExercise(
            id = "${family.id}_ex02_implicit",
            scenarioFamilyId = family.id,
            title = "Implizite Bedeutung & Haltung erkennen",
            skill = "INTERPRETATION",
            subskill = "Sprecherabsicht, Ironie, Hedging zwischen den Zeilen lesen",
            context = mission.contextTrack.id,
            subRegister = "Analytisches Hören – zwischen den Zeilen",
            difficulty = "C1.2",
            visualSceneType = VisualSceneType.WAVEFORM_RADAR,
            learningObjective = "Hedging (dürfte, könnte, lässt sich), Konzession (zwar/allerdings), Ironie identifizieren",
            germanInput = "Analysieren Sie den Transkript-Ausschnitt auf implizite Bedeutungsebenen.",
            audioRequirements = com.example.domain.model.AudioDeliverySpec(
                deliveryStyle = "Transkript-basierte Analyse (kein Audio nötig)",
                speakerCount = 1,
                regionalVariety = "Standarddeutsch",
                ttsDisclosure = "Analyse-Modus",
                nativeAudioAsset = ""
            ),
            speakers = listOf(),
            transcriptTurns = listOf(),
            transcript = mission.transcriptDe,
            connectedSpeechReductions = emptyList(),
            vocabulary = listOf("Hedging", "Konzession", "Ironie", "epistemische Modalität"),
            usefulExpressions = listOf(
                "Der Sprecher stellt … nicht als Fakt, sondern als Hypothese dar (Konj. II / dürften).",
                "Zwar räumt er … ein, allerdings wiegt … schwerer (Konzessionsklammer).",
                "Die Formulierung ‚nicht von der Hand zu weisen‘ signalisiert: ernst nehmen, aber nicht beweisen."
            ),
            grammarPatterns = listOf(
                "Epistemische Modalkonstruktionen: dürfte, könnte, lässt sich, nach derzeitigem Kenntnisstand",
                "Konzessivklammer: Zwar … allerdings / Zwar … jedoch / Insofern … als",
                "Distanzierung: nicht von der Hand zu weisen, unter Vorbehalt stehen"
            ),
            comprehensionTasks = listOf(
                com.example.domain.model.ComprehensionProbe(
                    type = "IMPLICIT_MEANING",
                    question = "Welche Haltung drückt der Sprecher mit ‚nach derzeitigem Kenntnisstand deutet vieles darauf hin, dass…‘ aus?",
                    options = listOf(
                        "Sichere Tatsache",
                        "Vorsichtige Hypothese mit Evidenzbasis",
                        "Spekulation ohne Basis",
                        "Ablehnung der These"
                    ),
                    correctIndex = 1,
                    acceptableInterpretations = listOf("Epistemisches Hedging: Indiz benennen, Nachweis abgrenzen")
                ),
                com.example.domain.model.ComprehensionProbe(
                    type = "INTENTION",
                    question = "Warum nutzt der Sprecher ‚zwar … allerdings‘ statt ‚aber‘?",
                    options = listOf(
                        "Weil ‚aber‘ umgangssprachlich ist",
                        "Weil ‚zwar… allerdings‘ den Gegenpunkt erst würdigt, dann das eigene Argument stärkt",
                        "Weil es länger klingt",
                        "Weil der Prüfer es verlangt"
                    ),
                    correctIndex = 1,
                    acceptableInterpretations = listOf("Rhetorische Konzession: Erst Validierung, dann Gewichtung")
                )
            ),
            speakingTask = "Fassen Sie die implizite Haltung des Sprechers in 2 Sätzen zusammen. Nutzen Sie: ‚Der Sprecher lässt durchblicken, dass…‘ + Konjunktiv II.",
            interactionTask = "Ein Kollege fragt: ‚Meint der das jetzt ernst oder nicht?‘ Antworten Sie: Hedging auflösen, Haltung klären.",
            expectedResponseCharacteristics = listOf(
                "Hedging-Marker (dürfte, könnte, lässt sich) identifizieren und wiedergeben",
                "Konzessionsklammer als rhetorisches Mittel benennen",
                "Eigene Position mit Konjunktiv II formulieren"
            ),
            understandableBaseline = com.example.domain.model.UnderstandableBaseline(
                userPhrase = "Der meint wohl, dass… aber sicher ist er nicht.",
                verdict = "Inhaltlich richtig, aber ‚wohl‘ als einziges Hedging, keine Struktur, kein Konjunktiv II"
            ),
            acceptableAlternatives = listOf(
                com.example.domain.model.RegisterAlternative("C1-Ziel", "Der Sprecher lässt durchblicken, dass er die These für plausibel hält, den Nachweis jedoch noch aussteht. Zwar räumt er Gegenargumente ein, allerdings wiegt das Pro-Argument schwerer."),
                com.example.domain.model.RegisterAlternative("C1.1", "Nach aktuellem Stand deutet vieles auf [These] hin; abschließend bestätigen lässt sich dies erst nach [Schritt].")
            ),
            errorClassifications = listOf(
                "INTERPRETATION: Hedging als Unsicherheit statt als wissenschaftliche Precision missverstanden",
                "REGISTER: ‚wohl/vermutlich‘ statt ‚nach derzeitigem Kenntnisstand/deuten darauf hin‘",
                "SENTENCE_FORMULATION: Keine Konzessionsklammer, eigenes Argument ungewichtet"
            ),
            correctionGuidance = "Transkript auf Hedging-Marker scannen (dürfte, könnte, lässt sich, deutet darauf hin). Jeden Marker in eigene Struktur übersetzen: ‚Evidenz: X. Schlussfolgerung: Y (Hedging).‘",
            transferTask = "Lesen Sie einen Fachartikel (SWR Wissen, DLF Forschung). Markieren Sie 5 Hedging-Stellen. Formulieren Sie diese in eigener C1-Sprache um.",
            delayedRetrievalTarget = "Abruf-Anker: ‚Evidenz: [X]. Hypothese: [Y, Hedging]. Konzession: [Zwar… Allerdings…].‘",
            reviewSchedule = "10 Min. → 1 Tag → 4 Tage → 14 Tage",
            mappedPillar = pillars.getOrNull(1) ?: C1Pillar.RHETORIK,
            subskill = "Hedging & Konzession erkennen",
            visualSceneType = VisualSceneType.WAVEFORM_RADAR,
            context = mission.contextTrack.id
        ))

        return exercises
    }

    private fun generateProductionExercises(
        mission: AuthenticListeningMission,
        family: ScenarioFamily,
        template: DomainTemplate
    ): List<PersonalizedExercise> {
        val exercises = mutableListOf<PersonalizedExercise>()
        val pillars = template.defaultPillars.shuffled()

        // Exercise 1: Goethe Speaking T1 Transfer
        exercises.add(PersonalizedExercise(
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
                com.example.domain.model.RegisterAlternative("C1-Ziel (Goethe T1)", mission.sampleSovereignReactionDe),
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
            reviewSchedule = "10 Min. → 1 Tag → 3 Tage → 7 Tage → 21 Tage",
            mappedPillar = pillars.firstOrNull() ?: C1Pillar.RHETORIK,
            subskill = "Goethe T1 Monolog aus Audio-Input",
            visualSceneType = VisualSceneType.MULTI_SPEAKER_TABLE,
            context = mission.contextTrack.id
        ))

        // Exercise 2: Goethe Writing T1 Transfer
        exercises.add(PersonalizedExercise(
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
                com.example.domain.model.RegisterAlternative("C1-Ziel (Goethe T1)", mission.sampleSovereignReactionDe.replace("Angesichts der über 300", "Angesichts der").replace("unter dem Strich überwiegt", "unter dem Strich überwiegt")),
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
            reviewSchedule = "10 Min. → 1 Tag → 3 Tage → 7 Tage → 21 Tage",
            mappedPillar = pillars.getOrNull(1) ?: C1Pillar.NOMINALISIERUNG,
            subskill = "Goethe T1 Schreiben aus Audio-Input",
            visualSceneType = VisualSceneType.MULTI_SPEAKER_TABLE,
            context = mission.contextTrack.id
        ))

        // Exercise 3: Goethe Speaking T2 Transfer (if context allows)
        if (mission.contextTrack != ContextTrack.SOCIAL) {
            exercises.add(PersonalizedExercise(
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
                reviewSchedule = "10 Min. → 1 Tag → 4 Tage → 14 Tage",
                mappedPillar = pillars.getOrNull(2) ?: C1Pillar.KONJUNKTIV,
                subskill = "Goethe T2 Verhandlung aus Audio-Input",
                visualSceneType = VisualSceneType.MULTI_SPEAKER_TABLE,
                context = mission.contextTrack.id
            ))
        }

        return exercises
    }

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
    fun generateAllFamiliesAndExercises(missions: List<AuthenticListeningMission>): Pair<List<ScenarioFamily>, List<PersonalizedExercise>> {
        val allFamilies = mutableListOf<ScenarioFamily>()
        val allExercises = mutableListOf<PersonalizedExercise>()

        missions.forEach { mission ->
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