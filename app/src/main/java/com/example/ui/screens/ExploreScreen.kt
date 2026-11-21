package com.example.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.OpenInNew
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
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
import androidx.compose.ui.platform.LocalUriHandler
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.data.resource.GermanLearningResource
import com.example.data.resource.GermanResourceFormat
import com.example.ui.ExploreUiState
import com.example.ui.components.GlowHero
import com.example.ui.theme.LocalVibePalette

private val formatFilters = listOf(
    null to "Alles",
    GermanResourceFormat.ARTICLE to "Lesen",
    GermanResourceFormat.VISUAL_MAGAZINE to "Magazin",
    GermanResourceFormat.VIDEO to "Video",
    GermanResourceFormat.PODCAST to "Audio"
)

@Composable
fun ExploreScreen(
    state: ExploreUiState,
    interestTopics: Set<String>,
    onRefresh: () -> Unit,
    modifier: Modifier = Modifier
) {
    val palette = LocalVibePalette.current
    val uriHandler = LocalUriHandler.current
    var selectedFormat by remember { mutableStateOf<GermanResourceFormat?>(null) }

    LaunchedEffect(Unit) { onRefresh() }

    Column(
        modifier = modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(horizontal = 18.dp, vertical = 16.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        val resources = state.report?.resources
            ?.filter { selectedFormat == null || it.format == selectedFormat }
            ?.sortedByDescending { resource ->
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
            .orEmpty()
        val featuredResource = resources.firstOrNull()

        Surface(
            modifier = Modifier.fillMaxWidth(),
            shape = RoundedCornerShape(24.dp),
            color = palette.imprintStageBg,
            border = androidx.compose.foundation.BorderStroke(1.dp, palette.surfaceBorderRim.copy(alpha = 0.65f))
        ) {
            Column(modifier = Modifier.padding(18.dp), verticalArrangement = Arrangement.spacedBy(7.dp)) {
                Text(
                    text = "C1 CONTENT INTELLIGENCE",
                    style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                    color = palette.heroSecondaryAccent
                )
                Text(
                    text = "Entdecke echtes Deutsch.",
                    style = MaterialTheme.typography.headlineMedium.copy(fontWeight = FontWeight.Bold),
                    color = palette.imprintStageText
                )
                Text(
                    text = "Aktuelle Artikel, Podcasts und Videos. Nach deinen Interessen priorisiert.",
                    style = MaterialTheme.typography.bodyMedium,
                    color = palette.imprintStageSubtext
                )
                Row(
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
                        text = "LIVE RADAR · ${resources.size} SIGNALE",
                        style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                        color = palette.heroSecondaryAccent
                    )
                }
            }
        }


        if (featuredResource != null) {
            GlowHero(
                title = featuredResource.title,
                subtitle = featuredResource.sourceName,
                primaryLabel = "Quelle öffnen",
                onPrimary = { uriHandler.openUri(featuredResource.url) }
            )
        } else if (!state.isLoading) {
            Text(
                text = state.error ?: "Für diesen Filter gibt es gerade keine Empfehlungen.",
                color = palette.textSecondary
            )
        }

        Row(
            modifier = Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()),
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            formatFilters.forEach { (format, label) ->
                val selected = selectedFormat == format
                Surface(
                    modifier = Modifier.clip(RoundedCornerShape(99.dp)).clickable {
                        selectedFormat = format
                    },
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

        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(
                text = "Für dich ausgewählt",
                modifier = Modifier.weight(1f),
                style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                color = palette.textPrimary
            )
            OutlinedButton(onClick = onRefresh, enabled = !state.isLoading) {
                if (state.isLoading) {
                    CircularProgressIndicator(modifier = Modifier.size(16.dp), strokeWidth = 2.dp)
                } else {
                    Icon(Icons.Rounded.Refresh, contentDescription = null)
                }
                Spacer(Modifier.width(6.dp))
                Text("Aktualisieren")
            }
        }

        if (state.error != null) {
            Text(
                text = "Live-Quellen teilweise eingeschränkt: ${state.error.take(140)}",
                style = MaterialTheme.typography.bodySmall,
                color = palette.goldAccent
            )
        }

        if (state.isLoading && resources.isEmpty()) {
            CircularProgressIndicator(color = palette.primaryAccent)
        } else if (resources.isNotEmpty()) {
            resources.forEach { resource ->
                ResourceStoryCard(
                    resource = resource,
                    onOpen = { uriHandler.openUri(resource.url) }
                )
            }
        }
    }
}

@Composable
private fun ResourceStoryCard(
    resource: GermanLearningResource,
    onOpen: () -> Unit
) {
    val palette = LocalVibePalette.current
    Surface(
        modifier = Modifier.fillMaxWidth().clickable(onClick = onOpen),
        shape = RoundedCornerShape(22.dp),
        color = palette.cardSurface,
        border = androidx.compose.foundation.BorderStroke(
            1.dp, palette.surfaceBorderRim.copy(alpha = 0.8f)
        )
    ) {
        Column {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(3.dp)
                    .background(Brush.horizontalGradient(listOf(palette.primaryAccent, palette.heroSecondaryAccent, palette.tertiaryAccent)))
            )
            Column(
                modifier = Modifier.padding(16.dp),
                verticalArrangement = Arrangement.spacedBy(9.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Text(
                        text = resource.sourceName.uppercase(),
                        style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                        color = palette.heroSecondaryAccent,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                    Surface(
                        shape = RoundedCornerShape(7.dp),
                        color = palette.primaryAccent.copy(alpha = 0.12f)
                    ) {
                        Text(
                            resource.format.displayLabel(),
                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp),
                            style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                            color = palette.heroSecondaryAccent
                        )
                    }
                }
                Text(
                    text = resource.title,
                    style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                    color = palette.textPrimary,
                    maxLines = 3,
                    overflow = TextOverflow.Ellipsis
                )
                if (resource.summaryDe.isNotBlank()) {
                    Text(
                        text = resource.summaryDe,
                        style = MaterialTheme.typography.bodySmall,
                        color = palette.textSecondary,
                        maxLines = 2,
                        overflow = TextOverflow.Ellipsis
                    )
                }
                androidx.compose.material3.HorizontalDivider(color = palette.surfaceBorderRim.copy(alpha = 0.6f))
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(7.dp)
                ) {
                    Text(
                        text = resource.accessNoteDe,
                        modifier = Modifier.weight(1f),
                        style = MaterialTheme.typography.labelSmall,
                        color = palette.textSecondary,
                        maxLines = 2,
                        overflow = TextOverflow.Ellipsis
                    )
                    Icon(
                        Icons.Rounded.OpenInNew,
                        contentDescription = "Quelle öffnen",
                        tint = palette.heroSecondaryAccent,
                        modifier = Modifier.size(18.dp)
                    )
                }
            }
        }
    }
}

private fun GermanResourceFormat.displayLabel(): String = when (this) {
    GermanResourceFormat.ARTICLE -> "ARTIKEL"
    GermanResourceFormat.VISUAL_MAGAZINE -> "MAGAZIN"
    GermanResourceFormat.VIDEO -> "VIDEO"
    GermanResourceFormat.PODCAST -> "PODCAST"
    GermanResourceFormat.LEARNING_REFERENCE -> "LERNWISSEN"
}
