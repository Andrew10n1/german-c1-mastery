package com.example.ui.ds

import androidx.compose.animation.core.CubicBezierEasing
import androidx.compose.animation.core.Easing
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.TweenSpec
import androidx.compose.animation.core.tween
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp

/**
 * Sonare tokens v1 (7 Dec 2026, foundation slice A1). The single source of truth for colour, space,
 * radius, size, motion and type roles. The older systems (`Immersive`, `PaletteB`, `DsSpace`, the private
 * colours in AppButtons/ImmersiveMenus) alias these values where they were already identical, so adopting
 * the tokens changes no pixels. Spec and rationale: docs/design/sonare-tokens.md.
 *
 * Art direction: violet only. Gold is a semantic highlight (streak, goal reached, mastery, level-up),
 * never a theme and never a button. Elevation is tonal (canvas -> surface 1 -> 2 -> 3), no shadows.
 */
object SonareColor {
    /** App canvas. Replaces Immersive.Base 080B18, PaletteB.BgBase 07091C and the launch stage_night. */
    val Canvas = Nocturne.Obsidian

    /** Top-of-screen wash behind photos and hero covers only. */
    val Top = Color(0xFF171238)

    /** Tiles, rows, cards. */
    val Surface1 = Nocturne.SurfaceCard

    /** Inputs, secondary buttons, chips, dock. */
    val Surface2 = Nocturne.SurfaceRaised

    /** Sheets, dialogs, menus. */
    val Surface3 = Nocturne.SurfaceSheet

    /** Default 1 dp rule: white 8 %. */
    val Hairline = Color.White.copy(alpha = 0.08f)

    /** Rule on controls and inputs: white 20 %. */
    val HairlineStrong = Color.White.copy(alpha = 0.20f)

    /** Dim behind a sheet: canvas at 60 %. */
    val Scrim = Canvas.copy(alpha = 0.60f)

    /** Solid chip over a photo: canvas at 88 %. */
    val ChipOnPhoto = Canvas.copy(alpha = 0.88f)

    val TextPrimary = Color(0xFFF2F4FA)
    val TextSecondary = Color(0xFFB8BDD0)

    /** Captions and metadata. This is the floor for any text: never dimmer than this. */
    val TextTertiary = Color(0xFF8D94AD)

    /** The one accent (fill). */
    val Accent = Color(0xFF8B7CF6)
    val AccentPressed = Color(0xFF7A6BE6)

    /** Accent deep: ink on light pills, washes behind hubs, gradient base. 8:1 on white. */
    val AccentDeep = Color(0xFF4A32C8)

    /** Ink on an accent fill. */
    val OnAccent = Color(0xFF0B0F1E)

    /** Accent used as text: selected chip label, link, kicker. */
    val AccentText = Color(0xFFB4A9FA)

    /** Selected row or chip fill: accent at 16 %. */
    val AccentWash = Accent.copy(alpha = 0.16f)

    val Success = Color(0xFF22C58B)
    val Error = Color(0xFFE5446D)
    val SuccessText = Color(0xFF5FE0B0)
    val ErrorText = Color(0xFFFF8FAA)

    /** Antique gold: streak, goal reached, mastery chip, level-up. Nothing else. */
    val Gold = Color(0xFFD2A452)
}

/** Space scale on a 4 dp grid, plus the layout constants built on it. */
object SonareSpace {
    val xs = 4.dp
    val sm = 8.dp
    val md = 12.dp
    val lg = 16.dp
    val xl = 20.dp
    val xxl = 24.dp
    val xxxl = 32.dp
    val huge = 48.dp

    /** Horizontal screen margin on phones. */
    val screenMargin = xl

    /** Horizontal screen margin from 600 dp width. */
    val screenMarginWide = xxl

    /** Gap between sections. */
    val sectionGap = xxl

    /** Gap between cards in a section. */
    val cardGap = md

    /** Inner padding of a card. */
    val cardInner = lg

    /** Content column cap on wide screens. */
    val contentMaxWidth = 560.dp

    /** Reading column cap (about 65 characters). */
    val readingMaxWidth = 640.dp
}

/** Corner radii. Retired: 3, 13, 14, 20, 22, 26, 28. */
object SonareRadius {
    /** Segments, tiny chips. */
    val segment = 8.dp

    /** Buttons, inputs, rows, small tiles. */
    val control = 12.dp

    /** Cards, panels, tiles. */
    val card = 16.dp

    /** Sheet top corners, hero panels. */
    val sheet = 24.dp

    val SegmentShape = RoundedCornerShape(segment)
    val ControlShape = RoundedCornerShape(control)
    val CardShape = RoundedCornerShape(card)
    val SheetShape = RoundedCornerShape(topStart = sheet, topEnd = sheet)
    val HeroShape = RoundedCornerShape(sheet)
    val PillShape = CircleShape
}

