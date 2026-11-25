package com.example.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.CircleShape
import com.example.ui.components.GeneratedSceneCanvas
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.foundation.verticalScroll
import androidx.compose.foundation.rememberScrollState
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalUriHandler
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.data.resource.GermanLearningResource
import com.example.data.resource.GermanResourceFormat
import com.example.data.resource.ResourceOrigin
import com.example.data.resource.VideoTranscriptRepository
import com.example.domain.engine.VideoTranscriptIngestion
import com.example.ui.ExploreUiState
import com.example.ui.ds.DsCard
import com.example.ui.ds.DsGhostAction
import com.example.ui.ds.DsGlowButton
import com.example.ui.ds.DsHeroCard
import com.example.ui.ds.DsIconChip
import com.example.ui.ds.DsMood
import com.example.ui.ds.DsPill
import com.example.ui.ds.DsScreenHeader
import com.example.ui.ds.DsSectionHeader
import com.example.ui.ds.DsSpace
import com.example.ui.ds.accentFor
import com.example.ui.icons.AppIcon
import com.example.ui.theme.AmbientVibeBackdrop
import com.example.ui.theme.DsArticleTitle
import com.example.ui.theme.DsReadingBody
import com.example.ui.theme.LocalVibePalette
import com.example.ui.theme.auroraWash
import com.example.ui.theme.VibePalette
import com.example.ui.components.TopicImageWithCredit
import com.example.ui.components.TappableGermanText
import com.example.ui.components.WordMeaningSheet
import com.example.ui.components.PodcastPlayerCard
import com.example.ui.components.PublisherMediaPage
import com.example.audio.rememberHybridC1AudioController
import com.example.data.resource.ResourceFilters
import com.example.data.resource.ResourceVerificationState

/** Entdecken tabs: four content categories plus the learner's completed items. */
internal enum class ExploreTab(val label: String) {
    MAGAZIN("Magazin"),
    ARTIKEL("Artikel"),
    VIDEOS("Videos"),
    PODCASTS("Podcasts"),
    ABGESCHLOSSEN("Abgeschlossen")
}

/** Every resource format maps to exactly one category tab (text-based formats read as Artikel). */
internal fun exploreCategoryFor(format: GermanResourceFormat): ExploreTab = when (format) {
    GermanResourceFormat.VISUAL_MAGAZINE -> ExploreTab.MAGAZIN
    GermanResourceFormat.VIDEO -> ExploreTab.VIDEOS
    GermanResourceFormat.PODCAST -> ExploreTab.PODCASTS
    else -> ExploreTab.ARTIKEL
}

/** Completed items live only under Abgeschlossen; category tabs show the rest. */
internal fun <T> filterForExploreTab(
    items: List<T>,
    tab: ExploreTab,
    format: (T) -> GermanResourceFormat,
    isCompleted: (T) -> Boolean
): List<T> =
    if (tab == ExploreTab.ABGESCHLOSSEN) items.filter(isCompleted)
    else items.filter { !isCompleted(it) && exploreCategoryFor(format(it)) == tab }

/**
 * Entdecken — curated authentic German media, rebuilt on the shared design
 * system (com.example.ui.ds). Filtering/sorting logic unchanged.
 */
