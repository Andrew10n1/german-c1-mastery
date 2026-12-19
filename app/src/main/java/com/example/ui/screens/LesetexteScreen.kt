package com.example.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.ScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.selection.selectableGroup
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.produceState
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.saveable.rememberSaveableStateHolder
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.ProgressBarRangeInfo
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.progressBarRangeInfo
import androidx.compose.ui.semantics.stateDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.Hyphens
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.data.curriculum.LeseText
import com.example.data.curriculum.LesetexteLibrary
import com.example.data.curriculum.LesetexteLoader
import com.example.ui.components.SentenceTranslationUiState
import com.example.ui.components.TappableGermanText
import com.example.ui.components.WordLookupUiState
import com.example.ui.components.WordMeaningSheet
import com.example.ui.ds.DaylightLabel
import com.example.ui.ds.GlassChip
import com.example.ui.ds.Immersive
import com.example.ui.ds.ImmersiveButton
import com.example.ui.ds.ImmersiveLoading
import com.example.ui.ds.ImmersiveSheet
import com.example.ui.ds.ImmersiveTopBar
import com.example.ui.ds.SheetLine
import com.example.ui.ds.SkillAccent
import com.example.ui.ds.daylightReading
import com.example.ui.ds.daylightSerif
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

/**
 * Originaltexte (7 Dec 2026; UNCOMPILED until CI). Real reading texts that are not Wikipedia:
 * glosses, essays, speeches and scientific prose written by the authors themselves (public domain,
 * from Wikisource and Project Gutenberg). The learner reads whole paragraphs, taps words to look
 * them up and keep them, and can always open the source and licence. Nothing is written by us.
 */
