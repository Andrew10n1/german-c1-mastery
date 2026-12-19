package com.example.ui.screens

import androidx.test.ext.junit.runners.AndroidJUnit4
import androidx.test.platform.app.InstrumentationRegistry
import com.example.data.curriculum.DiktatBankLoader
import com.example.data.curriculum.HoerbuchLoader
import java.util.concurrent.CountDownLatch
import java.util.concurrent.TimeUnit
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith

/** Production decoder/cursor boundary on bundled recordings; no network, mic or audibility claim. */
@RunWith(AndroidJUnit4::class)
class LocalDiktatAudioDeviceTest {
    private val runner get() = InstrumentationRegistry.getInstrumentation()
    private val context get() = runner.targetContext.applicationContext

    @Test fun existingHumanRecordingsReachTheirEndButMissingAssetsNeverUnlock() {
        val bank = DiktatBankLoader.load(context).first()
        val book = hoerbuchDiktatItems(HoerbuchLoader.load(context)).first { it.sentence.startMs > 0 }
        val successfulEvents = listOf(DiktatAudioState.Loading, DiktatAudioState.Playing, DiktatAudioState.Heard)
        assertEquals("Tatoeba ${bank.id}", successfulEvents, play(DiktatAudioCue("${DiktatBankLoader.AUDIO_DIR}/${bank.audioFile}")))
        assertEquals("LibriVox ${book.clip.id}, ${book.sentence.startMs}..${book.sentence.endMs}", successfulEvents,
            play(DiktatAudioCue("${HoerbuchLoader.DIR}/${book.clip.audioFile}", book.sentence.startMs, book.sentence.endMs)))
        assertEquals(listOf(DiktatAudioState.Loading, DiktatAudioState.Failed),
            play(DiktatAudioCue("${DiktatBankLoader.AUDIO_DIR}/missing-test-recording.mp3")))
    }

    private fun play(cue: DiktatAudioCue): List<DiktatAudioState> {
        val terminal = CountDownLatch(1)
        val events = mutableListOf<DiktatAudioState>()
        val audio = LocalDiktatAudio(context)
        try {
            runner.runOnMainSync {
                audio.play(cue) { event ->
                    events.add(event)
                    if (event == DiktatAudioState.Heard || event == DiktatAudioState.Failed) terminal.countDown()
                }
            }
            assertTrue("No terminal receipt for ${cue.path}", terminal.await(24, TimeUnit.SECONDS))
            return events.toList()
        } finally {
            runner.runOnMainSync { audio.stop() }
        }
    }
}