/** Control and icon sizes. */
object SonareSize {
    /** Minimum touch target for every interactive element. */
    val minTarget = 48.dp
    val primaryButton = 52.dp
    val input = 56.dp
    val rowMin = 64.dp
    val tileMin = 104.dp
    val dock = 64.dp
    val iconInline = 20.dp
    val iconControl = 24.dp
    val iconTile = 28.dp
}

/** Tonal elevation levels. No shadows anywhere: a higher level is a lighter surface. */
enum class SonareElevationLevel(val color: Color) {
    Canvas(SonareColor.Canvas),
    Raised(SonareColor.Surface1),
    Inset(SonareColor.Surface2),
    Overlay(SonareColor.Surface3)
}

/** Motion tokens (durations in ms, easings, page-transition parameters). */
object SonareMotion {
    /** Press feedback duration, shared by every pressable (AppButton, tiles, rows, cards). */
    const val PRESS_MS = 100

    /** Press scale. */
    const val PRESS_SCALE = 0.98f

    /** Colour and state changes, check marks. */
    const val FEEDBACK_MS = 160

    /** Content entering: decelerate. */
    const val ENTER_MS = 240

    /** Layout changes: standard easing. */
    const val LAYOUT_MS = 320

    /** Celebration and score reveals; once per screen, never longer. */
    const val REVEAL_MS = 400

    /** Exit: accelerate. */
    const val EXIT_MS = 200

    /** Top-level destination crossfade. */
    const val PAGE_TOP_LEVEL_MS = 160

    /** Push: slide up by this fraction of the height, plus fade. */
    const val PAGE_SLIDE_FRACTION = 0.08f

    /** Stagger between neighbouring reveals, and the index beyond which the delay stops growing. */
    const val REVEAL_STAGGER_MS = 40
    const val REVEAL_STAGGER_MAX_INDEX = 8

    /** Vertical travel of a reveal in dp. */
    const val REVEAL_TRAVEL_DP = 12f

    val EaseEnter: Easing = CubicBezierEasing(0.05f, 0.7f, 0.1f, 1f)
    val EaseExit: Easing = CubicBezierEasing(0.3f, 0f, 0.8f, 0.15f)
    val EaseLayout: Easing = FastOutSlowInEasing

    /**
     * Strong ease-out for an element that arrives in answer to a tap (cards growing into screens,
     * sheets, the reader cover): fast start, long settle. Grow-ins start at 0.94-0.97 scale plus
     * opacity, never from 0, and the exit of the same element runs shorter than its entrance.
     */
    val EaseStrong: Easing = CubicBezierEasing(0.23f, 1f, 0.32f, 1f)

    fun <T> enter(): TweenSpec<T> = tween(durationMillis = ENTER_MS, easing = EaseEnter)
    fun <T> exit(): TweenSpec<T> = tween(durationMillis = EXIT_MS, easing = EaseExit)
    fun <T> feedback(): TweenSpec<T> = tween(durationMillis = FEEDBACK_MS, easing = EaseLayout)
    fun <T> layout(): TweenSpec<T> = tween(durationMillis = LAYOUT_MS, easing = EaseLayout)
    fun <T> press(): TweenSpec<T> = tween(durationMillis = PRESS_MS)
}

/**
 * Type roles of the target scale. Serif titles use Instrument Serif (Regular only, never bold), reading
 * text uses Spectral with automatic German hyphenation, UI text uses Inter. See [daylightSerif],
 * [daylightReading] and [DaylightLabel] for the underlying faces.
 */
object SonareType {
    val title1: TextStyle = daylightSerif(34.sp, lineHeightEm = 38f / 34f)
    val title2: TextStyle = daylightSerif(26.sp, lineHeightEm = 30f / 26f)
    val title3: TextStyle = daylightSerif(22.sp, lineHeightEm = 28f / 22f)

    val readingLg: TextStyle = daylightReading(19.sp, 30f / 19f)
    val readingMd: TextStyle = daylightReading(17.sp, 27f / 17f)
    val readingSm: TextStyle = daylightReading(15.sp, 23f / 15f)

    val uiHeading: TextStyle = TextStyle(
        fontFamily = InterDaylightFamily, fontWeight = FontWeight.SemiBold, fontSize = 17.sp, lineHeight = 24.sp
    )
    val uiBody: TextStyle = TextStyle(
        fontFamily = InterDaylightFamily, fontWeight = FontWeight.Normal, fontSize = 16.sp, lineHeight = 24.sp
    )
    val uiLabel: TextStyle = TextStyle(
        fontFamily = InterDaylightFamily, fontWeight = FontWeight.SemiBold, fontSize = 14.sp, lineHeight = 20.sp
    )

    /** Uppercase kicker: 12/16, tracking 0.8 sp. Callers upper-case the string. */
    val kicker: TextStyle = DaylightLabel

    /** Captions are never smaller than 12 sp. */
    val caption: TextStyle = TextStyle(
        fontFamily = InterDaylightFamily, fontWeight = FontWeight.Normal, fontSize = 12.sp, lineHeight = 16.sp
    )
}
