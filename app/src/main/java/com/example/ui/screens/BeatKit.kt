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
    Box(
        modifier.fillMaxWidth().heightIn(min = 58.dp)
            .then(if (testTag != null) Modifier.testTag(testTag) else Modifier)
            .clip(RoundedCornerShape(29.dp))
            .background(Color.White.copy(alpha = if (enabled) 1f else 0.38f))
            .semantics(mergeDescendants = true) { role = Role.Button; if (!enabled) disabled() }
            .pressScale { if (enabled) onClick() },
        contentAlignment = Alignment.Center,
    ) {
        Text(text, style = TextStyle(fontSize = 17.sp, fontWeight = FontWeight.Bold), color = BeatAccent.deep, modifier = Modifier.padding(horizontal = 20.dp))
    }
}

@Composable
internal fun BeatGhost(
    text: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    testTag: String? = null,
    background: Color? = null,
) {
    Box(
        modifier.fillMaxWidth().heightIn(min = 52.dp)
            .then(if (testTag != null) Modifier.testTag(testTag) else Modifier)
            .clip(RoundedCornerShape(26.dp))
            .background(background ?: Immersive.Glass)
            .pressScale(onClick),
        contentAlignment = Alignment.Center,
    ) {
        Text(text.trim(), style = TextStyle(fontSize = 16.sp, fontWeight = FontWeight.SemiBold), color = Color.White, modifier = Modifier.padding(horizontal = 20.dp))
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


/** Self-contained immersive stage for a beat step: accent gradient, corner glow, two faint rings. Draws its own ground, so it also holds when no backdrop is behind it. */
internal fun Modifier.beatStage(accent: SkillAccent): Modifier = this
    .clip(RoundedCornerShape(30.dp))
    .background(Brush.verticalGradient(listOf(accent.deep.copy(alpha = 0.92f), Immersive.Ink)))
    .drawBehind {
        val c = Offset(size.width * 0.92f, size.height * 0.03f)
        drawCircle(Brush.radialGradient(listOf(accent.bright.copy(alpha = 0.40f), Color.Transparent), center = c, radius = size.width * 0.8f), radius = size.width * 0.8f, center = c)
        for (i in 1..2) drawCircle(Color.White.copy(alpha = 0.06f), radius = size.width * (0.22f + i * 0.14f), center = c, style = androidx.compose.ui.graphics.drawscope.Stroke(1.5.dp.toPx()))
    }
