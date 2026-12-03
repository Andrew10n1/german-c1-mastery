package com.example.ui.screens

import androidx.activity.ComponentActivity
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.test.junit4.createAndroidComposeRule
import androidx.compose.ui.test.onAllNodesWithTag
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import com.example.HangWatchdogRule
import com.example.domain.engine.DailyBeatType
import com.example.domain.engine.PrioritizedSrsCard
import com.example.domain.engine.DailySessionBeat
import com.example.domain.engine.VisualSupportKind
import com.example.domain.model.C1Pillar
import com.example.domain.model.C1VocabCard
import com.example.domain.model.VisualDiagramType
import com.example.domain.model.C1ReadingPassage
import com.example.ui.theme.GermanC1Theme
import org.junit.Before
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

/**
 * Render tests for the deck-path fix (29 Nov 2026): a GRAMMAR_DIAGRAM
 * beat with a passage never reaches the deck — the passage branch
 * returns first — so the selector's Konnektoren model renders in the
 * passage branch, beside the passage it visualises.
 *
 * Pattern follows `GrammarDiagramsTest`: Robolectric,
 * `createAndroidComposeRule`, content inside `GermanC1Theme`.
 *
 * The passage fixture is VERBATIM text from
 * app/src/main/assets/c1_reading_passages.json, passage rp_legal_02
 * ("Fiktives Verwaltungsschreiben") — paragraphs 0, 3, 5, 8, 10 and 13,
 * as in `GrammarVisualSelectionTest`, which documents the attested
 * markers (5 blocks, 4 links: deshalb / allerdings / deshalb / dagegen).
 *
 * Plus Partnerwahl wiring tests (29 Nov 2026, innovation run): a
 * SEMANTIC_MAP memory beat renders the partner choice for a decomposable
 * card, and renders no choice when the card does not decompose cleanly.
 *
 * Plus visual-maps tests (29 Nov 2026): the SEMANTIC_MAP block renders
 * all three visuals from the whole bank — the map, the web and the
 * formation for a bank card; the honest formation empty state for a
 * card with no vetted split; the map and the formation for a
 * headword-less card ("ein Studium aufnehmen"). The unstamped
 * rhetoric reading beat now renders the Konnektoren map (gate 1 is
 * stamp OR rhetoric reading beat); a marker-less passage still
 * renders no map.
 *
 * NOT run here: no JDK/SDK in this workspace. CI is the arbiter.
 */
@RunWith(RobolectricTestRunner::class)
@Config(sdk = [35])
class VisualSessionBeatTest {

    @get:Rule(order = 0)
    val hangWatchdog = com.example.HangWatchdogRule()

    @get:Rule(order = 1)
    val compose = createAndroidComposeRule<ComponentActivity>()

    @Before
    fun freezeClock() {
        // Infinite ambient animations (aurora wash, shimmer, hero drift) never
        // idle under an auto-advancing clock: waitForIdle spun ~5.9M attempts
        // until Espresso's 60s master idling policy threw AppNotIdleException
        // (2 Dec 2026 CI run). Freeze the clock like the other UI suites.
        compose.mainClock.autoAdvance = false
    }

