package com.example.audio

import android.media.MediaCodec
import android.media.MediaExtractor
import android.media.MediaFormat
import android.media.MediaMuxer
import java.io.File
import java.nio.ByteBuffer

/**
 * Cuts the audio track of [mediaUrl] between [startMs] and [endMs] into an .m4a file without re-encoding
 * (10 Dec 2026, watch mode). Works for AAC audio in MP4/M4A/HLS-less direct media. Returns false when the
 * source has no AAC audio track or cannot be read; the caller then keeps the card with its time range only.
 * Blocking: call from Dispatchers.IO.
 */
object AudioClipCutter {
    fun cut(mediaUrl: String, startMs: Long, endMs: Long, out: File): Boolean {
        if (endMs <= startMs) return false
        val extractor = MediaExtractor()
        var muxer: MediaMuxer? = null
        val tmp = File(out.parentFile, out.name + ".tmp")
        return try {
            extractor.setDataSource(mediaUrl)
            val track = (0 until extractor.trackCount).firstOrNull { i ->
                extractor.getTrackFormat(i).getString(MediaFormat.KEY_MIME) == MediaFormat.MIMETYPE_AUDIO_AAC
            } ?: return false
            extractor.selectTrack(track)
            val format = extractor.getTrackFormat(track)
            extractor.seekTo(startMs * 1000, MediaExtractor.SEEK_TO_PREVIOUS_SYNC)
            tmp.parentFile?.mkdirs()
            muxer = MediaMuxer(tmp.absolutePath, MediaMuxer.OutputFormat.MUXER_OUTPUT_MPEG_4)
            val outTrack = muxer.addTrack(format)
            muxer.start()
            val buffer = ByteBuffer.allocate(256 * 1024)
            val info = MediaCodec.BufferInfo()
            var written = 0
            var firstUs = -1L
            while (true) {
                val size = extractor.readSampleData(buffer, 0)
                if (size < 0) break
                val tUs = extractor.sampleTime
                if (tUs > endMs * 1000) break
                if (tUs >= startMs * 1000) {
                    if (firstUs < 0) firstUs = tUs
                    info.set(0, size, tUs - firstUs, MediaCodec.BUFFER_FLAG_KEY_FRAME)
                    muxer.writeSampleData(outTrack, buffer, info)
                    written++
                }
                extractor.advance()
            }
            muxer.stop()
            muxer.release()
            muxer = null
            if (written == 0) { tmp.delete(); return false }
            out.delete()
            tmp.renameTo(out)
        } catch (e: Exception) {
            runCatching { muxer?.release() }
            tmp.delete()
            false
        } finally {
            extractor.release()
        }
    }
}
