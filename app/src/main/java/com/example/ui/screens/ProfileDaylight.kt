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
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.LocalContentColor
import androidx.compose.material3.Text
import androidx.compose.material3.MaterialTheme
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.text
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawWithCache
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.testTag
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

/** The Night/Ivory palette every Daylight page re-provides. Use it for local `palette` reads too. */
internal fun daylightNightPalette(base: com.example.ui.theme.VibePalette): com.example.ui.theme.VibePalette = base.copy(
    isDark = true,
    canvasBg = DaylightColors.Night,
    cardSurface = com.example.ui.ds.PaletteB.CardSurface, // audit 2 (3 Dec 2026, lane I): charcoal, no white-alpha glass
    elevatedSurface = com.example.ui.ds.PaletteB.ElevatedSurface,
    borderStroke = com.example.ui.ds.PaletteB.BorderStroke,
    textPrimary = DaylightColors.Ivory,
    textSecondary = DaylightColors.Ivory.copy(alpha = 0.72f),
    primaryAccent = DaylightColors.Cream,
    onPrimaryAccent = DaylightColors.Ink,
    goldAccent = DaylightColors.Cream
)

/** Glass surface: soft shadow, Night 38% tint, white diagonal gradient 20% to 5%, 1dp white 28% border. */
internal fun Modifier.daylightGlassSurface(
    radius: androidx.compose.ui.unit.Dp = 28.dp,
    shadowElevation: androidx.compose.ui.unit.Dp = 20.dp
): Modifier {
    val shape = RoundedCornerShape(radius)
    return this
        .shadow(shadowElevation, shape, ambientColor = Color.Black, spotColor = Color.Black)
        .clip(shape)
        .background(com.example.ui.ds.PaletteB.CardSurface)
}

/** Re-provides the palette, content colour and Inter / Instrument Serif Material typography. */
@Composable
internal fun DaylightNightScope(content: @Composable () -> Unit) {
    val night = daylightNightPalette(LocalVibePalette.current)
    val t = MaterialTheme.typography
    val inter = com.example.ui.ds.InterDaylightFamily
    val serif = com.example.ui.ds.InstrumentSerifFamily
    val mapped = t.copy(
        displayLarge = t.displayLarge.copy(fontFamily = serif), displayMedium = t.displayMedium.copy(fontFamily = serif),
        displaySmall = t.displaySmall.copy(fontFamily = serif), headlineLarge = t.headlineLarge.copy(fontFamily = serif),
        headlineMedium = t.headlineMedium.copy(fontFamily = serif), headlineSmall = t.headlineSmall.copy(fontFamily = serif),
        titleLarge = t.titleLarge.copy(fontFamily = serif), titleMedium = t.titleMedium.copy(fontFamily = serif),
        titleSmall = t.titleSmall.copy(fontFamily = serif),
        bodyLarge = t.bodyLarge.copy(fontFamily = inter), bodyMedium = t.bodyMedium.copy(fontFamily = inter),
        bodySmall = t.bodySmall.copy(fontFamily = inter), labelLarge = t.labelLarge.copy(fontFamily = inter),
        labelMedium = t.labelMedium.copy(fontFamily = inter), labelSmall = t.labelSmall.copy(fontFamily = inter)
    )
    MaterialTheme(
        colorScheme = MaterialTheme.colorScheme.copy(
            primary = DaylightColors.Cream, onPrimary = DaylightColors.Ink,
            surface = DaylightColors.Night, onSurface = DaylightColors.Ivory,
            background = DaylightColors.Night, onBackground = DaylightColors.Ivory,
            secondary = DaylightColors.Cream, onSecondary = DaylightColors.Ink,
            surfaceVariant = DaylightColors.Night, onSurfaceVariant = DaylightColors.Ivory.copy(alpha = 0.72f),
            outline = Color.White.copy(alpha = 0.28f)
        ),
        shapes = MaterialTheme.shapes, typography = mapped) {
        CompositionLocalProvider(
            LocalVibePalette provides night,
            LocalContentColor provides DaylightColors.Ivory,
            content = content
        )
    }
}

/** Night page, ivory text, grain; first child may bleed full width (see [DaylightProfileHeader]). */
@Composable
internal fun DaylightProfilePage(
    modifier: Modifier = Modifier,
    topPadding: androidx.compose.ui.unit.Dp = 0.dp,
    content: @Composable ColumnScope.() -> Unit) {
    DaylightNightScope {
        Box(modifier = modifier.fillMaxSize().background(DaylightColors.Night)) {
            Column(modifier = Modifier.fillMaxSize().verticalScroll(rememberScrollState())) {
                Column(
                    modifier = Modifier
                        .widthIn(max = 620.dp)
                        .fillMaxWidth()
                        .padding(horizontal = 18.dp)
                        .padding(top = topPadding, bottom = 120.dp),
                    verticalArrangement = Arrangement.spacedBy(DsSpace.sectionGap),
                    content = content
                )
            }
            DaylightGrain(modifier = Modifier.matchParentSize())
        }
    }
}