@OptIn(androidx.compose.foundation.layout.ExperimentalLayoutApi::class)
@Composable
fun ExploreScreen(
    state: ExploreUiState,
    interestTopics: Set<String>,
    onRefresh: () -> Unit,
    onToggleSave: (GermanLearningResource) -> Unit,
    isSaved: (GermanLearningResource) -> Boolean,
    onToggleCompleted: (GermanLearningResource) -> Unit = {},
    onGenerateExercise: (GermanLearningResource) -> Unit,
    articleReaderState: com.example.ui.ArticleReaderUiState = com.example.ui.ArticleReaderUiState.Idle,
    wordLookupState: com.example.ui.WordLookupUiState = com.example.ui.WordLookupUiState.Idle,
    onOpenArticle: (GermanLearningResource) -> Unit = {},
    onDismissArticle: () -> Unit = {},
    onWordTapped: (String, String, String, String?) -> Unit = { _, _, _, _ -> },
    onSaveTappedWord: () -> Unit = {},
    onDismissWordSheet: () -> Unit = {},
    modifier: Modifier = Modifier
) {
    val palette = LocalVibePalette.current
    val uriHandler = LocalUriHandler.current
    var selectedTab by remember { mutableStateOf(ExploreTab.ARTIKEL) }
    // §47.5 editorial filters backed by real source data: Thema (sourceTags)
    // and Quelle (sourceName). Single-select; null = filter off.
    var selectedTopic by remember { mutableStateOf<String?>(null) }
    var selectedSource by remember { mutableStateOf<String?>(null) }
    // In-app study card for video/podcast/reference sources: the curated German
    // description is tappable (translate + save word) without inventing a transcript.
    var studyResource by remember { mutableStateOf<GermanLearningResource?>(null) }
    val completedUrls = state.completedUrls
    val lazyListState = rememberLazyListState()

    LaunchedEffect(Unit) { onRefresh() }

    val allResources = state.report?.resources.orEmpty()
    val savedResourceUrls = state.savedResources.map { it.url }.toSet()

    val resources = filterForExploreTab(
        items = (allResources + state.savedResources).distinctBy { it.url },
        tab = selectedTab,
        format = { it.format },
        isCompleted = { it.url in completedUrls }
    ).filter { r -> selectedTopic == null || r.sourceTags.contains(selectedTopic) }
        .filter { r -> selectedSource == null || r.sourceName == selectedSource }
        .let { list ->
        // Saved-only items outside the live report appear only under Abgeschlossen.
        if (selectedTab == ExploreTab.ABGESCHLOSSEN) list else list.filter { r -> allResources.any { it.url == r.url } }
    }
        .sortedByDescending { resource ->
            val contentTerms = "${resource.title} ${resource.summaryDe} ${resource.sourceName}"
                .lowercase()
                .split(Regex("[^\\p{L}\\p{M}]+"))
                .filter(String::isNotBlank)
            interestTopics.sumOf { topic ->
                val topicTerms = topic.lowercase().split(Regex("[^\\p{L}\\p{M}]+"))
                topicTerms.count { target ->
                    contentTerms.any { content -> content.startsWith(target) || target.startsWith(content) }
                }
            }
        }

    val featuredResource = resources.firstOrNull()

    // Native reader for article formats — but never for preferOriginal
    // cards (graphics/rights): those always open the original source.
    // Video/podcast/reference sources open an in-app study card with the
    // curated German description (tappable for translation + vocab), and the
    // original source stays one tap away. No transcript is invented.
    val openResource: (GermanLearningResource) -> Unit = { resource ->
        when {
            resource.format == GermanResourceFormat.VIDEO ||
                resource.format == GermanResourceFormat.PODCAST ||
                resource.format == GermanResourceFormat.NEWS_BRIEF ||
                resource.format == GermanResourceFormat.NEWS_ANALYSIS ||
                resource.format == GermanResourceFormat.SCIENCE_TALK ||
                resource.format == GermanResourceFormat.LEARNING_REFERENCE -> {
                studyResource = resource
            }
            !resource.preferOriginal &&
                (resource.format == GermanResourceFormat.ARTICLE ||
                    resource.format == GermanResourceFormat.VISUAL_MAGAZINE) -> {
                onOpenArticle(resource)
            }
            else -> uriHandler.openUri(resource.url)
        }
    }

    AmbientVibeBackdrop(modifier = modifier) {
        LazyColumn(
            modifier = Modifier.fillMaxSize(),
            state = lazyListState,
            contentPadding = PaddingValues(horizontal = DsSpace.screenX, vertical = DsSpace.lg),
            verticalArrangement = Arrangement.spacedBy(DsSpace.cardGap)
        ) {
            // Header + filters
            item {
                Column(verticalArrangement = Arrangement.spacedBy(DsSpace.md)) {
                    // Scene masthead: an atelier of cut-up real-world media.
                    GeneratedSceneCanvas(
                        contentId = "entdecken:atelier",
                        accent = palette.goldAccent,
                        ground = palette.canvasBg,
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(16.dp))
                            // Atelier light: slow aurora over the media collage.
                            .auroraWash(base = palette.canvasBg, accent = palette.goldAccent, accentAlpha = 0.16f)
                    )
                    DsScreenHeader(
                        kicker = "Entdecken",
                        title = "Echtes Deutsch",
                        subtitle = "Artikel, Podcasts, Videos — nach Interessen kuratiert",
                        trailing = {
                            Box(
                                modifier = Modifier
                                    .clip(CircleShape)
                                    .clickable(enabled = !state.isLoading, onClick = onRefresh)
                            ) {
                                if (state.isLoading) {
                                    CircularProgressIndicator(
                                        modifier = Modifier.size(24.dp).padding(2.dp),
                                        strokeWidth = 2.dp,
                                        color = palette.accentFor(DsMood.PRIMARY)
                                    )
                                } else {
                                    DsIconChip(
                                        icon = AppIcon.SWAP_VERTICAL,
                                        mood = DsMood.NEUTRAL,
                                        size = 44.dp
                                    )
                                }
                            }
                        }
                    )
                    androidx.compose.foundation.layout.FlowRow(
                        horizontalArrangement = Arrangement.spacedBy(DsSpace.sm),
                        verticalArrangement = Arrangement.spacedBy(DsSpace.sm)
                    ) {
                        ExploreTab.entries.forEach { tab ->
                            ExploreFilterPill(
                                label = tab.label,
                                selected = selectedTab == tab,
                                palette = palette,
                                onClick = { selectedTab = tab }
                            )
                        }
                    }
                    // §47.5 second filter row: Thema and Quelle, from real
                    // source metadata. Shown only when there is something to
                    // filter by, so curated minimums never show empty chips.
                    val topicOptions = remember(allResources) {
                        allResources.flatMap { it.sourceTags }.distinct().sorted()
                    }
                    val sourceOptions = remember(allResources) {
                        allResources.map { it.sourceName }.distinct().sorted()
                    }
                    if (topicOptions.isNotEmpty() || sourceOptions.isNotEmpty()) {
                        LazyRow(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(DsSpace.sm),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            if (topicOptions.isNotEmpty()) {
                                item {
                                    Text(
                                        text = "THEMA",
                                        style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                                        color = palette.textSecondary
                                    )
                                }
                                items(
                                    count = topicOptions.size,
                                    key = { index -> "topic:${topicOptions[index]}" }
                                ) { index ->
                                    val topic = topicOptions[index]
                                    ExploreFilterPill(
                                        label = topic,
                                        selected = selectedTopic == topic,
                                        palette = palette,
                                        onClick = { selectedTopic = if (selectedTopic == topic) null else topic }
                                    )
                                }
                            }
                            if (sourceOptions.isNotEmpty()) {
                                item {
                                    Text(
                                        text = "QUELLE",
                                        style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                                        color = palette.textSecondary
                                    )
                                }
                                items(
                                    count = sourceOptions.size,
                                    key = { index -> "source:${sourceOptions[index]}" }
                                ) { index ->
                                    val source = sourceOptions[index]
                                    ExploreFilterPill(
                                        label = source,
                                        selected = selectedSource == source,
                                        palette = palette,
                                        onClick = { selectedSource = if (selectedSource == source) null else source }
                                    )
                                }
                            }
                        }
                    }
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(DsSpace.sm)
                    ) {
                        DsPill(
                            text = "${resources.size} Ressourcen",
                            mood = DsMood.PRIMARY,
                            icon = AppIcon.SEARCH
                        )
                        state.error?.let {
                            Text(
                                text = it.take(120),
                                style = MaterialTheme.typography.labelSmall,
                                color = palette.accentFor(DsMood.DANGER),
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                    }
                }
            }

            // Featured
            if (featuredResource != null) {
                item {
                    DsHeroCard(mood = DsMood.PRIMARY) {
                        TopicImageWithCredit(
                            imageUrl = featuredResource.imageUrl,
                            creditDe = featuredResource.imageCreditDe,
                            creditUrl = featuredResource.url,
                            imageModifier = Modifier.height(148.dp),
                            fallback = {
                                Box(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .height(104.dp)
                                        .clip(RoundedCornerShape(14.dp))
                                        .background(
                                            Brush.linearGradient(
                                                listOf(
                                                    palette.primaryAccent.copy(alpha = 0.22f),
                                                    palette.elevatedSurface,
                                                    palette.cardSurface
                                                )
                                            )
                                        ),
                                    contentAlignment = Alignment.Center
                                ) {
                                    DsIconChip(
                                        icon = iconForFormat(featuredResource.format),
                                        mood = DsMood.PRIMARY,
                                        size = 56.dp
                                    )
                                }
                            }
                        )
                        Row(horizontalArrangement = Arrangement.spacedBy(DsSpace.sm)) {
                            DsPill(text = "Top-Thema", mood = DsMood.GOLD)
                            DsPill(
                                text = "${featuredResource.sourceName} · ${featuredResource.format.displayLabel()}",
                                mood = DsMood.NEUTRAL
                            )
                        }
                        Text(
                            text = featuredResource.title,
                            style = DsArticleTitle,
                            color = palette.textPrimary,
                            maxLines = 2,
                            overflow = TextOverflow.Ellipsis
                        )
                        if (featuredResource.summaryDe.isNotBlank()) {
                            Text(
                                text = featuredResource.summaryDe,
                                style = DsReadingBody.copy(fontSize = 15.sp, lineHeight = 24.sp),
                                color = palette.textSecondary,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                        DsGlowButton(
                            text = if (featuredResource.preferOriginal) "Original öffnen" else "Lesen",
                            onClick = { openResource(featuredResource) },
                            icon = AppIcon.READING
                        )
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(DsSpace.sm)
                        ) {
                            DsGhostAction(
                                text = if (isSaved(featuredResource)) "Gemerkt ✓" else "Merken",
                                onClick = { onToggleSave(featuredResource) },
                                modifier = Modifier.weight(1f)
                            )
                            DsGhostAction(
                                text = if (featuredResource.url in completedUrls) "Erledigt ✓" else "Erledigt",
                                onClick = { onToggleCompleted(featuredResource) },
                                modifier = Modifier.weight(1f)
                            )
                        }
                    }
                }
            }

            // Editor's picks
            val editorsPicks = resources.drop(1).take(3)
            if (editorsPicks.isNotEmpty()) {
                item {
                    DsSectionHeader(
                        title = "Redaktionstipp",
                        trailing = { DsPill(text = "${editorsPicks.size}", mood = DsMood.NEUTRAL) }
                    )
                }
                editorsPicks.forEach { resource ->
                    item {
                        ExploreStoryCard(
                            resource = resource,
                            palette = palette,
                            saved = isSaved(resource),
                            onOpen = { openResource(resource) },
                            onToggleSave = { onToggleSave(resource) },
                            completed = resource.url in completedUrls,
                            onToggleCompleted = { onToggleCompleted(resource) },
                            isCompact = false
                        )
                    }
                }
            }

            // Interest matches
            val interestResources = resources.drop(4).filter { resource ->
                interestTopics.any { topic ->
                    val contentTerms = "${resource.title} ${resource.summaryDe}".lowercase().split(Regex("[^\\p{L}\\p{M}]+"))
                    topic.lowercase().split(Regex("[^\\p{L}\\p{M}]+")).any { t -> contentTerms.contains(t) }
                }
            }.take(4)
            if (interestResources.isNotEmpty()) {
                item { DsSectionHeader(title = "Deine Interessen") }
                interestResources.forEach { resource ->
                    item {
                        ExploreStoryCard(
                            resource = resource,
                            palette = palette,
                            saved = isSaved(resource),
                            onOpen = { openResource(resource) },
                            onToggleSave = { onToggleSave(resource) },
                            completed = resource.url in completedUrls,
                            onToggleCompleted = { onToggleCompleted(resource) },
                            isCompact = true
                        )
                    }
                }
            }

            // Live feed
            val liveResources = resources.drop(4).filter { it !in interestResources }.filter { it.origin == ResourceOrigin.LIVE_FEED }
            if (liveResources.isNotEmpty()) {
                item {
                    DsSectionHeader(
                        title = "Live Radar",
                        trailing = { DsPill(text = "${liveResources.size} Signale", mood = DsMood.SECONDARY) }
                    )
                }
                liveResources.take(6).forEach { resource ->
                    item {
                        ExploreFeedCard(
                            resource = resource,
                            palette = palette,
                            onOpen = { openResource(resource) },
                            completed = resource.url in completedUrls,
                            onToggleCompleted = { onToggleCompleted(resource) }
                        )
                    }
                }
            }

            // Cached / offline
            val cachedResources = resources.filter { it.origin in setOf(ResourceOrigin.CACHED_FEED, ResourceOrigin.STALE_FEED) }
            if (cachedResources.isNotEmpty()) {
                item {
                    DsSectionHeader(
                        title = "Zuletzt geladen (Zwischenspeicher)",
                        trailing = { DsPill(text = "${cachedResources.size}", mood = DsMood.GOLD) }
                    )
                }
                cachedResources.take(4).forEach { resource ->
                    item {
                        ExploreFeedCard(
                            resource = resource,
                            palette = palette,
                            onOpen = { openResource(resource) },
                            showOfflineBadge = true,
                            completed = resource.url in completedUrls,
                            onToggleCompleted = { onToggleCompleted(resource) }
                        )
                    }
                }
            }

            // Empty / error
            if (resources.isEmpty() && !state.isLoading) {
                item {
                    DsCard {
                        Column(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalAlignment = Alignment.CenterHorizontally,
                            verticalArrangement = Arrangement.spacedBy(DsSpace.sm)
                        ) {
                            DsIconChip(
                            icon = AppIcon.SEARCH,
                            mood = DsMood.NEUTRAL,
                            size = 56.dp
                        )
                        Text(
                            text = "Nichts gefunden",
                            style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                            color = palette.textPrimary,
                            textAlign = TextAlign.Center
                        )
                            Text(
                                text = state.error ?: "Keine Ressourcen für diesen Filter gefunden.",
                                style = MaterialTheme.typography.bodySmall,
                                color = palette.textSecondary,
                                textAlign = TextAlign.Center,
                                maxLines = 3,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                        DsGlowButton(text = "Erneut laden", onClick = onRefresh)
                    }
                }
            }

            // Visual-first loading: skeleton cards, not a bare spinner
            if (state.isLoading && resources.isEmpty()) {
                items(3) { ExploreSkeletonCard() }
            }
        }
    }

    // Native article reader overlay (magazine mode, tap-a-word gloss)
    ArticleReaderOverlay(
        state = articleReaderState,
        wordLookupState = wordLookupState,
        onWordTapped = onWordTapped,
        onSaveTappedWord = onSaveTappedWord,
        onDismissWordSheet = onDismissWordSheet,
        onClose = onDismissArticle,
        onOpenOriginal = { url -> uriHandler.openUri(url) }
    )

    // In-app study card for video/podcast/reference sources: curated German
    // description is rendered tappable (translate + save word to vocab). No
    // fake transcript — the provider's own page stays one tap away.
    studyResource?.let { resource ->
        ResourceStudyCard(
            resource = resource,
            wordLookupState = wordLookupState,
            onWordTapped = onWordTapped,
            onSaveTappedWord = onSaveTappedWord,
            onDismissWordSheet = onDismissWordSheet,
            onOpenOriginal = { uriHandler.openUri(resource.url) },
            onClose = { studyResource = null }
        )
    }
}

/** In-app study surface for a source whose media itself has no usable transcript. */
@Composable
private fun ResourceStudyCard(
    resource: GermanLearningResource,
    wordLookupState: com.example.ui.WordLookupUiState,
    onWordTapped: (String, String, String, String?) -> Unit,
    onSaveTappedWord: () -> Unit,
    onDismissWordSheet: () -> Unit,
    onOpenOriginal: () -> Unit,
    onClose: () -> Unit
) {
    val palette = LocalVibePalette.current
    val audio = rememberHybridC1AudioController()
    androidx.compose.runtime.DisposableEffect(Unit) {
        onDispose { audio.release() }
    }
    val tap: (String, String) -> Unit = { word, sentence ->
        onWordTapped(word, sentence, resource.title, resource.url)
    }
    androidx.compose.material3.Surface(
        modifier = Modifier.fillMaxSize(),
        color = palette.canvasBg
    ) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .verticalScroll(rememberScrollState())
                .padding(DsSpace.screenX)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                DsIconChip(icon = AppIcon.CHEVRON_LEFT, mood = DsMood.NEUTRAL, size = 44.dp,
                    modifier = Modifier.clickable(onClick = onClose))
                DsPill(text = resource.format.name, mood = DsMood.SECONDARY)
            }
            Spacer(Modifier.height(DsSpace.md))
            Text(resource.title, style = DsArticleTitle, color = palette.textPrimary)
            Text("${resource.sourceName} · ${resource.format.name}", style = MaterialTheme.typography.labelMedium, color = palette.textSecondary)
            Spacer(Modifier.height(DsSpace.lg))

            if (resource.format == GermanResourceFormat.VIDEO) {
                PublisherMediaPage(
                    url = resource.url,
                    title = resource.title,
                    height = 260
                )
                Spacer(Modifier.height(DsSpace.lg))
            }

            // Real RSS audio for news/science feeds: play the live episode here,
            // with the publisher transcript when available and tappable words.
            resource.podcastFeedId?.takeIf { it.isNotBlank() }?.let { feedId ->
                Text("ECHTES HÖRVERSTEHEN · LIVE-FEED", style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold), color = palette.primaryAccent)
                Spacer(Modifier.height(DsSpace.sm))
                PodcastPlayerCard(
                    mission = com.example.domain.model.MediaImmersionMission(
                        id = "study_${resource.id}",
                        title = resource.title,
                        sourceName = resource.sourceName,
                        sourceType = "PODCAST",
                        podcastFeedId = feedId,
                        externalUrl = resource.url,
                        contextTrack = com.example.domain.model.ContextTrack.GENERAL,
                        mappedPillar = com.example.domain.model.C1Pillar.KONJUNKTIV,
                        difficulty = "C1.1",
                        goetheExamPartTag = "",
                        listeningMissionDe = resource.sessionUseDe ?: resource.summaryDe,
                        keyCollocationsToCatch = emptyList(),
                        spokenFeaturesNoteDe = "Aktuelle Folge vom Anbieter",
                        checkQuestionDe = "",
                        checkOptions = emptyList(),
                        correctOptionIndex = 0,
                        checkExplanationDe = "",
                        activeReactionPromptDe = "",
                        sampleSovereignReactionDe = "",
                    ),
                    audioController = audio,
                    onWordTapped = onWordTapped,
                    modifier = Modifier.fillMaxWidth()
                )
                Spacer(Modifier.height(DsSpace.lg))
            }

            // Tier-1 video transcripts: caption tracks are fetched and reviewed at
            // curation time (scripts/fetch_video_captions.py), never scraped at
            // runtime. Only reviewed tracks are served for tap-to-practice;
            // auto and metadata-only states report honestly why not.
            val videoOutcome = if (resource.format == GermanResourceFormat.VIDEO) {
                val context = LocalContext.current
                remember(resource.url) { VideoTranscriptRepository.outcomeFor(context, resource) }
            } else null
            videoOutcome?.let { outcome ->
                when (outcome) {
                    is VideoTranscriptIngestion.StudyOutcome.Served -> {
                        Text(
                            "GEPRÜFTES VIDEO-TRANSKRIPT · TIPPE EIN WORT",
                            style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                            color = palette.primaryAccent
                        )
                        Spacer(Modifier.height(DsSpace.xs))
                        DsPill(text = outcome.study.badgeDe, mood = DsMood.PRIMARY)
                        Spacer(Modifier.height(DsSpace.sm))
                        DsCard {
                            outcome.study.transcript.cues.forEach { cue ->
                                Row(
                                    modifier = Modifier.padding(vertical = 2.dp),
                                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                                ) {
                                    cue.startMs?.let { ms ->
                                        Text(
                                            "%d:%02d".format(ms / 60000, (ms % 60000) / 1000),
                                            style = MaterialTheme.typography.labelSmall,
                                            color = palette.textSecondary
                                        )
                                    }
                                    TappableGermanText(text = cue.text, onWordTapped = tap)
                                }
                            }
                        }
                        Spacer(Modifier.height(DsSpace.lg))
                    }
                    is VideoTranscriptIngestion.StudyOutcome.NotServed -> {
                        Text(
                            "VIDEO-TRANSKRIPT",
                            style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                            color = palette.primaryAccent
                        )
                        Spacer(Modifier.height(DsSpace.xs))
                        DsPill(text = outcome.review.badgeDe, mood = DsMood.NEUTRAL)
                        Spacer(Modifier.height(DsSpace.xs))
                        Text(
                            outcome.reasonDe,
                            style = MaterialTheme.typography.bodySmall,
                            color = palette.textSecondary
                        )
                        Spacer(Modifier.height(DsSpace.lg))
                    }
                }
            }
            if (videoOutcome !is VideoTranscriptIngestion.StudyOutcome.Served) {
            Text("LERNKARTE", style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold), color = palette.primaryAccent)
            Text(
                "Die folgende kuratierte Beschreibung ist kein Video-Transkript – tippe ein Wort an für Übersetzung und speichere es bei Bedarf in deinem Wortschatz.",
                style = MaterialTheme.typography.bodySmall,
                color = palette.textSecondary
            )
            }
            Spacer(Modifier.height(DsSpace.sm))
            DsCard {
                TappableGermanText(text = resource.summaryDe, onWordTapped = tap)
                resource.roleDe?.takeIf { it.isNotBlank() }?.let {
                    Spacer(Modifier.height(DsSpace.sm))
                    Text("ROLLE", style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold), color = palette.primaryAccent)
                    TappableGermanText(text = it, onWordTapped = tap)
                }
                resource.sessionUseDe?.takeIf { it.isNotBlank() }?.let {
                    Spacer(Modifier.height(DsSpace.sm))
                    Text("IM SESSION EINSATZ", style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold), color = palette.primaryAccent)
                    TappableGermanText(text = it, onWordTapped = tap)
                }
                Spacer(Modifier.height(DsSpace.sm))
                Text("ZUGANG: ${resource.accessNoteDe}", style = MaterialTheme.typography.bodySmall, color = palette.textSecondary)
            }
            Spacer(Modifier.height(DsSpace.lg))
            DsGlowButton(text = "Original öffnen ( extern)", onClick = onOpenOriginal, mood = DsMood.PRIMARY)
            Spacer(Modifier.height(DsSpace.lg))
        }
    }
    WordMeaningSheet(
        state = wordLookupState,
        onSave = onSaveTappedWord,
        onDismiss = onDismissWordSheet
    )
}

