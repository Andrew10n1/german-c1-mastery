package com.example.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowForward
import androidx.compose.material.icons.rounded.Person
import androidx.compose.material.icons.rounded.TrendingUp
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.layout
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.datastore.preferences.core.edit
import com.example.data.settings.sessionProgressDataStore
import com.example.ui.ds.AppButton
import com.example.ui.ds.AppButtonStyle
import com.example.ui.ds.DaylightColors
import com.example.ui.ds.DaylightSkill
import com.example.ui.ds.DaylightLabel
import com.example.ui.ds.DaylightPhoto
import com.example.ui.ds.DaylightPlaces
import com.example.ui.ds.DsSpace
import com.example.ui.ds.PaletteB
import com.example.ui.ds.daylightSerif
import kotlinx.coroutines.flow.first

/** An editorial issue strip above the actual task. No viewport-sized masthead or delayed action. */
@OptIn(ExperimentalLayoutApi::class)
@Composable
internal fun HeuteCover(
    dateline: String,
    headline: String,
    standfirst: String?,
    actionLabel: String,
    onAction: () -> Unit,
    // The day's key phrase, quoted on the stage like the exam-stage hero does.
    phrase: ExamStagePhrase? = null,
    onOpenProfile: () -> Unit,
    onOpenCoach: () -> Unit,
    onOpenFortschritt: () -> Unit = {},
    skillsDoneToday: Set<DaylightSkill> = emptySet(),
    // Streak + minutes in the first viewport (7 Dec 2026): the one place gold is allowed, as a semantic
    // highlight for the streak. Both null = nothing is drawn (no zero streak, no filler).
    streakLine: String? = null,
    minutesLine: String? = null,
    // Editorial cover (7 Dec 2026, UX slice B2): goal ring, week strip, resume row, duration trigger.
    // All optional so older callers keep compiling; a ring needs a goal, a strip needs its days.
    minutesToday: Int = 0,
    goalMinutes: Int = 0,
    weekDays: List<HeuteWeekDay> = emptyList(),
    durationMinutes: Int? = null,
    onChooseDuration: () -> Unit = {},
    resumeAvailable: Boolean = false,
    onResume: () -> Unit = {},
    // Label of the quiet "start over" action shown beside a resume; null = no resume layout.
    startFreshLabel: String? = null,
    // A second, quiet way in: the native-speed listen-and-say-it-back loop (null = not shown).
    quickLabel: String? = null,
    onQuick: () -> Unit = {},
    // Nocturne masthead badge (15 Dec 2026, owner mockup): "✦ 1 / 4 ERLEDIGT · 12 TAGE", real
    // measured values computed by the caller; null = no badge, never a placeholder.
    progressBadge: String? = null,
    // Hero-card meta row (mockup top strip): real session position and plan minutes; -1/0 hides it.
    sessionDoneSteps: Int = -1,
    sessionTotalSteps: Int = 0,
    sessionPlanMinutes: Int = 0,
    modifier: Modifier = Modifier
) {
    val ivory = DaylightColors.Ivory
    val screenWidth = LocalConfiguration.current.screenWidthDp
    val density = LocalDensity.current
    val compact = screenWidth < 360
    val useProgressLabel = !compact && density.fontScale <= 1.2f
    val nextIndex = DaylightSkill.entries.indexOfFirst { it !in skillsDoneToday }
    val nextSkill = DaylightSkill.entries.getOrNull(nextIndex)
    val stepLabel = if (nextSkill == null) "Alle vier Lichter erledigt"
    else "Schritt ${nextIndex + 1} von 4 · ${nextSkill.labelDe}"
    val goalReached = heuteGoalReached(minutesToday, goalMinutes)
    // Keep the existing once-daily goal haptic and persistence policy unchanged.
    val goalHaptics = com.example.ui.ds.rememberSonareFeedback()
    val goalContext = androidx.compose.ui.platform.LocalContext.current
    androidx.compose.runtime.LaunchedEffect(goalReached) {
        if (!goalReached) return@LaunchedEffect
        val today = currentLocalEpochDay()
        val store = goalContext.sessionProgressDataStore
        val firedDay = store.data.first()[com.example.data.settings.SessionProgressPrefs.GOAL_HAPTIC_EPOCH_DAY]
        if (heuteGoalHapticDue(firedDay, today) && goalHaptics.goal()) {
            store.edit { it[com.example.data.settings.SessionProgressPrefs.GOAL_HAPTIC_EPOCH_DAY] = today }
        }
    }

    // Nocturne structural rebuild (15 Dec 2026, owner mockup + "it's exactly the same design we
    // had before"): masthead on the flat canvas (eyebrow + serif "Tagesritual" + champagne badge
    // with real values), then the session as one rounded hero card with the bright city photo,
    // the serif session title and the iris CTA inside the card - not a full-bleed photo header.
    Column(modifier.background(PaletteB.BgBase)) {
        Row(
            Modifier.fillMaxWidth().padding(start = 18.dp, end = 18.dp, top = DsSpace.sm),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Column(Modifier.weight(1f).padding(end = DsSpace.sm)) {
                // One line, never wrapped: the tab already says "Heute", so the eyebrow is the date only.
                Text(dateline.uppercase(), style = DaylightLabel, color = PaletteB.AccentVioletLight, maxLines = 1)
                Text("Tagesritual", style = daylightSerif(34.sp), color = ivory, modifier = Modifier.semantics { heading() })
            }
            CoverPill(
                icon = Icons.Rounded.TrendingUp,
                label = if (useProgressLabel) "Fortschritt" else null,
                description = "Fortschritt öffnen",
                tag = "heute_action_fortschritt",
                onClick = onOpenFortschritt
            )
            CoverPill(
                icon = Icons.Rounded.Person,
                label = null,
                description = "Profil öffnen",
                tag = "heute_action_profil",
                onClick = onOpenProfile
            )
        }
        if (progressBadge != null) {
            Text(
                text = progressBadge,
                style = DaylightLabel.copy(fontFamily = com.example.ui.theme.JetBrainsMonoFamily, letterSpacing = 1.2.sp),
                color = com.example.ui.ds.Nocturne.LesenChampagne,
                modifier = Modifier
                    .padding(start = 18.dp, top = DsSpace.xs)
                    .clip(RoundedCornerShape(14.dp))
                    .border(1.dp, com.example.ui.ds.Nocturne.LesenChampagne.copy(alpha = 0.34f), RoundedCornerShape(14.dp))
                    .padding(horizontal = 10.dp, vertical = 5.dp)
                    .testTag("heute_progress_badge")
            )
        }
        val cardShape = RoundedCornerShape(24.dp)
        Box(
            Modifier
                .fillMaxWidth()
                .padding(start = 18.dp, end = 18.dp, top = DsSpace.sm)
                .clip(cardShape)
                .border(1.dp, com.example.ui.ds.SonareCinema.rimBrush(), cardShape)
        ) {
            DaylightPhoto(
                // 15 Dec 2026 (owner: "not even close to the html preview"): the mockup hero is the
                // Brandenburg Gate in bright daylight; the app already ships exactly that licensed
                // asset, so the hero is Berlin now - not the dusk Hamburg shot he rejected twice.
                imageRes = DaylightPlaces.berlin,
                focusY = 0.50f,
                wash = listOf(0f to PaletteB.BgTop, 1f to Color.Transparent),
                // The city photograph is the hero again - bright and readable, like the mockup's
                // Berlin card - with the scrim kept only where the type and the CTA sit.
                scrim = listOf(
                    0f to PaletteB.BgBase.copy(alpha = 0.30f),
                    0.33f to PaletteB.BgBase.copy(alpha = 0.12f),
                    0.70f to PaletteB.BgBase.copy(alpha = 0.55f),
                    1f to PaletteB.BgBase
                ),
                modifier = Modifier.matchParentSize()
            )
            Column(
                Modifier.fillMaxWidth().padding(start = 18.dp, end = 18.dp, top = DsSpace.sm, bottom = DsSpace.sm),
                verticalArrangement = Arrangement.spacedBy(DsSpace.sm)
            ) {
                // Mockup meta strip: real session position + plan minutes + segmented progress.
                // On a solid chip (design-audit rule: never bare mono type on a bright photo).
                if (sessionDoneSteps >= 0 && sessionTotalSteps > 0) {
                    Column(
                        Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(12.dp))
                            .background(PaletteB.BgBase.copy(alpha = 0.55f))
                            .padding(horizontal = 10.dp, vertical = 8.dp),
                        verticalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                            Text(
                                "HEUTIGE SESSION",
                                style = DaylightLabel.copy(fontFamily = com.example.ui.theme.JetBrainsMonoFamily, letterSpacing = 1.2.sp),
                                color = ivory.copy(alpha = 0.85f),
                                modifier = Modifier.weight(1f)
                            )
                            Text(
                                "${sessionDoneSteps + 1} / $sessionTotalSteps" + (if (sessionPlanMinutes > 0) " · ≈ $sessionPlanMinutes MIN" else ""),
                                style = DaylightLabel.copy(fontFamily = com.example.ui.theme.JetBrainsMonoFamily, letterSpacing = 1.2.sp),
                                color = ivory.copy(alpha = 0.85f)
                            )
                        }
                        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                            repeat(sessionTotalSteps) { i ->
                                Box(
                                    Modifier
                                        .weight(1f)
                                        .height(3.dp)
                                        .clip(RoundedCornerShape(2.dp))
                                        .background(
                                            when {
                                                i < sessionDoneSteps -> com.example.ui.ds.Nocturne.LesenChampagne
                                                i == sessionDoneSteps -> com.example.ui.ds.Nocturne.Iris
                                                else -> Color.White.copy(alpha = 0.24f)
                                            }
                                        )
                                )
                            }
                        }
                    }
                }
                // The caption names the city in the photo, not the subject of the plan.
                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(DsSpace.sm)) {
                    Box(Modifier.size(width = 16.dp, height = 2.dp).background(PaletteB.AccentVioletLight))
                    Text("BERLIN", style = DaylightLabel, color = ivory.copy(alpha = 0.78f))
                }
                // No separate chapter/step claim over the fallback discovery CTA.
                if (startFreshLabel != null) {
                    Text(stepLabel.uppercase(), style = DaylightLabel, color = PaletteB.AccentVioletLight)
                }
                Text(
                    headline,
                    style = daylightSerif(if (compact) 30.sp else 36.sp),
                    color = ivory,
                    modifier = Modifier.semantics { heading() }.testTag("heute_cover_headline")
                )
                // Mockup: the iris CTA lives inside the hero card, under the session title.
                val canResume = resumeAvailable && startFreshLabel != null
                if (canResume) {
                    // The actual plan title immediately above is the resume context and is not repeated inside the button.
                    HeuteResumeRow(onResume = onResume)
                } else {
                    AppButton(
                        text = actionLabel, onClick = onAction,
                        trailingIcon = Icons.AutoMirrored.Rounded.ArrowForward, tag = "start_session_btn"
                    )
                }
                if (canResume || durationMinutes != null || quickLabel != null) {
                    FlowRow(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(DsSpace.sm),
                        verticalArrangement = Arrangement.spacedBy(DsSpace.xs)
                    ) {
                        if (canResume && startFreshLabel != null) {
                            AppButton(startFreshLabel, onAction, style = AppButtonStyle.Tertiary,
                                onPhoto = true, fullWidth = false, tag = "start_session_btn")
                        }
                        if (quickLabel != null) {
                            AppButton(quickLabel, onQuick, style = AppButtonStyle.Secondary,
                                fullWidth = false, tag = "heute_quick_tempo")
                        }
                        if (durationMinutes != null) HeuteDurationChip(minutes = durationMinutes, onClick = onChooseDuration)
                    }
                }
            }
        }
        Column(
            Modifier.fillMaxWidth().padding(start = 18.dp, end = 18.dp, bottom = DsSpace.md),
            verticalArrangement = Arrangement.spacedBy(DsSpace.sm)
        ) {
            val stageLine = phrase?.german ?: standfirst
            if (stageLine != null || goalMinutes > 0) {
                Box(Modifier.fillMaxWidth().height(1.dp).background(coverDivider))
                // Stack under large system text instead of squeezing the annotation beside the ring.
                if (density.fontScale > 1.2f) {
                    stageLine?.let { HeuteCoverAnnotation(it, phrase != null) }
                    if (goalMinutes > 0) HeuteGoalRing(minutesToday, goalMinutes, ringSize = 102.dp)
                } else {
                    Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(DsSpace.md)) {
                        stageLine?.let { HeuteCoverAnnotation(it, phrase != null, Modifier.weight(1f)) }
                        if (goalMinutes > 0) HeuteGoalRing(minutesToday, goalMinutes)
                    }
                }
            }
        }
    }
}

