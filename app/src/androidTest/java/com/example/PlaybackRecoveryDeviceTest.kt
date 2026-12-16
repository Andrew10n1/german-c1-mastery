package com.example

import androidx.compose.ui.test.hasContentDescription
import androidx.compose.ui.test.hasTestTag
import androidx.compose.ui.test.junit4.createAndroidComposeRule
import androidx.compose.ui.test.onAllNodesWithText
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.performClick
import androidx.test.ext.junit.runners.AndroidJUnit4
import androidx.test.platform.app.InstrumentationRegistry
import com.example.domain.engine.VideoSourcePolicy
import com.example.ui.components.VideoLearningPlayer
import com.example.ui.theme.GermanC1Theme
import java.net.InetAddress
import java.net.ServerSocket
import java.net.Socket
import java.util.concurrent.atomic.AtomicInteger
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import kotlin.concurrent.thread

/**
 * Exercises the real playback recovery wiring in VideoLearningPlayer (16 Dec 2026)
 * against a loopback mock: a refused first response (HTTP 416, the recurring Wikimedia
 * shape) and a silently frozen first response (headers, no body; the feed_mp4 stall
 * shape). Each must trigger exactly one automatic rebuild that then plays. Emulator
 * evidence of player behavior and request counts; not proof of audible audio.
 */
@RunWith(AndroidJUnit4::class)
class PlaybackRecoveryDeviceTest {

    @get:Rule val compose = createAndroidComposeRule<MainActivity>()

    @After fun resetSeam() {
        VideoSourcePolicy.loopbackDirectMediaForTesting = false
    }

    private class LoopbackMediaServer(private val bytes: ByteArray) {
        val requests = AtomicInteger(0)
        @Volatile var refuseFirst = false
        @Volatile var stallFirst = false
        private var server: ServerSocket? = null

        fun start(): Int {
            val socket = ServerSocket(0, 4, InetAddress.getByName("127.0.0.1"))
            server = socket
            thread(isDaemon = true) {
                while (!socket.isClosed) {
                    val client = runCatching { socket.accept() }.getOrNull() ?: break
                    handle(client)
                }
            }
            return socket.localPort
        }

        private fun handle(client: Socket) {
            thread(isDaemon = true) {
                runCatching {
                    client.soTimeout = 30_000
                    val input = client.getInputStream()
                    val buffer = ByteArray(8192)
                    input.read(buffer) // request line + headers; one read is enough for ExoPlayer's small GET
                    val number = requests.incrementAndGet()
                    val out = client.getOutputStream()
                    when {
                        refuseFirst && number == 1 -> {
                            out.write("HTTP/1.1 416 Requested Range Not Satisfiable\r\nContent-Length: 0\r\nConnection: close\r\n\r\n".toByteArray())
                            out.flush()
                        }
                        stallFirst && number == 1 -> {
                            // Drip-feed: one byte every 4 s. ExoPlayer's ~8 s read timeout never
                            // fires (so the network-timeout retry path stays quiet), playback never
                            // starts, and the position stays frozen - the exact stall shape.
                            out.write("HTTP/1.1 200 OK\r\nContent-Type: audio/mpeg\r\nContent-Length: ${bytes.size}\r\n\r\n".toByteArray())
                            out.flush()
                            repeat(20) {
                                Thread.sleep(4_000)
                                runCatching { out.write(0); out.flush() }
                            }
                        }
                        else -> {
                            out.write("HTTP/1.1 200 OK\r\nContent-Type: audio/mpeg\r\nContent-Length: ${bytes.size}\r\n\r\n".toByteArray())
                            out.write(bytes)
                            out.flush()
                        }
                    }
                }
                runCatching { client.close() }
            }
        }

        fun stop() {
            runCatching { server?.close() }
        }
    }

