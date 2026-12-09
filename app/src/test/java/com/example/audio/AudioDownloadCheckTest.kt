package com.example.audio

import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import java.io.File

class AudioDownloadCheckTest {
    private fun bytes(vararg v: Int) = ByteArray(v.size) { v[it].toByte() }

    @Test fun acceptsCommonAudioSignatures() {
        assertTrue(AudioDownloadCheck.looksLikeAudio("ID3\u0004\u0000\u0000".toByteArray(Charsets.ISO_8859_1)))
        assertTrue(AudioDownloadCheck.looksLikeAudio(bytes(0xFF, 0xFB, 0x90, 0x00)))
        assertTrue(AudioDownloadCheck.looksLikeAudio("OggS\u0000\u0002".toByteArray(Charsets.ISO_8859_1)))
        assertTrue(AudioDownloadCheck.looksLikeAudio(bytes(0, 0, 0, 0x20) + "ftypM4A ".toByteArray()))
    }

    @Test fun rejectsHtmlAndTinyBodies() {
        assertFalse(AudioDownloadCheck.looksLikeAudio("<!DOCTYPE html><html>".toByteArray()))
        assertFalse(AudioDownloadCheck.looksLikeAudio("  <html>consent".toByteArray()))
        assertFalse(AudioDownloadCheck.looksLikeAudio(bytes(1, 2)))
        assertFalse(AudioDownloadCheck.looksLikeAudio(ByteArray(0)))
    }

    @Test fun fileCheckReadsTheHead() {
        val dir = File(System.getProperty("java.io.tmpdir"), "adc-${System.nanoTime()}").apply { mkdirs() }
        val html = File(dir, "a.audio").apply { writeText("<html>captcha</html>") }
        val mp3 = File(dir, "b.audio").apply { writeBytes(bytes(0x49, 0x44, 0x33, 3, 0, 0, 0)) }
        try {
            assertFalse(AudioDownloadCheck.looksLikeAudio(html))
            assertTrue(AudioDownloadCheck.looksLikeAudio(mp3))
            assertFalse(AudioDownloadCheck.looksLikeAudio(File(dir, "missing")))
        } finally { dir.deleteRecursively() }
    }

    @Test fun decoderRejectionsAreUnusableAudio() {
        assertTrue(AudioDownloadCheck.isUnusableAudioError(IllegalStateException("Keine unterstützte Audiospur")))
        assertFalse(AudioDownloadCheck.isUnusableAudioError(IllegalStateException("Whisper-Transkription fehlgeschlagen")))
    }
}
