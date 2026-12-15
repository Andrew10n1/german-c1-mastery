package com.example

import androidx.test.ext.junit.runners.AndroidJUnit4
import com.example.ui.theme.forceAnimationsUnderRobolectric
import com.example.ui.theme.renderAnimationsStatic
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith

/**
 * Proves on the emulator that the static-frame guard is active under the instrumented
 * runner and that the motion-verification escape hatch still works (15 Dec 2026).
 */
@RunWith(AndroidJUnit4::class)
class InstrumentationStaticFramesDeviceTest {

    @Test
    fun staticFramesAreActiveUnderTheTestRunner() {
        assertTrue(
            "StaticFramesTestRunner must request static frames for instrumented runs",
            renderAnimationsStatic
        )
    }

    @Test
    fun escapeHatchStillHonored() {
        forceAnimationsUnderRobolectric = true
        try {
            assertFalse(renderAnimationsStatic)
        } finally {
            forceAnimationsUnderRobolectric = false
        }
    }
}
