package com.example.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.selection.selectableGroup
import androidx.compose.foundation.selection.toggleable
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Forward5
import androidx.compose.material.icons.rounded.Pause
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.Repeat
import androidx.compose.material.icons.rounded.RepeatOne
import androidx.compose.material.icons.rounded.Replay5
import androidx.compose.material.icons.rounded.SkipNext
import androidx.compose.material.icons.rounded.SkipPrevious
import androidx.compose.material3.Icon
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.semantics.stateDescription
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.ui.ds.DaylightLabel
import com.example.ui.ds.GlowDisc
import com.example.ui.ds.Immersive
import com.example.ui.ds.SkillAccent

/** The one accent text colour of the audio and reading slice (violet text on dark surfaces, 8.7:1 on Surface1). */
internal val AccentText = Color(0xFFB4A9FA)

/**
 * Premium audio transport for Hörbuch (7 Dec 2026, UX audit A7). Stateless: the screen owns the
 * player and passes position, speed and loop state in. Layout: seek slider with clock, then
 * previous sentence, minus 5 s, play, plus 5 s, next sentence, then speed chips and a loop-sentence
 * toggle. Every control is at least 48 dp and carries a spoken name; the slider announces
 * "12 Sekunden von 1 Minute 5 Sekunden" as its state.
 *
 * Tags (prefix default "hoerbuch"): _play, _seek, _clock, _back5, _fwd5, _prev_sentence,
 * _next_sentence, _loop, _speed (group) and _speed_0_75 / _0_9 / _1 / _1_25.
 */
@Composable
internal fun AudioTransportBar(
    playing: Boolean,
    positionMs: Long,
    durationMs: Long,
    speedIndex: Int,
    looping: Boolean,
    enabled: Boolean,
    onTogglePlay: () -> Unit,
    onSeek: (Long) -> Unit,
    onSkip: (Long) -> Unit,
    onPreviousSentence: () -> Unit,
    onNextSentence: () -> Unit,
    onToggleLoop: () -> Unit,
    onSpeedIndex: (Int) -> Unit,
    modifier: Modifier = Modifier,
    tagPrefix: String = "hoerbuch",
    /** False when the recording has no real sentence timings: loop and sentence jumps show disabled plus a reason. */
    sentencesAvailable: Boolean = true,
    /** Total plays per looped sentence; 0 = until switched off. Shown (with [onLoopRepeats]) while [looping]. */
    loopRepeats: Int = 0,
    loopPass: Int = 0,
    onLoopRepeats: ((Int) -> Unit)? = null
) {
    var dragging by remember { mutableStateOf(false) }
    var dragFraction by remember { mutableFloatStateOf(0f) }
    val fraction = if (durationMs > 0) (positionMs.toFloat() / durationMs).coerceIn(0f, 1f) else 0f
    val shownMs = if (dragging) (dragFraction * durationMs).toLong() else positionMs
    val clockStyle = DaylightLabel.copy(letterSpacing = 0.sp, fontWeight = androidx.compose.ui.text.font.FontWeight.Normal, fontSize = 13.sp)

    Column(modifier.fillMaxWidth(), verticalArrangement = Arrangement.spacedBy(6.dp)) {
        Column(Modifier.fillMaxWidth()) {
            Slider(
                value = if (dragging) dragFraction else fraction,
                onValueChange = { dragging = true; dragFraction = it },
                onValueChangeFinished = {
                    onSeek((dragFraction * durationMs).toLong())
                    dragging = false
                },
                enabled = enabled,
                colors = SliderDefaults.colors(
                    thumbColor = Immersive.Violet, activeTrackColor = Immersive.Violet, inactiveTrackColor = Immersive.Hairline
                ),
                modifier = Modifier.fillMaxWidth()
                    .semantics {
                        contentDescription = "Position in der Aufnahme"
                        stateDescription = AudioTransportLogic.positionDescription(shownMs, durationMs)
                    }
                    .testTag("${tagPrefix}_seek")
            )
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                Text(formatClock(shownMs), style = clockStyle, color = Color.White.copy(alpha = 0.7f), modifier = Modifier.testTag("${tagPrefix}_clock"))
                Text(formatClock(durationMs), style = clockStyle, color = Color.White.copy(alpha = 0.7f))
            }
        }

        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
            TransportIconButton(Icons.Rounded.SkipPrevious, "Vorheriger Satz", "${tagPrefix}_prev_sentence", enabled && sentencesAvailable, onPreviousSentence)
            TransportIconButton(Icons.Rounded.Replay5, "5 Sekunden zurück", "${tagPrefix}_back5", enabled) { onSkip(-AudioTransportLogic.SKIP_MS) }
            Box(Modifier.alpha(if (enabled) 1f else 0.45f)) {
                GlowDisc(
                    if (playing) Icons.Rounded.Pause else Icons.Rounded.PlayArrow, SkillAccent.Hoeren, onTogglePlay, "${tagPrefix}_play",
                    size = 64, description = if (playing) "Pause" else "Abspielen"
                )
            }
            TransportIconButton(Icons.Rounded.Forward5, "5 Sekunden vor", "${tagPrefix}_fwd5", enabled) { onSkip(AudioTransportLogic.SKIP_MS) }
            TransportIconButton(Icons.Rounded.SkipNext, "Nächster Satz", "${tagPrefix}_next_sentence", enabled && sentencesAvailable, onNextSentence)
        }

        Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
            SpeedChips(speedIndex, onSpeedIndex, tagPrefix, Modifier.weight(1f))
            Spacer(Modifier.width(8.dp))
            LoopToggle(looping, enabled && sentencesAvailable, onToggleLoop, tagPrefix)
        }
        if (!sentencesAvailable) {
            Text(
                "Satz-Schleife und Satzsprung nicht verfügbar: für diese Aufnahme gibt es keine Satzzeiten.",
                style = clockStyle, color = Color.White.copy(alpha = 0.7f), modifier = Modifier.testTag("${tagPrefix}_loop_unavailable")
            )
        } else if (looping && onLoopRepeats != null) {
            LoopRepeatChips(loopRepeats, loopPass, onLoopRepeats, tagPrefix)
        }
    }
}