    /** Verbatim rp_legal_02 paragraphs 0, 3, 5, 8, 10, 13. */
    private val passageText = listOf(
        "KI-generierter, vollständig fiktiver Lerntext. Die genannte Servicestelle, das Verfahren, die Termine und die Unterlagenanforderungen sind erfunden. Dieses Schreiben ist kein echter Bescheid, keine Rechtsberatung und kein Nachweis über Aufenthalt, Arbeit oder sonstige Berechtigungen.",
        "Ihre Unterlagen sind im Übungssystem angelegt. Mit diesem Schreiben informieren wir Sie über den dokumentierten Bearbeitungsstand und bitten um eine Ergänzung. Über die beantragte Förderung ist noch nicht entschieden. Bitte unterscheiden Sie deshalb die technische Eingangsbestätigung, den Stand der Vollständigkeitsprüfung und die spätere inhaltliche Entscheidung. Diese drei Schritte werden in unserem fiktiven Verfahren getrennt dokumentiert; keiner davon darf ohne Weiteres mit einem anderen gleichgesetzt werden.",
        "Dem Vorgang sind das ausgefüllte Formular und die Kursanmeldung zugeordnet. Beide Dateien konnten geöffnet werden. Bei der Anmeldung ist allerdings eine ältere Kursbezeichnung hinterlegt. Das ist zunächst ein Zuordnungsproblem, kein festgestellter Ablehnungsgrund. Bitte geben Sie bei weiteren Nachrichten sowohl die Vorgangsnummer als auch die neue Kursbezeichnung an, damit die Sachbearbeitung die Unterlagen miteinander vergleichen kann. Senden Sie bereits vorliegende Dateien nicht mehrfach ohne Erläuterung, da dadurch unklar werden kann, welche Fassung gelten soll.",
        "Sollte die Bestätigung erst später vorliegen, teilen Sie dies bitte mit einer nachvollziehbaren Begründung mit. Aus einer solchen Mitteilung folgt in diesem fiktiven Fall noch keine bewilligte Friständerung. Die zuständige Person muss prüfen und rückmelden, wie weiter verfahren wird. Vermeiden Sie deshalb die Annahme, eine unbeantwortete Bitte sei bereits genehmigt. Bewahren Sie eine Kopie Ihrer Nachricht auf und kennzeichnen Sie gegebenenfalls, welche frühere Angabe Sie korrigieren möchten.",
        "Verwenden Sie im Übungspostfach den Betreff „Ergänzung zu ÜBUNG-204“. Die Datei soll vollständig und lesbar sein. Nach dem Hochladen zeigt das System einen Eintrag mit Dateiname und Eingangszeit an. Kontrollieren Sie diesen Eintrag und vergleichen Sie ihn mit der tatsächlich ausgewählten Datei. Die Anzeige bestätigt in diesem Beispiel den technischen Eingang, nicht die inhaltliche Eignung der Bestätigung. Ein Versandvermerk auf Ihrem eigenen Gerät belegt dagegen zunächst nur den dort festgehaltenen Sendevorgang.",
        "Der Vermerk „Unterlagenprüfung offen“ bedeutet, dass die zugeordneten Angaben noch nicht abschließend geprüft wurden. Er ist weder eine Zusage noch eine Ablehnung der Förderung. Auch die vollständig eingegangene Arbeitgeberbestätigung würde für sich allein noch keine positive Entscheidung belegen. Über weitere Voraussetzungen enthält dieser Auszug keine Angaben. Ergänzen Sie die Lücken nicht mit vermuteten Regeln aus anderen Verfahren oder mit einer früheren Erfahrung, deren Bedingungen anders gewesen sein können."
    ).joinToString("\n\n")

    private fun passage() = C1ReadingPassage(
        id = "rp_legal_02", domain = "Recht", textType = "Verwaltungsschreiben",
        cefrLevel = "C1", wordCount = 420, source = "Fiktives Verwaltungsschreiben",
        title = "Fiktives Verwaltungsschreiben", text = passageText,
        comprehensionTasks = emptyList()
    )

    private fun beat(
        visualSupport: VisualSupportKind?,
        readingPassage: C1ReadingPassage = passage()
    ) = DailySessionBeat(
        id = "beat_grammar", sectorNumber = 1,
        beatType = DailyBeatType.TEXTBOOK_VISUAL_BLUEPRINT,
        title = "Grammatik", controllerReason = "Test",
        estimatedMinutes = 25, targetPillar = C1Pillar.RHETORIK,
        visualSupport = visualSupport, readingPassage = readingPassage
    )

    private fun markerlessPassage() = C1ReadingPassage(
        id = "rp_markerless", domain = "Test", textType = "Text",
        cefrLevel = "C1", wordCount = 6, source = "Test",
        title = "Test", text = "Ein kurzer Text ohne jeden Diskursmarker.",
        comprehensionTasks = emptyList()
    )

