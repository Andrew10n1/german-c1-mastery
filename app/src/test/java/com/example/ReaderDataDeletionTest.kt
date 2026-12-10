package com.example

import androidx.datastore.preferences.core.edit
import androidx.test.core.app.ApplicationProvider
import com.example.data.settings.ReaderPrefs
import com.example.data.settings.clearReaderData
import com.example.data.settings.readerDataStore
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.runBlocking
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import com.example.SonareRobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(SonareRobolectricTestRunner::class)
@Config(sdk = [35])
class ReaderDataDeletionTest {
    @Test
    fun clearReaderDataRemovesBookmarksAndNotes() = runBlocking {
        val context = ApplicationProvider.getApplicationContext<android.content.Context>()
        val key = "https://example.org/article"
        context.readerDataStore.edit { prefs ->
            prefs[ReaderPrefs.bookmark(key)] = true
            prefs[ReaderPrefs.notes(key)] = "private note"
        }
        assertTrue(context.readerDataStore.data.first()[ReaderPrefs.bookmark(key)] == true)

        context.clearReaderData()

        val after = context.readerDataStore.data.first()
        assertNull(after[ReaderPrefs.bookmark(key)])
        assertNull(after[ReaderPrefs.notes(key)])
    }
}
