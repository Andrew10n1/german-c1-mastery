package com.example.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.verticalScroll
import androidx.compose.ui.draw.clip
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateMapOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.domain.vocabulary.Flashcard
import com.example.domain.vocabulary.FlashcardStore
import com.example.domain.vocabulary.VocabImport
import com.example.domain.vocabulary.VocabPlacement
import com.example.domain.vocabulary.VocabularyFrequencyRanker
import com.example.ui.ds.DaylightLabel
import com.example.ui.ds.HubAccent
import com.example.ui.ds.ImmersiveButton
import com.example.ui.ds.PaletteB
import com.example.ui.ds.daylightSerif

/** Vocabulary placement and word-list import, opened from the flashcard overview (11 Dec 2026). */
private val ToolOnDark = PaletteB.TextPrimary
private val ToolSoft = Color.White.copy(alpha = 0.84f)
private val ToolAcc = HubAccent.Wortschatz

@Composable
internal fun VocabPlacementScreen(deck: List<Flashcard>, ranker: VocabularyFrequencyRanker?, store: FlashcardStore, today: Long, onDone: () -> Unit, onBack: () -> Unit) {
    val sampled = remember(deck, ranker) { ranker?.let { VocabPlacement.sample(deck, it) }.orEmpty() }
    val answers = remember { mutableStateMapOf<String, Boolean>() }
    Column(Modifier.fillMaxSize().padding(horizontal = 20.dp, vertical = 16.dp).testTag("vocab_placement")) {
        Text("EINSTUFUNG", style = DaylightLabel, color = ToolSoft)
        Spacer(Modifier.height(16.dp))
        when {
            ranker == null || sampled.isEmpty() -> {
                Text("Die Einstufung ist gerade nicht verfügbar.", style = DaylightLabel.copy(letterSpacing = 0.sp), color = ToolSoft)
                Spacer(Modifier.height(16.dp))
                ImmersiveButton("Zurück", onBack, "vocab_placement_back", accent = ToolAcc)
            }
            answers.size < sampled.size -> {
                val step = answers.size
                val card = sampled[step]
                Text("${step + 1} von ${sampled.size}", style = DaylightLabel.copy(letterSpacing = 0.sp), color = ToolSoft, modifier = Modifier.testTag("vocab_placement_progress"))
                Spacer(Modifier.height(24.dp))
                Text(card.expression, style = daylightSerif(34.sp), color = ToolOnDark, modifier = Modifier.testTag("vocab_placement_word"))
                Spacer(Modifier.height(8.dp))
                Text("Kennst du dieses Wort?", style = DaylightLabel.copy(letterSpacing = 0.sp), color = ToolSoft)
                Spacer(Modifier.weight(1f))
                ImmersiveButton("Kenne ich", { answers[card.id] = true }, "vocab_placement_known", accent = ToolAcc)
                Spacer(Modifier.height(12.dp))
                ImmersiveButton("Kenne ich nicht", { answers[card.id] = false }, "vocab_placement_unknown", primary = false, accent = ToolAcc)
                Spacer(Modifier.height(12.dp))
                ImmersiveButton("Abbrechen", onBack, "vocab_placement_cancel", primary = false, accent = ToolAcc)
            }
            else -> {
                val result = remember(answers.size) { VocabPlacement.result(answers.toMap(), sampled, ranker) }
                Text(
                    if (result.knownUpTo == 0) "Die häufigsten Wörter sind für dich noch neu."
                    else "Du kennst etwa die ersten ${result.knownUpTo} häufigsten Wörter.",
                    style = daylightSerif(26.sp), color = ToolOnDark, modifier = Modifier.testTag("vocab_placement_result")
                )
                Spacer(Modifier.height(12.dp))
                Text(
                    "Grobe Schätzung aus ${sampled.size} Wörtern. Bekannte Wörter starten im Training auf Stufe 2 und kommen später wieder.",
                    style = DaylightLabel.copy(letterSpacing = 0.sp, lineHeight = 18.sp), color = ToolSoft
                )
                Spacer(Modifier.weight(1f))
                ImmersiveButton("Übernehmen", {
                    VocabPlacement.seedStates(answers.toMap(), store.load(), today).forEach { (id, state) -> store.save(id, state) }
                    onDone()
                }, "vocab_placement_apply", accent = ToolAcc)
                Spacer(Modifier.height(12.dp))
                ImmersiveButton("Verwerfen", onBack, "vocab_placement_discard", primary = false, accent = ToolAcc)
            }
        }
    }
}

@Composable
internal fun VocabImportScreen(deck: List<Flashcard>, store: FlashcardStore, today: Long, onDone: () -> Unit, onBack: () -> Unit) {
    var text by rememberSaveable { mutableStateOf("") }
    var outcome by remember { mutableStateOf<VocabImport.Outcome?>(null) }
    Column(Modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(horizontal = 20.dp, vertical = 16.dp).testTag("vocab_import")) {
        Text("LISTE IMPORTIEREN", style = DaylightLabel, color = ToolSoft)
        Spacer(Modifier.height(12.dp))
        Text(
            "Ein Wort pro Zeile oder mit Komma getrennt. Wörter aus unserer Bibliothek kommen in dein Training.",
            style = DaylightLabel.copy(letterSpacing = 0.sp, lineHeight = 18.sp), color = ToolSoft
        )
        Spacer(Modifier.height(16.dp))
        Box(
            Modifier.fillMaxWidth().heightIn(min = 160.dp).clip(RoundedCornerShape(12.dp))
                .background(Color.White.copy(alpha = 0.06f)).padding(12.dp)
        ) {
            BasicTextField(
                value = text,
                onValueChange = { text = it; outcome = null },
                textStyle = daylightSerif(18.sp).copy(color = ToolOnDark),
                cursorBrush = SolidColor(com.example.ui.screens.AccentText),
                modifier = Modifier.fillMaxWidth().semantics { contentDescription = "Wortliste" }.testTag("vocab_import_input")
            )
        }
        Spacer(Modifier.height(12.dp))
        ImmersiveButton("Abgleichen", { outcome = VocabImport.match(VocabImport.parse(text), deck) }, "vocab_import_check", accent = ToolAcc)
        outcome?.let { o ->
            Spacer(Modifier.height(20.dp))
            Text("${o.matched.size} in der Bibliothek gefunden", style = daylightSerif(22.sp), color = ToolOnDark, modifier = Modifier.testTag("vocab_import_matched"))
            if (o.unmatched.isNotEmpty()) {
                Spacer(Modifier.height(8.dp))
                Text(
                    "Nicht in der Bibliothek: ${o.unmatched.joinToString(", ")}. Diese Wörter werden Karten, wenn du sie in einem Text antippst und speicherst.",
                    style = DaylightLabel.copy(letterSpacing = 0.sp, lineHeight = 18.sp), color = ToolSoft, modifier = Modifier.testTag("vocab_import_unmatched")
                )
            }
            if (o.matched.isNotEmpty()) {
                Spacer(Modifier.height(16.dp))
                ImmersiveButton("In den Lauf aufnehmen", {
                    VocabImport.adopt(o.matched, store.load(), today).forEach { (id, state) -> store.save(id, state) }
                    onDone()
                }, "vocab_import_apply", accent = ToolAcc)
            }
        }
        Spacer(Modifier.height(16.dp))
        ImmersiveButton("Zurück", onBack, "vocab_import_back", primary = false, accent = ToolAcc)
    }
}
