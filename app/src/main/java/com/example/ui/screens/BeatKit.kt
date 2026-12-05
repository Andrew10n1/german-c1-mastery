package com.example.ui.screens

import androidx.compose.foundation.background
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.geometry.Offset
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.disabled
import androidx.compose.ui.semantics.role
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.ui.ds.DsMood
import com.example.ui.ds.DsSpace
import com.example.ui.ds.Immersive
import com.example.ui.ds.SkillAccent
import com.example.ui.ds.pressScale
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.automirrored.rounded.ArrowForward
import com.example.ui.icons.AppIcon

/**
 * Immersive drop-ins for the session beat screens (4 Dec 2026, redesign worker 1, UNCOMPILED).
 * Same parameter names as the old DsGlowButton / DaylightPrimaryButton / DsGhostAction / DsCard /
 * DaylightCard, so call sites only change the function name. No outlines anywhere:
 * primary = solid white pill, secondary = glass pill, panel = flat glass.
 */
private val BeatAccent = SkillAccent.Pruefung

@Composable
internal fun BeatPrimary(
    text: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    mood: DsMood = DsMood.PRIMARY,
    icon: AppIcon? = null,
    enabled: Boolean = true,
    testTag: String? = null,
) {
    com.example.ui.ds.AppButton(
        text, onClick, modifier, com.example.ui.ds.AppButtonStyle.Primary,
        trailingIcon = Icons.AutoMirrored.Rounded.ArrowForward,
        enabled = enabled, tag = testTag
    )
}

@Composable
internal fun BeatGhost(
    text: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    testTag: String? = null,
    background: Color? = null,
) {
    val label = text.trim()
    when {
        label.contains("Überspringen") -> com.example.ui.ds.AppButton(label, onClick, modifier, com.example.ui.ds.AppButtonStyle.Tertiary, tag = testTag)
        label.startsWith("Zurück") -> com.example.ui.ds.AppButton(
            label, onClick, modifier, com.example.ui.ds.AppButtonStyle.Secondary,
            icon = Icons.AutoMirrored.Rounded.ArrowBack, tag = testTag
        )
        else -> com.example.ui.ds.AppButton(label, onClick, modifier, com.example.ui.ds.AppButtonStyle.Secondary, tag = testTag)
    }
}

/** Flat glass panel. One level only. */
@Composable
internal fun BeatPanel(
    modifier: Modifier = Modifier,
    onClick: (() -> Unit)? = null,
    contentPadding: Dp = DsSpace.lg,
    content: @Composable ColumnScope.() -> Unit,
) {
    Column(
        modifier = modifier.fillMaxWidth().clip(RoundedCornerShape(26.dp)).background(Immersive.Glass)
            .then(if (onClick != null) Modifier.clickable(role = Role.Button, onClick = onClick) else Modifier)
            .padding(contentPadding),
        verticalArrangement = Arrangement.spacedBy(DsSpace.sm),
        content = content,
    )
}


/** Self-contained quiet stage for a beat step: muted accent gradient and one soft top wash. Draws its own ground, so it also holds when no backdrop is behind it. */
internal fun Modifier.beatStage(accent: SkillAccent): Modifier = this
    .clip(RoundedCornerShape(24.dp))
    .background(Brush.verticalGradient(listOf(accent.deep.copy(alpha = 0.50f), Immersive.Ink)))
    .drawBehind {
        // Restrained: one soft top wash, no rings or orbs.
        val c = Offset(size.width * 0.5f, 0f)
        drawCircle(Brush.radialGradient(listOf(accent.bright.copy(alpha = 0.14f), Color.Transparent), center = c, radius = size.width * 0.9f), radius = size.width * 0.9f, center = c)
    }
