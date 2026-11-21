package com.example.ui.ds

import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.RowScope
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.TextUnit
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.ui.components.ThemeIcon
import com.example.ui.icons.AppIcon
import com.example.ui.theme.AmbientVibeBackdrop
import com.example.ui.theme.AppVibeTheme
import com.example.ui.theme.LocalVibePalette
import com.example.ui.theme.JetBrainsMonoFamily
import com.example.ui.theme.LuxuryGlassSurface
import com.example.ui.theme.PlusJakartaSansFamily
import com.example.ui.theme.MonoTelemetryStyle
import com.example.ui.theme.SpaceGroteskFamily
import com.example.ui.theme.VibePalette
import com.example.ui.theme.contentColorOnAccent
import com.example.ui.theme.tactilePressScale

/**
 * German C1 Mastery design system ("Nachtfahrt" direction).
 *
 * One brain for the whole app: every component reads [LocalVibePalette] and
 * [MaterialTheme.shapes], so Porsche 911 / AMG / EQ / BVB keep their own
 * colors, radii and icon sets while sharing layout, motion and depth rules.
 * Screens compose these primitives; they do not invent local styling.
 *
 * Differentiation contract (from second user review): switching theme changes
 * shape, type, iconography and canvas mood - never just palette. Personality
 * tokens live in [DsPersonality]; review a screen by flipping themes, not by
 * reading colors.
 *
 * Density principle (from first user review): glanceable over exhaustive.
 * One focal hero per screen, 1-2 lines max per text block (truncate with
 * ellipsis, never paragraphs), compact cards, tight vertical rhythm. Detail
 * belongs behind taps, not on the first screen.
 *
 * Reference implementation: DailyPlanNavigatorScreen (Tagesplan).
 */

// ---------------------------------------------------------------------------
// Tokens
// ---------------------------------------------------------------------------

object DsSpace {
    val xs = 4.dp
    val sm = 8.dp
    val md = 12.dp
    val lg = 16.dp
    val xl = 20.dp
    val xxl = 24.dp
    val xxxl = 32.dp
    /** Standard horizontal screen padding. */
    val screenX = 18.dp
    /** Standard vertical rhythm between sections. */
    val sectionGap = 22.dp
    /** Gap between cards inside a section. */
    val cardGap = 10.dp
}

/** Semantic accent roles. Resolve against the active vibe palette. */
enum class DsMood { PRIMARY, SECONDARY, GOLD, SUCCESS, DANGER, NEUTRAL }

fun VibePalette.accentFor(mood: DsMood): Color = when (mood) {
    DsMood.PRIMARY -> primaryAccent
    DsMood.SECONDARY -> secondaryAccent
    DsMood.GOLD -> goldAccent
    DsMood.SUCCESS -> tertiaryAccent
    DsMood.DANGER -> warningRed
    DsMood.NEUTRAL -> textSecondary
}

/** The signature two-stop accent gradient of the active theme (buttons, rings, hero glows). */
@Composable
fun dsAccentBrush(mood: DsMood = DsMood.PRIMARY): Brush {
    val palette = LocalVibePalette.current
    val accent = palette.accentFor(mood)
    return Brush.horizontalGradient(
        listOf(accent, palette.heroSecondaryAccent)
    )
}

// ---------------------------------------------------------------------------
// Per-theme personality (what makes a theme a different product, not a paint job)
// ---------------------------------------------------------------------------

/**
 * Canvas decoration drawn behind every DsScreen. Subtle, monochromatic,
 * derived from the active palette; the motif is the theme's fingerprint.
 */
enum class DsCanvasMotif { NONE, TACH_ARC, CARBON_WEAVE, GLOW_GRID, PITCH_STRIPE }

/**
 * Per-theme personality tokens: typography, canvas motif and glow strength.
 * Colors, radii and icons already vary per theme via [VibePalette]; this is the
 * remaining layer that made themes read as "same screen, different color".
 * Contract: switching theme must change shape, type, iconography and canvas
 * mood - never just palette.
 */
data class DsPersonality(
    val displayFont: FontFamily,
    val numericFont: FontFamily,
    val labelFont: FontFamily,
    val displayWeight: FontWeight,
    val displayTracking: TextUnit,
    val labelTracking: TextUnit,
    val motif: DsCanvasMotif,
    /** Ambient/hero glow strength, 0 = hard-edged (AMG), higher = airer (EQ). */
    val glowStrength: Float
)

