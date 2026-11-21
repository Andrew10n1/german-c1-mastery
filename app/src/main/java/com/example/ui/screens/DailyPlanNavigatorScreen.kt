package com.example.ui.screens

import androidx.annotation.DrawableRes
import androidx.compose.foundation.Image
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.draw.clip
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.R
import com.example.domain.engine.DailyBeatType
import com.example.domain.engine.DailySessionBeat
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
import com.example.ui.ds.DsProgressRing
import com.example.ui.ds.DsScreen
import com.example.ui.ds.DsScreenHeader
import com.example.ui.ds.DsSectionHeader
import com.example.ui.ds.DsSpace
import com.example.ui.ds.accentFor
import com.example.ui.icons.AppIcon
import com.example.ui.theme.LocalVibePalette
import com.example.ui.theme.MonoTelemetryStyle
import com.example.ui.theme.PulsingStatusDot
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

/**
 * Tagesplan — the daily plan the controller has built for the learner.
 * Reference implementation of the design system (com.example.ui.ds):
 * sibling screens reuse the same primitives instead of local styling.
 */
@Composable
fun DailyPlanNavigatorScreen(
    controlState: MasterControlState,
    onStartSession: () -> Unit,
    onBackToCoach: () -> Unit,
    modifier: Modifier = Modifier
) {
    DsScreen(modifier = modifier) {
        TodayPlanHeader(controlState)
        TodayPlanSections(controlState = controlState, onStartSession = onStartSession)
        DsGhostAction(
            text = "Zurück zum Coach",
            onClick = onBackToCoach,
            testTag = "back_to_coach_btn"
        )
    }
}

/** Tagesplan header: date kicker, title, plan summary and the gold streak ring. */
@Composable
fun TodayPlanHeader(controlState: MasterControlState) {
    val palette = LocalVibePalette.current
    val queue = controlState.dailySessionQueue
    val totalMinutes = queue.sumOf { it.estimatedMinutes }.takeIf { it > 0 }
        ?: controlState.directive.estimatedMinutes
    val dateLabel = remember {
        SimpleDateFormat("EEEE, d. MMMM", Locale.GERMAN).format(Date())
    }

    DsScreenHeader(
            kicker = "Heute · $dateLabel",
            title = "Tagesplan",
            subtitle = "Dein Coach hat ${queue.size} Sektoren · $totalMinutes Min für dich geplant",
            trailing = {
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
            }
    )
}

/**
 * The plan itself: controller directive hero, daily-goal progress, sector
 * list and the session CTA. Shared between the standalone Tagesplan screen
 * and the merged Heute destination — host it inside any DsScreen column.
 */
@Composable
fun TodayPlanSections(
    controlState: MasterControlState,
    onStartSession: () -> Unit
) {
    val palette = LocalVibePalette.current
    val directive = controlState.directive
    val queue = controlState.dailySessionQueue
    val totalMinutes = queue.sumOf { it.estimatedMinutes }.takeIf { it > 0 }
        ?: directive.estimatedMinutes

    // Controller directive — the one focal decision of the day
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
            Text(
                text = directive.rationale,
                style = MaterialTheme.typography.bodyMedium,
                color = palette.textSecondary,
                maxLines = 2,
                overflow = TextOverflow.Ellipsis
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
        }

        // Daily goal progress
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

        // Session queue
        DsSectionHeader(
            title = "Deine Sektoren",
            trailing = {
                DsPill(text = "${queue.size}", mood = DsMood.NEUTRAL)
            }
        )

        if (queue.isEmpty()) {
            DsCard {
                Text(
                    text = "Der Coach stellt deinen Plan gerade zusammen.",
                    style = MaterialTheme.typography.bodyMedium,
                    color = palette.textSecondary
                )
            }
        } else {
            Column(verticalArrangement = Arrangement.spacedBy(DsSpace.cardGap)) {
                queue.forEach { beat ->
                    DailyBeatPlanCard(beat = beat)
                }
            }
        }

    DsGlowButton(
        text = "Sitzung starten · $totalMinutes Min",
        onClick = onStartSession,
        icon = AppIcon.PLAY,
        enabled = queue.isNotEmpty(),
        testTag = "start_session_btn"
    )
}

