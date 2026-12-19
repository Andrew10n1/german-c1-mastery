package com.example.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.domain.engine.SpeakingRetry
import com.example.domain.engine.SpeechRhythm
import com.example.domain.engine.SpokenForms
import com.example.ui.ds.DaylightLabel
import com.example.ui.ds.Immersive
import java.util.Locale

private val rhythmBody = DaylightLabel.copy(letterSpacing = 0.sp, fontWeight = FontWeight.Normal, fontSize = 15.sp, lineHeight = 22.sp)
private val better = Color(0xFF8FE3B0)
private val worse = Color(0xFFF2A7A7)

private fun sec(ms: Long) = String.format(Locale.GERMANY, "%.1f s", ms / 1000.0)

/** Everything the rhythm card shows for one attempt; pure, so it can be built and tested without Compose. */
internal data class RhythmFeedback(
    val rhythm: SpeechRhythm.Rhythm?,
    val model: SpeechRhythm.ModelComparison?,
    val naturalPausePoints: Int,
    val tipDe: String?,
    val stress: List<SpokenForms.StressMark>,
    val reductions: List<SpokenForms.Reduction>,
    val everyday: String?,
    /** Before/after against the previous attempt at the same sentence, null on a first attempt. */
    val retry: SpeakingRetry.Comparison?,
    /** "Letzter Versuch" (this round) or "Letztes Mal" (an earlier day). */
    val retryLabelDe: String?
) {
    companion object {
        fun build(
            target: String,
            spokenWords: Int,
            trace: List<SpeechRhythm.LoudnessSample>,
            modelMs: Long?,
            previous: SpeakingRetry.Snapshot?,
            previousFromThisRound: Boolean,
            heardPercent: Int,
            missed: List<String>,
            nowMs: Long
        ): Pair<RhythmFeedback, SpeakingRetry.Snapshot> {
            val rhythm = SpeechRhythm.analyze(trace, spokenWords)
            val model = if (rhythm != null && modelMs != null) SpeechRhythm.compareToModel(rhythm.spanMs, modelMs) else null
            val snapshot = SpeakingRetry.Snapshot(heardPercent, model?.ratio, rhythm?.pauseCount, missed, nowMs)
            val retry = previous?.let { SpeakingRetry.compare(it, snapshot) }
            return RhythmFeedback(
                rhythm = rhythm,
                model = model,
                naturalPausePoints = SpeechRhythm.naturalPausePoints(target),
                tipDe = SpeechRhythm.rhythmTip(target, rhythm, model),
                stress = SpokenForms.stressMarks(target),
                reductions = SpokenForms.reductions(target),
                everyday = SpokenForms.everydayVersion(target),
                retry = retry,
                retryLabelDe = when {
                    retry == null -> null
                    previousFromThisRound -> "Letzter Versuch"
                    else -> "Letztes Mal"
                }
            ) to snapshot
        }
    }
}

/**
 * "Rhythmus & Klang" under a Nachsprechen result (12 Dec 2026): measured tempo and pauses against the real voice, the one
 * tip that matters most, word stress where a rule is reliable, how the sentence sounds in fast everyday speech, and a
 * before/after against the last attempt at the same sentence. Each block says where it comes from.
 */