    @Test
    fun grammarDiagramBeatWithPassage_rendersKonnektorenMapInPassageBranch() {
        compose.setContent {
            GermanC1Theme {
                Column(Modifier.verticalScroll(rememberScrollState())) {
                    renderVisualLessonBeat(
                        beat = beat(VisualSupportKind.GRAMMAR_DIAGRAM),
                        module = null,
                        pillarColor = Color(0xFFE8A33D),
                        onComplete = {}
                    )
                }
            }
        }
        compose.waitForIdle()

        // The passage branch rendered (not the deck — module is null).
        compose.onNodeWithTag("pilot_reading_text").assertExists()
        // The selector's Konnektoren model renders beside the passage it
        // visualises — the first grammar visual ever to render in a live
        // session path.
        compose.onNodeWithTag("konnektoren_map").assertExists()
        compose.onNodeWithTag("konnektoren_block_claim_0").assertExists()
        // "deshalb" opens two argument paragraphs in this passage, so two link rows carry the tag.
        compose.onAllNodesWithTag("konnektoren_link_deshalb")[0].assertExists()
    }

    @Test
    fun unstampedReadingBeatWithPassage_rendersKonnektorenMapInPassageBranch() {
        // 29 Nov 2026, visual maps: gate 1 is stamp OR rhetoric reading
        // beat — a reading beat can never carry the grammar stamp, so the
        // old "unstamped beat renders no map" expectation is replaced by
        // the new behaviour: the unstamped rhetoric reading beat renders
        // the selector's Konnektoren map beside the passage.
        compose.setContent {
            GermanC1Theme {
                Column(Modifier.verticalScroll(rememberScrollState())) {
                    renderVisualLessonBeat(
                        beat = beat(null),
                        module = null,
                        pillarColor = Color(0xFFE8A33D),
                        onComplete = {}
                    )
                }
            }
        }
        // 2 Dec 2026 (Instinct): frozen clock spun performScrollTo/assertIsDisplayed
        // into an OOM in CI; existence in the semantics tree is the assertion here.
        compose.waitForIdle()

        compose.onNodeWithTag("pilot_reading_text").assertExists()
        compose.onNodeWithTag("konnektoren_map").assertExists()
        compose.onNodeWithTag("konnektoren_block_claim_0").assertExists()
        // "deshalb" opens two argument paragraphs in this passage, so two link rows carry the tag.
        compose.onAllNodesWithTag("konnektoren_link_deshalb")[0].assertExists()
    }

    @Test
    fun unstampedBeatWithMarkerlessPassage_rendersPassageWithoutKonnektorenMap() {
        // The passage's own markers are the honest evidence: a passage
        // with no argument structure still renders no map, stamp or not.
        compose.setContent {
            GermanC1Theme {
                renderVisualLessonBeat(
                    beat = beat(null, markerlessPassage()),
                    module = null,
                    pillarColor = Color(0xFFE8A33D),
                    onComplete = {}
                )
            }
        }
        compose.waitForIdle()

        compose.onNodeWithTag("pilot_reading_text").assertExists()
        compose.onNodeWithTag("konnektoren_map").assertDoesNotExist()
    }

    // --- Partnerwahl wiring (29 Nov 2026, innovation run) ---
    //
    // The memory beat reads/writes DraftPrefs (DataStore) on composition
    // (seenAt); if Robolectric's DataStore misbehaves here, CI will show
    // it — the assertions below are about the wiring, not the store.
    // Fixtures are VERBATIM bank entries (see CollocationPartnerTaskTest);
    // every card is built with C1Pillar.NOMEN_VERB, which is what the
    // runtime produces for all bank cards (parseVocabCards fallback).

    private fun vocabCard(
        id: String,
        expression: String,
        meaningEn: String,
        exampleDe: String,
        register: String,
        trapWarning: String = ""
    ) = C1VocabCard(
        id = id, pillar = C1Pillar.NOMEN_VERB, expression = expression,
        grammarTag = "", register = register, meaningEn = meaningEn,
        exampleDe = exampleDe, trapWarning = trapWarning,
        visualHint = "", diagramType = VisualDiagramType.COLLOCATION_NETWORK
    )

