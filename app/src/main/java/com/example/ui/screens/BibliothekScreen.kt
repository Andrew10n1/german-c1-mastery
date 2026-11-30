package com.example.ui.screens

import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import com.example.R
import com.example.ui.ds.DsKickerStyle
import com.example.ui.theme.SpectralReadingFamily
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
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.rememberScrollState
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.FilterChip
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.TextButton
import androidx.compose.ui.platform.LocalContext
import com.example.data.library.LibraryCollection
import com.example.data.library.LibraryCollectionOps
import com.example.data.library.LibraryCollectionsStore
import com.example.domain.vocabulary.LibraryWordOrdering
import com.example.domain.vocabulary.LibraryWordSort
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberSaveable
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.stateDescription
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
    onRetry: () -> Unit = onExploreMore,
    modifier: Modifier = Modifier,
    /** Opens the article/podcast a word was collected from, anchored at its sentence. */
    onOpenWordSource: (sentence: String, sourceTitle: String, sourceUrl: String) -> Unit = { _, _, _ -> },
    starterResources: List<GermanLearningResource> = emptyList(),
    isLoading: Boolean = false,
    errorMessage: String? = null
) {
    val palette = LocalVibePalette.current
    val context = LocalContext.current
    val collectionsStore = remember { LibraryCollectionsStore(context) }
    var collections by remember { mutableStateOf(collectionsStore.load()) }
    val updateCollections: (List<LibraryCollection>) -> Unit = { updated ->
        collections = updated
        collectionsStore.save(updated)
    }
    // The active collection filters words AND saved sources alike (30 Nov
    // 2026): it is one archive view, not two parallel filters.
    var activeCollectionId by rememberSaveable { mutableStateOf<String?>(null) }
    val activeCollection = collections.firstOrNull { it.id == activeCollectionId }
    var showCreateCollectionDialog by remember { mutableStateOf(false) }
    DsScreen(modifier = modifier) {
        BibliothekHero(
            summary = when {
                isLoading -> "Sammlung wird geladen …"
                errorMessage != null -> "Die Sammlung konnte nicht geladen werden."
                savedWords.isEmpty() && savedResources.isEmpty() && starterResources.isNotEmpty() ->
                    "Deine Startauswahl. Speichere Wörter und Quellen, damit sie hier bleiben."
                savedWords.isEmpty() && savedResources.isEmpty() && starterResources.isEmpty() ->
                    "Noch nichts gesammelt. Jedes markierte Wort und jede gemerkte Quelle landet hier."
                else -> "${savedWords.size} Wörter · ${savedResources.size} gemerkte Quellen"
            },
            onOpenReadingRoom = onOpenReadingRoom
        )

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
                         .clickable(role = Role.Button, onClick = onRetry)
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

        if (savedWords.isEmpty() && savedResources.isEmpty() && starterResources.isEmpty()) {
            EmptyBibliothek(onExploreMore)
            return@DsScreen
        }

        if (savedWords.isNotEmpty()) {
            WordsWall(
                words = savedWords,
                dueReviewCount = dueReviewCount,
                onOpenWord = onOpenWord,
                onReviewWords = onReviewWords,
                collections = collections,
                onCollectionsChange = updateCollections,
                onOpenWordSource = onOpenWordSource,
                activeCollection = activeCollection,
                onActiveCollectionChange = { activeCollectionId = it },
                onCreateCollection = { showCreateCollectionDialog = true }
            )
        }

        if (savedResources.isNotEmpty()) {
            SourcesIndex(
                resources = savedResources,
                heading = "GEMERKTE QUELLEN",
                onOpenResource = onOpenResource,
                onExploreMore = onExploreMore,
                collections = collections,
                activeCollection = activeCollection,
                onToggleResourceCollection = { collectionId, url ->
                    updateCollections(LibraryCollectionOps.toggleResource(collections, collectionId, url))
                },
                onCreateCollection = { showCreateCollectionDialog = true }
            )
        } else if (starterResources.isNotEmpty()) {
            SourcesIndex(
                resources = starterResources,
                heading = "ZUM ENTDECKEN",
                onOpenResource = onOpenResource,
                onExploreMore = onExploreMore
            )
        }
    }
    if (showCreateCollectionDialog) {
        CollectionNameDialog(
            title = "Neue Sammlung",
            initial = "",
            existing = collections,
            ignoreId = null,
            onDismiss = { showCreateCollectionDialog = false },
            onConfirm = { name ->
                val id = "col_" + System.currentTimeMillis().toString(36)
                val updated = LibraryCollectionOps.create(collections, name, id)
                updateCollections(updated)
                if (updated.any { it.id == id }) activeCollectionId = id
                showCreateCollectionDialog = false
            }
        )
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
    onReviewWords: () -> Unit,
    collections: List<LibraryCollection>,
    onCollectionsChange: (List<LibraryCollection>) -> Unit,
    onOpenWordSource: (String, String, String) -> Unit,
    activeCollection: LibraryCollection?,
    onActiveCollectionChange: (String?) -> Unit,
    onCreateCollection: () -> Unit
) {
    val palette = LocalVibePalette.current
    var expanded by rememberSaveable { mutableStateOf(false) }
    var wordQuery by rememberSaveable { mutableStateOf("") }
    var sortName by rememberSaveable { mutableStateOf(LibraryWordSort.NEWEST.name) }
    var activeSource by rememberSaveable { mutableStateOf<String?>(null) }
    var renameCollectionId by remember { mutableStateOf<String?>(null) }
    val sort = LibraryWordSort.entries.firstOrNull { it.name == sortName } ?: LibraryWordSort.NEWEST
    val liveIds = remember(words) { words.map { it.word.id }.toSet() }
    val sources = remember(words) { LibraryWordOrdering.sourcesWithCounts(words) }
    val filteredWords = remember(words, wordQuery, sort, activeCollection, activeSource) {
        val query = wordQuery.trim().lowercase()
        val base = words.filter { item ->
            (activeCollection == null || item.word.id in activeCollection.wordIds) &&
                (activeSource == null || item.word.sourceTitle.trim() == activeSource)
        }
        val searched = if (query.isBlank()) base else base.filter { item ->
            val word = item.word
            listOf(word.lemma, word.word, word.meaningDe, word.translation, word.contextSentence, word.sourceTitle)
                .any { it.orEmpty().lowercase().contains(query) }
        }
        LibraryWordOrdering.sorted(searched, sort)
    }
    val narrowed = wordQuery.isNotBlank() || activeCollection != null || activeSource != null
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
                    .testTag("library_words_review")
                    .padding(start = DsSpace.md, top = DsSpace.md, bottom = DsSpace.md)
            )
        }
        // Collections: the learner's own groupings. "Alle" clears the filter.
        Row(
            modifier = Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()),
            horizontalArrangement = Arrangement.spacedBy(DsSpace.sm),
            verticalAlignment = Alignment.CenterVertically
        ) {
            FilterChip(
                selected = activeCollection == null,
                onClick = { onActiveCollectionChange(null) },
                label = { Text("Alle · ${words.size}") },
                modifier = Modifier.testTag("library_collection_all")
            )
            collections.forEach { collection ->
                FilterChip(
                    selected = collection.id == activeCollection?.id,
                    onClick = {
                        onActiveCollectionChange(if (collection.id == activeCollection?.id) null else collection.id)
                    },
                    label = { Text("${collection.name} · ${collection.wordIds.count { it in liveIds }}") },
                    modifier = Modifier.testTag("library_collection_${collection.id}")
                )
            }
            TextButton(
                onClick = onCreateCollection,
                modifier = Modifier.heightIn(min = 48.dp).testTag("library_collection_new")
            ) { Text("Neue Sammlung") }
        }
        if (activeCollection != null) {
            Row(horizontalArrangement = Arrangement.spacedBy(DsSpace.sm)) {
                TextButton(
                    onClick = { renameCollectionId = activeCollection.id },
                    modifier = Modifier.heightIn(min = 48.dp)
                ) { Text("Umbenennen") }
                TextButton(
                    onClick = {
                        onCollectionsChange(LibraryCollectionOps.delete(collections, activeCollection.id))
                        onActiveCollectionChange(null)
                    },
                    modifier = Modifier.heightIn(min = 48.dp).testTag("library_collection_delete")
                ) { Text("Sammlung löschen") }
            }
        }
        Row(
            modifier = Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()),
            horizontalArrangement = Arrangement.spacedBy(DsSpace.sm),
            verticalAlignment = Alignment.CenterVertically
        ) {
            LibraryWordSort.entries.forEach { option ->
                FilterChip(
                    selected = option == sort,
                    onClick = { sortName = option.name },
                    label = { Text(option.label) },
                    modifier = Modifier.testTag("library_sort_${option.name.lowercase()}")
                )
            }
        }
        if (sources.size > 1) {
            Row(
                modifier = Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(DsSpace.sm),
                verticalAlignment = Alignment.CenterVertically
            ) {
                sources.take(12).forEach { (title, count) ->
                    FilterChip(
                        selected = title == activeSource,
                        onClick = { activeSource = if (title == activeSource) null else title },
                        label = { Text("${title.take(28)} · $count") }
                    )
                }
            }
        }
        if (words.size > 5) {
            OutlinedTextField(
                value = wordQuery,
                onValueChange = { wordQuery = it },
                modifier = Modifier.fillMaxWidth().testTag("library_words_search"),
                singleLine = true,
                label = { Text("Wörter und Kontext durchsuchen") },
                supportingText = { Text("${filteredWords.size} von ${words.size}") }
            )
        }
        (if (expanded || narrowed) filteredWords else filteredWords.take(12)).forEach { item ->
            WordEntry(
                item = item,
                onClick = onOpenWord,
                collections = collections,
                onToggleCollection = { collectionId ->
                    onCollectionsChange(LibraryCollectionOps.toggleWord(collections, collectionId, item.word.id))
                },
                onCreateCollection = onCreateCollection,
                onOpenSource = onOpenWordSource
            )
        }
        if (filteredWords.isEmpty() && narrowed) {
            Text(
                text = if (activeCollection != null && wordQuery.isBlank() && activeSource == null)
                    "Diese Sammlung ist noch leer. Füge Wörter über „Sammlung“ hinzu."
                else "Keine passenden Wörter gefunden.",
                color = palette.textSecondary,
                style = MaterialTheme.typography.bodySmall
            )
        }
        if (words.size > 12 && !narrowed) {
            Text(
                text = if (expanded) "Weniger anzeigen ↑" else "${words.size - 12} weitere Wörter anzeigen ↓",
                style = MaterialTheme.typography.labelLarge,
                color = palette.primaryAccent,
                modifier = Modifier
                    .heightIn(min = 48.dp)
                    .clickable(role = Role.Button) { expanded = !expanded }
                    .testTag("library_words_expand")
                    .semantics { stateDescription = if (expanded) "Wortliste vollständig angezeigt" else "Wortliste gekürzt" }
                    .padding(top = DsSpace.md)
            )
        }
    }
    val renaming = collections.firstOrNull { it.id == renameCollectionId }
    if (renaming != null) {
        CollectionNameDialog(
            title = "Sammlung umbenennen",
            initial = renaming.name,
            existing = collections,
            ignoreId = renaming.id,
            onDismiss = { renameCollectionId = null },
            onConfirm = { name ->
                onCollectionsChange(LibraryCollectionOps.rename(collections, renaming.id, name))
                renameCollectionId = null
            }
        )
    }
}

