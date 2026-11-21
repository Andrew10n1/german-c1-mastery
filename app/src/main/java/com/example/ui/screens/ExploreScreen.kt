package com.example.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Bookmark
import androidx.compose.material.icons.filled.Download
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.Article
import androidx.compose.material.icons.filled.VideoLibrary
import androidx.compose.material.icons.filled.Headphones
import androidx.compose.material.icons.filled.PhotoLibrary
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material.icons.rounded.OpenInNew
import androidx.compose.material.icons.rounded.MoreVert
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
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
import androidx.compose.ui.platform.LocalUriHandler
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import kotlin.math.ceil
import kotlin.math.ceil
import com.example.data.resource.GermanLearningResource
import com.example.data.resource.GermanResourceFormat
import com.example.data.resource.ResourceOrigin
import com.example.ui.ExploreUiState
import com.example.ui.components.GlowHero
import com.example.ui.theme.LocalVibePalette
import com.example.ui.theme.contentColorOnAccent

private val formatFilters = listOf(
    null to "Alle",
    GermanResourceFormat.ARTICLE to "Artikel",
    GermanResourceFormat.VISUAL_MAGAZINE to "Magazin",
    GermanResourceFormat.VIDEO to "Video",
    GermanResourceFormat.PODCAST to "Audio",
    GermanResourceFormat.LEARNING_REFERENCE to "Lernwissen"
)

