package com.example.audio

import androidx.test.core.app.ApplicationProvider
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import java.io.File

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [35])
class PodcastOfflineStoreTest {

    private val context = ApplicationProvider.getApplicationContext<android.content.Context>()
    private val url = "https://example.com/podcast/folge-12.mp3"
    private lateinit var store: PodcastOfflineStore
    private lateinit var root: File

    @Before fun setUp() {
        store = PodcastOfflineStore(context)
        root = File(context.filesDir, "podcast-offline")
        root.deleteRecursively()
    }

    private fun plantCopy(head: ByteArray = byteArrayOf('I'.code.toByte(), 'D'.code.toByte(), '3'.code.toByte(), 4)) {
        val key = PodcastOfflineStore.keyFor(url)
        root.mkdirs()
        File(root, "$key.audio").writeBytes(head + ByteArray(100) { 7 })
        val meta = PodcastOfflineStore.OfflineEpisode(key, url, "Folge 12", "Testfunk", 104L, 1000L)
        File(root, "$key.json").writeText(meta.toJson().toString())
    }

    @Test fun keyIsStableAndUrlSpecific() {
        assertEquals(PodcastOfflineStore.keyFor(url), PodcastOfflineStore.keyFor(url))
        assertTrue(PodcastOfflineStore.keyFor(url) != PodcastOfflineStore.keyFor("$url?x=1"))
        assertEquals(32, PodcastOfflineStore.keyFor(url).length)
    }

    @Test fun nothingStoredMeansNothingToPlay() {
        assertNull(store.fileFor(url))
        assertNull(store.infoFor(url))
        assertTrue(store.list().isEmpty())
    }

    @Test fun plantedCopyIsFoundListedAndDeleted() {
        plantCopy()
        assertNotNull(store.fileFor(url))
        val info = store.infoFor(url)
        assertEquals("Folge 12", info?.title)
        assertEquals(104L, info?.bytes)
        assertEquals(1, store.list().size)
        assertTrue(store.delete(url))
        assertNull(store.fileFor(url))
        assertTrue(store.list().isEmpty())
    }

    @Test fun htmlDebrisIsNotServedAsAudio() {
        plantCopy(head = "<htm".toByteArray())
        assertNull(store.fileFor(url))
        assertNull(store.infoFor(url))
    }

    @Test fun metaWithoutAudioFileDoesNotList() {
        val key = PodcastOfflineStore.keyFor(url)
        root.mkdirs()
        val meta = PodcastOfflineStore.OfflineEpisode(key, url, "Geisterfolge", "Testfunk", 10L, 1000L)
        File(root, "$key.json").writeText(meta.toJson().toString())
        assertTrue(store.list().isEmpty())
    }

    @Test fun brokenMetaDoesNotCrash() {
        val key = PodcastOfflineStore.keyFor(url)
        root.mkdirs()
        File(root, "$key.audio").writeBytes(byteArrayOf(0xFF.toByte(), 0xFB.toByte(), 1, 2))
        File(root, "$key.json").writeText("kein json")
        assertNull(store.infoFor(url))
        assertTrue(store.list().isEmpty())
    }
}
