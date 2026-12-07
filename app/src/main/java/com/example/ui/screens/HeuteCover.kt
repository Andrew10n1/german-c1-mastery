package com.example.ui.screens

import androidx.compose.foundation.background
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
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.layout.size
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.layout
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.ui.ds.DaylightButtonText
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

/**
 * Heute cover, "Tageslicht" redesign (2 Dec 2026, Instinct; UNCOMPILED, not emulator-verified).
 * Built from the approved p4 Heute mockup: graded place photograph (Hamburg Speicherstadt, no
 * people), giant Bodoni "Heute", the day's phrase and the start button anchored to the
 * bottom, film grain. Presentation only: every string and callback comes from
 * CoachHomeScreen. Test tags (start_session_btn, heute_action_*) are unchanged.
 * 6 Dec 2026 (worker 3): the glass CTA card, the sun arc and the Haze blur are gone; the
 * cover is photo, scrim and type only (reference spec: flat, no glass).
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
    modifier: Modifier = Modifier
) {
    val ivory = DaylightColors.Ivory
    val density = LocalDensity.current
    // 3 Dec 2026 (lane I): the masthead scales with the viewport; at 320dp a fixed
    // 148sp "Heute" clipped its final letter off the right edge.
    val heroSize = with(density) {
        minOf(148.dp, (androidx.compose.ui.platform.LocalConfiguration.current.screenWidthDp * 0.375f).dp).toSp()
    }
    // 3 Dec 2026 (lane I): viewport-capped height; 775dp on phones from ~840dp up.
    val coverHeight = with(androidx.compose.ui.platform.LocalConfiguration.current) {
        // 5 Dec 2026: the floating dock (about 96dp) covers the bottom of the viewport, so the
        // bottom-anchored CTA sat under it on first open (emulator). Reserve the dock height.
        minOf(775.dp, maxOf(screenHeightDp.dp * 0.96f - 96.dp, 560.dp))
    }
    val clock = remember {
        java.time.LocalTime.now().format(java.time.format.DateTimeFormatter.ofPattern("HH:mm"))
    }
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
            .height(coverHeight)
            .background(com.example.ui.ds.PaletteB.BgBase)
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
            modifier = Modifier.matchParentSize()
        )
        Text(
            text = dateline.uppercase(),
            style = DaylightLabel,
            color = ivory,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
            modifier = Modifier.offset(x = 18.dp, y = 54.dp).width(220.dp)
        )
        Text(
            text = clock,
            style = DaylightLabel.copy(textAlign = TextAlign.End),
            color = ivory.copy(alpha = 0.85f),
            maxLines = 1,
            modifier = Modifier
                .align(Alignment.TopEnd)
                .offset(x = (-12).dp, y = 42.dp)
                .heightIn(min = 48.dp)
                .clickable(role = androidx.compose.ui.semantics.Role.Button, onClick = onOpenFortschritt)
                .padding(horizontal = 12.dp, vertical = 12.dp)
                .semantics { contentDescription = "Fortschritt öffnen" }
                .testTag("heute_action_fortschritt")
        )
        Text(
            text = "Heute",
            style = daylightHero(heroSize),
            color = ivory,
            maxLines = 1,
            softWrap = false,
            modifier = Modifier.offset(x = 18.dp, y = 78.dp)
        )
        // 6 Dec 2026 (worker 3): the skill pill row under the masthead is removed. It repeated the
        // segmented progress + step label in the card below (the same four lights twice), clipped
        // SCHREIBEN at 390dp and left a dead band over the photo (render redesign_home_real_fresh_390).
        // 6 Dec 2026 (worker 3): the DawnArcScene overlay is removed. Even in quiet mode it drew a
        // radial violet/teal glow over the photo (reference spec: no glows); the photo and its scrim
        // carry the cover on their own.
        // 3 Dec 2026 (lane I): bottom-anchored cluster — location, headline and the glass
        // CTA card flow upward from the bottom edge, so the start button stays visible when
        // the cover is viewport-capped on small phones.
        Column(
            modifier = Modifier
                .align(Alignment.BottomStart)
                .fillMaxWidth()
                // 6 Dec 2026 (worker 3, rc-2 critique): one 18dp left margin for the whole Heute
                // screen - the cover cluster, the Mein Mix action and the sections below agree.
                .padding(start = 18.dp, end = 18.dp, bottom = 12.dp)
        ) {
            // 5 Dec 2026 (worker 3): the fixed "HAMBURG · SPEICHERSTADT" kicker is removed. It was a fixture
            // that sat over unrelated topics (e.g. Berlin rents); the drawn skyline stays as pure backdrop.
            if (streakLine != null || minutesLine != null) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    modifier = Modifier.padding(bottom = 10.dp).testTag("heute_streak_row")
                ) {
                    if (streakLine != null) {
                        Box(Modifier.size(8.dp).clip(CircleShape).background(com.example.ui.ds.PaletteB.AchievementGold))
                        Text(
                            text = streakLine,
                            style = DaylightLabel.copy(letterSpacing = 0.4.sp),
                            color = com.example.ui.ds.PaletteB.AchievementGold,
                            maxLines = 1
                        )
                    }
                    if (streakLine != null && minutesLine != null) {
                        Text("·", style = DaylightLabel, color = ivory.copy(alpha = 0.6f))
                    }
                    if (minutesLine != null) {
                        Text(
                            text = minutesLine,
                            style = DaylightLabel.copy(letterSpacing = 0.4.sp),
                            color = ivory.copy(alpha = 0.85f),
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                }
            }
            Text(
                text = headline,
                style = daylightSerif(17.sp, italic = true),
                color = ivory,
                maxLines = 2,
                overflow = TextOverflow.Ellipsis
            )
            Spacer(Modifier.height(14.dp))
            Column(modifier = Modifier.fillMaxWidth()) {
                // Redesign worker 3 (4 Dec 2026, UNCOMPILED): four segments, one per skill light.
                // Done ones carry the skill colour, the next one is white, the rest stay glass.
                Row(horizontalArrangement = Arrangement.spacedBy(5.dp), modifier = Modifier.fillMaxWidth().clearAndSetSemantics { }) {
                    DaylightSkill.entries.forEachIndexed { i, sk ->
                        val done = sk in skillsDoneToday
                        Box(
                            Modifier.weight(1f).height(5.dp).clip(RoundedCornerShape(3.dp)).background(
                                when {
                                    done -> androidx.compose.ui.graphics.lerp(sk.color, Color.White, 0.40f)
                                    i == nextIndex -> Color.White
                                    else -> Color.White.copy(alpha = 0.16f)
                                }
                            )
                        )
                    }
                }
                Spacer(Modifier.height(10.dp))
                Text(
                    text = stepLabel.uppercase(),
                    style = DaylightLabel,
                    color = ivory.copy(alpha = 0.95f),
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis
                )
                Spacer(Modifier.height(8.dp))
                // 6 Dec 2026 (worker 3, item 5): with no phrase or standfirst the cover used to
                // print the headline a second time as the stage line. The empty cover is the
                // headline itself (above) plus the one action (below), never a duplicate.
                val stageLine = phrase?.german ?: standfirst
                if (stageLine != null) {
                    Text(
                        text = stageLine,
                        style = daylightSerif(28.sp, lineHeightEm = 1.1f),
                        color = ivory,
                        maxLines = 3,
                        overflow = TextOverflow.Ellipsis
                    )
                }
                Spacer(Modifier.height(12.dp))
                // 320dp (3 Dec 2026, Instinct, lane I): the label may wrap to two lines instead of
                // overflowing (RealContentNarrowShotTest.homeFreshNarrowCtaLabelFits); PaletteB tokens only.
                com.example.ui.ds.AppButton(
                    text = actionLabel,
                    onClick = onAction,
                    trailingIcon = Icons.AutoMirrored.Rounded.ArrowForward,
                    tag = "start_session_btn"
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


