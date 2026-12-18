package com.example.ui.screens

import androidx.activity.compose.BackHandler
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.layout.imePadding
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
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.domain.engine.MySource
import com.example.domain.engine.MySourceStore
import com.example.domain.engine.MySourceText
import com.example.ui.components.SentenceTranslationUiState
import com.example.ui.components.TappableGermanText
import com.example.ui.components.WordLookupUiState
import com.example.ui.components.WordMeaningSheet
import com.example.ui.ds.DaylightLabel
import com.example.ui.ds.LocalSonareReveal
import com.example.ui.ds.SonareMotion
import com.example.ui.theme.renderAnimationsStatic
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
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.io.File
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

/** The on-device folder of "Meine Quellen" (own files, outside every backup path; wiped by "Alle Lerndaten löschen"). */
internal fun mySourceStore(context: android.content.Context): MySourceStore =
    MySourceStore(File(context.applicationContext.filesDir, "my-sources"))

private fun addedOnDe(ms: Long): String = SimpleDateFormat("d.M.yyyy", Locale.GERMANY).format(Date(ms))

/**
 * Meine Quellen (8 Dec 2026): the learner pastes a link or German text; the app reads it on the device, keeps it in a small local
 * list and opens it in the same reading surface as Originaltexte (tap a word, level estimate, rule-made exercises, word list).
 * Nothing is written by us: the text is theirs and every item names its origin and says it was added by the learner.
 */