@Composable
fun ExploreScreen(
    state: ExploreUiState,
    interestTopics: Set<String>,
    onRefresh: () -> Unit,
    onToggleSave: (GermanLearningResource) -> Unit,
    isSaved: (GermanLearningResource) -> Boolean,
    onGenerateExercise: (GermanLearningResource) -> Unit,
    modifier: Modifier = Modifier
) {
    val palette = LocalVibePalette.current
    val uriHandler = LocalUriHandler.current
    var selectedFormat by remember { mutableStateOf<GermanResourceFormat?>(null) }
    var showSavedOnly by remember { mutableStateOf(false) }
    val lazyListState = rememberLazyListState()

    LaunchedEffect(Unit) { onRefresh() }

    val allResources = state.report?.resources.orEmpty()
    val savedResourceUrls = state.savedResources.map { it.url }.toSet()

    val resources = allResources
        .filter { selectedFormat == null || it.format == selectedFormat }
        .filter { !showSavedOnly || savedResourceUrls.contains(it.url) }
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

    androidx.compose.foundation.lazy.LazyColumn(
        modifier = modifier.fillMaxSize(),
        state = lazyListState,
        contentPadding = androidx.compose.foundation.layout.PaddingValues(horizontal = 18.dp, vertical = 16.dp),
        verticalArrangement = Arrangement.spacedBy(20.dp)
    ) {
        // ── Header Section ──
        item {
            ExploreHeader(
                palette = palette,
                resourceCount = resources.size,
                onRefresh = onRefresh,
                isLoading = state.isLoading,
                error = state.error,
                selectedFormat = selectedFormat,
                onFormatChange = { selectedFormat = it },
                showSavedOnly = showSavedOnly,
                onSavedToggle = { showSavedOnly = it }
            )
        }

        // ── Featured Hero Article ──
        if (featuredResource != null) {
            item {
                FeaturedHeroCard(
                    resource = featuredResource,
                    palette = palette,
                    onOpen = { uriHandler.openUri(featuredResource.url) },
                    onSave = { onToggleSave(featuredResource) }
                )
            }
        }

        // ── Editor's Pick Section ──
        val editorsPicks = resources.drop(1).take(3)
        if (editorsPicks.isNotEmpty()) {
            item {
                SectionHeader(
                    title = "Redaktionstipp",
                    subtitle = "Handverlesen für dein C1-Niveau",
                    icon = { Icon(Icons.Filled.Article, contentDescription = null, tint = palette.primaryAccent) },
                    palette = palette
                )
            }
            editorsPicks.forEach { resource ->
                item {
                    EditorialStoryCard(
                        resource = resource,
                        palette = palette,
                        onOpen = { uriHandler.openUri(resource.url) },
                        onGenerateExercise = { onGenerateExercise(resource) },
                        isCompact = false
                    )
                }
            }
        }

        // ── Your Interests Section ──
        val interestResources = resources.drop(4).filter { resource ->
            interestTopics.any { topic ->
                val contentTerms = "${resource.title} ${resource.summaryDe}".lowercase().split(Regex("[^\\p{L}\\p{M}]+"))
                topic.lowercase().split(Regex("[^\\p{L}\\p{M}]+")).any { t -> contentTerms.contains(t) }
            }
        }.take(4)
        if (interestResources.isNotEmpty()) {
            item {
                SectionHeader(
                    title = "Deine Interessen",
                    subtitle = "Basierend auf deinen Themenpräferenzen",
                    icon = { Icon(Icons.Filled.Bookmark, contentDescription = null, tint = palette.primaryAccent) },
                    palette = palette
                )
            }
            interestResources.forEach { resource ->
                item {
                    EditorialStoryCard(
                        resource = resource,
                        palette = palette,
                        onOpen = { uriHandler.openUri(resource.url) },
                        onGenerateExercise = { onGenerateExercise(resource) },
                        isCompact = true
                    )
                }
            }
        }

        // ── Live Feed Section ──
        val liveResources = resources.drop(4).filter { it !in interestResources }.filter { it.origin == ResourceOrigin.LIVE_FEED }
        if (liveResources.isNotEmpty()) {
            item {
                SectionHeader(
                    title = "Live Radar",
                    subtitle = "Frisch aus den Feeds · ${liveResources.size} Signale",
                    icon = { Icon(Icons.Filled.PlayArrow, contentDescription = null, tint = palette.primaryAccent) },
                    palette = palette
                )
            }
            liveResources.take(6).forEach { resource ->
                item {
                    CompactFeedCard(
                        resource = resource,
                        palette = palette,
                        onOpen = { uriHandler.openUri(resource.url) }
                    )
                }
            }
        }

        // ── Cached / Offline Section ──
        val cachedResources = resources.filter { it.origin in setOf(ResourceOrigin.CACHED_FEED, ResourceOrigin.STALE_FEED) }
        if (cachedResources.isNotEmpty() && !showSavedOnly) {
            item {
                SectionHeader(
                    title = "Offline verfügbar",
                    subtitle = "Zuletzt geladen · ${cachedResources.size} Ressourcen",
                    icon = { Icon(Icons.Filled.Download, contentDescription = null, tint = palette.goldAccent) },
                    palette = palette
                )
            }
            cachedResources.take(4).forEach { resource ->
                item {
                    CompactFeedCard(
                        resource = resource,
                        palette = palette,
                        onOpen = { uriHandler.openUri(resource.url) },
                        showOfflineBadge = true
                    )
                }
            }
        }

        // ── Empty / Error States ──
        if (resources.isEmpty() && !state.isLoading) {
            item {
                EmptyExploreState(
                    palette = palette,
                    message = state.error ?: "Keine Ressourcen für diesen Filter gefunden.",
                    onRefresh = onRefresh
                )
            }
        }

        // ── Loading ──
        if (state.isLoading && resources.isEmpty()) {
            item {
                Box(
                    modifier = Modifier.fillMaxWidth().padding(vertical = 40.dp),
                    contentAlignment = Alignment.Center
                ) {
                    CircularProgressIndicator(color = palette.primaryAccent)
                }
            }
        }
    }
}

// ──────────────────────────────────────────────────────────────
// Components
// ──────────────────────────────────────────────────────────────

