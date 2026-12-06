package com.example.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.foundation.border
import androidx.compose.foundation.verticalScroll
import androidx.compose.foundation.layout.widthIn
import androidx.compose.ui.draw.drawWithCache
import androidx.compose.ui.semantics.selected
import com.example.ui.ds.DaylightGrain
import com.example.ui.ds.DaylightColors
import com.example.ui.ds.DaylightLabel
import com.example.ui.ds.daylightHero
import com.example.ui.ds.daylightSerif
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
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.sp
import com.example.data.local.SavedWordReviewItem
import com.example.data.resource.GermanLearningResource
import com.example.data.resource.GermanResourceFormat
import com.example.ui.ds.DsSpace
import com.example.ui.ds.PaletteB
import androidx.compose.runtime.saveable.rememberSaveable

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
    // 3 Dec 2026 (Instinct, Andrew): two tabs, 0 Wörter (one clean list + one primary button), 1 Texte.
    var filter by rememberSaveable { mutableStateOf(0) }
    BibliothekPage(
        modifier = modifier,
        hero = {
        BibliothekHero(
            summary = when {
                isLoading -> "Sammlung wird geladen …"
                errorMessage != null -> libraryUnavailableSummary()
                savedWords.isEmpty() && savedResources.isEmpty() && starterResources.isNotEmpty() ->
                    "Deine Startauswahl. Speichere Wörter und Quellen, damit sie hier bleiben."
                savedWords.isEmpty() && savedResources.isEmpty() && starterResources.isEmpty() ->
                    "Noch nichts gesammelt. Jedes markierte Wort und jede gemerkte Quelle landet hier."
                else -> "${savedWords.size} Wörter · ${savedResources.size} gemerkte Quellen"
            },
            onOpenReadingRoom = onOpenReadingRoom
        )
        }
    ) {
        BibliothekFilterChips(selected = filter, onSelect = { filter = it })

        if (errorMessage != null) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(androidx.compose.foundation.shape.RoundedCornerShape(16.dp))
                    .background(com.example.ui.ds.Immersive.Glass)
                    .padding(DsSpace.xl),
                verticalArrangement = Arrangement.spacedBy(DsSpace.sm)
            ) {
                Text(
                    text = libraryUnavailableTitle(),
                    style = daylightSerif(22.sp),
                    color = DaylightColors.Ivory
                )
                Text(
                    text = errorMessage,
                    style = daylightSerif(16.sp),
                    color = DaylightColors.Ivory.copy(alpha = 0.7f)
                )
                // 6 Dec 2026 (worker 3): the hand-rolled white pill is now an AppButton Primary
                // (reference spec: AppButton Primary/Secondary/Tertiary only, one primary per view).
                com.example.ui.ds.AppButton(
                    text = "Neu laden",
                    onClick = onRetry,
                    fullWidth = false,
                    modifier = Modifier.padding(top = DsSpace.md)
                )
            }
            return@BibliothekPage
        }

        if (isLoading) {
            // Worker 3: skeleton rows pulse softly (glass, alpha 0.06 to 0.14).
            val pulse = rememberScenePhase(3)
            val a = 0.10f + 0.04f * kotlin.math.sin(pulse * 2f * Math.PI.toFloat())
            repeat(3) {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(72.dp)
                        .clip(androidx.compose.foundation.shape.RoundedCornerShape(16.dp))
                        .background(androidx.compose.ui.graphics.Color.White.copy(alpha = a))
                )
            }
            return@BibliothekPage
        }

        if (savedWords.isEmpty() && savedResources.isEmpty() && starterResources.isEmpty()) {
            EmptyBibliothek(onExploreMore)
            return@BibliothekPage
        }

        if (savedWords.isEmpty() && filter == 0) {
            Text(
                text = "Noch keine Wörter. Tippe beim Lesen oder Hören ein Wort an.",
                color = DaylightColors.Ivory.copy(alpha = 0.7f),
                style = daylightSerif(16.sp)
            )
        }
        if (savedResources.isEmpty() && starterResources.isEmpty() && filter == 1) {
            Text(
                text = "Noch keine gemerkten Texte.",
                color = DaylightColors.Ivory.copy(alpha = 0.7f),
                style = daylightSerif(16.sp)
            )
            // 6 Dec 2026 (worker 3, audit D8): an empty view offers its next step, never a dead end.
            Spacer(Modifier.height(8.dp))
            com.example.ui.ds.AppButton(
                text = "Zum Lesesaal",
                onClick = onOpenReadingRoom,
                style = com.example.ui.ds.AppButtonStyle.Tertiary,
                fullWidth = false
            )
        }
        if (savedWords.isNotEmpty() && filter == 0) {
            WordsWall(
                words = savedWords,
                dueReviewCount = dueReviewCount,
                onOpenWord = onOpenWord,
                onReviewWords = onReviewWords,
                onOpenWordSource = onOpenWordSource
            )
        }

        if (savedResources.isNotEmpty() && filter == 1) {
            SourcesIndex(
                resources = savedResources,
                heading = "GEMERKTE QUELLEN",
                onOpenResource = onOpenResource,
                onExploreMore = onExploreMore
            )
        } else if (starterResources.isNotEmpty() && filter == 1) {
            SourcesIndex(
                resources = starterResources,
                heading = "ZUM ENTDECKEN",
                onOpenResource = onOpenResource,
                onExploreMore = onExploreMore
            )
        }
    }
}