fun personalityForVibe(theme: AppVibeTheme): DsPersonality = when (theme) {
    // Precision instrument: stopwatch numerals, tight tracked mono labels,
    // tachometer arc on the canvas, restrained glow.
    AppVibeTheme.PORSCHE_911 -> DsPersonality(
        displayFont = SpaceGroteskFamily,
        numericFont = JetBrainsMonoFamily,
        labelFont = JetBrainsMonoFamily,
        displayWeight = FontWeight.SemiBold,
        displayTracking = (-0.5).sp,
        labelTracking = 2.4.sp,
        motif = DsCanvasMotif.TACH_ARC,
        glowStrength = 0.10f
    )
    // Aggressive: heaviest type, tightest tracking, carbon weave, hard shadows.
    AppVibeTheme.AMG_RED -> DsPersonality(
        displayFont = SpaceGroteskFamily,
        numericFont = JetBrainsMonoFamily,
        labelFont = SpaceGroteskFamily,
        displayWeight = FontWeight.Bold,
        displayTracking = (-1.0).sp,
        labelTracking = 2.8.sp,
        motif = DsCanvasMotif.CARBON_WEAVE,
        glowStrength = 0.05f
    )
    // Future: thin airy type, wide tracking, glassy glow, fine grid.
    AppVibeTheme.MERCEDES_EQ_CYAN -> DsPersonality(
        displayFont = PlusJakartaSansFamily,
        numericFont = PlusJakartaSansFamily,
        labelFont = PlusJakartaSansFamily,
        displayWeight = FontWeight.Normal,
        displayTracking = 0.4.sp,
        labelTracking = 3.2.sp,
        motif = DsCanvasMotif.GLOW_GRID,
        glowStrength = 0.24f
    )
    // Fan energy: loud heavy type, pitch stripes, strong warm glow.
    AppVibeTheme.BVB_DORTMUND -> DsPersonality(
        displayFont = SpaceGroteskFamily,
        numericFont = SpaceGroteskFamily,
        labelFont = SpaceGroteskFamily,
        displayWeight = FontWeight.Bold,
        displayTracking = 0.sp,
        labelTracking = 1.2.sp,
        motif = DsCanvasMotif.PITCH_STRIPE,
        glowStrength = 0.16f
    )
}

/** Personality of the active theme. */
@Composable
fun dsPersonality(): DsPersonality = personalityForVibe(LocalVibePalette.current.theme)

/** Small-caps kicker style used above titles and section headers. */
val DsKickerStyle: TextStyle
    @Composable get() = dsPersonality().let { p ->
        MaterialTheme.typography.labelSmall.copy(
            fontFamily = p.labelFont,
            fontWeight = FontWeight.Bold,
            letterSpacing = p.labelTracking
        )
    }

// ---------------------------------------------------------------------------
// Scaffolding
// ---------------------------------------------------------------------------