@Composable
private fun ExploreHeader(
    palette: com.example.ui.theme.VibePalette,
    resourceCount: Int,
    onRefresh: () -> Unit,
    isLoading: Boolean,
    error: String?,
    selectedFormat: GermanResourceFormat?,
    onFormatChange: (GermanResourceFormat?) -> Unit,
    showSavedOnly: Boolean,
    onSavedToggle: (Boolean) -> Unit
) {
    Surface(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(24.dp),
        color = palette.imprintStageBg,
        border = androidx.compose.foundation.BorderStroke(1.dp, palette.surfaceBorderRim.copy(alpha = 0.65f))
    ) {
        Column(modifier = Modifier.padding(18.dp), verticalArrangement = Arrangement.spacedBy(7.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                    Text(
                        text = "C1 CONTENT INTELLIGENCE",
                        style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                        color = palette.heroSecondaryAccent
                    )
                    Text(
                        text = "Entdecke echtes Deutsch",
                        style = MaterialTheme.typography.headlineMedium.copy(fontWeight = FontWeight.Bold),
                        color = palette.imprintStageText
                    )
                    Text(
                        text = "Artikel, Podcasts, Videos · Nach Interessen kuratiert",
                        style = MaterialTheme.typography.bodyMedium,
                        color = palette.imprintStageSubtext
                    )
                }
                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    // Saved toggle
                    Surface(
                        modifier = Modifier.clickable { onSavedToggle(!showSavedOnly) }
                            .padding(horizontal = 12.dp, vertical = 8.dp)
                            .clip(RoundedCornerShape(12.dp)),
                        shape = RoundedCornerShape(12.dp),
                        color = if (showSavedOnly) palette.primaryAccent else palette.cardSurface,
                        border = androidx.compose.foundation.BorderStroke(
                            1.dp, if (showSavedOnly) palette.primaryAccent else palette.borderStroke
                        )
                    ) {
                        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                            Icon(
                                Icons.Filled.Download,
                                contentDescription = null,
                                tint = if (showSavedOnly) contentColorOnAccent(palette.primaryAccent) else palette.heroSecondaryAccent,
                                modifier = Modifier.size(16.dp)
                            )
                            Text(
                                text = if (showSavedOnly) "Gespeichert" else "Offline",
                                style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.SemiBold),
                                color = if (showSavedOnly) contentColorOnAccent(palette.primaryAccent) else palette.textPrimary
                            )
                        }
                    }
                    // Refresh
                    androidx.compose.material3.IconButton(
                        onClick = onRefresh,
                        enabled = !isLoading,
                        modifier = Modifier.padding(4.dp)
                    ) {
                        if (isLoading) {
                            CircularProgressIndicator(modifier = Modifier.size(20.dp), strokeWidth = 2.dp, color = palette.primaryAccent)
                        } else {
                            Icon(Icons.Rounded.Refresh, contentDescription = "Aktualisieren", tint = palette.primaryAccent)
                        }
                    }
                }
            }

            // Format filter chips
            androidx.compose.foundation.lazy.LazyRow(
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                contentPadding = androidx.compose.foundation.layout.PaddingValues(vertical = 4.dp)
            ) {
                formatFilters.forEach { (format, label) ->
                    item {
                        val selected = selectedFormat == format
                        Surface(
                            modifier = Modifier
                                .clickable { onFormatChange(format) }
                                .clip(RoundedCornerShape(99.dp))
                                .padding(vertical = 4.dp),
                            shape = RoundedCornerShape(99.dp),
                            color = if (selected) palette.heroSecondaryAccent else palette.cardSurface,
                            border = androidx.compose.foundation.BorderStroke(
                                1.dp,
                                if (selected) palette.heroSecondaryAccent else palette.borderStroke
                            )
                        ) {
                            Text(
                                text = label,
                                modifier = Modifier.padding(horizontal = 14.dp, vertical = 9.dp),
                                style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.SemiBold),
                                color = if (selected) palette.imprintStageBg else palette.textPrimary
                            )
                        }
                    }
                }
            }

            // Live indicator
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(6.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Box(
                    modifier = Modifier
                        .size(7.dp)
                        .clip(RoundedCornerShape(99.dp))
                        .background(palette.primaryAccent)
                )
                Text(
                    text = "LIVE · $resourceCount RESSOURCEN",
                    style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                    color = palette.heroSecondaryAccent
                )
                if (error != null) {
                    Spacer(Modifier.width(8.dp))
                    Text(
                        text = "⚠ ${error.take(120)}",
                        style = MaterialTheme.typography.labelSmall,
                        color = palette.goldAccent
                    )
                }
            }
        }
    }
}

@Composable
private fun FeaturedHeroCard(
    resource: GermanLearningResource,
    palette: com.example.ui.theme.VibePalette,
    onOpen: () -> Unit,
    onSave: () -> Unit
) {
    val formatIcon = when (resource.format) {
        GermanResourceFormat.ARTICLE -> Icons.Filled.Article
        GermanResourceFormat.VISUAL_MAGAZINE -> Icons.Filled.PhotoLibrary
        GermanResourceFormat.VIDEO -> Icons.Filled.VideoLibrary
        GermanResourceFormat.PODCAST -> Icons.Filled.Headphones
        else -> Icons.Filled.Article
    }

    GlowHero(
        title = resource.title,
        subtitle = "${resource.sourceName} · ${resource.format.displayLabel()}",
        primaryLabel = "Lesen",
        onPrimary = onOpen,
        secondaryLabel = "Offline speichern",
        onSecondary = onSave,
        gradientColors = listOf(palette.primaryAccent, palette.heroSecondaryAccent, palette.tertiaryAccent)
    )
}