    /** Small real-bank pool: enough same-form partners for a task. */
    private val partnerPool = listOf(
        vocabCard(
            "col_bild_001", "eine Untersuchung durchführen",
            "to conduct an investigation/study",
            "Das Institut führte eine Untersuchung zur Lesekompetenz durch.",
            "Goethe C1 / Bildung & Wissenschaft"
        ),
        vocabCard(
            "col_bild_002", "Kritik üben",
            "to voice criticism",
            "Die Opposition übte scharfe Kritik an der Bildungsreform.",
            "Goethe C1 / Bildung & Wissenschaft",
            "Nicht ‚Kritik machen‘ – immer üben."
        ),
        vocabCard(
            "col_arb_005", "eine Entscheidung treffen",
            "to make a decision",
            "Der Vorstand traf eine einstimmige Entscheidung.",
            "Goethe C1 / Arbeit & Wirtschaft",
            "Entscheidung treffen; ‚eine Wahl treffen‘, aber ‚einen Entschluss fassen‘."
        ),
        vocabCard(
            "col_med_069", "eine Anfrage stellen",
            "to submit a request",
            "Über das Kontaktformular lassen sich Anfragen stellen.",
            "Goethe C1 / Medien & Technik"
        ),
        vocabCard(
            "col_bild_016", "einen Beitrag leisten",
            "to make a contribution",
            "Die Weiterbildung leistet einen wichtigen Beitrag zur Chancengleichheit.",
            "Goethe C1 / Bildung & Wissenschaft",
            "Beitrag leisten, nicht ‚geben‘."
        ),
        vocabCard(
            "col_bild_046", "in Einklang bringen",
            "to reconcile, bring into accord",
            "Die Universität brachte Forschung und Lehre in Einklang.",
            "Goethe C1 / Bildung & Wissenschaft"
        )
    )

    private fun memoryBeat(card: C1VocabCard) = DailySessionBeat(
        id = "beat_memory", sectorNumber = 1,
        beatType = DailyBeatType.SRS_VOCAB_BURST,
        title = "Wortschatz", controllerReason = "Test",
        estimatedMinutes = 10, targetPillar = C1Pillar.NOMEN_VERB,
        visualSupport = VisualSupportKind.SEMANTIC_MAP,
        srsCards = listOf(
            PrioritizedSrsCard(
                card = card, state = null, isDue = true,
                retrievabilityPercent = 62, roiScore = 0f,
                priorityScore = 0f, controllerTag = "test"
            )
        )
    )

    @Test
    fun semanticMapMemoryBeat_rendersPartnerwahlForDecomposableCard() {
        compose.setContent {
            GermanC1Theme {
                Column(Modifier.verticalScroll(rememberScrollState())) {
                    renderVisualMemoryBeat(
                        beat = memoryBeat(partnerPool.first { it.id == "col_bild_001" }),
                        pillarColor = Color(0xFFE8A33D),
                        onRateCard = { _, _ -> },
                        audioController = null,
                        onAssessVocabulary = { _, _, _, _ -> },
                        allCards = partnerPool,
                        onComplete = {}
                    )
                }
            }
        }
        compose.waitForIdle()

        compose.onNodeWithTag("collocation_partner_choice").assertExists()
        compose.onNodeWithText("Fällig · Abruf 62%").assertExists()
        compose.onNodeWithTag("collocation_partner_frame").assertExists()
    }

    @Test
    fun semanticMapMemoryBeat_noPartnerwahlWhenCardDoesNotDecompose() {
        // "von Dauer sein" (col_bild_048, VERB_ADVERB in the bank) has no
        // clean partner — the beat renders exactly as before, no choice.
        val card = vocabCard(
            "col_bild_048", "von Dauer sein", "to be lasting",
            "Nur verankerte Lesestrategien sind von Dauer.",
            "Goethe C1 / Bildung & Wissenschaft"
        )
        compose.setContent {
            GermanC1Theme {
                renderVisualMemoryBeat(
                    beat = memoryBeat(card),
                    pillarColor = Color(0xFFE8A33D),
                    onRateCard = { _, _ -> },
                    audioController = null,
                    onAssessVocabulary = { _, _, _, _ -> },
                    allCards = partnerPool + card,
                    onComplete = {}
                )
            }
        }
        compose.waitForIdle()

        compose.onNodeWithTag("collocation_partner_choice").assertDoesNotExist()
    }

