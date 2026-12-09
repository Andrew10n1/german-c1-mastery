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

    @Test
    fun speechAndTtsEnginesAreVisibleUnderPackageVisibility() {
        val manifest = File("src/main/AndroidManifest.xml").readText()
        assertTrue(manifest.contains("<queries>"))
        assertTrue(manifest.contains("android.speech.RecognitionService"))
        assertTrue(manifest.contains("android.intent.action.TTS_SERVICE"))
    }
}
