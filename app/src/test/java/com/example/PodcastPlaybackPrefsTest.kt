package com.example

import androidx.datastore.preferences.core.PreferenceDataStoreFactory
import com.example.data.settings.PodcastPlaybackPrefs
import kotlinx.coroutines.runBlocking
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotEquals
import org.junit.Rule
import org.junit.Test
import org.junit.rules.TemporaryFolder
import java.io.File

class PodcastPlaybackPrefsTest {
    @get:Rule
    val temporaryFolder = TemporaryFolder()

    @Test
    fun positionsRoundTripPerEpisodeAndDoNotCollideAcrossEpisodes() = runBlocking {
        val first = "https://example.org/podcast/episode-a.mp3"
        val second = "https://example.org/podcast/episode-b.mp3"
        assertNotEquals(PodcastPlaybackPrefs.positionKey(first), PodcastPlaybackPrefs.positionKey(second))
        val store = PreferenceDataStoreFactory.create(
            produceFile = { File(temporaryFolder.root, "podcast-positions.preferences_pb") }
        )
        PodcastPlaybackPrefs.write(store, first, 61_000L)
        PodcastPlaybackPrefs.write(store, second, 122_000L)
        assertEquals(61_000L, PodcastPlaybackPrefs.read(store, first))
        assertEquals(122_000L, PodcastPlaybackPrefs.read(store, second))
    }

    @Test
    fun missingEpisodeReadsAsZeroAndNegativeWritesClampToZero() = runBlocking {
        val store = PreferenceDataStoreFactory.create(
            produceFile = { File(temporaryFolder.root, "podcast-positions-2.preferences_pb") }
        )
        assertEquals(0L, PodcastPlaybackPrefs.read(store, "https://example.org/none.mp3"))
        PodcastPlaybackPrefs.write(store, "https://example.org/clamp.mp3", -500L)
        assertEquals(0L, PodcastPlaybackPrefs.read(store, "https://example.org/clamp.mp3"))
    }
}
