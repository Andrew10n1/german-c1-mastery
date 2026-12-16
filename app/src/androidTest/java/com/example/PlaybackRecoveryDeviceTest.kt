package com.example

import android.net.ConnectivityManager
import androidx.compose.ui.semantics.SemanticsProperties
import androidx.compose.ui.semantics.getOrNull
import androidx.compose.ui.test.hasContentDescription
import androidx.compose.ui.test.hasTestTag
import androidx.compose.ui.test.junit4.createAndroidComposeRule
import androidx.compose.ui.test.onAllNodesWithText
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.performClick
import androidx.media3.common.Player
import androidx.media3.common.util.UnstableApi
import androidx.media3.ui.PlayerView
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
import org.junit.Before
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import kotlin.concurrent.thread

/**
 * Exercises the real playback recovery wiring in VideoLearningPlayer (16 Dec 2026)
 * against loopback only: publisher rate-limit handling and healthy playback that has
 * already advanced before it freezes. Request counts and player state, not audible audio.
 */
@RunWith(AndroidJUnit4::class)
class PlaybackRecoveryDeviceTest {

    @get:Rule val compose = createAndroidComposeRule<MainActivity>()

    @Before fun requireOfflineEmulator() {
        val context = InstrumentationRegistry.getInstrumentation().targetContext
        val connectivity = checkNotNull(context.getSystemService(ConnectivityManager::class.java))
        assertNull("loopback evidence must not have an active device network", connectivity.activeNetwork)
    }

    @After fun resetSeam() {
        VideoSourcePolicy.loopbackDirectMediaForTesting = false
    }

