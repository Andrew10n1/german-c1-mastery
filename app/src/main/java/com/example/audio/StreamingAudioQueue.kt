package com.example.audio

import java.util.concurrent.ArrayBlockingQueue
import java.util.concurrent.TimeUnit

internal class StreamingAudioQueue(capacity: Int = 64) {
    private val chunks = ArrayBlockingQueue<FloatArray>(capacity)
    private val endOfAudio = FloatArray(0)

    fun offer(chunk: FloatArray, timeoutMillis: Long): Boolean =
        chunks.offer(chunk, timeoutMillis, TimeUnit.MILLISECONDS)

    fun take(): FloatArray = chunks.take()

    fun finish() {
        chunks.put(endOfAudio)
    }

    fun clear() {
        chunks.clear()
    }
}
