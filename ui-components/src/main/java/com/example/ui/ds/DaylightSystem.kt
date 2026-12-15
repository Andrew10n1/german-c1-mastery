package com.example.ui.ds

import androidx.annotation.DrawableRes
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.BiasAlignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.BlendMode
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ColorFilter
import androidx.compose.ui.graphics.ColorMatrix
import androidx.compose.ui.graphics.CompositingStrategy
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.ImageShader
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.graphics.ShaderBrush
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.TileMode
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.res.imageResource
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.Font
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontStyle
import androidx.compose.ui.text.font.FontSynthesis
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.Hyphens
import androidx.compose.ui.text.style.LineBreak
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.Dp
import dev.chrisbanes.haze.HazeState
import dev.chrisbanes.haze.HazeStyle
import dev.chrisbanes.haze.HazeTint
import dev.chrisbanes.haze.hazeChild
import androidx.compose.ui.unit.TextUnit
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.uicomponents.R

/**
 * "Tageslicht" design system (2 Dec 2026, Instinct). Built from the approved p4 mockups
 * (Heute, Studio, Entdecken, Fortschritt). UNCOMPILED and NOT emulator-verified.
 * Fonts: Bodoni Moda, Instrument Serif, Inter (all SIL OFL 1.1). Photos: Pexels licence,
 * see docs/ASSET-LICENSES.md. No photograph in this system shows a person.
 */
object DaylightColors {
    // Dark-first (3 Dec 2026, owner direction via the parent agent): the daylight palette is
    // replaced, not skinned. Grounds are charcoal, ink is ivory, the one accent is ember.
    // v2 (3 Dec 2026): Ivory/Cream/Ink are SEMANTIC (ivory type vs dark ink); screens use Ink for
    // dark text on light chips and Ivory as light type over photos. v1 inverted them and broke
    // legibility (run 47088262531), so they keep their meaning; only dark grounds change here.
    val Ivory = PaletteB.TextPrimary
    val Cream = PaletteB.TextSecondary
    val Ink = PaletteB.InkOnLight
    val Night = PaletteB.BgBase
    /** Neutral near-black for full-bleed session screens, no plum tint (3 Dec 2026 Berlin, Instinct). */
    val Charcoal = PaletteB.BgBase
    // Skill colors re-harmonized for charcoal: no gold, no violet (owner direction).
    // Lesen = warm paper, Hoeren = teal, Sprechen = rose, Schreiben = ember-family clay.
    val Lesen = Nocturne.LesenChampagne // Nocturne (15 Dec 2026, owner mockup)
    val Hoeren = Nocturne.HoerenTeal
    val Sprechen = Nocturne.SprechenCoral
    val Schreiben = Nocturne.SchreibenOrchid
    val Ember = PaletteB.AccentViolet // name kept for callers; now accentViolet (palette B)

    /** Ink of the global photo dim. */
    val PhotoDimInk = Color(0xFF07080A)

    /** Global reduced photo opacity: every photograph is dimmed by 22% (value 22% relayed by the parent agent 2 Dec 2026, matches the existing dim). */
    const val PHOTO_DIM = 0.22f
}

/** The four skills of one daily session, each tied to a light of the day. */
enum class DaylightSkill(val labelDe: String, val timeDe: String, val color: Color) {
    LESEN("Lesen", "Morgen", DaylightColors.Lesen),
    HOEREN("Hören", "Mittag", DaylightColors.Hoeren),
    SPRECHEN("Sprechen", "Abendrot", DaylightColors.Sprechen),
    SCHREIBEN("Schreiben", "Nacht", DaylightColors.Schreiben)
}

/** Light of the day by hour: Morgengrauen, Mittag, Abendrot, Nacht. */
fun daylightPhaseLabel(hour: Int): String = when (hour) {
    in 5..10 -> "Morgengrauen"
    in 11..16 -> "Mittag"
    in 17..20 -> "Abendrot"
    else -> "Nacht"
}

val BodoniItalicFamily = FontFamily(
    Font(R.font.bodoni_moda_italic_semibold, FontWeight.SemiBold, FontStyle.Italic)
)

val InstrumentSerifFamily = FontFamily(
    Font(R.font.instrument_serif_regular, FontWeight.Normal, FontStyle.Normal),
    Font(R.font.instrument_serif_italic, FontWeight.Normal, FontStyle.Italic)
)

