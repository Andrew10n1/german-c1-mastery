package com.example.ui.components.visuallearning

import com.example.domain.engine.DailyBeatType
import com.example.domain.engine.DailySessionBeat
import com.example.domain.engine.VisualSupportKind
import com.example.domain.model.AdaptiveInterventionType
import com.example.domain.model.AdaptiveRemediationPlan
import com.example.domain.model.C1Pillar
import com.example.domain.model.C1QuizItem
import com.example.domain.model.C1ReadingPassage
import com.example.domain.model.C1SkillDomain
import com.example.domain.model.ClauseSnapPuzzle
import com.example.domain.model.ContextTrack
import com.example.domain.model.EmbeddedMicroCheck
import com.example.domain.model.ErrorArchetype
import com.example.domain.model.MentalDiagramArchetype
import com.example.domain.model.PrioritizedRepoUnit
import com.example.domain.model.ReadingComprehensionTask
import com.example.domain.model.RemediationStep
import com.example.domain.model.RemediationStepType
import com.example.domain.model.RepoCurriculumUnit
import com.example.domain.model.RepoUnitContent
import com.example.domain.model.SentenceSurgeryItem
import com.example.domain.model.UnitVisualDeck
import com.example.domain.model.UnitVisualMotionSpec
import com.example.domain.model.UnitVisualMotionStyle
import com.example.domain.model.VisualDiagramType
import com.example.domain.model.VisualStepCard
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

/**
 * Tests for the grammar-visual selector (`GrammarVisualSelection.kt`).
 *
 * Claim under test: the selector returns a visualisation ONLY when the
 * beat carries real data that fills the model — a `GRAMMAR_DIAGRAM`
 * stamp OR a rhetoric reading beat with a passage, a rhetoric
 * diagnostic, and a passage whose own text yields argument blocks +
 * connector links. Every other combination returns null, so the deck
 * falls back to the slide's own `ConceptVisual` instead of a
 * fabricated grammar model.
 *
 * 29 Nov 2026, visual maps: gate 1 is stamp OR rhetoric reading beat
 * (a reading beat can never carry the grammar stamp, so the stamp
 * alone made the map unreachable in generated sessions). The old test
 * "null when the beat carries no grammar-diagram stamp" pinned the
 * stamp-only contract and is replaced by the new boundary below:
 * unstamped + rhetoric + passage selects the map, unstamped without
 * rhetoric or without a passage still returns null.
 *
 * The passage fixture is VERBATIM text from
 * app/src/main/assets/c1_reading_passages.json, passage rp_legal_02
 * ("Fiktives Verwaltungsschreiben") — paragraphs 0, 3, 5, 8, 10 and 13,
 * as in `DiscourseMarkersTest`, which documents the attested markers
 * (P3 "deshalb", P5 "allerdings", P8 "deshalb", P10 "dagegen", P13
 * "abschließend" only — adjectival, deliberately not a catalogue
 * marker).
 *
 * NOT run here: no JDK/SDK in this workspace. CI is the arbiter.
 */
class GrammarVisualSelectionTest {

