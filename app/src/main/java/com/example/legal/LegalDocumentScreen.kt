package com.example.legal

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Button
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.runtime.remember
import androidx.compose.ui.platform.LocalContext
import com.example.R
import com.example.ui.theme.SpectralReadingFamily

/**
 * Static legal documents shipped in the app: privacy policy, Impressum (required
 * for a commercial app operated from Germany) and terms of use. Play also needs a
 * hosted privacy-policy URL; deploy docs/legal-pages/index.html for that.
 *
 * A serious document reader (directive §3.7): Lesen rules at document density —
 * serif reading type, generous line height, narrow-feeling column. The legal
 * wording itself is NOT touched here: the wording gap (directive §7.2, G7) is a
 * content/legal matter, not a design task.
 */
data class LegalDoc(val title: String, val body: String)

private val privacyPolicy = LegalDoc(
    title = "Datenschutzerklärung",
    body = """
Stand: 4. Dezember 2026

Diese App verarbeitet Ihre Daten ausschließlich lokal auf Ihrem Gerät, sofern unten nichts anderes steht.

1. Verantwortlicher
[Anbieterangaben werden vor einer Veröffentlichung ergänzt]
E-Mail: [E-Mail wird ergänzt]

2. Welche Daten die App verarbeitet
• Lernfortschritt, Notizen und gespeicherte Wörter: nur lokal in einer Datenbank auf Ihrem Gerät. Sie werden nicht an uns oder Dritte übertragen.
• Sprachaufnahmen – lokale Erkennung (Schattenlesen, Podcast-Transkription): werden auf dem Gerät verarbeitet. Für die lokale Erkennung lädt die App – nur wenn Sie es ausdrücklich auslösen – ein Sprachmodell (Whisper Small, ca. 190 MB) von Hugging Face herunter; dabei wird Ihre IP-Adresse an Hugging Face übermittelt. Die Erkennung selbst läuft danach vollständig auf dem Gerät. Aufnahmen werden nur gespeichert, wenn Sie das unter Profil → „Sprachaufnahmen lokal speichern“ aktiviert haben.
• Sprachaufnahmen – Live-Gespräch (Sprechtrainer): Wenn Sie ein Live-Gespräch starten, überträgt die App Ihr Mikrofon-Audio live an Google Gemini (Google LLC, USA) über die Gemini Live API – mit dem API-Schlüssel, den Sie selbst in den Profileinstellungen hinterlegt haben. Google transkribiert dabei Ihre Sprache und die Antworten des Gesprächspartners; die Gesprächsverläufe werden nur lokal auf Ihrem Gerät gespeichert. Ohne hinterlegten Schlüssel startet kein Live-Gespräch.
• Aussprachebewertung: Nach einer Live-Sprechrunde sendet die App die Aufnahme (als Audiodatei) und ihr Transkript zusätzlich an Google Gemini, um die Aussprache zu bewerten (Phonem-Analyse). Auch das geschieht nur mit Ihrem hinterlegten API-Schlüssel.
• KI-Stimme (Vorlesen von Hörtexten): Wenn Sie in Hör- oder Prüfungsaufgaben „KI-Stimme“ antippen, sendet die App den jeweiligen Übungstext (kein persönlicher Inhalt) zur Sprachausgabe an Google Gemini (Google LLC, USA), mit dem API-Schlüssel, den Sie selbst hinterlegt haben. Die erzeugte Audiodatei wird zum Wiederabspielen auf Ihrem Gerät zwischengespeichert.
• Podcast-Streaming: Beim Abspielen von Podcast-Folgen ruft die App die Audiodatei direkt von den Servern des jeweiligen Anbieters ab (z. B. Deutschlandfunk, SWR, Deutschlandfunk Nova). Dabei erhält der Anbieter technisch bedingt Ihre IP-Adresse; wir haben darauf keinen Einfluss.
• KI-Textvorschläge: nur wenn Sie selbst einen API-Schlüssel (z. B. Google Gemini) hinterlegen, sendet die App Lern-Inhalte direkt an diesen Anbieter. Wir haben keinen Zugriff auf diesen Schlüssel oder Ihre Anfragen.
• Kaufdaten: Käufe werden von Google Play abgewickelt. Wir sehen nur, ob ein Kauf aktiv ist, nicht Ihre Zahlungsmittel.

3. Keine Konten, keine Server
Die App betreibt keinen eigenen Server und erstellt kein Benutzerkonto. Es gibt keine Analyse- oder Werbe-Tracker.

4. Ihre Rechte
Da wir keine personenbezogenen Daten auf Servern speichern, können wir Ihre Daten nicht einsehen oder löschen. Alle Lern-Daten können Sie in der App unter Profil → „Alle Lern-Daten löschen“ jederzeit selbst löschen. Für Fragen: [E-Mail wird ergänzt]

5. Rechte Dritter
Die Fotos der App stammen aus Wikimedia Commons (Lizenzen CC0, CC BY, CC BY-SA), von Pexels und von Pixabay. Quelle, Urheber und Lizenz stehen in der App unter Profil → „Bildnachweise“; für einzelne Pixabay-Fotos ist dort vermerkt, dass die Lizenzprüfung noch aussteht. Das Sprachmodell whisper.cpp ist unter der MIT-Lizenz veröffentlicht.
""".trim()
)

