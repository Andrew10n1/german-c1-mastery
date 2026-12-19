package com.example.ui.screens

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.background
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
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
import androidx.compose.foundation.layout.size
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material3.Icon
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
import androidx.compose.runtime.saveable.rememberSaveableStateHolder
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.LiveRegionMode
import androidx.compose.ui.semantics.liveRegion
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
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

/** The on-device folder of "Meine Quellen". Included in learner backups; cleared by "Alle Lerndaten löschen". */
internal fun mySourceStore(context: android.content.Context): MySourceStore =
    MySourceStore(File(context.applicationContext.filesDir, "my-sources"))

private data class PrivateSourceExcerpt(val sourceId: String, val title: String, val word: String, val sentence: String)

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
    modifier: Modifier = Modifier,
    /** Test seam: supplies the initial local catalogue read, never an import. */
    listSources: suspend (MySourceStore) -> List<MySource> = { withContext(Dispatchers.IO) { it.list() } },
) {
    val context = LocalContext.current
    val sourceStore = remember(store) { store ?: mySourceStore(context) }
    var items by remember(sourceStore) { mutableStateOf<List<MySource>?>(null) }
    var loadFailed by remember(sourceStore) { mutableStateOf(false) }
    var loadAttempt by remember(sourceStore) { mutableIntStateOf(0) }
    var selectedId by rememberSaveable { mutableStateOf<String?>(null) }
    var input by rememberSaveable { mutableStateOf("") }
    // The in-flight coroutine is cancelled when this composition is destroyed. Do not
    // restore its spinner as if the old import were still running; the input does restore.
    var busy by remember { mutableStateOf(false) }
    var message by rememberSaveable { mutableStateOf<String?>(null) }
    var messageIsError by rememberSaveable { mutableStateOf(false) }
    var deletingId by remember { mutableStateOf<String?>(null) }
    val readerStates = rememberSaveableStateHolder()
    var confirmDeleteId by rememberSaveable { mutableStateOf<String?>(null) }
    var shareCandidate by rememberSaveable { mutableStateOf<String?>(null) }
    var pendingLookup by remember { mutableStateOf<PrivateSourceExcerpt?>(null) }
    var activeLookup by remember { mutableStateOf<PrivateSourceExcerpt?>(null) }
    var confirmTranslation by remember { mutableStateOf(false) }
    var confirmWordSave by remember { mutableStateOf(false) }
    val scope = rememberCoroutineScope()
    val ac = SkillAccent.Lesen
    val focus = LocalFocusManager.current
    var importOpen by rememberSaveable { mutableStateOf(false) }

    LaunchedEffect(sourceStore, loadAttempt) {
        loadFailed = false
        try {
            items = listSources(sourceStore)
        } catch (cancelled: CancellationException) {
            throw cancelled
        } catch (_: Exception) {
            loadFailed = true
        }
    }
    fun clearWordTools() {
        pendingLookup = null
        if (activeLookup != null) onDismissWordSheet()
        activeLookup = null
        confirmTranslation = false
        confirmWordSave = false
    }

    fun closeReader() {
        clearWordTools()
        selectedId = null
    }

    LaunchedEffect(initialInput, busy) {
        if (initialInput != null && !busy) {
            if (input.isBlank() && selectedId == null) {
                input = initialInput
                importOpen = true
                messageIsError = false
                message = "Aus einer anderen App geteilt. Prüfe den Eintrag und tippe auf Hinzufügen."
            } else {
                shareCandidate = initialInput
            }
            onInitialInputConsumed()
        }
    }
    val selected = items?.firstOrNull { it.id == selectedId }
    val catalogueScroll = rememberLazyListState()
    val importScroll = rememberLazyListState()
    val compact = LocalDensity.current.fontScale > 1.20f
    val showImport = importOpen || items?.isEmpty() == true
    val depth = rememberSonareCinematicChapter(when {
        selected != null -> .81f
        showImport -> .43f
        else -> .19f
    })
    val stageHeight = if (compact) 148.dp else 207.dp
    var readerAtCover by remember(selected?.id) { mutableStateOf(true) }
    val shelfAtCover by remember { derivedStateOf { catalogueScroll.firstVisibleItemIndex == 0 } }
    val formAtCover by remember { derivedStateOf { importScroll.firstVisibleItemIndex == 0 && importScroll.firstVisibleItemScrollOffset < 90 } }
    val showArt = when {
        selected != null -> readerAtCover
        showImport -> formAtCover
        else -> shelfAtCover
    }
    fun closeImport() { focus.clearFocus(); importOpen = false; message = null }
    BackHandler(enabled = selected != null || (importOpen && items?.isNotEmpty() == true)) {
        if (selected != null) closeReader() else if (!busy) closeImport()
    }

    fun add() {
        if (busy || deletingId != null) return
        val submitted = input
        focus.clearFocus()
        busy = true; message = null; messageIsError = true
        scope.launch {
            try {
                when (val prepared = importer(submitted)) {
                    is MySourceImporter.Prepared.Rejected -> message = prepared.messageDe
                    is MySourceImporter.Prepared.Ready -> {
                        val result = withContext(Dispatchers.IO) {
                            sourceStore.add(prepared.title, prepared.url, prepared.origin, prepared.text, prepared.truncated)
                        }
                        when (result) {
                            is MySourceStore.AddResult.Added -> {
                                items = withContext(Dispatchers.IO) { sourceStore.list() }
                                input = ""
                                importOpen = false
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
        if (deletingId != null || busy) return
        deletingId = id
        scope.launch {
            try {
                val (removed, remaining) = withContext(Dispatchers.IO) {
                    val removed = sourceStore.delete(id)
                    removed to sourceStore.list()
                }
                items = remaining
                confirmDeleteId = null
                messageIsError = !removed
                message = if (removed) "Quelle gelöscht." else "Die Quelle konnte nicht gelöscht werden."
                if (removed) readerStates.removeState(id)
            } catch (cancelled: CancellationException) {
                throw cancelled
            } catch (_: Exception) {
                messageIsError = true
                message = "Die Quelle konnte nicht gelöscht werden."
            } finally {
                deletingId = null
            }
        }
    }

    Box(modifier.fillMaxSize().background(Immersive.Base).testTag("meine_quellen")) {
        Box(Modifier.fillMaxWidth().statusBarsPadding().padding(top = 58.dp, start = 12.dp, end = 12.dp)) {
            SonareCinematicBay(depth, stageHeight, if (!showArt) 0f else if (compact) .52f else .86f,
                photoRes = com.example.uicomponents.R.drawable.topic_gesellschaft,
                surfaceTag = "meine_quellen_room_art", textLegibilityFade = .91f)
        }
        Box(Modifier.fillMaxSize().navigationBarsPadding().imePadding()) {
            val list = items
            when {
                loadFailed -> Column(Modifier.fillMaxSize().statusBarsPadding().padding(horizontal = 22.dp, vertical = 14.dp)) {
                    ImmersiveTopBar("Meine Quellen", 0, 1, onBack, "meine_quellen", accent = ac, showProgress = false)
                    Column(Modifier.fillMaxWidth().verticalScroll(rememberScrollState()).padding(vertical = 18.dp),
                        verticalArrangement = Arrangement.spacedBy(10.dp)) {
                        SourceRoomTitle("Lesekopien nicht geladen", "meine_quellen_load_error")
                        SourceRoomNotice("Die Lesekopien auf diesem Gerät konnten nicht geladen werden.", error = true)
                        ImmersiveButton("Erneut laden", { loadAttempt++ }, "meine_quellen_load_retry", accent = ac)
                    }
                }
                list == null -> Box(Modifier.fillMaxSize()) {
                    ImmersiveLoading(ac, "meine_quellen_loading", Modifier.fillMaxSize(), label = "Quellen werden geladen …")
                    Column(Modifier.fillMaxWidth().statusBarsPadding().padding(horizontal = 22.dp, vertical = 14.dp)) {
                        ImmersiveTopBar("Meine Quellen", 0, 1, onBack, "meine_quellen", accent = ac, showProgress = false)
                    }
                }
                selected != null -> readerStates.SaveableStateProvider(selected.id) {
                    MeineQuelleReaderView(selected, ::closeReader, { word, sentence, title ->
                        pendingLookup = PrivateSourceExcerpt(selected.id, title, word, sentence)
                    }, onExerciseAnswered, onCoverVisibility = { readerAtCover = it })
                }
                showImport -> Column(Modifier.fillMaxSize().statusBarsPadding().padding(horizontal = 22.dp, vertical = 14.dp)) {
                    val back = if (list.isEmpty()) onBack else ::closeImport
                    ImmersiveTopBar(if (list.isEmpty()) "Meine Quellen" else "Quelle hinzufügen", 0, 1,
                        { if (!busy) back() }, "meine_quellen", accent = ac, showProgress = false)
                    LazyColumn(Modifier.weight(1f).testTag("meine_quellen_import"), state = importScroll, verticalArrangement = Arrangement.spacedBy(12.dp)) {
                        item {
                            if (compact) {
                                // The pinned top bar already names the page. At large font sizes,
                                // repeating that heading uses the space needed for input and notice.
                                Spacer(Modifier.height(16.dp))
                            } else {
                                Spacer(Modifier.height(23.dp))
                                SourceRoomTitle(if (list.isEmpty()) "Dein eigener Text" else "Link oder Text", "meine_quellen_head")
                                Spacer(Modifier.height(10.dp))
                            }
                            Text(if (list.isEmpty()) "Noch keine Quellen. Füge einen deutschen Text oder einen öffentlichen HTTPS-Link ein."
                                else "Füge einen deutschen Text oder einen öffentlichen HTTPS-Link ein.",
                                style = DaylightLabel.copy(letterSpacing = 0.sp, fontWeight = FontWeight.Normal, fontSize = 15.sp, lineHeight = 22.sp),
                                color = Color.White.copy(alpha = .79f), modifier = Modifier.testTag(if (list.isEmpty()) "meine_quellen_empty" else "meine_quellen_intro"))
                            Spacer(Modifier.height(22.dp))
                            OutlinedTextField(value = input, onValueChange = { input = it.take(MySourceText.MAX_CHARS + 2000) },
                                label = { Text("Link oder Text") }, minLines = 3, maxLines = if (compact) 5 else 8,
                                enabled = !busy, colors = settingsFieldColors(ac),
                                modifier = Modifier.fillMaxWidth().testTag("meine_quellen_input"))
                            Spacer(Modifier.height(10.dp))
                            ImmersiveButton(if (busy) "Wird gelesen …" else "Hinzufügen", { add() }, "meine_quellen_add",
                                accent = ac, enabled = !busy && deletingId == null && input.isNotBlank())
                            message?.let { SourceRoomNotice(it, messageIsError) }
                        }
                        item {
                            Text("Links werden im Netz geöffnet. Lesekopien können in Lerndaten-Sicherungen enthalten sein, auch über Android. Gemini erhält Ausschnitte erst nach deiner Bestätigung.",
                                style = DaylightLabel.copy(letterSpacing = 0.sp, fontWeight = FontWeight.Normal, fontSize = 13.sp, lineHeight = 18.sp),
                                color = Color.White.copy(alpha = .68f), modifier = Modifier.testTag("meine_quellen_privacy"))
                            Spacer(Modifier.height(24.dp))
                        }
                    }
                }
                else -> Column(Modifier.fillMaxSize().statusBarsPadding().padding(horizontal = 22.dp, vertical = 14.dp)) {
                    ImmersiveTopBar("Meine Quellen", 0, 1, onBack, "meine_quellen", accent = ac, showProgress = false)
                    message?.let { SourceRoomNotice(it, messageIsError) }
                    LazyColumn(Modifier.weight(1f).testTag("meine_quellen_list"), state = catalogueScroll, verticalArrangement = Arrangement.spacedBy(11.dp)) {
                        item(key = "shelf-cover") {
                            Spacer(Modifier.height(26.dp))
                            SourceRoomTitle("Deine Lesekopien", "meine_quellen_head")
                            Spacer(Modifier.height(10.dp))
                            GlassChip(if (list.size == 1) "1 Quelle auf diesem Gerät" else "${list.size} Quellen auf diesem Gerät")
                            Spacer(Modifier.height(18.dp))
                        }
                        items(list, key = { it.id }) { s ->
                            MeineQuelleRow(s, controlsEnabled = deletingId == null && !busy,
                                onOpen = { message = null; selectedId = s.id }, onDelete = { confirmDeleteId = s.id })
                        }
                        item { Spacer(Modifier.height(12.dp)) }
                    }
                    ImmersiveButton(if (input.isBlank()) "Quelle hinzufügen" else "Entwurf bearbeiten", {
                        message = null
                        importOpen = true
                        if (input.isBlank()) scope.launch { importScroll.scrollToItem(0) }
                    }, "meine_quellen_open_import", accent = ac, enabled = deletingId == null,
                        modifier = Modifier.padding(top = 8.dp))
                }
            }
        }
        val shared = shareCandidate
        ImmersiveSheet(shared != null, "Geteilten Inhalt einsetzen?", { shareCandidate = null }, "meine_quellen_share_review") {
            if (shared != null) {
                SheetLine(if (input.isNotBlank()) "Damit ersetzt du den ungespeicherten Eintrag. Es wird noch nichts hinzugefügt."
                    else "Der Inhalt wird nur eingesetzt. Deine geöffnete Quelle und ihre Leseposition bleiben erhalten.", "meine_quellen_share_disclosure")
                ImmersiveButton("In Eingabe übernehmen", {
                    closeReader()
                    input = shared
                    importOpen = true
                    shareCandidate = null
                    messageIsError = false
                    message = "Aus einer anderen App geteilt. Prüfe den Eintrag und tippe auf Hinzufügen."
                    scope.launch { importScroll.scrollToItem(0) }
                }, "meine_quellen_share_apply", accent = ac)
            }
        }
        val deleting = items?.firstOrNull { it.id == confirmDeleteId }
        ImmersiveSheet(deleting != null, "Quelle löschen?", { if (deletingId == null) confirmDeleteId = null }, "meine_quellen_delete_review") {
            if (deleting != null) {
                SheetLine(deleting.title, "meine_quellen_delete_title")
                SheetLine("Die Lesekopie wird von diesem Gerät entfernt. Vorhandene Sicherungen und separat gespeicherte Wörter und Sätze werden nicht geändert.", "meine_quellen_delete_disclosure")
                ImmersiveButton(if (deletingId == null) "Lesekopie löschen" else "Wird gelöscht …",
                    { delete(deleting.id) }, "meine_quellen_delete_confirm", accent = ac, enabled = deletingId == null)
            }
        }
        val reviewed = activeLookup?.takeIf { it.sourceId == selected?.id }
        val scopedLookup = if (reviewed == null) WordLookupUiState.Idle else when (wordLookupState) {
            is WordLookupUiState.Loading -> wordLookupState.takeIf { it.word == reviewed.word && it.sentence == reviewed.sentence }
            is WordLookupUiState.Ready -> wordLookupState.takeIf { it.word == reviewed.word && it.sentence == reviewed.sentence }
            is WordLookupUiState.Failed -> wordLookupState.takeIf { it.word == reviewed.word }
            WordLookupUiState.Idle -> null
        } ?: WordLookupUiState.Idle
        if (reviewed != null && !confirmTranslation && !confirmWordSave) {
            WordMeaningSheet(
                state = scopedLookup,
                onSave = { if (scopedLookup is WordLookupUiState.Ready && !scopedLookup.saved && !scopedLookup.saving) confirmWordSave = true },
                onDismiss = ::clearWordTools,
                sentenceTranslationState = sentenceTranslationState,
                onTranslateSentence = onTranslateSentence?.let { { confirmTranslation = true } },
                onSpeakWord = onSpeakWord
            )
        }
        val request = pendingLookup?.takeIf { it.sourceId == selected?.id }
        ImmersiveSheet(request != null, "Wort im Kontext erklären?", { pendingLookup = null }, "meine_quellen_lookup_review") {
            if (request != null) {
                SheetLine("Gemini erhält das markierte Wort und diesen Satz. Die übrige Lesekopie wird nicht gesendet.", "meine_quellen_lookup_disclosure")
                SheetLine("Wort: ${request.word}", "meine_quellen_lookup_word")
                SheetLine(request.sentence, "meine_quellen_lookup_excerpt")
                ImmersiveButton("Wort und Satz senden", {
                    pendingLookup = null
                    activeLookup = request
                    onWordTapped(request.word, request.sentence, request.title)
                }, "meine_quellen_lookup_send", accent = ac)
            }
        }
        ImmersiveSheet(reviewed != null && confirmWordSave, "In deinen Wortschatz?", { confirmWordSave = false }, "meine_quellen_save_review") {
            if (reviewed != null) {
                SheetLine("Wort und Satz werden getrennt von der Lesekopie gespeichert. Sie können in einer Sicherung deiner Lerndaten enthalten sein.", "meine_quellen_save_disclosure")
                SheetLine(reviewed.sentence, "meine_quellen_save_excerpt")
                ImmersiveButton("Wort und Satz speichern", {
                    confirmWordSave = false
                    if (scopedLookup is WordLookupUiState.Ready && !scopedLookup.saved && !scopedLookup.saving) onSaveTappedWord()
                }, "meine_quellen_save_confirm", accent = ac)
            }
        }
        ImmersiveSheet(reviewed != null && confirmTranslation, "Diesen Satz übersetzen?", { confirmTranslation = false }, "meine_quellen_translation_review") {
            if (reviewed != null) {
                SheetLine("Für die Übersetzung erhält Gemini diesen Satz.", "meine_quellen_translation_disclosure")
                SheetLine(reviewed.sentence, "meine_quellen_translation_excerpt")
                ImmersiveButton("Satz senden und übersetzen", {
                    confirmTranslation = false
                    if (scopedLookup is WordLookupUiState.Ready) onTranslateSentence?.invoke()
                }, "meine_quellen_translation_send", accent = ac)
            }
        }
    }
}

@Composable
private fun SourceRoomTitle(text: String, tag: String) {
    Text(text, style = daylightSerif(36.sp, lineHeightEm = 1.07f), color = Color.White,
        modifier = Modifier.testTag(tag))
}

@Composable
private fun SourceRoomNotice(text: String, error: Boolean) {
    Text(text, style = DaylightLabel.copy(letterSpacing = 0.sp, fontWeight = FontWeight.Normal, fontSize = 14.sp, lineHeight = 20.sp),
        color = if (error) Color(0xFFFFB4A8) else Color.White.copy(alpha = .86f),
        modifier = Modifier.padding(top = 9.dp, bottom = 4.dp).testTag("meine_quellen_message")
            .semantics { liveRegion = LiveRegionMode.Polite })
}

@Composable
private fun MeineQuelleRow(s: MySource, controlsEnabled: Boolean, onOpen: () -> Unit, onDelete: () -> Unit) {
    Row(Modifier.fillMaxWidth().clip(RoundedCornerShape(16.dp)).background(Immersive.Surface1).heightIn(min = 78.dp),
        verticalAlignment = Alignment.CenterVertically) {
        Column(
            Modifier.weight(1f).testTag("meine_quellen_item_${s.id}").clickable(enabled = controlsEnabled,
                role = Role.Button, onClickLabel = "Quelle öffnen") { onOpen() }.padding(horizontal = 15.dp, vertical = 12.dp),
            verticalArrangement = Arrangement.spacedBy(3.dp)
        ) {
            Text(s.origin.uppercase(Locale.ROOT), style = DaylightLabel, color = AccentText, maxLines = 2, overflow = TextOverflow.Ellipsis)
            Text(s.title, style = daylightSerif(23.sp, lineHeightEm = 1.13f), color = Color.White, maxLines = 3, overflow = TextOverflow.Ellipsis)
            Text("Vom Lernenden hinzugefügt", style = DaylightLabel.copy(letterSpacing = 0.sp, fontWeight = FontWeight.Normal, fontSize = 13.sp),
                color = Color.White.copy(alpha = .69f))
            Text("${addedOnDe(s.addedAt)} · ${MySourceText.wordCount(s.text)} Wörter", style = DaylightLabel.copy(letterSpacing = 0.sp, fontWeight = FontWeight.Normal, fontSize = 13.sp),
                color = Color.White.copy(alpha = .67f))
        }
        Box(Modifier.padding(end = 8.dp).size(48.dp).clip(RoundedCornerShape(11.dp))
            .clickable(enabled = controlsEnabled, role = Role.Button, onClickLabel = "Quelle löschen") { onDelete() }
            .semantics { contentDescription = "Löschen: ${s.title}" }.testTag("meine_quellen_delete_${s.id}"),
            contentAlignment = Alignment.Center) {
            Icon(Icons.Rounded.DeleteOutline, contentDescription = null, tint = Color.White.copy(alpha = .80f))
        }
    }
}

@Composable
private fun MeineQuelleReaderView(
    source: MySource,
    onBack: () -> Unit,
    onWordTapped: (String, String, String) -> Unit,
    onExerciseAnswered: ((com.example.domain.engine.ArticleExercise, String, Boolean) -> Unit)? = null,
    onCoverVisibility: (Boolean) -> Unit
) {
    val ac = SkillAccent.Lesen
    val ctx = LocalContext.current
    var info by rememberSaveable { mutableStateOf(false) }
    var sizeIndex by rememberSaveable { mutableIntStateOf(ReadingState.sizeIndex(ctx)) }
    val paragraphs = remember(source.id) { MySourceText.paragraphs(source.text) }
    val listState = rememberLazyListState()
    val known = rememberKnownWordsState(paragraphs)
    val atCover by remember(listState) { derivedStateOf { listState.firstVisibleItemIndex == 0 && listState.firstVisibleItemScrollOffset < 84 } }
    LaunchedEffect(atCover) { onCoverVisibility(atCover) }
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
                    sourceNote = "Sätze aus deinem Text (${source.origin}). Sie werden nicht ins Fehler-Journal übernommen.",
                    explainEmpty = true,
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
        SheetLine("Hinzugefügt am ${addedOnDe(source.addedAt)}. Lesekopien können in Lerndaten-Sicherungen enthalten sein, auch bei Android-Sicherung oder Gerätewechsel. Übungen und Wortliste sind regelbasiert, das Niveau ist geschätzt. Gemini erhält Ausschnitte nur nach deiner Bestätigung.", "meine_quellen_info_line_2")
    }
}

