package com.example.ui.screens

import androidx.compose.foundation.background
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
import androidx.compose.foundation.shape.RoundedCornerShape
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
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.ui.ds.DaylightButtonText
import com.example.ui.ds.DaylightColors
import com.example.ui.ds.DaylightGlass
import com.example.ui.ds.DaylightSkill
import dev.chrisbanes.haze.HazeState
import dev.chrisbanes.haze.haze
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
 * people), giant Bodoni "Heute", the day's sun arc, a glass card with the day's phrase and the
 * start button, film grain. Presentation only: every string and callback comes from
 * CoachHomeScreen. Test tags (start_session_btn, heute_action_*) are unchanged.
 * The glass card blurs the photo behind it with Haze (RenderEffect on API 31+, scrim below).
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
    modifier: Modifier = Modifier
) {
    val ivory = DaylightColors.Ivory
    val hazeState = remember { HazeState() }
    val density = LocalDensity.current
    // 3 Dec 2026 (lane I): the masthead scales with the viewport; at 320dp a fixed
    // 148sp "Heute" clipped its final letter off the right edge.
    val heroSize = with(density) {
        minOf(148.dp, (androidx.compose.ui.platform.LocalConfiguration.current.screenWidthDp * 0.375f).dp).toSp()
    }
    // 3 Dec 2026 (lane I): viewport-capped height; 775dp on phones from ~840dp up.
    val coverHeight = with(androidx.compose.ui.platform.LocalConfiguration.current) {
        minOf(775.dp, (screenHeightDp.dp * 0.96f))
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
            .background(DaylightColors.Night)
    ) {
        DaylightPhoto(
            imageRes = DaylightPlaces.hamburg,
            focusY = 0.55f,
            // Audit 2 (3 Dec 2026, lane I): no violet sky. Charcoal top, ember horizon, and a
            // mid scrim so the journey labels keep contrast over the sun glare (#4).
            wash = listOf(
                0f to Color(0xFF1A1B1F),
                0.28f to Color(0xFF8A4A2E),
                0.42f to Color(0xFFFFA064),
                0.58f to Color.Transparent,
                1f to Color.Transparent
            ),
            scrim = listOf(
                0f to Color(0xFF0B0B0D).copy(alpha = 0.55f),
                0.30f to Color(0xFF0B0B0D).copy(alpha = 0.30f),
                0.50f to Color(0xFF0B0B0D).copy(alpha = 0.32f),
                0.70f to Color(0xFF0B0B0D).copy(alpha = 0.50f),
                0.88f to Color(0xFF0B0B0D).copy(alpha = 0.97f),
                1f to Color(0xFF0B0B0D).copy(alpha = 0.97f)
            ),
            modifier = Modifier.matchParentSize().haze(hazeState)
        )
        Text(
            text = dateline.uppercase(),
            style = DaylightLabel,
            color = ivory,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
            modifier = Modifier.offset(x = 24.dp, y = 54.dp).width(220.dp)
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
            modifier = Modifier.offset(x = 16.dp, y = 78.dp)
        )
        DaylightSunArc(modifier = Modifier.offset(y = 250.dp), litSteps = if (nextIndex < 0) 4 else nextIndex + 1)
        // 3 Dec 2026 (lane I): bottom-anchored cluster — location, headline and the glass
        // CTA card flow upward from the bottom edge, so the start button stays visible when
        // the cover is viewport-capped on small phones.
        Column(
            modifier = Modifier
                .align(Alignment.BottomStart)
                .fillMaxWidth()
                .padding(start = 24.dp, end = 18.dp, bottom = 24.dp)
        ) {
            Text(
                text = "HAMBURG · SPEICHERSTADT",
                style = DaylightLabel,
                color = ivory.copy(alpha = 0.8f),
                maxLines = 1
            )
            Spacer(Modifier.height(8.dp))
            Text(
                text = headline,
                style = daylightSerif(21.sp, italic = true),
                color = ivory.copy(alpha = 0.92f),
                maxLines = 2,
                overflow = TextOverflow.Ellipsis
            )
            Spacer(Modifier.height(14.dp))
            // Audit 2 #1: charcoal DsCard instead of plum-grey glass.
            com.example.ui.ds.DsCard(
                modifier = Modifier.fillMaxWidth(),
                contentPadding = 22.dp,
                surfaceColors = listOf(Color(0xFF1D1E22), Color(0xFF1D1E22))
            ) {
                Column {
                Text(
                    text = stepLabel.uppercase(),
                    style = DaylightLabel,
                    color = ivory.copy(alpha = 0.75f),
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis
                )
                Spacer(Modifier.height(8.dp))
                Text(
                    text = phrase?.german ?: standfirst ?: headline,
                    style = daylightSerif(28.sp),
                    color = ivory,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis
                )
                Spacer(Modifier.height(14.dp))
                Row(
                    // Audit B2 (3 Dec 2026, Instinct, lane I): the label ellipsized at
                    // 320dp ("Jetzt eintauchen · 15 …"). The pill now grows to a second
                    // line instead of truncating the app's main action.
                    modifier = Modifier
                        .fillMaxWidth()
                        .heightIn(min = 56.dp)
                        .clip(RoundedCornerShape(28.dp))
                        .background(DaylightColors.Cream)
                        .clickable(role = Role.Button, onClick = onAction)
                        .testTag("start_session_btn")
                        .padding(horizontal = 20.dp, vertical = 6.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.Center
                ) {
                    Text(
                        text = actionLabel,
                        style = DaylightButtonText,
                        color = DaylightColors.Ink,
                        maxLines = 2,
                        overflow = TextOverflow.Ellipsis
                    )
                }
            }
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


