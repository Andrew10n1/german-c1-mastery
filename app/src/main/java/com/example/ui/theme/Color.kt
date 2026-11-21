package com.example.ui.theme

import androidx.annotation.DrawableRes
import androidx.compose.runtime.Immutable
import androidx.compose.ui.graphics.Color
import com.example.R
import com.example.ui.icons.VibeIconSet
import com.example.ui.icons.appIconSet

enum class VibeVisualStyle(
    val smallRadiusDp: Int,
    val mediumRadiusDp: Int,
    val largeRadiusDp: Int,
    val heroRadiusDp: Int,
    /** Ambient glow alpha multiplier for the single signature style. */
    val glowAlphaScale: Float
) {
    /** The one app design: dark canvas, violet glow, clean rounded cards. */
    SIGNATURE(14, 18, 24, 30, 1.2f)
}

@Immutable
data class VibePalette(
    val iconSet: VibeIconSet = appIconSet(),
    val visualStyle: VibeVisualStyle = VibeVisualStyle.SIGNATURE,
    val isDark: Boolean,
    val canvasBg: Color,
    val cardSurface: Color,
    val elevatedSurface: Color,
    val imprintStageBg: Color,
    val imprintStageSurface: Color,
    val imprintStageText: Color,
    val imprintStageSubtext: Color,
    val borderStroke: Color,
    val primaryAccent: Color,
    val onPrimaryAccent: Color,
    val secondaryAccent: Color,
    val onSecondaryAccent: Color,
    val tertiaryAccent: Color,
    val goldAccent: Color,
    val warningRed: Color,
    val textPrimary: Color,
    val textSecondary: Color,
    val heroTintTop: Color,
    val heroTintBottom: Color,
    /** Secondary hero signal used for gradients, rails, and supporting metadata. */
    val heroSecondaryAccent: Color = secondaryAccent,
    @DrawableRes val heroDrawableRes: Int,
    val ambientGlow: Color = primaryAccent.copy(alpha = if (isDark) 0.16f else 0.08f),
    val surfaceBorderRim: Color = if (isDark) Color.White.copy(alpha = 0.09f) else Color.White.copy(alpha = 0.9f),
    val dockSurface: Color = if (isDark) imprintStageSurface.copy(alpha = 0.94f) else cardSurface.copy(alpha = 0.96f),
    val errorColor: Color = warningRed
)

/**
 * The single app design, derived from the reference style: dark canvas, violet
 * glow accent, clean glassy cards, strong stat surfaces. There are no
 * switchable themes; every screen consumes these tokens via LocalVibePalette.
 */
fun appVibePalette(): VibePalette = VibePalette(
    isDark = true,
    canvasBg = Color(0xFF0A0A12),           // Deep violet-black canvas
    cardSurface = Color(0xFF15151F),        // Clean dark card
    elevatedSurface = Color(0xFF1D1D2B),    // Elevated container
    imprintStageBg = Color(0xFF0C0C15),     // Session stage
    imprintStageSurface = Color(0xFF171724),
    imprintStageText = Color(0xFFF6F7FB),
    imprintStageSubtext = Color(0xFFA6ADC2),
    borderStroke = Color(0xFF2A2A3E),
    primaryAccent = Color(0xFF7C5CFF),      // Signature violet glow
    onPrimaryAccent = Color.White,
    secondaryAccent = Color(0xFFC65CFF),    // Fuchsia highlight
    onSecondaryAccent = Color.White,
    tertiaryAccent = Color(0xFF4E8DFF),     // Electric blue
    goldAccent = Color(0xFFF2BB54),         // Warm highlight
    warningRed = Color(0xFFFF4D67),
    textPrimary = Color(0xFFF4F6FA),
    textSecondary = Color(0xFF9CA3BC),
    heroTintTop = Color(0x30101022),
    heroTintBottom = Color(0xEC0A0A12),
    heroSecondaryAccent = Color(0xFF9D8CFF),      // Soft violet highlight
    heroDrawableRes = R.drawable.img_vibe_eq_cyan,
    ambientGlow = Color(0x287C5CFF),
    surfaceBorderRim = Color(0x18FFFFFF),
    dockSurface = Color(0xF215151F)
)

// Legacy compatibility color tokens
val ObsidianCanvas = Color(0xFF07080C)
val MidnightCard = Color(0xFF11141C)
val MidnightSurfaceVariant = Color(0xFF1A1F2B)
val MidnightBorder = Color(0xFF272D3C)

val IvoryText = Color(0xFFF4F6FA)
val CoolSlateText = Color(0xFF9CA8BC)

val BvbSignalYellow = Color(0xFFFFE000)
val RacingGold = Color(0xFFE5A000)
val AmgPetronasTeal = Color(0xFF00D2BE)
val TelemetryElectricBlue = Color(0xFF0EA5E9)
val TrackSectorGreen = Color(0xFF22C55E)
val PorscheRedline = Color(0xFFFF2440)
val UltravioletSector = Color(0xFFA855F7)

val DeepInk = Color(0xFF090B0F)
val MutedSlate = CoolSlateText

val IvoryPaper = Color(0xFFF7F5F0)
val PureCard = Color(0xFFFFFFFF)
val WarmSurfaceVariant = Color(0xFFEDEAE1)
val WarmStoneBorder = Color(0xFFDFDBD0)

val CobaltInk = TelemetryElectricBlue
val CobaltBright = AmgPetronasTeal
val CobaltSoftContainer = Color(0xFF0B2E33)

val AmberGold = RacingGold
val AmberBright = BvbSignalYellow
val AmberSoftContainer = Color(0xFF332B05)

val EmeraldSage = TrackSectorGreen
val EmeraldBright = Color(0xFF4ADE80)
val EmeraldSoftContainer = Color(0xFF0A2E1C)

val CoralCrimson = PorscheRedline
val CoralSoftContainer = Color(0xFF380D16)

val PlumIndigo = UltravioletSector
val PlumSoftContainer = Color(0xFF27123B)

val CobaltLightDark = AmgPetronasTeal
val CobaltDarkContainer = Color(0xFF093236)
val AmberLightDark = BvbSignalYellow
val AmberDarkContainer = Color(0xFF3A3104)
val EmeraldLightDark = EmeraldBright
val EmeraldDarkContainer = Color(0xFF08331D)
val CoralLightDark = Color(0xFFFF6B7D)
val CoralDarkContainer = Color(0xFF420D18)

/**
 * Returns high-contrast foreground color (Carbon Black vs Crisp White) for any accent pill/button.
 */
fun contentColorOnAccent(accent: Color): Color {
    val luminance = 0.299f * accent.red + 0.587f * accent.green + 0.114f * accent.blue
    return if (luminance > 0.56f) Color(0xFF090B0F) else Color.White
}