    /** Verbatim rp_legal_02 paragraphs 0, 3, 5, 8, 10, 13. */
    private val passageText = listOf(
        "KI-generierter, vollständig fiktiver Lerntext. Die genannte Servicestelle, das Verfahren, die Termine und die Unterlagenanforderungen sind erfunden. Dieses Schreiben ist kein echter Bescheid, keine Rechtsberatung und kein Nachweis über Aufenthalt, Arbeit oder sonstige Berechtigungen.",
        "Ihre Unterlagen sind im Übungssystem angelegt. Mit diesem Schreiben informieren wir Sie über den dokumentierten Bearbeitungsstand und bitten um eine Ergänzung. Über die beantragte Förderung ist noch nicht entschieden. Bitte unterscheiden Sie deshalb die technische Eingangsbestätigung, den Stand der Vollständigkeitsprüfung und die spätere inhaltliche Entscheidung. Diese drei Schritte werden in unserem fiktiven Verfahren getrennt dokumentiert; keiner davon darf ohne Weiteres mit einem anderen gleichgesetzt werden.",
        "Dem Vorgang sind das ausgefüllte Formular und die Kursanmeldung zugeordnet. Beide Dateien konnten geöffnet werden. Bei der Anmeldung ist allerdings eine ältere Kursbezeichnung hinterlegt. Das ist zunächst ein Zuordnungsproblem, kein festgestellter Ablehnungsgrund. Bitte geben Sie bei weiteren Nachrichten sowohl die Vorgangsnummer als auch die neue Kursbezeichnung an, damit die Sachbearbeitung die Unterlagen miteinander vergleichen kann. Senden Sie bereits vorliegende Dateien nicht mehrfach ohne Erläuterung, da dadurch unklar werden kann, welche Fassung gelten soll.",
        "Sollte die Bestätigung erst später vorliegen, teilen Sie dies bitte mit einer nachvollziehbaren Begründung mit. Aus einer solchen Mitteilung folgt in diesem fiktiven Fall noch keine bewilligte Friständerung. Die zuständige Person muss prüfen und rückmelden, wie weiter verfahren wird. Vermeiden Sie deshalb die Annahme, eine unbeantwortete Bitte sei bereits genehmigt. Bewahren Sie eine Kopie Ihrer Nachricht auf und kennzeichnen Sie gegebenenfalls, welche frühere Angabe Sie korrigieren möchten.",
        "Verwenden Sie im Übungspostfach den Betreff „Ergänzung zu ÜBUNG-204“. Die Datei soll vollständig und lesbar sein. Nach dem Hochladen zeigt das System einen Eintrag mit Dateiname und Eingangszeit an. Kontrollieren Sie diesen Eintrag und vergleichen Sie ihn mit der tatsächlich ausgewählten Datei. Die Anzeige bestätigt in diesem Beispiel den technischen Eingang, nicht die inhaltliche Eignung der Bestätigung. Ein Versandvermerk auf Ihrem eigenen Gerät belegt dagegen zunächst nur den dort festgehaltenen Sendevorgang.",
        "Der Vermerk „Unterlagenprüfung offen“ bedeutet, dass die zugeordneten Angaben noch nicht abschließend geprüft wurden. Er ist weder eine Zusage noch eine Ablehnung der Förderung. Auch die vollständig eingegangene Arbeitgeberbestätigung würde für sich allein noch keine positive Entscheidung belegen. Über weitere Voraussetzungen enthält dieser Auszug keine Angaben. Ergänzen Sie die Lücken nicht mit vermuteten Regeln aus anderen Verfahren oder mit einer früheren Erfahrung, deren Bedingungen anders gewesen sein können."
    ).joinToString("\n\n")

    private fun passage(text: String = passageText) = C1ReadingPassage(
        id = "rp_legal_02", domain = "Recht", textType = "Verwaltungsschreiben",
        cefrLevel = "C1", wordCount = 420, source = "Fiktives Verwaltungsschreiben",
        title = "Fiktives Verwaltungsschreiben", text = text,
        comprehensionTasks = listOf(
            ReadingComprehensionTask("MC", "Was ist die Hauptaussage?", listOf("A", "B", "C", "D"), 0, "Erklärung")
        )
    )

    private fun quiz(archetype: ErrorArchetype, pillar: C1Pillar) = C1QuizItem(
        id = "q1", pillar = pillar, difficulty = 2, promptDe = "Frage",
        contextSnippet = "Kontext", options = listOf("a", "b", "c", "d"), correctIndex = 0,
        explanationDe = "Erklärung", explanationEn = "Explanation", trapNote = "Falle",
        archetype = archetype, visualDiagram = VisualDiagramType.SENTENCE_BRACKET_ARCH
    )

    private fun remediationPlan(pillar: C1Pillar) = AdaptiveRemediationPlan(
        planId = "plan_1", skill = C1SkillDomain.GRAMMAR, targetPillar = pillar,
        evidenceCount = 3, evidenceSummaryDe = "Zusammenfassung",
        objectiveDe = "Ziel", scaffoldingLevel = 1, taskConstraintDe = "Vorgabe",
        successCriteriaDe = "Kriterium", minimumScorePercent = 70, maxAttempts = 3,
        retryRuleDe = "Wiederholung", delayedTransferTaskDe = "Transfer",
        transferDelayHours = 24, interventionType = AdaptiveInterventionType.VISUAL_EXPLANATION,
        remediationSteps = listOf(
            RemediationStep(
                stepNumber = 1, stepType = RemediationStepType.VISUAL_APPLICATION,
                titleDe = "Schritt", descriptionDe = "Beschreibung",
                estimatedMinutes = 10,
                interventionType = AdaptiveInterventionType.VISUAL_EXPLANATION,
                scaffoldLevel = 1, successCriteriaDe = "Kriterium",
                visualDiagramHint = "Hinweis"
            )
        )
    )

