package com.example.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowForward
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.layout.wrapContentHeight
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.rounded.Person
import androidx.compose.material.icons.rounded.TrendingUp
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.layout
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.datastore.preferences.core.edit
import com.example.data.settings.sessionProgressDataStore
import kotlinx.coroutines.flow.first
import com.example.ui.components.ImageCredit
import com.example.ui.ds.DaylightColors
import com.example.ui.ds.DaylightSkill
import com.example.ui.ds.DaylightLabel
import com.example.ui.ds.DaylightPhoto
import com.example.ui.ds.PaletteB
import com.example.ui.ds.DaylightButtonText
import com.example.ui.ds.daylightSerif
import com.example.ui.ds.rememberSonareFeedback

// Approved skill accents (16 Dec 2026, via parent): champagne for Lesen, teal for
// Hören, coral for Sprechen, orchid for Schreiben - full dark UI, no violet accents.
// Scoped to this cover: the shared tokens are untouched, so other screens keep their
// current palette.
private val SkillPaper = Color(0xFFE5C687)
private val SkillTeal = Color(0xFF5EC2B7)
private val SkillRose = Color(0xFFF08B75)
private val SkillClay = Color(0xFFD982B5)
private val CardDark = Color(0xFF15161C)

private fun skillInkFor(skill: DaylightSkill): Color = when (skill) {
    DaylightSkill.LESEN -> SkillPaper
    DaylightSkill.HOEREN -> SkillTeal
    DaylightSkill.SPRECHEN -> SkillRose
    DaylightSkill.SCHREIBEN -> SkillClay
}

/**
 * Heute cover, lesson-entry redesign (16 Dec 2026, lane D; owner approved building the
 * fresh Heute direction without a mockup round). The old cover was a full-bleed city
 * poster (70% viewport, drawn skyline, giant "Heute") - the owner rejected that repeated
 * dark-poster pattern. The screen now leads with the lesson: a compact masthead, the
 * four-skill strip in the room colours, and one lesson card whose photograph, kicker,
 * headline and single primary action say what today is and how to start.
 *
 * Presentation only: every string and callback comes from CoachHomeScreen. Test tags
 * (start_session_btn, resume_session_btn via HeuteResumeRow, heute_action_*,
 * heute_goal_ring, heute_duration_chip, heute_quick_tempo) are unchanged. The goal
 * ring, streak line and minutes line stay honest (nothing renders for numbers that do
 * not exist) and the one-per-day goal haptic is unchanged.
 */