private val imprint = LegalDoc(
    title = "Impressum",
    body = """
Angaben gemäß § 5 DDG

[Anbieterangaben werden vor einer Veröffentlichung ergänzt]

E-Mail: [E-Mail wird ergänzt]

Verantwortlich für den Inhalt nach § 18 Abs. 2 MStV:
[Anbieterangaben werden vor einer Veröffentlichung ergänzt]
""".trim()
)

private val terms = LegalDoc(
    title = "Nutzungsbedingungen",
    body = """
Stand: 24. November 2026

1. Leistung
Diese App bietet Lerninhalte für das Niveau C1 der deutschen Sprache. Der Funktionsumfang richtet sich nach der jeweils installierten Version.

2. Premium-Käufe
Einzelkäufe und Abonnements werden über Google Play abgerechnet. Abonnements laufen automatisch fort, bis sie in Google Play gekündigt werden. Bereits verstrichene Abrechnungszeiträume werden nicht erstattet; gesetzliche Widerrufs- und Mängelrechte bleiben unberührt. Käufe können über „Käufe wiederherstellen“ auf einem neuen Gerät wiederhergestellt werden.

3. Keine Garantie für Prüfungsergebnisse
Die App ist ein Lernmittel. Ein Erfolg bei einer staatlichen Prüfung (z. B. Goethe-Zertifikat C1) wird nicht garantiert.

4. Haftung
Die Inhalte werden mit Sorgfalt erstellt, Fehler bleiben gleichwohl möglich. Die Haftung richtet sich nach den gesetzlichen Vorschriften; für eine legale Haftungserweiterung bestehen keine Vereinbarungen.

5. Änderungen
Diese Bedingungen können bei funktionalen Änderungen der App aktualisiert werden; auf Änderungen wird in der App hingewiesen.
""".trim()
)

fun legalDoc(id: String): LegalDoc = when (id) {
    "privacy" -> privacyPolicy
    "imprint" -> imprint
    "terms" -> terms
    else -> privacyPolicy
}


/** Document id that opens the bundled credits file instead of a static legal text. */
const val CREDITS_DOCUMENT_ID = "credits"

/** True only for the credits document id; every other id renders a static legal text. */
fun isCreditsDocument(documentId: String): Boolean = documentId == CREDITS_DOCUMENT_ID

