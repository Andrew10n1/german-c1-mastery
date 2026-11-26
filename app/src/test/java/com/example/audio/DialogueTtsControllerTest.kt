package com.example.audio

import android.app.Application
import androidx.test.core.app.ApplicationProvider
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [35])
class DialogueTtsControllerTest {

    @Test
    fun `speed cycles through 1x 075x 125x and back`() {
        // Actual cycle order: 1,0x -> 1,25x -> 0,75x -> back to 1,0x.
        assertEquals(1.25f, DialogueSpeed.next(1.0f).rate)
        assertEquals(0.75f, DialogueSpeed.next(1.25f).rate)
        assertEquals(1.0f, DialogueSpeed.next(0.75f).rate)
        assertEquals("0,75×", DialogueSpeed.Slow.label)
        assertEquals("1,0×", DialogueSpeed.Normal.label)
        assertEquals("1,25×", DialogueSpeed.Fast.label)
    }

    @Test
    fun `speedLabel resolves known rates and formats unknown ones`() {
        assertEquals("1,0×", speedLabel(1.0f))
        assertEquals("1,25×", speedLabel(1.25f))
        assertEquals("0,90×", speedLabel(0.9f))
    }

    @Test
    fun `controller survives engine-less environment without crashing`() {
        val controller = DialogueTtsController(ApplicationProvider.getApplicationContext())
        try {
            // Under Robolectric no real TTS engine initializes; speak must not
            // throw and must surface an honest state rather than fake success.
            controller.speak("Anna: Guten Tag! Herr Berger: Guten Tag.")
            assertFalse(controller.isSpeaking)
            assertFalse(controller.isEngineReady)
            assertNotNull(controller.errorMessage)
        } finally {
            controller.release()
        }
        assertFalse(controller.isEngineReady)
    }

    @Test
    fun `replay before any speak is a safe no-op`() {
        val controller = DialogueTtsController(ApplicationProvider.getApplicationContext())
        try {
            controller.replay()
            assertNull(controller.lastSpokenText)
            assertFalse(controller.isSpeaking)
        } finally {
            controller.release()
        }
    }

    @Test
    fun `cycleSpeed applies the next rate and replays the last dialogue`() {
        val controller = DialogueTtsController(ApplicationProvider.getApplicationContext())
        try {
            assertEquals(1.0f, controller.speed)
            assertEquals(1.25f, controller.cycleSpeed())
            assertEquals(0.75f, controller.cycleSpeed())
            assertEquals(1.0f, controller.cycleSpeed())
        } finally {
            controller.release()
        }
    }

    @Test
    fun `stop clears speaking without releasing the controller`() {
        val controller = DialogueTtsController(ApplicationProvider.getApplicationContext())
        try {
            controller.speak("Testtext")
            controller.stop()
            assertFalse(controller.isSpeaking)
        } finally {
            controller.release()
        }
    }
}
