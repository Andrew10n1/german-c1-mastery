package com.example.ui.screens

import android.app.Application
import androidx.datastore.preferences.core.edit
import com.example.SonareRobolectricTestRunner
import com.example.audio.GeminiLiveVoiceController
import com.example.audio.LiveConnectionState
import com.example.audio.LiveRoleplayPersona
import com.example.data.settings.ContentPrefs
import com.example.data.settings.contentDataStore
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.cancel
import kotlinx.coroutines.runBlocking
import kotlinx.coroutines.test.StandardTestDispatcher
import kotlinx.coroutines.test.TestCoroutineScheduler
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RuntimeEnvironment
import org.robolectric.annotation.Config

@OptIn(ExperimentalCoroutinesApi::class)
@RunWith(SonareRobolectricTestRunner::class)
@Config(sdk = [35], application = Application::class)
class GeminiLiveSpeakingPreflightTest {
    @Test fun leavingOrChangingPersonaCancelsAQueuedStartBeforeConsentIsRead() {
        val context = RuntimeEnvironment.getApplication()
        runBlocking {
            context.contentDataStore.edit { it[ContentPrefs.VOICE_RECORDING_CONSENT] = false }
        }
        val clock = TestCoroutineScheduler()
        val scope = CoroutineScope(SupervisorJob() + StandardTestDispatcher(clock))
        val live = GeminiLiveVoiceController(context, scope)
        try {
            // A non-cancelled attempt hits the real denied-consent branch, without connecting or asking Android for audio.
            live.startLiveRoleplay()
            val deadline = System.nanoTime() + 5_000_000_000L
            while (!live.liveConsentRequired && System.nanoTime() < deadline) {
                clock.runCurrent()
                Thread.sleep(5)
            }
            assertTrue(live.liveConsentRequired)
            assertEquals(LiveConnectionState.IDLE, live.connectionState)

            live.clearLiveConsentRequired()
            live.selectPersona(LiveRoleplayPersona.ESSLINGEN_DAILY)
            live.startLiveRoleplay()
            live.stopSession()
            clock.runCurrent()
            assertFalse(live.liveConsentRequired)
            assertNull(live.errorMessage)
            assertEquals(LiveConnectionState.IDLE, live.connectionState)

            live.startLiveRoleplay()
            live.selectPersona(LiveRoleplayPersona.MERCEDES_RD)
            clock.runCurrent()
            assertFalse(live.liveConsentRequired)
            assertNull(live.errorMessage)
            assertEquals(LiveRoleplayPersona.MERCEDES_RD, live.activePersona)
        } finally {
            live.release()
            scope.cancel()
        }
    }
}
