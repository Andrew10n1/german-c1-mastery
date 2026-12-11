package com.example.ui.ds

import androidx.compose.ui.graphics.Color

/**
 * Palette B (Andrew, 3 Dec 2026 12:24): blue/violet on deep navy. Values copied from the
 * owner's spec relayed by Main; Lane N call sites use these until the shared token owner
 * lands the central palette, then this object can alias it.
 */
object PaletteB {
    val BgBase = SonareColor.Canvas
    val BgTop = SonareColor.Top
    val BgMid = SonareColor.Surface1
    val CardSurface = SonareColor.Surface1
    val ElevatedSurface = SonareColor.Surface2
    val BorderStroke = Color(0xFF41414F)
    val TextPrimary = SonareColor.TextPrimary
    val TextSecondary = SonareColor.TextSecondary
    val InkOnLight = SonareColor.OnAccent
    val AccentBlue = Color(0xFF8D98F3)
    val AccentViolet = SonareColor.Accent
    val AccentVioletLight = SonareColor.AccentText
    val GlowLavender = Color(0xFFD4BDFF)
    val PrimaryFill = SonareColor.Accent

    /**
     * Antique Gold #D2A452 (owner's exact brand value, experience-direction 29 Nov 2026).
     * 6 Dec 2026 (Berlin, Instinct, Main ruling): NOT a selectable accent — the accent
     * themes stay retired (owner decision 2 Dec 2026) and violet governs. Gold is a fixed
     * semantic highlight only: streaks, mastery, achievements, premium moments, sparingly.
     * WCAG 2.1 AA on palette B surfaces (computed with the ThemeContrastTest math):
     * accent-as-text 8.9:1 canvas / 7.9:1 card / 7.3:1 elevated, dark ink on gold 8.8:1,
     * gold on gold@0.14-over-card tint 6.0:1 — every bar passes with margin.
     */
    val AchievementGold = SonareColor.Gold // alias of Sonare tokens v1 (identical value)
}