@Composable
private fun WordsWall(
    words: List<SavedWordReviewItem>,
    dueReviewCount: Int,
    onOpenWord: (String, String?, String?, String?) -> Unit,
    onReviewWords: () -> Unit,
    onOpenWordSource: (String, String, String) -> Unit
) {
    var expanded by rememberSaveable { mutableStateOf(false) }
    var wordQuery by rememberSaveable { mutableStateOf("") }
    val filteredWords = remember(words, wordQuery) {
        val query = wordQuery.trim().lowercase()
        val searched = if (query.isBlank()) words else words.filter { item ->
            val word = item.word
            listOf(word.lemma, word.word, word.meaningDe, word.translation, word.contextSentence, word.sourceTitle)
                .any { it.orEmpty().lowercase().contains(query) }
        }
        LibraryWordOrdering.sorted(searched, LibraryWordSort.NEWEST)
    }
    val narrowed = wordQuery.isNotBlank()
    Column(verticalArrangement = Arrangement.spacedBy(DsSpace.sm)) {
        // One primary action (3 Dec 2026, Instinct, Andrew): flashcards, not the Üben hub.
        // 6 Dec 2026 (worker 3, rc-3 critique): full-width Primary like the Heute CTA, not a
        // left-floating compact button.
        com.example.ui.ds.AppButton(
            text = "Karten üben",
            onClick = onReviewWords,
            tag = "library_words_review"
        )
        if (words.size > 5) {
            OutlinedTextField(
                value = wordQuery,
                onValueChange = { wordQuery = it },
                modifier = Modifier.fillMaxWidth().testTag("library_words_search"),
                colors = settingsFieldColors(com.example.ui.ds.SkillAccent.Lesen),
                shape = androidx.compose.foundation.shape.RoundedCornerShape(16.dp),
                singleLine = true,
                label = { Text("Wörter und Kontext durchsuchen") },
                supportingText = { Text("${filteredWords.size} von ${words.size}") }
            )
        }
        (if (expanded || narrowed) filteredWords else filteredWords.take(12)).forEach { item ->
            WordEntry(item = item, onClick = onOpenWord, onOpenSource = onOpenWordSource)
        }
        if (filteredWords.isEmpty() && narrowed) {
            Text(
                text = "Keine passenden Wörter gefunden.",
                color = DaylightColors.Ivory.copy(alpha = 0.7f),
                style = daylightSerif(16.sp)
            )
        }
        if (words.size > 12 && !narrowed) {
            Text(
                text = if (expanded) "Weniger anzeigen ↑" else "${words.size - 12} weitere Wörter anzeigen ↓",
                style = DaylightLabel,
                color = DaylightColors.Ivory.copy(alpha = 0.85f),
                modifier = Modifier
                    .heightIn(min = 48.dp)
                    .clickable(role = Role.Button) { expanded = !expanded }
                    .testTag("library_words_expand")
                    .semantics { stateDescription = if (expanded) "Wortliste vollständig angezeigt" else "Wortliste gekürzt" }
                    .padding(top = DsSpace.md)
            )
        }
    }
}