    private class LoopbackMediaServer(
        private val bytes: ByteArray,
        private val mimeType: String = "audio/mpeg"
    ) {
        val requests = AtomicInteger(0)
        val offsets = java.util.concurrent.CopyOnWriteArrayList<Int>()
        var responseCodes = emptyList<Int>()
        var stallFirst = false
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
                    val reader = client.getInputStream().bufferedReader()
                    val request = reader.readLine() ?: return@runCatching
                    check(request.startsWith("GET "))
                    var offset = 0
                    while (true) {
                        val header = reader.readLine().orEmpty()
                        if (header.isEmpty()) break
                        if (header.startsWith("Range: bytes=", ignoreCase = true)) {
                            offset = header.substringAfter('=').substringBefore('-').toInt()
                        }
                    }
                    offsets.add(offset)
                    val number = requests.incrementAndGet()
                    val out = client.getOutputStream()
                    val code = responseCodes.getOrNull(number - 1)
                    if (code != null) {
                        out.write("HTTP/1.1 $code Mock response\r\nContent-Length: 0\r\nConnection: close\r\n\r\n".toByteArray())
                        out.flush()
                        return@runCatching
                    }
                    val status = if (offset == 0) "200 OK" else "206 Partial Content"
                    val range = if (offset == 0) "" else "Content-Range: bytes $offset-${bytes.lastIndex}/${bytes.size}\r\n"
                    out.write("HTTP/1.1 $status\r\nContent-Type: $mimeType\r\n${range}Content-Length: ${bytes.size - offset}\r\nConnection: close\r\n\r\n".toByteArray())
                    if (stallFirst && number == 1) {
                        // Six seconds of valid MP3 first. Keep the socket alive without letting playback advance.
                        val prefix = 24_000
                        out.write(bytes, offset, prefix - offset)
                        out.flush()
                        for (i in prefix until prefix + 32) {
                            Thread.sleep(2_000)
                            out.write(bytes[i].toInt())
                            out.flush()
                        }
                    } else {
                        out.write(bytes, offset, bytes.size - offset)
                        out.flush()
                    }
                }
                runCatching { client.close() }
            }
        }

        fun stop() {
            runCatching { server?.close() }
        }
    }

    private fun drivePlayer(port: Int, filename: String = "clip.mp3", beforePlay: () -> Unit = {}) {
        VideoSourcePolicy.loopbackDirectMediaForTesting = true
        compose.activity.runOnUiThread {
            compose.activity.findViewById<android.view.ViewGroup>(android.R.id.content).getChildAt(0)
                .let { it as? androidx.compose.ui.platform.ComposeView }?.setContent {
                    GermanC1Theme {
                        VideoLearningPlayer(
                            // The app intentionally persists by resource URL. Distinct fixtures must start at zero.
                            resourceUrl = "https://example.org/recovery-test/$filename/$port",
                            title = "Recovery test",
                            directVideoUrl = "http://127.0.0.1:$port/$filename",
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
        beforePlay()
        compose.onNodeWithTag("video_play_pause").performClick()
    }

    @androidx.annotation.OptIn(markerClass = [UnstableApi::class])
    private fun playerFromView(view: android.view.View): Player? {
        if (view is PlayerView) return view.player
        if (view is android.view.ViewGroup) {
            for (i in 0 until view.childCount) {
                playerFromView(view.getChildAt(i))?.let { return it }
            }
        }
        return null
    }

    private fun sonareVideoLog(): List<String> {
        val fd = InstrumentationRegistry.getInstrumentation().uiAutomation
            .executeShellCommand("logcat -d --pid=${android.os.Process.myPid()} -s SonareVideo:W")
        return android.os.ParcelFileDescriptor.AutoCloseInputStream(fd).bufferedReader().useLines { lines ->
            lines.filter { " W SonareVideo:" in it }.toList()
        }
    }

    private fun elapsedSeconds(): Long? {
        val timer = compose.onAllNodes(hasTestTag("video_elapsed"), useUnmergedTree = true)
            .fetchSemanticsNodes().firstOrNull() ?: return null
        val text = timer.config.getOrNull(SemanticsProperties.Text)?.firstOrNull()?.text ?: return null
        val segments = text.substringBefore(" / ").split(':').map { it.toLongOrNull() ?: return null }
        return segments.fold(0L) { time, segment -> time * 60 + segment }
    }

    private fun fixture(filename: String = "tone.mp3"): ByteArray = InstrumentationRegistry.getInstrumentation()
        .context.assets.open("playback/$filename").use { it.readBytes() }

    @Test fun initial429MakesNoAutomaticRetry() = assertRateLimitStopsRequests(listOf(429))

    @Test fun retry416Then429DoesNotWakeTheStallWatchdog() = assertRateLimitStopsRequests(listOf(416, 429))

    private fun assertRateLimitStopsRequests(codes: List<Int>) {
        val server = LoopbackMediaServer(fixture("test-pattern.webm"), "video/webm").apply { responseCodes = codes }
        val baseline = sonareVideoLog().size
        val port = server.start()
        try {
            drivePlayer(port, "test-pattern.webm")
            fun unavailable() = compose.onAllNodesWithText("Der Anbieter begrenzt gerade den Zugriff.", substring = true)
                .fetchSemanticsNodes().isNotEmpty()
            compose.waitUntil(30_000) { unavailable() }
            android.os.SystemClock.sleep(11_000) // beyond the complete stall-watchdog detection window
            assertTrue("unavailable state remains", unavailable())
            val log = sonareVideoLog().drop(baseline).joinToString("\n")
            assertTrue("429 observed in this test: $log", log.contains("Response code: 429"))
            assertEquals("no watchdog rebuild after terminal 429: $log", 0, Regex("playback stall without error").findAll(log).count())
            assertEquals("only the mock responses in this scenario were requested", codes.size, server.requests.get())
            android.util.Log.i("RecoveryProof", "PASS 429 responses=$codes requests=${server.requests.get()} watchdog=0")
        } finally {
            server.stop()
        }
    }

    @Test fun generatedWebmPlaysSeeksAndContinuesWithRadiosOff() {
        val server = LoopbackMediaServer(fixture("test-pattern.webm"), "video/webm")
        val baseline = sonareVideoLog().size
        val port = server.start()
        try {
            lateinit var player: Player
            val rendered = AtomicInteger()
            drivePlayer(port, "test-pattern.webm") {
                compose.runOnUiThread {
                    player = checkNotNull(playerFromView(compose.activity.findViewById(android.R.id.content)))
                    player.addListener(object : Player.Listener {
                        override fun onRenderedFirstFrame() { rendered.incrementAndGet() }
                    })
                }
            }
            // Read the app-owned player, not the auto-hiding clock overlay. The player and
            // its Android video surface are the production ones; only the input is loopback.
            fun position(): Long = compose.runOnUiThread { player.currentPosition }
            compose.waitUntil(15_000) { position() >= 1_000L }
            val beforeSeek = position()
            assertTrue("initial playback must precede the seek target: $beforeSeek", beforeSeek < 8_000L)
            val framesBeforeSeek = rendered.get()
            compose.runOnUiThread { player.seekTo(12_000L) }
            compose.waitUntil(12_000) { position() >= 14_000L && rendered.get() > framesBeforeSeek }
            val continued = position()
            val dimensions = compose.runOnUiThread { player.videoSize }
            assertEquals("decoded video width", 160, dimensions.width)
            assertEquals("decoded video height", 96, dimensions.height)
            val log = sonareVideoLog().drop(baseline).joinToString("\n")
            org.junit.Assert.assertFalse("WebM playback and seek must not need recovery: $log",
                log.contains("playback error") || log.contains("playback stall without error"))
            assertTrue("loopback stream is the only source", server.requests.get() > 0)
            android.util.Log.i("RecoveryProof", "PASS synthetic VP8 WebM beforeMs=$beforeSeek seekMs=12000 continuedMs=$continued rendered=${rendered.get()} size=${dimensions.width}x${dimensions.height} offsets=${server.offsets}")
        } finally {
            server.stop()
        }
    }

    @Test fun progressedPlaybackStallsThenRecoversOnce() {
        val server = LoopbackMediaServer(fixture()).apply { stallFirst = true }
        val baseline = sonareVideoLog().size
        val port = server.start()
        try {
            drivePlayer(port)
            compose.waitUntil(20_000) {
                server.requests.get() == 1 && compose.onAllNodes(hasTestTag("video_play_pause") and hasContentDescription("Pause"))
                    .fetchSemanticsNodes().isNotEmpty()
            }
            compose.waitUntil(30_000) { server.requests.get() >= 2 }
            val log = sonareVideoLog().drop(baseline).joinToString("\n")
            val stalls = Regex("""playback stall without error; one automatic rebuild \(position=([0-9]+)\)""").findAll(log).toList()
            assertEquals("exactly one watchdog rebuild: $log", 1, stalls.size)
            val position = stalls.single().groupValues[1].toLong()
            assertTrue("must freeze after playback really advanced, not during initial buffering: $log", position > 0)
            org.junit.Assert.assertFalse("no HTTP error triggered recovery: $log", log.contains("playback error"))
            // Initial playback already hid the controls. Reopen them without touching play or seek.
            // Sampling five seconds after the second HTTP request avoids reading a restored offset as movement.
            android.os.SystemClock.sleep(5_000)
            if (elapsedSeconds() == null) compose.onNodeWithTag("video_stage").performClick()
            compose.waitUntil(12_000) { (elapsedSeconds() ?: 0L) >= position / 1_000L + 2L }
            val resumedSeconds = checkNotNull(elapsedSeconds())
            val offsets = server.offsets.toList()
            // The rebuilt extractor may fetch byte zero to sniff the format before seeking
            // to the resume position. That nonzero range is not another player rebuild.
            assertTrue("initial load and bounded resume range expected: $offsets", offsets == listOf(0, 0) ||
                (offsets.size in 2..3 && offsets.dropLast(1).all { it == 0 } && offsets.last() > 0))
            val finalLog = sonareVideoLog().drop(baseline).joinToString("\n")
            assertEquals("one watchdog rebuild throughout the observation: $finalLog", 1,
                Regex("playback stall without error").findAll(finalLog).count())
            org.junit.Assert.assertFalse("no HTTP error during recovery: $finalLog", finalLog.contains("playback error"))
            android.util.Log.i("RecoveryProof", "PASS progressed stall positionMs=$position resumedSeconds=$resumedSeconds offsets=$offsets watchdog=1")
        } finally {
            server.stop()
        }
    }
}
