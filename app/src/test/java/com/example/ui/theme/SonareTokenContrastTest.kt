package com.example.ui.theme

import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.compositeOver
import com.example.ui.ds.SonareColor
import org.junit.Assert.assertTrue
import org.junit.Test
import kotlin.math.max
import kotlin.math.min
import kotlin.math.pow

/**
 * Accessibility pass (12 Dec 2026): WCAG 2.1 contrast for the current SonareColor tokens (the redesign's palette),
 * on every surface they are used on. ThemeContrastTest still covers the older VibePalette. A token edit that drops
 * body text below 4.5:1 now fails the build instead of shipping.
 */
class SonareTokenContrastTest {

    private fun channel(c: Float): Double = if (c <= 0.03928f) c / 12.92 else ((c + 0.055) / 1.055).pow(2.4)

    private fun luminance(color: Color): Double =
        0.2126 * channel(color.red) + 0.7152 * channel(color.green) + 0.0722 * channel(color.blue)

    private fun ratio(fg: Color, bg: Color): Double {
        val a = luminance(fg)
        val b = luminance(bg)
        return (max(a, b) + 0.05) / (min(a, b) + 0.05)
    }

    private fun assertContrast(name: String, fg: Color, bg: Color, minimum: Double) {
        val opaqueFg = if (fg.alpha < 1f) fg.compositeOver(bg) else fg
        val actual = ratio(opaqueFg, bg)
        assertTrue("$name is ${"%.2f".format(actual)}:1, below ${"%.1f".format(minimum)}:1", actual >= minimum)
    }

    private val surfaces = mapOf(
        "Canvas" to SonareColor.Canvas,
        "Top" to SonareColor.Top,
        "Surface1" to SonareColor.Surface1,
        "Surface2" to SonareColor.Surface2,
        "Surface3" to SonareColor.Surface3,
        "AccentWash on Surface1" to SonareColor.AccentWash.compositeOver(SonareColor.Surface1),
        "ChipOnPhoto over white" to SonareColor.ChipOnPhoto.compositeOver(Color.White)
    )

    @Test
    fun everyTextTokenPassesAaOnEverySurface() {
        val texts = mapOf(
            "TextPrimary" to SonareColor.TextPrimary,
            "TextSecondary" to SonareColor.TextSecondary,
            "TextTertiary" to SonareColor.TextTertiary,
            "AccentText" to SonareColor.AccentText,
            "SuccessText" to SonareColor.SuccessText,
            "ErrorText" to SonareColor.ErrorText,
            "Gold" to SonareColor.Gold
        )
        for ((t, fg) in texts) for ((s, bg) in surfaces) assertContrast("$t on $s", fg, bg, 4.5)
    }

    @Test
    fun inkOnAccentFillsPassesAa() {
        assertContrast("OnAccent on Accent", SonareColor.OnAccent, SonareColor.Accent, 4.5)
        assertContrast("OnAccent on AccentPressed", SonareColor.OnAccent, SonareColor.AccentPressed, 4.5)
        assertContrast("White on AccentDeep", Color.White, SonareColor.AccentDeep, 4.5)
    }

    @Test
    fun accentGlyphsAndControlsPassNonTextContrast() {
        // WCAG 1.4.11: icons, focus rings and control fills need 3:1 against what is next to them.
        for ((s, bg) in surfaces) assertContrast("Accent glyph on $s", SonareColor.Accent, bg, 3.0)
        assertContrast("Error glyph on Canvas", SonareColor.Error, SonareColor.Canvas, 3.0)
        assertContrast("Success glyph on Canvas", SonareColor.Success, SonareColor.Canvas, 3.0)
    }

    @Test
    fun whitePlaceholderFloorPassesAa() {
        // Placeholders and hints written as white-at-alpha: 0.55 is the lowest alpha that still reads at 4.5:1 on the
        // lightest surface; the two placeholders that sat at 0.40 / 0.45 were raised to 0.6 in this pass.
        for ((s, bg) in surfaces.filterKeys { it.startsWith("Surface") || it == "Canvas" || it == "Top" }) {
            assertContrast("White@0.55 on $s", Color.White.copy(alpha = 0.55f), bg, 4.5)
        }
    }
}
