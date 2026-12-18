package com.example.legal

import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.R
import com.example.ui.ds.DsBackAction
import com.example.ui.ds.Immersive
import com.example.ui.ds.LocalSonareReveal
import com.example.ui.ds.SonareColor
import com.example.ui.ds.SonareMotion
import com.example.ui.ds.daylightSerif
import com.example.ui.screens.EditorialCityWindow
import com.example.ui.screens.LocalEditorialCityFrame
import com.example.ui.theme.SpectralReadingFamily
import com.example.ui.theme.renderAnimationsStatic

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
Stand: 7. Dezember 2026

Diese App ist privat und wird nicht veröffentlicht. Sie verarbeitet deine Daten ausschließlich lokal auf deinem Gerät, sofern unten nichts anderes steht.

1. Welche Daten die App verarbeitet
• Lernfortschritt, Notizen und gespeicherte Wörter: nur lokal in einer Datenbank auf deinem Gerät. Sie werden nicht an Dritte übertragen.
• Sprachaufnahmen – lokale Erkennung (Nachsprechen, Podcast-Transkription): werden auf dem Gerät verarbeitet. Für die lokale Erkennung lädt die App – nur wenn du es ausdrücklich auslöst – ein Sprachmodell (Whisper Small, ca. 190 MB) von Hugging Face herunter; dabei wird deine IP-Adresse an Hugging Face übermittelt. Die Erkennung selbst läuft danach vollständig auf dem Gerät. Aufnahmen werden nur gespeichert, wenn du das unter Profil → „Sprachaufnahmen lokal speichern“ aktiviert hast.
• Sprachaufnahmen – Live-Gespräch (Sprechtrainer): Wenn du ein Live-Gespräch startest, überträgt die App dein Mikrofon-Audio live an Google Gemini (Google LLC, USA) über die Gemini Live API – mit dem API-Schlüssel, den du selbst in den Profileinstellungen hinterlegt hast. Google transkribiert dabei deine Sprache und die Antworten des Gesprächspartners; die Gesprächsverläufe werden nur lokal auf deinem Gerät gespeichert. Ohne hinterlegten Schlüssel startet kein Live-Gespräch.
• Aussprachebewertung: Nach einer Live-Sprechrunde sendet die App die Aufnahme (als Audiodatei) und ihr Transkript zusätzlich an Google Gemini, um die Aussprache zu bewerten (Phonem-Analyse). Auch das geschieht nur mit deinem hinterlegten API-Schlüssel.
• KI-Textvorschläge: nur wenn du selbst einen API-Schlüssel (z. B. Google Gemini) hinterlegst, sendet die App Lern-Inhalte direkt an diesen Anbieter.

2. Keine Konten, keine Server
Die App betreibt keinen eigenen Server und erstellt kein Benutzerkonto. Es gibt keine Analyse- oder Werbe-Tracker.

3. Deine Daten löschen
Alle Lerndaten kannst du in der App unter Profil → „Alle Lerndaten löschen“ jederzeit selbst löschen.

4. Fotos, Stimmen und Texte
Die Quellen und Lizenzen der Fotos, Aufnahmen und Texte findest du unter Profil → „Bildnachweise“. Für einen Teil der Fotos ist die Lizenz dort noch nicht dokumentiert. Das Sprachmodell whisper.cpp ist unter der MIT-Lizenz veröffentlicht.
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

2. Kosten
Die App ist kostenlos und enthält keine Käufe oder Abonnements.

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
    LegalReadingFrame("Bildnachweise", "credits", onBack) {
        if (markdown == null) {
            Text(
                "Das hat gerade nicht geklappt. Versuch es gleich nochmal.",
                color = SonareColor.TextSecondary,
                style = MaterialTheme.typography.bodyMedium.copy(
                    fontFamily = SpectralReadingFamily,
                    lineHeight = 26.sp
                )
            )
        } else {
            parseCreditsMarkdown(markdown).forEach { line ->
                Text(
                    line.text,
                    color = SonareColor.TextPrimary,
                    modifier = if (line.level > 0) Modifier.semantics { heading() } else Modifier,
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
    }
}

@Composable
fun LegalDocumentScreen(documentId: String, onBack: () -> Unit) {
    if (isCreditsDocument(documentId)) {
        CreditsDocumentScreen(onBack = onBack)
        return
    }
    val doc = legalDoc(documentId)
    LegalReadingFrame(doc.title, documentId, onBack) {
        Text(doc.body, style = MaterialTheme.typography.bodyMedium.copy(
            fontFamily = SpectralReadingFamily, lineHeight = 26.sp), color = SonareColor.TextPrimary)
    }
}

/** Keep the way back in view, but let text and large type dictate the document length. */
@Composable
private fun LegalReadingFrame(title: String, documentId: String, onBack: () -> Unit, content: @Composable ColumnScope.() -> Unit) {
    val camera = LocalEditorialCityFrame.current
    val scroll = rememberScrollState()
    val reveal = LocalSonareReveal.current && !renderAnimationsStatic
    val depth = animateFloatAsState(if (scroll.value > 12) .66f else .34f,
        tween(if (reveal) 420 else 0, easing = SonareMotion.EaseEnter), label = "sonare_legal_edition_depth")
    Box(Modifier.fillMaxSize().background(Immersive.Base).testTag("legal_document")) {
        if (camera != null) {
            EditorialCityWindow(camera, Modifier.fillMaxWidth().height(196.dp), ink = Immersive.Base,
                grade = .83f, exposeWitnessTag = false, chapterDepth = depth)
        }
        Column(Modifier.align(Alignment.TopCenter).widthIn(max = 620.dp).fillMaxSize().statusBarsPadding()) {
            DsBackAction(text = "Zurück", onClick = onBack, testTag = "legal_back")
            Column(Modifier.fillMaxWidth().weight(1f).verticalScroll(scroll).padding(horizontal = 24.dp, vertical = 16.dp)
                .testTag("legal_text_$documentId"), verticalArrangement = Arrangement.spacedBy(16.dp)) {
                Text(title, style = daylightSerif(39.sp, lineHeightEm = 1.08f), color = SonareColor.TextPrimary,
                    modifier = Modifier.semantics { heading() }.testTag("legal_heading"))
                content()
            }
        }
    }
}
