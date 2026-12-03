package com.example.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.ui.ds.DsGlowButton
import com.example.ui.ds.DsKickerStyle
import com.example.ui.ds.DsLinearProgress
import com.example.ui.ds.DsSpace
import com.example.ui.icons.AppIcon
import com.example.ui.theme.LocalVibePalette
import com.example.ui.theme.SpectralReadingFamily

/** The key phrase the stage prints in brass: the German expression and, when
 * the card has one, what it means. Sourced from the lead beat's own card —
 * never invented at the call site. */
internal data class ExamStagePhrase(
    val german: String,
    val meaning: String?
)

/**
 * The lit stage (Exam Stage direction, 30 Nov 2026).
 *
 * One screen, one subject: today's text or task sits alone under a warm
 * spotlight — heading, the phrase that matters, one start action, and a
 * hairline ledger of the day. Everything else on Heute is subordinate to
 * this block.
 *
 * Deliberately still: the spotlight is painted, not animated. The repo's
 * motion rework (29 Nov 2026) removed entrance sweeps because "the value
 * matters; the sweep does not", and this stage is the screen's value.
 */
@Composable
internal fun ExamStageHero(
    dateline: String,
    greeting: String,
    eyebrow: String,
    headline: String,
    standfirst: String?,
    phrase: ExamStagePhrase?,
    minutesToday: Int,
    goalMinutes: Int,
    actionLabel: String,
    onAction: () -> Unit,
    actionEnabled: Boolean = true,
    modifier: Modifier = Modifier
) {
    val palette = LocalVibePalette.current
    val stageShape = RoundedCornerShape(palette.visualStyle.stageRadiusDp.dp)
    val brass = palette.primaryAccent
    val progress = if (goalMinutes > 0) minutesToday.toFloat() / goalMinutes else 0f

    Column(
        modifier = modifier
            .fillMaxWidth()
            .clip(stageShape)
            .background(
                Brush.verticalGradient(
                    listOf(palette.imprintStageSurface, palette.imprintStageBg)
                )
            )
            .drawBehind {
                // Spotlight: one pool of warm light falling from the upper
                // left, the way a single stage lamp falls on one object.
                drawRect(
                    brush = Brush.radialGradient(
                        colors = listOf(
                            brass.copy(alpha = 0.16f),
                            brass.copy(alpha = 0.05f),
                            Color.Transparent
                        ),
                        center = Offset(size.width * 0.28f, -size.height * 0.04f),
                        radius = size.width * 1.05f
                    )
                )
                // Brass hairline: the top edge of the stage, brightest at the
                // left where the light comes from.
                drawRect(
                    brush = Brush.horizontalGradient(
                        colors = listOf(
                            brass.copy(alpha = 0.75f),
                            brass.copy(alpha = 0.18f),
                            Color.Transparent
                        )
                    ),
                    topLeft = Offset.Zero,
                    size = Size(size.width, 1.dp.toPx())
                )
            }
            .padding(horizontal = 20.dp, vertical = 20.dp),
        verticalArrangement = Arrangement.spacedBy(DsSpace.md)
    ) {
        Text(
            text = dateline.uppercase(),
            style = DsKickerStyle,
            color = palette.imprintStageSubtext,
            maxLines = adaptiveMaxLines(1),
            overflow = TextOverflow.Ellipsis
        )

        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.Bottom
        ) {
            Text(
                text = greeting,
                style = MaterialTheme.typography.titleMedium.copy(
                    fontFamily = SpectralReadingFamily,
                    fontStyle = FontStyle.Italic,
                    fontWeight = FontWeight.Medium
                ),
                color = palette.imprintStageText.copy(alpha = 0.92f),
                maxLines = adaptiveMaxLines(1),
                overflow = TextOverflow.Ellipsis,
                modifier = Modifier.weight(1f)
            )
            Spacer(modifier = Modifier.width(DsSpace.md))
            Text(
                text = eyebrow.uppercase(),
                style = DsKickerStyle,
                color = brass,
                maxLines = adaptiveMaxLines(1),
                overflow = TextOverflow.Ellipsis
            )
        }

        Text(
            text = headline,
            style = MaterialTheme.typography.displaySmall,
            color = palette.imprintStageText,
            maxLines = adaptiveMaxLines(4),
            overflow = TextOverflow.Ellipsis
        )

        if (!standfirst.isNullOrBlank()) {
            // Fux keeps his seat on the stage (mascot lane, 29 Nov 2026):
            // he appears only beside real focus data and adds no copy of
            // his own — the engine's sentence does the talking.
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(DsSpace.sm),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = standfirst,
                    style = MaterialTheme.typography.bodyMedium,
                    color = palette.imprintStageSubtext,
                    maxLines = adaptiveMaxLines(3),
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.weight(1f)
                )
            }
        }

        if (phrase != null) {
            // The phrase is a quotation on the stage, not a card: a brass
            // margin rule, the German line in the reading serif, the meaning
            // beneath in the quiet stone.
            Row(modifier = Modifier.fillMaxWidth()) {
                Box(
                    modifier = Modifier
                        .width(2.dp)
                        .height(38.dp)
                        .background(brass.copy(alpha = 0.85f))
                )
                Spacer(modifier = Modifier.width(DsSpace.md))
                Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                    Text(
                        text = "Schlüsselphrase",
                        style = DsKickerStyle,
                        color = palette.imprintStageSubtext
                    )
                    Text(
                        text = phrase.german,
                        style = MaterialTheme.typography.headlineSmall.copy(
                            fontFamily = SpectralReadingFamily,
                            fontStyle = FontStyle.Italic,
                            fontWeight = FontWeight.Medium
                        ),
                        color = palette.goldAccent,
                        maxLines = adaptiveMaxLines(3),
                        overflow = TextOverflow.Ellipsis
                    )
                    if (!phrase.meaning.isNullOrBlank()) {
                        Text(
                            text = phrase.meaning,
                            style = MaterialTheme.typography.bodySmall,
                            color = palette.imprintStageSubtext,
                            maxLines = adaptiveMaxLines(2),
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                }
            }
        }

        DsGlowButton(
            text = actionLabel,
            onClick = onAction,
            icon = AppIcon.PLAY,
            enabled = actionEnabled,
            testTag = "start_session_btn"
        )

        Column(verticalArrangement = Arrangement.spacedBy(DsSpace.sm)) {
            DsLinearProgress(progress = progress, height = 3.dp)
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Text(
                    text = "$minutesToday von $goalMinutes Minuten heute",
                    style = MaterialTheme.typography.labelSmall.copy(letterSpacing = 0.6.sp),
                    color = palette.imprintStageSubtext,
                    maxLines = adaptiveMaxLines(1)
                )
                if (minutesToday >= goalMinutes && goalMinutes > 0) {
                    Text(
                        text = "Tagesziel erreicht",
                        style = MaterialTheme.typography.labelSmall.copy(
                            letterSpacing = 0.6.sp,
                            fontWeight = FontWeight.Bold
                        ),
                        color = brass,
                        maxLines = adaptiveMaxLines(1)
                    )
                }
            }
        }
    }
}
