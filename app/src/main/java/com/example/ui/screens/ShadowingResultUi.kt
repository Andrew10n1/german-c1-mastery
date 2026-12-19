package com.example.ui.screens

import android.os.Build
import android.view.HapticFeedbackConstants
import android.view.View
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.semantics.stateDescription
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextDecoration
import androidx.compose.ui.text.withStyle
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.TextUnit
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.audio.PhonemeStatus
import com.example.domain.engine.ShadowingCueResult
import com.example.ui.ds.DaylightLabel
import com.example.ui.ds.GlassChip
import com.example.ui.ds.Immersive
import com.example.ui.ds.PaletteB
import com.example.ui.ds.daylightReading
import com.example.ui.ds.daylightSerif

/** Semantic "not recognised" text colour (error text variant, 9.1:1 on Surface1); always paired with an underline and a word. */
internal val MissedText = Color(0xFFFF8FAA)

/**
 * Haptic for a result (7 Dec 2026). API 30+ has the dedicated CONFIRM constant; older devices get
 * a plain tap/long-press, and every call is wrapped so a missing vibrator never crashes.
 */
internal fun performResultHaptic(view: View, kind: ResultHaptic) {
    val constant = when (kind) {
        ResultHaptic.CONFIRM -> if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.R) HapticFeedbackConstants.CONFIRM else HapticFeedbackConstants.LONG_PRESS
        ResultHaptic.TICK -> HapticFeedbackConstants.VIRTUAL_KEY
    }
    runCatching { view.performHapticFeedback(constant) }
}

/** Returns a function that plays [ResultHaptic]s on the current view. */
@Composable
internal fun rememberResultHaptics(): (ResultHaptic) -> Unit {
    val view = LocalView.current
    return remember(view) { { kind: ResultHaptic -> performResultHaptic(view, kind) } }
}

/**
 * Live microphone level while recording: 18 round bars that follow the recogniser's rms level.
 * No endless animation (the bars are driven by the level, smoothed over 90 ms); idle bars rest
 * as a faint line. Its spoken state is "Mikrofon bereit" / "Pegel gut" / ...
 */
@Composable
internal fun MicLevelMeter(level: Float, listening: Boolean, modifier: Modifier = Modifier) {
    val shown by animateFloatAsState(if (listening) level else 0f, animationSpec = tween(90), label = "micLevel")
    val bars = ShadowingResultLogic.meterBars(shown, listening)
    val state = ShadowingResultLogic.micLevelLabelDe(level, listening)
    Canvas(
        modifier.fillMaxWidth().height(40.dp)
            .semantics { contentDescription = "Mikrofonpegel"; stateDescription = state }
            .testTag("hoerbuch_shadowing_meter")
    ) {
        val slot = size.width / bars.size
        val barWidth = (slot * 0.5f).coerceIn(3f, 10f)
        val color = if (listening) Immersive.Violet else Color.White.copy(alpha = 0.18f)
        bars.forEachIndexed { i, b ->
            val h = size.height * b
            val x = slot * i + slot / 2f
            drawLine(color, Offset(x, (size.height - h) / 2f), Offset(x, (size.height + h) / 2f), strokeWidth = barWidth, cap = StrokeCap.Round)
        }
    }
}

/** Percent ring with the number in the middle; [gold] is the mastery highlight (>= 90 %), otherwise violet. */
@Composable
internal fun ScoreRing(percent: Int, label: String, tag: String, modifier: Modifier = Modifier, diameter: Dp = 96.dp, gold: Boolean = false) {
    val fraction by animateFloatAsState(ShadowingResultLogic.ringFraction(percent), animationSpec = tween(400), label = "scoreRing")
    val arc = if (gold) PaletteB.AchievementGold else Immersive.Violet
    Box(
        modifier.size(diameter)
            .semantics(mergeDescendants = true) { contentDescription = ShadowingResultLogic.ringDescriptionDe(label, percent) }
            .testTag(tag),
        contentAlignment = Alignment.Center
    ) {
        Canvas(Modifier.size(diameter)) {
            val w = (diameter.value * 0.09f).dp.toPx()
            val topLeft = Offset(w / 2f, w / 2f)
            val arcSize = Size(size.width - w, size.height - w)
            drawArc(Color.White.copy(alpha = 0.12f), -90f, 360f, false, topLeft, arcSize, style = Stroke(w))
            if (fraction > 0f) drawArc(arc, -90f, 360f * fraction, false, topLeft, arcSize, style = Stroke(w, cap = StrokeCap.Round))
        }
        Text("$percent %", style = daylightSerif((diameter.value * 0.3f).sp), color = Color.White)
    }
}

