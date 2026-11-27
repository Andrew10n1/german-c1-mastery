package com.example.ui.theme

import androidx.compose.ui.graphics.Color
import org.junit.Assert.assertTrue
import org.junit.Test
import kotlin.math.max
import kotlin.math.min
import kotlin.math.pow

/**
 * Computed WCAG 2.1 contrast for the Focus Stage tokens, so a palette edit that
 * quietly drops body text below AA fails the build instead of shipping.
 * Ratios: 4.5:1 for body text, 3.0:1 for large text and UI glyphs.
 */
class ThemeContrastTest {

    private val palette = darkVibePalette()

    private fun channel(c: Float): Double =
        if (c <= 0.03928f) c / 12.92 else ((c + 0.055) / 1.055).pow(2.4)

    private fun luminance(color: Color): Double =
        0.2126 * channel(color.red) + 0.7152 * channel(color.green) + 0.0722 * channel(color.blue)

    private fun ratio(foreground: Color, background: Color): Double {
        val a = luminance(foreground)
        val b = luminance(background)
        return (max(a, b) + 0.05) / (min(a, b) + 0.05)
    }

    private fun assertContrast(name: String, fg: Color, bg: Color, minimum: Double) {
        val actual = ratio(fg, bg)
        assertTrue(
            "$name is ${"%.2f".format(actual)}:1, below the required ${"%.1f".format(minimum)}:1",
            actual >= minimum
        )
    }

    @Test
    fun bodyTextPassesAaOnEveryBaseSurface() {
        val surfaces = mapOf(
            "canvasBg" to palette.canvasBg,
            "cardSurface" to palette.cardSurface,
            "elevatedSurface" to palette.elevatedSurface,
            "imprintStageBg" to palette.imprintStageBg,
            "imprintStageSurface" to palette.imprintStageSurface
        )
        for ((surfaceName, surface) in surfaces) {
            assertContrast("textPrimary on $surfaceName", palette.textPrimary, surface, 4.5)
            assertContrast("textSecondary on $surfaceName", palette.textSecondary, surface, 4.5)
        }
    }

    @Test
    fun accentAndStatusColorsPassAa() {
        val base = palette.cardSurface
        assertContrast("primaryAccent on cardSurface", palette.primaryAccent, base, 4.5)
        assertContrast("goldAccent on cardSurface", palette.goldAccent, base, 4.5)
        assertContrast("tertiaryAccent on cardSurface", palette.tertiaryAccent, base, 4.5)
        assertContrast("warningRed on cardSurface", palette.warningRed, base, 4.5)
        assertContrast("imprintStageText on stage", palette.imprintStageText, palette.imprintStageBg, 4.5)
        assertContrast("imprintStageSubtext on stage", palette.imprintStageSubtext, palette.imprintStageBg, 4.5)
    }

    @Test
    fun inkOnFilledButtonsPassesAa() {
        assertContrast("onPrimaryAccent on primaryAccent", palette.onPrimaryAccent, palette.primaryAccent, 4.5)
        assertContrast("onSecondaryAccent on secondaryAccent", palette.onSecondaryAccent, palette.secondaryAccent, 4.5)
    }

    @Test
    fun decorativeBorderStaysVisibleWithoutCarryingText() {
        assertContrast("borderStroke on canvasBg", palette.borderStroke, palette.canvasBg, 1.2)
    }
}
