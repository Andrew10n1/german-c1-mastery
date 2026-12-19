package com.example.ui.screens

import androidx.compose.foundation.relocation.BringIntoViewRequester
import androidx.compose.foundation.relocation.bringIntoViewRequester
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextField
import androidx.compose.material3.TextFieldDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.LiveRegionMode
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.liveRegion
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardCapitalization
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.R
import com.example.domain.dictation.DictationScorer
import com.example.domain.dictation.DictationWordStatus
import com.example.ui.ds.AppButton
import com.example.ui.ds.AppButtonStyle
import com.example.ui.ds.DaylightColors
import com.example.ui.ds.DaylightLabel
import com.example.ui.ds.DsChip
import com.example.ui.ds.ExamInfoRow
import com.example.ui.ds.GlassPanel
import com.example.ui.ds.PaletteB
import com.example.ui.ds.daylightSerif

/** Spelling comparison only. Local recording routes require a playback receipt before checking. */
@OptIn(ExperimentalLayoutApi::class, androidx.compose.foundation.ExperimentalFoundationApi::class)
@Composable
internal fun DiktatScreen(
    reference: String,
    onBack: () -> Unit,
    modifier: Modifier = Modifier,
    onPlayAudio: () -> Unit = {},
    onMiss: (wrong: String, correct: String) -> Unit = { _, _ -> },
    attributionDe: String? = null,
    onNext: (() -> Unit)? = null,
    emptyMessage: String = "Speichere Wörter mit Beispielsatz, dann startet das Diktat.",
    sourceLabel: String = "Gespeicherter Beispielsatz · vorgelesen",
    sourceNote: String? = null,
    transport: DiktatTransport? = null,
    sentencePosition: String? = null,
) {
    var answer by rememberSaveable(reference) { mutableStateOf("") }
    var checked by rememberSaveable(reference) { mutableStateOf(false) }
    var umlautTolerant by rememberSaveable(reference) { mutableStateOf(false) }
    val focus = LocalFocusManager.current
    val audioState = transport?.state
    val busy = audioState == DiktatAudioState.Loading || audioState == DiktatAudioState.Playing
    val canCheck = answer.isNotBlank() && !busy && (transport == null || transport.heard)
    fun compare() = DictationScorer.score(reference, answer,
        DictationScorer.Options(umlautTolerant = umlautTolerant, caseSensitive = true))
    val result = remember(reference, answer, umlautTolerant, checked) { if (checked) compare() else null }
    val resultPosition = remember { BringIntoViewRequester() }
    LaunchedEffect(checked) {
        if (checked) {
            androidx.compose.runtime.withFrameNanos { }
            resultPosition.bringIntoView()
        }
    }
    val phase = when {
        checked -> .79f
        audioState == DiktatAudioState.Playing -> .56f
        audioState == DiktatAudioState.Loading -> .34f
        transport?.heard == true -> .65f
        else -> .22f
    }
    val chapter = rememberSonareCinematicChapter(phase)
    val compact = LocalDensity.current.fontScale > 1.2f
    Box(modifier.fillMaxSize()) {
        EditorialPinnedPracticeRoom("laneh-back", onBack, artwork = {
            Box(Modifier.matchParentSize().statusBarsPadding()) {
                SonareCinematicBay(chapter, if (compact) 158.dp else 238.dp,
                    if (compact) .62f else .86f,
                    modifier = Modifier.padding(top = 48.dp, start = 14.dp, end = 14.dp),
                    photoRes = R.drawable.photo_listen_speicherstadt, surfaceTag = "diktat-scene",
                    textLegibilityFade = if (compact) .92f else .79f)
            }
        }) {
            Column(Modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(horizontal = 20.dp).padding(top = 9.dp, bottom = 28.dp),
                verticalArrangement = Arrangement.spacedBy(14.dp)) {
                Text("DIKTAT${sentencePosition?.let { " · $it" }.orEmpty()}", style = DaylightLabel, color = DaylightColors.Cream)
                Text("Schreib, was du hörst.", style = daylightSerif(40.sp), color = DaylightColors.Ivory,
                    modifier = Modifier.semantics { heading() })
                if (reference.isBlank()) {
                    GlassPanel {
                        Text(emptyMessage, style = MaterialTheme.typography.titleMedium, color = DaylightColors.Ivory,
                            modifier = Modifier.testTag("diktat-empty"))
                    }
                    return@Column
                }
                Text(sourceLabel, style = MaterialTheme.typography.bodyMedium, color = DaylightColors.Ivory.copy(alpha = .83f))
                Text("Satzzeichen egal. Groß- und Kleinschreibung zählt.", style = MaterialTheme.typography.bodyMedium,
                    color = DaylightColors.Ivory.copy(alpha = .81f))
                AppButton(when (audioState) {
                    DiktatAudioState.Loading -> "Laden abbrechen"
                    DiktatAudioState.Playing -> "Wiedergabe stoppen"
                    DiktatAudioState.Failed -> "Erneut anhören"
                    DiktatAudioState.Heard -> "Noch einmal anhören"
                    else -> "Satz anhören"
                }, onClick = { if (transport != null) transport.toggle() else onPlayAudio() },
                    style = AppButtonStyle.Secondary, tag = "diktat-play")
                val notice = when (audioState) {
                    DiktatAudioState.Loading -> "Die Aufnahme wird geladen."
                    DiktatAudioState.Playing -> "Der Satz wird abgespielt."
                    DiktatAudioState.Failed -> if (transport.heard) "Die Wiederholung konnte nicht abgespielt werden."
                        else "Die Aufnahme konnte nicht vollständig abgespielt werden. Kein Ergebnis."
                    DiktatAudioState.Heard -> if (checked) "Wiedergabe beendet." else "Wiedergabe beendet. Jetzt kannst du deinen Satz prüfen."
                    DiktatAudioState.Idle -> "Hör den Satz an, bevor du deine Schreibweise prüfst."
                    null -> null
                }
                notice?.let {
                    Text(it, style = MaterialTheme.typography.bodyMedium, color = DaylightColors.Ivory,
                        modifier = Modifier.testTag("diktat-audio-state").semantics { liveRegion = LiveRegionMode.Polite })
                }
                if (audioState == DiktatAudioState.Failed && !transport.heard && onNext != null) {
                    AppButton("Ohne Wertung weiter", { focus.clearFocus(); onNext() }, style = AppButtonStyle.Tertiary, tag = "diktat-skip-unavailable")
                }
                val credits = listOfNotNull(attributionDe, sourceNote?.takeIf(String::isNotBlank), "Foto: Frank Schulenburg · CC BY-SA 4.0")
                ExamInfoRow("Quelle", credits, "diktat-attribution")

                GlassPanel {
                    Text("DEIN SATZ", style = MaterialTheme.typography.labelSmall, color = DaylightColors.Cream)
                    TextField(
                        value = answer,
                        onValueChange = { answer = it; checked = false },
                        modifier = Modifier.fillMaxWidth().heightIn(min = 96.dp).testTag("diktat-input"),
                        textStyle = daylightSerif(19.sp).copy(color = DaylightColors.Ivory),
                        keyboardOptions = KeyboardOptions(capitalization = KeyboardCapitalization.None, autoCorrectEnabled = false),
                        colors = TextFieldDefaults.colors(
                            focusedContainerColor = Color.Transparent, unfocusedContainerColor = Color.Transparent,
                            focusedIndicatorColor = PaletteB.AccentVioletLight,
                            unfocusedIndicatorColor = PaletteB.AccentBlue.copy(alpha = .9f), cursorColor = PaletteB.GlowLavender,
                        ),
                        placeholder = { Text("Hier tippen …", color = DaylightColors.Ivory.copy(alpha = .72f)) },
                    )
                    DsChip("ä = a, ß = ss", selected = umlautTolerant, onClick = { umlautTolerant = !umlautTolerant; checked = false },
                        modifier = Modifier.heightIn(min = 48.dp), tag = "diktat-umlaut-toggle")
                }

                if (result == null) {
                    AppButton("Prüfen", onClick = {
                        if (canCheck && !checked) {
                            focus.clearFocus()
                            val receipt = compare()
                            checked = true
                            receipt.wordResults.forEach { word ->
                                when (word.status) {
                                    DictationWordStatus.WRONG, DictationWordStatus.CASE -> onMiss(word.answer.orEmpty(), word.reference.orEmpty())
                                    DictationWordStatus.MISSING -> onMiss("(fehlt)", word.reference.orEmpty())
                                    else -> Unit
                                }
                            }
                        }
                    }, enabled = canCheck, tag = "diktat-check")
                } else {
                    GlassPanel {
                        Text(if (result.perfect) "Perfekt." else "${(result.score * 100).toInt()} % richtig",
                            style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold), color = DaylightColors.Ivory,
                            modifier = Modifier.bringIntoViewRequester(resultPosition).testTag("diktat-result").semantics { liveRegion = LiveRegionMode.Polite })
                        Text("Geprüft: Schreibweise", style = MaterialTheme.typography.bodyMedium, color = DaylightColors.Ivory)
                        FlowRow(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(9.dp),
                            verticalArrangement = Arrangement.spacedBy(5.dp)) {
                            result.wordResults.take(40).forEach { word ->
                                val (text, color) = when (word.status) {
                                    DictationWordStatus.CORRECT -> (word.reference ?: word.answer.orEmpty()) to DaylightColors.Hoeren
                                    DictationWordStatus.WRONG -> "${word.answer.orEmpty()} → ${word.reference.orEmpty()}" to DaylightColors.Sprechen
                                    DictationWordStatus.CASE -> "${word.answer.orEmpty()} → ${word.reference.orEmpty()}" to DaylightColors.Cream
                                    DictationWordStatus.MISSING -> "fehlt: ${word.reference.orEmpty()}" to DaylightColors.Lesen
                                    DictationWordStatus.EXTRA -> "zu viel: ${word.answer.orEmpty()}" to DaylightColors.Schreiben
                                }
                                Text(text, style = MaterialTheme.typography.bodyMedium, color = color)
                            }
                        }
                        if (!result.perfect) Text("Lösung: $reference", style = MaterialTheme.typography.bodyMedium,
                            color = DaylightColors.Ivory.copy(alpha = .85f), modifier = Modifier.testTag("diktat-solution"))
                    }
                    AppButton("Nochmal", {
                        transport?.stop(reset = true); answer = ""; checked = false
                    }, style = if (onNext == null) AppButtonStyle.Primary else AppButtonStyle.Secondary, tag = "diktat-retry")
                    if (onNext != null) AppButton("Nächster Satz", { focus.clearFocus(); onNext() }, tag = "diktat-next")
                }
            }
        }
    }
}