/**
 * The target sentence with each word coloured by what the recogniser heard: white = heard,
 * rose with underline = not recognised; a violet wash marks words the model-estimated check
 * flagged (only when aligned evidence exists). Spoken as one summary line for TalkBack.
 */
@Composable
internal fun MarkedSentenceText(words: List<MarkedWord>, modifier: Modifier = Modifier, fontSize: TextUnit = 24.sp) {
    val annotated = remember(words) {
        buildAnnotatedString {
            words.forEachIndexed { i, w ->
                if (i > 0) append(" ")
                val base = when (w.mark) {
                    WordMark.HEARD -> SpanStyle(color = Color.White)
                    WordMark.MISSED -> SpanStyle(color = MissedText, textDecoration = TextDecoration.Underline, background = MissedText.copy(alpha = 0.12f))
                    WordMark.NEUTRAL -> SpanStyle(color = Color.White.copy(alpha = 0.7f))
                }
                val acoustic = when (w.acoustic) {
                    PhonemeStatus.FOCUS -> SpanStyle(background = AccentText.copy(alpha = 0.30f))
                    PhonemeStatus.BORDERLINE -> SpanStyle(background = AccentText.copy(alpha = 0.14f))
                    else -> null
                }
                withStyle(base.merge(acoustic)) { append(w.text) }
            }
        }
    }
    val spoken = words.joinToString(" ") { it.text } + ". " + ShadowingResultLogic.markedSummaryDe(words)
    Text(annotated, style = daylightReading(fontSize, 1.45f), modifier = modifier.semantics { contentDescription = spoken })
}

/** Legend for [MarkedSentenceText]: icons and words, so colour is never the only carrier. */
@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun MarkLegend(showAcoustic: Boolean) {
    val small = DaylightLabel.copy(letterSpacing = 0.sp, fontWeight = FontWeight.Normal, fontSize = 13.sp)
    Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
        FlowRow(horizontalArrangement = Arrangement.spacedBy(16.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Icon(Icons.Rounded.Check, contentDescription = null, tint = Color.White, modifier = Modifier.size(16.dp))
                Spacer(Modifier.width(4.dp))
                Text("erkannt", style = small, color = Color.White.copy(alpha = 0.8f))
            }
            Row(verticalAlignment = Alignment.CenterVertically) {
                Icon(Icons.Rounded.Close, contentDescription = null, tint = MissedText, modifier = Modifier.size(16.dp))
                Spacer(Modifier.width(4.dp))
                Text("nicht erkannt", style = small, color = MissedText)
            }
        }
        if (showAcoustic) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Box(Modifier.size(16.dp).clip(RoundedCornerShape(4.dp)).background(AccentText.copy(alpha = 0.30f)))
                Spacer(Modifier.width(6.dp))
                Text("Laut-Hinweis (modellgeschätzt)", style = small, color = Color.White.copy(alpha = 0.8f))
            }
        }
    }
}

/**
 * Result of one attempt: coverage ring, headline, verdict, the legend for the coloured sentence,
 * focus words and the always-present "modellgeschätzt" note. Tag hoerbuch_shadowing_result.
 */
