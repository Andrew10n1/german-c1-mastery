package com.example

import com.example.ui.theme.ThemeMode
import com.example.ui.theme.appVibePalette
import com.example.ui.theme.darkVibePalette
import com.example.ui.theme.lightVibePalette
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

/** §47.13: genuine light mode with Dark/Light/System preference. */
class ThemeModeTest {

    @Test fun `theme modes map from ids with system default`() {
        assertEquals(ThemeMode.SYSTEM, ThemeMode.fromId(null))
        assertEquals(ThemeMode.DARK, ThemeMode.fromId("dark"))
        assertEquals(ThemeMode.LIGHT, ThemeMode.fromId("light"))
        assertEquals(ThemeMode.SYSTEM, ThemeMode.fromId("garbage"))
    }

    @Test fun `default palette stays dark (no golden-image churn)`() {
        val p = appVibePalette()
        assertTrue(p.isDark)
        assertEquals(darkVibePalette().canvasBg, p.canvasBg)
    }

    @Test fun `light palette is genuinely light with warm surfaces and charcoal text`() {
        val light = lightVibePalette()
        assertFalse(light.isDark)
        assertEquals(androidx.compose.ui.graphics.Color(0xFFF7F5EE), light.canvasBg)
        assertEquals(androidx.compose.ui.graphics.Color(0xFF1A1D20), light.textPrimary)
        assertEquals(androidx.compose.ui.graphics.Color(0xFFFFFDF7), light.cardSurface)
    }

    @Test fun `appVibePalette selects by mode flag`() {
        assertTrue(appVibePalette(true).isDark)
        assertFalse(appVibePalette(false).isDark)
    }
}
