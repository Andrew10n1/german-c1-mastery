package com.example.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontStyle
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.data.local.SavedWordReviewItem
import com.example.data.resource.GermanLearningResource
import com.example.data.resource.GermanResourceFormat
import com.example.ui.ds.DsScreen
import com.example.ui.ds.DsSpace
import com.example.ui.theme.DsReadingBodySmall
import com.example.ui.theme.LocalVibePalette

/** Short German label for a saved source's format, e.g. "Podcast". */
internal fun libraryFormatLabel(format: GermanResourceFormat): String = when (format) {
    GermanResourceFormat.ARTICLE -> "Text"
    GermanResourceFormat.VISUAL_MAGAZINE -> "Magazin"
    GermanResourceFormat.VIDEO -> "Video"
    GermanResourceFormat.PODCAST -> "Podcast"
    GermanResourceFormat.NEWS_BRIEF -> "Nachricht"
    GermanResourceFormat.NEWS_ANALYSIS -> "Analyse"
    GermanResourceFormat.SCIENCE_TALK -> "Wissen"
    GermanResourceFormat.LEARNING_REFERENCE -> "Nachschlagewerk"
}

/**
 * Bibliothek (30 Nov 2026 overhaul): what the learner collected, shown as a
 * publication rather than a database. Saved words are a typographic wall with
 * the sentence they were met in; saved sources are a numbered index. Both read
 * from the real Room-backed repositories — no local copies of the data.
 */
@Composable
fun BibliothekScreen(
    savedWords: List<SavedWordReviewItem>,
    savedResources: List<GermanLearningResource>,
    dueReviewCount: Int,
    onOpenWord: (word: String, sentence: String?, sourceTitle: String?, sourceUrl: String?) -> Unit,
    onReviewWords: () -> Unit,
    onOpenResource: (GermanLearningResource) -> Unit,
    onOpenReadingRoom: () -> Unit,
    onExploreMore: () -> Unit,
    modifier: Modifier = Modifier,
    isLoading: Boolean = false,
    errorMessage: String? = null
) {
    val palette = LocalVibePalette.current
    DsScreen(modifier = modifier) {
        Column(verticalArrangement = Arrangement.spacedBy(DsSpace.sm)) {
            Text(
                text = "BIBLIOTHEK",
                style = MaterialTheme.typography.labelSmall,
                letterSpacing = 2.sp,
                color = palette.primaryAccent
            )
            Text(
                text = "Was du gesammelt hast.",
                style = MaterialTheme.typography.displaySmall,
                color = palette.textPrimary,
                modifier = Modifier.semantics { heading() }
            )
            Text(
                text = when {
                    isLoading -> "Sammlung wird geladen …"
                    errorMessage != null -> "Die Sammlung konnte nicht geladen werden."
                    savedWords.isEmpty() && savedResources.isEmpty() ->
                        "Noch nichts gesammelt. Jedes markierte Wort und jede gemerkte Quelle landet hier."
                    else -> "${savedWords.size} Wörter · ${savedResources.size} gemerkte Quellen"
                },
                style = MaterialTheme.typography.bodyMedium,
                color = palette.textSecondary
            )
        }

        if (errorMessage != null) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(MaterialTheme.shapes.large)
                    .background(palette.cardSurface)
                    .padding(DsSpace.xl),
                verticalArrangement = Arrangement.spacedBy(DsSpace.sm)
            ) {
                Text(
                    text = "Kein Zugriff auf die Sammlung",
                    style = MaterialTheme.typography.titleMedium,
                    color = palette.textPrimary
                )
                Text(
                    text = errorMessage,
                    style = MaterialTheme.typography.bodySmall,
                    color = palette.textSecondary
                )
                Text(
                    text = "Erneut versuchen →",
                    style = MaterialTheme.typography.labelLarge,
                    color = palette.primaryAccent,
                    modifier = Modifier
                        .heightIn(min = 48.dp)
                        .clickable(role = Role.Button, onClick = onExploreMore)
                        .padding(top = DsSpace.md)
                )
            }
            return@DsScreen
        }

        if (isLoading) {
            repeat(3) {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(64.dp)
                        .clip(MaterialTheme.shapes.medium)
                        .background(palette.cardSurface.copy(alpha = 0.6f))
                )
            }
            return@DsScreen
        }

        if (savedWords.isEmpty() && savedResources.isEmpty()) {
            EmptyBibliothek(onExploreMore)
            return@DsScreen
        }

        ReadingRoomEntry(onOpenReadingRoom)

        if (savedWords.isNotEmpty()) {
            WordsWall(
                words = savedWords,
                dueReviewCount = dueReviewCount,
                onOpenWord = onOpenWord,
                onReviewWords = onReviewWords
            )
        }

        if (savedResources.isNotEmpty()) {
            SourcesIndex(
                resources = savedResources,
                onOpenResource = onOpenResource,
                onExploreMore = onExploreMore
            )
        }
    }
}