@OptIn(ExperimentalLayoutApi::class)
@Composable
internal fun ShadowingResultCard(result: ShadowingCueResult, words: List<MarkedWord>, modifier: Modifier = Modifier) {
    val percent = result.coverage.coveragePercent
    Column(
        modifier.fillMaxWidth().clip(RoundedCornerShape(12.dp)).background(Immersive.Surface1).padding(16.dp).testTag("hoerbuch_shadowing_result"),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        val compact = LocalDensity.current.fontScale > 1.25f
        val description: @Composable () -> Unit = {
            Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                Text(if (compact) "Wortlaut: $percent\u00A0%" else "Textabdeckung $percent %", style = DaylightLabel.copy(letterSpacing = 0.sp, fontSize = 17.sp), color = Color.White)
                Text(result.verdictDe, style = DaylightLabel.copy(letterSpacing = 0.sp, fontWeight = FontWeight.Normal, fontSize = 15.sp, lineHeight = 22.sp), color = Color.White.copy(alpha = 0.85f))
            }
        }
        if (compact) description()
        else Row(verticalAlignment = Alignment.CenterVertically) {
            ScoreRing(percent, "Textabdeckung", "hoerbuch_shadowing_ring", diameter = 88.dp)
            Spacer(Modifier.width(16.dp))
            Box(Modifier.weight(1f)) { description() }
        }
        if (words.isNotEmpty()) MarkLegend(ShadowingResultLogic.hasAcoustic(words))
        if (result.focusWords.isNotEmpty()) {
            Text("Zum Nachüben", style = DaylightLabel, color = AccentText)
            FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) { result.focusWords.take(3).forEach { GlassChip(it.word) } }
        }
        Text(
            result.acousticNoteDe,
            style = DaylightLabel.copy(letterSpacing = 0.sp, fontWeight = FontWeight.Normal, fontSize = 12.sp, lineHeight = 17.sp),
            color = Color.White.copy(alpha = 0.62f)
        )
    }
}

/** End of a round: ASR text coverage, not mastery or a score for skipped material. */
@OptIn(ExperimentalLayoutApi::class)
@Composable
internal fun ShadowingSummaryCard(meanPercent: Int, completed: Int, total: Int, focusWords: List<String>, noteDe: String, modifier: Modifier = Modifier) {
    Column(modifier.fillMaxWidth(), verticalArrangement = Arrangement.spacedBy(12.dp)) {
        Text("Runde beendet", style = daylightSerif(34.sp), color = Color.White, modifier = Modifier.testTag("hoerbuch_shadowing_summary"))
        val labels: @Composable () -> Unit = {
            Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                Text(if (completed > 0) "Textabdeckung im Schnitt: $meanPercent %" else "Kein Wortlaut verglichen.",
                    style = DaylightLabel.copy(letterSpacing = 0.sp, fontSize = 18.sp, lineHeight = 24.sp), color = Color.White)
                Text("$completed von $total Sätzen verglichen", style = DaylightLabel.copy(letterSpacing = 0.sp,
                    fontWeight = FontWeight.Normal, fontSize = 14.sp), color = Color.White.copy(alpha = 0.7f))
            }
        }
        if (completed == 0 || LocalDensity.current.fontScale > 1.25f) labels()
        else Row(verticalAlignment = Alignment.CenterVertically) {
            ScoreRing(meanPercent, "Textabdeckung im Schnitt", "hoerbuch_shadowing_summary_ring", diameter = 100.dp)
            Spacer(Modifier.width(14.dp))
            Box(Modifier.weight(1f)) { labels() }
        }
        if (focusWords.isNotEmpty()) {
            Text("Zum Nachüben", style = DaylightLabel, color = AccentText)
            FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) { focusWords.take(3).forEach { GlassChip(it) } }
        }
        Text(
            noteDe,
            style = DaylightLabel.copy(letterSpacing = 0.sp, fontWeight = FontWeight.Normal, fontSize = 13.sp, lineHeight = 19.sp),
            color = Color.White.copy(alpha = 0.64f), modifier = Modifier.padding(top = 2.dp)
        )
    }
}