@Composable
private fun ExploreFilterPill(
    label: String,
    selected: Boolean,
    palette: VibePalette,
    onClick: () -> Unit
) {
    val accent = palette.accentFor(DsMood.PRIMARY)
    androidx.compose.material3.Surface(
        modifier = Modifier
            .clip(CircleShape)
            .clickable(onClick = onClick),
        shape = CircleShape,
        color = if (selected) accent else palette.elevatedSurface,
        border = androidx.compose.foundation.BorderStroke(1.dp, if (selected) accent else palette.borderStroke)
    ) {
        Text(
            text = label,
            modifier = Modifier.padding(horizontal = 13.dp, vertical = 9.dp),
            style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.SemiBold),
            color = if (selected) palette.onPrimaryAccent else palette.textPrimary,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis
        )
    }
}

@Composable
private fun ExploreStoryCard(
    resource: GermanLearningResource,
    palette: VibePalette,
    saved: Boolean,
    onOpen: () -> Unit,
    onToggleSave: () -> Unit,
    isCompact: Boolean,
    completed: Boolean = false,
    onToggleCompleted: () -> Unit = {}
) {
    val mood = moodForFormat(resource.format)
    val accent = palette.accentFor(mood)
    DsCard(onClick = onOpen) {
        if (!isCompact) {
            // Topic image when the source provides one (with mandatory credit);
            // otherwise the mood-tinted icon band stays the honest fallback.
            TopicImageWithCredit(
                imageUrl = resource.imageUrl,
                creditDe = resource.imageCreditDe,
                creditUrl = resource.url,
                imageModifier = Modifier.height(72.dp)
            ) {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(72.dp)
                        .clip(RoundedCornerShape(14.dp))
                        .background(
                            Brush.verticalGradient(
                                listOf(accent.copy(alpha = 0.30f), palette.canvasBg)
                            )
                        ),
                    contentAlignment = Alignment.Center
                ) {
                    DsIconChip(icon = iconForFormat(resource.format), mood = mood, size = 48.dp)
                }
            }
        }
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(DsSpace.sm)
        ) {
            DsIconChip(icon = iconForFormat(resource.format), mood = mood, size = 32.dp)
            Text(
                text = "${resource.sourceName} · ${resource.format.displayLabel()}",
                style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                color = palette.accentFor(mood),
                modifier = Modifier.weight(1f),
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
            OriginBadge(resource = resource, palette = palette)
        }
        Text(
            text = resource.title,
            style = DsArticleTitle.copy(fontSize = 16.sp, lineHeight = 21.sp),
            color = palette.textPrimary,
            maxLines = if (isCompact) 2 else 3,
            overflow = TextOverflow.Ellipsis
        )
        if (resource.summaryDe.isNotBlank()) {
            Text(
                text = resource.summaryDe,
                style = DsReadingBody.copy(fontSize = 14.sp, lineHeight = 20.sp),
                color = palette.textSecondary,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }
        if (resource.relatedSkills.isNotEmpty()) {
            Row(horizontalArrangement = Arrangement.spacedBy(DsSpace.xs)) {
                resource.relatedSkills.take(3).forEach { skill ->
                    DsPill(text = skill.labelDe, mood = DsMood.PRIMARY)
                }
            }
        }
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Text(
                text = "${estimateReadingTime(resource.summaryDe)} min" +
                    (resource.publishedAt?.let { " · $it" } ?: ""),
                style = MaterialTheme.typography.labelSmall,
                color = palette.textSecondary,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
            Box(
                modifier = Modifier
                    .clip(CircleShape)
                    .clickable(onClick = onToggleSave)
            ) {
                DsIconChip(
                    icon = AppIcon.PIN,
                    mood = if (saved) DsMood.GOLD else DsMood.NEUTRAL,
                    size = 32.dp
                )
            }
        }
        DsGhostAction(
            text = if (completed) "Abgeschlossen ✓" else "Als abgeschlossen markieren",
            onClick = onToggleCompleted
        )
    }
}

