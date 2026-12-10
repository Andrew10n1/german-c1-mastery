package com.example.ui.components

import androidx.compose.ui.graphics.Color
import com.example.data.settings.ReadingModeStore
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import kotlin.math.max
import kotlin.math.min
import kotlin.math.pow

/**
 * WCAG 2.1 contrast for the reading-mode palettes (merge-lane review, 10 Dec 2026): the sepia
 * muted token sat at ~4.4:1 on paper when the feature landed; these checks lock every reading
 * text token at AA (4.5:1) so a palette edit fails the build instead of shipping dim text.
 */
class ReadingModeContrastTest {

    private fun channel(c: Float): Double =
        if (c <= 0.03928f) c / 12.92 else ((c + 0.055) / 1.055).pow(2.4)

    private fun luminance(color: Color): Double =
        0.2126 * channel(color.red) + 0.7152 * channel(color.green) + 0.0722 * channel(color.blue)

    private fun ratio(foreground: Color, background: Color): Double {
        val a = luminance(foreground)
        val b = luminance(background)
        return (max(a, b) + 0.05) / (min(a, b) + 0.05)
    }

    private fun assertContrast(name: String, fg: Color, bg: Color) {
        val actual = ratio(fg, bg)
        assertTrue("$name is ${"%.2f".format(actual)}:1, below the required 4.5:1", actual >= 4.5)
    }

    @Test
    fun standardModeKeepsScreenColorsUntouched() {
        assertNull(readingModeColors(ReadingModeStore.MODE_STANDARD))
        assertNull(readingModeColors(-1))
        assertNull(readingModeColors(99))
    }

    @Test
    fun sepiaTextPassesAaOnBothSurfaces() {
        val c = readingModeColors(ReadingModeStore.MODE_SEPIA)!!
        assertContrast("sepia text on background", c.text, c.background)
        assertContrast("sepia text on surface", c.text, c.surface)
        assertContrast("sepia textMuted on background", c.textMuted, c.background)
        assertContrast("sepia textMuted on surface", c.textMuted, c.surface)
    }

    @Test
    fun amoledTextPassesAaOnBothSurfaces() {
        val c = readingModeColors(ReadingModeStore.MODE_AMOLED)!!
        assertContrast("amoled text on background", c.text, c.background)
        assertContrast("amoled text on surface", c.text, c.surface)
        assertContrast("amoled textMuted on background", c.textMuted, c.background)
        assertContrast("amoled textMuted on surface", c.textMuted, c.surface)
    }

}