@Composable
private fun CollectionNameDialog(
    title: String,
    initial: String,
    existing: List<LibraryCollection>,
    ignoreId: String?,
    onDismiss: () -> Unit,
    onConfirm: (String) -> Unit
) {
    var name by remember { mutableStateOf(initial) }
    val error = if (name.isBlank()) null else LibraryCollectionOps.nameError(name, existing, ignoreId)
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(title) },
        text = {
            OutlinedTextField(
                value = name,
                onValueChange = { name = it.take(LibraryCollectionOps.MAX_NAME_LENGTH) },
                singleLine = true,
                isError = error != null,
                label = { Text("Name") },
                supportingText = { if (error != null) Text(error) },
                modifier = Modifier.fillMaxWidth().testTag("library_collection_name")
            )
        },
        confirmButton = {
            TextButton(
                onClick = { onConfirm(name) },
                enabled = name.isNotBlank() && error == null,
                modifier = Modifier.testTag("library_collection_confirm")
            ) { Text("Speichern") }
        },
        dismissButton = { TextButton(onClick = onDismiss) { Text("Abbrechen") } }
    )
}

@Composable
private fun WordEntry(
    item: SavedWordReviewItem,
    onClick: (String, String?, String?, String?) -> Unit,
    collections: List<LibraryCollection>,
    onToggleCollection: (String) -> Unit,
    onCreateCollection: () -> Unit,
    onOpenSource: (String, String, String) -> Unit
) {
    val palette = LocalVibePalette.current
    val word = item.word
    var menuOpen by remember { mutableStateOf(false) }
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
                style = MaterialTheme.typography.headlineMedium.copy(
                    fontFamily = com.example.ui.theme.SpectralReadingFamily,
                    fontWeight = androidx.compose.ui.text.font.FontWeight.Medium
                ),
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
        Row(
            horizontalArrangement = Arrangement.spacedBy(DsSpace.sm),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Box {
                TextButton(
                    onClick = { menuOpen = true },
                    modifier = Modifier.heightIn(min = 48.dp).testTag("library_word_${word.id}_collections")
                ) {
                    Text("Sammlung", style = MaterialTheme.typography.labelLarge, color = palette.primaryAccent)
                }
                DropdownMenu(expanded = menuOpen, onDismissRequest = { menuOpen = false }) {
                    collections.forEach { collection ->
                        val member = word.id in collection.wordIds
                        DropdownMenuItem(
                            text = { Text(if (member) "✓ ${collection.name}" else collection.name) },
                            onClick = {
                                onToggleCollection(collection.id)
                                menuOpen = false
                            }
                        )
                    }
                    if (collections.isNotEmpty()) HorizontalDivider()
                    DropdownMenuItem(
                        text = { Text("Neue Sammlung…") },
                        onClick = {
                            menuOpen = false
                            onCreateCollection()
                        }
                    )
                }
            }
            if (word.sourceUrl.isNotBlank()) {
                TextButton(
                    onClick = { onOpenSource(word.contextSentence, word.sourceTitle, word.sourceUrl) },
                    modifier = Modifier.heightIn(min = 48.dp).testTag("library_word_${word.id}_source")
                ) {
                    Text("Im Text öffnen", style = MaterialTheme.typography.labelLarge, color = palette.primaryAccent)
                }
            }
        }
    }
    Hairline()
}