/** Draws the active theme's canvas motif behind screen content (see [DsCanvasMotif]). */
@Composable
private fun BoxScope.DsCanvasMotifLayer() {
    val palette = LocalVibePalette.current
    val personality = dsPersonality()
    if (personality.motif == DsCanvasMotif.NONE) return
    val motifColor = palette.accentFor(DsMood.PRIMARY)
    Canvas(modifier = Modifier.matchParentSize()) {
        val w = size.width
        val h = size.height
        when (personality.motif) {
            DsCanvasMotif.TACH_ARC -> {
                // Tachometer arc + tick marks sweeping the top edge.
                val stroke = Stroke(width = 1.5.dp.toPx())
                val base = motifColor.copy(alpha = 0.10f)
                drawArc(
                    color = base,
                    startAngle = 180f,
                    sweepAngle = 120f,
                    useCenter = false,
                    topLeft = Offset(w * 0.18f, -h * 0.10f),
                    size = androidx.compose.ui.geometry.Size(w * 0.9f, h * 0.34f),
                    style = stroke
                )
                for (i in 0..9) {
                    val angle = Math.toRadians(180.0 + i * 12.0)
                    val cx = w * 0.63f
                    val cy = h * 0.07f
                    val r1 = h * 0.155f
                    val r2 = h * 0.175f
                    drawLine(
                        color = base,
                        start = Offset((cx + r1 * kotlin.math.cos(angle)).toFloat(), (cy + r1 * kotlin.math.sin(angle)).toFloat()),
                        end = Offset((cx + r2 * kotlin.math.cos(angle)).toFloat(), (cy + r2 * kotlin.math.sin(angle)).toFloat()),
                        strokeWidth = 1.dp.toPx()
                    )
                }
            }
            DsCanvasMotif.CARBON_WEAVE -> {
                // Diagonal crosshatch, carbon-fiber weave.
                val carbon = palette.textPrimary.copy(alpha = 0.028f)
                val step = 28.dp.toPx()
                var x = -h
                while (x < w) {
                    drawLine(carbon, Offset(x, 0f), Offset(x + h, h), strokeWidth = 1.dp.toPx())
                    drawLine(carbon, Offset(x + h, 0f), Offset(x, h), strokeWidth = 1.dp.toPx())
                    x += step
                }
            }
            DsCanvasMotif.GLOW_GRID -> {
                // Fine airy grid.
                val grid = motifColor.copy(alpha = 0.06f)
                val step = 56.dp.toPx()
                var x = 0f
                while (x < w) {
                    drawLine(grid, Offset(x, 0f), Offset(x, h), strokeWidth = 0.5.dp.toPx())
                    x += step
                }
                var y = 0f
                while (y < h) {
                    drawLine(grid, Offset(0f, y), Offset(w, y), strokeWidth = 0.5.dp.toPx())
                    y += step
                }
            }
            DsCanvasMotif.PITCH_STRIPE -> {
                // Alternating vertical pitch stripes.
                val stripe = motifColor.copy(alpha = 0.05f)
                val stripeW = 72.dp.toPx()
                var x = 0f
                var i = 0
                while (x < w) {
                    if (i % 2 == 0) {
                        drawRect(color = stripe, topLeft = Offset(x, 0f), size = androidx.compose.ui.geometry.Size(stripeW, h))
                    }
                    x += stripeW
                    i++
                }
            }
            DsCanvasMotif.NONE -> Unit
        }
    }
}

/**
 * Full-screen scaffold: ambient vibe glow backdrop + vertically scrolling,
 * width-capped content column. Every screen starts here.
 */
@Composable
fun DsScreen(
    modifier: Modifier = Modifier,
    scrollable: Boolean = true,
    content: @Composable ColumnScope.() -> Unit
) {
    AmbientVibeBackdrop(modifier = modifier) {
        DsCanvasMotifLayer()
        Column(
            modifier = Modifier
                .fillMaxSize()
                .then(if (scrollable) Modifier.verticalScroll(rememberScrollState()) else Modifier)
                .padding(horizontal = DsSpace.screenX),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Column(
                modifier = Modifier
                    .widthIn(max = 620.dp)
                    .fillMaxWidth()
                    .padding(top = DsSpace.lg, bottom = DsSpace.xxxl),
                verticalArrangement = Arrangement.spacedBy(DsSpace.sectionGap),
                content = content
            )
        }
    }
}

/** Screen header: kicker, big display title, optional subtitle, trailing slot (ring, avatar, action). */
@Composable
fun DsScreenHeader(
    kicker: String,
    title: String,
    modifier: Modifier = Modifier,
    subtitle: String? = null,
    trailing: (@Composable () -> Unit)? = null
) {
    val palette = LocalVibePalette.current
    Row(
        modifier = modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Column(
            modifier = Modifier.weight(1f),
            verticalArrangement = Arrangement.spacedBy(DsSpace.xs)
        ) {
            Text(
                text = kicker.uppercase(),
                style = DsKickerStyle,
                color = palette.accentFor(DsMood.PRIMARY)
            )
            val personality = dsPersonality()
            Text(
                text = title,
                style = MaterialTheme.typography.displaySmall.copy(
                    fontFamily = personality.displayFont,
                    fontWeight = personality.displayWeight,
                    letterSpacing = personality.displayTracking
                ),
                color = palette.textPrimary,
                maxLines = 2,
                overflow = TextOverflow.Ellipsis
            )
            if (subtitle != null) {
                Text(
                    text = subtitle,
                    style = MaterialTheme.typography.bodyMedium,
                    color = palette.textSecondary,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis
                )
            }
        }
        if (trailing != null) {
            Spacer(Modifier.width(DsSpace.lg))
            trailing()
        }
    }
}

