package com.example.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.unit.coerceAtLeast
import androidx.compose.ui.unit.dp
import com.example.domain.weeklyletter.WeeklyRecapComposer
import com.example.domain.weeklyletter.WeeklyRecapComposer.Move
import com.example.ui.ds.SonareColor
import com.example.ui.ds.SonareSpace
import com.example.ui.ds.SonareType
import kotlin.math.roundToInt

/**
 * Wochenrückblick on the Wochenbrief screen (12 Dec 2026): earned ability milestones first (gold is the semantic
 * highlight for an earned result, never decoration), then the measured skills with their uncertainty range against the
 * internal target mark, then fast speech, phrases and recurring mistakes. Presentation only; every number comes from
 * [WeeklyRecapComposer.Recap].
 */
@Composable
internal fun WeeklyRecapSection(recap: WeeklyRecapComposer.Recap, modifier: Modifier = Modifier) {
    Column(modifier.fillMaxWidth().testTag("weekly_recap"), verticalArrangement = Arrangement.spacedBy(SonareSpace.sm)) {
        if (recap.noEvidence) {
            InsightSection("Wochenrückblick") {
                Text(
                    "Noch keine Messdaten für diese Woche. Hier erscheinen nur gespeicherte Nachweise.",
                    style = InsightBodyStyle,
                    color = SonareColor.TextSecondary,
                    modifier = Modifier.padding(vertical = SonareSpace.sm).testTag("weekly_recap_empty"),
                )
            }
            return@Column
        }
        InsightSection("Wochenrückblick") {
            val n = recap.milestones.size
            Text(
                when (n) {
                    0 -> "Diese Woche noch kein neuer Nachweis."
                    1 -> "1 Ergebnis belegt."
                    else -> "$n Ergebnisse belegt."
                },
                style = SonareType.title2,
                color = SonareColor.TextPrimary,
                modifier = Modifier.padding(vertical = SonareSpace.xs).testTag("weekly_recap_headline"),
            )
            recap.milestones.forEach { m -> MilestoneRow(m) }
            if (n == 0) {
                InsightNote("Auszeichnungen gibt es nur für Gekonntes: schnelle Sätze verstanden, Wendungen selbst benutzt, Fehler behoben, eine Fähigkeit messbar gestiegen.")
            }
        }

        if (recap.skills.isNotEmpty()) {
            InsightSection("Fähigkeiten") {
                recap.skills.take(6).forEach { s -> SkillRow(s) }
                InsightNote(
                    "Balken: wahrscheinliche Spanne (80 %). Strich: interne Zielmarke ${WeeklyRecapComposer.TARGET.roundToInt()}. " +
                        "Keine Prüfungsnote und kein C1-Nachweis."
                )
            }
        }

        InsightSection("Schnelle Sprache") {
            val f = recap.fastSpeech
            InsightRow(modifier = Modifier.testTag("weekly_recap_fast")) {
                if (f.lines == 0) {
                    Text("Diese Woche kein Schnell-Diktat.", style = InsightBodyStyle, color = SonareColor.TextSecondary)
                } else {
                    Text(
                        "${f.wordsUnderstoodPercent} % der Wörter richtig in ${f.lines} ${if (f.lines == 1) "Diktatversuch" else "Diktatversuchen"}.",
                        style = InsightBodyStyle,
                        color = SonareColor.TextPrimary,
                    )
                    Text(
                        listOfNotNull(
                            "${f.perfectAtFullSpeed} davon fehlerfrei in Originaltempo oder schneller",
                            f.previousWeekPercent?.let { "letzte Woche $it %" },
                        ).joinToString(" · "),
                        style = InsightCaptionStyle,
                        color = SonareColor.TextSecondary,
                    )
                }
            }
        }

        InsightSection("Wendungen") {
            val p = recap.phrases
            InsightRow(modifier = Modifier.testTag("weekly_recap_phrases")) {
                Text(
                    if (p.newlyMastered == 0 && p.totalMastered == 0 && p.inProgress == 0) "Noch keine Alltagswendung selbst benutzt."
                    else "${p.newlyMastered} neu sitzend, ${p.totalMastered} insgesamt.",
                    style = InsightBodyStyle,
                    color = SonareColor.TextPrimary,
                )
                Text(
                    "Eine Wendung sitzt, wenn du sie an 3 verschiedenen Tagen selbst benutzt hast. ${p.inProgress} sind unterwegs.",
                    style = InsightCaptionStyle,
                    color = SonareColor.TextSecondary,
                )
            }
        }

        InsightSection("Wiederkehrende Fehler") {
            val m = recap.mistakes
            InsightRow(modifier = Modifier.testTag("weekly_recap_mistakes"), divider = false) {
                Text(
                    "${m.recurringFixedThisWeek} behoben, ${m.recurringBackThisWeek} wieder aufgetaucht.",
                    style = InsightBodyStyle,
                    color = SonareColor.TextPrimary,
                )
                Text(
                    when {
                        m.shrinking -> "Sie werden weniger. Noch offen: ${m.recurringOpen}."
                        m.recurringBackThisWeek > m.recurringFixedThisWeek -> "Sie kommen gerade öfter zurück. Noch offen: ${m.recurringOpen}."
                        else -> "Noch offen: ${m.recurringOpen}."
                    },
                    style = InsightCaptionStyle,
                    color = SonareColor.TextSecondary,
                )
            }
        }
    }
}

