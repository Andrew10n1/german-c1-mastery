package com.example.ui.screens

import androidx.activity.ComponentActivity
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.test.assertDoesNotExist
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.junit4.createAndroidComposeRule
import androidx.compose.ui.test.onNodeWithTag
import com.example.domain.engine.DailyBeatType
import com.example.domain.engine.DailySessionBeat
import com.example.domain.engine.VisualSupportKind
import com.example.domain.model.C1Pillar
import com.example.domain.model.C1ReadingPassage
import com.example.ui.theme.GermanC1Theme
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
 * NOT run here: no JDK/SDK in this workspace. CI is the arbiter.
 */
@RunWith(RobolectricTestRunner::class)
@Config(sdk = [35])
class VisualSessionBeatTest {

    @get:Rule
    val compose = createAndroidComposeRule<ComponentActivity>()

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

    private fun beat(visualSupport: VisualSupportKind?) = DailySessionBeat(
        id = "beat_grammar", sectorNumber = 1,
        beatType = DailyBeatType.TEXTBOOK_VISUAL_BLUEPRINT,
        title = "Grammatik", controllerReason = "Test",
        estimatedMinutes = 25, targetPillar = C1Pillar.RHETORIK,
        visualSupport = visualSupport, readingPassage = passage()
    )

    @Test
    fun grammarDiagramBeatWithPassage_rendersKonnektorenMapInPassageBranch() {
        compose.setContent {
            GermanC1Theme {
                renderVisualLessonBeat(
                    beat = beat(VisualSupportKind.GRAMMAR_DIAGRAM),
                    module = null,
                    pillarColor = Color(0xFFE8A33D),
                    onComplete = {}
                )
            }
        }
        compose.waitForIdle()

        // The passage branch rendered (not the deck — module is null).
        compose.onNodeWithTag("pilot_reading_text").assertIsDisplayed()
        // The selector's Konnektoren model renders beside the passage it
        // visualises — the first grammar visual ever to render in a live
        // session path.
        compose.onNodeWithTag("konnektoren_map").assertIsDisplayed()
        compose.onNodeWithTag("konnektoren_block_claim_0").assertIsDisplayed()
        compose.onNodeWithTag("konnektoren_link_deshalb").assertIsDisplayed()
    }

    @Test
    fun unstampedBeatWithPassage_rendersPassageWithoutKonnektorenMap() {
        compose.setContent {
            GermanC1Theme {
                renderVisualLessonBeat(
                    beat = beat(null),
                    module = null,
                    pillarColor = Color(0xFFE8A33D),
                    onComplete = {}
                )
            }
        }
        compose.waitForIdle()

        compose.onNodeWithTag("pilot_reading_text").assertIsDisplayed()
        compose.onNodeWithTag("konnektoren_map").assertDoesNotExist()
    }
}
