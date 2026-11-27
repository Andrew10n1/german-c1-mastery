package com.example.ui.icons

import org.junit.Assert.assertEquals
import org.junit.Test

class VibeIconSetTest {
    @Test
    fun appIconSetProvidesEveryAppIcon() {
        assertEquals(
            AppIcon.entries.toSet(),
            appIconSet().icons.keys
        )
    }

    @Test
    fun appIconCountMatchesCurrentSet() {
        assertEquals(AppIcon.entries.size, appIconSet().icons.size)
    }
}