@Composable
internal fun SpeakingRhythmCard(f: RhythmFeedback, modifier: Modifier = Modifier, tagPrefix: String = "rhythm") {
    val white = Color.White
    val compact = LocalDensity.current.fontScale > 1.2f
    Column(
        modifier.fillMaxWidth().clip(RoundedCornerShape(12.dp)).background(Immersive.Surface1).padding(16.dp).testTag(tagPrefix),
        verticalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        f.retry?.let { c ->
            Text("VORHER → JETZT · ${(f.retryLabelDe ?: "Letzter Versuch").uppercase(Locale.GERMANY)}", style = DaylightLabel, color = AccentText)
            c.lines.forEach { l ->
                val line = Modifier.fillMaxWidth().testTag("${tagPrefix}_retry_${l.labelDe}")
                if (compact) Column(line) {
                    Text(l.labelDe, style = rhythmBody, color = white.copy(alpha = .85f))
                    Text("Vorher: ${l.before}", style = rhythmBody, color = white.copy(alpha = .82f))
                    Text("Jetzt: ${l.after}", style = rhythmBody.copy(fontWeight = FontWeight.SemiBold), color = white)
                } else Row(line) {
                    Text(l.labelDe, style = rhythmBody, color = white.copy(alpha = 0.75f), modifier = Modifier.weight(1f))
                    Text(l.before, style = rhythmBody, color = white.copy(alpha = 0.6f))
                    Text("  →  ", style = rhythmBody, color = white.copy(alpha = 0.5f))
                    Text(
                        l.after, style = rhythmBody.copy(fontWeight = FontWeight.SemiBold),
                        color = when (l.better) { true -> better; false -> worse; null -> white }
                    )
                }
            }
            if (c.nowRight.isNotEmpty()) {
                Text("Jetzt erkannt: " + c.nowRight.joinToString(", "), style = rhythmBody, color = better, modifier = Modifier.testTag("${tagPrefix}_now_right"))
            }
            if (c.newlyMissed.isNotEmpty()) {
                Text("Diesmal nicht erkannt: " + c.newlyMissed.joinToString(", "), style = rhythmBody, color = white.copy(alpha = 0.8f))
            }
        }
        Text("RHYTHMUS · AUS DER LAUTSTÄRKE GEMESSEN", style = DaylightLabel, color = AccentText, modifier = Modifier.padding(top = if (f.retry != null) 6.dp else 0.dp))
        val r = f.rhythm
        if (r == null) {
            Text(
                "Diesmal ließ sich der Rhythmus nicht messen (zu kurz oder zu leise). Sprich etwas näher am Mikrofon.",
                style = rhythmBody, color = white.copy(alpha = 0.75f), modifier = Modifier.testTag("${tagPrefix}_unmeasured")
            )
        } else {
            val m = f.model
            Text(
                if (m != null) "Du ${sec(m.learnerMs)} · Vorbild ${sec(m.modelMs)} (${m.ratioLabel})" else "Sprechzeit ${sec(r.spanMs)}",
                style = rhythmBody, color = white, modifier = Modifier.testTag("${tagPrefix}_tempo")
            )
            val allowed = f.naturalPausePoints
            Text(
                "Pausen: ${r.pauseCount}" + (if (r.pauseCount > 0) " (längste ${sec(r.longestPauseMs)})" else "") +
                    " · Pausenstellen im Satz: $allowed",
                style = rhythmBody, color = white.copy(alpha = 0.9f), modifier = Modifier.testTag("${tagPrefix}_pauses")
            )
            r.speechWpm?.let { Text("$it Wörter pro Minute", style = rhythmBody.copy(fontSize = 13.sp), color = white.copy(alpha = 0.65f)) }
        }
        f.tipDe?.let {
            Text("DAS ÜBST DU ALS NÄCHSTES", style = DaylightLabel, color = AccentText, modifier = Modifier.padding(top = 4.dp))
            Text(it, style = rhythmBody, color = white, modifier = Modifier.testTag("${tagPrefix}_tip"))
        }
        if (f.stress.isNotEmpty()) {
            Text("BETONUNG · NACH REGEL", style = DaylightLabel, color = AccentText, modifier = Modifier.padding(top = 4.dp))
            Text(f.stress.joinToString("  ·  ") { it.marked }, style = rhythmBody.copy(fontSize = 17.sp), color = white, modifier = Modifier.testTag("${tagPrefix}_stress"))
            Text("Großbuchstaben = betonte Silbe. Nur Wörter, für die die Regel sicher gilt.", style = rhythmBody.copy(fontSize = 13.sp), color = white.copy(alpha = 0.6f))
        }
        if (f.reductions.isNotEmpty()) {
            Text("SO KLINGT'S IM ALLTAG · MODELLGESCHÄTZT", style = DaylightLabel, color = AccentText, modifier = Modifier.padding(top = 4.dp).testTag("${tagPrefix}_everyday_label"))
            f.reductions.forEach { red ->
                if (compact) Column(Modifier.fillMaxWidth(), verticalArrangement = Arrangement.spacedBy(3.dp)) {
                    Text("„${red.written}“ → „${red.spoken}“", style = rhythmBody, color = white)
                    Text(red.noteDe, style = rhythmBody.copy(fontSize = 13.sp), color = white.copy(alpha = 0.78f))
                } else Row(Modifier.fillMaxWidth()) {
                    Text("„${red.written}“ → „${red.spoken}“", style = rhythmBody, color = white, modifier = Modifier.width(170.dp))
                    Text(red.noteDe, style = rhythmBody.copy(fontSize = 13.sp), color = white.copy(alpha = 0.7f), modifier = Modifier.weight(1f))
                }
            }
            f.everyday?.let { Text(it, style = rhythmBody.copy(fontSize = 16.sp), color = white.copy(alpha = 0.95f), modifier = Modifier.testTag("${tagPrefix}_everyday")) }
            Text(
                "Regelliste der App, keine Aufnahme. Beim Nachsprechen folgst du dem Vorbild; diese Formen hörst du in schnellem Alltagsdeutsch.",
                style = rhythmBody.copy(fontSize = 13.sp), color = white.copy(alpha = 0.6f)
            )
        }
        Text(
            "Rhythmus und Pausen sind eine Schätzung aus der Lautstärke des Mikrofons, kein Urteil über deine Aussprache.",
            style = rhythmBody.copy(fontSize = 12.sp), color = white.copy(alpha = 0.55f), modifier = Modifier.testTag("${tagPrefix}_note")
        )
    }
}