@Composable
fun LesetexteScreen(
    onBack: () -> Unit,
    wordLookupState: WordLookupUiState = WordLookupUiState.Idle,
    sentenceTranslationState: SentenceTranslationUiState? = null,
    onWordTapped: (word: String, sentence: String, sourceTitle: String) -> Unit = { _, _, _ -> },
    onSaveTappedWord: () -> Unit = {},
    onDismissWordSheet: () -> Unit = {},
    onTranslateSentence: (() -> Unit)? = null,
    onSpeakWord: ((String) -> Unit)? = null,
    /** Result of a rule-made gap exercise under a text: exercise, picked word, correct. Lets the host journal mistakes. */
    onExerciseAnswered: ((com.example.domain.engine.ArticleExercise, String, Boolean) -> Unit)? = null,
    library: LesetexteLibrary? = null,
    initialTextId: String? = null,
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    val loaded by produceState(library, library) {
        if (library == null) value = withContext(Dispatchers.IO) { LesetexteLoader.load(context) }
    }
    val lib = loaded
    var selectedId by rememberSaveable { mutableStateOf(initialTextId) }
    var genre by rememberSaveable { mutableStateOf<String?>(null) }
    val selected = lib?.texts?.firstOrNull { it.id == selectedId }
    val catalogueScroll = rememberLazyListState()
    // Both scroll positions belong to the catalogue, not its replaceable header or reader.
    val genreScroll = rememberScrollState()
    val readers = rememberSaveableStateHolder()
    val exposure = if (selected != null) 1f else if (genre != null) .26f else 0f
    val ac = SkillAccent.Lesen
    androidx.activity.compose.BackHandler(enabled = selected != null && wordLookupState is WordLookupUiState.Idle) { selectedId = null }

    Box(modifier.fillMaxSize().testTag("lesetexte")) {
        EditorialCatalogueInterior(ac, exposure) {
            when {
                lib == null -> Box(Modifier.fillMaxSize()) {
                    ImmersiveLoading(ac, "lesetexte_loading", Modifier.fillMaxSize(), label = "Texte werden geladen …")
                    Column(Modifier.fillMaxWidth().statusBarsPadding().padding(24.dp)) {
                        ImmersiveTopBar("Originaltexte", 0, 1, onBack, "lesetexte", accent = ac, showProgress = false)
                    }
                }
                lib.texts.isEmpty() -> Column(Modifier.fillMaxSize().statusBarsPadding().padding(24.dp)) {
                    ImmersiveTopBar("Originaltexte", 0, 1, onBack, "lesetexte", accent = ac, showProgress = false)
                    Column(Modifier.fillMaxWidth().verticalScroll(rememberScrollState()), horizontalAlignment = Alignment.CenterHorizontally) {
                        Spacer(Modifier.height(32.dp))
                        Text("Noch keine Texte", style = daylightSerif(30.sp), color = Color.White, textAlign = TextAlign.Center, modifier = Modifier.testTag("lesetexte_empty"))
                        Spacer(Modifier.height(10.dp))
                        Text("Die Originaltexte sind in diesem Build nicht enthalten.", style = DaylightLabel.copy(letterSpacing = 0.sp, fontWeight = FontWeight.Normal, fontSize = 15.sp), color = Color.White.copy(alpha = 0.7f), textAlign = TextAlign.Center)
                        Spacer(Modifier.height(24.dp))
                        ImmersiveButton("Zurück", onBack, "lesetexte_empty_back", accent = ac)
                    }
                }
                selected == null -> LesetexteListView(lib, catalogueScroll, genreScroll, genre, { genre = it }, onBack) { selectedId = it.id }
                else -> readers.SaveableStateProvider(selected.id) {
                    LesetexteReaderView(lib, selected, { selectedId = null }, onWordTapped, onExerciseAnswered)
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

@Composable
private fun LesetexteListView(lib: LesetexteLibrary, catalogueScroll: androidx.compose.foundation.lazy.LazyListState, genreScroll: ScrollState, genre: String?, onGenre: (String?) -> Unit, onBack: () -> Unit, onOpen: (LeseText) -> Unit) {
    val ac = SkillAccent.Lesen
    var info by rememberSaveable { mutableStateOf(false) }
    val shown = lib.texts.filter { genre == null || it.genre == genre }
    val listContext = androidx.compose.ui.platform.LocalContext.current
    val readIds = remember { ReadingState.readIds(listContext) }
    Column(Modifier.fillMaxSize().statusBarsPadding().padding(horizontal = 22.dp, vertical = 14.dp)) {
        ImmersiveTopBar("Originaltexte", 0, 1, onBack, "lesetexte", onInfo = { info = true }, infoTag = "lesetexte_info_btn", accent = ac, showProgress = false)
        LazyColumn(Modifier.weight(1f).testTag("lesetexte_list"), state = catalogueScroll, verticalArrangement = Arrangement.spacedBy(0.dp)) {
            item {
                Spacer(Modifier.height(20.dp))
                Text("Echte Autoren,\nkein Lehrbuch", style = daylightSerif(36.sp, lineHeightEm = 1.05f), color = Color.White, modifier = Modifier.testTag("lesetexte_head"))
                Spacer(Modifier.height(8.dp))
                Text(
                    "Glossen, Essays, Reden und Wissenschaftsprosa im Original. Lies Absatz für Absatz und tippe Wörter an, die du behalten willst.",
                    style = DaylightLabel.copy(letterSpacing = 0.sp, fontWeight = FontWeight.Normal, fontSize = 15.sp, lineHeight = 22.sp),
                    color = Color.White.copy(alpha = 0.72f)
                )
                Spacer(Modifier.height(14.dp))
                if (lib.genres.size > 1) {
                    BoxWithConstraints(Modifier.fillMaxWidth()) {
                        val viewport = maxWidth
                        Row(
                            Modifier.fillMaxWidth().testTag("lesetexte_genres").selectableGroup().horizontalScroll(genreScroll),
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            listOf<String?>(null).plus(lib.genres).forEach { g ->
                                val label = g ?: "Alle"
                                val selectedGenre = genre == g
                                val shape = RoundedCornerShape(22.dp)
                                Box(
                                    Modifier.widthIn(max = viewport).heightIn(min = 48.dp)
                                        .clip(shape).background(Immersive.Surface2)
                                        .border(1.dp, if (selectedGenre) ac.glow else Color.Transparent, shape)
                                        .selectable(selected = selectedGenre, role = Role.RadioButton, onClick = { onGenre(g) })
                                        .semantics { contentDescription = "Filter $label" }
                                        .testTag("lesetexte_genre_$label")
                                        .padding(horizontal = 12.dp, vertical = 8.dp),
                                    contentAlignment = Alignment.Center
                                ) {
                                    // A long filter must fit in the rail's viewport at large text.
                                    // Selection uses a rim, not extra text that changes its width.
                                    Text(label, style = DaylightLabel.copy(letterSpacing = 0.sp, fontSize = 14.sp,
                                        hyphens = Hyphens.Auto), color = Color.White, textAlign = TextAlign.Center)
                                }
                            }
                        }
                    }
                }
            }
            itemsIndexed(shown, key = { _, t -> t.id }) { i, t -> LesetexteRow(i + 1, t, t.id in readIds, onOpen) }
            item { Spacer(Modifier.height(24.dp)) }
        }
    }
    ImmersiveSheet(info, "Quelle und Hinweise", { info = false }, "lesetexte_info") {
        SheetLine(lib.labels.textDe, "lesetexte_info_line_0")
        if (lib.labels.excerptDe.isNotBlank()) SheetLine(lib.labels.excerptDe, "lesetexte_info_line_1")
        if (lib.labels.noteDe.isNotBlank()) SheetLine(lib.labels.noteDe, "lesetexte_info_line_2")
    }
}

/**
 * One text as a magazine contents line (editorial standard 12 Dec 2026): a serif running number in the
 * Lesen ink, genre and author as the kicker, the title large, length and register below, a hairline under.
 * No boxed card; the whole line is one tap target.
 */
@Composable
private fun LesetexteRow(number: Int, t: LeseText, isRead: Boolean, onOpen: (LeseText) -> Unit) {
    val ink = com.example.ui.ds.SonareRooms.Lesen.ink
    val compact = LocalDensity.current.fontScale > 1.2f
    Column(Modifier.fillMaxWidth().testTag("lesetexte_text_${t.id}").clickable(role = Role.Button) { onOpen(t) }) {
        Row(Modifier.fillMaxWidth().heightIn(min = 72.dp).padding(vertical = 14.dp)) {
            Text(
                "%02d".format(number), style = daylightSerif(if (compact) 16.sp else 30.sp), color = ink.copy(alpha = if (isRead) 0.45f else 0.9f),
                modifier = Modifier.width(48.dp)
            )
            Column(Modifier.weight(1f)) {
                Text("${t.genre.uppercase()} · ${t.author.uppercase()}", style = DaylightLabel, color = ink)
                Spacer(Modifier.height(2.dp))
                Text(t.title, style = daylightSerif(24.sp, lineHeightEm = 1.08f), color = Color.White)
                Spacer(Modifier.height(4.dp))
                Text(
                    "${t.minutes} Min. · ${t.wordCount} Wörter" + (if (t.register.isNotBlank()) " · ${t.register}" else "") + (if (isRead) " · gelesen" else ""),
                    style = DaylightLabel.copy(letterSpacing = 0.sp, fontWeight = FontWeight.Normal, fontSize = 13.sp), color = Color.White.copy(alpha = 0.66f)
                )
            }
        }
        Box(Modifier.fillMaxWidth().height(1.dp).background(Immersive.Hairline))
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun LesetexteReaderView(
    lib: LesetexteLibrary,
    text: LeseText,
    onBack: () -> Unit,
    onWordTapped: (String, String, String) -> Unit,
    onExerciseAnswered: ((com.example.domain.engine.ArticleExercise, String, Boolean) -> Unit)? = null
) {
    val ac = SkillAccent.Lesen
    var info by rememberSaveable { mutableStateOf(false) }
    val readerContext = androidx.compose.ui.platform.LocalContext.current
    var sizeIndex by rememberSaveable { androidx.compose.runtime.mutableIntStateOf(ReadingState.sizeIndex(readerContext)) }
    var isRead by rememberSaveable(text.id) { mutableStateOf(text.id in ReadingState.readIds(readerContext)) }
    val listState = rememberLazyListState()
    val lesenInk = com.example.ui.ds.SonareRooms.Lesen.ink
    val known = rememberKnownWordsState(text.paragraphs)
    val progress by remember(listState) {
        derivedStateOf {
            val info = listState.layoutInfo
            ReaderTypography.progress(listState.firstVisibleItemIndex, info.visibleItemsInfo.size, info.totalItemsCount)
        }
    }
    Column(Modifier.fillMaxSize().statusBarsPadding().padding(horizontal = 22.dp, vertical = 14.dp)) {
        ImmersiveTopBar("Lesen", 0, 1, onBack, "lesetexte_reader", onInfo = { info = true }, infoTag = "lesetexte_reader_info_btn", accent = ac, showProgress = false)
        ReadingProgressBar(progress, Modifier.padding(top = 6.dp))
        LazyColumn(
            Modifier.weight(1f).widthIn(max = ReaderTypography.MAX_MEASURE_DP.dp).fillMaxWidth().align(Alignment.CenterHorizontally).testTag("lesetexte_reader"),
            state = listState,
            verticalArrangement = Arrangement.spacedBy(18.dp)
        ) {
            item {
                Spacer(Modifier.height(20.dp))
                Text(
                    "${text.author}${if (text.year > 0) " · ${text.year}" else ""}".uppercase(),
                    style = DaylightLabel, color = lesenInk, modifier = Modifier.testTag("lesetexte_byline")
                )
                Spacer(Modifier.height(8.dp))
                Text(text.title, style = daylightSerif(42.sp, lineHeightEm = 1.02f), color = Color.White, modifier = Modifier.testTag("lesetexte_title"))
                Spacer(Modifier.height(14.dp))
                FlowRow(horizontalArrangement = Arrangement.spacedBy(10.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                    GlassChip(text.genre)
                    GlassChip("${text.minutes} Min.")
                }
                ReaderSizeControl(
                    sizeIndex = sizeIndex,
                    onSizeIndex = { sizeIndex = it; ReadingState.setSizeIndex(readerContext, it) },
                    tagPrefix = "lesetexte",
                    ink = lesenInk,
                    modifier = Modifier.padding(top = 4.dp)
                )
                TextLevelLabel(
                    text.paragraphs.joinToString("\n"),
                    color = Color.White.copy(alpha = 0.6f),
                    modifier = Modifier.padding(top = 6.dp)
                )
                KnownWordsBar(known, "lesetexte")
                Spacer(Modifier.height(10.dp))
                Box(Modifier.width(56.dp).height(2.dp).clip(RoundedCornerShape(1.dp)).background(lesenInk).testTag("lesetexte_rule"))
            }
            items(text.paragraphs.size, key = { it }) { i ->
                TappableGermanText(
                    text = text.paragraphs[i],
                    onWordTapped = { word, sentence -> onWordTapped(word, sentence, "${text.author}: ${text.title}") },
                    unknownRanges = known.unknownRanges(i),
                    modifier = Modifier.fillMaxWidth().testTag("lesetexte_paragraph_$i"),
                    style = daylightReading(ReaderTypography.paragraphSizeSp(i, ReadingState.SIZES_SP[sizeIndex]).sp),
                    color = Color.White.copy(alpha = if (i == 0) 0.97f else 0.9f),
                    initialStyle = if (i == 0) readerInitialStyle(ReaderTypography.paragraphSizeSp(i, ReadingState.SIZES_SP[sizeIndex]), lesenInk) else null
                )
            }
            item {
                ArticleExercisesSection(
                    paragraphs = text.paragraphs,
                    seedKey = "lesetext:" + text.id,
                    contentColor = Color.White,
                    sourceNote = "Originalsätze aus diesem Text.",
                    modifier = Modifier.padding(top = 12.dp),
                    onAnswered = onExerciseAnswered
                )
            }
            item {
                ArticleWordsSection(
                    paragraphs = text.paragraphs,
                    seedKey = "lesetext:" + text.id,
                    onLookup = { word, sentence -> onWordTapped(word, sentence, "${text.author}: ${text.title}") },
                    contentColor = Color.White,
                    modifier = Modifier.padding(top = 12.dp)
                )
            }
            item {
                Spacer(Modifier.height(8.dp))
                ImmersiveButton(
                    if (isRead) "Gelesen ✓" else "Als gelesen markieren",
                    { isRead = !isRead; ReadingState.setRead(readerContext, text.id, isRead) },
                    "lesetexte_mark_read", primary = !isRead, accent = ac
                )
            }
            item {
                Text(
                    "Quelle: ${text.source.publisher} · ${text.source.license}",
                    style = DaylightLabel.copy(letterSpacing = 0.sp, fontWeight = FontWeight.Normal, fontSize = 12.sp, lineHeight = 17.sp),
                    color = Color.White.copy(alpha = 0.55f), modifier = Modifier.padding(top = 8.dp, bottom = 28.dp).testTag("lesetexte_source_line")
                )
            }
        }
    }
    ImmersiveSheet(info, "Quelle und Hinweise", { info = false }, "lesetexte_info") {
        SheetLine(lib.labels.textDe, "lesetexte_info_line_0")
        if (lib.labels.excerptDe.isNotBlank()) SheetLine(lib.labels.excerptDe, "lesetexte_info_line_1")
        if (lib.labels.noteDe.isNotBlank()) SheetLine(lib.labels.noteDe, "lesetexte_info_line_2")
        SheetLine(text.source.attribution, "lesetexte_info_line_3")
        SheetLine("Lizenz: ${text.source.license}", "lesetexte_info_line_4")
        SheetLine(text.source.url, "lesetexte_info_line_5")
    }
}

/** Hairline reading progress under the top bar; announces "42 Prozent gelesen" to screen readers. */
@Composable
internal fun ReadingProgressBar(progress: Float, modifier: Modifier = Modifier) {
    val p = progress.coerceIn(0f, 1f)
    Box(
        modifier.fillMaxWidth().height(3.dp).clip(RoundedCornerShape(2.dp)).background(Color.White.copy(alpha = 0.12f))
            .semantics(mergeDescendants = true) {
                contentDescription = "Lesefortschritt"
                stateDescription = ReaderTypography.descriptionDe(p)
                progressBarRangeInfo = ProgressBarRangeInfo(p, 0f..1f)
            }
            .testTag("lesetexte_progress")
    ) {
        Box(Modifier.fillMaxWidth(p).height(3.dp).background(Immersive.Violet))
    }
}
