package com.example.audio

import android.media.AudioFormat
import android.media.MediaCodec
import android.media.MediaExtractor
import android.media.MediaFormat
import android.os.SystemClock
import kotlinx.coroutines.currentCoroutineContext
import kotlinx.coroutines.ensureActive
import java.io.File
import java.nio.ByteOrder

/** Decode audio into fixed-size Whisper chunks without retaining the whole episode in memory. */
object PodcastPcmDecoder {
    private const val OUTPUT_SAMPLE_RATE = WHISPER_SAMPLE_RATE
    private const val CHUNK_SECONDS = 120

    suspend fun decodeChunks(
        file: File,
        deadlineMs: Long = Long.MAX_VALUE,
        onChunk: suspend (PcmChunk, totalDurationMs: Long) -> Unit
    ): Long {
        val extractor = MediaExtractor()
        var codec: MediaCodec? = null
        try {
            extractor.setDataSource(file.absolutePath)
            val track = (0 until extractor.trackCount).firstOrNull {
                extractor.getTrackFormat(it).getString(MediaFormat.KEY_MIME)?.startsWith("audio/") == true
            } ?: error("Keine unterstützte Audiospur")
            val format = extractor.getTrackFormat(track)
            require(format.containsKey(MediaFormat.KEY_DURATION)) { "Audiodauer nicht überprüfbar" }
            val totalDurationMs = format.getLong(MediaFormat.KEY_DURATION) / 1_000L
            require(totalDurationMs > 0) { "Audiodauer nicht überprüfbar" }
            extractor.selectTrack(track)
            val decoder = MediaCodec.createDecoderByType(requireNotNull(format.getString(MediaFormat.KEY_MIME)))
            codec = decoder
            decoder.configure(format, null, null, 0); decoder.start()
            var rate = format.getInteger(MediaFormat.KEY_SAMPLE_RATE)
            var channels = format.getInteger(MediaFormat.KEY_CHANNEL_COUNT)
            var encoding = AudioFormat.ENCODING_PCM_16BIT
            var inputEnded = false
            var outputEnded = false
            val chunks = PcmChunkAccumulator(OUTPUT_SAMPLE_RATE * CHUNK_SECONDS)
            val coroutineContext = currentCoroutineContext()
            suspend fun emit(sample: Float) {
                coroutineContext.ensureActive()
                if (deadlineMs != Long.MAX_VALUE) {
                    require(SystemClock.elapsedRealtime() < deadlineMs) { "KI-Transkription: Zeitlimit erreicht" }
                }
                chunks.append(sample)?.let { onChunk(it, totalDurationMs) }
            }
            var frames = 0L
            var emitted = 0L
            var previous = 0f
            var firstSampleRate: Int? = null
            val info = MediaCodec.BufferInfo()
            // Bug sweep 12 Dec 2026 (BA-24): with no deadline, a codec that never returns end-of-stream after the input
            // ended (corrupt stream) spun forever and held the exclusive transcription lock. Give up after 15 s of
            // empty output polls once the input is done.
            var idlePollsAfterInputEnd = 0
            while (!outputEnded) {
                coroutineContext.ensureActive()
                if (deadlineMs != Long.MAX_VALUE) {
                    require(SystemClock.elapsedRealtime() < deadlineMs) { "KI-Transkription: Zeitlimit erreicht" }
                }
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
                if (inputEnded && index == MediaCodec.INFO_TRY_AGAIN_LATER) {
                    idlePollsAfterInputEnd++
                    require(idlePollsAfterInputEnd < MAX_IDLE_POLLS_AFTER_INPUT_END) { "Audiospur endet nicht sauber" }
                } else if (index >= 0) {
                    idlePollsAfterInputEnd = 0
                }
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
                    val floats = encoding == AudioFormat.ENCODING_PCM_FLOAT
                    while (buffer.remaining() >= channels * bytes) {
                        var mono = 0f
                        repeat(channels) { mono += if (floats) buffer.float else buffer.short / 32768f }
                        mono /= channels
                        val position = frames++
                        while (emitted.toDouble() * rate / OUTPUT_SAMPLE_RATE <= position) {
                            val fraction = (
                                emitted.toDouble() * rate / OUTPUT_SAMPLE_RATE - (position - 1)
                            ).coerceIn(0.0, 1.0).toFloat()
                            emit((previous + fraction * (mono - previous)).coerceIn(-1f, 1f))
                            emitted++
                        }
                        previous = mono
                    }
                    outputEnded = info.flags and MediaCodec.BUFFER_FLAG_END_OF_STREAM != 0
                    decoder.releaseOutputBuffer(index, false)
                }
            }
            require(chunks.samplesEmitted >= OUTPUT_SAMPLE_RATE) { "Zu wenig Audio" }
            chunks.finish()?.let { onChunk(it, totalDurationMs) }
            return chunks.samplesEmitted * 1_000L / OUTPUT_SAMPLE_RATE
        } finally {
            runCatching { codec?.stop() }; codec?.release(); extractor.release()
        }
    }
}

/** 1,500 polls of 10 ms = 15 s without output after the input ended. */
private const val MAX_IDLE_POLLS_AFTER_INPUT_END = 1_500

const val WHISPER_SAMPLE_RATE = 16_000

data class PcmChunk(val startSample: Long, val samples: FloatArray)

class PcmChunkAccumulator(private val chunkSize: Int) {
    private val buffer = FloatArray(chunkSize)
    private var size = 0
    private var startSample = 0L
    var samplesEmitted: Long = 0
        private set

    init {
        require(chunkSize > 0)
    }

    fun append(sample: Float): PcmChunk? {
        buffer[size++] = sample
        samplesEmitted++
        return if (size == chunkSize) takeChunk() else null
    }

    fun finish(): PcmChunk? = if (size == 0) null else takeChunk()

    private fun takeChunk(): PcmChunk {
        val chunk = PcmChunk(startSample, buffer.copyOf(size))
        startSample += size
        size = 0
        return chunk
    }
}
