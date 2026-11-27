package com.example.ai

import kotlinx.coroutines.flow.toList
import kotlinx.coroutines.runBlocking
import org.json.JSONObject
import org.junit.Assert.assertThrows
import org.junit.Test
import java.io.IOException

class GeminiLiveSessionQueueTest {
    @Test
    fun responseQueueOverflowClosesSessionInsteadOfGrowingWithoutBound() {
        val session = GeminiLiveSession(queueCapacity = 1)
        session.emit(JSONObject().put("chunk", 1))
        session.emit(JSONObject().put("chunk", 2))

        assertThrows(IOException::class.java) {
            runBlocking {
                session.receive().toList()
            }
        }
    }
}
