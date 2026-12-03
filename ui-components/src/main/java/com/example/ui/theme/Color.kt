package com.example.ui.theme

import androidx.annotation.DrawableRes
import androidx.compose.runtime.Immutable
import androidx.compose.ui.graphics.Color
import com.example.uicomponents.R
import com.example.ui.icons.VibeIconSet
import com.example.ui.icons.appIconSet

/** Appearance preference. The app is dark-only; the stored value is kept for migration. */
enum class ThemeMode(val id: String, val labelDe: String) {
    SYSTEM("system", "System"),
    DARK("dark", "Dunkel");

    companion object {
        /** "light" (removed theme) migrates to DARK so the app stays dark-only. */
        fun fromId(id: String?): ThemeMode = when (id) {
            "dark" -> DARK
            "light" -> DARK
            else -> SYSTEM
        }
    }
}

/**
 * Radius scale (28 Nov 2026 extension): the original 8/12/16/22dp steps
 * (small/medium/large/hero) plus the steps the app actually uses, each a
 * named role with >=6 call sites at the time of the extension — track 2dp
 * (thin progress bars), tiny 3dp (legend dots / nodes), mini 6dp (small
 * chips), tile 10dp (small tiles / options), chip 14dp (chips / option
 * cards), option 18dp (large option cards / dialogue bubbles), card 20dp
 * (large cards / session headers), stage 24dp (stage surfaces). Values
 * with no token — 1dp, 4dp, 5dp, 9dp, 26dp radii and draw-scope
 * CornerRadius px values — are deliberate one-offs; see STAGING-REPORT.md.
 */
enum class VibeVisualStyle(
    val smallRadiusDp: Int,
    val mediumRadiusDp: Int,
    val largeRadiusDp: Int,
    val heroRadiusDp: Int,
    /** Thin progress/track bars (4dp-high segments, 6dp-high bars). */
    val trackRadiusDp: Int,
    /** Tiny legend dots / roadmap nodes (10dp squares). */
    val tinyRadiusDp: Int,
    /** Small chips and cue tags. */
    val miniRadiusDp: Int,
    /** Small tiles, quiz options, media cards. */
    val tileRadiusDp: Int,
    /** Chips, option cards and image clips. */
    val chipRadiusDp: Int,
    /** Large option cards and dialogue bubbles. */
    val optionRadiusDp: Int,
    /** Large cards and session headers. */
    val cardRadiusDp: Int,
    /** Stage and section surfaces. */
    val stageRadiusDp: Int,
    /** Ambient glow alpha multiplier for the single signature style. */
    val glowAlphaScale: Float
) {
    /** The one app design: dark stage canvas, warm Antique Gold signal, quiet rounded surfaces. */
    // 30 Nov 2026, Exam Stage direction (owner selection `pruefungsbuehne`,
    // canonical corner 2dp): radii halved across the scale. An exam paper has
    // cut corners, not pillows — every surface now sits at 1–12dp, so the
    // brass bars read as printed rules instead of pills. Contrast tokens are
    // unchanged by this edit (ThemeContrastTest covers the palette only).
    SIGNATURE(
        smallRadiusDp = 3, mediumRadiusDp = 5, largeRadiusDp = 7, heroRadiusDp = 9,
        trackRadiusDp = 1, tinyRadiusDp = 1, miniRadiusDp = 3, tileRadiusDp = 5,
        chipRadiusDp = 6, optionRadiusDp = 8, cardRadiusDp = 10, stageRadiusDp = 12,
        glowAlphaScale = 1.2f
    )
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
    val ambientGlow: Color = primaryAccent.copy(alpha = if (isDark) 0.102f else 0.08f),
    val surfaceBorderRim: Color = if (isDark) Color.White.copy(alpha = 0.078f) else Color.White.copy(alpha = 0.9f),
    val dockSurface: Color = if (isDark) cardSurface.copy(alpha = 0.949f) else cardSurface.copy(alpha = 0.96f),
    val errorColor: Color = warningRed
)

