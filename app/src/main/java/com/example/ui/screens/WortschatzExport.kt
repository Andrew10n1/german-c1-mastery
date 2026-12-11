package com.example.ui.screens

import android.content.Context
import android.net.Uri
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.dp
import com.example.data.local.SavedWordReviewItem
import com.example.domain.engine.AnkiCard
import com.example.domain.engine.AnkiExport
import com.example.export.AnkiApkgImport
import com.example.ui.ds.AppButton
import com.example.ui.ds.SonareColor
import com.example.ui.ds.AppButtonStyle
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

internal fun ankiImportErrorDe(message: String?): String = message?.takeIf { text ->
    listOf("Dieses Paket", "Keine", "Das Paket", "Die Sammlung", "Die entpackte Sammlung").any { text.startsWith(it) }
} ?: "Der Import hat nicht geklappt. Ist das eine Anki-Datei (.apkg)?"

/** Saved word to Anki card. The source title and link travel with every card; model-made entries say so. */
internal fun SavedWordReviewItem.toAnkiCard(): AnkiCard {
    val w = word
    // Only AI-produced content carries the "modellgeschätzt" label (merge-lane review, 10 Dec 2026):
    // a non-blank provenance alone is not enough - imported Anki words say "anki-import" and are human-made.
    val modelMade = w.provenance.startsWith("AI_") || w.provenance == "gemini"
    val credit = buildList {
        if (w.sourceTitle.isNotBlank()) add(w.sourceTitle.trim())
        if (!w.sourceUrl.isNullOrBlank()) add(w.sourceUrl!!.trim())
        if (modelMade) add("modellgeschätzt")
    }.joinToString(" · ")
    return AnkiCard(
        front = w.lemma.ifBlank { w.word },
        back = listOf(w.translation, w.meaningDe).filter { it.isNotBlank() }.joinToString("\n"),
        example = w.exampleDe.ifBlank { w.contextSentence },
        sourceCredit = credit,
        dueAtMs = nextReviewAt,
        tags = listOf("Sonare", w.registerDe, if (modelMade) "modellgeschaetzt" else "")
    )
}

/** Writes the TSV to a SAF document [uri]; returns the number of cards written. Throws on I/O failure. */
internal suspend fun writeAnkiExport(context: Context, uri: Uri, words: List<SavedWordReviewItem>): Int =
    withContext(Dispatchers.IO) {
        val cards = words.map { it.toAnkiCard() }
        val out = context.contentResolver.openOutputStream(uri, "wt") ?: error("Datei nicht beschreibbar")
        out.use { it.write(AnkiExport.build(cards).toByteArray(Charsets.UTF_8)) }
        AnkiExport.exportable(cards).size
    }

/** "Für Anki exportieren": system file picker (no storage permission), one tab-separated file, honest count afterwards. */
@Composable
internal fun WortschatzExportRow(words: List<SavedWordReviewItem>, modifier: Modifier = Modifier) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    var message by remember { mutableStateOf<String?>(null) }
    var error by remember { mutableStateOf(false) }
    val launcher = rememberLauncherForActivityResult(ActivityResultContracts.CreateDocument("text/tab-separated-values")) { uri ->
        if (uri != null) scope.launch {
            try {
                message = AnkiExport.summaryDe(writeAnkiExport(context, uri, words)); error = false
            } catch (e: Exception) {
                message = "Der Export hat nicht geklappt."; error = true
            }
        }
    }
    // The back-side language is asked before the picker opens: a deck carries no language
    // metadata, so Sonare never guesses it (owner review, 10 Dec 2026).
    var pendingImportLanguage by remember { mutableStateOf<String?>(null) }
    val importLauncher = rememberLauncherForActivityResult(ActivityResultContracts.OpenDocument()) { uri ->
        val language = pendingImportLanguage
        pendingImportLanguage = null
        if (uri != null && language != null) scope.launch {
            try {
                val r = withContext(Dispatchers.IO) { AnkiApkgImport.importIntoVocabulary(context, uri, language) }
                message = buildString {
                    append("${r.imported} neue Wörter importiert.")
                    if (r.duplicates > 0) append(" ${r.duplicates} bereits importiert.")
                    if (r.skipped > 0) append(" ${r.skipped} ohne Vorder- oder Rückseite übersprungen.")
                }
                error = false
            } catch (e: Exception) {
                // Known import errors carry learner-readable German (corrupt collection, no collection);
                // anything unexpected gets the generic line.
                message = ankiImportErrorDe(e.message)
                error = true
            }
        }
    }
    Column(modifier, verticalArrangement = Arrangement.spacedBy(6.dp)) {
        AppButton(
            text = "Für Anki exportieren",
            onClick = { message = null; launcher.launch(AnkiExport.fileName(System.currentTimeMillis())) },
            style = AppButtonStyle.Secondary,
            enabled = words.isNotEmpty(),
            tag = "wortschatz_anki_export_btn"
        )
        AppButton(
            text = "Anki-Paket (.apkg) importieren",
            onClick = { message = null; pendingImportLanguage = "" },
            style = AppButtonStyle.Secondary,
            tag = "wortschatz_anki_import_btn"
        )
        if (pendingImportLanguage != null) {
            Text(
                text = "Auf welcher Sprache sind die Rückseiten?",
                style = MaterialTheme.typography.bodySmall,
                color = Color.White.copy(alpha = 0.78f),
                modifier = Modifier.testTag("wortschatz_anki_import_language_prompt")
            )
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                AppButton(
                    text = "Englisch",
                    onClick = { pendingImportLanguage = "English"; importLauncher.launch(arrayOf("*/*")) },
                    style = AppButtonStyle.Secondary,
                    tag = "wortschatz_anki_import_en_btn"
                )
                AppButton(
                    text = "Deutsch",
                    onClick = { pendingImportLanguage = "German"; importLauncher.launch(arrayOf("*/*")) },
                    style = AppButtonStyle.Secondary,
                    tag = "wortschatz_anki_import_de_btn"
                )
            }
        }
        Text(
            text = message ?: "Export: eine Textdatei mit Wort, Übersetzung, Beispiel, Quelle und Fälligkeit für Anki. Import: ein Anki-Paket (.apkg) landet als neue Wörter in deiner Wiederholung.",
            style = MaterialTheme.typography.bodySmall,
            color = if (error) SonareColor.ErrorText else SonareColor.TextSecondary,
            modifier = Modifier.testTag("wortschatz_anki_export_message")
        )
    }
}
