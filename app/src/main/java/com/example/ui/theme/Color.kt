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
 * The single app design ("Editorial Intelligence"): a premium German learning
 * magazine meets an intelligent coach - obsidian canvas, graphite cards,
 * editorial-white type and one acid-lime signal color used with restraint.
 * There are no switchable themes; every screen consumes these tokens via
 * LocalVibePalette.
 */
fun appVibePalette(): VibePalette = VibePalette(
    isDark = true,
    canvasBg = Color(0xFF101214),           // Obsidian canvas
    cardSurface = Color(0xFF1A1D20),        // Graphite card
    elevatedSurface = Color(0xFF262A2E),    // Slate elevated container
    imprintStageBg = Color(0xFF0C0E10),     // Session stage, near-black
    imprintStageSurface = Color(0xFF171A1D),
    imprintStageText = Color(0xFFF2F0E9),
    imprintStageSubtext = Color(0xFF9BA1A5),
    borderStroke = Color(0xFF2E3236),
    primaryAccent = Color(0xFFD5FF55),      // Acid lime - the one signal color, used with restraint
    onPrimaryAccent = Color(0xFF101214),    // Dark ink on lime
    secondaryAccent = Color(0xFF9BA1A5),    // Silver supporting accent
    onSecondaryAccent = Color(0xFF101214),
    tertiaryAccent = Color(0xFF7FB069),     // Muted editorial green (success states)
    goldAccent = Color(0xFFE8C872),         // Warm editorial gold (rare highlights)
    warningRed = Color(0xFFFF5F5F),
    textPrimary = Color(0xFFF2F0E9),        // Editorial white
    textSecondary = Color(0xFF9BA1A5),      // Silver
    heroTintTop = Color(0x30101214),
    heroTintBottom = Color(0xEC101214),
    heroSecondaryAccent = Color(0xFFE9FFB0),      // Pale lime highlight for gradients
    heroDrawableRes = R.drawable.img_vibe_eq_cyan,
    ambientGlow = Color(0x1AD5FF55),        // Lime glow, dialed low - restraint
    surfaceBorderRim = Color(0x14FFFFFF),
    dockSurface = Color(0xF21A1D20)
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
