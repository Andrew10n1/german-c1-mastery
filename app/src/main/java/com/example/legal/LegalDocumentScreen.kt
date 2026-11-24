package com.example.legal

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Button
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp

/**
 * Static legal documents shipped in the app: privacy policy, Impressum (required
 * for a commercial app operated from Germany) and terms of use. Play also needs a
 * hosted privacy-policy URL; deploy docs/legal-pages/index.html for that.
 */
data class LegalDoc(val title: String, val body: String)

private val privacyPolicy = LegalDoc(
    title = "Datenschutzerklärung",
    body = """
Stand: 24. November 2026

Diese App verarbeitet Ihre Daten ausschließlich lokal auf Ihrem Gerät, sofern unten nichts anderes steht.

1. Verantwortlicher
[Anbieterangaben werden vor einer Veröffentlichung ergänzt]
E-Mail: [E-Mail wird ergänzt]

2. Welche Daten die App verarbeitet
• Lernfortschritt, Notizen und gespeicherte Wörter: nur lokal in einer Datenbank auf Ihrem Gerät. Sie werden nicht an uns oder Dritte übertragen.
• Sprachaufnahmen (Sprechtrainer, Schattenlesen): werden auf dem Gerät verarbeitet. Für die lokale Erkennung lädt die App ein Sprachmodell (Whisper) von Hugging Face herunter; dabei wird Ihre IP-Adresse an Hugging Face übermittelt.
• KI-Textvorschläge: nur wenn Sie selbst einen API-Schlüssel (z. B. Google Gemini) hinterlegen, sendet die App Lern-Inhalte direkt an diesen Anbieter. Wir haben keinen Zugriff auf diesen Schlüssel oder Ihre Anfragen.
• Kaufdaten: Käufe werden von Google Play abgewickelt. Wir sehen nur, ob ein Kauf aktiv ist, nicht Ihre Zahlungsmittel.

3. Keine Konten, keine Server
Die App betreibt keinen eigenen Server und erstellt kein Benutzerkonto. Es gibt keine Analyse- oder Werbe-Tracker.

4. Ihre Rechte
Da wir keine personenbezogenen Daten auf Servern speichern, können wir Ihre Daten nicht einsehen oder löschen. Alle Lern-Daten können Sie in der App unter Profil → „Alle Lern-Daten löschen“ jederzeit selbst löschen. Für Fragen: [E-Mail wird ergänzt]

5. Rechte Dritter
Die von der App genutzten Fotoquellen (Pixabay) und Sprachmodelle (whisper.cpp, CC0/Open Source) sind frei lizenziert; Quellenangaben finden Sie im App-Ordner „CREDITS“.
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
Die Inhalte werden mit Sorgfalt erstellt, Fehler bleiben gleichwohl möglich. Die Haftung richtet sich nach den gesetzlichen Vorschriften; für eine lekale Haftungserweiterung bestehen keine Vereinbarungen.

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

@Composable
fun LegalDocumentScreen(documentId: String, onBack: () -> Unit) {
    val doc = legalDoc(documentId)
    Column(
        modifier = Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(20.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        Text(doc.title, style = MaterialTheme.typography.headlineSmall)
        Text(doc.body, style = MaterialTheme.typography.bodyMedium)
        Button(onClick = onBack) { Text("Zurück") }
    }
}
