package com.example.ui.ds

import androidx.compose.animation.animateColorAsState
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.selection.selectableGroup
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.foundation.border
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp

/**
 * Immersive menus (dialogs live in worker 4's ImmersiveDialogs.kt) (4 Dec 2026, redesign worker 2; UNCOMPILED). Replaces the
 * outlined text field and the pill menu in hub screens. Filled glass only, no outlines.
 */

// Reference spec 1/5 tokens (5 Dec 2026, worker 2).
private val SpecViolet = SonareColor.Accent // alias of Sonare tokens v1 (identical value)
private val SpecSurface1 = SonareColor.Surface1
private val SpecSurface2 = Color(0xFF161C33)

/** Selectable chip, 48dp touch height. Selected = violet 16% fill with violet text; idle = Surface 2. Selected = white with ink text; idle = glass with white text. */
@Composable
fun GlassChoiceChip(label: String, selected: Boolean, onClick: () -> Unit, modifier: Modifier = Modifier, tag: String? = null) {
    val bg by animateColorAsState(if (selected) SpecViolet.copy(alpha = 0.16f) else SpecSurface2, label = "chip_bg")
    Box(
        modifier.heightIn(min = 48.dp).clip(RoundedCornerShape(24.dp)).background(bg)
            .selectable(selected = selected, role = Role.RadioButton, onClick = onClick)
            .then(if (tag != null) Modifier.testTag(tag) else Modifier)
            .padding(horizontal = 18.dp),
        contentAlignment = Alignment.Center,
    ) {
        Text(label, style = DaylightLabel.copy(letterSpacing = 0.sp, fontSize = 14.sp, fontWeight = FontWeight.Medium), color = if (selected) SpecViolet else Color.White, maxLines = 1)
    }
}

/** Segmented menu: glass track, white selected segment. Tags: `${tagPrefix}_$index`, as SegmentedPillMenu. */
@Composable
fun GlassSegmentedMenu(options: List<String>, selectedIndex: Int, onSelect: (Int) -> Unit, modifier: Modifier = Modifier, tagPrefix: String = "segmented_tab") {
    // Tabs share the width when each gets at least 80dp; otherwise the row scrolls and every label keeps its full width.
    androidx.compose.foundation.layout.BoxWithConstraints(
        modifier.fillMaxWidth().clip(RoundedCornerShape(28.dp)).background(SpecSurface1).padding(4.dp),
    ) {
        val perTab = maxWidth / options.size.coerceAtLeast(1)
        val scrolling = perTab < 62.dp || androidx.compose.ui.platform.LocalDensity.current.fontScale > 1.20f
        val labelSize = if (perTab < 80.dp) 12.sp else 13.sp
        Row(
            (if (scrolling) Modifier.horizontalScroll(androidx.compose.foundation.rememberScrollState()) else Modifier.fillMaxWidth()).selectableGroup(),
            horizontalArrangement = Arrangement.spacedBy(4.dp),
        ) {
            options.forEachIndexed { i, label ->
                val on = i == selectedIndex
                Box(
                    (if (scrolling) Modifier else Modifier.weight(1f)).heightIn(min = 48.dp).clip(RoundedCornerShape(24.dp))
                        .background(if (on) SpecSurface2 else Color.Transparent)
                        .selectable(selected = on, role = Role.Tab, onClick = { onSelect(i) })
                        .testTag("${tagPrefix}_$i"),
                    contentAlignment = Alignment.Center,
                ) {
                    Text(
                        label,
                        style = DaylightLabel.copy(letterSpacing = 0.sp, fontSize = labelSize, fontWeight = FontWeight.Medium, textAlign = TextAlign.Center),
                        color = if (on) Color.White else Color.White.copy(alpha = 0.64f),
                        maxLines = 1,
                        softWrap = false,
                        modifier = Modifier.padding(horizontal = if (scrolling) 18.dp else 2.dp),
                    )
                }
            }
        }
    }
}

/** Filled glass text field with a placeholder; no outline. */
@Composable
fun GlassTextField(value: String, onValueChange: (String) -> Unit, placeholder: String, modifier: Modifier = Modifier, maxLines: Int = 3, tag: String? = null) {
    Box(modifier.fillMaxWidth().clip(RoundedCornerShape(12.dp)).background(SpecSurface2).padding(horizontal = 16.dp, vertical = 14.dp)) {
        if (value.isEmpty()) Text(placeholder, style = TextStyle(fontSize = 16.sp), color = Color.White.copy(alpha = 0.7f))
        BasicTextField(
            value = value, onValueChange = onValueChange, maxLines = maxLines,
            textStyle = TextStyle(fontSize = 16.sp, lineHeight = 22.sp, color = Color.White),
            cursorBrush = SolidColor(Color.White),
            modifier = Modifier.fillMaxWidth().then(if (tag != null) Modifier.testTag(tag) else Modifier),
        )
    }
}

/** Settings-style list row: glass bar with a title, optional one-line value and a trailing slot. No card in a card. */
@Composable
fun GlassListRow(title: String, onClick: () -> Unit, tag: String, modifier: Modifier = Modifier, value: String? = null, trailing: (@Composable () -> Unit)? = null) {
    Row(
        modifier.fillMaxWidth().heightIn(min = 64.dp).clip(RoundedCornerShape(16.dp))
            .background(Brush.verticalGradient(listOf(Color(0xFF0B1020).copy(alpha = 0.74f), Color(0xFF0B1020).copy(alpha = 0.64f))))
            .pressScale(onClick).testTag(tag).padding(horizontal = 18.dp, vertical = 12.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
            Text(title, style = TextStyle(fontSize = 17.sp, fontWeight = FontWeight.SemiBold), color = Color.White)
            if (value != null) Text(value, style = TextStyle(fontSize = 14.sp, lineHeight = 19.sp), color = Color.White.copy(alpha = 0.78f), maxLines = 2)
        }
        if (trailing != null) { Spacer(Modifier.width(12.dp)); trailing() }
    }
}

/** True while inside a [GlassPanel]; a nested panel draws no surface of its own (no card in a card). */
val LocalInsideGlass = androidx.compose.runtime.staticCompositionLocalOf { false }

/**
 * Glass panel. Since 10 Dec 2026 (design-system consolidation) an alias of [SonareCard]: same
 * parameters as DsCard so call sites are unchanged. [surfaceColors] is accepted for source
 * compatibility and ignored. Nested inside another GlassPanel it renders only its padded content
 * (no card in a card).
 */
@Composable
fun GlassPanel(
    modifier: Modifier = Modifier,
    onClick: (() -> Unit)? = null,
    contentPadding: androidx.compose.ui.unit.Dp = 16.dp,
    @Suppress("UNUSED_PARAMETER") surfaceColors: List<Color>? = null,
    content: @Composable androidx.compose.foundation.layout.ColumnScope.() -> Unit,
) {
    val nested = LocalInsideGlass.current
    androidx.compose.runtime.CompositionLocalProvider(LocalInsideGlass provides true) {
        if (nested) {
            Column(
                modifier.fillMaxWidth().then(if (onClick != null) Modifier.pressScale(onClick) else Modifier),
                verticalArrangement = Arrangement.spacedBy(12.dp),
                content = content,
            )
        } else {
            SonareCard(modifier = modifier.fillMaxWidth(), onClick = onClick, contentPadding = contentPadding) {
                Column(verticalArrangement = Arrangement.spacedBy(12.dp), content = content)
            }
        }
    }
}