@Composable
private fun SectionHeader(
    title: String,
    subtitle: String,
    icon: @Composable () -> Unit,
    palette: com.example.ui.theme.VibePalette
) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        Surface(
            modifier = Modifier.size(36.dp).clip(RoundedCornerShape(12.dp)),
            shape = RoundedCornerShape(12.dp),
            color = palette.primaryAccent.copy(alpha = 0.15f)
        ) {
            Box(
                modifier = Modifier.size(36.dp),
                contentAlignment = Alignment.Center
            ) {
                icon()
            }
        }
        Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
            Text(
                text = title.uppercase(),
                style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                color = palette.textPrimary
            )
            Text(
                text = subtitle,
                style = MaterialTheme.typography.labelSmall,
                color = palette.textSecondary
            )
        }
    }
}

@Composable
private fun EditorialStoryCard(
    resource: GermanLearningResource,
    palette: com.example.ui.theme.VibePalette,
    onOpen: () -> Unit,
    onGenerateExercise: () -> Unit,
    isCompact: Boolean
) {
    val formatIcon = when (resource.format) {
        GermanResourceFormat.ARTICLE -> Icons.Filled.Article
        GermanResourceFormat.VISUAL_MAGAZINE -> Icons.Filled.PhotoLibrary
        GermanResourceFormat.VIDEO -> Icons.Filled.VideoLibrary
        GermanResourceFormat.PODCAST -> Icons.Filled.Headphones
        else -> Icons.Filled.Article
    }
    val formatColor = when (resource.format) {
        GermanResourceFormat.ARTICLE -> palette.primaryAccent
        GermanResourceFormat.VISUAL_MAGAZINE -> palette.secondaryAccent
        GermanResourceFormat.VIDEO -> palette.tertiaryAccent
        GermanResourceFormat.PODCAST -> palette.goldAccent
        else -> palette.heroSecondaryAccent
    }
    val readingTime = estimateReadingTime(resource.summaryDe)

    Surface(
        modifier = Modifier
            .fillMaxWidth()
            .clickable(onClick = onOpen),
        shape = RoundedCornerShape(22.dp),
        color = palette.cardSurface,
        border = androidx.compose.foundation.BorderStroke(
            1.dp, palette.surfaceBorderRim.copy(alpha = 0.8f)
        )
    ) {
        Column(verticalArrangement = Arrangement.spacedBy(0.dp)) {
            // Format accent bar
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(4.dp)
                    .background(Brush.horizontalGradient(listOf(formatColor, palette.heroSecondaryAccent, palette.tertiaryAccent)))
                    .clip(RoundedCornerShape(topStart = 22.dp, topEnd = 22.dp))
            )

            Column(
                modifier = Modifier.padding(18.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                // Header row
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        Surface(
                            modifier = Modifier.size(28.dp).clip(RoundedCornerShape(8.dp)),
                            shape = RoundedCornerShape(8.dp),
                            color = formatColor.copy(alpha = 0.15f)
                        ) {
                            Box(
                                modifier = Modifier.size(28.dp),
                                contentAlignment = Alignment.Center
                            ) {
                                Icon(formatIcon, contentDescription = null, tint = formatColor, modifier = Modifier.size(16.dp))
                            }
                        }
                        Column(verticalArrangement = Arrangement.spacedBy(1.dp)) {
                            Text(
                                text = resource.sourceName.uppercase(),
                                style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                                color = formatColor,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                            Text(
                                text = resource.format.displayLabel(),
                                style = MaterialTheme.typography.labelSmall.copy(fontSize = 10.sp),
                                color = palette.textSecondary
                            )
                        }
                    }
                    // Origin badge
                    if (resource.origin != ResourceOrigin.CURATED) {
                        Surface(
                            shape = RoundedCornerShape(6.dp),
                            color = when (resource.origin) {
                                ResourceOrigin.LIVE_FEED -> palette.tertiaryAccent.copy(alpha = 0.15f)
                                ResourceOrigin.CACHED_FEED -> palette.goldAccent.copy(alpha = 0.15f)
                                ResourceOrigin.STALE_FEED -> palette.warningRed.copy(alpha = 0.15f)
                                else -> palette.cardSurface
                            }
                        ) {
                            Text(
                                text = when (resource.origin) {
                                    ResourceOrigin.LIVE_FEED -> "LIVE"
                                    ResourceOrigin.CACHED_FEED -> "CACHED"
                                    ResourceOrigin.STALE_FEED -> "STALE"
                                    else -> ""
                                },
                                modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp),
                                style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold, fontSize = 9.sp),
                                color = when (resource.origin) {
                                    ResourceOrigin.LIVE_FEED -> palette.tertiaryAccent
                                    ResourceOrigin.CACHED_FEED -> palette.goldAccent
                                    ResourceOrigin.STALE_FEED -> palette.warningRed
                                    else -> palette.textSecondary
                                }
                            )
                        }
                    }
                }

                // Title
                Text(
                    text = resource.title,
                    style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                    color = palette.textPrimary,
                    maxLines = if (isCompact) 2 else 3,
                    overflow = TextOverflow.Ellipsis
                )

                // Summary
                if (resource.summaryDe.isNotBlank()) {
                    Text(
                        text = resource.summaryDe,
                        style = MaterialTheme.typography.bodySmall,
                        color = palette.textSecondary,
                        maxLines = if (isCompact) 2 else 3,
                        overflow = TextOverflow.Ellipsis
                    )
                }

                // Skills badges
                if (resource.relatedSkills.isNotEmpty()) {
                    androidx.compose.foundation.lazy.LazyRow(
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        resource.relatedSkills.take(4).forEach { skill ->
                            item {
                                Surface(
                                    shape = RoundedCornerShape(6.dp),
                                    color = palette.primaryAccent.copy(alpha = 0.1f)
                                ) {
                                    Text(
                                        text = skill.labelDe,
                                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp),
                                        style = MaterialTheme.typography.labelSmall.copy(fontSize = 10.sp, fontWeight = FontWeight.Medium),
                                        color = palette.primaryAccent
                                    )
                                }
                            }
                        }
                    }
                }

                androidx.compose.material3.HorizontalDivider(color = palette.surfaceBorderRim.copy(alpha = 0.5f))

                // Footer
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        Icon(
                            Icons.Filled.PlayArrow,
                            contentDescription = null,
                            tint = palette.textSecondary,
                            modifier = Modifier.size(14.dp)
                        )
                        Text(
                            text = "$readingTime min Lesen",
                            style = MaterialTheme.typography.labelSmall,
                            color = palette.textSecondary
                        )
                        if (resource.publishedAt != null) {
                            Text(
                                text = "· ${resource.publishedAt}",
                                style = MaterialTheme.typography.labelSmall,
                                color = palette.textSecondary
                            )
                        }
                    }
                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        // Save/Unsave button
                        androidx.compose.material3.IconButton(
                            onClick = onGenerateExercise, // Reusing this for save toggle for now
                            modifier = Modifier.padding(4.dp)
                        ) {
                            Icon(
                                if (resource.origin == ResourceOrigin.CACHED_FEED || resource.origin == ResourceOrigin.STALE_FEED)
                                    Icons.Filled.Bookmark
                                else
                                    Icons.Filled.Bookmark,
                                contentDescription = "Speichern für offline",
                                tint = palette.heroSecondaryAccent
                            )
                        }
                        // Generate exercise button
                        androidx.compose.material3.IconButton(
                            onClick = onGenerateExercise,
                            modifier = Modifier.padding(4.dp)
                        ) {
                            Icon(Icons.Filled.Article, contentDescription = "Übung generieren", tint = palette.heroSecondaryAccent)
                        }
                        // Open external
                        androidx.compose.material3.IconButton(
                            onClick = onOpen,
                            modifier = Modifier.padding(4.dp)
                        ) {
                            Icon(Icons.Rounded.OpenInNew, contentDescription = "Quelle öffnen", tint = palette.heroSecondaryAccent)
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun CompactFeedCard(
    resource: GermanLearningResource,
    palette: com.example.ui.theme.VibePalette,
    onOpen: () -> Unit,
    showOfflineBadge: Boolean = false
) {
    val formatIcon = when (resource.format) {
        GermanResourceFormat.ARTICLE -> Icons.Filled.Article
        GermanResourceFormat.VISUAL_MAGAZINE -> Icons.Filled.PhotoLibrary
        GermanResourceFormat.VIDEO -> Icons.Filled.VideoLibrary
        GermanResourceFormat.PODCAST -> Icons.Filled.Headphones
        else -> Icons.Filled.Article
    }
    val formatColor = when (resource.format) {
        GermanResourceFormat.ARTICLE -> palette.primaryAccent
        GermanResourceFormat.VISUAL_MAGAZINE -> palette.secondaryAccent
        GermanResourceFormat.VIDEO -> palette.tertiaryAccent
        GermanResourceFormat.PODCAST -> palette.goldAccent
        else -> palette.heroSecondaryAccent
    }
    val readingTime = estimateReadingTime(resource.summaryDe)

    Surface(
        modifier = Modifier
            .fillMaxWidth()
            .clickable(onClick = onOpen),
        shape = RoundedCornerShape(18.dp),
        color = palette.cardSurface,
        border = androidx.compose.foundation.BorderStroke(
            1.dp, palette.surfaceBorderRim.copy(alpha = 0.7f)
        )
    ) {
        Row(
            modifier = Modifier.padding(14.dp).fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            // Format indicator
            Box(
                modifier = Modifier
                    .width(4.dp)
                    .fillMaxHeight()
                    .background(formatColor)
                    .clip(RoundedCornerShape(2.dp))
            )

            Column(
                modifier = Modifier
                    .weight(1f)
                    .padding(vertical = 8.dp),
                verticalArrangement = Arrangement.spacedBy(4.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        Icon(formatIcon, contentDescription = null, tint = formatColor, modifier = Modifier.size(16.dp))
                        Text(
                            text = resource.sourceName.uppercase(),
                            style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                            color = formatColor
                        )
                    }
                    if (showOfflineBadge || resource.origin in setOf(ResourceOrigin.CACHED_FEED, ResourceOrigin.STALE_FEED)) {
                        Surface(
                            shape = RoundedCornerShape(4.dp),
                            color = palette.goldAccent.copy(alpha = 0.15f)
                        ) {
                            Text(
                                text = "OFFLINE",
                                modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp),
                                style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold, fontSize = 8.sp),
                                color = palette.goldAccent
                            )
                        }
                    }
                }

                Text(
                    text = resource.title,
                    style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
                    color = palette.textPrimary,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis
                )

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Text(
                        text = "$readingTime min · ${resource.format.displayLabel()}",
                        style = MaterialTheme.typography.labelSmall,
                        color = palette.textSecondary
                    )
                    if (resource.accessNoteDe.isNotBlank()) {
                        Text(
                            text = "· ${resource.accessNoteDe.take(40)}",
                            style = MaterialTheme.typography.labelSmall,
                            color = palette.textSecondary,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                }
            }

            Icon(
                Icons.Rounded.OpenInNew,
                contentDescription = "Öffnen",
                tint = palette.textSecondary,
                modifier = Modifier.size(20.dp)
            )
        }
    }
}