@Composable
private fun WordEntry(
    item: SavedWordReviewItem,
    onClick: (String, String?, String?, String?) -> Unit,
    onOpenSource: (String, String, String) -> Unit,
    retrieval: Boolean = false
) {
    val word = item.word
    var revealed by remember(retrieval, word.id) { mutableStateOf(false) }
    val meaningHidden = libraryMeaningHidden(retrieval, revealed)
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .testTag("library_word_${word.id}")
            .clip(androidx.compose.foundation.shape.RoundedCornerShape(16.dp))
            .background(androidx.compose.ui.graphics.Brush.horizontalGradient(listOf(com.example.ui.ds.Immersive.Glass, androidx.compose.ui.graphics.Color.White.copy(alpha = 0.04f))))
            .clickable(role = Role.Button) {
                if (meaningHidden) revealed = true
                else onClick(word.word, word.contextSentence, word.sourceTitle, word.sourceUrl)
            }
            .padding(horizontal = 18.dp, vertical = DsSpace.md),
        verticalArrangement = Arrangement.spacedBy(2.dp)
    ) {
        // Lemma over meaning (3 Dec 2026, Instinct): side by side the long lemma ellipsized ("der Mietend…").
        Column {
            Text(
                text = word.lemma.ifBlank { word.word },
                style = daylightSerif(30.sp, italic = true),
                color = DaylightColors.Ivory,
                maxLines = 2,
                overflow = TextOverflow.Ellipsis
            )
            Text(
                text = if (meaningHidden) "Bedeutung antippen" else word.meaningDe.ifBlank { word.translation },
                style = daylightSerif(16.sp),
                color = DaylightColors.Ivory.copy(alpha = 0.7f),
                maxLines = 2,
                overflow = TextOverflow.Ellipsis
            )
        }
        val sentence = word.contextSentence.trim()
        if (sentence.isNotEmpty()) {
            Text(
                text = "„$sentence“",
                style = daylightSerif(18.sp, italic = true),
                fontStyle = FontStyle.Italic,
                color = DaylightColors.Ivory.copy(alpha = 0.7f),
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }
        if (word.sourceTitle.isNotBlank()) {
            Text(
                text = word.sourceTitle.uppercase(),
                style = DaylightLabel,
                color = DaylightColors.Ivory.copy(alpha = 0.7f).copy(alpha = 0.75f),
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }
        Row(
            horizontalArrangement = Arrangement.spacedBy(DsSpace.sm),
            verticalAlignment = Alignment.CenterVertically
        ) {
            val wordSourceUrl = word.sourceUrl
            if (!wordSourceUrl.isNullOrBlank()) {
                com.example.ui.ds.AppButton(
                    text = "Im Text öffnen",
                    onClick = { onOpenSource(word.contextSentence, word.sourceTitle, wordSourceUrl) },
                    style = com.example.ui.ds.AppButtonStyle.Tertiary,
                    fullWidth = false,
                    tag = "library_word_${word.id}_source"
                )
            }
        }
    }
}

@Composable
private fun SourcesIndex(
    resources: List<GermanLearningResource>,
    heading: String,
    onOpenResource: (GermanLearningResource) -> Unit,
    onExploreMore: () -> Unit
) {
    var expanded by rememberSaveable { mutableStateOf(false) }
    var sourceQuery by rememberSaveable { mutableStateOf("") }
    val filteredResources = remember(resources, sourceQuery) {
        val inCollection = resources
        val query = sourceQuery.trim().lowercase()
        if (query.isBlank()) inCollection else inCollection.filter { resource ->
            listOf(resource.title, resource.sourceName, libraryFormatLabel(resource.format))
                .any { it.lowercase().contains(query) }
        }
    }
    Column(verticalArrangement = Arrangement.spacedBy(DsSpace.xs)) {
        Text(
            text = heading,
            style = DaylightLabel,
            color = DaylightColors.Ivory.copy(alpha = 0.8f),
            modifier = Modifier.padding(top = DsSpace.md)
        )
        if (resources.size > 5) {
            OutlinedTextField(
                value = sourceQuery,
                onValueChange = { sourceQuery = it },
                modifier = Modifier.fillMaxWidth().testTag("library_sources_search"),
                colors = settingsFieldColors(com.example.ui.ds.SkillAccent.Lesen),
                shape = androidx.compose.foundation.shape.RoundedCornerShape(16.dp),
                singleLine = true,
                label = { Text("Quellen durchsuchen") },
                supportingText = { Text("${filteredResources.size} von ${resources.size}") }
            )
        }
        (if (expanded || sourceQuery.isNotBlank()) filteredResources else filteredResources.take(10)).forEachIndexed { index, resource ->
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("library_source_${resource.id}")
                    .daylightGlassSurface(28.dp, shadowElevation = 8.dp)
                    .heightIn(min = 64.dp)
                    .clickable(role = Role.Button) { onOpenResource(resource) }
                    .padding(DsSpace.lg),
                verticalAlignment = Alignment.Top
            ) {
                Text(
                    text = (index + 1).toString().padStart(2, '0'),
                    style = DaylightLabel,
                    color = DaylightColors.Ivory.copy(alpha = 0.8f),
                    modifier = Modifier.width(30.dp).padding(top = 3.dp)
                )
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = resource.title,
                        style = daylightSerif(22.sp),
                        color = DaylightColors.Ivory,
                        maxLines = 2,
                        overflow = TextOverflow.Ellipsis
                    )
                    Text(
                        text = "${libraryFormatLabel(resource.format)} · ${resource.sourceName}".uppercase(),
                        style = DaylightLabel,
                        color = DaylightColors.Ivory.copy(alpha = 0.7f)
                    )
                }
            }
        }
        if (filteredResources.isEmpty() && sourceQuery.isNotBlank()) {
            Text("Keine passenden Quellen gefunden.", color = DaylightColors.Ivory.copy(alpha = 0.7f), style = daylightSerif(16.sp))
        }
        if (resources.size > 10 && sourceQuery.isBlank()) {
            Text(
                text = if (expanded) "Weniger" else "+${resources.size - 10}",
                style = DaylightLabel,
                color = DaylightColors.Ivory.copy(alpha = 0.85f),
                modifier = Modifier.heightIn(min = 48.dp)
                    .clickable(role = Role.Button) { expanded = !expanded }
                    .testTag("library_sources_expand")
                    .semantics { stateDescription = if (expanded) "Quellenliste vollständig angezeigt" else "Quellenliste gekürzt" }
                    .padding(top = DsSpace.md)
            )
        }
        com.example.ui.ds.AppButton(
            text = "Mehr entdecken",
            onClick = onExploreMore,
            style = com.example.ui.ds.AppButtonStyle.Tertiary,
            fullWidth = false,
            modifier = Modifier.padding(top = DsSpace.md)
        )
    }
}