private val coverDivider = Color.White.copy(alpha = 0.12f)

@Composable
private fun HeuteCoverAnnotation(text: String, isPhrase: Boolean, modifier: Modifier = Modifier) {
    Column(modifier, verticalArrangement = Arrangement.spacedBy(DsSpace.xs)) {
        if (isPhrase) Text("AUSDRUCK DES TAGES", style = DaylightLabel, color = PaletteB.AccentVioletLight)
        Text(text, style = if (isPhrase) daylightSerif(22.sp) else MaterialTheme.typography.bodyMedium,
            color = DaylightColors.Ivory.copy(alpha = if (isPhrase) 1f else 0.82f))
    }
}

/** Lets a child ignore its parent's horizontal padding (full-bleed). */
internal fun Modifier.bleedWidth(pad: Dp): Modifier = this.layout { measurable, constraints ->
    val extra = pad.roundToPx() * 2
    val wide = constraints.copy(
        minWidth = constraints.maxWidth + extra,
        maxWidth = constraints.maxWidth + extra
    )
    val p = measurable.measure(wide)
    layout(constraints.maxWidth, p.height) { p.place(-pad.roundToPx(), 0) }
}



/** Round-ish control on the photo: icon, optional label, 48dp touch area, press feedback. */
@Composable
private fun CoverPill(
    icon: ImageVector,
    label: String?,
    description: String,
    tag: String,
    onClick: () -> Unit
) {
    val shape = RoundedCornerShape(20.dp)
    Box(
        modifier = Modifier
            .heightIn(min = 48.dp)
            .widthIn(min = 48.dp)
            .editorialPress(onClick = onClick, onClickLabel = description)
            .semantics { contentDescription = description }
            .testTag(tag),
        contentAlignment = Alignment.Center
    ) {
        Row(
            modifier = Modifier
                .clip(shape)
                .background(com.example.ui.ds.PaletteB.BgBase.copy(alpha = 0.55f))
                .border(1.dp, Color.White.copy(alpha = 0.16f), shape)
                .padding(horizontal = if (label != null) 12.dp else 8.dp, vertical = 8.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            Icon(
                imageVector = icon,
                contentDescription = null,
                tint = com.example.ui.ds.PaletteB.AccentVioletLight,
                modifier = Modifier.size(20.dp)
            )
            if (label != null) {
                Text(
                    text = label,
                    style = DaylightLabel.copy(letterSpacing = 0.4.sp),
                    color = DaylightColors.Ivory,
                    maxLines = 1
                )
            }
        }
    }
}