/**
 * Compact masthead: navy-plum gradient, then ONE column (caps kicker, Bodoni title, subtitle) so the
 * kicker and title can never touch at large font scales. The title takes the largest of
 * 78/70/64/56dp that fits one line (rule lives here, nowhere else); [titleSize] pins a size.
 */
@Composable
internal fun DaylightProfileHeader(
    kicker: String,
    title: String,
    subtitle: String?,
    trailing: (@Composable () -> Unit)? = null,
    bleed: androidx.compose.ui.unit.Dp = 18.dp,
    subtitleCaps: Boolean = true,
    titleSize: androidx.compose.ui.unit.Dp? = null,
    titleMaxLines: Int = 1,
    height: androidx.compose.ui.unit.Dp = 140.dp,
    subtitleSize: androidx.compose.ui.unit.TextUnit = 20.sp,
    // 3 Dec 2026, Instinct (lane A): optional backdrop override so the coach debrief
    // can sit on Lane J's flat charcoal; defaults keep the plum masthead everywhere else.
    gradientColors: List<Color> = listOf(com.example.ui.ds.PaletteB.BgBase, com.example.ui.ds.PaletteB.BgMid, com.example.ui.ds.PaletteB.BgBase),
    glowColor: Color = com.example.ui.ds.PaletteB.BgTop,
    contentTopPadding: androidx.compose.ui.unit.Dp = 54.dp,
    photo: Int? = null,
    photoFocusY: Float = 0.5f
) {
    val ivory = DaylightColors.Ivory
    val density = LocalDensity.current
    val measurer = androidx.compose.ui.text.rememberTextMeasurer()
    androidx.compose.foundation.layout.BoxWithConstraints(
        modifier = Modifier
            .bleedWidth(bleed)
            .heightIn(min = height)
            .background(DaylightColors.Night)
            .drawWithCache {
                val linear = Brush.verticalGradient(
                    0f to com.example.ui.ds.PaletteB.BgTop, 0.6f to com.example.ui.ds.PaletteB.BgMid, 1f to com.example.ui.ds.PaletteB.BgBase
                )
                val glow = Brush.radialGradient(
                    colors = listOf(com.example.ui.ds.PaletteB.AccentViolet.copy(alpha = 0.28f), Color.Transparent),
                    center = Offset(size.width, 0f),
                    radius = 900f
                )
                onDrawBehind { drawRect(linear); drawRect(glow) }
            }
    ) {
        if (photo != null) MastheadPhoto(photo, photoFocusY, Modifier.matchParentSize())
        val availablePx = with(density) { (maxWidth - 44.dp).roundToPx() }
        val sizes = listOf(78.dp, 70.dp, 64.dp, 56.dp)
        val fitted = remember(title, availablePx, titleSize) {
            titleSize ?: sizes.firstOrNull { candidate ->
                measurer.measure(
                    text = title,
                    style = daylightHero(with(density) { candidate.toSp() }),
                    maxLines = 1,
                    softWrap = false
                ).size.width <= availablePx
            }
        }
        // If even 56dp does not fit on one line, wrap to two lines at 56dp.
        val effectiveMaxLines = if (fitted == null) 2 else titleMaxLines
        val fittedSize = fitted ?: 56.dp
        val heroSize = with(density) { fittedSize.toSp() }
        if (trailing != null) {
            Box(modifier = Modifier.align(Alignment.TopEnd).padding(end = 24.dp, top = 54.dp)) { trailing() }
        }
        Column(
            modifier = Modifier
                .align(Alignment.TopStart)
                .fillMaxWidth()
                .padding(start = 22.dp, end = 22.dp, top = contentTopPadding, bottom = 18.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Text(
                text = kicker.uppercase(),
                style = DaylightLabel,
                color = ivory.copy(alpha = 0.85f),
                maxLines = 1,
                modifier = Modifier.padding(start = 2.dp)
            )
            Text(
                text = title,
                style = daylightHero(heroSize),
                color = ivory,
                maxLines = effectiveMaxLines,
                softWrap = effectiveMaxLines > 1,
                modifier = Modifier.semantics { heading() }
            )
            if (subtitle != null) {
                Text(
                    text = if (subtitleCaps) subtitle.uppercase() else subtitle,
                    style = if (subtitleCaps) DaylightLabel else com.example.ui.ds.daylightSerif(subtitleSize, italic = true),
                    color = ivory.copy(alpha = 0.8f),
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
        }
    }
}

/**
 * Photo layer for mastheads (3 Dec 2026, Instinct; UNCOMPILED): DaylightPlaces photo, navy
 * (PaletteB) scrim that deepens to the canvas colour at the bottom so it fades into the content.
 */
@Composable
internal fun MastheadPhoto(photo: Int, focusY: Float, modifier: Modifier = Modifier, scrimTop: Float = 0.35f, scrimMid: Float = 0.45f, washAlpha: Float = 1f, brightness: Float = 0.95f) {
    val b = com.example.ui.ds.PaletteB
    androidx.compose.foundation.layout.Box(modifier = modifier) {
        com.example.ui.ds.DaylightPhoto(
            imageRes = photo,
            focusY = focusY,
            wash = listOf(0f to b.BgMid.copy(alpha = washAlpha), 1f to b.BgTop.copy(alpha = washAlpha)),
            brightness = brightness,
            scrim = listOf(
                0f to b.BgBase.copy(alpha = scrimTop),
                0.55f to b.BgMid.copy(alpha = scrimMid),
                1f to b.BgBase
            ),
            modifier = Modifier.matchParentSize()
        )
    }
}

/** Glass card: Night 38% tint, 1dp white 28% border, 26dp radius (flat; no haze source on this page). */
@Composable
internal fun DaylightCard(
    modifier: Modifier = Modifier,
    onClick: (() -> Unit)? = null,
    contentPadding: androidx.compose.ui.unit.Dp = DsSpace.lg,
    content: @Composable ColumnScope.() -> Unit
) {
    Column(
        modifier = modifier
            .fillMaxWidth()
            .daylightGlassSurface(28.dp)
            .then(if (onClick != null) Modifier.clickable(role = Role.Button, onClick = onClick) else Modifier)
            .padding(contentPadding),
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
            maxLines = 2,
            overflow = TextOverflow.Ellipsis,
            modifier = Modifier.clearAndSetSemantics { text = AnnotatedString(title); heading() }
        )
        Spacer(Modifier.width(DsSpace.md))
        Box(Modifier.weight(1f).height(1.dp).background(Color.White.copy(alpha = 0.18f)))
        trailing?.invoke(this)
    }
}

/**
 * 3 Dec 2026 (Instinct, lane L): A/B render seam for the day-mode button decision.
 * Null in production. The lane-L shot test installs a DsButton-family renderer to
 * produce variant B on the real screen. REMOVE once the owner picks a look.
 */
internal var daylightPrimaryButtonABRenderer: (@Composable (text: String, onClick: () -> Unit, modifier: Modifier, enabled: Boolean, testTag: String?) -> Unit)? = null

/**
 * Tageslicht primary button: Cream pill, Ink Inter Bold 16sp, 56dp.
 * Drop-in for DsGlowButton in Night screens; [mood] and [icon] are accepted
 * for call-site compatibility and ignored (one accent: Cream).
 */
@Composable
internal fun DaylightPrimaryButton(
    text: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    mood: com.example.ui.ds.DsMood = com.example.ui.ds.DsMood.PRIMARY,
    icon: com.example.ui.icons.AppIcon? = null,
    enabled: Boolean = true,
    testTag: String? = null
) {
    val ab = daylightPrimaryButtonABRenderer
    if (ab != null) {
        ab(text, onClick, modifier, enabled, testTag)
        return
    }
    // Lane J (3 Dec 2026 Berlin, Instinct): inside the flat session the primary button is ember on charcoal.
    val flat = com.example.ui.ds.LocalFlatCards.current
    Box(
        modifier = modifier
            .fillMaxWidth()
            .height(56.dp)
            .then(if (testTag != null) Modifier.testTag(testTag) else Modifier)
            .clip(RoundedCornerShape(28.dp))
            .background((if (flat) DaylightColors.Ember else DaylightColors.Cream).copy(alpha = if (enabled) 1f else 0.4f))
            .then(if (flat) Modifier else Modifier.border(1.dp, DaylightColors.Ink.copy(alpha = 0.25f), RoundedCornerShape(28.dp)))
            .clickable(enabled = enabled, role = Role.Button, onClick = onClick),
        contentAlignment = Alignment.Center
    ) {
        Text(
            text,
            style = androidx.compose.ui.text.TextStyle(
                fontWeight = androidx.compose.ui.text.font.FontWeight.Bold,
                fontSize = 16.sp
            ),
            color = if (flat) DaylightColors.Charcoal else DaylightColors.Ink
        )
    }
}
