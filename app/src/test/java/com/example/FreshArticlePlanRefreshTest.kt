package com.example

import androidx.room.Room
import com.example.data.local.AppDatabase
import com.example.data.local.CachedArticleBodyEntity
import com.example.data.resource.LiveTextPool
import com.example.ui.screens.FreshArticlePlanRefresh
import com.example.ui.screens.FreshContentWiring
import kotlinx.coroutines.cancelAndJoin
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.launch
import kotlinx.coroutines.runBlocking
import kotlinx.coroutines.withTimeout
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RuntimeEnvironment

@RunWith(SonareRobolectricTestRunner::class)
class FreshArticlePlanRefreshTest {
    @Test fun anOpenPlannerGetsTheNewLocalArticleAndSameUrlRefreshWithoutRestart() = runBlocking {
        val db = Room.inMemoryDatabaseBuilder(RuntimeEnvironment.getApplication(), AppDatabase::class.java)
            .allowMainThreadQueries()
            .build()
        val dao = db.cachedArticleDao()
        val refresh = FreshArticlePlanRefresh()
        LiveTextPool.clear()
        val observe = launch {
            refresh.observe(dao) {
                val articles = dao.getMany(dao.cachedUrls().take(FreshArticlePlanRefresh.MAX_RECENT_ARTICLES))
                LiveTextPool.update(articles.map { FreshContentWiring.candidateFor(it, band = null) })
            }
        }
        try {
            withTimeout(5_000L) { refresh.revisions.first { it >= 1L } }
            assertNull(LiveTextPool.attachmentFor(20_100L))
            val url = "https://example.org/cache-test"
            // App test fixture only. The body never ships in the learner content banks.
            val article = CachedArticleBodyEntity(
                url = url, title = "Fixture 1", sourceName = "Fixture", body = "Text fixture ".repeat(50),
                noticeDe = "", fetchedAt = 1L
            )
            dao.save(article)
            withTimeout(5_000L) { refresh.revisions.first { it >= 2L } }
            assertEquals("artikel:$url", LiveTextPool.attachmentFor(20_100L)?.id)
            assertEquals("Fixture 1", LiveTextPool.attachmentFor(20_100L)?.title)
            dao.save(article.copy(title = "Fixture 2", fetchedAt = 2L))
            withTimeout(5_000L) { refresh.revisions.first { it >= 3L } }
            assertEquals("Fixture 2", LiveTextPool.attachmentFor(20_100L)?.title)
        } finally {
            observe.cancelAndJoin()
            db.close()
            LiveTextPool.clear()
        }
    }
}
