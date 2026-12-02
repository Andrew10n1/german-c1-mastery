package com.example.ui.components.visuallearning

import androidx.activity.ComponentActivity
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.junit4.createAndroidComposeRule
import androidx.compose.ui.test.onAllNodesWithText
import androidx.compose.ui.test.onFirst
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import com.example.domain.model.GrammarRole
import androidx.compose.runtime.CompositionLocalProvider
import com.example.ui.theme.GermanC1Theme
import com.example.ui.theme.LocalReducedMotion
import org.junit.Before
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

/**
 * Render tests for the grammar visual-learning library
 * (`GrammarDiagrams.kt`): role colours/labels, verb-position markers,
 * clause brackets, Konjunktiv/passive markers, transformation highlights.
 *
 * Pattern follows `ReusableLessonRolesTest`: Robolectric,
 * `createAndroidComposeRule`, content inside `GermanC1Theme`. No clock
 * freezing is needed here — this library has no infinite animations
 * (only a finite highlight fade gated by LocalReducedMotion).
 */
@RunWith(RobolectricTestRunner::class)
@Config(sdk = [35])
class GrammarDiagramsTest {

    @get:Rule
    val compose = createAndroidComposeRule<ComponentActivity>()

    // Test-only sample sentences (plain data passed into the components;
    // no lesson content lives in the production code).
    private val mainClauseSentence = AnnotatedSentence.singleClause(
        words = listOf(
            DiagramWord("Die Forscherin", GrammarRole.SUBJEKT),
            DiagramWord("präsentiert", GrammarRole.PRAEDIKAT, isFiniteVerb = true),
            DiagramWord("die Ergebnisse", GrammarRole.OBJEKT),
            DiagramWord("heute", GrammarRole.ANGABE)
        ),
        verbPosition = VerbPosition.V2,
        title = "Hauptsatz im Überblick"
    )

    private val twoClauseSentence = AnnotatedSentence(
        clauses = listOf(
            DiagramClause(
                kind = ClauseKind.SUBORDINATE,
                words = listOf(
                    DiagramWord("weil", GrammarRole.KONNEKTOR),
                    DiagramWord("das Wetter", GrammarRole.SUBJEKT),
                    DiagramWord("schön", GrammarRole.ANGABE),
                    DiagramWord("ist", GrammarRole.PRAEDIKAT, isFiniteVerb = true)
                ),
                verbPosition = VerbPosition.VERB_FINAL,
                note = "Relativpronomen-Beispiel: hier leitet „weil“ den Nebensatz ein."
            ),
            DiagramClause(
                kind = ClauseKind.MAIN,
                words = listOf(
                    DiagramWord("gehen", GrammarRole.PRAEDIKAT, isFiniteVerb = true),
                    DiagramWord("wir", GrammarRole.SUBJEKT),
                    DiagramWord("spazieren", GrammarRole.ANGABE)
                ),
                verbPosition = VerbPosition.V2
            )
        ),
        title = "Satzgefüge"
    )

    private fun setDiagramContent(sentence: AnnotatedSentence) {
        compose.setContent {
            GermanC1Theme {
                SentenceDiagram(sentence = sentence)
            }
        }
        // Frozen clock: land the first frames by hand.
        compose.mainClock.advanceTimeBy(1000)
        compose.waitForIdle()
        compose.waitForIdle()
    }

    @androidx.compose.ui.test.ExperimentalTestApi
    @org.junit.Before
    fun freezeClock() {
        // AmbientVibeBackdrop (inside every DsScreen) pumps an infinite drift
        // transition; with an auto-advancing clock the composition never goes
        // idle (2 Dec 2026, CI run 46815397225). Freeze and advance by hand.
        compose.mainClock.autoAdvance = false
    }

    @Test
    fun sentenceDiagram_showsRoleLabelsAndVerbPositionMarker() {
        setDiagramContent(mainClauseSentence)

        compose.onNodeWithTag("grammar_diagram").assertIsDisplayed()
        // Role labels are printed under every word (colour is never alone).
        assertTrue(compose.onAllNodesWithText("Subjekt").fetchSemanticsNodes().isNotEmpty())
        assertTrue(compose.onAllNodesWithText("Prädikat").fetchSemanticsNodes().isNotEmpty())
        assertTrue(compose.onAllNodesWithText("Objekt").fetchSemanticsNodes().isNotEmpty())
        assertTrue(compose.onAllNodesWithText("Angabe").fetchSemanticsNodes().isNotEmpty())
        // The finite verb is marked, and V2 is named in words.
        compose.onNodeWithText("VERB").assertIsDisplayed()
        compose.onNodeWithText("Verb · Position 2", substring = true).assertIsDisplayed()
        compose.onNodeWithTag("grammar_diagram_verb_marker").assertIsDisplayed()
        // Position numbers: word 2 is the finite verb.
        compose.onNodeWithTag("grammar_diagram_word_1").assertIsDisplayed()
        // Legend lists the roles in use.
        compose.onNodeWithTag("grammar_diagram_legend").assertIsDisplayed()
    }

