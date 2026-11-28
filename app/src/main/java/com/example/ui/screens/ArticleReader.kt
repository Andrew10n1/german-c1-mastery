package com.example.ui.screens

import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.snap
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.ProgressBarRangeInfo
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.progressBarRangeInfo
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.datastore.preferences.core.edit
import com.example.data.settings.ReaderPrefs
import com.example.data.settings.readerDataStore
import com.example.ui.ArticleReaderUiState
import com.example.ui.WordLookupUiState
import com.example.ui.components.ReadingContext
import com.example.ui.components.TappableGermanText
import com.example.ui.components.domainHero
import com.example.ui.components.WordMeaningSheet
import com.example.ui.ds.DsCard
import com.example.ui.ds.DsGhostAction
import com.example.ui.ds.DsMood
import com.example.ui.ds.DsPill
import com.example.ui.ds.DsShape
import com.example.ui.ds.DsSpace
import com.example.ui.ds.DsStateKind
import com.example.ui.ds.DsStateView
import com.example.ui.ds.accentFor
import com.example.ui.theme.DsArticleTitle
import com.example.ui.theme.DsReadingBody
import com.example.ui.theme.LocalReducedMotion
import com.example.ui.theme.LocalVibePalette
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.launch

/** Deterministic, honest app-graphic hero for sources without their own image. */
private fun editorialHeroFor(sourceName: String?, preferredHeroDomain: String? = null) = run {
    domainHero(preferredHeroDomain)?.let { return@run it }
    val name = sourceName.orEmpty().lowercase()
    when {
        "polit" in name || "zdf" in name || "tagesschau" in name -> domainHero("POLITICS_SOCIETY")
        "wirtschaft" in name || "business" in name -> domainHero("BUSINESS_CORPORATE")
        "wissen" in name || "science" in name || "technik" in name -> domainHero("SCIENCE_TECHNOLOGY")
        "kultur" in name || "literatur" in name -> domainHero("CULTURE_ARTS")
        else -> domainHero("ACADEMIC_RESEARCH")
    }
}

/** What the opening stage shows behind the headline. */
private sealed interface ArticleStageVisual {
    /** The source's own lead photo, credited to the publisher. */
    data class Publisher(val imageUrl: String, val creditDe: String) : ArticleStageVisual

    /** A credited app photograph, always labelled as not the publisher's. */
    data class AppPhoto(val hero: com.example.ui.components.DomainHero) : ArticleStageVisual
}

/**
 * Full-bleed opening stage — the reference's atmospheric magazine cover: one
 * photograph edge to edge, the serif headline set into the light, the credit
 * kept honest underneath. Height follows the screen so the photo carries the
 * first screen on a phone and reads as a panoramic band on a desktop.
 */