/** Section header inside a screen: accent tick + label + optional trailing content. */
@Composable
fun DsSectionHeader(
    title: String,
    modifier: Modifier = Modifier,
    trailing: (@Composable RowScope.() -> Unit)? = null
) {
    val palette = LocalVibePalette.current
    Row(
        modifier = modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Box(
            modifier = Modifier
                .width(3.dp)
                .height(16.dp)
                .clip(CircleShape)
                .background(dsAccentBrush())
        )
        Spacer(Modifier.width(DsSpace.sm))
        Text(
            text = title,
            style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
            color = palette.textPrimary,
            modifier = Modifier.weight(1f),
            maxLines = 1,
            overflow = TextOverflow.Ellipsis
        )
        trailing?.invoke(this)
    }
}

// ---------------------------------------------------------------------------
// Surfaces
// ---------------------------------------------------------------------------

/** Standard padded content card with the theme's specular glass border. */
@Composable
fun DsCard(
    modifier: Modifier = Modifier,
    onClick: (() -> Unit)? = null,
    contentPadding: Dp = DsSpace.lg,
    content: @Composable ColumnScope.() -> Unit
) {
    val palette = LocalVibePalette.current
    val shape = MaterialTheme.shapes.large
    val interaction = remember { MutableInteractionSource() }
    LuxuryGlassSurface(
        modifier = modifier
            .fillMaxWidth()
            .then(
                if (onClick != null) Modifier
                    .tactilePressScale(interactionSource = interaction)
                    .clip(shape)
                    .clickable(interactionSource = interaction, indication = null) { onClick() }
                else Modifier
            ),
        shape = shape,
        backgroundColor = palette.cardSurface,
        elevation = 3.dp
    ) {
        Column(
            modifier = Modifier.padding(contentPadding),
            verticalArrangement = Arrangement.spacedBy(DsSpace.md),
            content = content
        )
    }
}

/**
 * Hero card: the one glowing focal element of a screen. Accent-tinted vertical
 * gradient over the card surface, accent hairline, soft colored shadow.
 */
@Composable
fun DsHeroCard(
    modifier: Modifier = Modifier,
    mood: DsMood = DsMood.PRIMARY,
    content: @Composable ColumnScope.() -> Unit
) {
    val palette = LocalVibePalette.current
    val accent = palette.accentFor(mood)
    val shape = MaterialTheme.shapes.extraLarge
    val glowAlpha = dsPersonality().glowStrength * if (palette.isDark) 1.25f else 0.75f
    Column(
        modifier = modifier
            .fillMaxWidth()
            .shadow(
                elevation = 22.dp,
                shape = shape,
                clip = false,
                ambientColor = accent.copy(alpha = glowAlpha),
                spotColor = accent.copy(alpha = glowAlpha)
            )
            .clip(shape)
            .background(
                Brush.verticalGradient(
                    listOf(
                        accent.copy(alpha = if (palette.isDark) 0.20f else 0.12f),
                        palette.cardSurface
                    )
                )
            )
            .background(
                Brush.radialGradient(
                    colors = listOf(
                        palette.heroSecondaryAccent.copy(alpha = if (palette.isDark) 0.16f else 0.08f),
                        Color.Transparent
                    ),
                    center = Offset(900f, 0f),
                    radius = 900f
                )
            )
            .padding(DsSpace.xl),
        verticalArrangement = Arrangement.spacedBy(DsSpace.md),
        content = content
    )
}

// ---------------------------------------------------------------------------
// Badges & chips
// ---------------------------------------------------------------------------

/** Compact tinted pill for badges, metadata and counts. */
@Composable
fun DsPill(
    text: String,
    modifier: Modifier = Modifier,
    mood: DsMood = DsMood.NEUTRAL,
    icon: AppIcon? = null
) {
    val palette = LocalVibePalette.current
    val accent = palette.accentFor(mood)
    Surface(
        modifier = modifier,
        shape = CircleShape,
        color = accent.copy(alpha = if (palette.isDark) 0.14f else 0.10f),
        border = BorderStroke(1.dp, accent.copy(alpha = 0.45f))
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(5.dp)
        ) {
            if (icon != null) {
                ThemeIcon(icon = icon, size = 12.dp, tint = accent)
            }
            Text(
                text = text,
                style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                color = accent,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }
    }
}