/** Inter 4.0 (OFL): real Regular/Medium/SemiBold/Bold cuts. "Normal" body used to resolve to Medium (A6 fix). */
val InterDaylightFamily = FontFamily(
    Font(R.font.inter_regular, FontWeight.Normal),
    Font(R.font.inter_medium, FontWeight.Medium),
    Font(R.font.inter_semibold, FontWeight.SemiBold),
    Font(R.font.inter_bold, FontWeight.Bold)
)

/** 12sp uppercase kicker label (mockup ".lbl"); tracking 0.8sp per the type scale (A6, was 1.9sp = too airy). */
val DaylightLabel = TextStyle(
    fontFamily = InterDaylightFamily,
    fontWeight = FontWeight.SemiBold,
    // 5 Dec 2026 (worker 3, audit D6): 11sp with 0.22em tracking read as micro-type; 12sp, 0.16em.
    fontSize = 12.sp,
    lineHeight = 16.sp,
    letterSpacing = 0.8.sp,
    // Also the base of many body-sized call sites (.copy(letterSpacing = 0.sp, ...)): German hyphenation here, not per site.
    hyphens = Hyphens.Auto,
    lineBreak = LineBreak.Paragraph
)

/** Giant Bodoni italic word; line height 0.9, tracking -0.04em. */
fun daylightHero(size: TextUnit): TextStyle = TextStyle(
    fontFamily = BodoniItalicFamily,
    fontWeight = FontWeight.SemiBold,
    fontStyle = FontStyle.Italic,
    fontSize = size,
    lineHeight = (size.value * 0.9f).sp,
    letterSpacing = (size.value * -0.04f).sp
)

/**
 * Instrument Serif display text: line height 1.08 for display sentences. The family ships Regular and
 * Italic cuts only, so the style is Normal weight with [FontSynthesis.None]: a later
 * `.copy(fontWeight = FontWeight.Bold)` at a call site resolves to the Regular cut instead of a smeared
 * faux bold (A6, 7 Dec 2026). Titles break with [LineBreak.Heading].
 */
fun daylightSerif(size: TextUnit, italic: Boolean = false, lineHeightEm: Float = 1.08f): TextStyle = TextStyle(
    fontFamily = InstrumentSerifFamily,
    fontWeight = FontWeight.Normal,
    fontStyle = if (italic) FontStyle.Italic else FontStyle.Normal,
    fontSynthesis = FontSynthesis.None,
    fontSize = size,
    lineHeight = (size.value * lineHeightEm).sp,
    // 15 Dec 2026 (owner, "wtf" on the Heute hero): display type never hyphenates -
    // whole-word breaks only. A hyphenated headline reads as a bug, not a newspaper.
    hyphens = Hyphens.None,
    lineBreak = LineBreak.Heading
)

/**
 * Reading face for passages, exam items and long copy (5 Dec 2026, worker 4, UNCOMPILED): Spectral
 * (a text serif) instead of Instrument Serif, which is a condensed display face and crowds at body
 * sizes. Line height 1.5 em, no negative tracking. Display titles keep [daylightSerif].
 */
fun daylightReading(size: TextUnit = 17.sp, lineHeightEm: Float = 1.5f): TextStyle = TextStyle(
    fontFamily = com.example.ui.theme.SpectralReadingFamily,
    fontWeight = FontWeight.Normal,
    fontSize = size,
    lineHeight = (size.value * lineHeightEm).sp,
    letterSpacing = 0.1.sp,
    hyphens = Hyphens.Auto,
    lineBreak = LineBreak.Paragraph
)

val DaylightButtonText = TextStyle(
    fontFamily = InterDaylightFamily,
    fontWeight = FontWeight.Bold,
    fontSize = 16.sp,
    lineHeight = 20.sp
)

/** CSS-equivalent saturate(s) contrast(c) brightness(b) as one 4x5 colour matrix. */
fun daylightGradeMatrix(saturation: Float, contrast: Float, brightness: Float): ColorMatrix {
    val lr = 0.2126f
    val lg = 0.7152f
    val lb = 0.0722f
    val s = saturation
    val k = contrast * brightness
    val off = (0.5f - 0.5f * contrast) * brightness * 255f
    return ColorMatrix(
        floatArrayOf(
            k * (lr * (1 - s) + s), k * lg * (1 - s), k * lb * (1 - s), 0f, off,
            k * lr * (1 - s), k * (lg * (1 - s) + s), k * lb * (1 - s), 0f, off,
            k * lr * (1 - s), k * lg * (1 - s), k * (lb * (1 - s) + s), 0f, off,
            0f, 0f, 0f, 1f, 0f
        )
    )
}

