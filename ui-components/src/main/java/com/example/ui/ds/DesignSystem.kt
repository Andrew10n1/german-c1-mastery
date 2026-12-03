package com.example.ui.ds

import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.annotation.DrawableRes
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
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
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.sizeIn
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
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.ui.components.ImageCredit
import com.example.ui.components.ThemeIcon
import com.example.ui.icons.AppIcon
import com.example.ui.theme.AmbientVibeBackdrop
import com.example.ui.theme.LocalVibePalette
import com.example.ui.theme.edgeVignette
import com.example.ui.theme.MonoTelemetryStyle
import com.example.ui.theme.Motion
import com.example.ui.theme.VibePalette
import com.example.ui.theme.contentColorOnAccent
import com.example.ui.theme.tactilePressScale

/**
 * Sonare design system — governing art direction (user, 29 Nov 2026):
 * the app is THREE things at once — an editorial language publication, a
 * modern learning instrument, and an immersive media product. Deep ink, never
 * flat black; asymmetric editorial composition, never equal-sized card grids;
 * large expressive serif headlines (Spectral) + precise sans UI (Plus Jakarta
 * Sans); German as the visual centerpiece; large cinematic crops; restrained,
 * meaningful accents — one Antique Gold signal (DsMood.PRIMARY, hero / CTA
 * only); quiet navigation; variable density.
 *
 * Fixed rules — typography scale, spacing, elevation, interaction states,
 * iconography, accessibility — live here and do not vary per screen. Flexible
 * rules — hero height, image placement, density, composition, number of
 * visual elements, layout direction, media treatment — vary per content type:
 * an article, a grammar lesson, a podcast and a speaking session must NOT
 * have identical layouts because they share components. Consistency without
 * uniformity.
 *
 * Cards ONLY when content genuinely requires separation. No decorative
 * gradients or glow without a purpose; no generic card-based dashboards; no
 * large heading followed by multiple identical rounded boxes; no statistics
 * that do not inform the learner's next action; no gamification competing
 * with the educational content. Every screen must pass five tests: art
 * direction, learning purpose, hierarchy, originality, execution — a dark
 * background + nice type + rounded containers does NOT pass.
 *
 * (29 Nov 2026, lane E: this header replaces the old "one focal hero per
 * screen, compact cards, tight vertical rhythm, detail behind taps" density
 * principle, which prescribed the uniformity the new direction removes. The
 * repo-specific redesign directive at
 * docs/design/redesign-directive-2026-11-29.md governs the per-screen
 * redesign; this header records the direction it must follow. The shipped
 * system is Antique Gold #D2A452 + Spectral (owner decision 29 Nov 2026,
 * superseding the directive §1.4's amber #E8A33D); the spec's lime /
 * Literata ratification was inventory gap G10, closed for redesign
 * purposes in the directive §1.4 (8e8b955b).)
 *
 * One brain for the whole app: every component reads [LocalVibePalette] and
 * [MaterialTheme.shapes]. Themes (Dein Stil: Standard / Zinnober / Lagune / Safran)
 * swap the accent only — a theme change never re-lays-out a screen; layout
 * varies by content type, not by theme (master spec §28.2).
 * Screens compose these primitives for the FIXED rules and compose their own
 * layout for the FLEXIBLE ones.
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

/**
 * Shape tokens (28 Nov 2026).
 *
 * Fully-rounded ("pill") shape: one token for the 99dp / 999dp /
 * percent-50 pill spellings previously scattered across the app
 * (52 call sites). 99dp is the canonical value: identical rendering to
 * 999dp on every pill in the app (all are far shorter than 198dp tall)
 * and to percent-50 on the 48dp pills and 5dp dots that used it. The remaining radius literals have no token and stay
 * literal with a dated comment at the site: 1dp (FocusStage bar), 4dp
 * (SourceInsightVisual dot; VSLC dialogue-bubble square corners), 5dp
 * top-only (DuInsights chart bars), 9dp (DuInsights stat cells), 26dp
 * (LuxuryGlassSurface default). Draw-scope CornerRadius px values
 * (FortschrittScreen, FocusImmersion, VisualMemoryCard,
 * VisualStoryLearningComponents, VocabularyMaps) are raw-pixel canvas
 * geometry, not dp shape tokens, and are also left as-is.
 */
object DsShape {
    val pill: Shape = RoundedCornerShape(99.dp)
}

/** Semantic accent roles. Resolve against the active vibe palette. */
enum class DsMood { PRIMARY, SECONDARY, GOLD, SUCCESS, DANGER, NEUTRAL }

