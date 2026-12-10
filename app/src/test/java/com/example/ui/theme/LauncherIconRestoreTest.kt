package com.example.ui.theme

import android.content.ComponentName
import android.content.pm.PackageManager
import androidx.test.core.app.ApplicationProvider
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner

@RunWith(RobolectricTestRunner::class)
class LauncherIconRestoreTest {
    private val context get() = ApplicationProvider.getApplicationContext<android.content.Context>()

    @Test fun restoresTheStandardAliasAfterAThemedSwitchDisabledIt() {
        val pm = context.packageManager
        val cn = ComponentName(context.packageName, LauncherIconRestore.STANDARD_ALIAS)
        pm.setComponentEnabledSetting(cn, PackageManager.COMPONENT_ENABLED_STATE_DISABLED, PackageManager.DONT_KILL_APP)
        assertTrue(LauncherIconRestore.restoreStandard(context))
        assertFalse(pm.getComponentEnabledSetting(cn) == PackageManager.COMPONENT_ENABLED_STATE_DISABLED)
    }

    @Test fun manifestHasExactlyOneLauncherAlias() {
        val manifest = java.io.File("src/main/AndroidManifest.xml").readText()
        assertTrue(manifest.contains("android:name=\".IconDefault\""))
        listOf("IconZinnober", "IconLagune", "IconSafran").forEach {
            assertFalse("retired alias $it still declared", manifest.contains(".$it"))
        }
        assertEquals(1, Regex("android:enabled=\"true\"\\s+android:exported=\"true\"\\s+android:icon").findAll(manifest).count())
    }
}