@Composable
private fun MilestoneRow(m: WeeklyRecapComposer.Milestone) {
    Row(
        Modifier.fillMaxWidth().padding(vertical = SonareSpace.sm).testTag("weekly_recap_milestone_${m.id}"),
        horizontalArrangement = Arrangement.spacedBy(SonareSpace.md),
        verticalAlignment = Alignment.Top,
    ) {
        // Gold ring = earned. Decorative: the title next to it carries the meaning.
        Box(
            Modifier.padding(top = 2.dp).size(28.dp).clip(CircleShape)
                .background(SonareColor.Gold.copy(alpha = 0.14f))
                .border(1.5.dp, SonareColor.Gold, CircleShape)
                .clearAndSetSemantics { },
            contentAlignment = Alignment.Center,
        ) {
            Box(Modifier.size(8.dp).clip(CircleShape).background(SonareColor.Gold))
        }
        Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
            Text(m.titleDe, style = SonareType.uiHeading, color = SonareColor.TextPrimary)
            Text(m.evidenceDe, style = InsightCaptionStyle, color = SonareColor.TextSecondary)
        }
    }
}

@Composable
private fun SkillRow(s: WeeklyRecapComposer.SkillMove) {
    InsightRow(modifier = Modifier.testTag("weekly_recap_skill_${s.skill.id.lowercase()}")) {
        val status = when (s.move) {
            Move.UP -> "gestiegen"
            Move.DOWN -> "gesunken"
            Move.FIRST -> "erste Messung"
            Move.NOISE -> "nicht eindeutig"
        }
        val tone = if (s.move == Move.UP) SonareColor.SuccessText else SonareColor.TextSecondary
        if (LocalDensity.current.fontScale > 1.25f) {
            Text(s.skill.labelDe, style = SonareType.uiLabel, color = SonareColor.TextPrimary)
            Text(status, style = InsightCaptionStyle, color = tone)
        } else Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.CenterVertically) {
            Text(s.skill.labelDe, style = SonareType.uiLabel, color = SonareColor.TextPrimary, modifier = Modifier.weight(1f))
            Text(status, style = InsightCaptionStyle, color = tone)
        }
        RangeBar(s.now.low, s.now.high, s.now.mean)
        Text(WeeklyRecapComposer.moveLineDe(s), style = InsightCaptionStyle, color = SonareColor.TextSecondary)
    }
}

/** 0..100 track, the 80 % range as a band, the estimate as a dot, the internal target as a tick. Decorative. */
@Composable
private fun RangeBar(low: Double, high: Double, mean: Double) {
    BoxWithConstraints(Modifier.fillMaxWidth().height(14.dp).clearAndSetSemantics { }) {
        val w = maxWidth
        fun x(v: Double) = w * (v.coerceIn(0.0, 100.0) / 100.0).toFloat()
        Box(Modifier.fillMaxWidth().height(4.dp).offset(y = 5.dp).clip(RoundedCornerShape(2.dp)).background(SonareColor.Surface2))
        Box(
            Modifier.offset(x = x(low), y = 3.dp).width((x(high) - x(low)).coerceAtLeast(4.dp)).height(8.dp)
                .clip(RoundedCornerShape(4.dp)).background(SonareColor.Accent.copy(alpha = 0.45f))
        )
        Box(Modifier.offset(x = x(mean) - 5.dp, y = 2.dp).size(10.dp).clip(CircleShape).background(SonareColor.AccentText))
        Box(Modifier.offset(x = x(WeeklyRecapComposer.TARGET) - 1.dp).width(2.dp).height(14.dp).background(SonareColor.TextTertiary))
    }
}
