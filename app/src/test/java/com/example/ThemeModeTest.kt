package com.example

import com.example.ui.theme.ThemeMode
import com.example.ui.theme.appVibePalette
import com.example.ui.theme.darkVibePalette
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

/** §47.13: dark-only identity — stored "light"/"system" values migrate to dark rendering. */
class ThemeModeTest {

    @Test fun `theme modes map from ids with dark-only migration`() {
        assertEquals(ThemeMode.SYSTEM, ThemeMode.fromId(null))
        assertEquals(ThemeMode.DARK, ThemeMode.fromId("dark"))
        assertEquals(ThemeMode.SYSTEM, ThemeMode.fromId("light"))
        assertEquals(ThemeMode.SYSTEM, ThemeMode.fromId("garbage"))
    }

    @Test fun `palette is always dark (no light theme anymore)`() {
        val p = appVibePalette()
        assertTrue(p.isDark)
        assertEquals(darkVibePalette().canvasBg, p.canvasBg)
        assertTrue(appVibePalette(false).isDark)
    }
}
