package com.example.ui.screens

import com.example.ui.ds.GlassPanel
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.TextField
import androidx.compose.material3.TextFieldDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.foundation.border
import androidx.compose.foundation.background
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.disabled
import androidx.compose.ui.semantics.semantics
import com.example.ui.ds.ExamInfoRow
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.domain.dictation.DictationResult
import com.example.domain.dictation.DictationScorer
import com.example.domain.dictation.DictationWordStatus
import com.example.ui.ds.DaylightColors
import com.example.ui.ds.DsSpace
import com.example.ui.ds.daylightSerif

/**
 * Diktat-Modus screen — Lane H, 2 Dec 2026 (Instinct). Audio + case scoring
 * added 3 Dec 2026 (Instinct). UNCOMPILED locally.
 *
 * The caller supplies a real reference sentence (from a saved word's example
 * or context sentence) plus [onPlayAudio], which reads the sentence aloud via
 * the app's German TTS. The learner types what they heard and gets word-level
 * feedback from [DictationScorer]. Groß-/Kleinschreibung is scored; punctuation
 * is not. Every wrong, missing or case-wrong word is reported through [onMiss]
 * so the caller can feed it into the Fehler-Journal. Nothing is generated or
 * invented on this screen.
 */
@OptIn(ExperimentalLayoutApi::class)
@Composable
fun DiktatScreen(
    reference: String,
    onBack: () -> Unit,
    modifier: Modifier = Modifier,
    onPlayAudio: () -> Unit = {},
    onMiss: (wrong: String, correct: String) -> Unit = { _, _ -> },
    /** Credit line of the human sentence and recording (Diktat bank), shown with the result. */
    attributionDe: String? = null,
    onNext: (() -> Unit)? = null,
    /** True only for the original recordings that have not been reviewed for assessment. */
    recordedPracticeOnly: Boolean = false,
    /** For the recordings bank, checking requires a clean end-of-playback callback. */
    canCheck: Boolean = true,
    playbackNote: String? = null,
) {
    var answer by remember { mutableStateOf("") }
    var result by remember { mutableStateOf<DictationResult?>(null) }
    var umlautTolerant by remember { mutableStateOf(false) }

    LaneHDaylightScreen(
        kicker = "Diktat",
        hero = LaneHHero.DIKTAT,
        title = "Schreib, was du hörst.",
        subtitle = if (recordedPracticeOnly) "Übung ohne Einstufung. Aufnahmen nur technisch geprüft."
            else "Satzzeichen egal, Schreibweise zählt.",
        onBack = onBack,
        modifier = modifier,
    ) {
        if (reference.isBlank()) {
            GlassPanel {
                com.example.ui.ds.DaylightEmptyVisual(com.example.ui.ds.EmptyVisualKind.EAR)
                Text(
                    text = "Noch kein Satz verfügbar.",
                    style = MaterialTheme.typography.titleMedium,
                    color = DaylightColors.Ivory,
                )
                Text(
                    text = "Speichere Wörter mit Beispielsatz, dann startet das Diktat.",
                    style = MaterialTheme.typography.bodyMedium,
                    color = DaylightColors.Ivory.copy(alpha = 0.92f),
                )
            }
            return@LaneHDaylightScreen
        }

        DaylightPrimaryButton(
            text = "Satz anhören",
            onClick = onPlayAudio,
            mood = com.example.ui.ds.DsMood.SECONDARY,
            testTag = "diktat-play",
        )

        playbackNote?.let {
            Text(it, style = MaterialTheme.typography.bodyMedium, color = DaylightColors.Ivory,
                modifier = Modifier.testTag("diktat-playback-note"))
        }

        GlassPanel {
            Text(
                text = "DEIN SATZ",
                style = MaterialTheme.typography.labelSmall,
                color = DaylightColors.Cream,
            )
            TextField(
                value = answer,
                onValueChange = {
                    answer = it
                    result = null
                },
                modifier = Modifier
                    .fillMaxWidth()
                    .heightIn(min = 96.dp)
                    .testTag("diktat-input"),
                textStyle = daylightSerif(19.sp).copy(color = DaylightColors.Ivory),
                colors = TextFieldDefaults.colors(
                    focusedContainerColor = androidx.compose.ui.graphics.Color.Transparent,
                    unfocusedContainerColor = androidx.compose.ui.graphics.Color.Transparent,
                    focusedIndicatorColor = com.example.ui.ds.PaletteB.AccentVioletLight,
                    unfocusedIndicatorColor = com.example.ui.ds.PaletteB.AccentBlue.copy(alpha = 0.9f),
                    cursorColor = com.example.ui.ds.PaletteB.GlowLavender,
                ),
                placeholder = {
                    Text(
                        "Hier tippen …",
                        color = DaylightColors.Ivory.copy(alpha = 0.7f),
                    )
                },
            )
            com.example.ui.ds.DsChip(
                text = "ä = a, ß = ss",
                selected = umlautTolerant,
                onClick = { umlautTolerant = !umlautTolerant },
                modifier = Modifier.heightIn(min = 48.dp),
                tag = "diktat-umlaut-toggle"
            )
        }

        if (!canCheck || answer.isBlank()) {
            DiktatDisabledCheck()
        } else DaylightPrimaryButton(
            text = "Prüfen",
            onClick = {
                val r = DictationScorer.score(
                    reference = reference,
                    answer = answer,
                    options = DictationScorer.Options(
                        umlautTolerant = umlautTolerant,
                        caseSensitive = true,
                    ),
                )
                result = r
                r.wordResults.forEach { w ->
                    when (w.status) {
                        DictationWordStatus.WRONG, DictationWordStatus.CASE ->
                            onMiss(w.answer.orEmpty(), w.reference.orEmpty())
                        DictationWordStatus.MISSING ->
                            onMiss("(fehlt)", w.reference.orEmpty())
                        else -> {}
                    }
                }
            },
            enabled = canCheck && answer.isNotBlank(),
            testTag = "diktat-check",
        )

        result?.let { r ->
            GlassPanel {
                Text(
                    text = if (r.perfect) "Perfekt." else "${(r.score * 100).toInt()} % richtig",
                    style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                    color = DaylightColors.Ivory,
                )
                FlowRow(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(DsSpace.sm),
                    verticalArrangement = Arrangement.spacedBy(DsSpace.xs),
                ) {
                    r.wordResults.take(40).forEach { word ->
                        Text(
                            text = when (word.status) {
                                DictationWordStatus.CASE ->
                                    "${word.answer.orEmpty()} → ${word.reference.orEmpty()}"
                                else -> word.reference ?: word.answer.orEmpty()
                            },
                            style = MaterialTheme.typography.bodyMedium,
                            color = when (word.status) {
                                DictationWordStatus.CORRECT -> DaylightColors.Hoeren
                                DictationWordStatus.WRONG -> DaylightColors.Sprechen
                                DictationWordStatus.MISSING -> DaylightColors.Lesen
                                DictationWordStatus.EXTRA -> DaylightColors.Schreiben
                                DictationWordStatus.CASE -> DaylightColors.Cream
                            },
                        )
                    }
                }
                if (!r.perfect) {
                    Text(
                        text = "Lösung: $reference",
                        style = MaterialTheme.typography.bodyMedium,
                        color = DaylightColors.Ivory.copy(alpha = 0.85f),
                        modifier = Modifier.testTag("diktat-solution"),
                    )
                }
            }
            DaylightPrimaryButton(
                text = "Nochmal",
                onClick = {
                    answer = ""
                    result = null
                },
                mood = if (onNext != null) com.example.ui.ds.DsMood.SECONDARY else com.example.ui.ds.DsMood.PRIMARY,
                testTag = "diktat-retry",
            )
            if (onNext != null) {
                DaylightPrimaryButton(
                    text = "Nächster Satz",
                    onClick = onNext,
                    mood = com.example.ui.ds.DsMood.PRIMARY,
                    testTag = "diktat-next",
                )
            }
            attributionDe?.let {
                ExamInfoRow("Quelle", listOf("Quelle: $it"), "diktat-attribution")
            }
        }
    }
}


/** Deliberate disabled state for "Prüfen": dark glass pill with a lock-quiet label, not flat grey. */
@androidx.compose.runtime.Composable
private fun DiktatDisabledCheck() {
    androidx.compose.foundation.layout.Row(
        Modifier.fillMaxWidth()
            .heightIn(min = 56.dp)
            .disabledGlass()
            .semantics { disabled() }
            .testTag("diktat-check"),
        horizontalArrangement = Arrangement.Center,
        verticalAlignment = androidx.compose.ui.Alignment.CenterVertically,
    ) {
        Text(
            "Prüfen",
            style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
            color = androidx.compose.ui.graphics.Color.White.copy(alpha = 0.62f),
        )
    }
}

private fun Modifier.disabledGlass(): Modifier =
    this.clip(androidx.compose.foundation.shape.RoundedCornerShape(16.dp))
        .background(androidx.compose.ui.graphics.Color.White.copy(alpha = 0.14f))
