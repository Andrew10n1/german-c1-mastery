package com.example.ui.components.visuallearning

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

/**
 * Tests for DiscourseMarkers.kt (worker B, completion run).
 *
 * The passage fixture is VERBATIM text from
 * app/src/main/assets/c1_reading_passages.json, passage rp_legal_02
 * ("Fiktives Verwaltungsschreiben", SHA b986f740 @ d84940df): paragraphs
 * 0, 3, 5, 8, 10 and 13, joined with blank lines exactly as the reader
 * splits them. Marker positions in that passage were verified by script:
 * P3 "deshalb", P5 "allerdings" then "zunächst", P8 "deshalb", P10
 * "dagegen" then "zunächst", P13 "abschließend" only (adjectival — the
 * catalogue deliberately excludes it, so it must yield no marker).
 * Short synthetic strings are used only for pure-mechanics checks
 * (ordering, truncation), never to certify German.
 */
class DiscourseMarkersTest {

    /** Verbatim rp_legal_02 paragraphs 0, 3, 5, 8, 10, 13. */
    private val passageText = listOf(
        "KI-generierter, vollständig fiktiver Lerntext. Die genannte Servicestelle, das Verfahren, die Termine und die Unterlagenanforderungen sind erfunden. Dieses Schreiben ist kein echter Bescheid, keine Rechtsberatung und kein Nachweis über Aufenthalt, Arbeit oder sonstige Berechtigungen.",
        "Ihre Unterlagen sind im Übungssystem angelegt. Mit diesem Schreiben informieren wir Sie über den dokumentierten Bearbeitungsstand und bitten um eine Ergänzung. Über die beantragte Förderung ist noch nicht entschieden. Bitte unterscheiden Sie deshalb die technische Eingangsbestätigung, den Stand der Vollständigkeitsprüfung und die spätere inhaltliche Entscheidung. Diese drei Schritte werden in unserem fiktiven Verfahren getrennt dokumentiert; keiner davon darf ohne Weiteres mit einem anderen gleichgesetzt werden.",
        "Dem Vorgang sind das ausgefüllte Formular und die Kursanmeldung zugeordnet. Beide Dateien konnten geöffnet werden. Bei der Anmeldung ist allerdings eine ältere Kursbezeichnung hinterlegt. Das ist zunächst ein Zuordnungsproblem, kein festgestellter Ablehnungsgrund. Bitte geben Sie bei weiteren Nachrichten sowohl die Vorgangsnummer als auch die neue Kursbezeichnung an, damit die Sachbearbeitung die Unterlagen miteinander vergleichen kann. Senden Sie bereits vorliegende Dateien nicht mehrfach ohne Erläuterung, da dadurch unklar werden kann, welche Fassung gelten soll.",
        "Sollte die Bestätigung erst später vorliegen, teilen Sie dies bitte mit einer nachvollziehbaren Begründung mit. Aus einer solchen Mitteilung folgt in diesem fiktiven Fall noch keine bewilligte Friständerung. Die zuständige Person muss prüfen und rückmelden, wie weiter verfahren wird. Vermeiden Sie deshalb die Annahme, eine unbeantwortete Bitte sei bereits genehmigt. Bewahren Sie eine Kopie Ihrer Nachricht auf und kennzeichnen Sie gegebenenfalls, welche frühere Angabe Sie korrigieren möchten.",
        "Verwenden Sie im Übungspostfach den Betreff „Ergänzung zu ÜBUNG-204“. Die Datei soll vollständig und lesbar sein. Nach dem Hochladen zeigt das System einen Eintrag mit Dateiname und Eingangszeit an. Kontrollieren Sie diesen Eintrag und vergleichen Sie ihn mit der tatsächlich ausgewählten Datei. Die Anzeige bestätigt in diesem Beispiel den technischen Eingang, nicht die inhaltliche Eignung der Bestätigung. Ein Versandvermerk auf Ihrem eigenen Gerät belegt dagegen zunächst nur den dort festgehaltenen Sendevorgang.",
        "Der Vermerk „Unterlagenprüfung offen“ bedeutet, dass die zugeordneten Angaben noch nicht abschließend geprüft wurden. Er ist weder eine Zusage noch eine Ablehnung der Förderung. Auch die vollständig eingegangene Arbeitgeberbestätigung würde für sich allein noch keine positive Entscheidung belegen. Über weitere Voraussetzungen enthält dieser Auszug keine Angaben. Ergänzen Sie die Lücken nicht mit vermuteten Regeln aus anderen Verfahren oder mit einer früheren Erfahrung, deren Bedingungen anders gewesen sein können."
    ).joinToString("\n\n")

