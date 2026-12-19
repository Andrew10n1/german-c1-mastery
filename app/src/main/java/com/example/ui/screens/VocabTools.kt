package com.example.ui.screens

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.LiveRegionMode
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.liveRegion
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.domain.vocabulary.Flashcard
import com.example.domain.vocabulary.VocabImport
import com.example.domain.vocabulary.VocabPlacement
import com.example.domain.vocabulary.VocabularyFrequencyRanker
import com.example.ui.ds.AppButton
import com.example.ui.ds.AppButtonStyle
import com.example.ui.ds.DaylightLabel
import com.example.ui.ds.Immersive
import com.example.ui.ds.SonareColor
import com.example.ui.ds.daylightSerif
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import kotlinx.coroutines.TimeoutCancellationException
import kotlinx.coroutines.launch
import kotlinx.coroutines.withTimeout

internal enum class VocabToolChapter(val position: Float) {
    PROMPT(.57f), PREVIEW(.72f), COMMIT(.84f), RETRY(.63f), RECEIPT(.96f)
}

@Composable
private fun VocabToolFrame(tag: String, onBack: () -> Unit, busy: Boolean, content: @Composable () -> Unit) {
    BackHandler { if (!busy) onBack() }
    Column(Modifier.fillMaxSize().imePadding().navigationBarsPadding().testTag(tag)) {
        Row(Modifier.fillMaxWidth().padding(horizontal = 12.dp, vertical = 6.dp), verticalAlignment = Alignment.CenterVertically) {
            AppButton("Zurück", onBack, style = AppButtonStyle.Secondary, enabled = !busy, tag = "${tag}_back", fullWidth = false)
        }
        Box(Modifier.fillMaxWidth().weight(1f)) { content() }
    }
}