    /** Mirrors `VisualBeatSelectionTest.grammarRichUnit` (same deck + unit). */
    private fun grammarRichUnit(): PrioritizedRepoUnit {
        val deck = UnitVisualDeck(
            unitId = "unit_grammatik", modelTitle = "Konjunktiv II — Spektrum",
            diagramType = MentalDiagramArchetype.SPECTRUM, visualHook = "Vom Wunsch zur Distanz.",
            steps = listOf(VisualStepCard("s1", "Erkennen", "Form erkennen.", listOf("würde"), 0)),
            contextTransforms = emptyMap(),
            microCheck = EmbeddedMicroCheck("Was drückt „würde“ aus?", listOf("Wunsch", "Fakt"), 0, "Wunsch / Irrealis."),
            clausePuzzle = ClauseSnapPuzzle("Baue den Satz.", listOf("Ich", "würde"), listOf("Ich", "würde"), "Verb an zweiter Stelle."),
            surgery = SentenceSurgeryItem("Vorher/Nachher", "Ich will das.", "Direkt.", "Ich würde das bevorzugen.", listOf("Konjunktiv II statt Indikativ.")),
            motionSpec = UnitVisualMotionSpec(UnitVisualMotionStyle.FLOW, 500, 1000, 500, 100, listOf(0), listOf(0))
        )
        val unit = RepoCurriculumUnit(
            id = "unit_grammatik", stage = 4, stageTitle = "Argumentieren", title = "Konjunktiv II im Diskurs",
            objectives = listOf("Konjunktiv II sicher steuern."),
            contexts = mapOf(ContextTrack.GENERAL to "Diskussion im Seminar."),
            prerequisites = emptyList(), mappedPillar = C1Pillar.KONJUNKTIV,
            content = RepoUnitContent(
                reading = "Lesetext.", listening = "Hörtext.",
                expressions = listOf("Ich würde …"), grammar = "Konjunktiv II.",
                question = "Frage?", options = listOf("a", "b"), correctOption = 0,
                explanation = "Erklärung.", controlledPrompt = "Formuliere höflich um.",
                controlledModel = "Ich würde …", speaking = "Diskutiere.",
                interaction = "Reagiere.", writing = "Schreibe eine Stellungnahme.",
                transfer = "Übertrage.", feedback = "Rückmeldung."
            ),
            visualDeck = deck, bookBridge = null, listeningEpisode = null, video = null, subjectTrack = null
        )
        return PrioritizedRepoUnit(
            unit = unit, masteryPercent = 40, roiScore = 80f, isParetoVital20 = true,
            targetDifficultyTier = 2, visualDone = false, puzzleDone = false,
            bookDone = false, situationDone = false, completedStepsCount = 0, statusBadge = "Vital"
        )
    }

    private fun beat(
        pillar: C1Pillar = C1Pillar.RHETORIK,
        visualSupport: VisualSupportKind? = VisualSupportKind.GRAMMAR_DIAGRAM,
        readingPassage: C1ReadingPassage? = null,
        quizProbes: List<C1QuizItem> = emptyList(),
        remediationPlan: AdaptiveRemediationPlan? = null,
        repoUnit: PrioritizedRepoUnit? = null
    ) = DailySessionBeat(
        id = "beat_grammar", sectorNumber = 1,
        beatType = DailyBeatType.TEXTBOOK_VISUAL_BLUEPRINT,
        title = "Grammatik", controllerReason = "Test",
        estimatedMinutes = 25, targetPillar = pillar,
        visualSupport = visualSupport, readingPassage = readingPassage,
        quizProbes = quizProbes, remediationPlan = remediationPlan,
        repoUnit = repoUnit
    )

    @Test
    fun `null when the beat is unstamped and has no rhetoric reading passage`() {
        // Gate 1 (29 Nov 2026, visual maps): stamp OR rhetoric reading
        // beat. Without either, the selector still returns null — the
        // stamp is not the only evidence, but SOME evidence is required.
        assertNull(
            "Unstamped rhetoric beat with no passage: no argument text to map",
            selectGrammarVisual(beat(visualSupport = null))
        )
        assertNull(
            "Unstamped non-rhetoric beat with a passage: the diagnostic does not point at rhetoric",
            selectGrammarVisual(
                beat(
                    pillar = C1Pillar.KONJUNKTIV,
                    visualSupport = null,
                    readingPassage = passage()
                )
            )
        )
        assertNull(
            "An argument-map stamp is not the grammar slot, and the beat is not rhetoric",
            selectGrammarVisual(
                beat(
                    pillar = C1Pillar.KONJUNKTIV,
                    visualSupport = VisualSupportKind.ARGUMENT_MAP,
                    readingPassage = passage()
                )
            )
        )
    }

    @Test
    fun `unstamped rhetoric reading beat with an argument-bearing passage selects Konnektoren`() {
        // A reading beat can never carry the GRAMMAR_DIAGRAM stamp (the
        // generator stamps reading beats with the reading support kind),
        // so the stamp alone made the map unreachable in generated
        // sessions. The passage's own markers are the honest evidence.
        val choice = selectGrammarVisual(beat(visualSupport = null, readingPassage = passage()))
        assertTrue("An unstamped rhetoric reading beat with the real passage selects Konnektoren", choice is GrammarVisualChoice.Konnektoren)
        val model = (choice as GrammarVisualChoice.Konnektoren).model
        assertEquals("claim + 4 argument blocks (the abschließend paragraph yields none)", 5, model.blocks.size)
        assertEquals(listOf("These", "Beleg", "Einwand", "Beleg", "Einwand"), model.blocks.map { it.labelDe })
        assertEquals("One link per argument block, chained in paragraph order", 4, model.links.size)
        assertEquals(listOf("deshalb", "allerdings", "deshalb", "dagegen"), model.links.map { it.connector })
    }