@Composable
private fun ExploreSkeletonCard() {
    val palette = LocalVibePalette.current
    DsCard {
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .height(72.dp)
                .clip(RoundedCornerShape(14.dp))
                .background(palette.elevatedSurface)
        )
        Box(
            modifier = Modifier
                .fillMaxWidth(0.7f)
                .height(16.dp)
                .clip(RoundedCornerShape(8.dp))
                .background(palette.elevatedSurface)
        )
        Box(
            modifier = Modifier
                .fillMaxWidth(0.45f)
                .height(12.dp)
                .clip(RoundedCornerShape(6.dp))
                .background(palette.elevatedSurface)
        )
    }
}

@Composable
private fun ExploreFeedCard(
    resource: GermanLearningResource,
    palette: VibePalette,
    onOpen: () -> Unit,
    showOfflineBadge: Boolean = false,
    completed: Boolean = false,
    onToggleCompleted: () -> Unit = {}
) {
    val mood = moodForFormat(resource.format)
    DsCard(onClick = onOpen, contentPadding = DsSpace.md) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(DsSpace.md)
        ) {
            DsIconChip(icon = iconForFormat(resource.format), mood = mood, size = 32.dp)
            Column(
                modifier = Modifier.weight(1f),
                verticalArrangement = Arrangement.spacedBy(DsSpace.xs)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(DsSpace.sm)
                ) {
                    Text(
                        text = resource.sourceName.uppercase(),
                        style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                        color = palette.accentFor(mood),
                        modifier = Modifier.weight(1f),
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                    if (showOfflineBadge || resource.origin in setOf(ResourceOrigin.CACHED_FEED, ResourceOrigin.STALE_FEED)) {
                        DsPill(text = "Zwischenspeicher", mood = DsMood.GOLD)
                    }
                }
                Text(
                    text = resource.title,
                    style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
                    color = palette.textPrimary,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis
                )
                Text(
                    text = "${estimateReadingTime(resource.summaryDe)} min · ${resource.format.displayLabel()}" +
                        if (resource.accessNoteDe.isNotBlank()) " · ${resource.accessNoteDe.take(40)}" else "",
                    style = MaterialTheme.typography.labelSmall,
                    color = palette.textSecondary,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                Text(
                    text = if (completed) "Abgeschlossen ✓" else "Als abgeschlossen markieren",
                    style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.SemiBold),
                    color = if (completed) palette.primaryAccent else palette.textSecondary,
                    modifier = Modifier.clickable(onClick = onToggleCompleted).padding(vertical = 4.dp)
                )
            }
        }
    }
}