@Composable
internal fun VocabPlacementScreen(deck: List<Flashcard>, ranker: VocabularyFrequencyRanker?, enroll: suspend (Set<String>, Int) -> Int,
    onDone: () -> Unit, onBack: () -> Unit, onChapter: (VocabToolChapter) -> Unit = {}) {
    val assessment by produceState<VocabPlacement.Assessment?>(null, deck, ranker) {
        value = ranker?.let { withContext(Dispatchers.Default) { VocabPlacement.prepare(deck, it) } }
    }
    var markedIds by rememberSaveable { mutableStateOf(arrayListOf<String>()) }
    var unknownIds by rememberSaveable { mutableStateOf(arrayListOf<String>()) }
    var lastBand by rememberSaveable { mutableStateOf<Int?>(null) }
    val answers = remember(markedIds, unknownIds) { (markedIds.map { it to true } + unknownIds.map { it to false }).toMap() }
    val question = assessment?.next(answers, lastBand)
    val scope = rememberCoroutineScope()
    var saving by remember { mutableStateOf(false) }
    var failed by rememberSaveable { mutableStateOf(false) }
    var receipt by rememberSaveable { mutableStateOf<Int?>(null) }
    val chapter = when {
        receipt != null -> VocabToolChapter.RECEIPT
        saving -> VocabToolChapter.COMMIT
        failed -> VocabToolChapter.RETRY
        question == null && answers.isNotEmpty() -> VocabToolChapter.PREVIEW
        else -> VocabToolChapter.PROMPT
    }
    LaunchedEffect(chapter) { onChapter(chapter) }
    VocabToolFrame("vocab_placement", onBack, saving) {
        val prepared = assessment
        when {
            ranker != null && prepared == null -> InsightLoading("Stichprobe wird vorbereitet …", tag = "vocab_placement_loading")
            prepared == null || (question == null && answers.isEmpty()) -> {
                Column(Modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(20.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
                    SbeKicker("Einstufung")
                    SbeTitle("Keine Stichprobe")
                    Text("Für diese Einstufung sind nicht genug passende Karten verfügbar.", color = SonareColor.TextSecondary)
                }
            }
            question == null -> {
                val known = markedIds.toSet()
                VocabPlacementResults(prepared.results(answers), saving, failed, onApply = {
                    if (!saving && known.isNotEmpty() && receipt == null) {
                        saving = true
                        failed = false
                        scope.launch {
                            try { receipt = withTimeout(10_000L) { enroll(known, VocabPlacement.SEED_DELAY_DAYS) } }
                            catch (_: TimeoutCancellationException) { failed = true }
                            catch (cancelled: CancellationException) { throw cancelled }
                            catch (_: Exception) { failed = true }
                            finally { saving = false }
                        }
                    }
                }, onDiscard = onBack, knownToEnroll = known.size, receipt = receipt, onFinish = onDone, embeddedInVocabRoom = true)
            }
            else -> {
                val card = question.card
                fun answer(known: Boolean) {
                    if (card.id in markedIds || card.id in unknownIds) return
                    if (known) markedIds = ArrayList(markedIds + card.id) else unknownIds = ArrayList(unknownIds + card.id)
                    lastBand = question.band
                }
                Column(Modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(20.dp), verticalArrangement = Arrangement.spacedBy(16.dp)) {
                    SbeKicker("Einstufung")
                    Text("Frage ${answers.size + 1}", style = DaylightLabel.copy(letterSpacing = 0.sp), color = SonareColor.TextSecondary,
                        modifier = Modifier.testTag("vocab_placement_progress"))
                    Text(card.expression, style = daylightSerif(36.sp), color = SonareColor.TextPrimary, modifier = Modifier.testTag("vocab_placement_word"))
                    Text("Kennst du diesen Ausdruck? Die Stichprobe beruht auf deiner Einschätzung.", color = SonareColor.TextSecondary)
                    AppButton("Kenne ich", { answer(true) }, tag = "vocab_placement_known")
                    AppButton("Kenne ich nicht", { answer(false) }, style = AppButtonStyle.Secondary, tag = "vocab_placement_unknown")
                }
            }
        }
    }
}

@Composable
internal fun VocabImportScreen(deck: List<Flashcard>, enroll: suspend (Set<String>, Int) -> Int, onDone: () -> Unit, onBack: () -> Unit,
    onChapter: (VocabToolChapter) -> Unit = {}) {
    var text by rememberSaveable { mutableStateOf("") }
    var checkedText by rememberSaveable { mutableStateOf<String?>(null) }
    var selected by rememberSaveable { mutableStateOf(arrayListOf<String>()) }
    val computed by produceState<Pair<String, VocabImport.Outcome>?>(null, checkedText, deck) {
        val checked = checkedText
        value = checked?.let { it to withContext(Dispatchers.Default) { VocabImport.preview(it, deck) } }
    }
    val outcome = computed?.takeIf { it.first == checkedText }?.second
    val checking = checkedText != null && outcome == null
    val scope = rememberCoroutineScope()
    var saving by remember { mutableStateOf(false) }
    var failed by rememberSaveable { mutableStateOf(false) }
    var receipt by rememberSaveable { mutableStateOf<Int?>(null) }
    val choices = outcome?.ambiguous.orEmpty()
    val possibleIds = choices.flatMap { it.cards }.map { it.id }.toSet()
    val ready = outcome?.matched.orEmpty().map { it.id }.toSet() + selected.filter { it in possibleIds }
    val chapter = when {
        receipt != null -> VocabToolChapter.RECEIPT
        saving -> VocabToolChapter.COMMIT
        failed -> VocabToolChapter.RETRY
        outcome != null -> VocabToolChapter.PREVIEW
        else -> VocabToolChapter.PROMPT
    }
    LaunchedEffect(chapter) { onChapter(chapter) }
    VocabToolFrame("vocab_import", onBack, saving) {
        Column(Modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(20.dp), verticalArrangement = Arrangement.spacedBy(14.dp)) {
            SbeKicker("Wortschatz")
            SbeTitle("Liste importieren")
            val saved = receipt
            if (saved != null) {
                VocabToolReceipt(saved, "Neue Karten sind ab heute fällig.", "vocab_import_done", onDone)
            } else {
                Text("Ein Ausdruck pro Zeile oder mit Komma getrennt.", color = SonareColor.TextSecondary)
                Box(Modifier.fillMaxWidth().heightIn(min = 145.dp).clip(RoundedCornerShape(15.dp)).background(Immersive.Surface2).padding(14.dp)) {
                    BasicTextField(value = text, onValueChange = {
                        if (!saving) { text = it; checkedText = null; selected = arrayListOf(); failed = false }
                    }, readOnly = saving, textStyle = daylightSerif(20.sp).copy(color = SonareColor.TextPrimary), cursorBrush = SolidColor(SonareColor.AccentText),
                        modifier = Modifier.fillMaxWidth().semantics { contentDescription = "Wortliste" }.testTag("vocab_import_input"))
                }
                AppButton("Abgleichen", { checkedText = text; selected = arrayListOf(); failed = false },
                    enabled = !saving && !checking && text.isNotBlank() && text.length <= 10_000,
                    style = if (outcome == null) AppButtonStyle.Primary else AppButtonStyle.Secondary, tag = "vocab_import_check")
                if (checking) InsightLoading("Liste wird abgeglichen …", tag = "vocab_import_loading")
                if (text.length > 10_000) Text("Die Liste ist zu lang. Prüfe sie in kleineren Teilen.", color = SonareColor.ErrorText)
                if (outcome != null) {
                    Text("${ready.size} Karten ausgewählt", style = daylightSerif(25.sp), color = SonareColor.TextPrimary,
                        modifier = Modifier.testTag("vocab_import_matched"))
                    if (outcome.matched.isNotEmpty()) Text(outcome.matched.joinToString("\n") { "${it.expression} · ${it.meaningEn}" },
                        color = SonareColor.TextSecondary)
                    if (choices.isNotEmpty()) Text("Wähle bei mehreren Bedeutungen die passende Karte.", color = SonareColor.TextSecondary)
                    choices.forEach { choice ->
                        Text(choice.phrase, style = MaterialTheme.typography.titleMedium, color = SonareColor.TextPrimary)
                        choice.cards.forEach { card ->
                            AppButton("${if (card.id in selected) "✓ " else ""}${card.expression} · ${card.meaningEn}", {
                                val otherIds = choice.cards.map { it.id }.toSet()
                                selected = ArrayList((selected - otherIds) + listOfNotNull(card.id.takeIf { it !in selected }))
                                failed = false
                            }, enabled = !saving, style = AppButtonStyle.Secondary, tag = "vocab_import_choice_${card.id}")
                        }
                    }
                    if (outcome.unmatched.isNotEmpty()) Text("Kein Treffer: ${outcome.unmatched.joinToString(", ")}.",
                        color = SonareColor.TextSecondary, modifier = Modifier.testTag("vocab_import_unmatched"))
                    if (outcome.overlong.isNotEmpty()) Text("Zu lang zum Abgleichen: ${outcome.overlong.joinToString(", ")}.", color = SonareColor.TextSecondary)
                    if (ready.isNotEmpty()) {
                        Text("Neue Karten werden heute fällig. Bestehende Termine bleiben gleich.", color = SonareColor.TextSecondary)
                        if (failed) Text("Speichern nicht bestätigt.", color = SonareColor.ErrorText, modifier = Modifier.testTag("vocab_import_error"))
                        AppButton(if (saving) "Wird gespeichert …" else if (failed) "Erneut speichern" else "In den Lauf aufnehmen", {
                            if (!saving && receipt == null) {
                                saving = true
                                failed = false
                                val verifiedIds = ready.toSet()
                                scope.launch {
                                    try { receipt = withTimeout(10_000L) { enroll(verifiedIds, 0) } }
                                    catch (_: TimeoutCancellationException) { failed = true }
                                    catch (cancelled: CancellationException) { throw cancelled }
                                    catch (_: Exception) { failed = true }
                                    finally { saving = false }
                                }
                            }
                        }, enabled = !saving, tag = "vocab_import_apply")
                    }
                }
            }
        }
    }
}

@Composable
internal fun VocabToolReceipt(added: Int, schedule: String, finishTag: String, onDone: () -> Unit) {
    Column(Modifier.fillMaxWidth(), verticalArrangement = Arrangement.spacedBy(12.dp)) {
        val headline = when (added) {
            0 -> "Keine neue Karte hinzugefügt."
            1 -> "Eine neue Karte hinzugefügt."
            else -> "$added neue Karten hinzugefügt."
        }
        Text(headline, style = daylightSerif(28.sp), color = SonareColor.TextPrimary,
            modifier = Modifier.testTag("vocab_tool_receipt").semantics { liveRegion = LiveRegionMode.Polite })
        Text(if (added == 0) "Bestehende Termine bleiben unverändert." else schedule, color = SonareColor.TextSecondary)
        AppButton("Zum Wortschatz", onDone, tag = finishTag)
    }
}
