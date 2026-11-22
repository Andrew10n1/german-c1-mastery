package com.example.ui.screens

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.data.local.LearningObservationEntity
import com.example.domain.model.C1SkillDomain
import com.example.domain.engine.MasterControlState
import com.example.ui.WeeklyDashboardUiState
import com.example.ui.ds.DsLinearProgress
import kotlin.math.roundToInt
import com.example.ui.ds.DsCard
import com.example.ui.ds.DsGlowButton
import com.example.ui.ds.DsHeroCard
import com.example.ui.ds.DsIconChip
import com.example.ui.ds.DsMood
import com.example.ui.ds.DsPill
import com.example.ui.ds.DsProgressRing
import com.example.ui.ds.DsScreen
import com.example.ui.ds.DsSectionHeader
import com.example.ui.ds.DsSpace
import com.example.ui.ds.DsStatTile
import com.example.ui.ds.accentFor
import com.example.R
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
    weeklyDashboard: WeeklyDashboardUiState = WeeklyDashboardUiState.Idle,
    onRefreshWeeklyDashboard: () -> Unit = {},
    learningObservations: List<LearningObservationEntity>,
    onStartSession: (Int) -> Unit,
    onOpenProfile: () -> Unit = {},
    isAdaptiveTaskPreparing: Boolean = false,
    adaptiveTaskPreparationError: String? = null,
    accentStyle: com.example.ui.theme.AccentStyle = com.example.ui.theme.AccentStyle.DEFAULT,
    modifier: Modifier = Modifier
) {
    val palette = LocalVibePalette.current
    LaunchedEffect(Unit) { onRefreshWeeklyDashboard() }
    val queue = controlState.dailySessionQueue
    val totalMinutes = queue.sumOf { it.estimatedMinutes }.takeIf { it > 0 }
        ?: controlState.directive.estimatedMinutes
    val dateLabel = remember {
        SimpleDateFormat("EEEE, d. MMMM", Locale.GERMAN).format(Date())
    }
    val greeting = remember {
        when (java.util.Calendar.getInstance().get(java.util.Calendar.HOUR_OF_DAY)) {
            in 5..10 -> "Guten Morgen."
            in 11..17 -> "Guten Tag."
            else -> "Guten Abend."
        }
    }

    DsScreen(modifier = modifier) {
        // Editorial masthead: date kicker, big greeting, one quiet line.
        // displaySmall resolves to the serif editorial face once the theme
        // typography lands; no font is hardcoded here.
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.Top
        ) {
            Column(
                modifier = Modifier.weight(1f),
                verticalArrangement = Arrangement.spacedBy(DsSpace.xs)
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(DsSpace.sm)
                ) {
                    com.example.ui.theme.StyleCrest(style = accentStyle, size = 14.dp)
                    Text(
                        text = dateLabel.uppercase(Locale.GERMAN),
                        style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                        color = palette.textSecondary
                    )
                }
                Text(
                    text = greeting,
                    style = MaterialTheme.typography.displaySmall.copy(fontWeight = FontWeight.Bold),
                    color = palette.textPrimary
                )
                Text(
                    text = "Willkommen zurück. Dein Coach hat die heutige Session kuratiert · $totalMinutes Min.",
                    style = MaterialTheme.typography.bodyMedium,
                    color = palette.textSecondary
                )
            }
            Column(
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(DsSpace.sm)
            ) {
                // Daily streak ring — same gold ring the Tagesplan carries
                DsProgressRing(
                    progress = (controlState.streakDays.coerceAtLeast(1) % 8) / 7f,
                    size = DsSpace.xxxl * 2,
                    strokeWidth = DsSpace.xs + 2.dp,
                    mood = DsMood.GOLD
                ) {
                    Column(horizontalAlignment = Alignment.CenterHorizontally) {
                        Text(
                            text = "${controlState.streakDays}",
                            style = MaterialTheme.typography.headlineSmall.copy(fontWeight = FontWeight.Bold),
                            color = palette.goldAccent
                        )
                        Text(
                            text = "Streak",
                            style = MaterialTheme.typography.labelSmall,
                            color = palette.textSecondary
                        )
                    }
                }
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
        }

        // Featured session — the one thing to do today. Sector list and
        // Tagesziel live fully in the Tagesplan destination so home stays light.
        val directive = controlState.directive
        DsHeroCard(mood = DsMood.PRIMARY, topArt = R.drawable.hero_editorial_focus) {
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
                    text = "$totalMinutes Min",
                    mood = DsMood.SECONDARY,
                    icon = AppIcon.TIMER
                )
            }
        }

        DsGlowButton(
            text = "Session beginnen · $totalMinutes Min",
            onClick = { onStartSession(totalMinutes) },
            icon = AppIcon.PLAY,
            enabled = queue.isNotEmpty(),
            testTag = "start_session_btn"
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

        // Quiet stat row: two real signals, no metric grid competing with
        // the featured session (editorial direction).
        DsSectionHeader(title = "Dein Stand")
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

        WeeklyDashboardSection(weeklyDashboard)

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


@Composable
private fun WeeklyDashboardSection(state: WeeklyDashboardUiState) {
    val palette = LocalVibePalette.current
    when (state) {
        is WeeklyDashboardUiState.Ready -> {
            WeeklyProgressCard(state)
            DifficultyProfileCard(state)
            RepetitionCheckCard(state)
        }
        WeeklyDashboardUiState.Loading -> {
            DsCard {
                DsSectionHeader(title = "Deine Woche")
                listOf(14, 44, 14).forEach { h ->
                    androidx.compose.material3.Surface(
                        shape = androidx.compose.foundation.shape.RoundedCornerShape(8.dp),
                        color = palette.elevatedSurface,
                        modifier = Modifier.fillMaxWidth().height(h.dp)
                    ) {}
                }
            }
        }
        is WeeklyDashboardUiState.Error -> Unit
        WeeklyDashboardUiState.Idle -> Unit
    }
}

@Composable
private fun WeeklyProgressCard(state: WeeklyDashboardUiState.Ready) {
    val palette = LocalVibePalette.current
    val report = state.report
    DsCard(modifier = Modifier.testTag("home_weekly_progress")) {
        DsSectionHeader(title = "Deine Woche")
        Text(
            text = "${report.totalValidAssessments} bewertete Übungen · ${report.transferDemonstrations} Transfer-Nachweise",
            style = MaterialTheme.typography.labelSmall,
            color = palette.textSecondary
        )
        report.skills.forEach { skill ->
            val label = C1SkillDomain.entries.firstOrNull { it.id == skill.skillId }?.labelDe ?: skill.skillId
            Column(verticalArrangement = Arrangement.spacedBy(DsSpace.xs)) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(DsSpace.sm)
                ) {
                    Text(
                        label,
                        style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold),
                        color = palette.textPrimary,
                        modifier = Modifier.weight(1f)
                    )
                    Text(
                        "${skill.averageScorePercent}%",
                        style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold),
                        color = palette.textPrimary
                    )
                    Text(
                        text = skill.deltaPoints?.let { if (it >= 0) "+$it" else "$it" } ?: "keine Vorwoche",
                        style = MaterialTheme.typography.labelSmall,
                        color = skill.deltaPoints?.let { if (it >= 0) palette.tertiaryAccent else palette.warningRed }
                            ?: palette.textSecondary
                    )
                }
                DsLinearProgress(
                    progress = (skill.averageScorePercent / 100f).coerceIn(0f, 1f),
                    mood = DsMood.PRIMARY
                )
            }
        }
        if (report.skillsWithoutEvidence.isNotEmpty()) {
            Text(
                text = "Noch ohne Belege: " + report.skillsWithoutEvidence.joinToString { id ->
                    C1SkillDomain.entries.firstOrNull { it.id == id }?.labelDe ?: id
                },
                style = MaterialTheme.typography.labelSmall,
                color = palette.textSecondary
            )
        }
        if (report.noteDe.isNotBlank()) {
            Text(report.noteDe, style = MaterialTheme.typography.bodySmall, color = palette.textSecondary)
        }
    }
}