/**
 * Full-bleed place photograph with the "Tageslicht" grade: saturation/contrast/brightness,
 * a soft-light colour wash for the light of the day, then a darkening scrim.
 * [focusY] is the vertical crop focus 0..1 (CSS background-position y).
 */
@Composable
fun DaylightPhoto(
    @DrawableRes imageRes: Int,
    wash: List<Pair<Float, Color>>,
    scrim: List<Pair<Float, Color>>,
    modifier: Modifier = Modifier,
    focusY: Float = 0.5f,
    saturation: Float = 0.8f,
    contrast: Float = 1.15f,
    brightness: Float = 0.95f
) {
    Box(modifier = modifier) {
        Box(
            modifier = Modifier
                .matchParentSize()
                .graphicsLayer { compositingStrategy = CompositingStrategy.Offscreen }
        ) {
            Image(
                painter = painterResource(imageRes),
                contentDescription = null,
                contentScale = ContentScale.Crop,
                alignment = BiasAlignment(0f, focusY * 2f - 1f),
                colorFilter = ColorFilter.colorMatrix(daylightGradeMatrix(saturation, contrast, brightness)),
                modifier = Modifier.matchParentSize()
            )
            Box(
                modifier = Modifier
                    .matchParentSize()
                    .drawBehind {
                        drawRect(
                            brush = Brush.verticalGradient(colorStops = wash.toTypedArray()),
                            blendMode = BlendMode.Softlight
                        )
                    }
            )
        }
        Box(
            modifier = Modifier
                .matchParentSize()
                .background(Brush.verticalGradient(colorStops = scrim.toTypedArray()))
        )
        // 2 Dec 2026: every photo background sits one step quieter so text and cards lead.
        Box(modifier = Modifier.matchParentSize().background(DaylightColors.PhotoDimInk.copy(alpha = DaylightColors.PHOTO_DIM)))
    }
}

/**
 * Translucent glass card: backdrop blur of the photo behind it (Haze, RenderEffect on API 31+,
 * tinted scrim fallback below), dark tint, light diagonal gradient, hairline border, soft shadow.
 * Pass the HazeState that the photo behind the card was marked with via Modifier.haze.
 */
@Composable
fun DaylightGlass(
    modifier: Modifier = Modifier,
    radius: Dp = 30.dp,
    hazeState: HazeState? = null,
    content: @Composable () -> Unit
) {
    val shape = RoundedCornerShape(radius)
    val tint = DaylightColors.Night.copy(alpha = 0.38f)
    val base = modifier
        .shadow(20.dp, shape, ambientColor = Color.Black, spotColor = Color.Black)
        .clip(shape)
    val blurred = if (hazeState != null) {
        base.hazeChild(
            state = hazeState,
            style = HazeStyle(
                backgroundColor = DaylightColors.Night,
                tint = HazeTint(tint),
                blurRadius = 22.dp,
                noiseFactor = 0f,
                fallbackTint = HazeTint(DaylightColors.Night.copy(alpha = 0.55f))
            )
        )
    } else {
        base.background(tint)
    }
    Box(
        modifier = blurred
            .background(
                Brush.linearGradient(
                    listOf(Color.White.copy(alpha = 0.20f), Color.White.copy(alpha = 0.05f))
                )
            )
            .border(1.dp, Color.White.copy(alpha = 0.28f), shape)
    ) { content() }
}

/** Film grain over the whole screen (tiled noise, overlay blend, 14% opacity). */
@Composable
fun DaylightGrain(modifier: Modifier = Modifier, alpha: Float = 0.14f) {
    val noise = ImageBitmap.imageResource(R.drawable.daylight_grain)
    val brush = remember(noise) { ShaderBrush(ImageShader(noise, TileMode.Repeated, TileMode.Repeated)) }
    Box(
        modifier = modifier.drawBehind {
            drawRect(brush = brush, alpha = alpha, blendMode = BlendMode.Overlay)
        }
    )
}

