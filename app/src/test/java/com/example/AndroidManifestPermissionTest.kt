package com.example

import org.junit.Assert.assertTrue
import org.junit.Test
import java.io.File

class AndroidManifestPermissionTest {
    @Test
    fun focusStageHapticsHaveRequiredVibrationPermission() {
        val manifest = File("src/main/AndroidManifest.xml").readText()
        assertTrue(
            "Vibrator.vibrate requires android.permission.VIBRATE",
            manifest.contains("android.permission.VIBRATE")
        )
    }
}
