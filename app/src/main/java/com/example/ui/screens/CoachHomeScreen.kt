package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.OpenInNew
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material3.Button
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalUriHandler
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.data.local.LearningObservationEntity
import com.example.domain.engine.MasterControlState
import com.example.domain.model.C1SkillDomain
import com.example.ui.components.VibeSignatureMark
import com.example.ui.theme.LocalVibePalette
import com.example.ui.theme.VibeVisualStyle

private val SessionDurationOptions = listOf(10, 15, 20, 25, 30, 45)

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun CoachHomeScreen(
    controlState: MasterControlState,
    learningObservations: List<LearningObservationEntity>,
    onSelectDuration: (Int) -> Unit,
    onStartSession: (Int) -> Unit,
    isAdaptiveTaskPreparing: Boolean = false,
    adaptiveTaskPreparationError: String? = null,
    modifier: Modifier = Modifier
) {
    val palette = LocalVibePalette.current
    val uriHandler = LocalUriHandler.current
    var selectedDuration by remember(controlState.dailyGoalMinutes) {
        mutableIntStateOf(controlState.dailyGoalMinutes)
    }
    val directive = controlState.directive
    val hasScoredEvidence = learningObservations.any { it.isValid && it.scorePercent != null }
    val latestComparable = remember(learningObservations) {
        learningObservations
            .asSequence()
            .filter { it.isValid && it.scorePercent != null }
            .groupBy { it.taskType to it.itemVersion }
            .values
            .mapNotNull { records ->
                val ordered = records.sortedBy { it.createdAt }
                if (ordered.size < 2) null else ordered.takeLast(2)
            }
            .maxByOrNull { it.last().createdAt }
    }

    Column(
        modifier = modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(horizontal = 18.dp, vertical = 14.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Column(
            modifier = Modifier.widthIn(max = 620.dp).fillMaxWidth(),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            Text(
                text = "DEIN C1 STUDIO",
                style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                color = palette.primaryAccent
            )
            Text(
                text = "Heute zählt der\nnächste Schritt.",
                style = MaterialTheme.typography.headlineMedium.copy(fontWeight = FontWeight.Bold),
                color = palette.textPrimary,
                lineHeight = MaterialTheme.typography.headlineMedium.lineHeight
            )

            Surface(
                shape = RoundedCornerShape(palette.visualStyle.heroRadiusDp.dp),
                color = palette.imprintStageBg,
                border = BorderStroke(
                    if (palette.visualStyle.heroRadiusDp <= 20) 1.5.dp else 1.dp,
                    palette.primaryAccent.copy(alpha = 0.55f)
                )
            ) {
                Box(modifier = Modifier.fillMaxWidth().height(250.dp)) {
                    Image(
                        painter = painterResource(palette.heroDrawableRes),
                        contentDescription = "${palette.theme.displayName} Studio",
                        contentScale = ContentScale.Crop,
                        modifier = Modifier.fillMaxSize()
                    )
                    Box(
                        modifier = Modifier
                            .fillMaxSize()
                            .background(
                                Brush.verticalGradient(
                                    listOf(
                                        palette.heroTintTop,
                                        Color.Transparent,
                                        palette.heroTintBottom
                                    )
                                )
                            )
                    )
                    Row(
                        modifier = Modifier.align(Alignment.TopStart).padding(16.dp),
                        horizontalArrangement = Arrangement.spacedBy(7.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Surface(
                            shape = RoundedCornerShape(palette.visualStyle.smallRadiusDp.dp),
                            color = palette.primaryAccent
                        ) {
                            Text(
                                text = palette.theme.shortChip,
                                modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp),
                                style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Black),
                                color = palette.onPrimaryAccent
                            )
                        }
                        Text(
                            text = "PERSONAL LEARNING STUDIO",
                            style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                            color = Color.White.copy(alpha = 0.88f)
                        )
                    }
                    VibeSignatureMark(
                        theme = palette.theme,
                        modifier = Modifier
                            .align(Alignment.TopEnd)
                            .padding(top = 52.dp, end = 16.dp)
                            .width(92.dp)
                            .height(66.dp),
                        opacity = 0.88f
                    )
                    Column(
                        modifier = Modifier.align(Alignment.BottomStart).padding(18.dp),
                        verticalArrangement = Arrangement.spacedBy(7.dp)
                    ) {
                        Text(
                            text = "DEINE MISSION · ${controlState.selectedContextTrack.shortLabel.uppercase()}",
                            style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                            color = palette.secondaryAccent
                        )
                        Text(
                            text = directive.headline,
                            style = MaterialTheme.typography.headlineSmall.copy(fontWeight = FontWeight.Bold),
                            color = Color.White,
                            maxLines = 2,
                            overflow = TextOverflow.Ellipsis
                        )
                        Text(
                            text = directive.rationale.ifBlank { controlState.aiDiagnosticBriefing },
                            style = MaterialTheme.typography.bodySmall,
                            color = Color.White.copy(alpha = 0.86f),
                            maxLines = 2,
                            overflow = TextOverflow.Ellipsis
                        )
                        Text(
                            text = "${directive.estimatedMinutes} MIN  ·  ADAPTIV",
                            style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                            color = Color.White.copy(alpha = 0.72f)
                        )
                    }
                }
            }

            Surface(
                shape = RoundedCornerShape(palette.visualStyle.largeRadiusDp.dp),
                color = palette.cardSurface,
                border = BorderStroke(1.dp, palette.borderStroke)
            ) {
                Column(
                    modifier = Modifier.fillMaxWidth().padding(16.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Row(
                            modifier = Modifier.weight(1f),
                            horizontalArrangement = Arrangement.spacedBy(14.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Box(contentAlignment = Alignment.Center, modifier = Modifier.width(68.dp).height(68.dp)) {
                                CircularProgressIndicator(
                                    progress = {
                                        if (hasScoredEvidence) {
                                            (controlState.overallC1Index / 100f).coerceIn(0f, 1f)
                                        } else 0f
                                    },
                                    modifier = Modifier.fillMaxSize(),
                                    color = palette.tertiaryAccent,
                                    trackColor = palette.elevatedSurface,
                                    strokeWidth = 5.dp
                                )
                                Text(
                                    text = if (hasScoredEvidence) "${controlState.overallC1Index.toInt()}" else "—",
                                    style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                                    color = palette.textPrimary
                                )
                            }
                            Column(
                                modifier = Modifier.weight(1f),
                                verticalArrangement = Arrangement.spacedBy(3.dp)
                            ) {
                                Text(
                                    text = "Deine Entwicklung",
                                    style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                                    color = palette.textPrimary
                                )
                                Text(
                                    text = if (hasScoredEvidence) {
                                        "${controlState.cefrLevel} · Readiness aus bewerteten Aufgaben"
                                    } else {
                                        "Die Baseline entsteht durch bewertete Aufgaben."
                                    },
                                    style = MaterialTheme.typography.bodySmall,
                                    color = palette.textSecondary
                                )
                            }
                        }
                    }
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        MetricPill(
                            label = "BELEGE",
                            value = learningObservations.count { it.isValid && it.scorePercent != null }.toString(),
                            palette = palette,
                            modifier = Modifier.weight(1f)
                        )
                        MetricPill(
                            label = "LEVEL",
                            value = if (hasScoredEvidence) controlState.cefrLevel else "—",
                            palette = palette,
                            modifier = Modifier.weight(1f)
                        )
                        MetricPill(
                            label = "STUDIO",
                            value = palette.theme.shortChip,
                            palette = palette,
                            modifier = Modifier.weight(1f)
                        )
                    }
                    latestComparable?.let { pair ->
                        val before = pair.first().scorePercent
                        val after = pair.last().scorePercent
                        if (before != null && after != null) {
                            val label = skillLabel(pair.last().taskType)
                            Text(
                                text = "$label: $before% → $after% (${if (after - before >= 0) "+" else ""}${after - before} Punkte, vergleichbare Aufgabe)",
                                style = MaterialTheme.typography.bodySmall,
                                color = palette.textSecondary
                            )
                        }
                    } ?: Text(
                        text = "Vergleichbare Ergebnisse werden noch gesammelt; Aktivität allein zählt nicht als Fortschritt.",
                        style = MaterialTheme.typography.bodySmall,
                        color = palette.textSecondary
                    )
                }
            }

            controlState.activeAdaptiveTask?.let { task ->
                Surface(
                    shape = RoundedCornerShape(palette.visualStyle.largeRadiusDp.dp),
                    color = palette.cardSurface,
                    border = BorderStroke(1.dp, palette.secondaryAccent.copy(alpha = 0.45f))
                ) {
                    Column(
                        modifier = Modifier.fillMaxWidth().padding(16.dp),
                        verticalArrangement = Arrangement.spacedBy(7.dp)
                    ) {
                        Text(
                            text = if (task.stage == "DELAYED_TRANSFER") "VERZÖGERTER TRANSFER" else "DEIN LERNFOKUS",
                            style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                            color = palette.secondaryAccent
                        )
                        Text(
                            text = task.objectiveDe,
                            style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.SemiBold),
                            color = palette.textPrimary
                        )
                        Text(
                            text = task.evidenceSummaryDe,
                            style = MaterialTheme.typography.bodySmall,
                            color = palette.textSecondary
                        )
                        if (
                            C1SkillDomain.fromId(task.skillId) in
                            setOf(C1SkillDomain.SPEAKING, C1SkillDomain.WRITING)
                        ) {
                            when {
                                isAdaptiveTaskPreparing -> Text(
                                    text = "Erstelle eine echte ${C1SkillDomain.fromId(task.skillId)?.labelDe}-Aufgabe ...",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = palette.secondaryAccent
                                )
                                adaptiveTaskPreparationError != null -> Text(
                                    text = "Aufgabe konnte nicht vorbereitet werden: $adaptiveTaskPreparationError",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = palette.warningRed
                                )
                                controlState.activeAdaptiveProductionPrompts.size == 3 -> Text(
                                    text = "Bereit: drei neue, bewertbare ${C1SkillDomain.fromId(task.skillId)?.labelDe}-Aufgaben.",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = palette.tertiaryAccent
                                )
                            }
                        }
                        task.sourceResourceSummary?.takeIf { it.isNotBlank() }?.let { summary ->
                            Text(
                                text = summary,
                                style = MaterialTheme.typography.bodySmall,
                                color = palette.textSecondary
                            )
                        }
                        val resourceUrl = task.sourceResourceUrl
                        val resourceTitle = task.sourceResourceTitle
                        if (!resourceUrl.isNullOrBlank() && !resourceTitle.isNullOrBlank()) {
                            TextButton(onClick = { uriHandler.openUri(resourceUrl) }) {
                                Text(resourceTitle, maxLines = 1, overflow = TextOverflow.Ellipsis)
                                Spacer(Modifier.width(6.dp))
                                androidx.compose.material3.Icon(
                                    Icons.Rounded.OpenInNew,
                                    contentDescription = "Quelle öffnen"
                                )
                            }
                        }
                    }
                }
            }

            Surface(
                shape = RoundedCornerShape(palette.visualStyle.mediumRadiusDp.dp),
                color = palette.cardSurface,
                border = BorderStroke(1.dp, palette.borderStroke)
            ) {
                Column(
                    modifier = Modifier.fillMaxWidth().padding(16.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Text(
                        text = "Wie viel Zeit hast du?",
                        style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.SemiBold),
                        color = palette.textPrimary
                    )
                    FlowRow(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        SessionDurationOptions.forEach { minutes ->
                            val selected = selectedDuration == minutes
                            val chipShape = when (palette.visualStyle) {
                                VibeVisualStyle.WEISSACH_GALLERY -> RoundedCornerShape(8.dp)
                                VibeVisualStyle.AFFALTERBACH_PERFORMANCE -> RoundedCornerShape(4.dp)
                                VibeVisualStyle.EQ_AURORA -> CircleShape
                                VibeVisualStyle.SIGNAL_IDUNA -> RoundedCornerShape(4.dp)
                            }
                            Surface(
                                modifier = Modifier
                                    .clip(chipShape)
                                    .clickable {
                                        selectedDuration = minutes
                                        onSelectDuration(minutes)
                                    },
                                shape = chipShape,
                                color = if (selected) palette.primaryAccent else palette.elevatedSurface,
                                border = BorderStroke(
                                    1.dp,
                                    if (selected) palette.primaryAccent else palette.borderStroke
                                )
                            ) {
                                Text(
                                    text = "$minutes min",
                                    style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Bold),
                                    color = if (selected) palette.imprintStageBg else palette.textPrimary,
                                    modifier = Modifier.padding(horizontal = 15.dp, vertical = 9.dp)
                                )
                            }
                        }
                    }
                }
            }

            Button(
                onClick = { onStartSession(selectedDuration) },
                modifier = Modifier.fillMaxWidth().height(62.dp),
                shape = RoundedCornerShape(palette.visualStyle.mediumRadiusDp.dp),
                enabled = !isAdaptiveTaskPreparing
            ) {
                androidx.compose.material3.Icon(
                    Icons.Rounded.PlayArrow,
                    contentDescription = null
                )
                Spacer(Modifier.width(8.dp))
                Text(
                    text = if (isAdaptiveTaskPreparing) {
                        "Aufgabe wird vorbereitet …"
                    } else if (adaptiveTaskPreparationError != null) {
                        "Erneut vorbereiten · $selectedDuration Min."
                    } else {
                        "Training starten · $selectedDuration Min."
                    },
                    style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold)
                )
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.Center,
                verticalAlignment = Alignment.CenterVertically
            ) {
                androidx.compose.material3.Icon(
                    Icons.Rounded.AutoAwesome,
                    contentDescription = null,
                    tint = palette.secondaryAccent
                )
                Spacer(Modifier.width(6.dp))
                Text(
                    text = "Der Controller wählt Inhalt und Reihenfolge anhand deiner Ergebnisse.",
                    style = MaterialTheme.typography.labelSmall,
                    color = palette.textSecondary
                )
            }
        }
    }
}

