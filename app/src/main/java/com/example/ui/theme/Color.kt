package com.example.ui.theme

import androidx.annotation.DrawableRes
import androidx.compose.runtime.Immutable
import androidx.compose.ui.graphics.Color
import com.example.R
import com.example.ui.icons.VibeIconSet
import com.example.ui.icons.iconSetFor

/**
 * User-selected personalized visual aesthetic across the entire app.
 */
enum class AppVibeTheme(
    val id: String,
    val displayName: String,
    val shortChip: String,
    val subtitle: String,
    val badgeTag: String,
    val isDark: Boolean
) {
    PORSCHE_911(
        id = "porsche_911",
        displayName = "Porsche 911 GT3",
        shortChip = "911",
        subtitle = "Weissach Chalk · Guards Red · Chrono Gold",
        badgeTag = "GT3",
        isDark = true
    ),
    AMG_RED(
        id = "amg_red",
        displayName = "Mercedes-AMG Red",
        shortChip = "AMG",
        subtitle = "Affalterbach Carbon · Petronas Aero",
        badgeTag = "AMG",
        isDark = true
    ),
    MERCEDES_EQ_CYAN(
        id = "mercedes_eq_cyan",
        displayName = "Mercedes-EQ Cyan",
        shortChip = "EQ",
        subtitle = "Aero Midnight · Petronas Cyan",
        badgeTag = "EQ",
        isDark = true
    ),
    BVB_DORTMUND(
        id = "bvb_dortmund",
        displayName = "BVB 09 Dortmund",
        shortChip = "BVB",
        subtitle = "Schwarzgelb · Signal Iduna Pitch",
        badgeTag = "09",
        isDark = true
    );

    companion object {
        fun fromId(id: String?): AppVibeTheme =
            entries.firstOrNull { it.id == id } ?: PORSCHE_911
    }
}

enum class VibeVisualStyle(
    val smallRadiusDp: Int,
    val mediumRadiusDp: Int,
    val largeRadiusDp: Int,
    val heroRadiusDp: Int,
    /** Ambient glow alpha multiplier; personalities: EQ diffuse-strong, BVB loud, AMG hard-edged, Porsche restrained. */
    val glowAlphaScale: Float
) {
    // Porsche 911: precision instrument — sharpest corners.
    WEISSACH_GALLERY(3, 5, 8, 10, 0.75f),
    // AMG: aggressive and angular.
    AFFALTERBACH_PERFORMANCE(5, 9, 14, 16, 1.0f),
    // EQ: glassy, airy, softest corners and strongest diffuse glow.
    EQ_AURORA(18, 24, 32, 40, 1.5f),
    // BVB: fan energy — chunky rounded cards, loud glow.
    SIGNAL_IDUNA(14, 20, 28, 34, 1.25f)
}