fun VibePalette.accentFor(mood: DsMood): Color = when (mood) {
    // Lane J (3 Dec 2026 Berlin, Instinct, Main 14:56): global gold ban, PRIMARY and GOLD moods read PaletteB violet.
    DsMood.PRIMARY -> PaletteB.AccentVioletLight
    DsMood.SECONDARY -> secondaryAccent
    DsMood.GOLD -> PaletteB.AccentVioletLight
    DsMood.SUCCESS -> tertiaryAccent
    DsMood.DANGER -> warningRed
    DsMood.NEUTRAL -> textSecondary
}

/** Two-stop accent gradient. Audit G12 (2 Dec 2026, Instinct): progress bars only; everything else is a flat accent. */
@Composable
fun dsAccentBrush(mood: DsMood = DsMood.PRIMARY): Brush {
    val palette = LocalVibePalette.current
    val accent = palette.accentFor(mood)
    return Brush.horizontalGradient(
        listOf(accent, palette.heroSecondaryAccent)
    )
}

/** Small-caps kicker style used above titles and section headers. */
val DsKickerStyle: TextStyle
    @Composable get() = MaterialTheme.typography.labelSmall.copy(
        fontWeight = FontWeight.Bold,
        letterSpacing = 1.6.sp
    )

// ---------------------------------------------------------------------------
// Scaffolding
// ---------------------------------------------------------------------------

/**
 * Full-screen scaffold: ambient vibe glow backdrop + vertically scrolling,
 * width-capped content column. The DEFAULT scaffold for uniform flows — not
 * a mandate. Editorial and immersive surfaces (article reader, audio, video,
 * speaking) compose their own asymmetric, full-bleed layout instead of
 * forcing every screen through this one column: under the governing art
 * direction (see the file header) layouts vary by content type, and this
 * scaffold is one composition among several, not the shape of the app.
 * (29 Nov 2026, lane E.)
 */