/**
 * The app design ("Focus Stage"): a C1 learner's daily session is a performance
 * on a dark, cinematic stage — one anchor topic, seven phases, deep attention.
 * The Antique Gold accent is the single signal color, used with restraint. Dark-only
 * identity (§47.13). Every screen consumes these tokens via LocalVibePalette.
 *
 * Token alignment (29 Nov 2026, experience direction §10 — exact values
 * Obsidian #111214 / Editorial Paper #EEE9DF / Graphite #252528 / Antique
 * Gold #D2A452):
 * - Obsidian #111214 → canvasBg (was #0E1116).
 * - Graphite #252528 → cardSurface (was #1A1D20); dockSurface tracks it.
 *   elevatedSurface stays #262A2E — one step above Graphite, so cards stay
 *   distinct from elevated surfaces.
 * - Antique Gold #D2A452 IS adopted as the accent (29 Nov 2026, owner
 *   decision ~14:26 CET — the "needs an owner decision" condition in the
 *   pre-change record is now met): primaryAccent #E8A33D → #D2A452,
 *   ambientGlow to match. The highlight gold #E8C872 stays (an
 *   accent-family tint, not the accent literal); the governing
 *   art-direction doc's "shipped system is amber" is superseded for the
 *   accent by that decision. The paper print accents below are
 *   contrast-derived darkened tints, not the accent literal — unchanged.
 * - Kept deliberately: onPrimaryAccent #0E1116 (dark ink on Antique Gold — an
 *   ink, not a surface) and the heroTintTop/Bottom #0E1116 photo tints.
 *   Text ratios on the new canvas move by ≤0.15 (e.g. textPrimary
 *   16.40 → 16.25, textSecondary 7.24 → 7.17) — AA holds everywhere.
 * - Typography restraint (§10): serif stays reserved for stories /
 *   insights / moments of significance (Spectral in Type.kt) — no serif
 *   headline was added to any card here.
 */
// Dark-only (P2-6, 29 Nov 2026): the former isDark flag was dead — this
// always returned the dark palette — so the parameter is removed instead of
// pretending to be a choice.
fun appVibePalette(): VibePalette = darkVibePalette()

// Shared silver token (P2-7): one literal for the three fields that share it.
private val stageSilver = Color(0xFF9BA1A5)

/** Sonare's default dark editorial palette. Keep these values aligned with the brand system. */
// Sonare identity: Obsidian #111214, Graphite #252528, Editorial Paper #EEE9DF,
// Antique Gold #D2A452. Warmth comes from the paper and photography, not a brown
// application canvas. The single gold accent is restrained to meaningful emphasis.
fun darkVibePalette(): VibePalette = VibePalette(
    isDark = true,
    canvasBg = com.example.ui.ds.PaletteB.BgBase,            // Obsidian
    cardSurface = com.example.ui.ds.PaletteB.CardSurface,         // Charcoal card (dark-first, 3 Dec 2026, owner direction)
    elevatedSurface = com.example.ui.ds.PaletteB.ElevatedSurface,     // Lifted charcoal
    imprintStageBg = com.example.ui.ds.PaletteB.BgBase,      // Immersive media stage, deep charcoal
    imprintStageSurface = Color(0xFF0D1028),
    imprintStageText = com.example.ui.ds.PaletteB.TextPrimary,    // Editorial Paper
    imprintStageSubtext = com.example.ui.ds.PaletteB.TextSecondary,
    borderStroke = com.example.ui.ds.PaletteB.BorderStroke,
    primaryAccent = com.example.ui.ds.PaletteB.AccentVioletLight,       // accentViolet, palette B (Andrew 12:24 via parent) (3 Dec 2026, owner direction)
    onPrimaryAccent = com.example.ui.ds.PaletteB.InkOnLight,
    secondaryAccent = com.example.ui.ds.PaletteB.TextSecondary,     // Warm stone, not a competing brand color
    onSecondaryAccent = com.example.ui.ds.PaletteB.BgBase,
    tertiaryAccent = com.example.ui.ds.PaletteB.TextPrimary,      // Ivory; sage removed (audit 2 RC1)
    goldAccent = com.example.ui.ds.PaletteB.AccentVioletLight,          // Ember; the gold system is phased out (3 Dec 2026)
    warningRed = Color(0xFFF47D6D),
    textPrimary = com.example.ui.ds.PaletteB.TextPrimary,
    textSecondary = com.example.ui.ds.PaletteB.TextSecondary,
    heroTintTop = Color(0x3007091C),
    heroTintBottom = Color(0xEC07091C),
    heroSecondaryAccent = com.example.ui.ds.PaletteB.AccentBlue, // Ember-light; the gold tint is phased out
    heroDrawableRes = R.drawable.img_vibe_eq_cyan,
    ambientGlow = Color(0x1A8B5CF6),         // Subtle ember ambient tint
    surfaceBorderRim = Color(0x14FFFFFF),
    dockSurface = Color(0xF20D1028)
)