    @Test
    fun `catalogue holds 47 vetted markers and excludes the rejected three`() {
        assertEquals(47, DISCOURSE_MARKER_CATALOG.size)
        val markers = DISCOURSE_MARKER_CATALOG.map { it.marker }
        assertTrue("rejected: attested uses are not the claimed function", "darum" !in markers)
        assertTrue("rejected: noun/preposition ambiguity", "dank" !in markers)
        assertTrue("rejected: attested uses are adjectival", "abschließend" !in markers)
        assertEquals(47, markers.distinct().size)
        assertTrue("every entry records its attestation", DISCOURSE_MARKER_CATALOG.all { it.attestedIn.isNotBlank() })
    }

    @Test
    fun `extraction finds attested markers in reading order`() {
        val data = paragraphsFromText(passageText)
        assertEquals(6, data.paragraphs.size)
        assertEquals(listOf("deshalb"), extractMarkers(data.paragraphs[1].text))
        assertEquals(listOf("allerdings", "zunächst"), extractMarkers(data.paragraphs[2].text))
        assertEquals(listOf("deshalb"), extractMarkers(data.paragraphs[3].text))
        assertEquals(listOf("dagegen", "zunächst"), extractMarkers(data.paragraphs[4].text))
        assertEquals(
            "abschließend is not a catalogue marker, so this paragraph has none",
            emptyList<String>(), extractMarkers(data.paragraphs[5].text)
        )
    }

    @Test
    fun `sequence markers never decide an argument role`() {
        assertEquals(DiscourseRelation.EFFECT, argumentRelationFor(listOf("deshalb")))
        assertEquals(DiscourseRelation.CONTRAST, argumentRelationFor(listOf("allerdings", "zunächst")))
        assertEquals(DiscourseRelation.CONTRAST, argumentRelationFor(listOf("zunächst", "allerdings")))
        assertNull(argumentRelationFor(listOf("zunächst", "erstens")))
        assertNull(argumentRelationFor(emptyList()))
    }

    @Test
    fun `enrichment marks the lede as topic and links argument paragraphs to the claim`() {
        val enriched = enrichTextStructure(paragraphsFromText(passageText, "Fiktives Verwaltungsschreiben"))
        val paragraphs = enriched.paragraphs
        assertEquals(DiscourseRelation.TOPIC, paragraphs[0].relation)
        assertEquals(listOf("deshalb"), paragraphs[1].markers)
        assertEquals(DiscourseRelation.EFFECT, paragraphs[1].relation)
        assertEquals(0, paragraphs[1].linkedParagraph)
        assertEquals(listOf("allerdings", "zunächst"), paragraphs[2].markers)
        assertEquals(DiscourseRelation.CONTRAST, paragraphs[2].relation)
        assertEquals(0, paragraphs[2].linkedParagraph)
        assertTrue(paragraphs[5].markers.isEmpty())
        assertNull(paragraphs[5].relation)
        assertNull("no marker, no link", paragraphs[5].linkedParagraph)
    }

    @Test
    fun `argument map derives claim evidence and counterpoints from the real passage`() {
        val map = argumentMapForPassage("Fiktives Verwaltungsschreiben", passageText)
        assertEquals("Fiktives Verwaltungsschreiben", map.title)
        assertEquals(5, map.nodes.size)
        val claim = map.nodes.first { it.role == ArgumentRole.CLAIM }
        assertEquals("KI-generierter, vollständig fiktiver Lerntext.", claim.text)
        val evidence = map.nodes.filter { it.role == ArgumentRole.EVIDENCE }
        assertEquals(2, evidence.size)
        assertTrue(evidence.all { it.supportsId == claim.id })
        val counterpoints = map.nodes.filter { it.role == ArgumentRole.COUNTERPOINT }
        assertEquals(2, counterpoints.size)
        assertTrue(counterpoints.all { it.supportsId == claim.id })
        assertTrue("every link resolves (the component's own rule)", argumentLinks(map.nodes).size == 4)
        assertTrue(
            "the abschließend paragraph yields no node",
            map.nodes.none { it.text.contains("abschließend") }
        )
    }

    @Test
    fun `argument map is empty for a passage with no markers`() {
        val map = argumentMapForPassage(null, "Ein kurzer Text ohne jeden Diskursmarker.")
        assertEquals(1, map.nodes.size)
        assertEquals(ArgumentRole.CLAIM, map.nodes.first().role)
        assertTrue(argumentLinks(map.nodes).isEmpty())
    }

    @Test
    fun `first sentence is verbatim and truncated, never rewritten`() {
        assertEquals(
            "Erster Satz.",
            firstSentence("Erster Satz. Zweiter Satz mit mehr Inhalt.")
        )
        assertEquals(
            "Kein Schlusspunkt hier",
            firstSentence("Kein Schlusspunkt hier")
        )
        val long = "Wort ".repeat(60).trim() + "."
        val shortened = firstSentence(long)
        assertTrue(shortened.length <= 160)
        assertTrue(shortened.endsWith("…"))
    }
}
