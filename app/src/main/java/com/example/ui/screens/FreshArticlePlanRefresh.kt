package com.example.ui.screens

import com.example.data.local.CachedArticleDao
import kotlinx.coroutines.FlowPreview
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.collect
import kotlinx.coroutines.flow.debounce
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock

/** Keeps the existing text pool current when a harvest writes Room. It does not run any network work. */
internal class FreshArticlePlanRefresh {
    private val lock = Mutex()
    private val revision = MutableStateFlow(0L)

    /** The plan rebuilds only after the new local pool is ready. */
    val revisions: StateFlow<Long> = revision

    @OptIn(FlowPreview::class)
    suspend fun observe(dao: CachedArticleDao, rebuild: suspend () -> Unit) {
        dao.observeRecentRevisions(MAX_RECENT_ARTICLES)
            .distinctUntilChanged()
            .debounce(300L)
            .collect { refresh(rebuild) }
    }

    /** Foreground media writes use the same path so racing pool rebuilds cannot publish out of order. */
    suspend fun refresh(rebuild: suspend () -> Unit) = lock.withLock {
        rebuild()
        revision.update { it + 1 }
    }

    companion object {
        const val MAX_RECENT_ARTICLES = 60
    }
}