@Composable
fun DsScreen(
    modifier: Modifier = Modifier,
    scrollable: Boolean = true,
    content: @Composable ColumnScope.() -> Unit
) {
    AmbientVibeBackdrop(modifier = modifier) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                // Immersive depth: quiet edge vignette across every screen (kit: ImmersiveEffects).
                .edgeVignette(strength = 0.18f)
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
                color = PaletteB.AccentVioletLight
            )
            Text(
                text = title,
                style = MaterialTheme.typography.displaySmall,
                color = palette.textPrimary,
                maxLines = adaptiveMaxLines(2),
                overflow = TextOverflow.Ellipsis,
                modifier = Modifier.semantics { heading() }
            )
            if (subtitle != null) {
                Text(
                    text = subtitle,
                    style = MaterialTheme.typography.bodyMedium,
                    color = palette.textSecondary,
                    maxLines = adaptiveMaxLines(2),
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
    // Editorial section header (26 Nov 2026 redesign, Instinct): serif-weight title,
    // then a fading accent rule that runs to the trailing slot.
    Row(
        modifier = modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Text(
            text = title,
            style = MaterialTheme.typography.titleLarge.copy(fontWeight = FontWeight.Bold),
            color = palette.textPrimary,
            maxLines = adaptiveMaxLines(1),
            overflow = TextOverflow.Ellipsis,
            modifier = Modifier.semantics { heading() }
        )
        Spacer(Modifier.width(DsSpace.md))
        Box(
            modifier = Modifier
                .weight(1f)
                .height(1.dp)
                .background(
                    Brush.horizontalGradient(
                        listOf(palette.accentFor(DsMood.PRIMARY).copy(alpha = 0.5f), Color.Transparent)
                    )
                )
        )
        if (trailing != null) {
            Spacer(Modifier.width(DsSpace.sm))
            trailing.invoke(this)
        }
    }
}

// ---------------------------------------------------------------------------
// Surfaces
// ---------------------------------------------------------------------------

/** Lane J (3 Dec 2026 Berlin, Instinct): session screens set this so DsCard draws no plum slab, only content on the canvas. */
val LocalFlatCards = androidx.compose.runtime.staticCompositionLocalOf { false }

/** Standard padded content card: flat Graphite surface, 1dp hairline (audit G12, 2 Dec 2026, Instinct). */
@Composable
fun DsCard(
    modifier: Modifier = Modifier,
    onClick: (() -> Unit)? = null,
    contentPadding: Dp = DsSpace.lg,
    /** 3 Dec 2026, Instinct (lane A): flat-surface override for zero-purple screens; null keeps plum. */
    surfaceColors: List<Color>? = null,
    content: @Composable ColumnScope.() -> Unit
) {
    val shape = androidx.compose.foundation.shape.RoundedCornerShape(24.dp)
    val interaction = remember { MutableInteractionSource() }
    // 2 Dec 2026 daylight style: night-plum card, soft ivory hairline, rounded 24dp.
    Column(
        modifier = modifier
            .fillMaxWidth()
            .clip(shape)
            .then(
                if (LocalFlatCards.current) Modifier else Modifier
                    .background(
                        androidx.compose.ui.graphics.Brush.verticalGradient(
                            surfaceColors ?: listOf(PaletteB.ElevatedSurface, PaletteB.CardSurface)
                        )
                    )
                    .border(BorderStroke(1.dp, PaletteB.BorderStroke), shape)
            )
            .then(
                if (onClick != null) Modifier
                    .tactilePressScale(interactionSource = interaction)
                    .clip(shape)
                    .clickable(role = Role.Button, interactionSource = interaction, indication = null) { onClick() }
                else Modifier
            )
            .padding(contentPadding),
        verticalArrangement = Arrangement.spacedBy(DsSpace.md),
        content = content
    )
}

/**
 * Hero card: the one glowing focal element of a screen. Accent-tinted vertical
 * gradient over the card surface, accent hairline, soft colored shadow.
 */
@Composable
fun DsHeroCard(
    modifier: Modifier = Modifier,
    mood: DsMood = DsMood.PRIMARY,
    /** Optional editorial art band across the top of the card (120dp, cropped). */
    @DrawableRes topArt: Int? = null,
    /** Credit for the art band, shown as an ImageCredit chip over it. Null (the
     *  default) means the art carries no photo credit — correct for drawn brand
     *  graphics, never for photographs: a photograph must pass its credit here. */
    topArtCredit: String? = null,
    /** Optional anchor key: when set, the art band is graded into that anchor's duotone. */
    anchorKey: String? = null,
    /** Zero when the content starts with its own full-bleed band. */
    contentPadding: Dp = DsSpace.xl,
    content: @Composable ColumnScope.() -> Unit
) {
    val palette = LocalVibePalette.current
    val accent = palette.accentFor(mood)
    val shape = MaterialTheme.shapes.extraLarge
    val glowAlpha = if (palette.isDark) 0.30f else 0.18f
    Column(
        modifier = modifier
            .fillMaxWidth()
            .shadow(
                elevation = 16.dp,
                shape = shape,
                clip = false,
                ambientColor = accent.copy(alpha = glowAlpha * 0.72f),
                spotColor = accent.copy(alpha = glowAlpha * 0.72f)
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
            .border(
                BorderStroke(
                    1.dp,
                    Brush.linearGradient(
                        listOf(
                            palette.surfaceBorderRim,
                            accent.copy(alpha = if (palette.isDark) 0.18f else 0.12f),
                            palette.borderStroke
                        )
                    )
                ),
                shape
            )
    ) {
        if (topArt != null) {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(120.dp)
            ) {
                Image(
                    painter = painterResource(topArt),
                    // Decorative art band: the card's own headline and body
                    // below name the anchor, so the art adds no information a
                    // description could carry — and DsHeroCard has no description
                    // source (topArt is only a drawable res). A description
                    // would only repeat the adjacent headline to TalkBack.
                    // (28 Nov 2026, completion run, worker A — kept null
                    // deliberately, not a gap.)
                    contentDescription = null,
                    colorFilter = if (anchorKey != null) duotoneMatrix(anchorKey) else null,
                    modifier = Modifier.fillMaxSize(),
                    contentScale = ContentScale.Crop
                )
                if (topArtCredit != null) {
                    ImageCredit(
                        credit = topArtCredit,
                        compact = true,
                        modifier = Modifier.align(Alignment.TopEnd).padding(8.dp)
                    )
                }
            }
        }
        Column(
            modifier = Modifier.padding(contentPadding),
            verticalArrangement = Arrangement.spacedBy(DsSpace.md),
            content = content
        )
    }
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
                maxLines = adaptiveMaxLines(1),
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
    size: Dp = 40.dp,
    contentDescription: String? = null
) {
    val palette = LocalVibePalette.current
    val accent = palette.accentFor(mood)
    Box(
        modifier = modifier
            .then(
                if (contentDescription != null) {
                    Modifier.semantics { this.contentDescription = contentDescription }
                } else Modifier
            )
            .size(size),
        contentAlignment = Alignment.Center
    ) {
        // Lane N: no tinted box. A plain, larger glyph; ember for the primary mood.
        ThemeIcon(
            icon = icon,
            size = size * 0.72f,
            tint = if (mood == DsMood.PRIMARY) PaletteB.AccentVioletLight else accent
        )
    }
}

/**
 * Icon-only tappable control. Keeps the visual chip small while guaranteeing a
 * 48 dp touch target and a spoken description — the dock pattern, everywhere.
 */
@Composable
fun DsIconAction(
    icon: AppIcon,
    contentDescription: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    mood: DsMood = DsMood.NEUTRAL,
    size: Dp = 40.dp
) {
    val palette = LocalVibePalette.current
    val accent = palette.accentFor(mood)
    val inset = ((48.dp - size) / 2).coerceAtLeast(0.dp)
    Box(
        modifier = modifier
            .sizeIn(minWidth = 48.dp, minHeight = 48.dp)
            .clip(MaterialTheme.shapes.medium)
            .clickable(role = Role.Button, onClick = onClick)
            .semantics { this.contentDescription = contentDescription }
            .padding(inset),
        contentAlignment = Alignment.Center
    ) {
        Box(
            modifier = Modifier
                .size(size)
                .clip(MaterialTheme.shapes.medium)
                .background(if (mood == DsMood.NEUTRAL) palette.elevatedSurface else accent.copy(alpha = if (palette.isDark) 0.16f else 0.10f)),
            contentAlignment = Alignment.Center
        ) {
            ThemeIcon(icon = icon, size = size * 0.52f, tint = if (mood == DsMood.NEUTRAL) palette.textPrimary else accent)
        }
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
    // Reduced motion (29 Nov 2026, lane E): under reduced motion the ring
    // renders at its value immediately; otherwise it sweeps in over
    // Motion.DRAMATIC_MS (400 ms, the Motion maximum) — same contract as
    // DsPhaseRibbon / DsDrawOnBars.
    val animated by animateFloatAsState(
        targetValue = clamped,
        animationSpec = tween(
            Motion.DRAMATIC_MS,
            easing = FastOutSlowInEasing
        ),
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
    // Motion rework (29 Nov 2026, recon-opening-motion §B2-9, §C2): the
    // 400 ms entrance sweep is removed — the bar renders its final value
    // directly. The value matters; the sweep does not. Nothing else in this
    // function changes.
    Box(
        modifier = modifier
            .fillMaxWidth()
            .height(height)
            .clip(CircleShape)
            .background(palette.elevatedSurface)
    ) {
        Box(
            modifier = Modifier
                .fillMaxWidth(clamped)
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
                maxLines = adaptiveMaxLines(1),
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
            maxLines = adaptiveMaxLines(1),
            overflow = TextOverflow.Ellipsis
        )
        if (sublabel != null) {
            Text(
                text = sublabel,
                style = MaterialTheme.typography.bodySmall,
                color = palette.textSecondary,
                maxLines = adaptiveMaxLines(1),
                overflow = TextOverflow.Ellipsis
            )
        }
        Box(
            modifier = Modifier
                .width(28.dp)
                .height(3.dp)
                .clip(CircleShape)
                .background(palette.accentFor(mood))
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
    // 2 Dec 2026 daylight style: one cream pill with an ink label, everywhere. [accent] is
    // kept only for the disabled-free contract of existing callers.
    val shape = androidx.compose.foundation.shape.RoundedCornerShape(28.dp)
    val interaction = remember { MutableInteractionSource() }
    Box(
        modifier = modifier
            .fillMaxWidth()
            .then(if (testTag != null) Modifier.testTag(testTag) else Modifier)
            .tactilePressScale(interactionSource = interaction)
            .clip(shape)
            // Motion comes from the press response, not a decorative gradient, glow or shimmer.
            .background(if (enabled) DaylightColors.Cream else palette.elevatedSurface)
            .clickable(enabled = enabled, role = Role.Button, interactionSource = interaction, indication = null) {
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
                if (enabled) DaylightColors.Ink else palette.textSecondary
            if (icon != null) {
                ThemeIcon(icon = icon, size = 18.dp, tint = contentColor)
            }
            Text(
                text = text,
                style = DaylightButtonText,
                color = contentColor,
                maxLines = adaptiveMaxLines(1),
                overflow = TextOverflow.Ellipsis
            )
        }
    }
}

/**
 * Quiet secondary action (text-level) for back/cancel affordances.
 *
 * @param background when non-null, the action renders on an opaque pill of
 * that colour instead of bare text. Pass it wherever the action sits
 * directly over artwork or a photo (28 Nov 2026, completion run, worker A:
 * the session beat's bare ghost actions over the scene-stage backdrop failed
 * WCAG — textSecondary is 1.60:1 where the scrim is 0.55 — so those call
 * sites pass `palette.elevatedSurface`, on which the label is 5.53:1).
 * Everywhere else the default stays bare text, so the ghost idiom is
 * unchanged on opaque surfaces.
 */
@Composable
fun DsGhostAction(
    text: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    testTag: String? = null,
    background: Color? = null
) {
    val palette = LocalVibePalette.current
    val haptic = LocalHapticFeedback.current
    // Large text: a pill clip (half the height) cuts the corners of a wrapped label.
    val big = androidx.compose.ui.platform.LocalDensity.current.fontScale > 1.15f
    Box(
        modifier = modifier
            .fillMaxWidth()
            .then(if (testTag != null) Modifier.testTag(testTag) else Modifier)
            .clip(if (big) androidx.compose.foundation.shape.RoundedCornerShape(24.dp) else CircleShape)
            .then(if (background != null) Modifier.background(background) else Modifier)
            .heightIn(min = 48.dp)
            .clickable {
                haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                onClick()
            }
            .padding(vertical = 12.dp, horizontal = if (big) 16.dp else 0.dp),
        contentAlignment = Alignment.Center
    ) {
        Text(
            text = text,
            style = MaterialTheme.typography.labelLarge,
            color = palette.textSecondary
        )
    }
}

/**
 * Quiet back control (GAP-1 fix, 29 Nov 2026): chevron + label, left-aligned,
 * top-left — the study card's pattern, as one shared component.
 *
 * Why a new component instead of fixing [DsGhostAction]: the ghost is
 * text-only by design and its other call sites are NOT back controls —
 * "Debrief öffnen", "Neue Drills generieren", "Fortschritt im Detail
 * öffnen" are quiet secondary actions that are correct as centred text.
 * Giving the ghost a chevron and left alignment would mis-render all of
 * them. Back controls migrate here instead; the Entdecken lane's three
 * back sites (Profil in MainActivity, Coach hub, AI training) already use
 * this exact pattern inline (DsIconAction chevron 44dp + label) and can
 * migrate to this component with no visual change.
 *
 * One touch target: the whole row is clickable (48dp min height, the
 * touch-target floor the audit pins), not just the chevron — the
 * Entdecken inline version only made the icon tappable. The chevron chip
 * mirrors [DsIconAction]'s NEUTRAL chip (textSecondary tint at 0.16
 * alpha on dark) so the two render identically. The label is
 * [MaterialTheme.typography.labelLarge] in [VibePalette.textPrimary],
 * as in the Entdecken sites.
 *
 * @param testTag kept on the row, so existing assertions (e.g.
 * `profile_back_btn`) still find it.
 */
@Composable
fun DsBackAction(
    text: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    testTag: String? = null
) {
    val palette = LocalVibePalette.current
    val haptic = LocalHapticFeedback.current
    val chipSize = 44.dp
    val accent = palette.accentFor(DsMood.NEUTRAL)
    Row(
        modifier = modifier
            .fillMaxWidth()
            .then(if (testTag != null) Modifier.testTag(testTag) else Modifier)
            .heightIn(min = 48.dp)
            .clip(MaterialTheme.shapes.medium)
            .clickable(role = Role.Button, onClick = {
                haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                onClick()
            })
            .semantics { this.contentDescription = text }
            .padding(vertical = 2.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(DsSpace.sm)
    ) {
        Box(
            modifier = Modifier
                .size(chipSize)
                .clip(MaterialTheme.shapes.medium)
                .background(palette.elevatedSurface),
            contentAlignment = Alignment.Center
        ) {
            ThemeIcon(icon = AppIcon.CHEVRON_LEFT, size = chipSize * 0.52f, tint = palette.textPrimary)
        }
        Text(
            text = text,
            style = MaterialTheme.typography.labelLarge,
            color = palette.textPrimary,
            maxLines = adaptiveMaxLines(1),
            overflow = TextOverflow.Ellipsis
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
        style = MonoTelemetryStyle,
        color = color,
        modifier = modifier,
        maxLines = adaptiveMaxLines(1),
        overflow = TextOverflow.Ellipsis
    )
}