@Composable
private fun ReadingRoomEntry(onOpen: () -> Unit) {
    val palette = LocalVibePalette.current
    Column(verticalArrangement = Arrangement.spacedBy(DsSpace.xs)) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .heightIn(min = 56.dp)
                .clickable(role = Role.Button, onClick = onOpen)
                .padding(vertical = DsSpace.md),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = "Lesesaal",
                    style = MaterialTheme.typography.headlineLarge,
                    color = palette.textPrimary
                )
                Text(
                    text = "Passagen mit Randglossar, Satz für Satz",
                    style = MaterialTheme.typography.bodySmall,
                    color = palette.textSecondary
                )
            }
            Spacer(Modifier.width(DsSpace.md))
            Text(
                text = "Öffnen →",
                style = MaterialTheme.typography.labelLarge,
                color = palette.primaryAccent
            )
        }
        Hairline()
    }
}

@Composable
private fun WordsWall(
    words: List<SavedWordReviewItem>,
    dueReviewCount: Int,
    onOpenWord: (String, String?, String?, String?) -> Unit,
    onReviewWords: () -> Unit
) {
    val palette = LocalVibePalette.current
    Column(verticalArrangement = Arrangement.spacedBy(DsSpace.sm)) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(
                text = "DEINE WÖRTER",
                style = MaterialTheme.typography.labelSmall,
                letterSpacing = 1.8.sp,
                color = palette.primaryAccent,
                modifier = Modifier.weight(1f)
            )
            Text(
                text = if (dueReviewCount > 0) "Wiederholen · $dueReviewCount fällig" else "Wiederholen",
                style = MaterialTheme.typography.labelLarge,
                color = palette.primaryAccent,
                modifier = Modifier
                    .heightIn(min = 48.dp)
                    .clickable(role = Role.Button, onClick = onReviewWords)
                    .padding(start = DsSpace.md, top = DsSpace.md, bottom = DsSpace.md)
            )
        }
        words.take(12).forEach { item ->
            WordEntry(item = item, onClick = onOpenWord)
        }
        if (words.size > 12) {
            Text(
                text = "${words.size - 12} weitere Wörter üben →",
                style = MaterialTheme.typography.labelLarge,
                color = palette.primaryAccent,
                modifier = Modifier
                    .heightIn(min = 48.dp)
                    .clickable(role = Role.Button, onClick = onReviewWords)
                    .padding(top = DsSpace.md)
            )
        }
    }
}

