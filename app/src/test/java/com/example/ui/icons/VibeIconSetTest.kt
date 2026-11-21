package com.example.ui.icons

import com.example.ui.theme.AppVibeTheme
import org.junit.Assert.assertEquals
import org.junit.Test

class VibeIconSetTest {
    @Test
    fun everyThemeProvidesEveryAppIcon() {
        AppVibeTheme.entries.forEach { theme ->
            assertEquals(
                AppIcon.entries.toSet(),
                iconSetFor(theme).icons.keys
            )
        }
    }

    @Test
    fun appIconCountMatchesCurrentSet() {
        assertEquals(31, AppIcon.entries.size)
    }
}
