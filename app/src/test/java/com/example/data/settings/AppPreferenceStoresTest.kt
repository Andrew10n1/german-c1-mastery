package com.example.data.settings

import android.content.Context
import androidx.test.core.app.ApplicationProvider
import org.junit.Assert.assertSame
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import java.util.UUID
import java.util.concurrent.CountDownLatch
import java.util.concurrent.Executors
import java.util.concurrent.TimeUnit

@RunWith(RobolectricTestRunner::class)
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
}
