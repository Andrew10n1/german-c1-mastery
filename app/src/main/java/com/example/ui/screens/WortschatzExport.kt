package com.example.ui.screens

import android.content.Context
import android.net.Uri
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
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
import com.example.ui.ds.AppButton
import com.example.ui.ds.AppButtonStyle
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

/** Saved word to Anki card. The source title and link travel with every card; model-made entries say so. */
internal fun SavedWordReviewItem.toAnkiCard(): AnkiCard {
    val w = word
    val modelMade = w.provenance.isNotBlank()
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
    Column(modifier, verticalArrangement = Arrangement.spacedBy(6.dp)) {
        AppButton(
            text = "Für Anki exportieren",
            onClick = { message = null; launcher.launch(AnkiExport.fileName(System.currentTimeMillis())) },
            style = AppButtonStyle.Secondary,
            enabled = words.isNotEmpty(),
            tag = "wortschatz_anki_export_btn"
        )
        Text(
            text = message ?: "Eine Textdatei mit Wort, Übersetzung, Beispiel, Quelle und Fälligkeit. In Anki: Datei > Importieren.",
            style = MaterialTheme.typography.bodySmall,
            color = if (error) Color(0xFFFFB4A8) else Color.White.copy(alpha = 0.78f),
            modifier = Modifier.testTag("wortschatz_anki_export_message")
        )
    }
}
