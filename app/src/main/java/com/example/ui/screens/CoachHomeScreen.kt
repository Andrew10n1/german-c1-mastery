package com.example.ui.screens

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.ROUTE_PLAN
import com.example.data.local.LearningObservationEntity
import com.example.domain.engine.MasterControlState
import com.example.ui.ds.DsCard
import com.example.ui.ds.DsGhostAction
import com.example.ui.ds.DsGlowButton
import com.example.ui.ds.DsHeroCard
import com.example.ui.ds.DsIconChip
import com.example.ui.ds.DsLinearProgress
import com.example.ui.ds.DsMonoValue
import com.example.ui.ds.DsMood
import com.example.ui.ds.DsPill
import com.example.ui.ds.DsScreen
import com.example.ui.ds.DsScreenHeader
import com.example.ui.ds.DsSectionHeader
import com.example.ui.ds.DsSpace
import com.example.ui.ds.DsStatTile
import com.example.ui.ds.accentFor
import com.example.ui.icons.AppIcon
import com.example.ui.theme.LocalVibePalette
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

/**
 * Home — the coach's cockpit. Rebuilt on the shared design system
 * (com.example.ui.ds); DailyPlanNavigatorScreen is the reference.
 */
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
    val dateLabel = remember {
        SimpleDateFormat("EEEE, d. MMMM", Locale.GERMAN).format(Date())
    }

    DsScreen(modifier = modifier) {
        DsScreenHeader(
            kicker = "Heute · $dateLabel",
            title = "Dein Coach",
            subtitle = "Dein Plan für heute steht. Ein Klick, dann geht es los.",
            trailing = {
                Box(
                    modifier = Modifier
                        .testTag("open_profile_btn")
                        .semantics { contentDescription = "Einstellungen öffnen" }
                        .clip(CircleShape)
                        .clickable(onClick = onOpenProfile)
                ) {
                    DsIconChip(
                        icon = AppIcon.SETTINGS,
                        mood = DsMood.NEUTRAL,
                        size = 44.dp
                    )
                }
            }
        )

        // Controller directive — the coach's call for today
        DsHeroCard(mood = DsMood.PRIMARY) {
            Row(horizontalArrangement = Arrangement.spacedBy(DsSpace.sm)) {
                DsPill(text = directive.badgeText, mood = DsMood.PRIMARY)
                if (directive.roiBadgeText.isNotBlank()) {
                    DsPill(text = directive.roiBadgeText, mood = DsMood.GOLD)
                }
            }
            Text(
                text = directive.headline,
                style = MaterialTheme.typography.headlineSmall.copy(fontWeight = FontWeight.Bold),
                color = palette.textPrimary
            )
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(DsSpace.md)
            ) {
                DsIconChip(icon = directive.targetPillar.icon, mood = DsMood.PRIMARY)
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = "Fokus heute",
                        style = MaterialTheme.typography.labelSmall,
                        color = palette.textSecondary
                    )
                    Text(
                        text = directive.targetPillar.titleDe,
                        style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
                        color = palette.textPrimary,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
                DsPill(
                    text = "${directive.estimatedMinutes} Min",
                    mood = DsMood.SECONDARY,
                    icon = AppIcon.TIMER
                )
            }
            DsGhostAction(
                text = if (showControllerRationale) "Weniger anzeigen" else "Warum diese Session?",
                onClick = { showControllerRationale = !showControllerRationale },
                testTag = "why_toggle_btn"
            )
            if (showControllerRationale) {
                Column(verticalArrangement = Arrangement.spacedBy(DsSpace.xs)) {
                    Text(
                        text = directive.rationale,
                        style = MaterialTheme.typography.bodyMedium,
                        color = palette.textSecondary
                    )
                    Text(
                        text = "Controller-Modus: ${controlState.strategyMode.title} · Fokus: ${directive.targetPillar.titleDe}",
                        style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Medium),
                        color = palette.accentFor(DsMood.SECONDARY)
                    )
                    directive.targetRepoUnitId?.let { unitId ->
                        Text(
                            text = "Repo-Unit: $unitId",
                            style = MaterialTheme.typography.labelSmall,
                            color = palette.textSecondary
                        )
                    }
                    directive.targetPersonalizedId?.let { persId ->
                        Text(
                            text = "Persönlich: $persId",
                            style = MaterialTheme.typography.labelSmall,
                            color = palette.textSecondary
                        )
                    }
                }
            }
        }

        // Cockpit stats
        DsSectionHeader(title = "Dein Stand")
        Column(verticalArrangement = Arrangement.spacedBy(DsSpace.cardGap)) {
            Row(horizontalArrangement = Arrangement.spacedBy(DsSpace.cardGap)) {
                DsStatTile(
                    value = "${controlState.overallC1Index.toInt()}%",
                    label = "C1 Index",
                    mood = DsMood.PRIMARY,
                    icon = AppIcon.PROGRESS,
                    modifier = Modifier.weight(1f)
                )
                DsStatTile(
                    value = "${controlState.functionalC1ReadinessPercent}%",
                    label = "Readiness",
                    mood = DsMood.SECONDARY,
                    icon = AppIcon.TACTICAL,
                    modifier = Modifier.weight(1f)
                )
            }
            Row(horizontalArrangement = Arrangement.spacedBy(DsSpace.cardGap)) {
                DsStatTile(
                    value = "${controlState.examReadinessPercent}%",
                    label = "Exam",
                    mood = DsMood.SUCCESS,
                    icon = AppIcon.QUIZ,
                    modifier = Modifier.weight(1f)
                )
                DsStatTile(
                    value = "${controlState.streakDays}",
                    label = "Streak",
                    mood = DsMood.GOLD,
                    icon = AppIcon.STREAK,
                    sublabel = "Tage in Folge",
                    modifier = Modifier.weight(1f)
                )
            }
        }

        // Daily goal
        DsCard {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = "TAGESZIEL",
                    style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                    color = palette.textSecondary
                )
                DsMonoValue(
                    text = "${controlState.minutesToday} / ${controlState.dailyGoalMinutes} Min",
                    color = palette.textPrimary
                )
            }
            DsLinearProgress(
                progress = if (controlState.dailyGoalMinutes > 0)
                    controlState.minutesToday.toFloat() / controlState.dailyGoalMinutes
                else 0f,
                mood = DsMood.SUCCESS
            )
        }

        // Open mistakes the coach will prioritize
        if (controlState.unresolvedMistakes.isNotEmpty()) {
            DsCard {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(DsSpace.md)
                ) {
                    DsIconChip(icon = AppIcon.ADAPTATION, mood = DsMood.DANGER)
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = "${controlState.unresolvedMistakes.size} offene Stolpersteine",
                            style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
                            color = palette.accentFor(DsMood.DANGER)
                        )
                        Text(
                            text = "Dein Coach priorisiert sie in der nächsten Session.",
                            style = MaterialTheme.typography.bodySmall,
                            color = palette.textSecondary
                        )
                    }
                    DsPill(
                        text = controlState.dominantErrorArchetype?.labelDe ?: "Muster",
                        mood = DsMood.DANGER
                    )
                }
            }
        }

        // Adaptive task preparation states
        if (isAdaptiveTaskPreparing) {
            DsCard {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(DsSpace.md)
                ) {
                    CircularProgressIndicator(
                        modifier = Modifier.size(22.dp),
                        color = palette.accentFor(DsMood.SECONDARY),
                        strokeWidth = 2.dp
                    )
                    Text(
                        text = "Dein Coach bereitet eine adaptive Aufgabe vor …",
                        style = MaterialTheme.typography.bodyMedium.copy(fontWeight = FontWeight.SemiBold),
                        color = palette.accentFor(DsMood.SECONDARY)
                    )
                }
            }
        }
        adaptiveTaskPreparationError?.let { error ->
            DsCard {
                Text(
                    text = error,
                    style = MaterialTheme.typography.bodySmall,
                    color = palette.accentFor(DsMood.DANGER)
                )
            }
        }

        Column(verticalArrangement = Arrangement.spacedBy(DsSpace.xs)) {
            DsGlowButton(
                text = "Session starten",
                onClick = { openSubScreen(ROUTE_PLAN) },
                icon = AppIcon.PLAY,
                enabled = !isAdaptiveTaskPreparing,
                testTag = "home_start_session_btn"
            )
            Text(
                text = "Strategie: ${controlState.strategyMode.title} · ${controlState.cognitiveLoad.label}",
                style = MaterialTheme.typography.labelMedium,
                color = palette.textSecondary,
                modifier = Modifier.fillMaxWidth()
            )
        }
    }
}