/** Rounded-square tinted icon container used at the start of list rows and stat tiles. */
@Composable
fun DsIconChip(
    icon: AppIcon,
    modifier: Modifier = Modifier,
    mood: DsMood = DsMood.PRIMARY,
    size: Dp = 40.dp
) {
    val palette = LocalVibePalette.current
    val accent = palette.accentFor(mood)
    Box(
        modifier = modifier
            .size(size)
            .clip(MaterialTheme.shapes.medium)
            .background(accent.copy(alpha = if (palette.isDark) 0.16f else 0.10f)),
        contentAlignment = Alignment.Center
    ) {
        ThemeIcon(icon = icon, size = size * 0.52f, tint = accent)
    }
}

// ---------------------------------------------------------------------------
// Data visuals
// ---------------------------------------------------------------------------

/**
 * Signature progress ring: theme-gradient arc with a soft glow trail and a
 * free-form center slot (big number, streak flame, readiness score).
 */
@Composable
fun DsProgressRing(
    progress: Float,
    modifier: Modifier = Modifier,
    size: Dp = 72.dp,
    strokeWidth: Dp = 7.dp,
    mood: DsMood = DsMood.PRIMARY,
    center: (@Composable BoxScope.() -> Unit)? = null
) {
    val palette = LocalVibePalette.current
    val accent = palette.accentFor(mood)
    val clamped = progress.coerceIn(0f, 1f)
    val animated by animateFloatAsState(
        targetValue = clamped,
        animationSpec = tween(900, easing = FastOutSlowInEasing),
        label = "dsRing"
    )
    Box(modifier = modifier.size(size), contentAlignment = Alignment.Center) {
        Canvas(modifier = Modifier.fillMaxSize()) {
            val strokePx = strokeWidth.toPx()
            val inset = strokePx * 1.6f
            val arcSize = androidx.compose.ui.geometry.Size(size.toPx() - inset * 2, size.toPx() - inset * 2)
            val topLeft = Offset(inset, inset)
            // Track
            drawArc(
                color = palette.elevatedSurface,
                startAngle = 0f,
                sweepAngle = 360f,
                useCenter = false,
                topLeft = topLeft,
                size = arcSize,
                style = Stroke(width = strokePx, cap = StrokeCap.Round)
            )
            if (animated > 0f) {
                val sweep = 360f * animated
                // Glow trail
                drawArc(
                    brush = Brush.sweepGradient(
                        0f to accent.copy(alpha = 0f),
                        (animated * 0.85f) to accent.copy(alpha = 0.22f),
                        animated to accent.copy(alpha = 0.30f),
                        1f to accent.copy(alpha = 0f)
                    ),
                    startAngle = -90f,
                    sweepAngle = sweep,
                    useCenter = false,
                    topLeft = topLeft,
                    size = arcSize,
                    style = Stroke(width = strokePx * 2.4f, cap = StrokeCap.Round)
                )
                // Progress arc
                drawArc(
                    brush = Brush.sweepGradient(
                        listOf(palette.heroSecondaryAccent, accent, accent)
                    ),
                    startAngle = -90f,
                    sweepAngle = sweep,
                    useCenter = false,
                    topLeft = topLeft,
                    size = arcSize,
                    style = Stroke(width = strokePx, cap = StrokeCap.Round)
                )
            }
        }
        center?.invoke(this)
    }
}

/** Slim gradient progress bar with a glowing head dot. */
@Composable
fun DsLinearProgress(
    progress: Float,
    modifier: Modifier = Modifier,
    height: Dp = 8.dp,
    mood: DsMood = DsMood.PRIMARY
) {
    val palette = LocalVibePalette.current
    val accent = palette.accentFor(mood)
    val clamped = progress.coerceIn(0f, 1f)
    val animated by animateFloatAsState(
        targetValue = clamped,
        animationSpec = tween(900, easing = FastOutSlowInEasing),
        label = "dsLinear"
    )
    Box(
        modifier = modifier
            .fillMaxWidth()
            .height(height)
            .clip(CircleShape)
            .background(palette.elevatedSurface)
    ) {
        Box(
            modifier = Modifier
                .fillMaxWidth(animated)
                .height(height)
                .clip(CircleShape)
                .background(dsAccentBrush(mood))
                .shadow(
                    elevation = 6.dp,
                    shape = CircleShape,
                    clip = false,
                    ambientColor = accent,
                    spotColor = accent
                )
        )
    }
}

