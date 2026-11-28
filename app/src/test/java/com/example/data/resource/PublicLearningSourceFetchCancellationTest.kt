package com.example.data.resource

import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.runBlocking
import kotlinx.coroutines.withTimeout
import okhttp3.Call
import okhttp3.Callback
import okhttp3.Request
import okhttp3.Response
import okio.Timeout
import org.junit.Assert.assertTrue
import org.junit.Test
import java.io.IOException
import java.util.concurrent.CountDownLatch
import java.util.concurrent.TimeUnit
import java.util.concurrent.atomic.AtomicBoolean

class PublicLearningSourceFetchCancellationTest {
    @Test
    fun coroutineCancellationCancelsTheUnderlyingHttpCall() = runBlocking {
        val call = BlockingCall()
        var coroutineWasCancelled = false
        try {
            withTimeout(50L) {
                PublicLearningSourceFetch.executeCancellable(call) {
                    throw AssertionError("A cancelled request must not consume a response body")
                }
            }
        } catch (_: CancellationException) {
            coroutineWasCancelled = true
        }

        call.joinCallback()
        assertTrue("The timeout must cancel the suspended request", coroutineWasCancelled)
        assertTrue("Cancellation must reach OkHttp Call.cancel()", call.wasCancelled.get())
    }

    private class BlockingCall : Call {
        val wasCancelled = AtomicBoolean(false)
        private val released = CountDownLatch(1)
        @Volatile private var callbackThread: Thread? = null
        @Volatile private var executed = false

        override fun request(): Request =
            Request.Builder().url("https://example.org/").build()

        override fun execute(): Response =
            throw UnsupportedOperationException("This fake only supports enqueue")

        override fun enqueue(responseCallback: Callback) {
            executed = true
            callbackThread = Thread {
                released.await()
                responseCallback.onFailure(this, IOException("Cancelled by test"))
            }.apply {
                isDaemon = true
                start()
            }
        }

        override fun cancel() {
            wasCancelled.set(true)
            released.countDown()
        }

        override fun isExecuted(): Boolean = executed
        override fun isCanceled(): Boolean = wasCancelled.get()
        override fun timeout(): Timeout = Timeout()
        override fun clone(): Call = BlockingCall()

        fun joinCallback() {
            callbackThread?.join(TimeUnit.SECONDS.toMillis(2))
        }
    }
}