/** 48 dp icon button with a spoken name; the icon itself is decorative. */
@Composable
private fun TransportIconButton(icon: ImageVector, description: String, tag: String, enabled: Boolean, onClick: () -> Unit) {
    Box(
        Modifier.size(48.dp).clip(RoundedCornerShape(12.dp))
            .clickable(enabled = enabled, role = Role.Button, onClick = onClick)
            .semantics { contentDescription = description }
            .testTag(tag),
        contentAlignment = Alignment.Center
    ) {
        Icon(icon, contentDescription = null, tint = Color.White.copy(alpha = if (enabled) 0.92f else 0.35f), modifier = Modifier.size(28.dp))
    }
}

/**
 * Speed chips as a radio group (0,75× / 0,9× / 1× / 1,25×). Shared by the Hörbuch player and
 * Nachsprechen; [tagPrefix] "hoerbuch" or "hoerbuch_shadowing".
 */
@Composable
internal fun SpeedChips(speedIndex: Int, onSpeedIndex: (Int) -> Unit, tagPrefix: String, modifier: Modifier = Modifier) {
    val shape = RoundedCornerShape(12.dp)
    Row(modifier.selectableGroup().testTag("${tagPrefix}_speed"), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
        AudioTransportLogic.SPEEDS.forEachIndexed { i, s ->
            val selected = i == speedIndex
            val spoken = if (s == 1.0f) "Normales Tempo" else "Tempo ${AudioTransportLogic.speedSpoken(s)}"
            Box(
                Modifier.weight(1f).heightIn(min = 48.dp).clip(shape)
                    .background(if (selected) Immersive.Violet.copy(alpha = 0.16f) else Immersive.Surface2)
                    .border(1.dp, if (selected) Immersive.Violet else Color.White.copy(alpha = 0.14f), shape)
                    .selectable(selected = selected, role = Role.RadioButton, onClick = { onSpeedIndex(i) })
                    .semantics { contentDescription = spoken }
                    .testTag("${tagPrefix}_speed_${AudioTransportLogic.speedTagSuffix(s)}"),
                contentAlignment = Alignment.Center
            ) {
                Text(
                    AudioTransportLogic.speedLabel(s),
                    style = DaylightLabel.copy(letterSpacing = 0.sp, fontSize = 14.sp),
                    color = if (selected) AccentText else Color.White.copy(alpha = 0.85f)
                )
            }
        }
    }
}