/**
 * Paper mode (29 Nov 2026, owner decision): a light reading mode for the
 * article reader ONLY — not a full light theme and not a theme picker; the
 * app stays dark-only everywhere else, and §47.13 stays DESCOPED for full
 * light mode. A warm printed page: Editorial Paper #EEE9DF (experience
 * direction §10 — aligned 29 Nov 2026 from the paper-mode staging value
 * cream #F5EFE3; the paper-mode toggle, persistence and S-06 guard are
 * untouched), deep ink text #0E1513 (brand ink). Every text pair is
 * WCAG 2.1 AA (4.5:1) on every paper surface — re-verified on #EEE9DF
 * (lowest: print amber 4.97:1 on elevated, pill tints 4.72–5.20:1; full
 * table in files/experience-direction/staging/nav-design/nav-design-notes.md)
 * The paper tests in ThemeContrastTest read paperVibePalette() directly, so they
 * assert against the shipped #EEE9DF (audit G10, 2 Dec 2026, Instinct; the old
 * #F5EFE3 note was stale).
 * The accents are darkened print versions of the stage amber/green/gold/red so
 * accent-as-text (drop cap, kicker, pills, translation) still passes on
 * paper. The photo opening stage keeps its dark scrim (imprintStage* stay
 * dark), so the stage headline never sits on cream.
 */
fun paperVibePalette(): VibePalette = VibePalette(
    isDark = false,
    // Cream paper approved by the owner 3 Dec 2026 (was cool white F2F3FF).
    canvasBg = Color(0xFFEEE9DF),        // Editorial Paper, cream — reading environments (§10)
    cardSurface = Color(0xFFEEE9DF),     // Deeper paper (drawer, cards)
    elevatedSurface = Color(0xFFE6DABD), // Paper rail/track
    imprintStageBg = Color(0xFF0C0E10),  // Photo stage stays dark
    imprintStageSurface = Color(0xFF171A1D),
    imprintStageText = Color(0xFFF2F3FF),
    imprintStageSubtext = stageSilver,
    borderStroke = Color(0xFFD5C9AC),    // Paper hairline (decorative, 1.43:1)
    // Violet replacements for the warm tokens (owner approved, colour board 5, 3 Dec 2026; was print amber 7C5110 / print gold 6B5412 / F5D9A8 / 147C5110).
    // 3 Dec 2026 (Instinct, CI fix): the board values 6A4CE0 / 8B5CF6 failed
    // ThemeContrastTest on paper (6A4CE0 4.09:1 and 8B5CF6 ~3.2:1 on the 0.10
    // pill tint, AA is 4.5:1). Deepened to the nearest passing violets:
    // 5C3BC8 (worst pair 5.14:1) and 6636D6 (worst pair 4.89:1).
    primaryAccent = Color(0xFF5C3BC8),   // Deep violet on cream — 5.95:1
    onPrimaryAccent = Color(0xFFEEE9DF), // Cream on deep violet — 5.95:1
    secondaryAccent = Color(0xFF5F584A), // Warm stone (dark mirrors this: secondary == textSecondary)
    onSecondaryAccent = Color(0xFFF2F3FF), // Editorial Paper on warm stone — 5.82:1
    tertiaryAccent = Color(0xFF37632B),  // Print green
    goldAccent = Color(0xFF6636D6),      // Accent violet — 5.29:1 on cream
    warningRed = Color(0xFFA02C22),      // Print red
    textPrimary = Color(0xFF0E1513),     // Deep ink
    textSecondary = Color(0xFF5F584A),   // Warm stone — 5.82:1 on Editorial Paper
    heroTintTop = Color(0x300E1116),
    heroTintBottom = Color(0xEC0E1116),
    heroSecondaryAccent = Color(0xFFC9B8FF), // Light lavender on the dark stage
    heroDrawableRes = R.drawable.img_vibe_eq_cyan,
    ambientGlow = Color(0x147A5CFF),     // Violet glow, dialed low
    surfaceBorderRim = Color(0x40FFFFFF),
    dockSurface = Color(0xF2EDE3CC)
)

/**
 * Returns high-contrast foreground color (Carbon Black vs Crisp White) for any accent pill/button.
 */
fun contentColorOnAccent(accent: Color): Color {
    val luminance = 0.299f * accent.red + 0.587f * accent.green + 0.114f * accent.blue
    return if (luminance > 0.56f) Color(0xFF090B0F) else Color.White
}
