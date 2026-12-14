package com.example.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.widthIn
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowForward
import androidx.compose.material.icons.rounded.Mic
import androidx.compose.material.icons.rounded.Pause
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material.icons.rounded.Stop
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.LiveRegionMode
import androidx.compose.ui.semantics.liveRegion
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.semantics.stateDescription
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.ui.ds.AppButton
import com.example.ui.ds.AppButtonStyle
import com.example.ui.ds.DaylightLabel
import com.example.ui.ds.SonareColor
import com.example.ui.ds.SonareSpace
import com.example.ui.ds.daylightReading
import com.example.ui.ds.screenHeading
import com.example.ui.ds.sonareSettle

/** Presentation only. MirrorPane retains the player, recognizer, permissions, and session outcomes. */
@Composable
internal fun NativeListeningDeskLine(
    text: String,
    marks: List<MarkedWord>,
    show: String,
    embedded: Boolean,
    error: String?,
    audioFailed: Boolean,
    modifier: Modifier = Modifier,
    transcriptVisible: Boolean = false,
    onToggleTranscript: () -> Unit = {},
) {
    Box(modifier.fillMaxWidth(), contentAlignment = Alignment.Center) {
        Column(
            Modifier.widthIn(max = SonareSpace.contentMaxWidth).fillMaxWidth().padding(vertical = SonareSpace.lg),
            verticalArrangement = Arrangement.spacedBy(SonareSpace.md),
        ) {
            Text(
                if (embedded) "Maschinell transkribiert · modellgeschätzt · $show"
                else "Maschinell transkribiert · modellgeschätzt",
                color = SonareColor.TextSecondary,
                style = DaylightLabel,
                modifier = Modifier.testTag(if (embedded) "tempo_step_notice" else "schnell_hoeren_notice"),
            )
            Box(Modifier.fillMaxWidth().height(1.dp).background(SonareColor.HairlineStrong))
            if (marks.isEmpty()) {
                AppButton(if (transcriptVisible) "Text ausblenden" else "Text zeigen", onToggleTranscript,
                    fullWidth = false, style = AppButtonStyle.Tertiary, tag = "schnell_hoeren_transcript_toggle")
                if (transcriptVisible) Text(text, style = daylightReading(30.sp, 1.45f), color = SonareColor.TextPrimary,
                    modifier = Modifier.screenHeading().testTag("schnell_hoeren_line"))
            } else {
                MarkedSentenceText(marks, Modifier.testTag("schnell_hoeren_line"), fontSize = 30.sp)
                val (heard, total) = schnellHoerenHeard(marks)
                Text(
                    "$heard von $total Wörtern erkannt",
                    color = SonareColor.TextSecondary,
                    style = DaylightLabel,
                    modifier = Modifier.sonareSettle().semantics { liveRegion = LiveRegionMode.Polite }
                        .testTag("schnell_hoeren_result"),
                )
            }
            if (audioFailed) {
                Text("Die Aufnahme lässt sich gerade nicht laden.", style = DaylightLabel,
                    color = SonareColor.ErrorText, modifier = Modifier.testTag("schnell_hoeren_error"))
            }
            if (error != null) Text(error, style = DaylightLabel, color = SonareColor.ErrorText)
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
internal fun NativeListeningDeskControls(
    speed: Float,
    ready: Boolean,
    consent: Boolean?,
    listening: Boolean,
    hasMarks: Boolean,
    micLevel: Float,
    onReplay: () -> Unit,
    onRecord: () -> Unit,
    onNext: () -> Unit,
    onSpeed: () -> Unit,
    onTyping: (() -> Unit)?,
    onSource: (() -> Unit)?,
    originalPlaying: Boolean = false,
    audioFailed: Boolean = false,
) {
    // A pending or denied mic should not look like the main action. After feedback, continuing leads.
    val recordEnabled = consent != null || listening
    val recordLeads = listening
    val nextLeads = !recordLeads && !originalPlaying && hasMarks
    val replayLeads = ready && !listening && !nextLeads
    val speedLabel = if (speed == 1.0f) "1×" else "0,75×"
    Box(Modifier.fillMaxWidth(), contentAlignment = Alignment.Center) {
        Column(
            Modifier.widthIn(max = SonareSpace.contentMaxWidth).fillMaxWidth(),
            verticalArrangement = Arrangement.spacedBy(SonareSpace.sm),
        ) {
            AppButton(
                text = when {
                    originalPlaying -> "Original pausieren"
                    audioFailed -> "Original nicht verfügbar"
                    !ready -> "Original wird geladen"
                    else -> "Original hören"
                },
                onClick = onReplay,
                icon = if (originalPlaying) Icons.Rounded.Pause else Icons.Rounded.PlayArrow,
                tag = "schnell_hoeren_original",
                enabled = ready && !listening,
                style = if (replayLeads) AppButtonStyle.Primary else AppButtonStyle.Secondary,
            )
            AppButton(
                text = when { listening -> "Stopp"; hasMarks -> "Nochmal"; else -> "Sprechen" },
                onClick = onRecord,
                icon = when { listening -> Icons.Rounded.Stop; hasMarks -> Icons.Rounded.Refresh; else -> Icons.Rounded.Mic },
                tag = "schnell_hoeren_record",
                enabled = recordEnabled,
                style = if (recordLeads) AppButtonStyle.Primary else AppButtonStyle.Secondary,
            )
            if (listening) MicLevelMeter(micLevel, listening = true)
            FlowRow(horizontalArrangement = Arrangement.spacedBy(SonareSpace.sm),
                verticalArrangement = Arrangement.spacedBy(SonareSpace.xs)) {
                AppButton("Weiter", onNext, icon = Icons.AutoMirrored.Rounded.ArrowForward, fullWidth = false,
                    tag = "schnell_hoeren_next", style = if (nextLeads) AppButtonStyle.Primary else AppButtonStyle.Secondary)
                AppButton("Tempo $speedLabel", onSpeed, fullWidth = false, tag = "schnell_hoeren_speed",
                    style = AppButtonStyle.Tertiary, modifier = Modifier.semantics { stateDescription = speedLabel })
                if (onTyping != null) AppButton("Tippen", onTyping, fullWidth = false,
                    tag = "schnell_hoeren_typing_btn", style = AppButtonStyle.Tertiary)
                if (onSource != null) AppButton("Quelle", onSource, fullWidth = false,
                    tag = "schnell_hoeren_source", style = AppButtonStyle.Tertiary)
            }
        }
    }
}