@Composable
private fun EmptyExploreState(
    palette: com.example.ui.theme.VibePalette,
    message: String,
    onRefresh: () -> Unit
) {
    Surface(
        modifier = Modifier.fillMaxWidth().padding(vertical = 40.dp),
        shape = RoundedCornerShape(24.dp),
        color = palette.imprintStageBg,
        border = androidx.compose.foundation.BorderStroke(1.dp, palette.surfaceBorderRim.copy(alpha = 0.5f))
    ) {
        Column(
            modifier = Modifier.padding(32.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Icon(Icons.Filled.Article, contentDescription = null, tint = palette.textSecondary.copy(alpha = 0.5f), modifier = Modifier.size(48.dp))
            Text(
                text = "Nichts gefunden",
                style = MaterialTheme.typography.titleLarge.copy(fontWeight = FontWeight.Bold),
                color = palette.textPrimary
            )
            Text(
                text = message,
                style = MaterialTheme.typography.bodyMedium,
                color = palette.textSecondary,
                textAlign = androidx.compose.ui.text.style.TextAlign.Center,
                maxLines = 3,
                overflow = TextOverflow.Ellipsis
            )
            androidx.compose.material3.Button(onClick = onRefresh) {
                Text("Erneut laden", style = MaterialTheme.typography.labelLarge)
            }
        }
    }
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
    GermanResourceFormat.LEARNING_REFERENCE -> "LERNWISSEN"
}