    private fun drivePlayer(server: LoopbackMediaServer, port: Int) {
        // Isolate the pathway assertions from earlier SonareVideo lines in the same boot
        // (16 Dec 2026, run 49748334570: the walk's own Wikimedia 416/retry lines sat in
        // the buffer and made both pathway checks see the other trigger).
        InstrumentationRegistry.getInstrumentation().uiAutomation
            .executeShellCommand("logcat -c").close()
        VideoSourcePolicy.loopbackDirectMediaForTesting = true
        compose.activity.runOnUiThread {
            compose.activity.findViewById<android.view.ViewGroup>(android.R.id.content).getChildAt(0)
                .let { it as? androidx.compose.ui.platform.ComposeView }?.setContent {
                    GermanC1Theme {
                        VideoLearningPlayer(
                            resourceUrl = "https://example.org/recovery-test",
                            title = "Recovery test",
                            directVideoUrl = "http://127.0.0.1:$port/clip.mp3",
                            watchMode = false,
                            showSourcePill = false,
                            showOpenLink = false
                        )
                    }
                }
        }
        compose.waitUntil(30_000) {
            compose.onAllNodes(hasTestTag("video_play_pause")).fetchSemanticsNodes().isNotEmpty()
        }
        compose.onNodeWithTag("video_play_pause").performClick()
    }

    private fun sonareVideoLog(): String {
        val fd = InstrumentationRegistry.getInstrumentation().uiAutomation
            .executeShellCommand("logcat -d -s SonareVideo:W")
        return android.os.ParcelFileDescriptor.AutoCloseInputStream(fd).bufferedReader().readText()
    }

    private fun awaitRecoveredPlayback(server: LoopbackMediaServer) {
        // The first attempt fails or freezes; exactly one automatic rebuild follows and plays.
        compose.waitUntil(45_000) { server.requests.get() >= 2 }
        compose.waitUntil(45_000) {
            compose.onAllNodes(hasTestTag("video_play_pause") and hasContentDescription("Pause"))
                .fetchSemanticsNodes().isNotEmpty()
        }
        assertEquals("exactly one refused/frozen attempt plus the recovered one", 2, server.requests.get())
        compose.onAllNodesWithText("Das hat gerade nicht geklappt", substring = true)
            .fetchSemanticsNodes().also { assertTrue("no error line after recovery", it.isEmpty()) }
    }

    private fun assertPathway(expectStallWatchdog: Boolean) {
        val log = sonareVideoLog()
        if (expectStallWatchdog) {
            assertTrue("watchdog trigger must be logged: $log", log.contains("playback stall without error"))
            org.junit.Assert.assertFalse("no http retry pathway: $log", log.contains("refused stream"))
        } else {
            assertTrue("http refusal must be logged: $log", log.contains("ERROR_CODE_IO_BAD_HTTP_STATUS"))
            assertTrue("refusal retry must be logged: $log", log.contains("refused stream"))
            org.junit.Assert.assertFalse("no watchdog pathway: $log", log.contains("playback stall without error"))
        }
    }

    @Test fun refusedStreamIsRebuiltOnceAndPlays() {
        val context = InstrumentationRegistry.getInstrumentation().targetContext
        val bytes = context.assets.open("aussprache/mp3/De-Österreich.mp3").use { it.readBytes() }
        assertTrue("bundled mp3 fixture must be non-trivial", bytes.size > 10_000)
        val server = LoopbackMediaServer(bytes)
        server.refuseFirst = true
        val port = server.start()
        try {
            drivePlayer(server, port)
            awaitRecoveredPlayback(server)
            assertPathway(expectStallWatchdog = false)
        } finally {
            server.stop()
        }
    }

    @Test fun frozenStreamIsRebuiltOnceAndPlays() {
        val context = InstrumentationRegistry.getInstrumentation().targetContext
        val bytes = context.assets.open("aussprache/mp3/De-Österreich.mp3").use { it.readBytes() }
        val server = LoopbackMediaServer(bytes)
        server.stallFirst = true
        val port = server.start()
        try {
            drivePlayer(server, port)
            awaitRecoveredPlayback(server)
            assertPathway(expectStallWatchdog = true)
        } finally {
            server.stop()
        }
    }
}
