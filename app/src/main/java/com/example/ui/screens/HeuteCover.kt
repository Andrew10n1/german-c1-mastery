package com.example.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowForward
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.layout.size
import androidx.compose.material.icons.rounded.Person
import androidx.compose.material.icons.rounded.TrendingUp
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.layout
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.datastore.preferences.core.edit
import com.example.data.settings.sessionProgressDataStore
import com.example.ui.ds.DaylightButtonText
import kotlinx.coroutines.flow.first
import com.example.ui.ds.DaylightColors
import com.example.ui.ds.DaylightGlass
import com.example.ui.ds.DaylightSkill
import com.example.ui.ds.DaylightLabel
import com.example.ui.ds.DaylightPhoto
import com.example.ui.ds.DaylightSunArc
import com.example.ui.ds.daylightHero
import com.example.ui.ds.daylightSerif

/**
 * Heute cover, "Tageslicht" redesign (2 Dec 2026, Instinct; UNCOMPILED, not emulator-verified).
 * Built from the approved p4 Heute mockup: graded place photograph (Hamburg Speicherstadt, no
 * people), giant Bodoni "Heute", the day's phrase and the start button anchored to the
 * bottom, film grain. Presentation only: every string and callback comes from
 * CoachHomeScreen. Test tags (start_session_btn, heute_action_*) are unchanged.
 * 6 Dec 2026 (worker 3): the glass CTA card, the sun arc and the Haze blur are gone; the
 * cover is photo, scrim and type only (reference spec: flat, no glass).
 * 7 Dec 2026 (UX slice B2): editorial cover. Goal ring, week strip, resume row, Fortschritt pill and Profil button;
 * the duration chooser moved into a sheet (HeuteEditorial.kt). The cover height is a minimum and the cluster is
 * padded below the masthead, so a short phone grows the cover instead of overlapping "Heute".
 * 3 Dec 2026 (Instinct, lane I): the cover was a fixed 775dp box, so on small phones
 * (320x640dp) the start button sat below the fold (RealContentNarrowShotTest). The cover
 * height now caps at the viewport and the location/headline/glass-card cluster anchors to
 * the bottom, so the CTA is visible on open at any size; at 775dp the layout is unchanged.
 */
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
    modifier: Modifier = Modifier
) {
    val ivory = DaylightColors.Ivory
    // 3 Dec 2026 (lane I): the masthead scales with the viewport; at 320dp a fixed
    // 148sp "Heute" clipped its final letter off the right edge.
    val screenW = androidx.compose.ui.platform.LocalConfiguration.current.screenWidthDp
    val screenH = androidx.compose.ui.platform.LocalConfiguration.current.screenHeightDp
    val titleSp = if (screenW <= 340) 34.sp else 48.sp
    // A shorter editorial cover keeps the action above the dock. Content can still
    // grow on a small display or at high font scale rather than overlap the masthead.
    val coverHeight = (screenH * 0.70f).coerceIn(390f, 570f).dp
    val topReserve = 150.dp
    // Clock text is gone: the old HH:mm chip was the hidden way to Fortschritt (audit P1-5).
    val nextIndex = DaylightSkill.entries.indexOfFirst { it !in skillsDoneToday }
    val nextSkill = DaylightSkill.entries.getOrNull(nextIndex)
    val stepLabel = if (nextSkill == null) {
        "Alle vier Lichter erledigt"
    } else {
        "Schritt ${nextIndex + 1} von 4 · ${nextSkill.labelDe}"
    }
    Box(
        modifier = modifier
            .bleedWidth(18.dp)
            .heightIn(min = coverHeight)
            .background(com.example.ui.ds.PaletteB.BgBase)
    ) {
        // Nacht: keep the real Schlossplatz cover visible, with the scrim
        // strongest only behind the action and the large editorial title.
        DaylightPhoto(
            imageRes = com.example.R.drawable.photo_heute_stuttgart,
            focusY = 0.52f,
            wash = listOf(0f to com.example.ui.ds.SonareColor.Canvas.copy(alpha = 0.46f), 0.4f to Color.Transparent),
            scrim = listOf(
                0f to com.example.ui.ds.SonareColor.Canvas.copy(alpha = 0.22f),
                0.34f to Color.Transparent,
                0.53f to com.example.ui.ds.SonareColor.Canvas.copy(alpha = 0.48f),
                0.76f to com.example.ui.ds.SonareColor.Canvas.copy(alpha = 0.91f),
                1f to com.example.ui.ds.SonareColor.Canvas
            ),
            modifier = Modifier.matchParentSize()
        )
        // Top controls (7 Dec 2026, UX slice B2): dateline left; a visible "Fortschritt" pill (replaces the
        // clock text that was the only, hidden way in) and a Profil button, so Profil is reachable from Heute.
        Row(
            modifier = Modifier
                .align(Alignment.TopStart)
                .fillMaxWidth()
                .padding(start = 18.dp, end = 6.dp, top = 42.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(
                text = dateline.uppercase(),
                style = DaylightLabel,
                color = ivory,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
                modifier = Modifier.weight(1f).padding(end = 8.dp)
            )
            CoverPill(
                icon = Icons.Rounded.TrendingUp,
                label = if (screenW >= 360) "Fortschritt" else null,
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
        Column(
            modifier = Modifier
                .align(Alignment.BottomStart)
                .fillMaxWidth()
                // 6 Dec 2026 (worker 3, rc-2 critique): one 18dp left margin for the whole Heute
                // screen - the cover cluster, the Mein Mix action and the sections below agree.
                .padding(start = 18.dp, end = 18.dp, top = topReserve, bottom = 12.dp)
        ) {
            // 5 Dec 2026 (worker 3): the fixed "HAMBURG · SPEICHERSTADT" kicker is removed. It was a fixture
            // that sat over unrelated topics (e.g. Berlin rents); the drawn skyline stays as pure backdrop.
            // Goal block: ring (violet, gold once the goal is reached), minutes caption, gold streak line,
            // week strip. Nothing is drawn for numbers that do not exist (no zero streak, no goal-less ring).
            val goalReached = heuteGoalReached(minutesToday, goalMinutes)
            // Goal moment (11 Dec 2026, item 10, lane S): one long-press haptic the first time the
            // learner SEES today's reached goal. The day is persisted only when the haptic actually
            // fired (it is a quiet no-op where haptics are off, unsupported or under test), so a real
            // device never loses its one buzz to a failed attempt.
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
            Text("DEINE SITZUNG", style = DaylightLabel, color = com.example.ui.ds.SonareColor.AccentText)
            Spacer(Modifier.height(6.dp))
            Text(
                text = headline,
                style = daylightSerif(titleSp, lineHeightEm = 0.98f),
                color = ivory,
                maxLines = 3,
                overflow = TextOverflow.Ellipsis,
                modifier = Modifier.semantics { heading() }.editorialEnter(1)
            )
            Spacer(Modifier.height(10.dp))
            val stageLine = phrase?.german ?: standfirst
            if (!stageLine.isNullOrBlank() && stageLine != headline) {
                Text(stageLine, style = daylightSerif(21.sp, lineHeightEm = 1.12f),
                    color = ivory.copy(alpha = 0.90f), maxLines = 2, overflow = TextOverflow.Ellipsis)
                Spacer(Modifier.height(8.dp))
            }
            Text(stepLabel.uppercase(), style = DaylightLabel, color = ivory.copy(alpha = 0.87f))
            Spacer(Modifier.height(14.dp))
            // Resume first (spec 6.2): an interrupted session sits right above the start button.
            if (resumeAvailable) {
                HeuteResumeRow(onResume = onResume, modifier = Modifier.editorialEnter(3))
                Spacer(Modifier.height(8.dp))
            }
            // 320dp (3 Dec 2026, Instinct, lane I): the label stays on one line
            // (RealContentNarrowShotTest.homeFreshNarrowCtaLabelFits); the duration trigger therefore sits
            // under the button, not beside it. PaletteB tokens only.
            com.example.ui.ds.AppButton(
                text = actionLabel,
                onClick = onAction,
                trailingIcon = Icons.AutoMirrored.Rounded.ArrowForward,
                tag = "start_session_btn",
                modifier = Modifier.editorialEnter(4)
            )
            if (durationMinutes != null) {
                HeuteDurationChip(
                    minutes = durationMinutes,
                    onClick = onChooseDuration,
                    modifier = Modifier.editorialEnter(5)
                )
            }
            Spacer(Modifier.height(14.dp))
            Text("Foto: Julian Herzog · CC BY 4.0", style = DaylightLabel.copy(fontSize = 10.sp, letterSpacing = 0.sp),
                color = com.example.ui.ds.SonareColor.TextTertiary)
            Spacer(Modifier.height(10.dp))
            val caption = minutesLine ?: heuteGoalCaption(minutesToday, goalMinutes)
            if (goalMinutes > 0 || streakLine != null || caption != null || weekDays.isNotEmpty()) {
                Row(
                    modifier = Modifier.fillMaxWidth().padding(bottom = 14.dp).editorialEnter(0),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(14.dp)
                ) {
                    if (goalMinutes > 0) {
                        HeuteGoalRing(minutesToday = minutesToday, goalMinutes = goalMinutes)
                    }
                    Column(
                        modifier = Modifier.weight(1f),
                        verticalArrangement = Arrangement.spacedBy(7.dp)
                    ) {
                        if (caption != null) {
                            Text(
                                text = caption,
                                style = DaylightLabel.copy(letterSpacing = 0.4.sp),
                                color = if (goalReached) com.example.ui.ds.PaletteB.AchievementGold else ivory.copy(alpha = 0.9f),
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                                modifier = Modifier.testTag("heute_minutes_line")
                            )
                        }
                        if (streakLine != null) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(8.dp),
                                modifier = Modifier.testTag("heute_streak_row")
                            ) {
                                Box(Modifier.size(8.dp).clip(CircleShape).background(com.example.ui.ds.PaletteB.AchievementGold))
                                Text(
                                    text = streakLine,
                                    style = DaylightLabel.copy(letterSpacing = 0.4.sp),
                                    color = com.example.ui.ds.PaletteB.AchievementGold,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }
                        }
                        HeuteWeekStrip(days = weekDays)
                    }
                }
            }
        }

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
