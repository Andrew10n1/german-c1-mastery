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
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.data.local.LearningObservationEntity
import com.example.domain.engine.MasterControlState
import com.example.ui.ds.DsCard
import com.example.ui.ds.DsIconChip
import com.example.ui.ds.DsMood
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
 * Heute — merged home: the coach's directive and today's plan (from the
 * Tagesplan extraction, TodayPlanSections) plus the glanceable cockpit stats.
 * Signature stays stable for the paused screen-contract test.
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
    val queue = controlState.dailySessionQueue
    val totalMinutes = queue.sumOf { it.estimatedMinutes }.takeIf { it > 0 }
        ?: controlState.directive.estimatedMinutes
    val dateLabel = remember {
        SimpleDateFormat("EEEE, d. MMMM", Locale.GERMAN).format(Date())
    }

    DsScreen(modifier = modifier) {
        DsScreenHeader(
            kicker = dateLabel,
            title = "Heute",
            subtitle = "Willkommen zurück. Dein Coach hat ${queue.size} Sektoren · $totalMinutes Min für dich geplant.",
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

        // Directive hero, daily goal, sector cards and the start CTA
        TodayPlanSections(
            controlState = controlState,
            onStartSession = { onStartSession(totalMinutes) }
        )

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
                }
            }
        }
    }
}
