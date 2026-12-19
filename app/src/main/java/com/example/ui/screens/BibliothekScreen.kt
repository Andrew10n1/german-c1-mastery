package com.example.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.Offset
import androidx.compose.foundation.border
import androidx.compose.foundation.verticalScroll
import androidx.compose.foundation.layout.widthIn
import androidx.compose.ui.draw.drawWithCache
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.selection.selectableGroup
import com.example.ui.ds.DaylightLabel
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
import androidx.compose.foundation.layout.offset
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
import androidx.compose.ui.draw.clipToBounds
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
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.saveable.rememberSaveableStateHolder
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.semantics.LiveRegionMode
import androidx.compose.ui.semantics.liveRegion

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
    errorMessage: String? = null,
    focusWords: Boolean = false,
    recommendationsLoading: Boolean = false,
    recommendationsError: String? = null,
) {
    // 3 Dec 2026 (Instinct, Andrew): two tabs, 0 Wörter (one clean list + one primary button), 1 Texte.
    var filter by rememberSaveable { mutableStateOf(0) }
    val tabs = rememberSaveableStateHolder()
    androidx.compose.runtime.LaunchedEffect(focusWords) { if (focusWords) filter = 0 }
    BibliothekPage(
        modifier = modifier,
        archivePosition = if (filter == 0) 0f else 1f,
        hero = {
        BibliothekHero(
            summary = when {
                isLoading -> "Sammlung wird geladen …"
                errorMessage != null -> libraryUnavailableSummary()
                savedWords.isEmpty() && savedResources.isEmpty() && starterResources.isNotEmpty() ->
                    "Deine Startauswahl. Speichere Wörter und Quellen, damit sie hier bleiben."
                savedWords.isEmpty() && savedResources.isEmpty() && starterResources.isEmpty() ->
                    "Noch nichts gesammelt. Jedes markierte Wort und jede gemerkte Quelle landet hier."
                else -> "${if (savedWords.size == 1) "1 Wort" else "${savedWords.size} Wörter"} · ${if (savedResources.size == 1) "1 gemerkte Quelle" else "${savedResources.size} gemerkte Quellen"}"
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
                    .background(SbeColors.Surface1)
                    .border(1.dp, SbeColors.Hairline, androidx.compose.foundation.shape.RoundedCornerShape(16.dp))
                    .padding(DsSpace.xl),
                verticalArrangement = Arrangement.spacedBy(DsSpace.sm)
            ) {
                Text(
                    text = libraryUnavailableTitle(),
                    style = daylightSerif(24.sp),
                    color = SbeColors.TextPrimary
                )
                Text(
                    text = errorMessage,
                    style = DaylightLabel.copy(fontSize = 15.sp, lineHeight = 22.sp, letterSpacing = 0.sp, fontWeight = FontWeight.Normal),
                    color = SbeColors.TextSecondary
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
            val a = 0.75f + 0.25f * kotlin.math.sin(pulse * 2f * Math.PI.toFloat())
            repeat(3) {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(88.dp)
                        .clip(androidx.compose.foundation.shape.RoundedCornerShape(16.dp))
                        .background(SbeColors.Surface2.copy(alpha = a))
                )
            }
            return@BibliothekPage
        }

        val noRecommendationsYet = recommendationsLoading || recommendationsError != null
        if (savedWords.isEmpty() && savedResources.isEmpty() && starterResources.isEmpty() && !noRecommendationsYet) {
            EmptyBibliothek(onExploreMore)
            return@BibliothekPage
        }

        if (savedWords.isEmpty() && filter == 0) {
            // 6 Dec 2026 (worker 3, item 5): a designed state - title, one sentence, one action.
            BibliothekEmptyPanel(
                title = "Noch keine Wörter",
                body = "Tippe beim Lesen oder Hören ein Wort an, um es hier zu sammeln.",
                actionLabel = "Zu Entdecken",
                onAction = onOpenReadingRoom,
                tag = "library_empty_words"
            )
        }
        if (filter == 0 && savedWords.isNotEmpty()) {
            tabs.SaveableStateProvider("words") {
                WordsWall(
                    words = savedWords,
                    dueReviewCount = dueReviewCount,
                    onOpenWord = onOpenWord,
                    onReviewWords = onReviewWords,
                    onOpenWordSource = onOpenWordSource
                )
            }
        } else if (filter == 1) {
            when {
                savedResources.isNotEmpty() -> tabs.SaveableStateProvider("saved-sources") {
                    SourcesIndex(savedResources, "GEMERKTE QUELLEN", onOpenResource, onExploreMore)
                }
                starterResources.isNotEmpty() -> tabs.SaveableStateProvider("discovery") {
                    SourcesIndex(starterResources, "ZUM ENTDECKEN", onOpenResource, onExploreMore)
                }
                noRecommendationsYet -> LibraryRecommendationsStatus(recommendationsLoading, onRetry)
                else -> BibliothekEmptyPanel(
                    title = "Noch keine gemerkten Texte",
                    body = "Merke dir Artikel und Podcasts in Entdecken, dann bleiben sie hier.",
                    actionLabel = "Zu Entdecken",
                    onAction = onOpenReadingRoom,
                    tag = "library_empty_texts"
                )
            }
        }
    }
}

@Composable
private fun LibraryRecommendationsStatus(loading: Boolean, onRetry: () -> Unit) {
    Box(Modifier.fillMaxWidth().height(1.dp).background(SbeColors.Hairline))
    Column(Modifier.fillMaxWidth().testTag("library_recommendations_status"),
        verticalArrangement = Arrangement.spacedBy(DsSpace.sm)) {
        Text("Noch keine gemerkten Texte", style = daylightSerif(26.sp), color = SbeColors.TextPrimary)
        Text(if (loading) "Vorschläge werden geladen …" else "Neue Vorschläge konnten nicht geladen werden.",
            style = DaylightLabel.copy(letterSpacing = 0.sp, fontWeight = FontWeight.Normal), color = SbeColors.TextSecondary,
            modifier = Modifier.semantics { liveRegion = LiveRegionMode.Polite })
        if (!loading) com.example.ui.ds.AppButton("Vorschläge neu laden", onRetry,
            style = com.example.ui.ds.AppButtonStyle.Secondary, tag = "library_recommendations_retry")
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
        // 6 Dec 2026 (worker 3, item 3): the wall doubles as the review queue - scheduled words
        // first (earliest review first), the unscheduled rest newest-first. Both keys are real
        // stored fields (srs_card_state.nextReviewAt, saved_word_senses.createdAt).
        searched.sortedWith(
            compareBy<SavedWordReviewItem> { it.nextReviewAt ?: Long.MAX_VALUE }
                .thenByDescending { it.word.createdAt }
        )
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
        (if (expanded || narrowed) filteredWords else filteredWords.take(12)).forEachIndexed { index, item ->
            // Entrance stagger for the first rows only; later rows (and rows after a search) appear at once.
            WordEntry(item = item, onClick = onOpenWord, onOpenSource = onOpenWordSource, enterIndex = if (index < 6 && !narrowed) index else null)
        }
        if (filteredWords.isEmpty() && narrowed) {
            Text(
                text = "Keine passenden Wörter gefunden.",
                color = SbeColors.TextSecondary,
                style = daylightSerif(18.sp)
            )
        }
        if (words.size > 12 && !narrowed) {
            Text(
                text = if (expanded) "Weniger anzeigen ↑" else "${words.size - 12} weitere Wörter anzeigen ↓",
                style = DaylightLabel,
                color = SbeColors.AccentText,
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
    retrieval: Boolean = false,
    /** Stagger index for the entrance; null = appear instantly. */
    enterIndex: Int? = null
) {
    val word = item.word
    var revealed by remember(retrieval, word.id) { mutableStateOf(false) }
    val meaningHidden = libraryMeaningHidden(retrieval, revealed)
    val due = item.nextReviewAt?.let { it <= System.currentTimeMillis() } == true
    // Editorial entry (11 Dec 2026): no box per word. A hairline separates entries, so the list
    // reads as a glossary page instead of a stack of identical cards.
    val rule = SbeColors.HairlineStrong
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .sbeEnter(enterIndex ?: 0, enabled = enterIndex != null)
            .sbePress(
                onClick = {
                    if (meaningHidden) revealed = true
                    else onClick(word.word, word.contextSentence, word.sourceTitle, word.sourceUrl)
                },
                onClickLabel = if (meaningHidden) "Bedeutung zeigen" else "Wort öffnen"
            )
            .testTag("library_word_${word.id}")
            .drawBehind {
                drawLine(rule, Offset(0f, size.height), Offset(size.width, size.height), strokeWidth = 1.dp.toPx())
            }
            .padding(vertical = DsSpace.lg),
        verticalArrangement = Arrangement.spacedBy(4.dp)
    ) {
        // Lemma over meaning: side by side the long lemma ellipsized ("der Mietend…").
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.Top,
            horizontalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Text(
                text = word.lemma.ifBlank { word.word },
                style = daylightSerif(28.sp),
                color = SbeColors.TextPrimary,
                maxLines = 2,
                overflow = TextOverflow.Ellipsis,
                modifier = Modifier.weight(1f)
            )
            if (due) {
                // Violet, not gold: gold is reserved for achievements.
                Box(
                    modifier = Modifier
                        .testTag("library_word_due_${word.id}")
                        .heightIn(min = 24.dp)
                        .clip(RoundedCornerShape(12.dp))
                        .background(SbeColors.Accent)
                        .padding(horizontal = 10.dp, vertical = 3.dp),
                    contentAlignment = Alignment.Center
                ) {
                    Text(
                        text = "Fällig",
                        style = DaylightLabel.copy(letterSpacing = 0.sp),
                        color = SbeColors.OnAccent,
                        maxLines = 1
                    )
                }
            }
        }
        Text(
            text = if (meaningHidden) "Bedeutung antippen" else word.meaningDe.ifBlank { word.translation },
            style = DaylightLabel.copy(fontSize = 15.sp, lineHeight = 22.sp, letterSpacing = 0.sp, fontWeight = FontWeight.Normal),
            color = SbeColors.TextSecondary,
            maxLines = 2,
            overflow = TextOverflow.Ellipsis
        )
        val sentence = word.contextSentence.trim()
        if (sentence.isNotEmpty()) {
            Text(
                text = "„$sentence“",
                style = daylightSerif(18.sp, italic = true),
                color = SbeColors.TextSecondary,
                maxLines = 2,
                overflow = TextOverflow.Ellipsis,
                modifier = Modifier.padding(top = 4.dp)
            )
        }
        if (word.sourceTitle.isNotBlank()) {
            Text(
                text = word.sourceTitle.uppercase(),
                style = DaylightLabel,
                color = SbeColors.AccentText,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
                modifier = Modifier.padding(top = 6.dp)
            )
        }
        // Real review context on every row: the register when it says more than "neutral", the
        // collected date and the SRS standing (all stored fields). "Fällig" is the badge above.
        val wordMeta = buildList {
            val register = word.registerDe.trim()
            if (register.isNotEmpty() && !register.equals("neutral", ignoreCase = true)) add(register)
            if (word.createdAt > 0L) add("Gesammelt am ${libraryShortDate(word.createdAt)}")
            val reviewAt = item.nextReviewAt
            if (reviewAt != null && reviewAt > System.currentTimeMillis()) {
                add("Wiederholung am ${libraryShortDate(reviewAt)}")
            }
        }
        if (wordMeta.isNotEmpty()) {
            Text(
                text = wordMeta.joinToString(" · "),
                style = DaylightLabel.copy(letterSpacing = 0.sp, fontWeight = FontWeight.Normal),
                color = SbeColors.TextTertiary,
                maxLines = 2,
                overflow = TextOverflow.Ellipsis
            )
        }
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

@Composable
private fun SourcesIndex(
    resources: List<GermanLearningResource>,
    heading: String,
    onOpenResource: (GermanLearningResource) -> Unit,
    onExploreMore: () -> Unit
) {
    var expanded by rememberSaveable { mutableStateOf(false) }
    var sourceQuery by rememberSaveable { mutableStateOf("") }
    val largeText = LocalDensity.current.fontScale > 1.2f
    val filteredResources = remember(resources, sourceQuery) {
        val query = sourceQuery.trim().lowercase()
        val searched = if (query.isBlank()) resources else resources.filter { resource ->
            listOf(resource.title, resource.sourceName, libraryFormatLabel(resource.format))
                .any { it.lowercase().contains(query) }
        }
        // 6 Dec 2026 (worker 3, item 3): grouped by format when the shelf holds more than one
        // (stable sort keeps each group's inner order), newest publication first inside -
        // publishedAt is an ISO date or datetime string and sorts lexicographically; undated
        // entries sink to the end of their group.
        val byDate = searched.sortedByDescending { resource ->
            resource.publishedAt?.takeIf { date -> date.isNotBlank() }
        }
        if (byDate.map { it.format }.distinct().size > 1) byDate.sortedBy { it.format.ordinal } else byDate
    }
    Column(verticalArrangement = Arrangement.spacedBy(DsSpace.xs)) {
        Text(
            text = heading,
            style = DaylightLabel,
            color = SbeColors.TextTertiary,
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
        val visibleResources = if (expanded || sourceQuery.isNotBlank()) filteredResources else filteredResources.take(10)
        // 6 Dec 2026 (worker 3, item 3): a small caps header per format group when the shelf
        // mixes formats; a single-format shelf stays one flat numbered index.
        val showFormatGroups = visibleResources.map { it.format }.distinct().size > 1
        var lastGroupFormat: GermanResourceFormat? = null
        visibleResources.forEachIndexed { index, resource ->
            if (showFormatGroups && resource.format != lastGroupFormat) {
                lastGroupFormat = resource.format
                Text(
                    text = libraryFormatLabel(resource.format).uppercase(),
                    style = DaylightLabel,
                    color = SbeColors.AccentText,
                    modifier = Modifier.padding(top = DsSpace.sm)
                )
            }
            val rowShape = RoundedCornerShape(16.dp)
            // Flat Surface 1 row (no shadow, no translucent glass): the page behind never shows through.
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .sbeEnter(index, enabled = index < 6 && sourceQuery.isBlank())
                    .sbePress(onClick = { onOpenResource(resource) }, onClickLabel = "Quelle öffnen")
                    .testTag("library_source_${resource.id}")
                    .clip(rowShape)
                    .background(SbeColors.Surface1)
                    .border(1.dp, SbeColors.Hairline, rowShape)
                    .heightIn(min = 64.dp)
                    .padding(DsSpace.lg),
                verticalAlignment = Alignment.Top,
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Text(
                    text = (index + 1).toString().padStart(2, '0'),
                    style = DaylightLabel,
                    color = SbeColors.TextTertiary,
                    modifier = Modifier.widthIn(min = 26.dp).padding(top = 6.dp)
                )
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = resource.title,
                        style = daylightSerif(24.sp),
                        color = SbeColors.TextPrimary,
                        maxLines = if (largeText) Int.MAX_VALUE else 3,
                        overflow = TextOverflow.Ellipsis
                    )
                    // 6 Dec 2026 (worker 3, item 3): format (when not already the group header),
                    // source and the real publish date on the meta line; the stored summary
                    // carries the row's context.
                    val sourceMeta = buildList {
                        if (!showFormatGroups) add(libraryFormatLabel(resource.format))
                        if (resource.sourceName.isNotBlank()) add(resource.sourceName)
                        resource.publishedAt?.takeIf { it.isNotBlank() }?.let { add(libraryPublishedLabel(it)) }
                    }
                    Text(
                        text = sourceMeta.joinToString(" · ").uppercase(),
                        style = DaylightLabel,
                        color = SbeColors.AccentText,
                        maxLines = 2,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier.padding(top = 2.dp)
                    )
                    if (resource.summaryDe.isNotBlank()) {
                        Text(
                            text = resource.summaryDe,
                            style = DaylightLabel.copy(fontSize = 14.sp, lineHeight = 20.sp, letterSpacing = 0.sp, fontWeight = FontWeight.Normal),
                            color = SbeColors.TextSecondary,
                            maxLines = 2,
                            overflow = TextOverflow.Ellipsis,
                            modifier = Modifier.padding(top = 6.dp)
                        )
                    }
                }
            }
        }
        if (filteredResources.isEmpty() && sourceQuery.isNotBlank()) {
            Text("Keine passenden Quellen gefunden.", color = SbeColors.TextSecondary, style = daylightSerif(18.sp))
        }
        if (resources.size > 10 && sourceQuery.isBlank()) {
            Text(
                text = if (expanded) "Weniger" else "+${resources.size - 10}",
                style = DaylightLabel,
                color = SbeColors.AccentText,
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

/** Designed partial empty state: kicker-free panel with a serif title, one sentence and one action. */
@Composable
private fun BibliothekEmptyPanel(
    title: String,
    body: String,
    actionLabel: String,
    onAction: () -> Unit,
    tag: String
) {
    val shape = RoundedCornerShape(16.dp)
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .clip(shape)
            .background(SbeColors.Surface1)
            .border(1.dp, SbeColors.Hairline, shape)
            .padding(DsSpace.xl)
            .testTag(tag),
        verticalArrangement = Arrangement.spacedBy(DsSpace.sm)
    ) {
        SbeTitle(text = title, size = 26.sp, maxLines = 3)
        Text(
            text = body,
            style = DaylightLabel.copy(fontSize = 15.sp, lineHeight = 22.sp, letterSpacing = 0.sp, fontWeight = FontWeight.Normal),
            color = SbeColors.TextSecondary
        )
        com.example.ui.ds.AppButton(
            text = actionLabel,
            onClick = onAction,
            style = com.example.ui.ds.AppButtonStyle.Secondary,
            fullWidth = false,
            modifier = Modifier.padding(top = DsSpace.xs)
        )
    }
}

/** Short German date for library rows (6 Dec 2026, worker 3, item 3), e.g. "6.12.2026".
 *  API-24-safe (NewApi lint): java.util.Date + SimpleDateFormat, not java.time (needs 26). */
internal fun libraryShortDate(epochMillis: Long): String =
    java.text.SimpleDateFormat("d.M.yyyy", java.util.Locale.GERMANY)
        .format(java.util.Date(epochMillis))

/** "28.11.2026" from an ISO date or datetime string; the raw string when it is not ISO.
 *  API-24-safe: parses the leading yyyy-MM-dd segment textually instead of java.time. */
internal fun libraryPublishedLabel(publishedAt: String): String {
    val m = Regex("^(\\d{4})-(\\d{2})-(\\d{2})").find(publishedAt) ?: return publishedAt
    val (y, mo, d) = m.destructured
    return "${d.toInt()}.${mo.toInt()}.$y"
}

@Composable
private fun EmptyBibliothek(onExploreMore: () -> Unit) {
    val shape = RoundedCornerShape(16.dp)
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .clip(shape)
            .background(SbeColors.Surface1)
            .border(1.dp, SbeColors.Hairline, shape)
            .padding(DsSpace.xxl)
            .testTag("library_empty_state"),
        verticalArrangement = Arrangement.spacedBy(DsSpace.md)
    ) {
        SbeKicker("Noch leer")
        SbeTitle(text = "Was bleibt, wenn du weiterliest.", size = 32.sp, maxLines = 4)
        Text(
            text = "Tippe beim Lesen oder Hören ein Wort an oder merke dir eine Quelle in Entdecken. " +
                "Alles, was du sammelst, bleibt hier, mit dem Satz, in dem du es getroffen hast.",
            style = DaylightLabel.copy(fontSize = 15.sp, lineHeight = 23.sp, letterSpacing = 0.sp, fontWeight = FontWeight.Normal),
            color = SbeColors.TextSecondary
        )
        com.example.ui.ds.AppButton(
            text = "Entdecken öffnen",
            onClick = onExploreMore,
            tag = "library_empty_explore",
            modifier = Modifier.padding(top = DsSpace.xs)
        )
    }
}

/** Flat navy page (no wash, no grain over the rows) with the hero on top and a capped content column. */
@Composable
private fun BibliothekPage(
    modifier: Modifier = Modifier,
    archivePosition: Float,
    hero: @Composable () -> Unit,
    content: @Composable androidx.compose.foundation.layout.ColumnScope.() -> Unit
) {
    val largeText = LocalDensity.current.fontScale > 1.2f
    androidx.compose.runtime.CompositionLocalProvider(
        androidx.compose.material3.LocalContentColor provides SbeColors.TextPrimary
    ) {
        Box(modifier = modifier.fillMaxSize().background(SbeColors.Canvas)) {
            Column(modifier = Modifier.fillMaxSize().verticalScroll(rememberScrollState())) {
                hero()
                Box(Modifier.fillMaxWidth()) {
                    // The moving shelf sits behind the real tabs and collection, with no extra layout height.
                    EditorialDeskPlane(archivePosition, modifier = Modifier.clipToBounds(),
                        height = if (largeText) 86.dp else 130.dp,
                        fadeTo = SbeColors.Canvas, witnessTag = "library_archive_scene")
                    Column(
                        modifier = Modifier
                            .align(Alignment.TopCenter)
                            .widthIn(max = 620.dp)
                            .fillMaxWidth()
                            .padding(horizontal = 20.dp)
                            .padding(top = DsSpace.lg, bottom = 120.dp),
                        verticalArrangement = Arrangement.spacedBy(DsSpace.sectionGap),
                        content = content
                    )
                }
            }
        }
    }
}

/**
 * Wörter / Texte as one segmented control: two equal 48dp segments inside a glass track. The lit
 * segment is one violet pill that glides between the halves on a spring (premium pass, 12 Dec 2026),
 * so switching feels physical instead of a colour swap.
 */
@Composable
private fun BibliothekFilterChips(selected: Int, onSelect: (Int) -> Unit) {
    val labels = listOf("Wörter", "Texte")
    val track = RoundedCornerShape(16.dp)
    val segment = RoundedCornerShape(12.dp)
    androidx.compose.foundation.layout.BoxWithConstraints(
        modifier = Modifier
            .fillMaxWidth()
            .clip(track)
            .background(
                Brush.verticalGradient(listOf(SbeColors.Surface2.copy(alpha = 0.9f), SbeColors.Surface1))
            )
            .border(1.dp, SbeColors.Hairline, track)
            .padding(4.dp)
    ) {
        val half = (maxWidth - 4.dp) / 2
        val x by androidx.compose.animation.core.animateDpAsState(
            targetValue = if (selected == 0) 0.dp else half + 4.dp,
            animationSpec = if (com.example.ui.theme.renderAnimationsStatic || !com.example.ui.ds.LocalSonareReveal.current)
                androidx.compose.animation.core.snap() else androidx.compose.animation.core.spring(dampingRatio = 0.78f, stiffness = 420f),
            label = "library_segment"
        )
        Box(
            modifier = Modifier
                .offset(x = x)
                .width(half)
                .heightIn(min = 48.dp)
                .clip(segment)
                .background(
                    Brush.verticalGradient(
                        listOf(SbeColors.Accent.copy(alpha = 0.42f), SbeColors.Accent.copy(alpha = 0.18f))
                    )
                )
                .border(1.dp, SbeColors.Accent.copy(alpha = 0.7f), segment)
        )
        Row(
            horizontalArrangement = Arrangement.spacedBy(4.dp),
            modifier = Modifier.fillMaxWidth().selectableGroup()
        ) {
            labels.forEachIndexed { index, label ->
                val on = index == selected
                Box(
                    modifier = Modifier
                        .weight(1f)
                        .heightIn(min = 48.dp)
                        .clip(segment)
                        .selectable(selected = on, role = Role.RadioButton, onClick = { onSelect(index) })
                        .padding(horizontal = 18.dp, vertical = 10.dp)
                        .testTag("library_filter_$index"),
                    contentAlignment = Alignment.Center
                ) {
                    Text(
                        text = label,
                        style = DaylightLabel.copy(letterSpacing = 0.sp, fontSize = 15.sp, fontWeight = if (on) FontWeight.SemiBold else FontWeight.Medium),
                        color = if (on) SbeColors.TextPrimary else SbeColors.TextSecondary,
                        maxLines = 1
                    )
                }
            }
        }
    }
}

/**
 * Bibliothek masthead (editorial pass, 7 Dec 2026): a photograph that fades into the canvas,
 * kicker row with the Lesen action, serif "Fundstücke" and a plain-sentence summary. No hard-coded
 * status-bar offset, no caps wall: the count line reads as a sentence.
 */
@Composable
private fun BibliothekHero(summary: String, onOpenReadingRoom: () -> Unit) {
    Box(modifier = Modifier.fillMaxWidth()) {
        val world = LocalEditorialCityFrame.current
        if (world != null) {
            EditorialCityWindow(world, Modifier.matchParentSize(), grade = .60f)
        } else {
            androidx.compose.foundation.Image(
                painter = androidx.compose.ui.res.painterResource(com.example.ui.ds.DaylightPlaces.hamburg),
                contentDescription = null,
                contentScale = androidx.compose.ui.layout.ContentScale.Crop,
                alignment = androidx.compose.ui.BiasAlignment(0f, -0.2f),
                modifier = Modifier.matchParentSize()
            )
            Box(
                modifier = Modifier.matchParentSize().background(
                    Brush.verticalGradient(
                        0f to SbeColors.Canvas.copy(alpha = 0.45f),
                        0.5f to SbeColors.Canvas.copy(alpha = 0.78f),
                        1f to SbeColors.Canvas
                    )
                )
            )
            // Living violet light over the photo fade (premium pass): the masthead breathes like Studio's.
            com.example.ui.ds.SonareAurora(modifier = Modifier.matchParentSize(), weightTop = 0.9f, intensity = 0.7f)
        }
        Column(
            modifier = Modifier
                .align(Alignment.TopCenter)
                .widthIn(max = 620.dp)
                .fillMaxWidth()
                .padding(horizontal = 20.dp)
                .padding(top = 64.dp, bottom = 8.dp)
                .sbeEnter(0)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically
            ) {
                SbeKicker("Bibliothek", modifier = Modifier.weight(1f))
                // Link to discovery without hosting a separate content catalogue.
                com.example.ui.ds.AppButton(
                    text = "Entdecken",
                    onClick = onOpenReadingRoom,
                    style = com.example.ui.ds.AppButtonStyle.Tertiary,
                    fullWidth = false,
                    tag = "library_reading_room"
                )
            }
            SbeTitle(text = "Fundstücke", size = 44.sp, maxLines = 2)
            Spacer(Modifier.height(6.dp))
            Text(
                text = summary,
                style = DaylightLabel.copy(fontSize = 14.sp, lineHeight = 20.sp, letterSpacing = 0.sp, fontWeight = FontWeight.Normal),
                color = SbeColors.TextSecondary,
                maxLines = if (LocalDensity.current.fontScale > 1.2f) Int.MAX_VALUE else 3,
                overflow = TextOverflow.Ellipsis
            )
        }
    }
}

/** Calm wording for a collection that is not available right now: no fault language. */
internal fun libraryUnavailableTitle(): String = "Sammlung gerade nicht verfügbar"
internal fun libraryUnavailableSummary(): String = "Deine Sammlung ist gerade nicht erreichbar."

/** Retrieval mode hides a word's meaning until the learner reveals it. */
internal fun libraryMeaningHidden(retrieval: Boolean, revealed: Boolean): Boolean = retrieval && !revealed
