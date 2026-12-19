package com.example.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.*
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.ui.components.SentenceTranslationUiState
import com.example.ui.ds.daylightSerif

// Scope the approved card palette to vocabulary; other screens retain their own theme.
private val Canvas = Color(0xFF101118)
private val Panel = Color(0xFF1C1E2B)
private val Well = Color(0xFF2D3043)
private val Rule = Color(0xFF2B2D3D)
private val Ivory = Color(0xFFF8F1E7)
private val Muted = Color(0xFFC2BFCE)
private val Violet = Color(0xFFCABDFF)
private val Progress = Color(0xFF5AD395)
internal const val VOCAB_SESSION_SIZE = 10

/** Label for vocabulary meanings: written by a model, not checked by a person (owner rule 1). */
internal const val VOCAB_MEANING_PROVENANCE = "Bedeutung modellgeschätzt"

internal data class VocabClozeContent(
    val masked: String?, val answer: String, val meaning: String, val grammar: String?,
    val translation: String? = null, val contextDe: String? = null, val contextEn: String? = null,
    val meaningFromSavedWord: Boolean = false
)

@OptIn(ExperimentalLayoutApi::class)
@Composable
internal fun VocabClozeCard(
    content: VocabClozeContent, position: Int, total: Int, typed: String, onTyped: (String) -> Unit,
    onCheck: () -> Unit, onLearn: () -> Unit, onHome: () -> Unit, onMic: () -> Unit,
    modifier: Modifier = Modifier, micActive: Boolean = false, micMessage: String? = null,
    sentenceTranslation: SentenceTranslationUiState = SentenceTranslationUiState.Hidden,
    onTranslate: (() -> Unit)? = null,
    insideEditorialRoom: Boolean = false
) {
    var expanded by rememberSaveable(content.masked, content.answer) { mutableStateOf(true) }
    var contextExpanded by rememberSaveable(content.masked, content.answer) { mutableStateOf(false) }
    var serif by rememberSaveable { mutableStateOf(true) }
    var menu by remember { mutableStateOf(false) }
    var firstLetter by rememberSaveable(content.masked, content.answer) { mutableStateOf(false) }
    Column(modifier.fillMaxSize().then(if (insideEditorialRoom) Modifier else Modifier.background(Canvas)).imePadding()) {
        FlashcardRoundHeader(position, total, onHome) {
            Box {
                IconButton({ menu = true }, modifier = Modifier.size(48.dp).testTag("vocab_options")) {
                    Icon(Icons.Rounded.MoreVert, "Optionen", tint = Ivory)
                }
                DropdownMenu(menu, { menu = false }) {
                    DropdownMenuItem(text = { Text("Ersten Buchstaben zeigen") }, onClick = { firstLetter = true; menu = false })
                    DropdownMenuItem(text = { Text("Sitzung verlassen") }, onClick = { menu = false; onHome() })
                }
            }
        }
        Column(Modifier.weight(1f).fillMaxWidth().verticalScroll(rememberScrollState()).padding(horizontal = 16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
            VocabPanel(Modifier.testTag("flashcards_card"), prompt = true) {
                Row(horizontalArrangement = Arrangement.spacedBy(4.dp), modifier = Modifier.clearAndSetSemantics { }) {
                    val cueCount = ((position.coerceAtLeast(1) * 5 + total.coerceAtLeast(1) - 1) / total.coerceAtLeast(1)).coerceIn(1, 5)
                    repeat(5) { n -> Box(Modifier.width(10.dp).height(3.dp).clip(RoundedCornerShape(4.dp)).background(if (n < cueCount) Violet.copy(alpha = .72f) else Well)) }
                }
                Spacer(Modifier.height(14.dp))
                val display = if (serif) daylightSerif(24.sp, lineHeightEm = 1.1f) else TextStyle(fontSize = 22.sp, lineHeight = 28.sp)
                val pieces = content.masked?.split(Regex("_+"), limit = 2)?.takeIf { it.size == 2 }
                FlowRow(horizontalArrangement = Arrangement.spacedBy(5.dp), verticalArrangement = Arrangement.spacedBy(5.dp), modifier = Modifier.fillMaxWidth().testTag("flashcards_prompt")) {
                    if (pieces != null) pieces.first().trim().split(Regex("\\s+")).filter(String::isNotBlank).forEach { Text(it, style = display, color = Ivory, modifier = Modifier.align(Alignment.CenterVertically)) }
                    BasicTextField(value = typed, onValueChange = { onTyped(it.take(120)) }, singleLine = true,
                        textStyle = display.copy(color = Ivory, textAlign = TextAlign.Center), cursorBrush = SolidColor(Violet),
                        keyboardOptions = KeyboardOptions(imeAction = ImeAction.Done), keyboardActions = KeyboardActions(onDone = { onCheck() }),
                        modifier = Modifier.widthIn(min = if (pieces == null) 220.dp else 105.dp, max = 270.dp).heightIn(min = 48.dp)
                            .align(Alignment.CenterVertically).clip(RoundedCornerShape(5.dp)).background(Color(0xFF2E2B41))
                            .border(1.dp, Violet.copy(alpha = .48f), RoundedCornerShape(5.dp))
                            .semantics { contentDescription = "Fehlendes Wort eintippen" }.testTag("flashcards_input"),
                        decorationBox = { inner -> Box(Modifier.padding(horizontal = 9.dp, vertical = 3.dp), contentAlignment = Alignment.Center) {
                            if (typed.isBlank()) Text(vocabLetterMask(content.answer, firstLetter), style = display, color = Violet,
                                modifier = Modifier.clearAndSetSemantics { }, maxLines = 1, softWrap = false)
                            inner()
                        } })
                    if (pieces != null) pieces.last().trim().split(Regex("\\s+")).filter(String::isNotBlank).forEach { Text(it, style = display, color = Ivory, modifier = Modifier.align(Alignment.CenterVertically)) }
                }
                content.grammar?.takeIf(String::isNotBlank)?.let {
                    Spacer(Modifier.height(10.dp))
                    Surface(color = Color(0xFF2A253B), shape = RoundedCornerShape(6.dp), modifier = Modifier.testTag("vocab_grammar")) {
                        Text(it, modifier = Modifier.padding(horizontal = 9.dp, vertical = 4.dp), fontSize = 12.sp, fontWeight = FontWeight.SemiBold, color = Violet)
                    }
                }
            }
            VocabPanel {
                Row(Modifier.fillMaxWidth().heightIn(min = 48.dp).clickable(role = Role.Button, onClickLabel = if (expanded) "Satzübersetzung ausblenden" else "Satzübersetzung anzeigen") { expanded = !expanded }
                    .semantics { stateDescription = if (expanded) "Ausgeklappt" else "Eingeklappt" }.testTag("vocab_toggle_translation"), verticalAlignment = Alignment.CenterVertically) {
                    Column(Modifier.weight(1f)) {
                        Text(content.meaning.ifBlank { "Keine Wortbedeutung hinterlegt" }, color = Ivory, fontSize = 16.sp, fontWeight = FontWeight.SemiBold)
                        // 12 Dec 2026 (owner rule 1): the bundled meanings are machine-written, so they carry the honest label.
                        if (content.meaning.isNotBlank()) Text(
                            if (content.meaningFromSavedWord) "Aus deinen gespeicherten Wörtern" else VOCAB_MEANING_PROVENANCE,
                            color = Muted, fontSize = 11.sp, modifier = Modifier.testTag("vocab_meaning_provenance"))
                    }
                    Icon(if (expanded) Icons.Rounded.ExpandLess else Icons.Rounded.ExpandMore, null, tint = Ivory, modifier = Modifier.size(18.dp))
                }
                if (expanded) {
                    val translation = content.translation?.takeIf(String::isNotBlank)
                    Spacer(Modifier.height(1.dp))
                    when {
                        translation != null -> Text(translation, color = Muted, fontSize = 14.sp, modifier = Modifier.testTag("vocab_translation"))
                        sentenceTranslation is SentenceTranslationUiState.Ready -> {
                            Text(sentenceTranslation.translation, color = Muted, fontSize = 14.sp, modifier = Modifier.testTag("vocab_translation"))
                            Text("KI-Übersetzung", color = Muted, fontSize = 11.sp)
                        }
                        sentenceTranslation is SentenceTranslationUiState.Loading -> Text("Übersetzung lädt …", color = Muted, fontSize = 14.sp)
                        onTranslate != null -> {
                            if (sentenceTranslation is SentenceTranslationUiState.Failed) Text("Übersetzung gerade nicht verfügbar.", color = Muted, fontSize = 14.sp)
                            TextButton(onTranslate, modifier = Modifier.testTag("vocab_translate"), contentPadding = PaddingValues(0.dp)) {
                                Text("Satz mit KI übersetzen", color = Violet)
                            }
                        }
                        else -> Text("Keine Satzübersetzung hinterlegt.", color = Muted, fontSize = 14.sp, modifier = Modifier.testTag("vocab_translation"))
                    }
                }
                content.contextDe?.takeIf(String::isNotBlank)?.let { example ->
                    Spacer(Modifier.height(6.dp))
                    HorizontalDivider(color = Rule)
                    Row(Modifier.fillMaxWidth().heightIn(min = 48.dp)
                        .clickable(role = Role.Button) { contextExpanded = !contextExpanded }
                        .semantics { stateDescription = if (contextExpanded) "Ausgeklappt" else "Eingeklappt" }
                        .testTag("vocab_toggle_context"), verticalAlignment = Alignment.CenterVertically) {
                        Text("Formen im Kontext", color = Violet, fontSize = 12.sp, fontWeight = FontWeight.SemiBold, modifier = Modifier.weight(1f))
                        Icon(if (contextExpanded) Icons.Rounded.ExpandLess else Icons.Rounded.ExpandMore, null, tint = Violet, modifier = Modifier.size(18.dp))
                    }
                    if (contextExpanded) {
                        Text(example, style = daylightSerif(20.sp), color = Ivory, modifier = Modifier.testTag("vocab_context"))
                        content.contextEn?.let { en -> Spacer(Modifier.height(4.dp)); Text(en, color = Muted, fontSize = 13.sp) }
                    }
                }
            }
            micMessage?.let { Text(it, color = Muted, style = MaterialTheme.typography.bodySmall,
                modifier = Modifier.padding(8.dp).semantics { liveRegion = LiveRegionMode.Polite }) }
            Spacer(Modifier.height(6.dp))
        }
        Row(Modifier.fillMaxWidth().background(Panel).navigationBarsPadding().padding(horizontal = 7.dp, vertical = 5.dp), verticalAlignment = Alignment.CenterVertically) {
            IconButton(onMic, modifier = Modifier.size(48.dp).testTag("vocab_mic")) { Icon(if (micActive) Icons.Rounded.MicOff else Icons.Rounded.Mic, if (micActive) "Aufnahme stoppen" else "Antwort sprechen", tint = Ivory) }
            TextButton({ serif = !serif }, modifier = Modifier.size(48.dp).semantics { contentDescription = "Schrift umschalten" }.testTag("vocab_script"), contentPadding = PaddingValues(0.dp)) { Text("Äß", color = if (serif) Ivory else Violet, fontWeight = FontWeight.Bold, fontSize = 17.sp) }
            Spacer(Modifier.width(6.dp))
            Button(onClick = if (typed.isBlank()) onLearn else onCheck, modifier = Modifier.weight(1f).heightIn(min = 48.dp).testTag("vocab_learn"),
                shape = RoundedCornerShape(50), colors = ButtonDefaults.buttonColors(containerColor = Ivory, contentColor = Panel), contentPadding = PaddingValues(horizontal = 13.dp, vertical = 7.dp)) {
                Text(if (typed.isBlank()) "Wort ansehen" else "Prüfen", fontWeight = FontWeight.SemiBold, textAlign = TextAlign.Center)
            }
        }
    }
}

/** The same back target and position rail stay put while the review changes phase. */
@Composable
internal fun FlashcardRoundHeader(position: Int, total: Int, onBack: () -> Unit, enabled: Boolean = true,
    trailing: (@Composable () -> Unit)? = null) {
    val fraction = (position.toFloat() / total.coerceAtLeast(1)).coerceIn(0f, 1f)
    Row(Modifier.fillMaxWidth().padding(horizontal = 5.dp, vertical = 6.dp), verticalAlignment = Alignment.CenterVertically) {
        IconButton(onBack, enabled = enabled, modifier = Modifier.size(48.dp).testTag("flashcards_back")) {
            Icon(Icons.Rounded.Close, "Sitzung beenden", tint = if (enabled) Ivory else Muted.copy(alpha = .55f))
        }
        Column(Modifier.weight(1f).padding(start = 19.dp, end = 8.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
            Text("Karte $position von $total", color = Muted, fontSize = 12.sp, modifier = Modifier.testTag("flashcards_progress"))
            Box(Modifier.fillMaxWidth().height(6.dp).clip(RoundedCornerShape(10.dp)).background(Well)
                .clearAndSetSemantics { }) {
                Box(Modifier.fillMaxWidth(fraction).fillMaxHeight().clip(RoundedCornerShape(10.dp)).background(Progress))
            }
        }
        if (trailing != null) trailing() else Spacer(Modifier.width(48.dp))
    }
}

@Composable
private fun VocabPanel(modifier: Modifier = Modifier, prompt: Boolean = false, content: @Composable ColumnScope.() -> Unit) {
    val shape = RoundedCornerShape(if (prompt) 16.dp else 9.dp)
    val surface = if (prompt) Brush.verticalGradient(listOf(Color(0xFF302941), Panel)) else Brush.verticalGradient(listOf(Panel, Panel))
    Column(modifier.fillMaxWidth().clip(shape).background(surface).border(1.dp, if (prompt) Violet.copy(alpha = .24f) else Rule, shape)
        .padding(horizontal = 14.dp, vertical = if (prompt) 14.dp else 8.dp), content = content)
}

internal fun vocabLetterMask(answer: String, showFirst: Boolean): String {
    var first = true
    return answer.map { char ->
        if (!char.isLetterOrDigit()) char else if (first) { first = false; if (showFirst) char else '–' } else '–'
    }.joinToString(" ")
}
