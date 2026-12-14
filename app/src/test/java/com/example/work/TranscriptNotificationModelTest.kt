package com.example.work

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class TranscriptNotificationModelTest {
    @Test fun transcribingShowsWholePercentAndTitle() {
        val s = TranscriptNotificationModel.of("TRANSCRIBING", 0.425f, "Folge 12")
        assertEquals(42, s.percent)
        assertEquals("Auf diesem Gerät transkribiert: 42 % · Folge 12", s.text)
        assertEquals(TranscriptNotificationModel.TITLE, s.title)
    }

    @Test fun downloadAndDecodeStepsAreIndeterminate() {
        assertNull(TranscriptNotificationModel.of("MODEL_DOWNLOAD", null, "x").percent)
        assertEquals("Folge wird geladen · x", TranscriptNotificationModel.of("AUDIO_DOWNLOAD", 0.5f, "x").text)
        assertEquals("Audio wird vorbereitet · x", TranscriptNotificationModel.of("DECODING", null, "x").text)
        assertNull(TranscriptNotificationModel.of("SOMETHING_NEW", null, "x").percent)
    }

    @Test fun percentHandlesUnknownAndOutOfRange() {
        assertNull(TranscriptNotificationModel.percentOf(null))
        assertNull(TranscriptNotificationModel.percentOf(-1f))
        assertNull(TranscriptNotificationModel.percentOf(Float.NaN))
        assertEquals(100, TranscriptNotificationModel.percentOf(1.7f))
        assertEquals(0, TranscriptNotificationModel.percentOf(0f))
    }

    @Test fun blankTitleFallsBack() {
        assertTrue(TranscriptNotificationModel.of("TRANSCRIBING", 0.1f, "  ").text.endsWith("Podcast-Folge"))
    }

    @Test fun repaintOnlyWhenTextChanges() {
        val a = TranscriptNotificationModel.of("TRANSCRIBING", 0.101f, "x")
        val b = TranscriptNotificationModel.of("TRANSCRIBING", 0.109f, "x")
        val c = TranscriptNotificationModel.of("TRANSCRIBING", 0.5f, "x")
        assertFalse(TranscriptNotificationModel.shouldUpdate(a, b))
        assertTrue(TranscriptNotificationModel.shouldUpdate(b, c))
        assertTrue(TranscriptNotificationModel.shouldUpdate(null, a))
    }
}