/** Place photographs (no people). Licences: docs/ASSET-LICENSES.md. */
object DaylightPlaces {
    val hamburg = R.drawable.daylight_hamburg
    val rothenburg = R.drawable.daylight_rothenburg
    val heidelberg = R.drawable.daylight_heidelberg
    val berlin = R.drawable.daylight_berlin
    val rothenburgGasse = R.drawable.daylight_rothenburg_gasse
    // 3 Dec 2026, lane N: Stuttgart and Esslingen lead the pool (Andrew's
    // home cities), Munich/Dortmund/Cologne extend it. Stuttgart and Munich
    // already ship as photo_heute_stuttgart / photo_speak_munich in the app
    // module. These three are Wikimedia Commons CC BY-SA (credits.md §1b),
    // so a surface that shows them renders its credit line.
    val esslingen = R.drawable.daylight_esslingen
    val dortmund = R.drawable.daylight_dortmund
    val koeln = R.drawable.daylight_koeln
    // 3 Dec 2026: more home-city frames, all CC BY 4.0 (credits.md 1b).
    val esslingenBurg = R.drawable.daylight_esslingen_burg
    val esslingenNeckar = R.drawable.daylight_esslingen_neckar
    val stuttgartSchillerplatz = R.drawable.daylight_stuttgart_schillerplatz
}

/**
 * The day as a sun arc: a dotted course over the sky, the first light drawn as a lit
 * stretch with a glowing sun. Coordinates are the 390 x 200 mockup space, scaled to width.
 * Static, no animation. [litSteps] 1..4 selects how many of the four skill points are lit.
 */
@Composable
fun DaylightSunArc(modifier: Modifier = Modifier, litSteps: Int = 1) {
    BoxWithConstraints(modifier = modifier.fillMaxWidth().height(200.dp)) {
        val k = maxWidth.value / 390f
        Canvas(modifier = Modifier.matchParentSize()) {
            val s = size.width / 390f
            val dash = PathEffect.dashPathEffect(floatArrayOf(2f * s, 6f * s))
            val course = Path().apply {
                moveTo(24f * s, 190f * s)
                quadraticTo(195f * s, -70f * s, 366f * s, 190f * s)
            }
            drawPath(
                course,
                Color.White.copy(alpha = 0.45f),
                style = Stroke(width = 1.5f * s, cap = StrokeCap.Round, pathEffect = dash)
            )
            val lit = Path().apply {
                moveTo(24f * s, 190f * s)
                quadraticTo(70f * s, 70f * s, 112f * s, 56f * s)
            }
            drawPath(lit, Color(0xFFE9EAFF), style = Stroke(width = 2.5f * s, cap = StrokeCap.Round))
            val sun = Offset(112f * s, 56f * s)
            drawCircle(
                brush = Brush.radialGradient(
                    0f to Color(0xFFF2F3FF),
                    0.35f to Color(0xFFB48CFF).copy(alpha = 0.9f),
                    1f to Color(0xFF8B5CF6).copy(alpha = 0f),
                    center = sun,
                    radius = 60f * s
                ),
                radius = 60f * s,
                center = sun
            )
            drawCircle(Color(0xFFF2F3FF), radius = 11f * s, center = sun)
            val nodes = listOf(Offset(195f * s, 30f * s), Offset(278f * s, 56f * s), Offset(336f * s, 120f * s))
            nodes.forEachIndexed { i, o ->
                val isLit = i + 2 <= litSteps
                if (isLit) drawCircle(Color(0xFFE9EAFF), radius = 5f * s, center = o)
                else drawCircle(Color.White, radius = 5f * s, center = o, style = Stroke(width = 1.5f * s))
            }
        }
        val points = listOf(
            Triple("LESEN", 112f, 104f),
            Triple("HÖREN", 195f, 12f),
            Triple("SPRECHEN", 278f, 38f),
            Triple("SCHREIBEN", 336f, 104f)
        )
        points.forEachIndexed { i, (label, x, y) ->
            Box(
                modifier = Modifier
                    .width(110.dp)
                    .offset(x = (x * k).dp - 55.dp, y = (y * k).dp),
                contentAlignment = Alignment.TopCenter
            ) {
                Text(
                    text = label,
                    style = DaylightLabel.copy(
                        fontSize = 12.sp,
                        letterSpacing = 1.6.sp,
                        textAlign = TextAlign.Center
                    ),
                    color = if (i == 0) Color(0xFFFFD9A8) else Color.White.copy(alpha = 0.85f)
                )
            }
        }
    }
}