@Immutable
data class VibePalette(
    val theme: AppVibeTheme,
    val iconSet: VibeIconSet = iconSetFor(theme),
    val visualStyle: VibeVisualStyle,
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

fun paletteForVibe(theme: AppVibeTheme): VibePalette = when (theme) {
    AppVibeTheme.PORSCHE_911 -> VibePalette(
        theme = theme,
        iconSet = iconSetFor(theme),
        visualStyle = VibeVisualStyle.WEISSACH_GALLERY,
        isDark = true,
        canvasBg = Color(0xFF090B10),           // Warm Weissach Gallery Chalk
        cardSurface = Color(0xFF141821),        // Porcelain Gallery Surface
        elevatedSurface = Color(0xFF202632),    // Warm Slate Container
        imprintStageBg = Color(0xFF080A0F),     // Porsche Graphite Cockpit Stage
        imprintStageSurface = Color(0xFF171D27),
        imprintStageText = Color(0xFFF8FAFC),
        imprintStageSubtext = Color(0xFF9EA9B9),
        borderStroke = Color(0xFF303744),
        primaryAccent = Color(0xFFC8102E),      // Porsche Guards Red
        onPrimaryAccent = Color.White,
        secondaryAccent = Color(0xFF087A72),    // Weissach Telemetry Teal
        onSecondaryAccent = Color.White,
        tertiaryAccent = Color(0xFF2E7D56),     // Track Sector Green
        goldAccent = Color(0xFFB57A20),         // Sport Chrono Aurum Gold
        warningRed = Color(0xFFC81E32),
        textPrimary = Color(0xFFF4F6FA),
        textSecondary = Color(0xFF9DA8B8),
        heroTintTop = Color(0x2811151E),
        heroTintBottom = Color(0xDD11151E),
        heroSecondaryAccent = Color(0xFF3BA7FF),      // Electric blue telemetry line
        heroDrawableRes = R.drawable.img_vibe_porsche_911,
        ambientGlow = Color(0x16D80922),
        surfaceBorderRim = Color(0x18FFFFFF),
        dockSurface = Color(0xF2171D27)
    )

    AppVibeTheme.AMG_RED -> VibePalette(
        theme = theme,
        iconSet = iconSetFor(theme),
        visualStyle = VibeVisualStyle.AFFALTERBACH_PERFORMANCE,
        isDark = true,
        canvasBg = Color(0xFF080A10),           // Affalterbach Deep Matte Carbon
        cardSurface = Color(0xFF121620),        // Brushed Gunmetal
        elevatedSurface = Color(0xFF1D2330),    // Alcantara Slate
        imprintStageBg = Color(0xFF0B0D14),
        imprintStageSurface = Color(0xFF151924),
        imprintStageText = Color(0xFFF8FAFC),
        imprintStageSubtext = Color(0xFFB4BFCE),
        borderStroke = Color(0xFF2A3040),
        primaryAccent = Color(0xFFFF2440),      // AMG Performance Crimson
        onPrimaryAccent = Color.White,
        secondaryAccent = Color(0xFF00D2BE),    // Petronas Aero Teal (high contrast on carbon)
        onSecondaryAccent = Color(0xFF061314),
        tertiaryAccent = Color(0xFF36B887),     // Telemetry Emerald
        goldAccent = Color(0xFFEFA04A),         // Track Amber-Orange
        warningRed = Color(0xFFFF4D61),
        textPrimary = Color(0xFFF4F6FA),
        textSecondary = Color(0xFF9CA8BC),
        heroTintTop = Color(0x3307080C),
        heroTintBottom = Color(0xEA07080C),
        heroSecondaryAccent = Color(0xFF3BA7FF),      // Electric blue performance line
        heroDrawableRes = R.drawable.img_vibe_amg_red,
        ambientGlow = Color(0x26FF2440),
        surfaceBorderRim = Color(0x18FFFFFF),
        dockSurface = Color(0xF2121620)
    )

    AppVibeTheme.MERCEDES_EQ_CYAN -> VibePalette(
        theme = theme,
        iconSet = iconSetFor(theme),
        visualStyle = VibeVisualStyle.EQ_AURORA,
        isDark = true,
        canvasBg = Color(0xFF070B16),           // Aero Midnight Indigo
        cardSurface = Color(0xFF0F192A),        // EQ Cockpit Surface
        elevatedSurface = Color(0xFF182842),    // Luminous Navy Slate
        imprintStageBg = Color(0xFF07101C),
        imprintStageSurface = Color(0xFF101D30),
        imprintStageText = Color(0xFFF1F7FC),
        imprintStageSubtext = Color(0xFFA7C0D8),
        borderStroke = Color(0xFF253B58),
        primaryAccent = Color(0xFF2DE6D3),      // Petronas Electric Cyan
        onPrimaryAccent = Color(0xFF051318),
        secondaryAccent = Color(0xFF64C8F6),    // High-Volt Sky Blue
        onSecondaryAccent = Color(0xFF051318),
        tertiaryAccent = Color(0xFF24B58A),     // Recuperation Green
        goldAccent = Color(0xFFF2BB54),         // Amber Telemetry
        warningRed = Color(0xFFFF4D67),
        textPrimary = Color(0xFFF1F5FA),
        textSecondary = Color(0xFF94ACC7),
        heroTintTop = Color(0x30050A14),
        heroTintBottom = Color(0xEC050A14),
        heroSecondaryAccent = Color(0xFF7DD3FC),      // Aurora sky-blue highlight
        heroDrawableRes = R.drawable.img_vibe_eq_cyan,
        ambientGlow = Color(0x2400E5D1),
        surfaceBorderRim = Color(0x18FFFFFF),
        dockSurface = Color(0xF20D182B)
    )

    AppVibeTheme.BVB_DORTMUND -> VibePalette(
        theme = theme,
        iconSet = iconSetFor(theme),
        visualStyle = VibeVisualStyle.SIGNAL_IDUNA,
        isDark = true,
        canvasBg = Color(0xFF0A0B0F),           // Borussia Pitch Black
        cardSurface = Color(0xFF14171F),        // Westfalen Anthracite
        elevatedSurface = Color(0xFF1E2430),    // Tunnel Slate
        imprintStageBg = Color(0xFF0A0C10),
        imprintStageSurface = Color(0xFF161A22),
        imprintStageText = Color(0xFFFAFAFA),
        imprintStageSubtext = Color(0xFFB5BCC9),
        borderStroke = Color(0xFF303644),
        primaryAccent = Color(0xFFFFD52A),      // Signal Yellow 09
        onPrimaryAccent = Color(0xFF090B0F),
        secondaryAccent = Color(0xFFF3A51C),    // Floodlight Amber
        onSecondaryAccent = Color(0xFF090B0F),
        tertiaryAccent = Color(0xFF36B96E),     // Signal Iduna Turf Emerald
        goldAccent = Color(0xFFFBBF24),         // Trophy Gold
        warningRed = Color(0xFFFF3B54),
        textPrimary = Color(0xFFF8F9FA),
        textSecondary = Color(0xFF9CA5B5),
        heroTintTop = Color(0x3007080B),
        heroTintBottom = Color(0xEE07080B),
        heroSecondaryAccent = Color(0xFFFFE66B),      // Floodlight yellow highlight
        heroDrawableRes = R.drawable.img_bvb_yellow_pitch,
        ambientGlow = Color(0x22FFE000),
        surfaceBorderRim = Color(0x16FFFFFF),
        dockSurface = Color(0xF213161E)
    )
}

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
