package com.example.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextDecoration
import androidx.compose.ui.text.withStyle
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.domain.errorjournal.MistakeCategory
import com.example.domain.errorjournal.MistakeKind
import com.example.ui.ds.DaylightLabel
import com.example.ui.ds.Immersive
import com.example.ui.ds.SkillAccent
import com.example.ui.ds.daylightSerif

/** What one correction card shows, from either a fresh model reply or a journal record. */
internal data class CorrectionView(
    val sentence: String,
    val wrongSpan: String,
    val correctSentence: String,
    val rightSpan: String,
    val naturalSentence: String,
    val whyDe: String,
    val kind: MistakeKind,
    val category: MistakeCategory,
    val aiMade: Boolean,
)

internal fun correctionKindLabel(kind: MistakeKind, category: MistakeCategory): String =
    (if (kind == MistakeKind.UNNATURAL) "Richtig, aber unnatürlich" else "Fehler") + " · " + journalCategoryLabel(category)

/** [text] with the first case-insensitive occurrence of [span] styled; plain when the span is not found. */
internal fun markSpan(text: String, span: String, style: SpanStyle): AnnotatedString {
    val at = if (span.isBlank()) -1 else text.indexOf(span, ignoreCase = true)
    if (at < 0) return AnnotatedString(text)
    return buildAnnotatedString {
        append(text.substring(0, at))
        withStyle(style) { append(text.substring(at, at + span.length)) }
        append(text.substring(at + span.length))
    }
}

/**
 * One writing correction in the owner's record format (12 Dec 2026): his sentence with the slip marked, the corrected
 * sentence, the most natural version, and why. A model-made correction always carries its label.
 */
@Composable
internal fun WritingCorrectionCard(view: CorrectionView, tag: String, modifier: Modifier = Modifier, footer: @Composable () -> Unit = {}) {
    val ac = SkillAccent.Schreiben
    val label = DaylightLabel.copy(letterSpacing = 0.6.sp, fontSize = 12.sp, fontWeight = FontWeight.SemiBold)
    val body = DaylightLabel.copy(letterSpacing = 0.sp, fontWeight = FontWeight.Normal, fontSize = 15.sp, lineHeight = 22.sp)
    val reading = daylightSerif(19.sp).copy(lineHeight = 27.sp, fontWeight = FontWeight.Normal)
    Column(
        modifier.fillMaxWidth().clip(RoundedCornerShape(18.dp))
            .background(Immersive.Ink.copy(alpha = 0.72f))
            .border(1.dp, Color.White.copy(alpha = 0.10f), RoundedCornerShape(18.dp))
            .padding(18.dp).testTag(tag),
        verticalArrangement = Arrangement.spacedBy(6.dp),
    ) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Text(
                correctionKindLabel(view.kind, view.category).uppercase(),
                style = label, color = if (view.kind == MistakeKind.UNNATURAL) ac.glow else Immersive.Bad.copy(alpha = 0.95f),
                modifier = Modifier.testTag("${tag}_kind"),
            )
        }
        if (view.sentence.isNotBlank()) {
            Spacer(Modifier.height(4.dp))
            Text("DEIN SATZ", style = label, color = Color.White.copy(alpha = 0.55f))
            Text(
                markSpan(view.sentence, view.wrongSpan, SpanStyle(color = Immersive.Bad, textDecoration = TextDecoration.LineThrough)),
                style = reading, color = Color.White.copy(alpha = 0.78f), modifier = Modifier.testTag("${tag}_sentence"),
            )
            Spacer(Modifier.height(6.dp))
            Text("RICHTIG", style = label, color = Color.White.copy(alpha = 0.55f))
            Text(
                markSpan(view.correctSentence, view.rightSpan, SpanStyle(color = Immersive.Good, fontWeight = FontWeight.SemiBold)),
                style = reading, color = Color.White, modifier = Modifier.testTag("${tag}_correct"),
            )
        } else {
            Text(
                buildAnnotatedString {
                    withStyle(SpanStyle(color = Immersive.Bad, textDecoration = TextDecoration.LineThrough)) { append(view.wrongSpan) }
                    append("  →  ")
                    withStyle(SpanStyle(color = Immersive.Good, fontWeight = FontWeight.SemiBold)) { append(view.rightSpan) }
                },
                style = reading, color = Color.White, modifier = Modifier.testTag("${tag}_pair"),
            )
        }
        if (view.naturalSentence.isNotBlank()) {
            Spacer(Modifier.height(6.dp))
            Text("SO SAGT MAN ES NATÜRLICH", style = label, color = Color.White.copy(alpha = 0.55f))
            Text(view.naturalSentence, style = reading, color = ac.glow, modifier = Modifier.testTag("${tag}_natural"))
        }
        if (view.whyDe.isNotBlank()) {
            Spacer(Modifier.height(6.dp))
            Row {
                Text("Warum", style = body.copy(fontWeight = FontWeight.SemiBold), color = Color.White)
                Spacer(Modifier.width(10.dp))
                Text(view.whyDe, style = body, color = Color.White.copy(alpha = 0.86f), modifier = Modifier.weight(1f).testTag("${tag}_why"))
            }
        }
        if (view.aiMade) {
            Spacer(Modifier.height(2.dp))
            Text(
                "KI-Korrektur, modellgeschätzt, nicht von Menschen geprüft.",
                style = body.copy(fontSize = 12.sp, lineHeight = 17.sp), color = Color.White.copy(alpha = 0.55f),
                modifier = Modifier.testTag("${tag}_ai_label"),
            )
        }
        footer()
    }
}