@Composable
private fun DailyBeatPlanCard(beat: DailySessionBeat) {
    val palette = LocalVibePalette.current
    val mood = moodForBeatType(beat.beatType)
    DsCard(modifier = Modifier.testTag("plan_beat_${beat.sectorNumber}")) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(DsSpace.md)
        ) {
            Text(
                text = "%02d".format(beat.sectorNumber),
                style = MonoTelemetryStyle.copy(fontSize = 20.sp, fontWeight = FontWeight.Bold),
                color = palette.accentFor(mood)
            )
            Image(
                painter = painterResource(thumbForBeatType(beat.beatType)),
                contentDescription = null,
                modifier = Modifier
                    .size(52.dp)
                    .clip(RoundedCornerShape(14.dp)),
                contentScale = ContentScale.Crop
            )
            Column(
                modifier = Modifier.weight(1f),
                verticalArrangement = Arrangement.spacedBy(DsSpace.xs)
            ) {
                Text(
                    text = beat.title,
                    style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
                    color = palette.textPrimary,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                Text(
                    text = beat.controllerReason,
                    style = MaterialTheme.typography.bodySmall,
                    color = palette.textSecondary,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
            DsPill(text = "${beat.estimatedMinutes} Min", mood = DsMood.NEUTRAL, icon = AppIcon.TIMER)
        }
        beat.adaptation?.let { adaptation ->
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(DsSpace.sm)
            ) {
                PulsingStatusDot(color = palette.accentFor(DsMood.SECONDARY))
                Text(
                    text = "Live angepasst: ${adaptation.adaptationBadge}",
                    style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.SemiBold),
                    color = palette.accentFor(DsMood.SECONDARY),
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
        }
    }
}

private fun iconForBeatType(type: DailyBeatType): AppIcon = when (type) {
    DailyBeatType.ADAPTIVE_PROBE_BURST -> AppIcon.QUIZ
    DailyBeatType.ADAPTIVE_PRODUCTION -> AppIcon.WRITE
    DailyBeatType.BLIND_LISTENING_SCENE -> AppIcon.LISTEN
    DailyBeatType.SPONTANEOUS_SPEAKING -> AppIcon.SPEAK
    DailyBeatType.NATIVE_MEDIA_IMMERSION -> AppIcon.LISTENING
    DailyBeatType.SRS_VOCAB_BURST -> AppIcon.SRS
    DailyBeatType.TEXTBOOK_VISUAL_BLUEPRINT -> AppIcon.GRAMMAR
    DailyBeatType.LIVE_TACTICAL_TRANSFER -> AppIcon.TACTICAL
    DailyBeatType.DELAYED_TRANSFER -> AppIcon.TRANSFER
}

@DrawableRes
private fun thumbForBeatType(type: DailyBeatType): Int = when (type) {
    DailyBeatType.ADAPTIVE_PROBE_BURST -> R.drawable.beat_quiz
    DailyBeatType.ADAPTIVE_PRODUCTION -> R.drawable.beat_writing
    DailyBeatType.BLIND_LISTENING_SCENE -> R.drawable.beat_listening
    DailyBeatType.SPONTANEOUS_SPEAKING -> R.drawable.beat_speaking
    DailyBeatType.NATIVE_MEDIA_IMMERSION -> R.drawable.beat_media
    DailyBeatType.SRS_VOCAB_BURST -> R.drawable.beat_vocab
    DailyBeatType.TEXTBOOK_VISUAL_BLUEPRINT -> R.drawable.beat_reading
    DailyBeatType.LIVE_TACTICAL_TRANSFER -> R.drawable.beat_review
    DailyBeatType.DELAYED_TRANSFER -> R.drawable.beat_review
}

private fun moodForBeatType(type: DailyBeatType): DsMood = when (type) {
    DailyBeatType.ADAPTIVE_PROBE_BURST -> DsMood.PRIMARY
    DailyBeatType.ADAPTIVE_PRODUCTION -> DsMood.SECONDARY
    DailyBeatType.BLIND_LISTENING_SCENE -> DsMood.SECONDARY
    DailyBeatType.SPONTANEOUS_SPEAKING -> DsMood.GOLD
    DailyBeatType.NATIVE_MEDIA_IMMERSION -> DsMood.SECONDARY
    DailyBeatType.SRS_VOCAB_BURST -> DsMood.SUCCESS
    DailyBeatType.TEXTBOOK_VISUAL_BLUEPRINT -> DsMood.PRIMARY
    DailyBeatType.LIVE_TACTICAL_TRANSFER -> DsMood.GOLD
    DailyBeatType.DELAYED_TRANSFER -> DsMood.GOLD
}
