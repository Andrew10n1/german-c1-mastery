package com.example.ui.ds

import androidx.compose.ui.graphics.Color

/**
 * Palette B (Andrew, 3 Dec 2026 12:24): blue/violet on deep navy. Values copied from the
 * owner's spec relayed by Main; Lane N call sites use these until the shared token owner
 * lands the central palette, then this object can alias it.
 */
object PaletteB {
    val BgBase = Color(0xFF07091C)
    val BgTop = Color(0xFF171238)
    val BgMid = Color(0xFF0A0D24)
    val CardSurface = Color(0xFF14173A)
    val ElevatedSurface = Color(0xFF1B1E47)
    val BorderStroke = Color(0xFF2E3366)
    val TextPrimary = Color(0xFFF2F3FF)
    val TextSecondary = Color(0xFFB7BAD8) // softer grey-lavender (owner approved, colour board 2, 3 Dec 2026; was E9EAFF)
    val InkOnLight = Color(0xFF14163A)
    val AccentBlue = Color(0xFF5B6CFF)
    val AccentViolet = Color(0xFF8B5CF6)
    val AccentVioletLight = Color(0xFF9D8CFF)
    val GlowLavender = Color(0xFFB48CFF)
    val PrimaryFill = Color(0xFF7A5CFF)
}