/**
 * Loads the bundled credits file (`app/src/main/res/raw/credits.md`) as text.
 *
 * NOTE (28 Nov 2026): Android resource names must be lowercase (`a-z`, `0-9`, `_`),
 * so the file is named `credits.md` for `R.raw.credits` to exist — the uppercase
 * `CREDITS.md` shipped in push 2 did not compile as a resource name (AAPT2 rejects
 * uppercase letters). It was renamed to `credits.md` in the same push that landed
 * this reader, and the LICENSE citation was updated with it (CI is the arbiter).
 * Returns null when the resource is missing instead of crashing the legal screen.
 */
fun loadCreditsMarkdown(resources: android.content.res.Resources): String? = try {
    resources.openRawResource(R.raw.credits).bufferedReader(Charsets.UTF_8).use { it.readText() }
} catch (_: android.content.res.Resources.NotFoundException) {
    null
}

/** One rendered line of the credits document: heading level 0 = body, 1-3 = `#` … `###`. */
data class CreditsLine(val level: Int, val text: String)

/**
 * Splits Markdown into renderable lines, keeping heading levels and dropping the
 * `#` markers. There is no Markdown renderer in the app (no Markwon or similar
 * dependency), so the credits render as plain text with their headings preserved.
 * A line is a heading only when 1-3 `#` are followed by a space; `##ohne` stays body.
 */
fun parseCreditsMarkdown(markdown: String): List<CreditsLine> =
    markdown.lines().map { line ->
        val hashes = line.takeWhile { it == '#' }.length
        if (hashes in 1..3 && line.drop(hashes).startsWith(" ")) {
            CreditsLine(hashes, line.drop(hashes).trim())
        } else {
            CreditsLine(0, line)
        }
    }

/**
 * The credits document itself: title, the bundled file rendered line by line, and
 * the same "Zurück" action as the static legal documents. Headings render larger;
 * body lines render as body text, exactly as the static documents do.
 */
@Composable
fun CreditsDocumentScreen(onBack: () -> Unit) {
    val context = LocalContext.current
    val markdown = remember(context) { loadCreditsMarkdown(context.resources) }
    Column(
        modifier = Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(20.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp)
    ) {
        Text(
            "Bildnachweise",
            style = MaterialTheme.typography.headlineSmall.copy(fontFamily = SpectralReadingFamily)
        )
        if (markdown == null) {
            Text(
                "Das hat gerade nicht geklappt. Versuch es gleich nochmal.",
                style = MaterialTheme.typography.bodyMedium.copy(
                    fontFamily = SpectralReadingFamily,
                    lineHeight = 26.sp
                )
            )
        } else {
            parseCreditsMarkdown(markdown).forEach { line ->
                Text(
                    line.text,
                    style = when (line.level) {
                        1 -> MaterialTheme.typography.headlineSmall.copy(fontFamily = SpectralReadingFamily)
                        2 -> MaterialTheme.typography.titleLarge.copy(fontFamily = SpectralReadingFamily)
                        3 -> MaterialTheme.typography.titleMedium.copy(fontFamily = SpectralReadingFamily)
                        else -> MaterialTheme.typography.bodyMedium.copy(
                            fontFamily = SpectralReadingFamily,
                            lineHeight = 26.sp
                        )
                    }
                )
            }
        }
        Button(onClick = onBack) { Text("Zurück") }
    }
}

@Composable
fun LegalDocumentScreen(documentId: String, onBack: () -> Unit) {
    if (isCreditsDocument(documentId)) {
        CreditsDocumentScreen(onBack = onBack)
        return
    }
    val doc = legalDoc(documentId)
    Column(
        modifier = Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(20.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp)
    ) {
        Text(
            doc.title,
            style = MaterialTheme.typography.headlineSmall.copy(fontFamily = SpectralReadingFamily)
        )
        Text(
            doc.body,
            style = MaterialTheme.typography.bodyMedium.copy(
                fontFamily = SpectralReadingFamily,
                lineHeight = 26.sp
            )
        )
        Button(onClick = onBack) { Text("Zurück") }
    }
}