    // --- Visual maps (29 Nov 2026): the SEMANTIC_MAP block renders all
    // three visuals from the whole bank, not only the ≤3-card SRS deck.
    // Fixtures are VERBATIM bank entries; every card is built with
    // C1Pillar.NOMEN_VERB, which is what the runtime produces for all
    // bank cards (parseVocabCards fallback).

    @Test
    fun semanticMapMemoryBeat_rendersMapWebAndFormationForBankCard() {
        // "eine Untersuchung durchführen" (col_bild_001): centre
        // "Untersuchung" — the map self-attests one REGISTER node, the
        // web lists the card itself, the formation splits Untersuchung.
        compose.setContent {
            GermanC1Theme {
                Column(Modifier.verticalScroll(rememberScrollState())) {
                    renderVisualMemoryBeat(
                        beat = memoryBeat(partnerPool.first { it.id == "col_bild_001" }),
                        pillarColor = Color(0xFFE8A33D),
                        onRateCard = { _, _ -> },
                        audioController = null,
                        onAssessVocabulary = { _, _, _, _ -> },
                        allCards = partnerPool,
                        onComplete = {}
                    )
                }
            }
        }
        compose.waitForIdle()

        compose.onNodeWithTag("semantic_map").assertExists()
        compose.onNodeWithTag("collocation_web").assertExists()
        compose.onNodeWithTag("word_formation").assertExists()
    }

    @Test
    fun semanticMapMemoryBeat_rendersHonestFormationEmptyStateForCardWithoutSplit() {
        // "eine Entscheidung treffen" (col_arb_005): neither "Entscheidung"
        // nor "treffen" has a vetted split — the formation shows its honest
        // empty text instead of vanishing, while the map and the web still
        // render from the bank.
        val card = vocabCard(
            "col_arb_005", "eine Entscheidung treffen",
            "to make a decision",
            "Der Vorstand traf eine einstimmige Entscheidung.",
            "Goethe C1 / Arbeit & Wirtschaft",
            "Entscheidung treffen; ‚eine Wahl treffen', aber ‚einen Entschluss fassen'."
        )
        compose.setContent {
            GermanC1Theme {
                Column(Modifier.verticalScroll(rememberScrollState())) {
                    renderVisualMemoryBeat(
                        beat = memoryBeat(card),
                        pillarColor = Color(0xFFE8A33D),
                        onRateCard = { _, _ -> },
                        audioController = null,
                        onAssessVocabulary = { _, _, _, _ -> },
                        allCards = partnerPool + card,
                        onComplete = {}
                    )
                }
            }
        }
        compose.waitForIdle()

        compose.onNodeWithTag("semantic_map").assertExists()
        compose.onNodeWithTag("collocation_web").assertExists()
        compose.onNodeWithTag("word_formation_empty").assertExists()
    }

    @Test
    fun semanticMapMemoryBeat_rendersMapAndFormationForHeadwordlessCard() {
        // "ein Studium aufnehmen" (col_bild_007): no capitalised token
        // except "Studium" — the map centres on it, the web lists the
        // card itself, and the formation splits the verb "aufnehmen"
        // (auf + nehmen), which a headword-only lookup could never reach.
        val card = vocabCard(
            "col_bild_007", "ein Studium aufnehmen",
            "to begin studies",
            "Im Wintersemester nahm sie ein Studium der Umweltwissenschaften auf.",
            "Goethe C1 / Bildung & Wissenschaft"
        )
        compose.setContent {
            GermanC1Theme {
                Column(Modifier.verticalScroll(rememberScrollState())) {
                    renderVisualMemoryBeat(
                        beat = memoryBeat(card),
                        pillarColor = Color(0xFFE8A33D),
                        onRateCard = { _, _ -> },
                        audioController = null,
                        onAssessVocabulary = { _, _, _, _ -> },
                        allCards = partnerPool + card,
                        onComplete = {}
                    )
                }
            }
        }
        compose.waitForIdle()

        compose.onNodeWithTag("semantic_map").assertExists()
        compose.onNodeWithTag("collocation_web").assertExists()
        compose.onNodeWithTag("word_formation").assertExists()
    }
}
