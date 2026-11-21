package com.example.audio

import android.media.AudioFormat
import android.media.MediaCodec
import android.media.MediaExtractor
import android.media.MediaFormat
import android.os.SystemClock
import java.io.File
import java.nio.ByteOrder

/** Decode a complete bounded RSS audio file, downmix and resample to Whisper's 16kHz mono input. */
internal object PodcastPcmDecoder {
    fun decode(file: File, deadlineMs: Long): FloatArray {
        val extractor = MediaExtractor()
        var codec: MediaCodec? = null
        try {
            extractor.setDataSource(file.absolutePath)
            val track = (0 until extractor.trackCount).firstOrNull {
                extractor.getTrackFormat(it).getString(MediaFormat.KEY_MIME)?.startsWith("audio/") == true
            } ?: error("Keine unterstützte Audiospur")
            val format = extractor.getTrackFormat(track)
            require(format.containsKey(MediaFormat.KEY_DURATION)) { "Audiodauer nicht überprüfbar" }
            require(format.getLong(MediaFormat.KEY_DURATION) in 1..600_000_000L) { "Maximal 10 Minuten pro Folge in dieser Version" }
            extractor.selectTrack(track)
            val decoder = MediaCodec.createDecoderByType(requireNotNull(format.getString(MediaFormat.KEY_MIME)))
            codec = decoder
            decoder.configure(format, null, null, 0); decoder.start()
            var rate = format.getInteger(MediaFormat.KEY_SAMPLE_RATE)
            var channels = format.getInteger(MediaFormat.KEY_CHANNEL_COUNT)
            var encoding = AudioFormat.ENCODING_PCM_16BIT
            var inputEnded = false
            var outputEnded = false
            val output = FloatArray(16_000 * 600 + 1)
            var size = 0
            var frames = 0L
            var emitted = 0L
            var previous = 0f
            var firstSampleRate: Int? = null
            val info = MediaCodec.BufferInfo()
            while (!outputEnded) {
                require(SystemClock.elapsedRealtime() < deadlineMs) { "KI-Transkription: Zeitlimit erreicht" }
                if (!inputEnded) {
                    val index = decoder.dequeueInputBuffer(10_000)
                    if (index >= 0) {
                        val buffer = requireNotNull(decoder.getInputBuffer(index))
                        val count = extractor.readSampleData(buffer, 0)
                        if (count < 0) {
                            decoder.queueInputBuffer(index, 0, 0, 0, MediaCodec.BUFFER_FLAG_END_OF_STREAM); inputEnded = true
                        } else {
                            decoder.queueInputBuffer(index, 0, count, extractor.sampleTime, 0); extractor.advance()
                        }
                    }
                }
                val index = decoder.dequeueOutputBuffer(info, 10_000)
                if (index == MediaCodec.INFO_OUTPUT_FORMAT_CHANGED) {
                    val current = decoder.outputFormat
                    rate = current.getInteger(MediaFormat.KEY_SAMPLE_RATE)
                    channels = current.getInteger(MediaFormat.KEY_CHANNEL_COUNT)
                    encoding = if (current.containsKey(MediaFormat.KEY_PCM_ENCODING)) current.getInteger(MediaFormat.KEY_PCM_ENCODING) else AudioFormat.ENCODING_PCM_16BIT
                } else if (index >= 0) {
                    val buffer = requireNotNull(decoder.getOutputBuffer(index)).order(ByteOrder.nativeOrder())
                    buffer.position(info.offset); buffer.limit(info.offset + info.size)
                    require(rate in 8000..192000 && channels in 1..8)
                    if (firstSampleRate == null) firstSampleRate = rate
                    require(firstSampleRate == rate) { "Wechselnde Abtastrate nicht unterstützt" }
                    val bytes = when (encoding) { AudioFormat.ENCODING_PCM_FLOAT -> 4; AudioFormat.ENCODING_PCM_16BIT -> 2; else -> error("Nicht unterstütztes PCM-Format") }
                    while (buffer.remaining() >= channels * bytes) {
                        var mono = 0f
                        repeat(channels) { mono += if (bytes == 4) buffer.float else buffer.short / 32768f }
                        mono /= channels
                        val position = frames++
                        while (emitted.toDouble() * rate / 16000.0 <= position) {
                            require(size < 16_000 * 600) { "Audio überschreitet 10 Minuten" }
                            val fraction = (emitted.toDouble() * rate / 16000.0 - (position - 1)).coerceIn(0.0, 1.0).toFloat()
                            output[size++] = (previous + fraction * (mono - previous)).coerceIn(-1f, 1f); emitted++
                        }
                        previous = mono
                    }
                    outputEnded = info.flags and MediaCodec.BUFFER_FLAG_END_OF_STREAM != 0
                    decoder.releaseOutputBuffer(index, false)
                }
            }
            require(size >= 16000) { "Zu wenig Audio" }
            return output.copyOf(size)
        } finally {
            runCatching { codec?.stop() }; codec?.release(); extractor.release()
        }
    }
}