@Composable
internal fun MeineQuellenScreen(
    onBack: () -> Unit,
    /** Text or link shared from another app (8 Dec 2026): pre-fills the input once, then [onInitialInputConsumed]. */
    initialInput: String? = null,
    onInitialInputConsumed: () -> Unit = {},
    wordLookupState: WordLookupUiState = WordLookupUiState.Idle,
    sentenceTranslationState: SentenceTranslationUiState? = null,
    onWordTapped: (word: String, sentence: String, sourceTitle: String) -> Unit = { _, _, _ -> },
    onSaveTappedWord: () -> Unit = {},
    onDismissWordSheet: () -> Unit = {},
    onTranslateSentence: (() -> Unit)? = null,
    onSpeakWord: ((String) -> Unit)? = null,
    onExerciseAnswered: ((com.example.domain.engine.ArticleExercise, String, Boolean) -> Unit)? = null,
    /** Test seam: a store over a temp folder. */
    store: MySourceStore? = null,
    /** Test seam: replaces the network fetch. */
    importer: suspend (String) -> MySourceImporter.Prepared = { MySourceImporter.fromInput(it) },
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    val sourceStore = remember(store) { store ?: mySourceStore(context) }
    var items by remember { mutableStateOf<List<MySource>?>(null) }
    var selectedId by rememberSaveable { mutableStateOf<String?>(null) }
    var input by rememberSaveable { mutableStateOf("") }
    // The in-flight coroutine is cancelled when this composition is destroyed. Do not
    // restore its spinner as if the old import were still running; the input does restore.
    var busy by remember { mutableStateOf(false) }
    var message by rememberSaveable { mutableStateOf<String?>(null) }
    var confirmDeleteId by rememberSaveable { mutableStateOf<String?>(null) }
    val scope = rememberCoroutineScope()
    val ac = SkillAccent.Lesen

    LaunchedEffect(sourceStore) { items = withContext(Dispatchers.IO) { sourceStore.list() } }
    LaunchedEffect(initialInput) {
        if (initialInput != null) {
            input = initialInput
            selectedId = null
            message = "Aus einer anderen App geteilt. Prüfe den Eintrag und tippe auf Hinzufügen."
            onInitialInputConsumed()
        }
    }
    val selected = items?.firstOrNull { it.id == selectedId }
    val catalogueScroll = rememberLazyListState()
    val camera = LocalEditorialCityFrame.current
    val animate = LocalSonareReveal.current && !renderAnimationsStatic
    val depth = animateFloatAsState(if (selected == null) .20f else .86f,
        tween(if (animate) 470 else 0, easing = SonareMotion.EaseEnter), label = "sonare_source_room_depth")
    BackHandler(enabled = selected != null) { selectedId = null }

    fun add() {
        if (busy) return
        busy = true; message = null
        scope.launch {
            try {
                when (val prepared = importer(input)) {
                    is MySourceImporter.Prepared.Rejected -> message = prepared.messageDe
                    is MySourceImporter.Prepared.Ready -> {
                        val result = withContext(Dispatchers.IO) {
                            sourceStore.add(prepared.title, prepared.url, prepared.origin, prepared.text, prepared.truncated)
                        }
                        when (result) {
                            is MySourceStore.AddResult.Added -> {
                                items = withContext(Dispatchers.IO) { sourceStore.list() }
                                input = ""
                                selectedId = result.source.id
                            }
                            MySourceStore.AddResult.Full ->
                                message = "Die Liste ist voll (${MySourceStore.MAX_ITEMS} Quellen). Lösche zuerst eine Quelle."
                            is MySourceStore.AddResult.Failed ->
                                message = "Die Quelle konnte nicht gespeichert werden."
                        }
                    }
                }
            } catch (cancelled: CancellationException) {
                throw cancelled
            } catch (e: Exception) {
                message = "Die Quelle konnte nicht gelesen werden."
            } finally {
                busy = false
            }
        }
    }

    fun delete(id: String) {
        scope.launch {
            withContext(Dispatchers.IO) { sourceStore.delete(id) }
            items = withContext(Dispatchers.IO) { sourceStore.list() }
            confirmDeleteId = null
            if (selectedId == id) selectedId = null
        }
    }

    Box(modifier.fillMaxSize().background(Immersive.Base).testTag("meine_quellen")) {
        if (camera != null) {
            EditorialCityWindow(camera, Modifier.fillMaxWidth().height(230.dp), ink = Immersive.Base,
                grade = .73f, exposeWitnessTag = false, chapterDepth = depth)
        }
        Box(Modifier.fillMaxSize().imePadding()) {
            val list = items
            when {
                list == null -> Box(Modifier.fillMaxSize()) {
                    ImmersiveLoading(ac, "meine_quellen_loading", Modifier.fillMaxSize(), label = "Quellen werden geladen …")
                    Column(Modifier.fillMaxWidth().statusBarsPadding().padding(horizontal = 22.dp, vertical = 14.dp)) {
                        ImmersiveTopBar("Meine Quellen", 0, 1, onBack, "meine_quellen", accent = ac, showProgress = false)
                    }
                }
                selected != null -> androidx.compose.runtime.key(selected.id) {
                    MeineQuelleReaderView(selected, { selectedId = null }, onWordTapped, onExerciseAnswered)
                }
                else -> Column(Modifier.fillMaxSize().statusBarsPadding().padding(horizontal = 22.dp, vertical = 14.dp)) {
                    ImmersiveTopBar("Meine Quellen", 0, 1, onBack, "meine_quellen", accent = ac, showProgress = false)
                    LazyColumn(Modifier.weight(1f).testTag("meine_quellen_list"), state = catalogueScroll, verticalArrangement = Arrangement.spacedBy(10.dp)) {
                        item {
                            Spacer(Modifier.height(20.dp))
                            Text("Dein Text,\ndeine Übungen", style = daylightSerif(36.sp, lineHeightEm = 1.05f), color = Color.White, modifier = Modifier.testTag("meine_quellen_head"))
                            Spacer(Modifier.height(8.dp))
                            Text(
                                "Füge einen https-Link oder deutschen Text ein. Du liest ihn hier, tippst Wörter an und bekommst Übungen aus deinen eigenen Sätzen, regelbasiert, ohne KI.",
                                style = DaylightLabel.copy(letterSpacing = 0.sp, fontWeight = FontWeight.Normal, fontSize = 15.sp, lineHeight = 22.sp),
                                color = Color.White.copy(alpha = 0.72f), modifier = Modifier.testTag("meine_quellen_intro")
                            )
                            Spacer(Modifier.height(14.dp))
                            OutlinedTextField(
                                value = input,
                                onValueChange = { input = it.take(MySourceText.MAX_CHARS + 2000) },
                                label = { Text("Link oder deutscher Text") },
                                minLines = 3, maxLines = 8,
                                enabled = !busy,
                                colors = settingsFieldColors(ac),
                                modifier = Modifier.fillMaxWidth().testTag("meine_quellen_input")
                            )
                            Spacer(Modifier.height(10.dp))
                            ImmersiveButton(
                                if (busy) "Wird gelesen …" else "Hinzufügen", { add() }, "meine_quellen_add",
                                accent = ac, enabled = !busy && input.isNotBlank()
                            )
                            message?.let {
                                Spacer(Modifier.height(10.dp))
                                Text(it, style = DaylightLabel.copy(letterSpacing = 0.sp, fontWeight = FontWeight.Normal, fontSize = 14.sp, lineHeight = 20.sp), color = Color(0xFFFFB4A8), modifier = Modifier.testTag("meine_quellen_message"))
                            }
                            Spacer(Modifier.height(10.dp))
                            // Privacy stays on screen, as a quiet line under the action instead of inside the intro.
                            Text(
                                "Text und Seiten bleiben auf diesem Gerät; bei einem Link ruft Sonare nur diese eine Adresse ab.",
                                style = DaylightLabel.copy(letterSpacing = 0.sp, fontWeight = FontWeight.Normal, fontSize = 13.sp, lineHeight = 18.sp),
                                color = Color.White.copy(alpha = 0.5f), modifier = Modifier.testTag("meine_quellen_privacy")
                            )
                        }
                        if (list.isEmpty()) {
                            item {
                                Column(Modifier.fillMaxWidth().padding(top = 28.dp), horizontalAlignment = Alignment.CenterHorizontally) {
                                    com.example.ui.ds.SkillScene(com.example.ui.ds.SceneKind.Lesen, ac, Modifier.fillMaxWidth().height(88.dp))
                                    Spacer(Modifier.height(12.dp))
                                    Text(
                                        "Noch keine eigenen Quellen. Füge oben einen Link oder Text ein.",
                                        style = DaylightLabel.copy(letterSpacing = 0.sp, fontWeight = FontWeight.Normal, fontSize = 15.sp),
                                        color = Color.White.copy(alpha = 0.6f), textAlign = androidx.compose.ui.text.style.TextAlign.Center,
                                        modifier = Modifier.testTag("meine_quellen_empty")
                                    )
                                }
                            }
                        }
                        items(list, key = { it.id }) { s ->
                            MeineQuelleRow(
                                s, confirmDelete = confirmDeleteId == s.id,
                                onOpen = { selectedId = s.id },
                                onDelete = { if (confirmDeleteId == s.id) delete(s.id) else confirmDeleteId = s.id }
                            )
                        }
                        item { Spacer(Modifier.height(24.dp)) }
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

@Composable
private fun MeineQuelleRow(s: MySource, confirmDelete: Boolean, onOpen: () -> Unit, onDelete: () -> Unit) {
    Row(
        Modifier.fillMaxWidth().clip(RoundedCornerShape(12.dp)).background(Immersive.Surface1).heightIn(min = 72.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Column(
            Modifier.weight(1f).testTag("meine_quellen_item_${s.id}").clickable(role = Role.Button, onClickLabel = "Quelle öffnen") { onOpen() }
                .padding(start = 16.dp, top = 12.dp, bottom = 12.dp, end = 8.dp)
        ) {
            Text(s.origin.uppercase(Locale.ROOT), style = DaylightLabel, color = AccentText, maxLines = 1)
            Text(s.title, style = daylightSerif(20.sp), color = Color.White, maxLines = 2)
            Text(
                "Vom Lernenden hinzugefügt · ${addedOnDe(s.addedAt)} · ${MySourceText.wordCount(s.text)} Wörter",
                style = DaylightLabel.copy(letterSpacing = 0.sp, fontWeight = FontWeight.Normal, fontSize = 13.sp), color = Color.White.copy(alpha = 0.6f)
            )
        }
        Box(
            Modifier.heightIn(min = 48.dp).widthIn(min = 48.dp).padding(end = 8.dp)
                .clickable(role = Role.Button, onClickLabel = if (confirmDelete) "Löschen bestätigen" else "Quelle löschen") { onDelete() }
                .semantics { contentDescription = if (confirmDelete) "Wirklich löschen: ${s.title}" else "Löschen: ${s.title}" }
                .testTag("meine_quellen_delete_${s.id}"),
            contentAlignment = Alignment.Center
        ) {
            Text(if (confirmDelete) "Wirklich?" else "Löschen", style = DaylightLabel.copy(letterSpacing = 0.sp, fontSize = 13.sp), color = if (confirmDelete) Color(0xFFFFB4A8) else Color.White.copy(alpha = 0.8f), textAlign = TextAlign.Center)
        }
    }
}

@Composable
private fun MeineQuelleReaderView(
    source: MySource,
    onBack: () -> Unit,
    onWordTapped: (String, String, String) -> Unit,
    onExerciseAnswered: ((com.example.domain.engine.ArticleExercise, String, Boolean) -> Unit)? = null
) {
    val ac = SkillAccent.Lesen
    val ctx = LocalContext.current
    var info by rememberSaveable { mutableStateOf(false) }
    var sizeIndex by rememberSaveable { mutableIntStateOf(ReadingState.sizeIndex(ctx)) }
    val paragraphs = remember(source.id) { MySourceText.paragraphs(source.text) }
    val listState = rememberLazyListState()
    val known = rememberKnownWordsState(paragraphs)
    val progress by remember(listState) {
        derivedStateOf {
            val li = listState.layoutInfo
            ReaderTypography.progress(listState.firstVisibleItemIndex, li.visibleItemsInfo.size, li.totalItemsCount)
        }
    }
    val provenance = "Quelle: ${source.origin} · Vom Lernenden hinzugefügt"
    Column(Modifier.fillMaxSize().statusBarsPadding().padding(horizontal = 22.dp, vertical = 14.dp)) {
        ImmersiveTopBar("Meine Quellen", 0, 1, onBack, "meine_quellen_reader", onInfo = { info = true }, infoTag = "meine_quellen_info_btn", accent = ac, showProgress = false)
        ReadingProgressBar(progress, Modifier.padding(top = 6.dp))
        LazyColumn(
            Modifier.weight(1f).widthIn(max = ReaderTypography.MAX_MEASURE_DP.dp).fillMaxWidth().align(Alignment.CenterHorizontally).testTag("meine_quellen_reader"),
            state = listState,
            verticalArrangement = Arrangement.spacedBy(18.dp)
        ) {
            item {
                Spacer(Modifier.height(20.dp))
                Text(provenance.uppercase(Locale.ROOT), style = DaylightLabel, color = AccentText, modifier = Modifier.testTag("meine_quellen_provenance"))
                Spacer(Modifier.height(8.dp))
                Text(source.title, style = daylightSerif(30.sp, lineHeightEm = 1.1f), color = Color.White, modifier = Modifier.testTag("meine_quellen_title"))
                Spacer(Modifier.height(14.dp))
                val metadata: @Composable () -> Unit = {
                    GlassChip(if (source.isPasted) "eingefügter Text" else source.origin)
                    GlassChip("${MySourceText.wordCount(source.text)} Wörter")
                }
                if (androidx.compose.ui.platform.LocalDensity.current.fontScale > 1.20f) {
                    Column(verticalArrangement = Arrangement.spacedBy(6.dp)) { metadata() }
                } else {
                    Row(horizontalArrangement = Arrangement.spacedBy(10.dp), verticalAlignment = Alignment.CenterVertically) { metadata() }
                }
                ReaderSizeControl(
                    sizeIndex = sizeIndex,
                    onSizeIndex = { sizeIndex = it; ReadingState.setSizeIndex(ctx, it) },
                    tagPrefix = "meine_quellen",
                    ink = com.example.ui.ds.SonareRooms.Lesen.ink,
                    modifier = Modifier.padding(top = 4.dp)
                )
                TextLevelLabel(source.text, color = Color.White.copy(alpha = 0.6f), modifier = Modifier.padding(top = 6.dp))
                KnownWordsBar(known, "meine_quellen")
                if (source.truncated) {
                    Text(
                        "Der Text wurde nach ${MySourceText.MAX_CHARS} Zeichen gekürzt.",
                        style = DaylightLabel.copy(letterSpacing = 0.sp, fontWeight = FontWeight.Normal, fontSize = 13.sp),
                        color = Color.White.copy(alpha = 0.6f), modifier = Modifier.padding(top = 4.dp).testTag("meine_quellen_truncated")
                    )
                }
                Spacer(Modifier.height(10.dp))
                Box(Modifier.width(40.dp).height(2.dp).clip(RoundedCornerShape(1.dp)).background(Immersive.Violet))
            }
            items(paragraphs.size, key = { it }) { i ->
                TappableGermanText(
                    text = paragraphs[i],
                    onWordTapped = { word, sentence -> onWordTapped(word, sentence, source.title) },
                    unknownRanges = known.unknownRanges(i),
                    modifier = Modifier.fillMaxWidth().testTag("meine_quellen_paragraph_$i"),
                    style = daylightReading(ReaderTypography.paragraphSizeSp(i, ReadingState.SIZES_SP[sizeIndex]).sp),
                    color = Color.White.copy(alpha = if (i == 0) 0.97f else 0.9f),
                    initialStyle = if (i == 0) readerInitialStyle(ReaderTypography.paragraphSizeSp(i, ReadingState.SIZES_SP[sizeIndex]), com.example.ui.ds.SonareRooms.Lesen.ink) else null
                )
            }
            item {
                ArticleExercisesSection(
                    paragraphs = paragraphs,
                    seedKey = "meinequelle:" + source.id,
                    contentColor = Color.White,
                    sourceNote = "Sätze aus deinem Text (${source.origin}).",
                    modifier = Modifier.padding(top = 12.dp),
                    onAnswered = onExerciseAnswered
                )
            }
            item {
                ArticleWordsSection(
                    paragraphs = paragraphs,
                    seedKey = "meinequelle:" + source.id,
                    onLookup = { word, sentence -> onWordTapped(word, sentence, source.title) },
                    contentColor = Color.White,
                    modifier = Modifier.padding(top = 12.dp)
                )
            }
            item {
                Text(
                    provenance,
                    style = DaylightLabel.copy(letterSpacing = 0.sp, fontWeight = FontWeight.Normal, fontSize = 12.sp, lineHeight = 17.sp),
                    color = Color.White.copy(alpha = 0.55f), modifier = Modifier.padding(top = 8.dp, bottom = 28.dp).testTag("meine_quellen_source_line")
                )
            }
        }
    }
    ImmersiveSheet(info, "Herkunft", { info = false }, "meine_quellen_info") {
        SheetLine(provenance, "meine_quellen_info_line_0")
        SheetLine(source.url ?: "Dieser Text wurde von dir eingefügt.", "meine_quellen_info_line_1")
        SheetLine("Hinzugefügt am ${addedOnDe(source.addedAt)}. Der Text liegt nur auf diesem Gerät. Übungen und Wortliste sind regelbasiert gebildet, ohne KI; das Niveau ist eine Schätzung.", "meine_quellen_info_line_2")
    }
}