/** Loop-current-sentence switch (48 dp). */
@Composable
private fun LoopToggle(looping: Boolean, enabled: Boolean, onToggle: () -> Unit, tagPrefix: String) {
    val shape = RoundedCornerShape(12.dp)
    Box(
        Modifier.size(48.dp).clip(shape)
            .background(if (looping) Immersive.Violet.copy(alpha = 0.16f) else Immersive.Surface2)
            .border(1.dp, if (looping) Immersive.Violet else Color.White.copy(alpha = 0.14f), shape)
            .toggleable(value = looping, enabled = enabled, role = Role.Switch, onValueChange = { onToggle() })
            .semantics { contentDescription = "Satz in Schleife wiederholen" }
            .testTag("${tagPrefix}_loop"),
        contentAlignment = Alignment.Center
    ) {
        Icon(
            if (looping) Icons.Rounded.RepeatOne else Icons.Rounded.Repeat,
            contentDescription = null,
            tint = if (looping) AccentText else Color.White.copy(alpha = if (enabled) 0.85f else 0.35f),
            modifier = Modifier.size(24.dp)
        )
    }
}

/** "Wiederholen: ∞ 2× 3× 5×" radio group plus the current pass; shown only while the sentence loop is on. */
@Composable
private fun LoopRepeatChips(repeats: Int, pass: Int, onRepeats: (Int) -> Unit, tagPrefix: String) {
    val shape = RoundedCornerShape(12.dp)
    Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
        Text(
            "Wiederholen", style = DaylightLabel.copy(letterSpacing = 0.sp, fontWeight = androidx.compose.ui.text.font.FontWeight.Normal, fontSize = 13.sp),
            color = Color.White.copy(alpha = 0.7f)
        )
        Row(Modifier.weight(1f).selectableGroup().testTag("${tagPrefix}_loop_count"), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
            com.example.ui.components.SentenceLoopController.ALLOWED_LIMITS.forEach { n ->
                val selected = n == repeats
                Box(
                    Modifier.weight(1f).heightIn(min = 48.dp).clip(shape)
                        .background(if (selected) Immersive.Violet.copy(alpha = 0.16f) else Immersive.Surface2)
                        .border(1.dp, if (selected) Immersive.Violet else Color.White.copy(alpha = 0.14f), shape)
                        .selectable(selected = selected, role = Role.RadioButton, onClick = { onRepeats(n) })
                        .semantics { contentDescription = "Wiederholungen: ${com.example.ui.components.SentenceLoopController.limitSpoken(n)}" }
                        .testTag("${tagPrefix}_loop_count_${if (n == 0) "inf" else n.toString()}"),
                    contentAlignment = Alignment.Center
                ) {
                    Text(
                        com.example.ui.components.SentenceLoopController.limitLabel(n),
                        style = DaylightLabel.copy(letterSpacing = 0.sp, fontSize = 14.sp),
                        color = if (selected) AccentText else Color.White.copy(alpha = 0.85f)
                    )
                }
            }
        }
    }
    if (pass > 0) {
        Text(
            com.example.ui.components.SentenceLoopController.passLabel(pass, repeats),
            style = DaylightLabel.copy(letterSpacing = 0.sp, fontWeight = androidx.compose.ui.text.font.FontWeight.Normal, fontSize = 13.sp),
            color = AccentText, modifier = Modifier.testTag("${tagPrefix}_loop_pass")
        )
    }
}
