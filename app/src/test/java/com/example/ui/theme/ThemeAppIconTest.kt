package com.example.ui.theme

import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class ThemeAppIconTest {
    @Test fun toggleOffAlwaysUsesDefaultIcon() {
        AccentStyle.entries.forEach {
            assertEquals("com.example.IconDefault", ThemeAppIcon.targetAlias(it, useThemeIcon = false))
        }
    }

    @Test fun toggleOnUsesOneDistinctAliasPerTheme() {
        val aliases = AccentStyle.entries.map { ThemeAppIcon.targetAlias(it, true) }
        assertEquals(AccentStyle.entries.size, aliases.toSet().size)
        assertTrue(aliases.all { it.startsWith("com.example.Icon") })
    }

    @Test fun manifestDeclaresEveryAliasAndOnlyDefaultIsEnabled() {
        val manifest = java.io.File("src/main/AndroidManifest.xml").readText()
        AccentStyle.entries.forEach {
            val short = ThemeAppIcon.aliasFor(it).removePrefix("com.example")
            assertTrue("missing alias $short", manifest.contains("android:name=\"$short\""))
        }
        assertEquals(1, Regex("android:enabled=\"true\"\\s+android:exported=\"true\"\\s+android:icon").findAll(manifest).count())
    }
}