@Composable
private fun OriginBadge(resource: GermanLearningResource, palette: VibePalette) {
    when (resource.origin) {
        ResourceOrigin.LIVE_FEED -> DsPill(text = "Live", mood = DsMood.SUCCESS)
        ResourceOrigin.CACHED_FEED -> DsPill(text = "Cache", mood = DsMood.GOLD)
        ResourceOrigin.STALE_FEED -> DsPill(text = "Stale", mood = DsMood.DANGER)
        else -> Unit
    }
}

private fun iconForFormat(format: GermanResourceFormat): AppIcon = when (format) {
    GermanResourceFormat.ARTICLE -> AppIcon.READING
    GermanResourceFormat.VISUAL_MAGAZINE -> AppIcon.EXPLORE
    GermanResourceFormat.VIDEO -> AppIcon.PLAY
    GermanResourceFormat.PODCAST -> AppIcon.LISTENING
    else -> AppIcon.READING
}

private fun moodForFormat(format: GermanResourceFormat): DsMood = when (format) {
    GermanResourceFormat.ARTICLE -> DsMood.PRIMARY
    GermanResourceFormat.VISUAL_MAGAZINE -> DsMood.SECONDARY
    GermanResourceFormat.VIDEO -> DsMood.SUCCESS
    GermanResourceFormat.PODCAST -> DsMood.GOLD
    else -> DsMood.NEUTRAL
}

private fun estimateReadingTime(text: String): Int {
    val words = text.split(Regex("\\s+")).count { it.isNotBlank() }
    return maxOf(1, kotlin.math.ceil(words / 200.0).toInt()) // ~200 words/min for C1 German
}

private fun GermanResourceFormat.displayLabel(): String = when (this) {
    GermanResourceFormat.ARTICLE -> "ARTIKEL"
    GermanResourceFormat.VISUAL_MAGAZINE -> "MAGAZIN"
    GermanResourceFormat.VIDEO -> "VIDEO"
    GermanResourceFormat.PODCAST -> "PODCAST"
    GermanResourceFormat.NEWS_BRIEF -> "NEWS"
    GermanResourceFormat.NEWS_ANALYSIS -> "ANALYSE"
    GermanResourceFormat.SCIENCE_TALK -> "WISSEN"
    GermanResourceFormat.LEARNING_REFERENCE -> "LERNWISSEN"
}
