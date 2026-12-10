package com.example.data.local

import android.content.Context
import androidx.room.Room
import kotlinx.coroutines.runBlocking
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith
import com.example.SonareRobolectricTestRunner
import org.robolectric.RuntimeEnvironment
import java.util.concurrent.Executors

/**
 * D8 (29 Nov 2026): cached article bodies never expired and the table grew
 * without bound. These tests pin the eviction SQL: pruneOlderThan drops
 * entries older than the cutoff, pruneBeyondCap keeps only the N most
 * recently fetched bodies. (The TTL / stale-fallback logic in
 * NativeArticleRepository.loadWithCache needs the network, so it is covered
 * by read-back + desktop/CI device testing, not here.)
 */
@RunWith(SonareRobolectricTestRunner::class)
class CachedArticleDaoTest {

    private lateinit var db: AppDatabase
    private lateinit var dao: CachedArticleDao

    @Before
    fun setUp() {
        val context = RuntimeEnvironment.getApplication() as Context
        db = Room.inMemoryDatabaseBuilder(context, AppDatabase::class.java)
            .setTransactionExecutor(Executors.newSingleThreadExecutor())
            .allowMainThreadQueries()
            .build()
        dao = db.cachedArticleDao()
    }

    @After
    fun tearDown() {
        db.close()
    }

    private fun body(url: String, fetchedAt: Long) = CachedArticleBodyEntity(
        url = url, title = "T $url", sourceName = "SRC", body = "body",
        noticeDe = "", fetchedAt = fetchedAt
    )

    @Test
    fun pruneOlderThan_drops_only_entries_before_the_cutoff() = runBlocking {
        val now = System.currentTimeMillis()
        dao.save(body("https://example.com/old", now - 25 * 60 * 60 * 1000))
        dao.save(body("https://example.com/fresh", now))
        assertEquals(1, dao.pruneOlderThan(now - 24 * 60 * 60 * 1000))
        assertEquals(1, dao.count())
        assertNull(dao.get("https://example.com/old"))
    }

    @Test
    fun pruneBeyondCap_keeps_the_most_recently_fetched_bodies() = runBlocking {
        val now = System.currentTimeMillis()
        for (i in 0 until 5) dao.save(body("https://example.com/$i", now - (5 - i) * 1000))
        assertEquals(2, dao.pruneBeyondCap(3))
        assertEquals(3, dao.count())
        assertNull(dao.get("https://example.com/0"))
        assertNull(dao.get("https://example.com/1"))
    }

    @Test
    fun pruneBeyondCap_is_a_noop_when_under_the_cap() = runBlocking {
        dao.save(body("https://example.com/only", System.currentTimeMillis()))
        assertEquals(0, dao.pruneBeyondCap(200))
        assertEquals(1, dao.count())
    }

    @Test
    fun getMany_returns_only_the_cached_urls_asked_for() = runBlocking {
        val now = System.currentTimeMillis()
        dao.save(body("https://example.com/a", now))
        dao.save(body("https://example.com/b", now))
        val got = dao.getMany(listOf("https://example.com/a", "https://example.com/missing"))
        assertEquals(listOf("https://example.com/a"), got.map { it.url })
    }
}
