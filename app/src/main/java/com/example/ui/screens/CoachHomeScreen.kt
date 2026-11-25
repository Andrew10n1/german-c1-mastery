package com.example.ui.screens

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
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
import androidx.compose.ui.unit.sp
import com.example.data.local.LearningObservationEntity
import com.example.domain.engine.MasterControlState
import com.example.ui.ds.DsCard
import com.example.ui.ds.DsGhostAction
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
import com.example.ui.theme.auroraWash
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
    accentStyle: com.example.ui.theme.AccentStyle = com.example.ui.theme.AccentStyle.DEFAULT,
    resumeAvailable: Boolean = false,
    onResumeSession: () -> Unit = {},
    storyArcs: List<com.example.domain.engine.StoryArcState> = emptyList(),
    modifier: Modifier = Modifier
) {
    val palette = LocalVibePalette.current
    val queue = controlState.dailySessionQueue
    val totalMinutes = queue.sumOf { it.estimatedMinutes }.takeIf { it > 0 }
        ?: controlState.directive.estimatedMinutes
    // §7.9: flexible per-session duration; defaults to the curated plan length,
    // snapped to the nearest selectable option (15/25/35/45/60).
    val durationOptions = listOf(15, 25, 35, 45, 60)
    var showWhy by remember { mutableStateOf(false) }
    var selectedMinutes by remember(totalMinutes) {
        mutableStateOf(durationOptions.minByOrNull { kotlin.math.abs(it - totalMinutes) } ?: 35)
    }
    // §6: evidence-based insight — valid scored performances in the last 7 days.
    val weeklyScoredCount = remember(learningObservations) {
        val cutoff = System.currentTimeMillis() - 7L * 24 * 60 * 60 * 1000
        learningObservations.count { it.isValid && it.scorePercent != null && it.createdAt >= cutoff }
    }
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
        // Aurora wash gives the home its immersive, slowly breathing sky.
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .auroraWash(
                    base = palette.canvasBg,
                    accent = palette.goldAccent
                ),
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
                // One-number hero: the whole day compressed into minutes left today.
                val minutesLeft = (controlState.dailyGoalMinutes - controlState.minutesToday)
                    .coerceAtLeast(0)
                Row(verticalAlignment = Alignment.Bottom, horizontalArrangement = Arrangement.spacedBy(DsSpace.xs)) {
                    Text(
                        text = if (minutesLeft == 0) "✓" else "$minutesLeft",
                        style = MaterialTheme.typography.displayLarge.copy(fontWeight = FontWeight.Bold),
                        color = if (minutesLeft == 0) palette.accentFor(DsMood.GOLD) else palette.textPrimary
                    )
                    Text(
                        text = if (minutesLeft == 0) "Tagesziel erreicht" else "Min. heute",
                        style = MaterialTheme.typography.titleMedium,
                        color = palette.textSecondary,
                        modifier = Modifier.padding(bottom = DsSpace.xs)
                    )                }
                // Visual metadata instead of two paragraphs of text (§47.2).
                Row(
                    horizontalArrangement = Arrangement.spacedBy(DsSpace.sm),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    DsPill(text = "$totalMinutes Min", mood = DsMood.PRIMARY, icon = AppIcon.TIMER)
                    DsPill(text = "${queue.size} Einheiten", mood = DsMood.SECONDARY, icon = AppIcon.LEARN)
                    if (controlState.streakDays > 0) {
                        DsPill(text = "${controlState.streakDays} Tage", mood = DsMood.GOLD, icon = AppIcon.STREAK)
                    }
                }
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

        // §6.2 recommendation order: an interrupted session resumes first.
        if (resumeAvailable) {
            DsGlowButton(
                text = "Unterbrochene Session fortsetzen",
                onClick = onResumeSession,
                icon = AppIcon.PLAY,
                testTag = "resume_session_btn"
            )
        }

        // §6.1E: one concise, evidence-based observation (never invented).
        if (weeklyScoredCount > 0) {
            DsPill(
                text = "$weeklyScoredCount Leistungen diese Woche",
                mood = DsMood.SECONDARY,
                icon = AppIcon.PROGRESS
            )
        }

        // "Warum heute?": the evidence-based reason for today's focus (spec 25 Nov 2026 §4).
        // Shown only when the engine has enough scored evidence; never invented.
        val evidenceReport = controlState.learnerEvidenceReport
        if (evidenceReport != null && evidenceReport.todayFocusDe.isNotBlank() && evidenceReport.todayWhyDe.isNotBlank()) {
            var whyExpanded by remember { mutableStateOf(false) }
            DsCard(
                onClick = { whyExpanded = !whyExpanded },
                contentPadding = DsSpace.md,
                modifier = Modifier.fillMaxWidth()
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(DsSpace.md)
                ) {
                    DsIconChip(icon = AppIcon.ADAPTATION, mood = DsMood.PRIMARY, size = 38.dp)
                    Column(
                        modifier = Modifier.weight(1f),
                        verticalArrangement = Arrangement.spacedBy(DsSpace.xs)
                    ) {
                        Text(
                            text = "DEIN FOKUS",
                            style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold, letterSpacing = 1.2.sp),
                            color = palette.textSecondary
                        )
                        Text(
                            text = evidenceReport.todayFocusDe,
                            style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
                            color = palette.textPrimary,
                            maxLines = if (whyExpanded) 2 else 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                    DsIconChip(
                        icon = if (whyExpanded) AppIcon.CHEVRON_UP else AppIcon.CHEVRON_DOWN,
                        mood = DsMood.NEUTRAL,
                        size = 32.dp
                    )
                }
                if (whyExpanded) {
                    Text(
                        text = evidenceReport.todayWhyDe,
                        style = MaterialTheme.typography.bodySmall,
                        color = palette.textSecondary,
                        maxLines = 3,
                        overflow = TextOverflow.Ellipsis
                    )
                    evidenceReport.todayWhyEvidence.take(2).forEach { line ->
                        Text(
                            text = line,
                            style = MaterialTheme.typography.labelSmall,
                            color = palette.textSecondary,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                }
            }
        }

        // §6.2 order 2: urgent high-value review preview (due expressions).
        val dueCards = remember(controlState.orderedSrsCards) {
            controlState.orderedSrsCards.filter { it.isDue }.take(3)
        }
        if (controlState.dueSrsCount > 0) {
            DsCard {
                DsSectionHeader(title = "Fällige Wiederholungen")
                Text(
                    text = "${controlState.dueSrsCount} Ausdrücke bereit zum Abruf.",
                    style = MaterialTheme.typography.bodySmall,
                    color = palette.textSecondary
                )
                if (dueCards.isNotEmpty()) {
                    Row(horizontalArrangement = Arrangement.spacedBy(DsSpace.sm)) {
                        dueCards.forEach { due ->
                            DsPill(text = due.card.expression, mood = DsMood.SECONDARY)
                        }
                    }
                }
                DsGhostAction(
                    text = "Wiederholen im Training",
                    onClick = { onStartSession(selectedMinutes) },
                    testTag = "home_review_btn"
                )
            }
        }

        // §6.2 order 3: critical weakness (open mistakes) before the daily session.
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

        // §6.2 step 4: continue an unfinished learning pathway (partially done module).
        val unfinishedModule = remember(controlState.orderedModules) {
            controlState.orderedModules.firstOrNull { it.slidesCompleted > 0 && it.masteryPercent < 100 }
        }
        if (unfinishedModule != null) {
            DsCard {
                DsSectionHeader(title = "Weiterlernen")
                Text(
                    text = "${unfinishedModule.module.title} · ${unfinishedModule.masteryPercent}% gemeistert",
                    style = MaterialTheme.typography.bodySmall,
                    color = palette.textSecondary
                )
                Text(
                    text = unfinishedModule.controllerReason.ifBlank { "Dein Coach empfiehlt, hier weiterzumachen." },
                    style = MaterialTheme.typography.labelSmall,
                    color = palette.textSecondary
                )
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
            // Feature review #4: explain WHY this recommendation, from real evidence.
            DsGhostAction(
                text = if (showWhy) "Warum? ausblenden" else "Warum diese Empfehlung?",
                onClick = { showWhy = !showWhy },
                testTag = "home_why_toggle"
            )
            if (showWhy) {
                val feed = controlState.decisionFeed.take(3)
                if (feed.isEmpty()) {
                    Text(
                        "Für eine Begründung liegen noch keine bewerteten Daten vor.",
                        style = MaterialTheme.typography.bodySmall, color = palette.textSecondary
                    )
                } else {
                    feed.forEach { event ->
                        Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                            Row(horizontalArrangement = Arrangement.spacedBy(DsSpace.sm)) {
                                DsPill(text = event.metricBadge, mood = DsMood.SECONDARY)
                                Text(event.titleDe, style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold), color = palette.textPrimary)
                            }
                            Text(event.detailDe, style = MaterialTheme.typography.bodySmall, color = palette.textSecondary)
                        }
                    }
                }
            }
        }

        // §7.9/§47.9: flexible session duration (15/25/35/45/60 min). The 15-min
        // option is its own complete loop per DailySessionPlanner, not a truncation.
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(DsSpace.sm)
        ) {
            durationOptions.forEach { minutes ->
                Box(
                    modifier = Modifier
                        .weight(1f)
                        .clip(CircleShape)
                        .clickable { selectedMinutes = minutes }
                ) {
                    DsPill(
                        text = "$minutes′",
                        mood = if (selectedMinutes == minutes) DsMood.PRIMARY else DsMood.NEUTRAL,
                        modifier = Modifier.fillMaxWidth()
                    )
                }
            }
        }

        if (resumeAvailable) {
            DsGhostAction(
                text = "Neue Session beginnen · $selectedMinutes Min",
                onClick = { onStartSession(selectedMinutes) },
                testTag = "start_session_btn"
            )
        } else {
            DsGlowButton(
                text = "Session beginnen · $selectedMinutes Min",
                onClick = { onStartSession(selectedMinutes) },
                icon = AppIcon.PLAY,
                enabled = queue.isNotEmpty(),
                testTag = "start_session_btn"
            )
        }

        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(DsSpace.sm)
        ) {
            HomeQuickAction(
                title = "Sprechen",
                icon = AppIcon.SPEAK,
                onClick = { openSubScreen("speak") },
                modifier = Modifier.weight(1f).testTag("quick_speak_btn")
            )
            HomeQuickAction(
                title = "Prüfung",
                icon = AppIcon.QUIZ,
                onClick = { openSubScreen("exam") },
                modifier = Modifier.weight(1f).testTag("exam_simulation_btn")
            )
            HomeQuickAction(
                title = "Entdecken",
                icon = AppIcon.EXPLORE,
                onClick = { openSubScreen("explore") },
                modifier = Modifier.weight(1f).testTag("home_explore_btn")
            )
            HomeQuickAction(
                title = "Lesen",
                icon = AppIcon.READING,
                onClick = { openSubScreen("lesesaal") },
                modifier = Modifier.weight(1f).testTag("home_lesesaal_btn")
            )
        }

        // §6.2 step 6 + §47.4: "Entdecke etwas Neues" — a small editorial
        // selection (at most two secondary cards side by side).
        val editorialItems = remember(controlState.orderedModules) {
            controlState.orderedModules
                .filter { it.slidesCompleted == 0 }
                .take(2)
                .map { it.module.title }
        }
        if (editorialItems.isNotEmpty()) {
            DsCard {
                DsSectionHeader(title = "Entdecke etwas Neues")
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(DsSpace.sm)
                ) {
                    editorialItems.forEach { title ->
                        Box(
                            modifier = Modifier
                                .weight(1f)
                                .clip(RoundedCornerShape(14.dp))
                                .clickable { openSubScreen("explore") }
                                .padding(DsSpace.sm)
                                .testTag("home_editorial_item")
                        ) {
                            Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                                Text(
                                    text = title,
                                    style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
                                    color = palette.textPrimary,
                                    maxLines = 2,
                                    overflow = TextOverflow.Ellipsis
                                )
                                Text(
                                    text = "Für dich ausgewählt",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = palette.accentFor(DsMood.PRIMARY)
                                )
                            }
                        }
                    }
                }
            }
        }

        // Continuing story: where the learner stands in each track's arc ("Kapitel N").
        if (storyArcs.isNotEmpty()) {
            DsCard {
                DsSectionHeader(title = "Deine Geschichte")
                storyArcs.forEach { arc ->
                    Text(
                        text = "${arc.recurringCharacterDe} · Kapitel ${arc.chapter} von ${arc.totalChapters}",
                        style = MaterialTheme.typography.titleSmall,
                        color = palette.textPrimary
                    )
                    Text(
                        text = arc.arcTitleDe + " — " + arc.summaryDe,
                        style = MaterialTheme.typography.bodySmall,
                        color = palette.textSecondary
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

        // Quiet stat row: two real signals, no metric grid competing with
        // the featured session (editorial direction).
        DsSectionHeader(title = "Dein Stand")
        HomeStatRow(
            c1Evidence = controlState.hasScoredSkillEvidence,
            c1Index = controlState.overallC1Index.toInt(),
            readinessEvidence = controlState.hasFunctionalReadinessEvidence,
            readiness = controlState.functionalC1ReadinessPercent
        )

    }
}

@Composable
private fun HomeQuickAction(
    title: String,
    icon: AppIcon,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val palette = LocalVibePalette.current
    DsCard(
        modifier = modifier,
        onClick = onClick,
        contentPadding = DsSpace.sm
    ) {
        Column(
            modifier = Modifier.fillMaxWidth(),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(DsSpace.xs)
        ) {
            DsIconChip(icon = icon, mood = DsMood.SECONDARY, size = 34.dp)
            Text(
                text = title,
                style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                color = palette.textPrimary,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }
    }
}

/** Home score tiles show a number only when scored evidence backs it; otherwise "Offen" (not assessed yet). */
internal fun homeScoreText(hasEvidence: Boolean, percent: Int): String =
    if (hasEvidence) "$percent%" else "Offen"

@Composable
internal fun HomeStatRow(c1Evidence: Boolean, c1Index: Int, readinessEvidence: Boolean, readiness: Int) {
    Row(horizontalArrangement = Arrangement.spacedBy(DsSpace.cardGap)) {
        DsStatTile(
            value = homeScoreText(c1Evidence, c1Index),
            label = "C1 Index",
            mood = DsMood.PRIMARY,
            icon = AppIcon.PROGRESS,
            modifier = Modifier.weight(1f)
        )
        DsStatTile(
            value = homeScoreText(readinessEvidence, readiness),
            label = "Readiness",
            mood = DsMood.SECONDARY,
            icon = AppIcon.TACTICAL,
            modifier = Modifier.weight(1f)
        )
    }
}