    @Test
    fun sentenceDiagram_marksConjunctionAndVerbFinalSubordinateClause() {
        setDiagramContent(twoClauseSentence)

        // Conjunction is highlighted as a labelled pill.
        assertTrue(compose.onAllNodesWithText("Konnektor").fetchSemanticsNodes().isNotEmpty())
        compose.onNodeWithText("weil").assertIsDisplayed()
        // Both clause kinds are labelled, and verb-final is named in words.
        compose.onNodeWithText("Nebensatz").assertIsDisplayed()
        compose.onNodeWithText("Hauptsatz").assertIsDisplayed()
        compose.onNodeWithText("Verb · Endstellung", substring = true).assertIsDisplayed()
        compose.onNodeWithTag("grammar_diagram_clause_0").assertIsDisplayed()
        compose.onNodeWithTag("grammar_diagram_clause_1").assertIsDisplayed()
    }

    @Test
    fun clauseStructure_marksPassiveAndKonjunktivIIAsText() {
        val model = ClauseStructureModel(
            sentence = AnnotatedSentence.singleClause(
                words = listOf(
                    DiagramWord("Die Ergebnisse", GrammarRole.SUBJEKT),
                    DiagramWord("würden", GrammarRole.PRAEDIKAT, isFiniteVerb = true),
                    DiagramWord("veröffentlicht", GrammarRole.PRAEDIKAT)
                ),
                verbPosition = VerbPosition.V2
            ),
            voice = Voice.PASSIVE,
            mood = Mood.KONJUNKTIV_II,
            explanation = "Konjunktiv II Passiv: irreale, höfliche Formulierung."
        )
        compose.setContent {
            GermanC1Theme { ClauseStructure(model = model) }
        }
        // Frozen clock: land the first frames by hand.
        compose.mainClock.advanceTimeBy(1000)
        compose.waitForIdle()
        compose.waitForIdle()

        compose.onNodeWithTag("grammar_clause_structure").assertIsDisplayed()
        compose.onNodeWithTag("grammar_clause_voice_PASSIVE").assertIsDisplayed()
        compose.onNodeWithTag("grammar_clause_mood_KONJUNKTIV_II").assertIsDisplayed()
        compose.onNodeWithText("Passiv").assertIsDisplayed()
        compose.onNodeWithText("Konjunktiv II").assertIsDisplayed()
        compose.onNodeWithText("Konjunktiv II Passiv: irreale, höfliche Formulierung.").assertIsDisplayed()
    }

    @Test
    fun clauseStructure_marksKonjunktivIAndRelativeClause() {
        val model = ClauseStructureModel(
            sentence = AnnotatedSentence(
                clauses = listOf(
                    DiagramClause(
                        kind = ClauseKind.MAIN,
                        words = listOf(
                            DiagramWord("Die Studie", GrammarRole.SUBJEKT),
                            DiagramWord("zeigt", GrammarRole.PRAEDIKAT, isFiniteVerb = true),
                            DiagramWord("dass", GrammarRole.KONNEKTOR)
                        ),
                        verbPosition = VerbPosition.V2
                    ),
                    DiagramClause(
                        kind = ClauseKind.RELATIVE,
                        words = listOf(
                            DiagramWord("die", GrammarRole.SUBJEKT, note = "Relativpronomen"),
                            DiagramWord("Ergebnisse", GrammarRole.SUBJEKT),
                            DiagramWord("überzeugen", GrammarRole.PRAEDIKAT, isFiniteVerb = true)
                        ),
                        verbPosition = VerbPosition.VERB_FINAL,
                        note = "Relativsatz: Das Relativpronomen „die“ leitet den Nebensatz ein."
                    )
                )
            ),
            voice = Voice.ACTIVE,
            mood = Mood.KONJUNKTIV_I,
            explanation = "Konjunktiv I: neutrale Wiedergabe fremder Aussagen."
        )
        compose.setContent {
            GermanC1Theme { ClauseStructure(model = model) }
        }
        // Frozen clock: land the first frames by hand.
        compose.mainClock.advanceTimeBy(1000)
        compose.waitForIdle()
        compose.waitForIdle()

        compose.onNodeWithTag("grammar_clause_mood_KONJUNKTIV_I").assertIsDisplayed()
        compose.onNodeWithText("Relativsatz").assertIsDisplayed()
        compose.onNodeWithText("Relativpronomen").assertExists()
        // "Konjunktiv I" occurs twice (mood chip + explanation), so count, don't single-match.
        assertTrue(compose.onAllNodesWithText("Konjunktiv I", substring = true).fetchSemanticsNodes().size >= 2)
    }