@Composable
private fun SourcesIndex(
    resources: List<GermanLearningResource>,
    heading: String,
    onOpenResource: (GermanLearningResource) -> Unit,
    onExploreMore: () -> Unit,
    collections: List<LibraryCollection> = emptyList(),
    activeCollection: LibraryCollection? = null,
    onToggleResourceCollection: (collectionId: String, url: String) -> Unit = { _, _ -> },
    onCreateCollection: () -> Unit = {}
) {
    val palette = LocalVibePalette.current
    var expanded by rememberSaveable { mutableStateOf(false) }
    var sourceQuery by rememberSaveable { mutableStateOf("") }
    val filteredResources = remember(resources, sourceQuery, activeCollection) {
        val inCollection = if (activeCollection == null) resources
            else resources.filter { it.url in activeCollection.resourceUrls }
        val query = sourceQuery.trim().lowercase()
        if (query.isBlank()) inCollection else inCollection.filter { resource ->
            listOf(resource.title, resource.sourceName, libraryFormatLabel(resource.format))
                .any { it.lowercase().contains(query) }
        }
    }
    // Collection controls belong to the learner's own archive, not to
    // recommendations: only the saved-sources call opts in via collections.
    val collectionControls = collections.isNotEmpty() || activeCollection != null
    Column(verticalArrangement = Arrangement.spacedBy(DsSpace.xs)) {
        Text(
            text = heading,
            style = MaterialTheme.typography.labelSmall,
            letterSpacing = 1.8.sp,
            color = palette.primaryAccent,
            modifier = Modifier.padding(top = DsSpace.md)
        )
        if (resources.size > 5) {
            OutlinedTextField(
                value = sourceQuery,
                onValueChange = { sourceQuery = it },
                modifier = Modifier.fillMaxWidth().testTag("library_sources_search"),
                singleLine = true,
                label = { Text("Quellen durchsuchen") },
                supportingText = { Text("${filteredResources.size} von ${resources.size}") }
            )
        }
        if (filteredResources.isEmpty() && activeCollection != null) {
            Text(
                text = "Diese Sammlung enthält noch keine Quellen. Füge Quellen über „Sammlung“ hinzu.",
                color = palette.textSecondary,
                style = MaterialTheme.typography.bodySmall
            )
        }
        (if (expanded || sourceQuery.isNotBlank() || activeCollection != null) filteredResources else filteredResources.take(10)).forEachIndexed { index, resource ->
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
                    if (collectionControls) {
                        var menuOpen by remember { mutableStateOf(false) }
                        Box {
                            TextButton(
                                onClick = { menuOpen = true },
                                modifier = Modifier.heightIn(min = 48.dp).testTag("library_source_${resource.id}_collections")
                            ) {
                                Text("Sammlung", style = MaterialTheme.typography.labelLarge, color = palette.primaryAccent)
                            }
                            DropdownMenu(expanded = menuOpen, onDismissRequest = { menuOpen = false }) {
                                collections.forEach { collection ->
                                    val member = resource.url in collection.resourceUrls
                                    DropdownMenuItem(
                                        text = { Text(if (member) "✓ ${collection.name}" else collection.name) },
                                        onClick = {
                                            onToggleResourceCollection(collection.id, resource.url)
                                            menuOpen = false
                                        }
                                    )
                                }
                                if (collections.isNotEmpty()) HorizontalDivider()
                                DropdownMenuItem(
                                    text = { Text("Neue Sammlung…") },
                                    onClick = {
                                        menuOpen = false
                                        onCreateCollection()
                                    }
                                )
                            }
                        }
                    }
                }
                Text(
                    text = "→",
                    style = MaterialTheme.typography.titleMedium,
                    color = palette.primaryAccent
                )
            }
            Hairline()
        }
        if (filteredResources.isEmpty() && sourceQuery.isNotBlank()) {
            Text("Keine passenden Quellen gefunden.", color = palette.textSecondary, style = MaterialTheme.typography.bodySmall)
        }
        if (resources.size > 10 && sourceQuery.isBlank()) {
            Text(
                text = if (expanded) "Weniger Quellen anzeigen ↑" else "${resources.size - 10} weitere Quellen anzeigen ↓",
                style = MaterialTheme.typography.labelLarge,
                color = palette.primaryAccent,
                modifier = Modifier.heightIn(min = 48.dp)
                    .clickable(role = Role.Button) { expanded = !expanded }
                    .testTag("library_sources_expand")
                    .semantics { stateDescription = if (expanded) "Quellenliste vollständig angezeigt" else "Quellenliste gekürzt" }
                    .padding(top = DsSpace.md)
            )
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
            text = "Was bleibt, wenn du weiterliest.",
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

/**
 * Bibliothek opening (30 Nov 2026, Instinct; UNVERIFIED until a build
 * installs): a full-bleed reading-room photograph carrying the title, the
 * collection count and the one entry into the Lesesaal.
 */
@Composable
private fun BibliothekHero(summary: String, onOpenReadingRoom: () -> Unit) {
    val palette = LocalVibePalette.current
    val obsidian = palette.imprintStageBg
    Box(
        modifier = Modifier
            .bleedWidth(18.dp)
            .height(320.dp)
            .clip(RoundedCornerShape(0.dp))
            .background(obsidian)
    ) {
        Image(
            painter = painterResource(R.drawable.photo_read_dnb),
            contentDescription = "Lesesaal der Deutschen Nationalbibliothek",
            contentScale = ContentScale.Crop,
            modifier = Modifier.fillMaxSize()
        )
        Box(
            modifier = Modifier.fillMaxSize().background(
                Brush.verticalGradient(
                    0f to obsidian.copy(alpha = 0.3f),
                    0.4f to obsidian.copy(alpha = 0.3f),
                    1f to obsidian.copy(alpha = 0.95f)
                )
            )
        )
        Column(
            modifier = Modifier.align(Alignment.BottomStart).padding(22.dp),
            verticalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            Text("BIBLIOTHEK", style = DsKickerStyle, color = palette.goldAccent)
            Text(
                text = "Deine Fundstücke.",
                style = MaterialTheme.typography.displaySmall.copy(
                    fontFamily = SpectralReadingFamily,
                    fontWeight = FontWeight.Medium
                ),
                color = palette.imprintStageText,
                modifier = Modifier.semantics { heading() }
            )
            Text(summary, style = MaterialTheme.typography.bodyMedium, color = palette.imprintStageSubtext)
            Text(
                text = "LESESAAL ÖFFNEN →",
                style = DsKickerStyle,
                color = palette.goldAccent,
                modifier = Modifier
                    .heightIn(min = 48.dp)
                    .clickable(role = Role.Button, onClick = onOpenReadingRoom)
                    .testTag("library_reading_room")
                    .padding(top = 12.dp)
            )
            Text(
                text = "Foto: Raimond Spekking · CC BY-SA 4.0",
                style = MaterialTheme.typography.labelSmall.copy(fontSize = 9.sp),
                color = palette.imprintStageSubtext
            )
        }
    }
}
