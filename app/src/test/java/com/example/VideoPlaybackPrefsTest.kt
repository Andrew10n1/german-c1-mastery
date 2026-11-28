package com.example

import androidx.datastore.preferences.core.PreferenceDataStoreFactory
import androidx.datastore.preferences.core.edit
import com.example.data.settings.VideoPlaybackPrefs
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.runBlocking
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotEquals
import org.junit.Rule
import org.junit.Test
import org.junit.rules.TemporaryFolder
import java.io.File

class VideoPlaybackPrefsTest {
    @get:Rule
    val temporaryFolder = TemporaryFolder()

    @Test
    fun collidingJavaStringHashesUseIndependentPlaybackPositions() = runBlocking {
        val firstResource = "Aa"
        val secondResource = "BB"
        assertEquals("Test inputs must exercise a real Java hash collision", firstResource.hashCode(), secondResource.hashCode())
        assertNotEquals(
            VideoPlaybackPrefs.positionKey(firstResource),
            VideoPlaybackPrefs.positionKey(secondResource)
        )

        val store = PreferenceDataStoreFactory.create(
            produceFile = { File(temporaryFolder.root, "video-positions.preferences_pb") }
        )
        // One edit transaction writes both keys: two back-to-back DataStore edits
        // trigger a Windows file-rename race in FileStorage (the second rename
        // fails when the first transaction's target still exists/locked).
        store.edit { prefs ->
            prefs[VideoPlaybackPrefs.positionKey(firstResource)] = 12_345L
            prefs[VideoPlaybackPrefs.positionKey(secondResource)] = 98_765L
        }

        assertEquals(12_345L, VideoPlaybackPrefs.read(store, firstResource))
        assertEquals(98_765L, VideoPlaybackPrefs.read(store, secondResource))
    }

    @Test
    fun readsLegacyPlaybackPositionWhenNoSha256ValueExists() = runBlocking {
        val resource = "https://example.org/lesson/video.m3u8"
        val store = PreferenceDataStoreFactory.create(
            produceFile = { File(temporaryFolder.root, "legacy-video-positions.preferences_pb") }
        )
        store.edit { it[VideoPlaybackPrefs.legacyPositionKey(resource)] = 45_000L }

        assertEquals(45_000L, VideoPlaybackPrefs.read(store, resource))
        assertEquals(null, store.data.first()[VideoPlaybackPrefs.positionKey(resource)])
    }
}