@Composable
private fun EmptyBibliothek(onExploreMore: () -> Unit) {
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .clip(MaterialTheme.shapes.large)
            .background(androidx.compose.ui.graphics.Color(0xFF0B1020).copy(alpha = 0.74f))
            .padding(DsSpace.xxl),
        verticalArrangement = Arrangement.spacedBy(DsSpace.md)
    ) {
        com.example.ui.ds.HubScene(
            com.example.ui.ds.HubSceneKind.Wortschatz,
            com.example.ui.ds.HubAccent.Wortschatz,
            Modifier.fillMaxWidth().height(140.dp)
        )
        Text(
            text = "Was bleibt, wenn du weiterliest.",
            style = daylightSerif(30.sp, italic = true),
            color = DaylightColors.Ivory
        )
        com.example.ui.ds.GlassListRow(title = "Entdecken öffnen", onClick = onExploreMore, tag = "library_empty_explore")
    }
}

@Composable
private fun BibliothekPage(
    modifier: Modifier = Modifier,
    hero: @Composable () -> Unit,
    content: @Composable androidx.compose.foundation.layout.ColumnScope.() -> Unit
) {
    androidx.compose.runtime.CompositionLocalProvider(
        androidx.compose.material3.LocalContentColor provides DaylightColors.Ivory
    ) {
        Box(modifier = modifier.fillMaxSize().background(androidx.compose.ui.graphics.Brush.verticalGradient(listOf(com.example.ui.ds.HubAccent.Wortschatz.deep.copy(alpha = 0.22f), DaylightColors.Night)))) {
            Column(modifier = Modifier.fillMaxSize().verticalScroll(rememberScrollState())) {
                hero()
                Column(
                    modifier = Modifier
                        .widthIn(max = 620.dp)
                        .fillMaxWidth()
                        .padding(horizontal = 18.dp)
                        .padding(top = DsSpace.lg, bottom = 120.dp),
                    verticalArrangement = Arrangement.spacedBy(DsSpace.sectionGap),
                    content = content
                )
            }
            DaylightGrain(modifier = Modifier.matchParentSize())
        }
    }
}

