package com.example.data.settings

import androidx.test.core.app.ApplicationProvider
import com.example.SonareRobolectricTestRunner
import org.junit.Assert.assertEquals
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.annotation.Config

/** Reading-mode persistence (merge-lane review, 10 Dec 2026): the choice round-trips and garbage falls back. */
@RunWith(SonareRobolectricTestRunner::class)
@Config(sdk = [35])
class ReadingModeStoreTest {

    @Before
    fun wipe() {
        ApplicationProvider.getApplicationContext<android.content.Context>()
            .getSharedPreferences(ReadingModeStore.PREFS, android.content.Context.MODE_PRIVATE)
            .edit().clear().commit()
    }

    @Test
    fun explicitChoiceRoundTrips() {
        val context = ApplicationProvider.getApplicationContext<android.content.Context>()
        assertEquals(ReadingModeStore.MODE_STANDARD, ReadingModeStore.mode(context))
        ReadingModeStore.setMode(context, ReadingModeStore.MODE_SEPIA)
        assertEquals(ReadingModeStore.MODE_SEPIA, ReadingModeStore.mode(context))
        ReadingModeStore.setMode(context, ReadingModeStore.MODE_AMOLED)
        assertEquals(ReadingModeStore.MODE_AMOLED, ReadingModeStore.mode(context))
        ReadingModeStore.setMode(context, ReadingModeStore.MODE_STANDARD)
        assertEquals(ReadingModeStore.MODE_STANDARD, ReadingModeStore.mode(context))
    }

    @Test
    fun garbageFallsBackToStandard() {
        val context = ApplicationProvider.getApplicationContext<android.content.Context>()
        ReadingModeStore.setMode(context, 77)
        assertEquals(ReadingModeStore.MODE_STANDARD, ReadingModeStore.mode(context))
    }
}
