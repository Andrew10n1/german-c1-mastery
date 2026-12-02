package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.RowScope
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.LocalContentColor
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawWithCache
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.ui.ds.DaylightColors
import com.example.ui.ds.DaylightGrain
import com.example.ui.ds.DaylightLabel
import com.example.ui.ds.DsSpace
import com.example.ui.ds.daylightHero
import com.example.ui.theme.LocalVibePalette

/*
 * "Tageslicht" chrome for Profil / Einstellungen (2 Dec 2026, Instinct; UNCOMPILED, not
 * emulator-verified). The shared Ds* widgets read LocalVibePalette, so this page re-provides
 * the palette with Night/Ivory tokens: every nested Ds widget (buttons, pills, fields)
 * follows without editing the design-system files.
 */

/** Re-provides the palette and content colour with Night/Ivory tokens for everything inside. */
@Composable
internal fun DaylightNightScope(content: @Composable () -> Unit) {
    val base = LocalVibePalette.current
    val night = base.copy(
        isDark = true,
        canvasBg = DaylightColors.Night,
        cardSurface = DaylightColors.Night.copy(alpha = 0.38f),
        elevatedSurface = Color.White.copy(alpha = 0.08f),
        borderStroke = Color.White.copy(alpha = 0.28f),
        textPrimary = DaylightColors.Ivory,
        textSecondary = DaylightColors.Ivory.copy(alpha = 0.72f),
        primaryAccent = DaylightColors.Ivory.copy(alpha = 0.9f),
        onPrimaryAccent = DaylightColors.Ink,
        goldAccent = DaylightColors.Ivory.copy(alpha = 0.9f)
    )
    CompositionLocalProvider(
        LocalVibePalette provides night,
        LocalContentColor provides DaylightColors.Ivory,
        content = content
    )
}

/** Night page, ivory text, grain; first child may bleed full width (see [DaylightProfileHeader]). */
@Composable
internal fun DaylightProfilePage(modifier: Modifier = Modifier, content: @Composable ColumnScope.() -> Unit) {
    DaylightNightScope {
        Box(modifier = modifier.fillMaxSize().background(DaylightColors.Night)) {
            Column(modifier = Modifier.fillMaxSize().verticalScroll(rememberScrollState())) {
                Column(
                    modifier = Modifier
                        .widthIn(max = 620.dp)
                        .fillMaxWidth()
                        .padding(horizontal = 18.dp)
                        .padding(bottom = 120.dp),
                    verticalArrangement = Arrangement.spacedBy(DsSpace.sectionGap),
                    content = content
                )
            }
            DaylightGrain(modifier = Modifier.matchParentSize())
        }
    }
}

/** Compact (190dp) masthead: navy-plum gradient, caps kicker, Bodoni title, caps subtitle. */
@Composable
internal fun DaylightProfileHeader(
    kicker: String,
    title: String,
    subtitle: String?,
    trailing: (@Composable () -> Unit)? = null,
    bleed: androidx.compose.ui.unit.Dp = 18.dp,
    subtitleCaps: Boolean = true
) {
    val ivory = DaylightColors.Ivory
    val heroSize = with(LocalDensity.current) { 56.dp.toSp() }
    Box(
        modifier = Modifier
            .bleedWidth(bleed)
            .height(190.dp)
            .background(DaylightColors.Night)
            .drawWithCache {
                val linear = Brush.verticalGradient(
                    0f to Color(0xFF14123A), 0.6f to Color(0xFF2A1840), 1f to Color(0xFF0A0814)
                )
                val glow = Brush.radialGradient(
                    colors = listOf(Color(0xFF8A3E7A).copy(alpha = 0.55f), Color.Transparent),
                    center = Offset(size.width, 0f),
                    radius = 900f
                )
                onDrawBehind { drawRect(linear); drawRect(glow) }
            }
    ) {
        Text(
            text = kicker.uppercase(),
            style = DaylightLabel,
            color = ivory.copy(alpha = 0.85f),
            maxLines = 1,
            modifier = Modifier.align(Alignment.TopStart).padding(start = 24.dp, top = 54.dp)
        )
        if (trailing != null) {
            Box(modifier = Modifier.align(Alignment.TopEnd).padding(end = 24.dp, top = 44.dp)) { trailing() }
        }
        Column(
            modifier = Modifier.align(Alignment.BottomStart).padding(start = 22.dp, end = 22.dp, bottom = 14.dp),
            verticalArrangement = Arrangement.spacedBy(4.dp)
        ) {
            Text(
                text = title,
                style = daylightHero(heroSize),
                color = ivory,
                maxLines = 1,
                softWrap = false,
                modifier = Modifier.semantics { heading() }
            )
            if (subtitle != null) {
                Text(
                    text = if (subtitleCaps) subtitle.uppercase() else subtitle,
                    style = if (subtitleCaps) DaylightLabel else com.example.ui.ds.daylightSerif(20.sp, italic = true),
                    color = ivory.copy(alpha = 0.8f),
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
        }
    }
}

/** Glass card: Night 38% tint, 1dp white 28% border, 26dp radius (flat; no haze source on this page). */
@Composable
internal fun DaylightCard(
    modifier: Modifier = Modifier,
    onClick: (() -> Unit)? = null,
    content: @Composable ColumnScope.() -> Unit
) {
    val shape = RoundedCornerShape(26.dp)
    Column(
        modifier = modifier
            .fillMaxWidth()
            .clip(shape)
            .background(DaylightColors.Night.copy(alpha = 0.38f))
            .border(BorderStroke(1.dp, Color.White.copy(alpha = 0.28f)), shape)
            .then(if (onClick != null) Modifier.clickable(role = Role.Button, onClick = onClick) else Modifier)
            .padding(DsSpace.lg),
        verticalArrangement = Arrangement.spacedBy(DsSpace.sm),
        content = content
    )
}

/** Caps label section header with a hairline running to the trailing slot. */
@Composable
internal fun DaylightSectionHeader(
    title: String,
    modifier: Modifier = Modifier,
    trailing: (@Composable RowScope.() -> Unit)? = null
) {
    Row(modifier = modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
        Text(
            text = title.uppercase(),
            style = DaylightLabel,
            color = DaylightColors.Ivory.copy(alpha = 0.85f),
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
            modifier = Modifier.semantics { heading() }
        )
        Spacer(Modifier.width(DsSpace.md))
        Box(Modifier.weight(1f).height(1.dp).background(Color.White.copy(alpha = 0.18f)))
        trailing?.invoke(this)
    }
}
