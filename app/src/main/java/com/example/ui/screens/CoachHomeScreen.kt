package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import com.example.ROUTE_PLAN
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
import androidx.compose.foundation.layout.widthIn
import androidx.compose.ui.draw.clip
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.data.local.LearningObservationEntity
import com.example.domain.engine.MasterControlState
import com.example.ui.components.ThemeIcon
import com.example.ui.icons.AppIcon
import com.example.ui.theme.LocalVibePalette
import com.example.ui.theme.contentColorOnAccent

@Composable
fun CoachHomeScreen(
    openSubScreen: (String) -> Unit = {},
    controlState: MasterControlState,
    learningObservations: List<LearningObservationEntity>,
    onStartSession: (Int) -> Unit,
    onOpenProfile: () -> Unit = {},
    isAdaptiveTaskPreparing: Boolean = false,
    adaptiveTaskPreparationError: String? = null,
    modifier: Modifier = Modifier
) {
    val palette = LocalVibePalette.current
    val directive = controlState.directive
    var showControllerRationale by remember { mutableStateOf(false) }

    Column(
        modifier = modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(horizontal = 18.dp, vertical = 14.dp),
        verticalArrangement = Arrangement.spacedBy(24.dp),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Column(
            modifier = Modifier.widthIn(max = 620.dp).fillMaxWidth(),
            verticalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Surface(
                    modifier = Modifier.size(44.dp),
                    shape = CircleShape,
                    color = palette.heroSecondaryAccent.copy(alpha = 0.18f),
                    border = BorderStroke(1.dp, palette.heroSecondaryAccent.copy(alpha = 0.60f))
                ) {
                    Box(contentAlignment = Alignment.Center) {
                        Text(
                            "A",
                            style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                            color = palette.heroSecondaryAccent
                        )
                    }
                }
                Spacer(Modifier.width(10.dp))
                Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                    Text("Willkommen", style = MaterialTheme.typography.labelMedium, color = palette.textSecondary)
                    Text("Bereit für C1?", style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold), color = palette.textPrimary)
                }
                IconButton(
                    onClick = onOpenProfile,
                    modifier = Modifier
                        .testTag("open_profile_btn")
                        .semantics { contentDescription = "Einstellungen öffnen" }
                ) {
                    ThemeIcon(icon = AppIcon.SETTINGS, tint = palette.primaryAccent)
                }
            }

            Text(
                "Lernen",
                style = MaterialTheme.typography.headlineSmall.copy(fontWeight = FontWeight.Bold),
                color = palette.textPrimary
            )

            // Controller Directive Card with inline rationale
            Surface(
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(18.dp),
                color = palette.cardSurface,
                border = BorderStroke(1.dp, palette.borderStroke)
            ) {
                Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                            Text(
                                directive.headline,
                                style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                                color = palette.textPrimary
                            )
                            Text(
                                "${directive.estimatedMinutes} Min. · ${directive.targetPillar.shortLabel}",
                                style = MaterialTheme.typography.bodyMedium,
                                color = palette.textSecondary
                            )
                        }
                        // Inline "Warum?" toggle
                        TextButton(
                            onClick = { showControllerRationale = !showControllerRationale },
                            modifier = Modifier.testTag("why_toggle_btn")
                        ) {
                            Text(if (showControllerRationale) "Weniger" else "Warum?")
                        }
                    }

                    // Inline controller rationale (expanded)
                    if (showControllerRationale) {
                        Surface(
                            modifier = Modifier.fillMaxWidth(),
                            shape = RoundedCornerShape(12.dp),
                            color = palette.imprintStageBg.copy(alpha = 0.6f)
                        ) {
                            Column(modifier = Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                                Text(
                                    directive.rationale,
                                    style = MaterialTheme.typography.bodyMedium,
                                    color = palette.imprintStageText
                                )
                                Text(
                                    "Controller-Modus: ${controlState.strategyMode.title} · Fokus: ${directive.targetPillar.titleDe}",
                                    style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Medium),
                                    color = palette.heroSecondaryAccent
                                )
                                directive.targetRepoUnitId?.let { unitId ->
                                    Text(
                                        "Repo-Unit: $unitId",
                                        style = MaterialTheme.typography.labelSmall,
                                        color = palette.imprintStageSubtext
                                    )
                                }
                                directive.targetPersonalizedId?.let { persId ->
                                    Text(
                                        "Persönlich: $persId",
                                        style = MaterialTheme.typography.labelSmall,
                                        color = palette.imprintStageSubtext
                                    )
                                }
                                directive.badgeText.let {
                                    Text(
                                        "Entscheidung: $it",
                                        style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.SemiBold),
                                        color = palette.goldAccent
                                    )
                                }
                            }
                        }
                    }
                }
            }

            // Quick status indicators
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                QuickStatChip(
                    label = "C1 Index",
                    value = controlState.overallC1Index.toInt(),
                    accent = palette.primaryAccent,
                    modifier = Modifier.weight(1f)
                )
                QuickStatChip(
                    label = "Readiness",
                    value = controlState.functionalC1ReadinessPercent,
                    accent = palette.secondaryAccent,
                    modifier = Modifier.weight(1f)
                )
                QuickStatChip(
                    label = "Exam",
                    value = controlState.examReadinessPercent,
                    accent = palette.tertiaryAccent,
                    modifier = Modifier.weight(1f)
                )
                QuickStatChip(
                    label = "Streak",
                    value = controlState.streakDays,
                    accent = palette.goldAccent,
                    modifier = Modifier.weight(1f)
                )
            }

            // Error indicator if any
            if (controlState.unresolvedMistakes.isNotEmpty()) {
                Surface(
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(12.dp),
                    color = palette.warningRed.copy(alpha = 0.12f),
                    border = BorderStroke(1.dp, palette.warningRed.copy(alpha = 0.4f))
                ) {
                    Column(modifier = Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(
                                "${controlState.unresolvedMistakes.size} offene Stolpersteine",
                                style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold),
                                color = palette.warningRed
                            )
                            Text(
                                controlState.dominantErrorArchetype?.labelDe ?: "Muster-Erkennung",
                                style = MaterialTheme.typography.labelSmall,
                                color = palette.warningRed
                            )
                        }
                        Text(
                            "Diese werden in der Session priorisiert bearbeitet.",
                            style = MaterialTheme.typography.bodySmall,
                            color = palette.textSecondary
                        )
                    }
                }
            }

            // Adaptive task preparation indicator
            if (isAdaptiveTaskPreparing) {
                Surface(
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(12.dp),
                    color = palette.secondaryAccent.copy(alpha = 0.12f),
                    border = BorderStroke(1.dp, palette.secondaryAccent.copy(alpha = 0.4f))
                ) {
                    Column(modifier = Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Text(
                                "Adaptive Aufgabe wird vorbereitet…",
                                style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold),
                                color = palette.secondaryAccent
                            )
                            androidx.compose.material3.CircularProgressIndicator(
                                modifier = Modifier.size(20.dp),
                                color = palette.secondaryAccent,
                                strokeWidth = 2.dp
                            )
                        }
                    }
                }
            }
            adaptiveTaskPreparationError?.let { error ->
                Surface(
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(12.dp),
                    color = palette.warningRed.copy(alpha = 0.12f),
                    border = BorderStroke(1.dp, palette.warningRed.copy(alpha = 0.4f))
                ) {
                    Text(error, modifier = Modifier.padding(12.dp), color = palette.warningRed, style = MaterialTheme.typography.bodySmall)
                }
            }

            // Main start session button - controller decides, user confirms
            Button(
                onClick = { openSubScreen(ROUTE_PLAN) },
                modifier = Modifier.fillMaxWidth().height(58.dp),
                enabled = !isAdaptiveTaskPreparing,
                shape = RoundedCornerShape(16.dp),
                colors = ButtonDefaults.buttonColors(
                    containerColor = palette.primaryAccent,
                    contentColor = contentColorOnAccent(palette.primaryAccent)
                )
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.Center,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        "Session starten: ${directive.headline}",
                        style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold)
                    )
                }
            }

            // Secondary: Controller strategy info (read-only, no navigation)
            Text(
                "Strategie: ${controlState.strategyMode.title} · ${controlState.cognitiveLoad.label}",
                style = MaterialTheme.typography.labelMedium,
                color = palette.textSecondary
            )
        }
    }
}

@Composable
private fun QuickStatChip(
    label: String,
    value: Int,
    accent: androidx.compose.ui.graphics.Color,
    modifier: Modifier = Modifier
) {
    val palette = LocalVibePalette.current
    Surface(
        modifier = modifier
            .height(64.dp)
            .clip(RoundedCornerShape(12.dp))
            .background(palette.elevatedSurface),
        shape = RoundedCornerShape(12.dp),
        color = palette.elevatedSurface,
        border = BorderStroke(1.dp, palette.borderStroke)
    ) {
        Column(
            modifier = Modifier.fillMaxSize().padding(10.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(2.dp)
        ) {
            Text(
                text = label,
                style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                color = palette.textSecondary
            )
            Text(
                text = "$value%",
                style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
                color = accent
            )
        }
    }
}