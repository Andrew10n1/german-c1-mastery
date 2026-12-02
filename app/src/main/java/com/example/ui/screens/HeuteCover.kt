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
import com.example.ui.ds.daylightPhaseLabel
import com.example.ui.ds.daylightSerif

/**
 * Heute cover, "Tageslicht" redesign (2 Dec 2026, Instinct; UNCOMPILED, not emulator-verified).
 * Built from the approved p4 Heute mockup: graded place photograph (Hamburg Speicherstadt, no
 * people), giant Bodoni "Heute", the day's sun arc, a glass card with the day's phrase and the
 * start button, film grain. Presentation only: every string and callback comes from
 * CoachHomeScreen. Test tags (start_session_btn, heute_action_*) are unchanged.
 * The glass card blurs the photo behind it with Haze (RenderEffect on API 31+, scrim below).
 */
@Composable
internal fun HeuteCover(
    dateline: String,
    eyebrow: String,
    headline: String,
    standfirst: String?,
    actionLabel: String,
    onAction: () -> Unit,
    // The day's key phrase, quoted on the stage like the exam-stage hero does.
    phrase: ExamStagePhrase? = null,
    onOpenProfile: () -> Unit,
    onOpenCoach: () -> Unit,
    skillsDoneToday: Set<DaylightSkill> = emptySet(),
    modifier: Modifier = Modifier
) {
    val ivory = DaylightColors.Ivory
    val hazeState = remember { HazeState() }
    val density = LocalDensity.current
    val heroSize = with(density) { 148.dp.toSp() }
    val clock = remember {
        java.time.LocalTime.now().format(java.time.format.DateTimeFormatter.ofPattern("HH:mm"))
    }
    val nextSkill = DaylightSkill.entries.firstOrNull { it !in skillsDoneToday }
    val stepLabel = if (nextSkill == null) {
        "Alle vier Lichter erledigt"
    } else {
        "Schritt ${DaylightSkill.entries.indexOf(nextSkill) + 1} von 4 · ${nextSkill.labelDe}"
    }
    Box(
        modifier = modifier
            .bleedWidth(18.dp)
            .height(800.dp)
            .background(DaylightColors.Night)
    ) {
        DaylightPhoto(
            imageRes = DaylightPlaces.hamburg,
            focusY = 0.55f,
            wash = listOf(
                0f to Color(0xFF3A2660),
                0.28f to Color(0xFFC2506A),
                0.42f to Color(0xFFFFA064),
                0.58f to Color.Transparent,
                1f to Color.Transparent
            ),
            scrim = listOf(
                0f to Color(0xFF3C1E64).copy(alpha = 0.55f),
                0.30f to Color(0xFFFF785A).copy(alpha = 0.25f),
                0.50f to Color.Transparent,
                0.88f to Color(0xFF08040A).copy(alpha = 0.97f),
                1f to Color(0xFF08040A).copy(alpha = 0.97f)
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
            modifier = Modifier.align(Alignment.TopEnd).offset(x = (-24).dp, y = 54.dp)
        )
        Text(
            text = "Heute",
            style = daylightHero(heroSize),
            color = ivory,
            maxLines = 1,
            softWrap = false,
            modifier = Modifier.offset(x = 16.dp, y = 78.dp)
        )
        DaylightSunArc(modifier = Modifier.offset(y = 250.dp), litSteps = (skillsDoneToday.size + 1).coerceAtMost(4))
        Text(
            text = "HAMBURG · SPEICHERSTADT",
            style = DaylightLabel,
            color = ivory.copy(alpha = 0.8f),
            maxLines = 1,
            modifier = Modifier.offset(x = 24.dp, y = 470.dp)
        )
        Text(
            text = headline,
            style = daylightSerif(21.sp, italic = true),
            color = ivory.copy(alpha = 0.92f),
            maxLines = 2,
            overflow = TextOverflow.Ellipsis,
            modifier = Modifier.offset(x = 24.dp, y = 492.dp).width(330.dp)
        )
        Row(
            modifier = Modifier
                .align(Alignment.TopEnd)
                .offset(x = (-18).dp, y = 14.dp),
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            HeaderAction("COACH", onOpenCoach, ivory)
            HeaderAction("PROFIL", onOpenProfile, ivory)
        }
        DaylightGlass(
            hazeState = hazeState,
            modifier = Modifier.offset(y = 566.dp).padding(horizontal = 18.dp).fillMaxWidth()
        ) {
            Column(modifier = Modifier.padding(horizontal = 22.dp, vertical = 20.dp)) {
                Text(
                    text = stepLabel.uppercase(),
                    style = DaylightLabel.copy(letterSpacing = 2.2.sp),
                    color = ivory.copy(alpha = 0.75f),
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis
                )
                Spacer(Modifier.height(8.dp))
                Text(
                    text = phrase?.german ?: standfirst ?: headline,
                    style = daylightSerif(30.sp),
                    color = ivory,
                    maxLines = 4,
                    overflow = TextOverflow.Ellipsis
                )
                Spacer(Modifier.height(14.dp))
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(56.dp)
                        .clip(RoundedCornerShape(28.dp))
                        .background(DaylightColors.Cream)
                        .clickable(role = Role.Button, onClick = onAction)
                        .testTag("start_session_btn")
                        .padding(horizontal = 20.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.Center
                ) {
                    Text(
                        text = actionLabel,
                        style = DaylightButtonText,
                        color = DaylightColors.Ink,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                    Spacer(Modifier.width(8.dp))
                    Text(text = "→", style = DaylightButtonText, color = DaylightColors.Ink)
                }
            }
        }
        Text(
            text = "Foto: Pexels",
            style = DaylightLabel.copy(fontSize = 11.sp, letterSpacing = 0.sp, fontWeight = FontWeight.Medium),
            color = ivory.copy(alpha = 0.45f),
            modifier = Modifier.align(Alignment.BottomEnd).offset(x = (-24).dp, y = (-4).dp)
        )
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


@Composable
private fun HeaderAction(
    label: String,
    onClick: () -> Unit,
    textColor: Color
) {
    Row(
        modifier = Modifier
            .heightIn(min = 48.dp)
            .clip(RoundedCornerShape(24.dp))
            .background(textColor.copy(alpha = 0.12f))
            .clickable(role = Role.Button, onClick = onClick)
            .testTag("heute_action_${label.lowercase()}")
            .padding(horizontal = 14.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Text(
            text = label,
            style = DaylightLabel.copy(letterSpacing = 1.6.sp),
            color = textColor.copy(alpha = 0.9f)
        )
    }
}
