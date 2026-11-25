package com.example.audio

import kotlinx.coroutines.runBlocking
import org.junit.Assert.assertFalse
import org.junit.Assert.assertSame
import org.junit.Assert.assertTrue
import org.junit.Test

class StreamingAudioQueueTest {
    @Test
    fun queueIsBoundedAndEndsWithMarker() {
        val queue = StreamingAudioQueue(capacity = 1)
        val audio = floatArrayOf(0.1f, 0.2f)
        assertTrue(queue.offer(audio, timeoutMillis = 0))
        assertFalse(queue.offer(floatArrayOf(0.3f), timeoutMillis = 0))
        assertSame(audio, queue.take())
        queue.finish()
        assertTrue(queue.take().isEmpty())
    }

    @Test
    fun pipelineFlushesFinalWindow() = runBlocking {
        val queue = StreamingAudioQueue(capacity = 2)
        val audio = floatArrayOf(0.1f)
        assertTrue(queue.offer(audio, timeoutMillis = 0))
        queue.finish()
        val receivedFinal = mutableListOf<Boolean>()
        val results = mutableListOf<TranscriptionResult>()

        processStreamingAudio(
            queue = queue,
            transcribe = { chunk, isLast ->
                receivedFinal += isLast
                if (isLast) TranscriptionResult(text = "final") else TranscriptionResult()
            },
            onResult = results::add,
            onError = { error("Unexpected: $it") }
        )

        assertTrue(receivedFinal == listOf(false, true))
        assertTrue(results.single().text == "final")
    }
}