@Composable
private fun DifficultyProfileCard(state: WeeklyDashboardUiState.Ready) {
    val palette = LocalVibePalette.current
    val profile = state.profile
    DsCard(modifier = Modifier.testTag("home_difficulty_profile")) {
        DsSectionHeader(title = "Dein Arbeitsniveau")
        Text(
            profile.labelDe,
            style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
            color = palette.primaryAccent
        )
        Text(
            "Sessionsziel ${profile.sessionTargetPercent} % · jede Dimension mindestens ${profile.dimensionFloorPercent} %",
            style = MaterialTheme.typography.labelSmall,
            color = palette.textSecondary
        )
        if (profile.descriptionDe.isNotBlank()) {
            Text(profile.descriptionDe, style = MaterialTheme.typography.bodySmall, color = palette.textSecondary)
        }
    }
}

@Composable
private fun RepetitionCheckCard(state: WeeklyDashboardUiState.Ready) {
    val palette = LocalVibePalette.current
    val structure = state.structure
    DsCard(modifier = Modifier.testTag("home_repetition_check")) {
        DsSectionHeader(title = "Übungsvielfalt")
        if (structure.isRepetitive) {
            Text(
                "Deine Übungen ähneln sich gerade.",
                style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
                color = palette.textPrimary
            )
            structure.dominantSkeleton?.let { skeleton ->
                Text(
                    "Dominantes Muster: $skeleton · ${(structure.dominantShare * 100).roundToInt()} % der Anweisungen",
                    style = MaterialTheme.typography.labelSmall,
                    color = palette.primaryAccent
                )
            }
            structure.sampleInstructionDe?.let { sample ->
                Text(
                    "Beleg: „$sample“",
                    style = MaterialTheme.typography.bodySmall,
                    color = palette.textSecondary
                )
            }
        }
        // noteDe is verbatim engine text: it also carries the small-window
        // state ("Zu wenige Übungen"), which is not an all-clear.
        if (structure.noteDe.isNotBlank()) {
            Text(structure.noteDe, style = MaterialTheme.typography.bodySmall, color = palette.textSecondary)
        }
    }
}
