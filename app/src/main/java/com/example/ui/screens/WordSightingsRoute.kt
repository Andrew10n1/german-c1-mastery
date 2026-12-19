package com.example.ui.screens

import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.produceState
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.platform.LocalContext
import com.example.data.local.AppDatabase
import com.example.data.local.CachedArticleBodyEntity
import com.example.domain.wordsightings.FeedItem
import com.example.domain.wordsightings.SavedWord
import com.example.domain.wordsightings.WordSighting
import com.example.domain.wordsightings.WordSightingsEngine
import java.net.URI
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

internal sealed interface WordSightingsLoad {
    data object NoSavedWords : WordSightingsLoad
    data object Loading : WordSightingsLoad
    data object Unreadable : WordSightingsLoad
    data class Results(val sightings: List<WordSighting>, val sourcesRead: Int) : WordSightingsLoad
}

/** App-written titles and summaries are never promoted to publisher quotations. */
internal fun findCachedSightings(words: List<SavedWord>, cache: List<CachedArticleBodyEntity>, presentedPublicationDates: Map<String, Long>): WordSightingsLoad.Results {
    val originals = cache.sortedByDescending { it.fetchedAt }.mapNotNull { article ->
        val link = sightingSourceLink(article.url) ?: return@mapNotNull null
        if (article.body.isBlank() || article.sourceName.isBlank()) return@mapNotNull null
        FeedItem(link, article.sourceName, article.title, article.body,
            presentedPublicationDates[link] ?: 0L, link)
    }
    val matches = WordSightingsEngine.latestAcrossWords(words.distinctBy { it.lemma }, originals, totalLimit = 120)
    return WordSightingsLoad.Results(matches, originals.size)
}

internal fun sightingSourceLink(raw: String?): String? {
    if (raw.isNullOrBlank()) return null
    val parsed = runCatching { URI(raw) }.getOrNull() ?: return null
    return raw.takeIf { parsed.scheme.equals("https", ignoreCase = true) && !parsed.host.isNullOrBlank() && parsed.userInfo == null }
}

@Composable
internal fun WordSightingsRoute(words: List<SavedWord>, publicationDates: Map<String, Long>, onBack: () -> Unit) {
    val context = LocalContext.current.applicationContext
    var revision by remember { mutableIntStateOf(0) }
    val load by produceState<WordSightingsLoad>(WordSightingsLoad.Loading, words, publicationDates, revision) {
        value = if (words.isEmpty()) WordSightingsLoad.NoSavedWords else WordSightingsLoad.Loading
        if (words.isNotEmpty()) {
            value = try {
                withContext(Dispatchers.IO) {
                    val dao = AppDatabase.getInstance(context).cachedArticleDao()
                    val rows = dao.cachedUrls().take(60).chunked(50).flatMap { dao.getMany(it) }
                    findCachedSightings(words, rows, publicationDates)
                }
            } catch (cancelled: CancellationException) {
                throw cancelled
            } catch (_: Exception) {
                WordSightingsLoad.Unreadable
            }
        }
    }
    WordSightingsRoom(load, onBack, retry = { revision += 1 })
}