    @Test
    fun transformationCompare_highlightsChangedElementNotJustTwoBlocks() {
        val pair = TransformationPair(
            label = "Aktiv → Passiv",
            rule = "Das Objekt wird zum Subjekt, das Verb wird mit „werden“ + Partizip II gebildet.",
            before = AnnotatedSentence.singleClause(
                words = listOf(
                    DiagramWord("Die Forscherin", GrammarRole.SUBJEKT),
                    DiagramWord("präsentiert", GrammarRole.PRAEDIKAT, isFiniteVerb = true),
                    DiagramWord("die Ergebnisse", GrammarRole.OBJEKT)
                ),
                verbPosition = VerbPosition.V2
            ),
            after = AnnotatedSentence.singleClause(
                words = listOf(
                    DiagramWord("Die Ergebnisse", GrammarRole.SUBJEKT),
                    DiagramWord("werden", GrammarRole.PRAEDIKAT, isFiniteVerb = true),
                    DiagramWord("von der Forscherin", GrammarRole.ANGABE),
                    DiagramWord("präsentiert", GrammarRole.PRAEDIKAT)
                ),
                verbPosition = VerbPosition.V2
            ),
            changedBeforeTexts = setOf("präsentiert"),
            changedAfterTexts = setOf("werden", "von der Forscherin")
        )
        compose.setContent {
            GermanC1Theme { TransformationCompare(pair = pair) }
        }
        // Frozen clock: land the first frames by hand.
        compose.mainClock.advanceTimeBy(1000)
        compose.waitForIdle()
        compose.waitForIdle()

        compose.onNodeWithTag("grammar_transform").assertIsDisplayed()
        compose.onNodeWithTag("grammar_transform_before").assertIsDisplayed()
        compose.onNodeWithTag("grammar_transform_after").assertIsDisplayed()
        // The changed element is highlighted in the AFTER block (badge + tag),
        // not merely shown as a second text block.
        compose.onNodeWithTag("grammar_transform_changed_after_1").assertIsDisplayed()
        compose.onNodeWithTag("grammar_transform_changed_after_2").assertIsDisplayed()
        compose.onAllNodesWithText("Geändert").onFirst().assertIsDisplayed()
        // The change is also named in words in the summary line.
        compose.onNodeWithTag("grammar_transform_summary").assertIsDisplayed()
        compose.onNodeWithText("Was sich ändert: präsentiert → werden + von der Forscherin").assertIsDisplayed()
        compose.onNodeWithText("Aktiv → Passiv").assertIsDisplayed()
    }

    @Test
    fun transformationCompare_indikativToKonjunktivII() {
        val pair = TransformationPair(
            label = "Indikativ → Konjunktiv II",
            rule = "„würde“ + Infinitiv drückt Irrealis aus.",
            before = AnnotatedSentence.singleClause(
                words = listOf(
                    DiagramWord("Ich", GrammarRole.SUBJEKT),
                    DiagramWord("gehe", GrammarRole.PRAEDIKAT, isFiniteVerb = true),
                    DiagramWord("spazieren", GrammarRole.ANGABE)
                ),
                verbPosition = VerbPosition.V2
            ),
            after = AnnotatedSentence.singleClause(
                words = listOf(
                    DiagramWord("Ich", GrammarRole.SUBJEKT),
                    DiagramWord("würde", GrammarRole.PRAEDIKAT, isFiniteVerb = true),
                    DiagramWord("spazieren gehen", GrammarRole.PRAEDIKAT)
                ),
                verbPosition = VerbPosition.V2
            ),
            changedBeforeTexts = setOf("gehe"),
            changedAfterTexts = setOf("würde", "spazieren gehen")
        )
        compose.setContent {
            GermanC1Theme { TransformationCompare(pair = pair) }
        }
        // Frozen clock: land the first frames by hand.
        compose.mainClock.advanceTimeBy(1000)
        compose.waitForIdle()
        compose.waitForIdle()

        compose.onNodeWithTag("grammar_transform_changed_after_1").assertIsDisplayed()
        compose.onNodeWithText("würde").assertIsDisplayed()
        compose.onNodeWithText("Was sich ändert: gehe → würde + spazieren gehen").assertIsDisplayed()
    }