@Composable
private fun ArticleOpeningStage(
    title: String,
    kicker: String,
    titleStyle: androidx.compose.ui.text.TextStyle,
    visual: ArticleStageVisual,
    fallbackHero: com.example.ui.components.DomainHero?,
    modifier: Modifier = Modifier
) {
    val palette = LocalVibePalette.current
    val screenWidthDp = LocalConfiguration.current.screenWidthDp
    val stageHeight = (screenWidthDp * 0.92f).coerceIn(300f, 440f).dp
    var publisherImageFailed by remember(visual) { mutableStateOf(false) }
    val appHero = when (visual) {
        is ArticleStageVisual.AppPhoto -> visual.hero
        is ArticleStageVisual.Publisher -> if (publisherImageFailed) fallbackHero else null
    }
    val publisher = visual as? ArticleStageVisual.Publisher
    val label = if (appHero != null) "APP-GRAFIK · NICHT VOM ANBIETER" else "TITELBILD DER ORIGINALSEITE"
    val credit = appHero?.credit ?: publisher?.creditDe
    Box(
        modifier = modifier
            .fillMaxWidth()
            .height(stageHeight)
            .testTag(if (visual is ArticleStageVisual.AppPhoto) "article_atmospheric_hero" else "article_hero")
    ) {
        if (appHero != null) {
            Image(
                painter = painterResource(appHero.resId),
                contentDescription = label,
                contentScale = ContentScale.Crop,
                modifier = Modifier.matchParentSize()
            )
        } else if (publisher != null) {
            coil.compose.AsyncImage(
                model = publisher.imageUrl,
                contentDescription = label,
                contentScale = ContentScale.Crop,
                onError = { publisherImageFailed = true },
                modifier = Modifier.matchParentSize()
            )
        }
        // Scrim: a 0.55 floor rising to opaque at the bottom, so the title and
        // credit rows sit on strong scrim; the amber kicker rides an opaque pill
        // below instead of the photo.
        Box(
            modifier = Modifier
                .matchParentSize()
                .background(
                    Brush.verticalGradient(
                        0f to palette.canvasBg.copy(alpha = 0.55f),
                        0.30f to palette.canvasBg.copy(alpha = 0.55f),
                        0.55f to palette.canvasBg.copy(alpha = 0.70f),
                        1f to palette.canvasBg
                    )
                )
        )
        Column(
            modifier = Modifier
                .align(Alignment.BottomCenter)
                .widthIn(max = 680.dp)
                .fillMaxWidth()
                .padding(horizontal = DsSpace.xl, vertical = DsSpace.xl),
            verticalArrangement = Arrangement.spacedBy(DsSpace.sm)
        ) {
            // Kicker on an opaque pill: amber text on a photo needs scrim >= 0.78
            // where it sits, which would kill the photo; the pill (same pattern as
            // the DomainHeroBand badge) is photo-independent at 8.77:1.
            Text(
                text = kicker,
                style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                color = palette.onPrimaryAccent,
                maxLines = 2,
                overflow = TextOverflow.Ellipsis,
                modifier = Modifier
                    .background(
                        color = palette.primaryAccent,
                        shape = DsShape.pill
                    )
                    .padding(horizontal = 10.dp, vertical = 5.dp)
            )
            Text(
                text = title,
                style = titleStyle,
                color = palette.imprintStageText,
                maxLines = 3,
                overflow = TextOverflow.Ellipsis
            )
            Row(
                horizontalArrangement = Arrangement.spacedBy(DsSpace.sm),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = label,
                    style = MaterialTheme.typography.labelSmall,
                    color = palette.imprintStageText.copy(alpha = 0.78f),
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                if (!credit.isNullOrBlank()) {
                    Text(
                        text = "· $credit",
                        style = MaterialTheme.typography.labelSmall,
                        color = palette.imprintStageText.copy(alpha = 0.62f),
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
            }
        }
        Box(
            modifier = Modifier
                .align(Alignment.BottomCenter)
                .fillMaxWidth()
                .height(2.dp)
                .background(palette.primaryAccent)
        )
    }
}

/** Resolves what the opening stage shows, or null when there is no photograph. */
private fun articleStageVisualFor(
    imageUrl: String?,
    imageCreditDe: String?,
    sourceName: String?,
    heroDomain: String?
): ArticleStageVisual? = when {
    !imageUrl.isNullOrBlank() && !imageCreditDe.isNullOrBlank() ->
        ArticleStageVisual.Publisher(imageUrl, imageCreditDe)
    else -> editorialHeroFor(sourceName, heroDomain)?.let { ArticleStageVisual.AppPhoto(it) }
}


/**
 * Native article reader (magazine mode): a purpose-built editorial reading
 * surface — serif masthead, capped measure, drop-cap lede, real sourced
 * artwork and a quiet progress rail. Every word stays tappable for a
 * contextual gloss; notes, bookmark and immersion survive re-entry.
 * Extraction notice is always shown; the original stays one tap
 * away. No invented content — failure shows the honest reason and the
 * external fallback.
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
    onOpenOriginal: (String) -> Unit,
    /** Optional host-supplied article reload. Never rendered as a dead button. */
    onRetry: (() -> Unit)? = null
) {
    if (state == ArticleReaderUiState.Idle) return
    val palette = LocalVibePalette.current
    val reducedMotion = LocalReducedMotion.current
    val accent = palette.accentFor(DsMood.PRIMARY)
    val readyState = state as? ArticleReaderUiState.Ready
    val articleKicker = readyState?.let { ready ->
        listOfNotNull(
            "ORIGINALTEXT",
            ready.resource.sourceName.takeIf { it.isNotBlank() }?.uppercase()
        ).joinToString(" · ")
    }
    // The photograph that opens the article, chosen once for the stage and the
    // masthead: publisher artwork when it is credited, otherwise the app's own.
    val stageVisual = readyState?.let { ready ->
        articleStageVisualFor(
            imageUrl = ready.resource.imageUrl,
            imageCreditDe = ready.resource.imageCreditDe,
            sourceName = ready.resource.sourceName,
            heroDomain = ready.resource.heroDomain
        )
    }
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
    // rail. Tap anywhere on the canvas to come back. Persisted across articles.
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
    // Purposeful, restrained feedback: the rail tracks the reader. Reduced
    // motion snaps to the actual position instead of tweening.
    val shownProgress by animateFloatAsState(
        targetValue = readingProgress,
        animationSpec = if (reducedMotion) snap<Float>(0) else tween<Float>(120),
        label = "article_progress"
    )

    Surface(
        modifier = Modifier.fillMaxSize(),
        color = palette.canvasBg
    ) {
        Column(modifier = Modifier.fillMaxSize()) {
            // Hairline reading progress: the only control that survives immersion.
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(2.dp)
                    .background(palette.elevatedSurface)
                    .testTag("article_progress_track")
                    .semantics {
                        progressBarRangeInfo = ProgressBarRangeInfo(shownProgress, 0f..1f)
                    }
            ) {
                Box(
                    modifier = Modifier
                        .fillMaxWidth(shownProgress)
                        .height(2.dp)
                        .background(accent)
                        .testTag("article_progress_fill")
                )
            }
            if (!immersive) {
                Column(
                    modifier = Modifier.fillMaxWidth(),
                    verticalArrangement = Arrangement.spacedBy(DsSpace.sm)
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = DsSpace.screenX),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        DsGhostAction(
                            text = "Zurück",
                            onClick = onClose,
                            modifier = Modifier
                                .weight(1f)
                                .heightIn(min = 48.dp),
                            testTag = "article_close_btn"
                        )
                        val openOriginal = when (state) {
                            is ArticleReaderUiState.Ready -> state.article.sourceUrl
                            is ArticleReaderUiState.Failed -> state.resource.url
                            else -> null
                        }
                        if (openOriginal != null) {
                            DsGhostAction(
                                text = "Original öffnen",
                                onClick = { onOpenOriginal(openOriginal) },
                                modifier = Modifier
                                    .weight(1.4f)
                                    .heightIn(min = 48.dp),
                                testTag = "article_open_original_btn"
                            )
                        }
                    }
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = DsSpace.screenX)
                            .height(1.dp)
                            .background(palette.textSecondary.copy(alpha = 0.18f))
                    )
                    // §13.1 reader control: adjustable text size.
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = DsSpace.screenX),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(DsSpace.sm)
                    ) {
                        Text(
                            text = "Schriftgröße",
                            style = MaterialTheme.typography.labelSmall,
                            color = palette.textSecondary,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                            modifier = Modifier.weight(1f)
                        )
                        DsGhostAction(
                            text = "A−",
                            onClick = { textScale = (textScale - 0.1f).coerceAtLeast(0.8f) },
                            modifier = Modifier
                                .width(48.dp)
                                .heightIn(min = 48.dp),
                            testTag = "article_font_decrease_btn"
                        )
                        Text(
                            text = "${(textScale * 100).toInt()}%",
                            style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold),
                            color = palette.textPrimary,
                            modifier = Modifier.testTag("article_font_scale_label")
                        )
                        DsGhostAction(
                            text = "A+",
                            onClick = { textScale = (textScale + 0.1f).coerceAtMost(1.6f) },
                            modifier = Modifier
                                .width(48.dp)
                                .heightIn(min = 48.dp),
                            testTag = "article_font_increase_btn"
                        )
                    }
                    // §13.1: bookmark + notes + immersion, deliberately quiet.
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = DsSpace.screenX),
                        horizontalArrangement = Arrangement.spacedBy(DsSpace.xs)
                    ) {
                        DsGhostAction(
                            text = if (bookmarked) "★ Gespeichert" else "☆ Merken",
                            onClick = {
                                bookmarked = !bookmarked
                                val value = bookmarked
                                scope.launch {
                                    readerDataStore.edit { it[ReaderPrefs.bookmark(articleKey)] = value }
                                }
                            },
                            modifier = Modifier
                                .weight(1f)
                                .heightIn(min = 48.dp),
                            testTag = "article_bookmark_btn"
                        )
                        DsGhostAction(
                            text = if (showNotes) "Notizen aus" else "Notizen",
                            onClick = { showNotes = !showNotes },
                            modifier = Modifier
                                .weight(1f)
                                .heightIn(min = 48.dp),
                            testTag = "article_notes_btn"
                        )
                        DsGhostAction(
                            text = if (immersive) "Immersiv aus" else "Immersiv",
                            onClick = { immersive = !immersive },
                            modifier = Modifier
                                .weight(1f)
                                .heightIn(min = 48.dp),
                            testTag = "article_immersive_btn"
                        )
                    }
                    if (showNotes) {
                        OutlinedTextField(
                            value = notes,
                            onValueChange = { notes = it },
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = DsSpace.screenX)
                                .testTag("article_notes_field"),
                            label = { Text("Deine Notizen zu diesem Artikel") },
                            minLines = 2
                        )
                    }
                }
            }
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .verticalScroll(scrollState)
                    .testTag("article_scroll")
                    .let { base ->
                        if (immersive) base.pointerInput(Unit) {
                            detectTapGestures(onTap = { immersive = false })
                        } else base
                    }
            ) {
                // Full-bleed opening stage: the photograph runs edge to edge and
                // the headline sits on it, above the text measure.
                if (readyState != null && stageVisual != null) {
                    ArticleOpeningStage(
                        title = readyState.article.title,
                        kicker = articleKicker.orEmpty(),
                        titleStyle = titleStyle.copy(
                            fontSize = titleStyle.fontSize * textScale,
                            lineHeight = titleStyle.lineHeight * textScale
                        ),
                        visual = stageVisual,
                        fallbackHero = editorialHeroFor(
                            readyState.resource.sourceName,
                            readyState.resource.heroDomain
                        )
                    )
                }
                // Editorial measure: a capped, centred column. At 840 dp the
                // surrounding space is intentional; at 320 dp nothing clips.
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .widthIn(max = 680.dp)
                        .align(Alignment.CenterHorizontally)
                        .padding(horizontal = DsSpace.screenX)
                        .padding(top = DsSpace.xl, bottom = 64.dp),
                    verticalArrangement = Arrangement.spacedBy(DsSpace.xl)
                ) {
                    when (state) {
                        is ArticleReaderUiState.Loading -> {
                            DsStateView(
                                kind = DsStateKind.EMPTY,
                                title = "Artikel wird geladen …",
                                body = state.resource.title,
                                modifier = Modifier.testTag("article_loading_state")
                            )
                        }
                        is ArticleReaderUiState.Failed -> {
                            Column(
                                modifier = Modifier.testTag("article_failed_state"),
                                verticalArrangement = Arrangement.spacedBy(DsSpace.md)
                            ) {
                                DsStateView(
                                    kind = DsStateKind.ERROR,
                                    title = "Nicht als Volltext verfügbar",
                                    body = state.message
                                )
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.spacedBy(DsSpace.sm)
                                ) {
                                    DsGhostAction(
                                        text = "Original im Browser öffnen",
                                        onClick = { onOpenOriginal(state.resource.url) },
                                        modifier = Modifier
                                            .weight(1f)
                                            .heightIn(min = 48.dp),
                                        testTag = "article_failed_open_original_btn"
                                    )
                                    if (onRetry != null) {
                                        DsGhostAction(
                                            text = "Erneut versuchen",
                                            onClick = onRetry,
                                            modifier = Modifier
                                                .weight(1f)
                                                .heightIn(min = 48.dp),
                                            testTag = "article_retry_btn"
                                        )
                                    }
                                }
                            }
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
                            val tap: (String, String) -> Unit = { word, sentence ->
                                onWordTapped(word, sentence, article.title, article.sourceUrl)
                            }
                            // Masthead: kicker + serif headline + honest source line.
                            // ReadingContext owns the editorial title block; the body
                            // below it is composed here for the drop cap and measure.
                            ReadingContext(
                                title = article.title,
                                kicker = articleKicker.takeIf { stageVisual == null },
                                showTitle = stageVisual == null,
                                kickerColor = accent,
                                sourceLine = listOfNotNull(
                                    state.resource.sourceName.takeIf { it.isNotBlank() },
                                    state.resource.publishedAt,
                                    "~$readingMinutes Min Lesezeit"
                                ).joinToString(" · ").ifBlank { null },
                                onWordTapped = tap,
                                bodyParagraphs = emptyList(),
                                titleStyle = titleStyle.copy(
                                    fontSize = titleStyle.fontSize * textScale,
                                    lineHeight = titleStyle.lineHeight * textScale
                                ),
                                wrapInStageSurface = false,
                                modifier = Modifier.testTag("article_masthead"),
                                headerExtra = {
                                    Row(
                                        horizontalArrangement = Arrangement.spacedBy(DsSpace.sm)
                                    ) {
                                        DsPill(
                                            text = "Volltext · Wörter antippbar",
                                            mood = DsMood.PRIMARY,
                                            modifier = Modifier.weight(1f, fill = false)
                                        )
                                        DsPill(
                                            text = "~$readingMinutes Min",
                                            mood = DsMood.NEUTRAL,
                                            modifier = Modifier.weight(1f, fill = false)
                                        )
                                        if (state.fromCache) {
                                            DsPill(
                                                text = "Offline gespeichert",
                                                mood = DsMood.SECONDARY,
                                                modifier = Modifier.weight(1f, fill = false)
                                            )
                                        }
                                    }
                                    Text(
                                        text = article.noticeDe,
                                        style = MaterialTheme.typography.labelSmall,
                                        color = palette.textSecondary,
                                        modifier = Modifier.testTag("article_notice")
                                    )
                                    // The opening photograph (publisher artwork or the
                                    // app's own, with its credit) is the full-bleed
                                    // stage above; the body never repeats it.
                                    // The publisher's own lead image may differ from the
                                    // resource hero; when it is the same, the credited
                                    // stage above already renders it — never duplicate.
                                    article.imageUrl?.takeIf { it != state.resource.imageUrl }?.let { imageUrl ->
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
                            // Immersion detail: the lede opens with a serif drop cap
                            // in the amber signal — the editorial signature of the
                            // reading stage. The initial stays tappable as the first
                            // word so no lookup target is lost from the lede.
                            val lede = paragraphs.firstOrNull()?.removePrefix("## ")
                            val ledeBody = lede?.drop(1).orEmpty()
                            if (lede != null && ledeBody.isNotEmpty()) {
                                val firstWord = lede.takeWhile { !it.isWhitespace() }
                                val ledeStyle = bodyStyle.copy(
                                    fontSize = bodyStyle.fontSize * 1.18f * textScale,
                                    lineHeight = bodyStyle.lineHeight * 1.15f * textScale,
                                    fontWeight = FontWeight.Medium
                                )
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    verticalAlignment = Alignment.Top
                                ) {
                                    Text(
                                        text = lede.first().uppercase(),
                                        style = ledeStyle.copy(
                                            fontSize = bodyStyle.fontSize * 3.2f * textScale,
                                            fontWeight = FontWeight.Bold,
                                            lineHeight = bodyStyle.fontSize * 3.2f * textScale
                                        ),
                                        color = accent,
                                        modifier = Modifier
                                            .padding(end = DsSpace.sm)
                                            .clickable { tap(firstWord, lede) }
                                            .semantics { contentDescription = "Wort erklären: $firstWord" }
                                            .testTag("article_drop_cap")
                                    )
                                    TappableGermanText(
                                        text = ledeBody,
                                        onWordTapped = tap,
                                        modifier = Modifier
                                            .weight(1f)
                                            .testTag("article_lede"),
                                        style = ledeStyle,
                                        color = palette.textPrimary
                                    )
                                }
                            }
                            // Annotated-reader flow: continuous prose, no card chrome.
                            // Each paragraph carries a thin margin rail (the annotation
                            // track) so the eye reads one column, not a stack of boxes.
                            // A paragraph that is a real section heading — "## "-marked
                            // by extraction, or a short standalone line — renders as a
                            // subhead instead: Spectral SemiBold one step above body,
                            // amber rule above it, words still tappable so a
                            // misclassified line loses no lookup target.
                            paragraphs.drop(1).forEachIndexed { index, paragraph ->
                                if (isSectionHeading(paragraph)) {
                                    Column(
                                        modifier = Modifier.fillMaxWidth(),
                                        verticalArrangement = Arrangement.spacedBy(DsSpace.sm)
                                    ) {
                                        Box(
                                            modifier = Modifier
                                                .fillMaxWidth(0.28f)
                                                .height(2.dp)
                                                .background(accent)
                                        )
                                        TappableGermanText(
                                            text = headingText(paragraph),
                                            onWordTapped = tap,
                                            modifier = Modifier
                                                .fillMaxWidth()
                                                .semantics { heading() }
                                                .testTag("article_section_heading_$index"),
                                            style = MaterialTheme.typography.headlineSmall.copy(
                                                fontSize = MaterialTheme.typography.headlineSmall.fontSize * textScale,
                                                lineHeight = MaterialTheme.typography.headlineSmall.lineHeight * textScale
                                            ),
                                            color = palette.textPrimary
                                        )
                                    }
                                } else {
                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        horizontalArrangement = Arrangement.spacedBy(DsSpace.md)
                                    ) {
                                        Box(
                                            modifier = Modifier
                                                .padding(top = 8.dp)
                                                .size(width = 3.dp, height = 44.dp)
                                                .background(accent.copy(alpha = 0.5f), RoundedCornerShape(palette.visualStyle.trackRadiusDp.dp))
                                        )
                                        TappableGermanText(
                                            text = paragraph,
                                            onWordTapped = tap,
                                            modifier = Modifier
                                                .weight(1f)
                                                .testTag("article_body_paragraph_$index"),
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
                        }
                        ArticleReaderUiState.Idle -> Unit
                    }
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

/**
 * In-article section headings: two tiers, both decided per paragraph, both
 * opt-in by passing every gate — nothing here re-styles a normal paragraph
 * except a short punctuation-less line (see looksLikeHeading).
 *
 * Tier A (exact): extraction marks real h2/h3 blocks with a "## " prefix
 * (NativeArticleRepository.parse, HTML path only). Tier B (heuristic): a
 * short standalone line with no terminal punctuation, for the ld+json
 * articleBody path and legacy cached bodies, which carry no heading markup.
 * The lede (paragraph 0) is never a heading: only the drop(1) loop calls
 * isSectionHeading.
 */
internal fun isMarkedHeading(paragraph: String): Boolean = paragraph.startsWith("## ")

internal fun looksLikeHeading(paragraph: String): Boolean {
    val line = paragraph.trim()
    if (line.contains('\n')) return false
    if (line.length < 3 || line.length > 60) return false
    val words = line.split(Regex("\\s+"))
    if (words.size < 2 || words.size > 10) return false
    if (line.last() in ".!?:;,") return false
    if (". " in line) return false
    if (!line.any { it.isLetter() }) return false
    return true
}

internal fun isSectionHeading(paragraph: String): Boolean =
    isMarkedHeading(paragraph) || looksLikeHeading(paragraph)

/** Heading display text: the "## " marker never reaches the screen. */
internal fun headingText(paragraph: String): String = paragraph.removePrefix("## ").trim()
