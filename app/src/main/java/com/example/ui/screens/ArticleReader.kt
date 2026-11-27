package com.example.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import android.content.Context
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.runtime.rememberCoroutineScope
import androidx.datastore.preferences.core.edit
import com.example.data.settings.ReaderPrefs
import com.example.data.settings.readerDataStore
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.launch
import androidx.compose.ui.Alignment
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.ui.ArticleReaderUiState
import com.example.ui.WordLookupUiState
import com.example.ui.components.ReadingContext
import com.example.ui.components.TappableGermanText
import com.example.ui.components.WordMeaningSheet
import com.example.ui.ds.DsCard
import com.example.ui.ds.DsGhostAction
import com.example.ui.ds.DsGlowButton
import com.example.ui.ds.DsMood
import com.example.ui.ds.DsPill
import com.example.ui.ds.DsSpace
import com.example.ui.ds.accentFor
import com.example.ui.theme.DsArticleTitle
import com.example.ui.theme.DsReadingBody
import com.example.ui.theme.LocalVibePalette
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import com.example.ui.components.TopicImageWithCredit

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
    titleStyle: androidx.compose.ui.text.TextStyle = DsArticleTitle,
    bodyStyle: androidx.compose.ui.text.TextStyle = DsReadingBody,
    onWordTapped: (String, String, String, String?) -> Unit,
    onSaveTappedWord: () -> Unit,
    onDismissWordSheet: () -> Unit,
    sentenceTranslationState: com.example.ui.SentenceTranslationUiState? = null,
    onTranslateSentence: (() -> Unit)? = null,
    onSpeakWord: ((String) -> Unit)? = null,
    onClose: () -> Unit,
    onOpenOriginal: (String) -> Unit
) {
    if (state == ArticleReaderUiState.Idle) return
    val palette = LocalVibePalette.current
    // §13.1: adjustable reading text size (persisted for the reader session).
    var textScale by remember { mutableStateOf(1f) }
    val scrollState = rememberScrollState()
    val context = LocalContext.current
    // §13.1: bookmark + notes, persisted per article (DataStore).
    val articleKey = when (state) {
        is ArticleReaderUiState.Ready -> state.article.sourceUrl
        is ArticleReaderUiState.Failed -> state.resource.url
        else -> ""
    }
    val readerDataStore = context.readerDataStore
    val scope = rememberCoroutineScope()
    var bookmarked by remember(articleKey) { mutableStateOf(false) }
    var notes by remember(articleKey) { mutableStateOf("") }
    LaunchedEffect(articleKey) {
        if (articleKey.isNotBlank()) {
            readerDataStore.data.first().let { prefs ->
                bookmarked = prefs[ReaderPrefs.bookmark(articleKey)] ?: false
                notes = prefs[ReaderPrefs.notes(articleKey)] ?: ""
            }
        }
    }
    var showNotes by remember { mutableStateOf(false) }
    // Immersive reading mode (§13.2): one tap hides every control — header,
    // text-size row, bookmark/notes — leaving only the article and the progress
    // bar. Tap anywhere on the canvas to come back. Persisted across articles.
    // Seeded off the main thread: the saved value arrives on the first frame
    // via the load effect below, so nothing blocks composition.
    var immersive by remember { mutableStateOf(false) }
    var immersiveLoaded by remember { mutableStateOf(false) }
    LaunchedEffect(articleKey) {
        immersive = readerDataStore.data.first()[ReaderPrefs.immersive] ?: false
        immersiveLoaded = true
    }
    LaunchedEffect(immersive, immersiveLoaded) {
        if (immersiveLoaded) {
            val value = immersive
            readerDataStore.edit { it[ReaderPrefs.immersive] = value }
        }
    }
    LaunchedEffect(notes, articleKey) {
        if (articleKey.isNotBlank()) {
            val value = notes
            readerDataStore.edit { it[ReaderPrefs.notes(articleKey)] = value }
        }
    }
    val readingProgress = if (scrollState.maxValue > 0) {
        (scrollState.value.toFloat() / scrollState.maxValue).coerceIn(0f, 1f)
    } else 0f

    Surface(
        modifier = Modifier.fillMaxSize(),
        color = palette.canvasBg
    ) {
        Column(modifier = Modifier.fillMaxSize()) {
            if (!immersive) {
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
            // §13.1 reader control: adjustable text size.
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = DsSpace.screenX),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(DsSpace.sm)
            ) {
                Text(
                    text = "Textgröße",
                    style = MaterialTheme.typography.labelSmall,
                    color = palette.textSecondary
                )
                DsGhostAction(
                    text = "A−",
                    onClick = { textScale = (textScale - 0.1f).coerceAtLeast(0.8f) },
                    modifier = Modifier.weight(1f)
                )
                Text(
                    text = "${(textScale * 100).toInt()}%",
                    style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold),
                    color = palette.textPrimary
                )
                DsGhostAction(
                    text = "A+",
                    onClick = { textScale = (textScale + 0.1f).coerceAtMost(1.6f) },
                    modifier = Modifier.weight(1f)
                )
            }
            // §13.1: reading progress + bookmark + notes controls.
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = DsSpace.screenX),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(DsSpace.sm)
            ) {
                DsGhostAction(
                    text = if (bookmarked) "★ Gespeichert" else "☆ Merken",
                    onClick = {
                        bookmarked = !bookmarked
                        val value = bookmarked
                        scope.launch { readerDataStore.edit { it[ReaderPrefs.bookmark(articleKey)] = value } }
                    },
                    modifier = Modifier.weight(1f)
                )
                DsGhostAction(
                    text = if (showNotes) "Notizen aus" else "Notizen",
                    onClick = { showNotes = !showNotes },
                    modifier = Modifier.weight(1f)
                )
                DsGhostAction(
                    text = if (immersive) "Immersiv aus" else "Immersiv",
                    onClick = { immersive = !immersive },
                    modifier = Modifier.weight(1f)
                )
            }
            if (showNotes) {
                OutlinedTextField(
                    value = notes,
                    onValueChange = { notes = it },
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = DsSpace.screenX),
                    label = { Text("Deine Notizen zu diesem Artikel") },
                    minLines = 2
                )
            }
            }
            LinearProgressIndicator(
                progress = readingProgress,
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = DsSpace.screenX),
                color = palette.accentFor(DsMood.PRIMARY),
                trackColor = palette.elevatedSurface
            )
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .verticalScroll(scrollState)
                    .padding(horizontal = DsSpace.screenX)
                    .padding(bottom = 48.dp)
                    .let { base ->
                        if (immersive) base.pointerInput(Unit) {
                            detectTapGestures(onTap = { immersive = false })
                        } else base
                    },
                verticalArrangement = Arrangement.spacedBy(DsSpace.md)
            ) {
                when (state) {
                    is ArticleReaderUiState.Loading -> {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(DsSpace.md)
                        ) {
                            com.example.ui.ds.DsSkeletonBox(
                                modifier = Modifier.size(width = 64.dp, height = 22.dp),
                                radiusDp = 6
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
                        // Topic hero from the source itself, with its credit;
                        // absent without one — the text leads, as before.
                        TopicImageWithCredit(
                            imageUrl = state.resource.imageUrl,
                            creditDe = state.resource.imageCreditDe,
                            creditUrl = state.resource.url,
                            imageModifier = Modifier.aspectRatio(16f / 9f)
                        )
                        val tap: (String, String) -> Unit = { word, sentence ->
                            onWordTapped(word, sentence, article.title, article.sourceUrl)
                        }
                        // Immersion detail: the lede opens with a serif drop cap
                        // (3-line initial in the amber signal), the editorial
                        // signature of the reading stage. The lede is rendered
                        // here rather than inside ReadingContext so the initial
                        // can share the paragraph's first lines.
                        val lede = paragraphs.firstOrNull()
                        val ledeBody = lede?.drop(1).orEmpty()
                        if (lede != null && ledeBody.isNotEmpty()) {
                            Row(verticalAlignment = Alignment.Top) {
                                Text(
                                    text = lede.first().uppercase(),
                                    style = bodyStyle.copy(
                                        fontSize = bodyStyle.fontSize * 3.2f * textScale,
                                        fontWeight = FontWeight.Bold,
                                        lineHeight = bodyStyle.fontSize * 3.2f * textScale
                                    ),
                                    color = palette.accentFor(DsMood.PRIMARY),
                                    modifier = Modifier.padding(end = DsSpace.sm)
                                )
                                TappableGermanText(
                                    text = ledeBody,
                                    onWordTapped = tap,
                                    modifier = Modifier.weight(1f),
                                    style = bodyStyle.copy(
                                        fontSize = bodyStyle.fontSize * 1.18f * textScale,
                                        lineHeight = bodyStyle.lineHeight * 1.15f * textScale,
                                        fontWeight = FontWeight.Medium
                                    ),
                                    color = palette.textPrimary
                                )
                            }
                        }
                        ReadingContext(
                            title = article.title,
                            bodyParagraphs = if (lede != null && lede.drop(1).isNotEmpty()) {
                                emptyList()
                            } else {
                                listOfNotNull(lede)
                            },
                            onWordTapped = tap,
                            titleStyle = titleStyle,
                            bodyStyle = bodyStyle.copy(
                                fontSize = bodyStyle.fontSize * 1.18f * textScale,
                                lineHeight = bodyStyle.lineHeight * 1.15f * textScale,
                                fontWeight = FontWeight.Medium
                            ),
                            wrapInStageSurface = false,
                            headerExtra = {
                                Row(horizontalArrangement = Arrangement.spacedBy(DsSpace.sm)) {
                                    DsPill(text = "Volltext · Wörter antippbar", mood = DsMood.PRIMARY)
                                    DsPill(text = "~$readingMinutes Min", mood = DsMood.NEUTRAL)
                                    if (state.fromCache) {
                                        DsPill(text = "Offline gespeichert", mood = DsMood.SECONDARY)
                                    }
                                }
                                Text(
                                    text = article.noticeDe,
                                    style = MaterialTheme.typography.labelSmall,
                                    color = palette.textSecondary
                                )
                                // Visual anchor: the publisher's own lead image, credited
                                // and linked to the original. Never an invented visual.
                                article.imageUrl?.let { imageUrl ->
                                    DsCard {
                                        Column(verticalArrangement = Arrangement.spacedBy(DsSpace.xs)) {
                                            coil.compose.AsyncImage(
                                                model = imageUrl,
                                                contentDescription = "Titelbild des Originalartikels: ${article.title}",
                                                modifier = Modifier.fillMaxWidth()
                                            )
                                            Text(
                                                text = "Titelbild der Originalseite · „Original öffnen“ für den vollständigen Beitrag",
                                                style = MaterialTheme.typography.labelSmall,
                                                color = palette.textSecondary
                                            )
                                        }
                                    }
                                }
                            }
                        )
                        // Annotated-reader flow: continuous prose, no card chrome.
                        // Each paragraph carries a thin margin rail (the annotation
                        // track) so the eye reads one column, not a stack of boxes.
                        paragraphs.drop(1).forEachIndexed { index, paragraph ->
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(DsSpace.md)
                            ) {
                                Box(
                                    modifier = Modifier
                                        .padding(top = 8.dp)
                                        .size(width = 3.dp, height = 44.dp)
                                        .background(
                                            palette.accentFor(DsMood.PRIMARY).copy(alpha = 0.55f),
                                            RoundedCornerShape(2.dp)
                                        )
                                )
                                TappableGermanText(
                                    text = paragraph,
                                    onWordTapped = tap,
                                    modifier = Modifier.weight(1f),
                                    style = bodyStyle.copy(
                                        fontSize = bodyStyle.fontSize * 1.06f * textScale,
                                        lineHeight = bodyStyle.lineHeight * 1.1f * textScale
                                    ),
                                    color = palette.textPrimary
                                )
                            }
                            if (index == 0) {
                                // Section marker between lede and body: a quiet rule,
                                // not a heading — the text is the lesson.
                                Box(
                                    modifier = Modifier
                                        .fillMaxWidth(0.28f)
                                        .height(1.dp)
                                        .background(palette.textSecondary.copy(alpha = 0.35f))
                                )
                            }
                        }
                    }
                    ArticleReaderUiState.Idle -> Unit
                }
            }
        }
        WordMeaningSheet(
            state = wordLookupState,
            onSave = onSaveTappedWord,
            onDismiss = onDismissWordSheet,
            sentenceTranslationState = sentenceTranslationState,
            onTranslateSentence = onTranslateSentence,
            onSpeakWord = onSpeakWord
        )
    }
}