/** Alle / Wörter / Texte pills (Entdecken chip style): 34dp pill inside a 48dp target. */
@Composable
private fun BibliothekFilterChips(selected: Int, onSelect: (Int) -> Unit) {
    val labels = listOf("Wörter", "Texte")
    // 6 Dec 2026 (worker 3, rc-2 critique): a local chip, not the shared DsChip. Spec s3/s7:
    // radius 12, selected = 16% violet fill with violet text, unselected = quiet ElevatedSurface.
    Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
        labels.forEachIndexed { index, label ->
            val on = index == selected
            val fill = if (on) PaletteB.AccentViolet.copy(alpha = 0.16f) else PaletteB.ElevatedSurface
            val ink = if (on) PaletteB.AccentVioletLight else PaletteB.TextPrimary
            Box(
                modifier = Modifier
                    .clip(RoundedCornerShape(12.dp))
                    .background(fill)
                    .heightIn(min = 46.dp)
                    .clickable(role = Role.Button) { onSelect(index) }
                    .padding(horizontal = 18.dp, vertical = 10.dp)
                    .semantics { this.selected = on }
                    .testTag("library_filter_$index"),
                contentAlignment = Alignment.Center
            ) {
                Text(
                    text = label,
                    style = DaylightLabel.copy(letterSpacing = 0.sp, fontSize = 14.sp, fontWeight = FontWeight.Medium),
                    color = ink,
                    maxLines = 1
                )
            }
        }
    }
}

/**
 * Bibliothek masthead ("Tageslicht", 2 Dec 2026, Instinct; UNCOMPILED, not emulator-verified):
 * compact (190dp) version of the Entdecken masthead: navy-to-plum gradient, caps label row,
 * giant Bodoni word, count line. No photo, so no credit and no people.
 */
@Composable
private fun BibliothekHero(summary: String, onOpenReadingRoom: () -> Unit) {
    // Scene band on top, text below it: the shelf scene never sits under the headline.
    val ivory = DaylightColors.Ivory
    val heroSize = with(androidx.compose.ui.platform.LocalDensity.current) { 46.dp.toSp() }
    Column(
        modifier = Modifier.fillMaxWidth().padding(bottom = 6.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        Box(Modifier.fillMaxWidth().height(160.dp)) {
            MastheadPhoto(com.example.ui.ds.DaylightPlaces.hamburg, 0.6f, Modifier.matchParentSize(), scrimTop = 0.0f, scrimMid = 0.12f, washAlpha = 0.35f, brightness = 1.25f)
        }
        Row(
            modifier = Modifier.fillMaxWidth().padding(horizontal = 18.dp) /* 6 Dec 2026 (worker 3, rc-2 critique): hero text lands on the shared 18dp content margin */,
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Text(
                text = "BIBLIOTHEK",
                style = DaylightLabel,
                color = ivory.copy(alpha = 0.92f),
                maxLines = 1
            )
            // 6 Dec 2026 (worker 3): Lesen demoted to a Tertiary text action. As a filled Secondary it
            // outweighed the BIBLIOTHEK label and competed with the solid Karten üben action below.
            com.example.ui.ds.AppButton(
                text = "Lesen",
                onClick = onOpenReadingRoom,
                style = com.example.ui.ds.AppButtonStyle.Tertiary,
                fullWidth = false,
                tag = "library_reading_room"
            )
        }
        Text(
            text = "Fundstücke",
            style = daylightHero(heroSize),
            color = ivory,
            maxLines = 1,
            softWrap = false,
            modifier = Modifier.padding(horizontal = 18.dp) /* 6 Dec 2026 (worker 3, rc-2 critique): hero text lands on the shared 18dp content margin */.semantics { heading() }
        )
        Text(
            text = summary.uppercase(),
            style = DaylightLabel,
            color = ivory.copy(alpha = 0.9f),
            maxLines = 2,
            overflow = TextOverflow.Ellipsis,
            modifier = Modifier.padding(horizontal = 18.dp) /* 6 Dec 2026 (worker 3, rc-2 critique): hero text lands on the shared 18dp content margin */
        )
    }
}

/** Calm wording for a collection that is not available right now: no fault language. */
internal fun libraryUnavailableTitle(): String = "Sammlung gerade nicht verfügbar"
internal fun libraryUnavailableSummary(): String = "Deine Sammlung ist gerade nicht erreichbar."

/** Retrieval mode hides a word's meaning until the learner reveals it. */
internal fun libraryMeaningHidden(retrieval: Boolean, revealed: Boolean): Boolean = retrieval && !revealed