    @Test
    fun `null when the pillar is not rhetoric`() {
        assertNull(
            "Konjunktiv II has no passage-derived model to show",
            selectGrammarVisual(beat(pillar = C1Pillar.KONJUNKTIV, readingPassage = passage()))
        )
        assertNull(
            "A word-order archetype does not fill a clause-pair model",
            selectGrammarVisual(
                beat(
                    pillar = C1Pillar.SATZGEFUEGE,
                    readingPassage = passage(),
                    quizProbes = listOf(quiz(ErrorArchetype.WORD_ORDER_KLAMMER, C1Pillar.SATZGEFUEGE))
                )
            )
        )
    }

    @Test
    fun `null when the passage has no argument structure`() {
        assertNull(
            "A lone claim with no connector links is not a Konnektoren map",
            selectGrammarVisual(
                beat(readingPassage = passage("Ein kurzer Text ohne jeden Diskursmarker."))
            )
        )
    }

    @Test
    fun `konnektoren map from the real passage when stamp and rhetoric agree`() {
        val choice = selectGrammarVisual(beat(readingPassage = passage()))
        assertTrue("A stamped rhetoric beat with an argument-bearing passage selects Konnektoren", choice is GrammarVisualChoice.Konnektoren)
        val model = (choice as GrammarVisualChoice.Konnektoren).model
        assertEquals("claim + 4 argument blocks (the abschließend paragraph yields none)", 5, model.blocks.size)
        assertEquals(listOf("These", "Beleg", "Einwand", "Beleg", "Einwand"), model.blocks.map { it.labelDe })
        assertEquals("KI-generierter, vollständig fiktiver Lerntext.", model.blocks[0].text)
        assertEquals("Ihre Unterlagen sind im Übungssystem angelegt.", model.blocks[1].text)
        assertEquals("One link per argument block, chained in paragraph order", 4, model.links.size)
        assertEquals(listOf("deshalb", "allerdings", "deshalb", "dagegen"), model.links.map { it.connector })
        assertEquals(listOf("Folge", "Gegensatz", "Folge", "Gegensatz"), model.links.map { it.relationLabel })
        assertTrue("Every link resolves to a real block", model.links.all { link ->
            link.fromId in model.blocks.map { it.id } && link.toId in model.blocks.map { it.id }
        })
    }

    @Test
    fun `an archetype alone never fills a model`() {
        assertNull(
            "A word-order error with no clause pair to show must not render VerbToEndDiagram",
            selectGrammarVisual(
                beat(
                    pillar = C1Pillar.SATZGEFUEGE,
                    quizProbes = listOf(quiz(ErrorArchetype.WORD_ORDER_KLAMMER, C1Pillar.SATZGEFUEGE))
                )
            )
        )
        assertNull(
            "A mood error with no reality/condition/consequence triple must not render KonjunktivIiFork",
            selectGrammarVisual(
                beat(
                    pillar = C1Pillar.KONJUNKTIV,
                    quizProbes = listOf(quiz(ErrorArchetype.MOOD_MODALITY, C1Pillar.KONJUNKTIV))
                )
            )
        )
    }

    @Test
    fun `remediation evidence alone never fills a model`() {
        assertNull(
            "Evidence count + summary name the weakness; they do not carry the error instance",
            selectGrammarVisual(beat(remediationPlan = remediationPlan(C1Pillar.RHETORIK)))
        )
    }

    @Test
    fun `a nominalisation surgery does not yield a morph model`() {
        assertNull(
            "Surgery before/after are sentences, not a base/noun word pair, and baseKind is nowhere on the beat",
            selectGrammarVisual(beat(pillar = C1Pillar.NOMINALISIERUNG, repoUnit = grammarRichUnit()))
        )
    }

    @Test
    fun `konnektoren adapter returns null for blank text and for a lone claim`() {
        assertNull(konnektorenModelForPassage("Titel", "   "))
        assertNull(konnektorenModelForPassage(null, "Ein kurzer Text ohne jeden Diskursmarker."))
    }

    @Test
    fun `konnektoren adapter skips the markerless paragraph`() {
        val model = konnektorenModelForPassage("Fiktives Verwaltungsschreiben", passageText)
        assertTrue(model != null)
        assertTrue(
            "The abschließend paragraph is adjectival, not a discourse marker — no block carries it",
            model!!.blocks.none { it.text.contains("abschließend") }
        )
    }
}
