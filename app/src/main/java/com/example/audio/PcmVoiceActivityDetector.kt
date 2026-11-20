package com.example.audio

import java.util.ArrayDeque
import kotlin.math.sqrt

data class VoiceActivityFrame(
    val isSpeech: Boolean,
    val speechStarted: Boolean,
    val speechEnded: Boolean,
    val captureFrames: List<ByteArray>,
    val voicedSamples: Int = 0
)

class PcmVoiceActivityDetector(
    private val onsetFramesRequired: Int = 2,
    private val silenceFramesToEnd: Int = 10,
    private val preRollFrames: Int = 3,
    private val baseStartThreshold: Float = 0.025f,
    private val baseStopThreshold: Float = 0.015f
) {
    private val preRoll = ArrayDeque<ByteArray>()
    private var noiseFloor = 0.004f
    private var onsetFrames = 0
    private var onsetCandidateSamples = 0
    private var silenceFrames = 0
    private var inSpeech = false

    init {
        require(onsetFramesRequired > 0)
        require(silenceFramesToEnd > 0)
        require(preRollFrames >= 0)
        require(baseStartThreshold > baseStopThreshold)
    }

    @Synchronized
    fun process(pcm16Mono: ByteArray): VoiceActivityFrame {
        if (pcm16Mono.size < 2) {
            return VoiceActivityFrame(inSpeech, false, false, emptyList())
        }
        val rms = rms(pcm16Mono)
        val sampleCount = pcm16Mono.size / 2
        val startThreshold = maxOf(baseStartThreshold, noiseFloor * 3f)
        val stopThreshold = maxOf(baseStopThreshold, noiseFloor * 1.8f)
        val aboveStart = rms >= startThreshold

        if (!inSpeech && !aboveStart && onsetFrames == 0) {
            noiseFloor = (noiseFloor * 0.95f + rms * 0.05f).coerceIn(0.001f, 0.05f)
        }

        if (!inSpeech) {
            if (aboveStart) {
                onsetFrames++
                onsetCandidateSamples += sampleCount
                if (preRollFrames > 0) {
                    if (preRoll.size == preRollFrames) preRoll.removeFirst()
                    preRoll.addLast(pcm16Mono.copyOf())
                }
                if (onsetFrames < onsetFramesRequired) {
                    return VoiceActivityFrame(false, false, false, emptyList())
                }
                inSpeech = true
                silenceFrames = 0
                return VoiceActivityFrame(
                    isSpeech = true,
                    speechStarted = true,
                    speechEnded = false,
                    captureFrames = preRoll.toList().ifEmpty { listOf(pcm16Mono.copyOf()) },
                    voicedSamples = onsetCandidateSamples
                ).also {
                    preRoll.clear()
                    onsetFrames = 0
                    onsetCandidateSamples = 0
                }
            }
            onsetFrames = 0
            onsetCandidateSamples = 0
            if (preRollFrames > 0) {
                if (preRoll.size == preRollFrames) preRoll.removeFirst()
                preRoll.addLast(pcm16Mono.copyOf())
            }
            return VoiceActivityFrame(false, false, false, emptyList())
        }

        if (rms >= stopThreshold) {
            silenceFrames = 0
            return VoiceActivityFrame(true, false, false, listOf(pcm16Mono.copyOf()), sampleCount)
        }

        silenceFrames++
        if (silenceFrames >= silenceFramesToEnd) {
            inSpeech = false
            silenceFrames = 0
            onsetFrames = 0
            onsetCandidateSamples = 0
            preRoll.clear()
            return VoiceActivityFrame(false, false, true, emptyList())
        }
        return VoiceActivityFrame(true, false, false, listOf(pcm16Mono.copyOf()))
    }

    @Synchronized
    fun reset() {
        preRoll.clear()
        onsetFrames = 0
        onsetCandidateSamples = 0
        silenceFrames = 0
        inSpeech = false
    }

    private fun rms(pcm: ByteArray): Float {
        val sampleCount = pcm.size / 2
        var sumSquares = 0.0
        for (index in 0 until sampleCount) {
            val low = pcm[index * 2].toInt() and 0xFF
            val high = pcm[index * 2 + 1].toInt()
            val sample = ((high shl 8) or low) / 32768.0
            sumSquares += sample * sample
        }
        return sqrt(sumSquares / sampleCount).toFloat()
    }
}
