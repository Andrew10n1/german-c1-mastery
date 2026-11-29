package com.example.ui.components

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.shrinkVertically
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowForward
import androidx.compose.material.icons.rounded.AccountTree
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.Bolt
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.Extension
import androidx.compose.material.icons.rounded.Forum
import androidx.compose.material.icons.rounded.Gavel
import androidx.compose.material.icons.rounded.Hub
import androidx.compose.material.icons.rounded.MenuBook
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.Quiz
import androidx.compose.material.icons.rounded.RecordVoiceOver
import androidx.compose.material.icons.rounded.Star
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.domain.model.C1Pillar
import com.example.domain.model.ContextTrack
import com.example.domain.model.PrioritizedRepoUnit
import com.example.ui.theme.LocalVibePalette
import com.example.ui.theme.contentColorOnAccent

fun pillarIcon(pillar: C1Pillar): ImageVector = when (pillar) {
    C1Pillar.NOMINALISIERUNG -> Icons.Rounded.AccountTree
    C1Pillar.KONJUNKTIV -> Icons.Rounded.Forum
    C1Pillar.SATZGEFUEGE -> Icons.Rounded.Hub
    C1Pillar.NOMEN_VERB,
    // D7 (29 Nov 2026): the collocation patterns share NOMEN_VERB's icon.
    C1Pillar.ADJEKTIV_NOMEN,
    C1Pillar.VERB_ADVERB -> Icons.Rounded.Extension
    C1Pillar.MODALPARTIKELN -> Icons.Rounded.AutoAwesome
    C1Pillar.RHETORIK -> Icons.Rounded.Gavel
}




@Composable
private fun RepoUnitPlinth(
    item: PrioritizedRepoUnit,
    bookBadge: String,
    contextGoal: String,
    accent: Color,
    isExpanded: Boolean,
    isPinnedInCommander: Boolean,
    unresolvedMistakesCount: Int,
    modifier: Modifier = Modifier
) {
    val palette = LocalVibePalette.current
    Surface(
        modifier = modifier,
        shape = RoundedCornerShape(palette.visualStyle.optionRadiusDp.dp),
        color = palette.cardSurface,
        border = BorderStroke(
            width = if (isExpanded || isPinnedInCommander || item.isParetoVital20) 1.5.dp else 1.dp,
            color = when {
                isExpanded -> accent
                isPinnedInCommander -> palette.primaryAccent.copy(alpha = 0.78f)
                item.isParetoVital20 -> palette.goldAccent.copy(alpha = 0.65f)
                else -> palette.borderStroke
            }
        )
    ) {
        Column(
            modifier = Modifier.padding(horizontal = 14.dp, vertical = 10.dp),
            verticalArrangement = Arrangement.spacedBy(4.dp)
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                Text(
                    text = when {
                        unresolvedMistakesCount > 0 -> "FIX $unresolvedMistakesCount FEHLER"
                        isPinnedInCommander -> "COMMANDER FOKUS ⚡"
                        else -> item.statusBadge
                    },
                    style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                    color = accent,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                Surface(
                    shape = RoundedCornerShape(palette.visualStyle.miniRadiusDp.dp),
                    color = palette.secondaryAccent.copy(alpha = 0.14f)
                ) {
                    Text(
                        text = bookBadge,
                        style = MaterialTheme.typography.labelSmall,
                        color = palette.secondaryAccent,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier.padding(horizontal = 6.dp, vertical = 1.dp)
                    )
                }
            }
            Text(
                text = item.unit.title,
                style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.SemiBold),
                color = palette.textPrimary,
                maxLines = 2,
                overflow = TextOverflow.Ellipsis
            )
            Text(
                text = contextGoal,
                style = MaterialTheme.typography.bodySmall,
                color = palette.textSecondary,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }
    }
}

@Composable
private fun SculptedMasteryMedallion(
    rank: Int,
    pillar: C1Pillar,
    masteryPercent: Int,
    hasScoredEvidence: Boolean,
    isVital: Boolean,
    isSelected: Boolean,
    accent: Color
) {
    val palette = LocalVibePalette.current
    Box(
        modifier = Modifier.size(74.dp),
        contentAlignment = Alignment.Center
    ) {
        Canvas(modifier = Modifier.fillMaxSize()) {
            val strokeWidth = 5.dp.toPx()
            val pad = strokeWidth / 2f + 3.dp.toPx()
            val arcSize = Size(size.width - pad * 2, size.height - pad * 2)

            if (isVital || isSelected) {
                drawCircle(
                    color = accent.copy(alpha = if (isSelected) 0.22f else 0.12f),
                    radius = size.minDimension / 2f
                )
            }

            drawArc(
                color = accent.copy(alpha = 0.18f),
                startAngle = -90f,
                sweepAngle = 360f,
                useCenter = false,
                topLeft = Offset(pad, pad),
                size = arcSize,
                style = Stroke(width = strokeWidth, cap = StrokeCap.Round)
            )

            drawArc(
                color = accent,
                startAngle = -90f,
                sweepAngle = if (hasScoredEvidence) (masteryPercent.coerceIn(4, 100) / 100f) * 360f else 0f,
                useCenter = false,
                topLeft = Offset(pad, pad),
                size = arcSize,
                style = Stroke(width = strokeWidth, cap = StrokeCap.Round)
            )
        }

        val selectedFg = contentColorOnAccent(accent)
        Surface(
            modifier = Modifier.size(52.dp),
            shape = CircleShape,
            color = if (isSelected) accent else palette.cardSurface,
            border = BorderStroke(1.5.dp, accent)
        ) {
            Column(
                modifier = Modifier.fillMaxSize(),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.Center
            ) {
                Icon(
                    imageVector = if (hasScoredEvidence && masteryPercent >= 85) Icons.Rounded.Check else pillarIcon(pillar),
                    contentDescription = pillar.titleDe,
                    tint = if (isSelected) selectedFg else accent,
                    modifier = Modifier.size(20.dp)
                )
                Text(
                    text = if (hasScoredEvidence) "$masteryPercent%" else "—",
                    style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                    color = if (isSelected) selectedFg else palette.textPrimary
                )
            }
        }

        Surface(
            shape = CircleShape,
            color = palette.imprintStageBg,
            border = BorderStroke(1.dp, accent),
            modifier = Modifier
                .align(Alignment.TopEnd)
                .size(22.dp)
        ) {
            Box(contentAlignment = Alignment.Center) {
                Text(
                    text = "$rank",
                    style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                    color = palette.imprintStageText
                )
            }
        }
    }
}