    @Test
    fun konnektorenArgumentMap_rendersBlocksAndLinksFromPassageModel() {
        // Model built by the selector's adapter from real passage text —
        // verbatim rp_legal_02 paragraphs 0, 3, 5 (see DiscourseMarkersTest):
        // claim + EFFECT ("deshalb") + CONTRAST ("allerdings").
        val text = listOf(
            "KI-generierter, vollständig fiktiver Lerntext. Die genannte Servicestelle, das Verfahren, die Termine und die Unterlagenanforderungen sind erfunden. Dieses Schreiben ist kein echter Bescheid, keine Rechtsberatung und kein Nachweis über Aufenthalt, Arbeit oder sonstige Berechtigungen.",
            "Ihre Unterlagen sind im Übungssystem angelegt. Mit diesem Schreiben informieren wir Sie über den dokumentierten Bearbeitungsstand und bitten um eine Ergänzung. Über die beantragte Förderung ist noch nicht entschieden. Bitte unterscheiden Sie deshalb die technische Eingangsbestätigung, den Stand der Vollständigkeitsprüfung und die spätere inhaltliche Entscheidung. Diese drei Schritte werden in unserem fiktiven Verfahren getrennt dokumentiert; keiner davon darf ohne Weiteres mit einem anderen gleichgesetzt werden.",
            "Dem Vorgang sind das ausgefüllte Formular und die Kursanmeldung zugeordnet. Beide Dateien konnten geöffnet werden. Bei der Anmeldung ist allerdings eine ältere Kursbezeichnung hinterlegt. Das ist zunächst ein Zuordnungsproblem, kein festgestellter Ablehnungsgrund. Bitte geben Sie bei weiteren Nachrichten sowohl die Vorgangsnummer als auch die neue Kursbezeichnung an, damit die Sachbearbeitung die Unterlagen miteinander vergleichen kann. Senden Sie bereits vorliegende Dateien nicht mehrfach ohne Erläuterung, da dadurch unklar werden kann, welche Fassung gelten soll."
        ).joinToString("\n\n")
        val model = konnektorenModelForPassage("Fiktives Verwaltungsschreiben", text)
        assertTrue("The passage yields a Konnektoren model", model != null)

        compose.setContent {
            GermanC1Theme { KonnektorenArgumentMap(model = model!!) }
        }
        // Frozen clock: land the first frames by hand.
        compose.mainClock.advanceTimeBy(1000)
        compose.waitForIdle()
        compose.waitForIdle()

        compose.onNodeWithTag("konnektoren_map").assertIsDisplayed()
        compose.onNodeWithTag("konnektoren_block_claim_0").assertIsDisplayed()
        compose.onNodeWithTag("konnektoren_block_arg_1").assertIsDisplayed()
        compose.onNodeWithTag("konnektoren_block_arg_2").assertIsDisplayed()
        // The links carry the passage's own connectors, not a table row.
        compose.onNodeWithTag("konnektoren_link_deshalb").assertIsDisplayed()
        compose.onNodeWithTag("konnektoren_link_allerdings").assertIsDisplayed()
        compose.onNodeWithText("KI-generierter, vollständig fiktiver Lerntext.").assertIsDisplayed()
    }