@Composable
private fun WordEntry(
    item: SavedWordReviewItem,
    onClick: (String, String?, String?, String?) -> Unit
) {
    val palette = LocalVibePalette.current
    val word = item.word
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .testTag("library_word_${word.id}")
            .clickable(role = Role.Button) {
                onClick(word.word, word.contextSentence, word.sourceTitle, word.sourceUrl)
            }
            .padding(vertical = DsSpace.md),
        verticalArrangement = Arrangement.spacedBy(2.dp)
    ) {
        Row(verticalAlignment = Alignment.Bottom) {
            Text(
                text = word.lemma.ifBlank { word.word },
                style = MaterialTheme.typography.headlineMedium,
                color = palette.textPrimary,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
                modifier = Modifier.weight(1f, fill = false)
            )
            Spacer(Modifier.width(DsSpace.sm))
            Text(
                text = word.meaningDe.ifBlank { word.translation },
                style = MaterialTheme.typography.bodySmall,
                color = palette.textSecondary,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }
        val sentence = word.contextSentence.trim()
        if (sentence.isNotEmpty()) {
            Text(
                text = "„$sentence“",
                style = DsReadingBodySmall,
                fontStyle = FontStyle.Italic,
                color = palette.textSecondary,
                maxLines = 2,
                overflow = TextOverflow.Ellipsis
            )
        }
        if (word.sourceTitle.isNotBlank()) {
            Text(
                text = word.sourceTitle,
                style = MaterialTheme.typography.labelSmall,
                color = palette.textSecondary.copy(alpha = 0.75f),
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }
    }
    Hairline()
}

@Composable
private fun SourcesIndex(
    resources: List<GermanLearningResource>,
    onOpenResource: (GermanLearningResource) -> Unit,
    onExploreMore: () -> Unit
) {
    val palette = LocalVibePalette.current
    Column(verticalArrangement = Arrangement.spacedBy(DsSpace.xs)) {
        Text(
            text = "GEMERKTE QUELLEN",
            style = MaterialTheme.typography.labelSmall,
            letterSpacing = 1.8.sp,
            color = palette.primaryAccent,
            modifier = Modifier.padding(top = DsSpace.md)
        )
        resources.take(10).forEachIndexed { index, resource ->
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("library_source_${resource.id}")
                    .heightIn(min = 64.dp)
                    .clickable(role = Role.Button) { onOpenResource(resource) }
                    .padding(vertical = DsSpace.md),
                verticalAlignment = Alignment.Top
            ) {
                Text(
                    text = (index + 1).toString().padStart(2, '0'),
                    style = MaterialTheme.typography.labelSmall,
                    letterSpacing = 0.6.sp,
                    color = palette.primaryAccent,
                    modifier = Modifier.width(30.dp).padding(top = 3.dp)
                )
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = resource.title,
                        style = MaterialTheme.typography.titleMedium,
                        color = palette.textPrimary,
                        maxLines = 2,
                        overflow = TextOverflow.Ellipsis
                    )
                    Text(
                        text = "${libraryFormatLabel(resource.format)} · ${resource.sourceName}",
                        style = MaterialTheme.typography.labelSmall,
                        color = palette.textSecondary
                    )
                }
                Text(
                    text = "→",
                    style = MaterialTheme.typography.titleMedium,
                    color = palette.primaryAccent
                )
            }
            Hairline()
        }
        Text(
            text = "Mehr entdecken →",
            style = MaterialTheme.typography.labelLarge,
            color = palette.primaryAccent,
            modifier = Modifier
                .heightIn(min = 48.dp)
                .clickable(role = Role.Button, onClick = onExploreMore)
                .padding(top = DsSpace.md)
        )
    }
}

@Composable
private fun EmptyBibliothek(onExploreMore: () -> Unit) {
    val palette = LocalVibePalette.current
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .clip(MaterialTheme.shapes.large)
            .background(palette.cardSurface)
            .padding(DsSpace.xxl),
        verticalArrangement = Arrangement.spacedBy(DsSpace.md)
    ) {
        Text(
            text = "Der erste Satz zählt.",
            style = MaterialTheme.typography.headlineLarge,
            color = palette.textPrimary
        )
        Text(
            text = "Öffne einen Text, tippe ein Wort an und speichere es — es erscheint hier mit dem Satz, in dem du ihm begegnet bist.",
            style = MaterialTheme.typography.bodyMedium,
            color = palette.textSecondary
        )
        Text(
            text = "Entdecken öffnen →",
            style = MaterialTheme.typography.labelLarge,
            color = palette.primaryAccent,
            modifier = Modifier
                .heightIn(min = 48.dp)
                .clickable(role = Role.Button, onClick = onExploreMore)
                .padding(top = DsSpace.sm)
        )
    }
}

@Composable
private fun Hairline() {
    val palette = LocalVibePalette.current
    Box(
        modifier = Modifier
            .fillMaxWidth()
            .height(1.dp)
            .background(palette.borderStroke.copy(alpha = 0.6f))
    )
}
