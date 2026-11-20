package com.example.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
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
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.AutoAwesome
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
        Column(
            modifier = Modifier.fillMaxWidth().padding(top = 8.dp),
            verticalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            Text(
                text = "DIE WELT AUF DEUTSCH",
                style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                color = palette.primaryAccent
            )
            Text(
                text = "Entdecken",
                style = MaterialTheme.typography.headlineLarge.copy(fontWeight = FontWeight.Bold),
                color = palette.textPrimary
            )
            Text(
                text = "Ausgewählte Geschichten, die deinen Lernfokus mit echtem Deutsch verbinden.",
                style = MaterialTheme.typography.bodyMedium,
                color = palette.textSecondary
            )
        }

        Surface(
            modifier = Modifier.fillMaxWidth(),
            shape = RoundedCornerShape(24.dp),
            color = palette.imprintStageBg
        ) {
            Row(
                modifier = Modifier.padding(18.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(14.dp)
            ) {
                Box(
                    modifier = Modifier
                        .size(48.dp)
                        .clip(CircleShape)
                        .background(
                            Brush.linearGradient(listOf(palette.primaryAccent, palette.secondaryAccent))
                        ),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        Icons.Rounded.AutoAwesome,
                        contentDescription = null,
                        tint = palette.onPrimaryAccent
                    )
                }
                Column(verticalArrangement = Arrangement.spacedBy(3.dp)) {
                    Text(
                        text = "Dein Interesse. Dein Niveau. Dein Deutsch.",
                        style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
                        color = palette.imprintStageText
                    )
                    Text(
                        text = "Der Controller priorisiert passende Quellen, wenn ein Lernziel davon profitiert.",
                        style = MaterialTheme.typography.bodySmall,
                        color = palette.imprintStageSubtext
                    )
                }
            }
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
                    color = if (selected) palette.primaryAccent else palette.cardSurface,
                    border = androidx.compose.foundation.BorderStroke(
                        1.dp,
                        if (selected) palette.primaryAccent else palette.borderStroke
                    )
                ) {
                    Text(
                        text = label,
                        modifier = Modifier.padding(horizontal = 14.dp, vertical = 9.dp),
                        style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.SemiBold),
                        color = if (selected) palette.onPrimaryAccent else palette.textPrimary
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
        if (state.isLoading && resources.isEmpty()) {
            CircularProgressIndicator(color = palette.primaryAccent)
        } else if (resources.isEmpty()) {
            Text(
                text = state.error ?: "Für diesen Filter gibt es gerade keine Empfehlungen.",
                color = palette.textSecondary
            )
        } else {
            resources.forEachIndexed { index, resource ->
                ResourceStoryCard(
                    resource = resource,
                    featured = index == 0,
                    onOpen = { uriHandler.openUri(resource.url) }
                )
            }
        }
    }
}

@Composable
private fun ResourceStoryCard(
    resource: GermanLearningResource,
    featured: Boolean,
    onOpen: () -> Unit
) {
    val palette = LocalVibePalette.current
    Surface(
        modifier = Modifier.fillMaxWidth().clickable(onClick = onOpen),
        shape = RoundedCornerShape(if (featured) 26.dp else 20.dp),
        color = if (featured) palette.imprintStageBg else palette.cardSurface,
        border = androidx.compose.foundation.BorderStroke(
            1.dp,
            if (featured) palette.primaryAccent.copy(alpha = 0.35f) else palette.borderStroke
        )
    ) {
        Column(
            modifier = Modifier.padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = "${resource.sourceName.uppercase()}  ·  ${resource.format.displayLabel()}",
                    modifier = Modifier.weight(1f),
                    style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                    color = palette.primaryAccent
                )
                Icon(
                    Icons.Rounded.OpenInNew,
                    contentDescription = "Quelle öffnen",
                    tint = if (featured) palette.imprintStageSubtext else palette.textSecondary
                )
            }
            Text(
                text = resource.title,
                style = if (featured) MaterialTheme.typography.titleLarge.copy(fontWeight = FontWeight.Bold)
                else MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.SemiBold),
                color = if (featured) palette.imprintStageText else palette.textPrimary,
                maxLines = 3,
                overflow = TextOverflow.Ellipsis
            )
            if (resource.summaryDe.isNotBlank()) {
                Text(
                    text = resource.summaryDe,
                    style = MaterialTheme.typography.bodySmall,
                    color = if (featured) palette.imprintStageSubtext else palette.textSecondary,
                    maxLines = if (featured) 4 else 3,
                    overflow = TextOverflow.Ellipsis
                )
            }
            Text(
                text = resource.accessNoteDe,
                style = MaterialTheme.typography.labelSmall,
                color = if (featured) palette.goldAccent else palette.textSecondary
            )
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