    @Test
    fun structuralErrorDiagram_rendersFirstWrongFixture() {
        // Render test only, with explicit roles: the component is fed a
        // hand-built wrong/correct pair (words reused from the
        // transformation tests above). This pins the rendering, NOT a feed
        // path — no live first-wrong evidence can fill this model today
        // (see GrammarVisualSelection.kt: no per-word roles on any
        // interaction payload, so word-splitting would print false role
        // labels under the learner's words).
        val model = StructuralErrorModel(
            wrong = AnnotatedSentence.singleClause(
                words = listOf(
                    DiagramWord("Ich", GrammarRole.SUBJEKT),
                    DiagramWord("gehe", GrammarRole.PRAEDIKAT, isFiniteVerb = true),
                    DiagramWord("spazieren", GrammarRole.ANGABE)
                ),
                verbPosition = VerbPosition.V2
            ),
            correct = AnnotatedSentence.singleClause(
                words = listOf(
                    DiagramWord("Ich", GrammarRole.SUBJEKT),
                    DiagramWord("würde", GrammarRole.PRAEDIKAT, isFiniteVerb = true),
                    DiagramWord("spazieren gehen", GrammarRole.PRAEDIKAT)
                ),
                verbPosition = VerbPosition.V2
            ),
            differingWrongTexts = setOf("gehe"),
            differingCorrectTexts = setOf("würde", "spazieren gehen"),
            faultNote = "„würde“ + Infinitiv drückt Irrealis aus."
        )
        compose.setContent {
            GermanC1Theme { StructuralErrorDiagram(model = model) }
        }
        // Frozen clock: land the first frames by hand.
        compose.mainClock.advanceTimeBy(1000)
        compose.waitForIdle()
        compose.waitForIdle()

        compose.onNodeWithTag("structural_error").assertIsDisplayed()
        compose.onNodeWithTag("structural_error_wrong").assertIsDisplayed()
        compose.onNodeWithTag("structural_error_correct").assertIsDisplayed()
        compose.onNodeWithTag("structural_error_fault").assertIsDisplayed()
        compose.onNodeWithText("Fehler: „würde“ + Infinitiv drückt Irrealis aus.").assertIsDisplayed()
        // The differing element is marked on BOTH sides (wrong "gehe",
        // correct "würde" + "spazieren gehen").
        compose.onNodeWithTag("structural_error_diff_wrong_1").assertIsDisplayed()
        compose.onNodeWithTag("structural_error_diff_correct_1").assertIsDisplayed()
        compose.onNodeWithTag("structural_error_diff_correct_2").assertIsDisplayed()
    }

    @Test
    fun verbToEndDiagram_travellingVerbEndsAtEndSlotUnderReducedMotion() {
        // Words reused from the sentence fixtures above: the main clause
        // "Die Forscherin präsentiert die Ergebnisse" becomes the
        // subordinate clause "weil die Forscherin die Ergebnisse präsentiert".
        val model = VerbToEndModel(
            verbText = "präsentiert",
            mainClause = listOf(
                DiagramWord("Die Forscherin", GrammarRole.SUBJEKT),
                DiagramWord("präsentiert", GrammarRole.PRAEDIKAT, isFiniteVerb = true),
                DiagramWord("die Ergebnisse", GrammarRole.OBJEKT)
            ),
            subordinateClause = listOf(
                DiagramWord("weil", GrammarRole.KONNEKTOR),
                DiagramWord("die Forscherin", GrammarRole.SUBJEKT),
                DiagramWord("die Ergebnisse", GrammarRole.OBJEKT),
                DiagramWord("präsentiert", GrammarRole.PRAEDIKAT, isFiniteVerb = true)
            ),
            conjunction = "weil"
        )
        compose.setContent {
            CompositionLocalProvider(LocalReducedMotion provides true) {
                GermanC1Theme { VerbToEndDiagram(model = model) }
            }
        }
        // Frozen clock: land the first frames by hand.
        compose.mainClock.advanceTimeBy(1000)
        compose.waitForIdle()
        compose.waitForIdle()
        // Advance the reveal stepper to step 2: the subordinate clause.
        compose.onNodeWithText("Weiter").performClick()
        compose.mainClock.advanceTimeBy(300)
        compose.waitForIdle()
        compose.waitForIdle()

        compose.onNodeWithTag("verb_to_end_subordinate").assertIsDisplayed()
        // The verb is one travelling chip, not a static chip duplicated
        // from the main clause; under reduced motion the travel is
        // instant, so it rests in its end slot.
        compose.onNodeWithTag("verb_to_end_travelling_verb").assertIsDisplayed()
        compose.onNodeWithTag("verb_to_end_arrow").assertIsDisplayed()
        // Exactly one node carries the verb text exactly: the travelling
        // chip. (The caption mentions the verb only as a substring.)
        assertEquals(1, compose.onAllNodesWithText("präsentiert").fetchSemanticsNodes().size)
        // The main clause is gone after the swap.
        compose.onNodeWithTag("verb_to_end_main").assertDoesNotExist()
    }
}