@Composable
internal fun HeuteCover(
    dateline: String,
    headline: String,
    standfirst: String?,
    actionLabel: String,
    onAction: () -> Unit,
    // The day's key phrase, quoted on the lesson card like the exam-stage hero does.
    phrase: ExamStagePhrase? = null,
    onOpenProfile: () -> Unit,
    onOpenCoach: () -> Unit,
    onOpenFortschritt: () -> Unit = {},
    skillsDoneToday: Set<DaylightSkill> = emptySet(),
    // Streak + minutes in the first viewport: gold is the one semantic highlight allowed.
    streakLine: String? = null,
    minutesLine: String? = null,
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
    // Credited photograph for the day's lead beat (variedPillarHero). Null = quiet colour band.
    hero: com.example.ui.components.DomainHero? = null,
    modifier: Modifier = Modifier
) {
    val ivory = DaylightColors.Ivory
    val screenW = LocalConfiguration.current.screenWidthDp
    val nextIndex = DaylightSkill.entries.indexOfFirst { it !in skillsDoneToday }
    val nextSkill = DaylightSkill.entries.getOrNull(nextIndex)
    val stepLabel = if (nextSkill == null) {
        "Alle vier Lichter erledigt"
    } else {
        "Schritt ${nextIndex + 1} von 4 · ${nextSkill.labelDe}"
    }
    val goalReached = heuteGoalReached(minutesToday, goalMinutes)

    Column(
        modifier = modifier
            .fillMaxWidth()
            .background(PaletteB.BgBase)
    ) {
        // Masthead: dateline left, quiet way-finding right. No poster type above the lesson.
        Row(
            modifier = Modifier.fillMaxWidth().padding(start = 18.dp, end = 6.dp, top = 42.dp),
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
        // Header line: the day, its honest goal state and the small ring on one row.
        Row(
            modifier = Modifier.fillMaxWidth().padding(start = 18.dp, end = 18.dp, top = 10.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = "Heute",
                    style = daylightSerif(34.sp),
                    color = ivory,
                    maxLines = 1,
                    softWrap = false,
                    modifier = Modifier.semantics { heading() }
                )
                // Goal moment (11 Dec 2026, item 10, lane S): one long-press haptic the first
                // time the learner SEES today's reached goal. The day is persisted only when
                // the haptic actually fired. Unchanged behaviour, moved with the ring.
                val goalHaptics = rememberSonareFeedback()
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
                when {
                    streakLine != null -> Text(
                        text = streakLine,
                        style = DaylightLabel,
                        color = PaletteB.AchievementGold,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier.padding(top = 2.dp)
                    )
                    minutesLine != null -> Text(
                        text = minutesLine,
                        style = DaylightLabel,
                        color = ivory.copy(alpha = 0.66f),
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier.padding(top = 2.dp)
                    )
                }
            }
            if (goalMinutes > 0) {
                HeuteGoalRing(
                    minutesToday = minutesToday,
                    goalMinutes = goalMinutes,
                    ringSize = 60.dp,
                    pendingColor = SkillPaper
                )
            }
        }
        // The four skills as one strip in their room colours: filled = done today.
        // Decorative state only; the ring and step label carry the readable facts.
        Row(
            modifier = Modifier.fillMaxWidth().padding(start = 18.dp, end = 18.dp, top = 12.dp),
            horizontalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            DaylightSkill.entries.forEach { skill ->
                val done = skill in skillsDoneToday
                Box(
                    modifier = Modifier
                        .weight(1f)
                        .height(4.dp)
                        .clip(RoundedCornerShape(2.dp))
                        .background(skillInkFor(skill).copy(alpha = if (done) 1f else 0.22f))
                        .clearAndSetSemantics { }
                )
            }
        }
        // The lesson entry: photograph, kicker, headline, one action. The photograph is a
        // credited band (city/architecture pool), never a full-screen poster.
        val cardInk: Color = nextSkill?.let { skillInkFor(it) } ?: SkillPaper
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(start = 18.dp, end = 18.dp, top = 14.dp, bottom = 14.dp)
                .clip(RoundedCornerShape(28.dp))
                .background(CardDark)
        ) {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(196.dp)
                    .clip(RoundedCornerShape(topStart = 28.dp, topEnd = 28.dp))
            ) {
                if (hero != null) {
                    DaylightPhoto(
                        imageRes = hero.resId,
                        focusY = 0.45f,
                        wash = listOf(
                            0f to PaletteB.BgBase,
                            0.5f to Color.Transparent,
                            1f to Color.Transparent
                        ),
                        scrim = listOf(
                            0f to PaletteB.BgBase.copy(alpha = 0.30f),
                            0.45f to PaletteB.BgBase.copy(alpha = 0.10f),
                            0.78f to CardDark.copy(alpha = 0.72f),
                            1f to CardDark
                        ),
                        modifier = Modifier.matchParentSize()
                    )
                    ImageCredit(
                        credit = hero.credit,
                        compact = true,
                        modifier = Modifier
                            .align(Alignment.TopEnd)
                            .padding(10.dp)
                    )
                } else {
                    // No beat today: a quiet room-colour band, no stock photo filler.
                    Box(
                        modifier = Modifier
                            .matchParentSize()
                            .background(
                                Brush.verticalGradient(
                                    0f to cardInk.copy(alpha = 0.22f),
                                    1f to CardDark
                                )
                            )
                    )
                }
                Column(
                    modifier = Modifier
                        .align(Alignment.BottomStart)
                        .fillMaxWidth()
                        .padding(horizontal = 18.dp, vertical = 14.dp),
                    verticalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    Text(
                        text = stepLabel.uppercase(),
                        style = DaylightLabel,
                        color = if (goalReached) PaletteB.AchievementGold
                        else cardInk,
                        maxLines = 2,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier
                            .background(PaletteB.BgBase.copy(alpha = 0.55f), RoundedCornerShape(20.dp))
                            .padding(horizontal = 10.dp, vertical = 4.dp)
                    )
                    Text(
                        text = headline,
                        style = daylightSerif(26.sp, lineHeightEm = 1.12f),
                        color = ivory,
                        maxLines = 2,
                        overflow = TextOverflow.Ellipsis
                    )
                }
            }
            Column(
                modifier = Modifier.fillMaxWidth().padding(horizontal = 18.dp, vertical = 16.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                // With no phrase or standfirst the card never prints the headline twice;
                // the headline above is then the only line.
                val stageLine = phrase?.german ?: standfirst
                if (stageLine != null && stageLine != headline) {
                    Text(
                        text = stageLine,
                        style = daylightSerif(17.sp, italic = phrase != null, lineHeightEm = 1.25f),
                        color = ivory.copy(alpha = 0.78f),
                        maxLines = 3,
                        overflow = TextOverflow.Ellipsis
                    )
                }
                if (resumeAvailable && startFreshLabel != null) {
                    // Resume is THE primary action and says what is resumed; starting over is quiet.
                    HeuteResumeRow(
                        onResume = onResume,
                        subtitle = listOfNotNull(headline.takeIf { it.isNotBlank() }, nextSkill?.labelDe).joinToString(" · ")
                            .takeIf { it.isNotEmpty() },
                        color = cardInk
                    )
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = startFreshLabel,
                            style = DaylightButtonText.copy(fontSize = 14.sp),
                            color = DaylightColors.Ivory.copy(alpha = 0.8f),
                            maxLines = 1,
                            modifier = Modifier
                                .heightIn(min = 48.dp)
                                .wrapContentHeight(Alignment.CenterVertically)
                                .editorialPress(onClick = onAction, onClickLabel = startFreshLabel)
                                .testTag("start_session_btn")
                                .padding(horizontal = 8.dp)
                        )
                        if (durationMinutes != null) {
                            HeuteDurationChip(minutes = durationMinutes, onClick = onChooseDuration)
                        }
                    }
                } else {
                    // The one primary action, in the day's skill colour with dark ink:
                    // full dark UI with skill accents, no violet CTA (owner direction).
                    // 320dp (3 Dec 2026, lane I): the label stays on one line (RealContentNarrowShotTest).
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .heightIn(min = 52.dp)
                            .clip(RoundedCornerShape(12.dp))
                            .background(cardInk)
                            .editorialPress(onClick = onAction, onClickLabel = actionLabel)
                            .testTag("start_session_btn"),
                        contentAlignment = Alignment.Center
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Text(
                                text = actionLabel,
                                style = DaylightButtonText,
                                color = DaylightColors.Ink,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                            Icon(
                                imageVector = Icons.AutoMirrored.Rounded.ArrowForward,
                                contentDescription = null,
                                tint = DaylightColors.Ink,
                                modifier = Modifier.size(18.dp)
                            )
                        }
                    }
                    if (durationMinutes != null) {
                        HeuteDurationChip(
                            minutes = durationMinutes,
                            onClick = onChooseDuration,
                            modifier = Modifier.align(Alignment.CenterHorizontally)
                        )
                    }
                }
                if (quickLabel != null) {
                    Text(
                        text = quickLabel,
                        style = DaylightButtonText.copy(fontSize = 14.sp),
                        color = DaylightColors.Ivory.copy(alpha = 0.8f),
                        maxLines = 1,
                        modifier = Modifier
                            .align(Alignment.CenterHorizontally)
                            .heightIn(min = 48.dp)
                            .wrapContentHeight(Alignment.CenterVertically)
                            .editorialPress(onClick = onQuick, onClickLabel = quickLabel)
                            .testTag("heute_quick_tempo")
                            .padding(horizontal = 8.dp)
                    )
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

/** Round-ish control: icon, optional label, 48dp touch area, press feedback. */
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
                .background(PaletteB.BgBase.copy(alpha = 0.55f))
                .border(1.dp, Color.White.copy(alpha = 0.16f), shape)
                .padding(horizontal = if (label != null) 12.dp else 8.dp, vertical = 8.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            Icon(
                imageVector = icon,
                contentDescription = null,
                tint = DaylightColors.Ivory.copy(alpha = 0.9f),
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