@Composable
private fun MetricPill(
    label: String,
    value: String,
    palette: com.example.ui.theme.VibePalette,
    modifier: Modifier = Modifier
) {
    Surface(
        modifier = modifier,
        shape = RoundedCornerShape(palette.visualStyle.smallRadiusDp.dp),
        color = palette.elevatedSurface
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 10.dp, vertical = 8.dp),
            horizontalArrangement = Arrangement.spacedBy(7.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Box(
                modifier = Modifier
                    .width(6.dp)
                    .height(6.dp)
                    .clip(CircleShape)
                    .background(palette.primaryAccent)
            )
            Column(verticalArrangement = Arrangement.spacedBy(1.dp)) {
                Text(
                    text = label,
                    style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                    color = palette.textSecondary
                )
                Text(
                    text = value,
                    style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold),
                    color = palette.textPrimary,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
        }
    }
}

private fun skillLabel(taskType: String): String = when (taskType) {
    "QUIZ" -> "Sprachpräzision"
    "SRS_RECALL" -> "Langzeitabruf"
    "WRITING" -> "Schreiben"
    "SITUATION_SPEAKING" -> "Sprechen im Kontext"
    "SPONTANEOUS_SPEAKING" -> "Spontanes Sprechen"
    "MEDIA_COMPREHENSION" -> "Hörverstehen"
    else -> "Bewertete Leistung"
}
