package com.example.data.settings

import android.content.Context
import androidx.datastore.preferences.preferencesDataStoreFile
import androidx.test.core.app.ApplicationProvider
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.runBlocking
import org.junit.Assert.assertTrue
import org.junit.Assert.assertSame
import org.junit.Test
import org.junit.runner.RunWith
import com.example.SonareRobolectricTestRunner
import org.robolectric.annotation.Config
import java.util.UUID
import java.util.concurrent.CountDownLatch
import java.util.concurrent.Executors
import java.util.concurrent.TimeUnit

@RunWith(SonareRobolectricTestRunner::class)
@Config(sdk = [35])
class AppPreferenceStoresTest {
    @Test
    fun concurrentFirstAccessReturnsTheSameDataStoreInstance() {
        val context = ApplicationProvider.getApplicationContext<Context>()
        val name = "concurrent-store-${UUID.randomUUID()}"
        val legacyName = "concurrent-legacy-${UUID.randomUUID()}"
        val workers = Executors.newFixedThreadPool(12)
        val start = CountDownLatch(1)

        try {
            val results = (1..12).map {
                workers.submit {
                    check(start.await(5, TimeUnit.SECONDS))
                    AppPreferenceStores.get(context, name, legacyName)
                }
            }
            start.countDown()
            val stores = results.map { it.get(10, TimeUnit.SECONDS) }
            stores.drop(1).forEach { assertSame("One DataStore instance per file", stores.first(), it) }
        } finally {
            workers.shutdownNow()
        }
    }

    @Test
    fun corruptPreferencesFileReadsAsEmptyInsteadOfThrowing() {
        // Regression (5 Dec 2026 audit): a corrupt file crashed startup on every launch.
        val context = ApplicationProvider.getApplicationContext<Context>()
        val name = "corrupt-store-${UUID.randomUUID()}"
        val file = context.preferencesDataStoreFile(name)
        file.parentFile?.mkdirs()
        file.writeBytes(ByteArray(32) { 0xFF.toByte() })
        val store = AppPreferenceStores.get(context, name, "corrupt-legacy-${UUID.randomUUID()}")
        val prefs = runBlocking { store.data.first() }
        assertTrue(prefs.asMap().isEmpty())
    }
}
