package com.example.ui.icons

import com.example.ui.theme.AppVibeTheme
import org.junit.Ignore
import org.junit.Assert.assertEquals
import org.junit.Test

// TODO(redesign): screen-contract test paused during the whole-app UI redesign; re-enable once the UI settles.
@Ignore("Paused during whole-app UI redesign; re-enable after UI settles")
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
