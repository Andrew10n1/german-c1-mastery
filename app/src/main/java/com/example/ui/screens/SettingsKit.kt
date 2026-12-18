package com.example.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.ui.Alignment
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.style.TextOverflow
import com.example.ui.ds.pressScale
import com.example.ui.ds.DaylightLabel
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.semantics.stateDescription
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.foundation.border
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.text.font.FontWeight
import com.example.ui.ds.SkillAccent
import com.example.ui.ds.SonareCinema
import com.example.ui.ds.SonareColor
import com.example.ui.ds.SonareRadius
import com.example.ui.ds.SonareSize
import com.example.ui.ds.SonareSpace
import com.example.ui.ds.sonareGlow
import com.example.ui.ds.daylightSerif

/**
 * Settings and dialog kit (premium pass, 11 Dec 2026). One lit surface per topic: a tonal Surface1
 * panel with a top-lit rim and a faint violet wash at the top edge, a serif title and an optional
 * one-line explanation, then the controls. No accent bar and no inner box: the panel is the only
 * surface. Violet only (Palette B); [accent] is kept so call sites compile, it no longer tints
 * anything (teal, green and rose were retired with the accent themes).
 */
@Composable
@Suppress("UNUSED_PARAMETER")
internal fun SettingsGroup(
    title: String,
    accent: SkillAccent,
    modifier: Modifier = Modifier,
    subtitle: String? = null,
    content: @Composable ColumnScope.() -> Unit
) {
    Column(
        modifier = modifier.fillMaxWidth()
            .clip(SonareRadius.CardShape)
            .background(SonareColor.Surface1)
            .sonareGlow(alpha = 0.12f, radiusFraction = 1.1f)
            .border(1.dp, SonareCinema.rimBrush(), SonareRadius.CardShape)
            .padding(horizontal = SonareSpace.lg, vertical = SonareSpace.lg),
        verticalArrangement = Arrangement.spacedBy(SonareSpace.md)
    ) {
        Column(verticalArrangement = Arrangement.spacedBy(SonareSpace.xs)) {
            Text(
                title,
                style = daylightSerif(24.sp),
                color = SonareColor.TextPrimary,
                modifier = Modifier.semantics { heading() }
            )
            if (subtitle != null) {
                Text(subtitle, style = DaylightLabel.copy(letterSpacing = 0.sp, fontWeight = FontWeight.Normal, fontSize = 14.sp, lineHeight = 20.sp), color = SonareColor.TextSecondary)
            }
        }
        content()
    }
}

/** Text-field colours for settings: Surface2 fill, violet focus ring, primary text (all pairs 4.5:1 or better on Surface1 to 3). */
@Composable
@Suppress("UNUSED_PARAMETER")
internal fun settingsFieldColors(accent: SkillAccent = SkillAccent.Schreiben) = OutlinedTextFieldDefaults.colors(
    focusedTextColor = SonareColor.TextPrimary,
    unfocusedTextColor = SonareColor.TextPrimary,
    focusedBorderColor = SonareColor.Accent,
    unfocusedBorderColor = SonareColor.TextTertiary,
    focusedLabelColor = SonareColor.AccentText,
    unfocusedLabelColor = SonareColor.TextSecondary,
    cursorColor = SonareColor.Accent,
    focusedContainerColor = SonareColor.Surface2,
    unfocusedContainerColor = SonareColor.Surface2
)

/**
 * Profil hub row (5 Dec 2026, worker 3; UNCOMPILED): glass row with a gradient badge (initial in
 * serif), serif title, one factual sub-line and a trailing slot. Replaces the plain section
 * headers so the screen below the masthead has structure. The row itself is the button.
 */
@Composable
@Suppress("UNUSED_PARAMETER")
internal fun ProfileHubRow(
    title: String,
    subtitle: String,
    accent: SkillAccent,
    tag: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    sectionExpanded: Boolean? = null,
    trailing: @Composable () -> Unit = {}
) {
    val showMotion = com.example.ui.ds.LocalSonareReveal.current && !com.example.ui.theme.renderAnimationsStatic
    val hinge by androidx.compose.animation.core.animateFloatAsState(
        if (sectionExpanded == true) 1f else 0f,
        animationSpec = androidx.compose.animation.core.tween(if (showMotion) 320 else 0,
            easing = com.example.ui.ds.SonareMotion.EaseEnter), label = "profile_archive_hinge"
    )
    val liveSection = if (sectionExpanded == null) Modifier else Modifier
        .drawBehind {
            drawDeskPlanes(hinge, com.example.ui.ds.SonareColor.AccentText.copy(alpha = .58f), SonareColor.Surface1)
        }
        .semantics { stateDescription = if (sectionExpanded) "Geöffnet" else "Geschlossen" }
    Row(
        modifier = modifier
            .fillMaxWidth()
            .heightIn(min = SonareSize.rowMin)
            .clip(SonareRadius.CardShape)
            .background(SonareColor.Surface1)
            .then(liveSection)
            .border(1.dp, SonareCinema.rimBrush(), SonareRadius.CardShape)
            .pressScale(onClick)
            .testTag(tag)
            .padding(horizontal = SonareSpace.lg, vertical = SonareSpace.md),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(SonareSpace.lg)
    ) {
        Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
            Text(
                title,
                style = daylightSerif(22.sp),
                color = SonareColor.TextPrimary,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
            Text(
                subtitle,
                style = DaylightLabel.copy(letterSpacing = 0.sp, fontWeight = FontWeight.Normal, fontSize = 14.sp, lineHeight = 20.sp),
                color = SonareColor.TextSecondary,
                maxLines = 2,
                overflow = TextOverflow.Ellipsis
            )
        }
        trailing()
    }
}
