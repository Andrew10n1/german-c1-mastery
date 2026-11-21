package com.example.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.ui.ArticleReaderUiState
import com.example.ui.WordLookupUiState
import com.example.ui.components.TappableGermanText
import com.example.ui.components.WordMeaningSheet
import com.example.ui.ds.DsGhostAction
import com.example.ui.ds.DsGlowButton
import com.example.ui.ds.DsMood
import com.example.ui.ds.DsPill
import com.example.ui.ds.DsSpace
import com.example.ui.ds.accentFor
import com.example.ui.theme.DsArticleTitle
import com.example.ui.theme.DsReadingBody
import com.example.ui.theme.LocalVibePalette

/**
 * Native article reader (magazine mode): serif body, every word tappable for
 * a contextual gloss. Extraction notice is always shown; the original stays
 * one tap away. No invented content — failure shows the honest reason and
 * the external fallback.
 */
@Composable
fun ArticleReaderOverlay(
    state: ArticleReaderUiState,
    wordLookupState: WordLookupUiState,
    onWordTapped: (String, String, String, String?) -> Unit,
    onSaveTappedWord: () -> Unit,
    onDismissWordSheet: () -> Unit,
    onClose: () -> Unit,
    onOpenOriginal: (String) -> Unit
) {
    if (state == ArticleReaderUiState.Idle) return
    val palette = LocalVibePalette.current

    Surface(
        modifier = Modifier.fillMaxSize(),
        color = palette.canvasBg
    ) {
        Column(modifier = Modifier.fillMaxSize()) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = DsSpace.screenX, vertical = DsSpace.sm),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                DsGhostAction(text = "Zurück", onClick = onClose)
                when (state) {
                    is ArticleReaderUiState.Ready ->
                        DsGhostAction(text = "Original öffnen", onClick = { onOpenOriginal(state.article.sourceUrl) })
                    is ArticleReaderUiState.Failed ->
                        DsGhostAction(text = "Original öffnen", onClick = { onOpenOriginal(state.resource.url) })
                    else -> Unit
                }
            }
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .verticalScroll(rememberScrollState())
                    .padding(horizontal = DsSpace.screenX)
                    .padding(bottom = 48.dp),
                verticalArrangement = Arrangement.spacedBy(DsSpace.md)
            ) {
                when (state) {
                    is ArticleReaderUiState.Loading -> {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(DsSpace.md)
                        ) {
                            CircularProgressIndicator(
                                modifier = Modifier.size(22.dp),
                                color = palette.accentFor(DsMood.PRIMARY),
                                strokeWidth = 2.dp
                            )
                            Text(
                                text = "Artikel wird geladen …",
                                style = MaterialTheme.typography.bodyMedium,
                                color = palette.textSecondary
                            )
                        }
                        Text(
                            text = state.resource.title,
                            style = DsArticleTitle,
                            color = palette.textPrimary
                        )
                    }
                    is ArticleReaderUiState.Failed -> {
                        Text(
                            text = "Nicht als Volltext verfügbar",
                            style = DsArticleTitle,
                            color = palette.textPrimary
                        )
                        Text(
                            text = state.message,
                            style = MaterialTheme.typography.bodyMedium,
                            color = palette.textSecondary
                        )
                        DsGlowButton(
                            text = "Original im Browser öffnen",
                            onClick = { onOpenOriginal(state.resource.url) }
                        )
                    }
                    is ArticleReaderUiState.Ready -> {
                        val article = state.article
                        // Split once: first paragraph becomes the lede, the rest
                        // breathes as separate blocks with section markers.
                        val paragraphs = remember(article.text) {
                            article.text.split(Regex("\n\\s*\n"))
                                .map { it.trim() }
                                .filter { it.isNotEmpty() }
                        }
                        val readingMinutes = remember(article.text) {
                            val words = article.text.split(Regex("\\s+")).count { it.isNotBlank() }
                            maxOf(1, kotlin.math.ceil(words / 200.0).toInt())
                        }
                        Text(
                            text = article.title,
                            style = DsArticleTitle,
                            color = palette.textPrimary
                        )
                        Row(horizontalArrangement = Arrangement.spacedBy(DsSpace.sm)) {
                            DsPill(text = "Volltext · Wörter antippbar", mood = DsMood.PRIMARY)
                            DsPill(text = "~$readingMinutes Min", mood = DsMood.NEUTRAL)
                        }
                        Text(
                            text = article.noticeDe,
                            style = MaterialTheme.typography.labelSmall,
                            color = palette.textSecondary
                        )
                        val tap: (String, String) -> Unit = { word, sentence ->
                            onWordTapped(word, sentence, article.title, article.sourceUrl)
                        }
                        // Lede: the article's own first paragraph, set larger
                        paragraphs.firstOrNull()?.let { lede ->
                            TappableGermanText(
                                text = lede,
                                onWordTapped = tap,
                                style = DsReadingBody.copy(
                                    fontSize = DsReadingBody.fontSize * 1.15f,
                                    lineHeight = DsReadingBody.lineHeight * 1.15f,
                                    fontWeight = FontWeight.Medium
                                ),
                                color = palette.textPrimary
                            )
                        }
                        val rest = paragraphs.drop(1)
                        rest.forEachIndexed { index, paragraph ->
                            if (index > 0 && index % 3 == 0) {
                                // Quiet section marker between paragraph groups
                                Row(
                                    modifier = Modifier.fillMaxWidth().padding(vertical = DsSpace.sm),
                                    horizontalArrangement = Arrangement.Center,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Box(
                                        modifier = Modifier
                                            .width(28.dp)
                                            .height(1.dp)
                                            .background(palette.borderStroke)
                                    )
                                    Text(
                                        text = "◆",
                                        style = MaterialTheme.typography.labelSmall.copy(fontSize = 7.sp),
                                        color = palette.textSecondary,
                                        modifier = Modifier.padding(horizontal = DsSpace.sm)
                                    )
                                    Box(
                                        modifier = Modifier
                                            .width(28.dp)
                                            .height(1.dp)
                                            .background(palette.borderStroke)
                                    )
                                }
                            }
                            TappableGermanText(
                                text = paragraph,
                                onWordTapped = tap,
                                style = DsReadingBody,
                                color = palette.textPrimary
                            )
                        }
                    }
                    ArticleReaderUiState.Idle -> Unit
                }
            }
        }
        WordMeaningSheet(
            state = wordLookupState,
            onSave = onSaveTappedWord,
            onDismiss = onDismissWordSheet
        )
    }
}