/** Big-number stat tile for dashboards and stat grids. */
@Composable
fun DsStatTile(
    value: String,
    label: String,
    modifier: Modifier = Modifier,
    mood: DsMood = DsMood.PRIMARY,
    icon: AppIcon? = null,
    sublabel: String? = null
) {
    val palette = LocalVibePalette.current
    val accent = palette.accentFor(mood)
    DsCard(modifier = modifier, contentPadding = DsSpace.md) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(
                text = label.uppercase(),
                style = DsKickerStyle,
                color = palette.textSecondary,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
            if (icon != null) {
                ThemeIcon(icon = icon, size = 14.dp, tint = accent)
            }
        }
        Text(
            text = value,
            style = MaterialTheme.typography.headlineMedium.copy(fontWeight = FontWeight.Bold),
            color = palette.textPrimary,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis
        )
        if (sublabel != null) {
            Text(
                text = sublabel,
                style = MaterialTheme.typography.bodySmall,
                color = palette.textSecondary,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }
        Box(
            modifier = Modifier
                .width(28.dp)
                .height(3.dp)
                .clip(CircleShape)
                .background(dsAccentBrush(mood))
        )
    }
}

// ---------------------------------------------------------------------------
// Actions
// ---------------------------------------------------------------------------

/**
 * Primary call-to-action: full-width gradient button with the theme glow.
 * The single loudest element on any screen; use at most one per screen.
 */
@Composable
fun DsGlowButton(
    text: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    mood: DsMood = DsMood.PRIMARY,
    icon: AppIcon? = null,
    enabled: Boolean = true,
    testTag: String? = null
) {
    val palette = LocalVibePalette.current
    val accent = palette.accentFor(mood)
    val haptic = LocalHapticFeedback.current
    val shape = MaterialTheme.shapes.large
    val interaction = remember { MutableInteractionSource() }
    Box(
        modifier = modifier
            .fillMaxWidth()
            .then(if (testTag != null) Modifier.testTag(testTag) else Modifier)
            .shadow(
                elevation = if (enabled) 18.dp else 0.dp,
                shape = shape,
                clip = false,
                ambientColor = accent.copy(alpha = if (palette.isDark) 0.45f else 0.30f),
                spotColor = accent.copy(alpha = if (palette.isDark) 0.45f else 0.30f)
            )
            .tactilePressScale(interactionSource = interaction)
            .clip(shape)
            .background(
                if (enabled) dsAccentBrush(mood)
                else Brush.horizontalGradient(
                    listOf(palette.elevatedSurface, palette.elevatedSurface)
                )
            )
            .clickable(enabled = enabled, interactionSource = interaction, indication = null) {
                haptic.performHapticFeedback(HapticFeedbackType.LongPress)
                onClick()
            }
            .padding(vertical = 16.dp),
        contentAlignment = Alignment.Center
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(DsSpace.sm)
        ) {
            val contentColor =
                if (enabled) contentColorOnAccent(accent) else palette.textSecondary
            if (icon != null) {
                ThemeIcon(icon = icon, size = 18.dp, tint = contentColor)
            }
            Text(
                text = text,
                style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                color = contentColor,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }
    }
}

/** Quiet secondary action (text-level) for back/cancel affordances. */
@Composable
fun DsGhostAction(
    text: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    testTag: String? = null
) {
    val palette = LocalVibePalette.current
    val haptic = LocalHapticFeedback.current
    Box(
        modifier = modifier
            .fillMaxWidth()
            .then(if (testTag != null) Modifier.testTag(testTag) else Modifier)
            .clip(CircleShape)
            .clickable {
                haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                onClick()
            }
            .padding(vertical = 12.dp),
        contentAlignment = Alignment.Center
    ) {
        Text(
            text = text,
            style = MaterialTheme.typography.labelLarge,
            color = palette.textSecondary
        )
    }
}

/** Mono telemetry value (timers, percentages, counts) in the dedicated tabular style. */
@Composable
fun DsMonoValue(
    text: String,
    modifier: Modifier = Modifier,
    color: Color = LocalVibePalette.current.textPrimary
) {
    Text(
        text = text,
        style = MonoTelemetryStyle.copy(fontFamily = dsPersonality().numericFont),
        color = color,
        modifier = modifier,
        maxLines = 1,
        overflow = TextOverflow.Ellipsis
    )
}
