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
import androidx.compose.ui.platform.LocalDensity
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
import com.example.ui.ds.DaylightGrain
import com.example.ui.ds.DaylightLabel
import com.example.ui.ds.DaylightPhoto
import com.example.ui.ds.DaylightPlaces
import com.example.ui.ds.DaylightSunArc
import com.example.ui.ds.daylightHero
import com.example.ui.ds.daylightSerif
import com.example.ui.ds.sonareGlowLive
import com.example.ui.theme.guardedAnimateFloat
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.draw.clipToBounds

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
    // Label of the quiet "start over" action shown beside a resume; null = no resume layout.
    startFreshLabel: String? = null,
    // A second, quiet way in: the native-speed listen-and-say-it-back loop (null = not shown).
    quickLabel: String? = null,
    onQuick: () -> Unit = {},
    modifier: Modifier = Modifier
) {
    val ivory = DaylightColors.Ivory
    val density = LocalDensity.current
    // 3 Dec 2026 (lane I): the masthead scales with the viewport; at 320dp a fixed
    // 148sp "Heute" clipped its final letter off the right edge.
    val screenW = androidx.compose.ui.platform.LocalConfiguration.current.screenWidthDp
    val screenH = androidx.compose.ui.platform.LocalConfiguration.current.screenHeightDp
    val heroDp = minOf(112.dp, (screenW * 0.29f).dp)
    val heroSize = with(density) { heroDp.toSp() }
    // A shorter editorial cover keeps the action above the dock. Content can still
    // grow on a small display or at high font scale rather than overlap the masthead.
    val coverHeight = (screenH * 0.70f).coerceIn(390f, 570f).dp
    // Premium slice 2: masthead sits at y=78dp and is ~1.0x heroDp tall; reserve clears it (render showed a ~30dp overlap).
    val topReserve = 96.dp + heroDp * 1.1f
    val compact = screenH < 720
    // Clock text is gone: the old HH:mm chip was the hidden way to Fortschritt (audit P1-5).
    val nextIndex = DaylightSkill.entries.indexOfFirst { it !in skillsDoneToday }
    val nextSkill = DaylightSkill.entries.getOrNull(nextIndex)
    val stepLabel = if (nextSkill == null) {
        "Alle vier Lichter erledigt"
    } else {
        "Schritt ${nextIndex + 1} von 4 · ${nextSkill.labelDe}"
    }
    // Premium redesign (11 Dec 2026): the cover is alive. The photograph drifts slowly (Ken Burns) and the
    // violet horizon glow breathes. Both are read at draw time, so they never recompose the screen.
    val atmosphere = androidx.compose.animation.core.rememberInfiniteTransition(label = "heuteAtmosphere")
    val drift = atmosphere.guardedAnimateFloat(
        initialValue = 0f, targetValue = 1f,
        animationSpec = androidx.compose.animation.core.infiniteRepeatable(
            animation = androidx.compose.animation.core.tween(28_000, easing = androidx.compose.animation.core.LinearEasing),
            repeatMode = androidx.compose.animation.core.RepeatMode.Reverse
        ),
        label = "heuteDrift"
    )
    val breathe = atmosphere.guardedAnimateFloat(
        initialValue = 0f, targetValue = 1f,
        animationSpec = androidx.compose.animation.core.infiniteRepeatable(
            animation = androidx.compose.animation.core.tween(6_500, easing = androidx.compose.animation.core.FastOutSlowInEasing),
            repeatMode = androidx.compose.animation.core.RepeatMode.Reverse
        ),
        label = "heuteBreathe"
    )
    Box(
        modifier = modifier
            .bleedWidth(18.dp)
            .heightIn(min = coverHeight)
            .clipToBounds()
            .background(com.example.ui.ds.PaletteB.BgBase)
            // Premium redesign slice 2: a soft violet aurora behind the skyline gives the cover depth.
            .sonareGlowLive(
                alphaProvider = { 0.22f + 0.16f * breathe.value },
                color = com.example.ui.ds.SonareColor.Accent,
                centerX = 0.5f, centerY = 0.62f, radiusFraction = 0.95f
            )
    ) {
        // Lane J (3 Dec 2026 Berlin, Instinct): the hero scene is drawn, not a photo.
        // Charcoal sky with an ember horizon glow and a flat skyline silhouette.
        androidx.compose.foundation.Canvas(modifier = Modifier.matchParentSize()) {
            val w = size.width
            val h = size.height
            val ground = h * 0.62f
            drawRect(
                brush = androidx.compose.ui.graphics.Brush.verticalGradient(
                    0f to com.example.ui.ds.PaletteB.BgBase,
                    0.45f to com.example.ui.ds.PaletteB.BgBase,
                    0.62f to com.example.ui.ds.PaletteB.AccentVioletLight.copy(alpha = 0.22f),
                    1f to com.example.ui.ds.PaletteB.BgBase
                )
            )
            val roof = com.example.ui.ds.PaletteB.ElevatedSurface
            val sil = androidx.compose.ui.graphics.Path().apply {
                moveTo(0f, ground)
                // (x0, x1, height) in fractions: gabled warehouses, a tower, a bridge line
                val blocks = listOf(
                    Triple(0.00f, 0.14f, 0.10f), Triple(0.14f, 0.27f, 0.15f),
                    Triple(0.27f, 0.36f, 0.08f), Triple(0.36f, 0.44f, 0.26f),
                    Triple(0.44f, 0.58f, 0.12f), Triple(0.58f, 0.72f, 0.17f),
                    Triple(0.72f, 0.84f, 0.09f), Triple(0.84f, 1.00f, 0.14f)
                )
                for ((i, blk) in blocks.withIndex()) {
                    val (x0, x1, bh) = blk
                    val top = ground - h * bh
                    val step = 6.dp.toPx()
                    val bw = w * (x1 - x0)
                    if (i == 3) {
                        // the tower: straight shoulders, a pointed spire roof
                        lineTo(w * x0, top + 26.dp.toPx())
                        lineTo(w * x0 + bw * 0.12f, top + 26.dp.toPx())
                        lineTo(w * x0 + bw * 0.12f, top)
                        lineTo(w * (x0 + x1) / 2f, top - 34.dp.toPx())
                        lineTo(w * x1 - bw * 0.12f, top)
                        lineTo(w * x1 - bw * 0.12f, top + 26.dp.toPx())
                        lineTo(w * x1, top + 26.dp.toPx())
                    } else {
                        // crow-stepped Speicherstadt gable: three steps up, three down
                        val mid = w * (x0 + x1) / 2f
                        val sw = bw / 8f
                        lineTo(w * x0, top + 3 * step)
                        for (k in 0..2) {
                            lineTo(w * x0 + sw * (k + 1), top + (3 - k) * step)
                            lineTo(w * x0 + sw * (k + 1), top + (2 - k) * step)
                        }
                        lineTo(mid, top - 6.dp.toPx())
                        for (k in 0..2) {
                            lineTo(w * x1 - sw * (3 - k), top + (k) * step)
                            lineTo(w * x1 - sw * (3 - k), top + (k + 1) * step)
                        }
                        lineTo(w * x1, top + 3 * step)
                    }
                    lineTo(w * x1, ground)
                }
                lineTo(w, h)
                lineTo(0f, h)
                close()
            }
            drawPath(sil, roof)
            // a few lit windows, ember only
            val ember = com.example.ui.ds.PaletteB.AccentVioletLight
            for ((fx, fy) in listOf(0.06f to 0.045f, 0.20f to 0.07f, 0.64f to 0.08f, 0.90f to 0.06f, 0.40f to 0.14f)) {
                drawCircle(ember.copy(alpha = 0.75f), radius = 2.5.dp.toPx(), center = androidx.compose.ui.geometry.Offset(w * fx, ground - h * fy + 18.dp.toPx()))
            }
            // flat lower fade into the text area
            drawRect(
                brush = androidx.compose.ui.graphics.Brush.verticalGradient(
                    0.62f to Color.Transparent,
                    0.85f to com.example.ui.ds.PaletteB.BgBase
                )
            )
        }
        // Lane J (3 Dec 2026 Berlin, Instinct): owner rule, original photo first. The drawn
        // skyline above only shows when the photo is missing. Navy tint at the top, a long
        // fade into the base colour at the bottom so there is no seam under the hero.
        DaylightPhoto(
            imageRes = DaylightPlaces.hamburg,
            focusY = 0.55f,
            wash = listOf(
                0f to com.example.ui.ds.PaletteB.BgTop,
                0.5f to androidx.compose.ui.graphics.Color.Transparent,
                1f to androidx.compose.ui.graphics.Color.Transparent
            ),
            scrim = listOf(
                0f to com.example.ui.ds.PaletteB.BgBase.copy(alpha = 0.55f),
                0.35f to com.example.ui.ds.PaletteB.BgBase.copy(alpha = 0.15f),
                0.60f to com.example.ui.ds.PaletteB.BgBase.copy(alpha = 0.70f),
                0.85f to com.example.ui.ds.PaletteB.BgBase,
                1f to com.example.ui.ds.PaletteB.BgBase
            ),
            modifier = Modifier.matchParentSize().graphicsLayer {
                val sc = 1.06f + 0.07f * drift.value
                scaleX = sc
                scaleY = sc
                translationX = -size.width * 0.02f * drift.value
            }
        )
        // Editorial rebuild (12 Dec 2026, owner reference "Mockups v2" Heute): the city of the photograph
        // runs down the right edge as a giant vertical word, cut by the screen edge, like a magazine spine.
        // Decorative only (no semantics); it sits under the controls and the headline.
        Text(
            text = "HAMBURG",
            style = daylightHero(with(density) { (heroDp * 1.25f).toSp() }),
            color = ivory.copy(alpha = 0.10f),
            maxLines = 1,
            softWrap = false,
            modifier = Modifier
                .align(Alignment.TopStart)
                .offset(x = screenW.dp + heroDp * 0.45f, y = 64.dp)
                .graphicsLayer {
                    // Spine reading top to bottom: rotate about the top-left corner; the glyphs fall to the
                    // left of the anchor, so roughly half their height shows inside the screen edge.
                    rotationZ = 90f
                    transformOrigin = androidx.compose.ui.graphics.TransformOrigin(0f, 0f)
                }
                .clearAndSetSemantics { }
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
        Text(
            text = "Heute",
            style = daylightHero(heroSize),
            color = ivory,
            maxLines = 1,
            softWrap = false,
            modifier = Modifier.offset(x = 18.dp, y = 78.dp).semantics { heading() }
        )
        // 6 Dec 2026 (worker 3): the skill pill row under the masthead is removed. It repeated the
        // segmented progress + step label in the card below (the same four lights twice), clipped
        // SCHREIBEN at 390dp and left a dead band over the photo (render redesign_home_real_fresh_390).
        // 6 Dec 2026 (worker 3): the DawnArcScene overlay is removed. Even in quiet mode it drew a
        // radial violet/teal glow over the photo (reference spec: no glows); the photo and its scrim
        // carry the cover on their own.
        // 3 Dec 2026 (lane I): bottom-anchored cluster; the start button stays visible when the cover is
        // viewport-capped on small phones. 7 Dec 2026: padded below the masthead so it can never overlap it.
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
            // Reading order (12 Dec 2026): masthead, then ONE calm plan line (ring + step + the day's word and
            // topic), then the action. Minutes live in the ring only; the streak lives with the week dots in the
            // path card below. Nothing on the cover states the same fact twice.
            val stageLine = phrase?.german ?: standfirst
            Row(
                modifier = Modifier.fillMaxWidth().padding(bottom = 18.dp).editorialEnter(0),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(16.dp)
            ) {
                if (goalMinutes > 0) {
                    HeuteGoalRing(
                        minutesToday = minutesToday,
                        goalMinutes = goalMinutes,
                        ringSize = if (compact) 68.dp else 72.dp
                    )
                }
                Column(
                    modifier = Modifier.weight(1f),
                    verticalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    Text(
                        text = stepLabel.uppercase(),
                        style = DaylightLabel,
                        color = if (goalReached) com.example.ui.ds.PaletteB.AchievementGold
                        else com.example.ui.ds.PaletteB.AccentVioletLight,
                        maxLines = 2,
                        overflow = TextOverflow.Ellipsis
                    )
                    // 6 Dec 2026 (worker 3, item 5): with no phrase or standfirst the cover never prints the
                    // headline twice; the topic below is then the only line.
                    if (stageLine != null) {
                        Text(
                            text = stageLine,
                            style = daylightSerif(if (compact) 24.sp else 28.sp, lineHeightEm = 1.1f),
                            color = ivory,
                            maxLines = 2,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                    Text(
                        text = headline,
                        style = daylightSerif(15.sp, italic = true),
                        color = ivory.copy(alpha = 0.72f),
                        maxLines = 2,
                        overflow = TextOverflow.Ellipsis
                    )
                }
            }
            if (resumeAvailable && startFreshLabel != null) {
                // Resume is THE primary action and says what is resumed; starting over is a quiet text action.
                HeuteResumeRow(
                    onResume = onResume,
                    subtitle = listOfNotNull(headline.takeIf { it.isNotBlank() }, nextSkill?.labelDe).joinToString(" · ")
                        .takeIf { it.isNotBlank() },
                    modifier = Modifier.editorialEnter(1)
                )
                Row(
                    modifier = Modifier.fillMaxWidth().editorialEnter(2),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    com.example.ui.ds.AppButton(
                        text = startFreshLabel,
                        onClick = onAction,
                        style = com.example.ui.ds.AppButtonStyle.Tertiary,
                        onPhoto = true,
                        fullWidth = false,
                        tag = "start_session_btn"
                    )
                    if (durationMinutes != null) {
                        HeuteDurationChip(minutes = durationMinutes, onClick = onChooseDuration)
                    }
                }
            } else {
                // 320dp (3 Dec 2026, lane I): the label stays on one line (RealContentNarrowShotTest).
                com.example.ui.ds.AppButton(
                    text = actionLabel,
                    onClick = onAction,
                    trailingIcon = Icons.AutoMirrored.Rounded.ArrowForward,
                    tag = "start_session_btn",
                    modifier = Modifier.editorialEnter(1)
                )
                if (durationMinutes != null) {
                    HeuteDurationChip(
                        minutes = durationMinutes,
                        onClick = onChooseDuration,
                        modifier = Modifier.align(Alignment.CenterHorizontally).editorialEnter(2)
                    )
                }
            }
            if (quickLabel != null) {
                com.example.ui.ds.AppButton(
                    text = quickLabel,
                    onClick = onQuick,
                    style = com.example.ui.ds.AppButtonStyle.Tertiary,
                    onPhoto = true,
                    tag = "heute_quick_tempo",
                    modifier = Modifier.align(Alignment.CenterHorizontally).editorialEnter(3)
                )
            }
        }
        DaylightGrain(modifier = Modifier.matchParentSize())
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
