package com.example.ui.screens

import android.content.Context
import android.media.AudioAttributes
import android.media.MediaPlayer
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.selection.selectableGroup
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.Stop
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.produceState
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.LiveRegionMode
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.liveRegion
import androidx.compose.ui.semantics.semantics
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.compose.LifecycleEventEffect
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.data.curriculum.AussprachePracticeItem
import com.example.data.curriculum.AussprachePracticeLoader
import com.example.ui.ds.AppButton
import com.example.ui.ds.AppButtonStyle
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import com.example.ui.ds.DaylightColors
import com.example.ui.ds.DaylightLabel
import com.example.ui.ds.GlassPanel
import com.example.ui.ds.daylightSerif

/** Load state of the Aussprache word list (route level). */
internal sealed interface AusspracheLoadState {
    object Loading : AusspracheLoadState
    object Failed : AusspracheLoadState
    class Ready(val items: List<AussprachePracticeItem>) : AusspracheLoadState
}

/**
 * Aussprache route with loading and error states (7 Dec 2026, UX audit P0-3): the route used to
 * draw nothing until the loader finished, and nothing at all when it failed. An empty or
 * unreadable list now offers "Erneut versuchen" and the screen's back button.
 */
@Composable
fun AussprachePracticeRoute(onBack: () -> Unit, modifier: Modifier = Modifier) {
    val context = LocalContext.current
    var attempt by remember { mutableIntStateOf(0) }
    val state by produceState<AusspracheLoadState>(AusspracheLoadState.Loading, context, attempt) {
        value = AusspracheLoadState.Loading
        value = withContext<AusspracheLoadState>(Dispatchers.IO) {
            val list = runCatching { AussprachePracticeLoader.load(context.applicationContext) }.getOrNull()
            if (list.isNullOrEmpty()) AusspracheLoadState.Failed else AusspracheLoadState.Ready(list)
        }
    }
    when (val st = state) {
        is AusspracheLoadState.Ready -> AussprachePracticeScreen(items = st.items, onBack = onBack, modifier = modifier)
        else -> PronunciationFrame(.24f, onBack, modifier) {
            GlassPanel {
                if (st is AusspracheLoadState.Loading) {
                    CircularProgressIndicator(color = DaylightColors.Ivory, modifier = Modifier.testTag("aussprache_loading"))
                    Spacer(Modifier.height(12.dp))
                    Text("Wird geladen …", style = MaterialTheme.typography.titleMedium, color = DaylightColors.Ivory)
                } else {
                    Text(
                        text = "Die Aussprache-Wörter konnten nicht geladen werden.",
                        style = MaterialTheme.typography.titleMedium,
                        color = DaylightColors.Ivory,
                        modifier = Modifier.testTag("aussprache_error")
                    )
                    Spacer(Modifier.height(6.dp))
                    Text(
                        text = "Die Wortliste ist nicht lesbar oder in diesem Build nicht enthalten.",
                        style = MaterialTheme.typography.bodyMedium,
                        color = DaylightColors.Ivory.copy(alpha = 0.85f),
                    )
                    Spacer(Modifier.height(14.dp))
                    AppButton("Erneut versuchen", { attempt += 1 }, style = AppButtonStyle.Secondary, tag = "aussprache_retry")
                }
            }
        }
    }
}

internal enum class PronunciationAudioEvent { STARTED, FINISHED, FAILED }

/** A single local asset at a time; no microphone or fallback voice. */
internal interface PronunciationAudio {
    fun play(path: String, onEvent: (PronunciationAudioEvent) -> Unit)
    fun stop()
}

private class LocalPronunciationAudio(private val context: Context) : PronunciationAudio {
    private var current: MediaPlayer? = null

    override fun play(path: String, onEvent: (PronunciationAudioEvent) -> Unit) {
        stop()
        val player = runCatching { MediaPlayer() }.getOrElse {
            onEvent(PronunciationAudioEvent.FAILED)
            return
        }
        current = player
        fun finish(event: PronunciationAudioEvent) {
            if (current !== player) return
            stop()
            onEvent(event)
        }
        runCatching {
            player.setAudioAttributes(AudioAttributes.Builder().setUsage(AudioAttributes.USAGE_MEDIA)
                .setContentType(AudioAttributes.CONTENT_TYPE_SPEECH).build())
            context.assets.openFd(path).use { asset ->
                player.setDataSource(asset.fileDescriptor, asset.startOffset, asset.length)
            }
            player.setOnPreparedListener {
                if (current === player) {
                    if (runCatching { player.start() }.isSuccess) onEvent(PronunciationAudioEvent.STARTED)
                    else finish(PronunciationAudioEvent.FAILED)
                }
            }
            player.setOnErrorListener { _, _, _ -> finish(PronunciationAudioEvent.FAILED); true }
            player.setOnCompletionListener { finish(PronunciationAudioEvent.FINISHED) }
            player.prepareAsync()
        }.onFailure { finish(PronunciationAudioEvent.FAILED) }
    }

    override fun stop() {
        val prior = current
        current = null
        runCatching { prior?.release() }
    }
}

/**
 * Aussprache: listen to a word, read its IPA, repeat it aloud. Data is script-derived from
 * Wiktionary and Wikimedia Commons; the audio was checked by speech recognition only, and the
 * screen says so. No scoring: nothing is claimed about the learner's pronunciation.
 */
@Composable
fun AussprachePracticeScreen(
    items: List<AussprachePracticeItem>,
    onBack: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val context = LocalContext.current.applicationContext
    val audio = remember(context) { LocalPronunciationAudio(context) }
    PronunciationBankRoom(items, onBack, audio, modifier)
}

@Composable
internal fun PronunciationBankRoom(
    items: List<AussprachePracticeItem>,
    onBack: () -> Unit,
    audio: PronunciationAudio,
    modifier: Modifier = Modifier,
) {
    var focusFilter by rememberSaveable { mutableStateOf<String?>(null) }
    var visibleCount by rememberSaveable { mutableIntStateOf(15) }
    var activeId by remember { mutableStateOf<String?>(null) }
    var playing by remember { mutableStateOf(false) }
    var errorId by remember { mutableStateOf<String?>(null) }
    var audioTurn by remember { mutableIntStateOf(0) }
    fun stop() {
        audioTurn++
        audio.stop()
        activeId = null
        playing = false
    }
    DisposableEffect(audio) { onDispose { stop() } }
    LifecycleEventEffect(Lifecycle.Event.ON_STOP) { stop() }
    fun selectFilter(value: String?) {
        if (focusFilter != value) {
            stop()
            errorId = null
            focusFilter = value
            visibleCount = 15
        }
    }
    fun toggle(item: AussprachePracticeItem) {
        val wasActive = activeId == item.id
        stop()
        errorId = null
        if (wasActive) return
        val turn = audioTurn
        activeId = item.id
        audio.play(item.assetPath) { event ->
            if (turn == audioTurn && activeId == item.id) when (event) {
                PronunciationAudioEvent.STARTED -> playing = true
                PronunciationAudioEvent.FINISHED -> stop()
                PronunciationAudioEvent.FAILED -> { stop(); errorId = item.id }
            }
        }
    }
    val focuses = remember(items) { items.map { it.focus }.distinct().sorted() }
    // Every shipped item carries the same prüfstatus; say it once for the screen instead of per row.
    val commonQa = remember(items) {
        items.map { it.audioChecked.ifEmpty { "nicht von Menschen angehört" } }.distinct().singleOrNull()
    }
    val filtered = remember(items, focusFilter) {
        items.filter { focusFilter == null || it.focus == focusFilter }
    }
    val chapter = when { playing -> .66f; activeId != null -> .53f; focusFilter != null -> .43f; else -> .24f }
    PronunciationFrame(chapter, onBack = { stop(); onBack() }, modifier = modifier) {
        if (items.isEmpty()) {
            GlassPanel {
                Text(
                    text = "Noch keine Aussprache-Wörter.",
                    style = MaterialTheme.typography.titleMedium,
                    color = DaylightColors.Ivory,
                )
            }
            return@PronunciationFrame
        }
        Text("Nach Laut filtern", style = MaterialTheme.typography.labelLarge, color = DaylightColors.Ivory)
        LazyRow(modifier = Modifier.selectableGroup().testTag("aussprache_filters"), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            item {
                FocusChip("Alle", focusFilter == null, "aussprache_filter_all") {
                    selectFilter(null)
                }
            }
            items(focuses) { f ->
                FocusChip(ausspracheFocusLabel(f), focusFilter == f, "aussprache_filter_$f") {
                    selectFilter(f)
                }
            }
        }
        commonQa?.let {
            Text(
                text = "Aufnahmen: $it.",
                style = MaterialTheme.typography.bodySmall,
                color = DaylightColors.Ivory.copy(alpha = 0.8f),
                modifier = Modifier.testTag("aussprache_qa_note")
            )
        }
        filtered.take(visibleCount).forEach { item ->
            val active = activeId == item.id
            Row(Modifier.fillMaxWidth().padding(vertical = 4.dp), verticalAlignment = Alignment.Top) {
                Box(
                    Modifier.size(52.dp).clip(androidx.compose.foundation.shape.CircleShape)
                        .background(Color(0xFF8B7CF6).copy(alpha = if (active) 0.34f else 0.18f))
                        .clickable(role = Role.Button, onClickLabel = if (active) "Stoppen" else "Anhören") { toggle(item) }
                        .testTag("aussprache_play_${item.id}"),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        imageVector = if (active) Icons.Rounded.Stop else Icons.Rounded.PlayArrow,
                        contentDescription = if (active) "Stoppen: ${item.wordDe}" else "Anhören: ${item.wordDe}",
                        tint = Color(0xFFB4A9FA),
                        modifier = Modifier.size(28.dp)
                    )
                }
                Spacer(Modifier.width(16.dp))
                Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                    Text(text = item.wordDe, style = daylightSerif(26.sp), color = DaylightColors.Ivory)
                    Text(
                        text = "[${item.ipa.trim('[', ']', '/')}]",
                        style = MaterialTheme.typography.bodyLarge.copy(fontWeight = FontWeight.Medium, letterSpacing = 0.5.sp),
                        color = Color(0xFFB4A9FA),
                    )
                    if (active) Text(if (playing) "Wird abgespielt" else "Audio lädt …", color = Color(0xFFB4A9FA),
                        modifier = Modifier.testTag("aussprache_status_${item.id}").semantics { liveRegion = LiveRegionMode.Polite })
                    if (errorId == item.id) Text("Audio nicht verfügbar. Die Lautschrift bleibt lesbar.",
                        color = DaylightColors.Ivory, modifier = Modifier.testTag("aussprache_audio_error_${item.id}").semantics { liveRegion = LiveRegionMode.Polite })
                    Text(
                        text = ausspracheFocusLabel(item.focus),
                        style = MaterialTheme.typography.labelSmall,
                        color = DaylightColors.Ivory.copy(alpha = 0.7f),
                    )
                    // Source and licence stay printed (attribution), as one small tertiary line.
                    Text(
                        text = buildString {
                            append("Audio: ")
                            append(item.audioAuthor.ifEmpty { "Wikimedia Commons" })
                            append(" · ")
                            append(item.audioLicense)
                            if (item.isCut) append(" · aus einer Lesung geschnitten, kann Satzmelodie tragen")
                            if (commonQa == null) {
                                append(" · ")
                                append(item.audioChecked.ifEmpty { "nicht von Menschen angehört" })
                            }
                        },
                        style = MaterialTheme.typography.labelSmall,
                        color = DaylightColors.Ivory.copy(alpha = 0.69f),
                        modifier = Modifier.testTag("aussprache_audio_credit_${item.id}"),
                    )
                }
            }
            androidx.compose.material3.HorizontalDivider(color = Color.White.copy(alpha = 0.08f))
        }
        if (filtered.size > visibleCount) {
            Text(
                text = "Mehr Wörter (${filtered.size - visibleCount})",
                style = MaterialTheme.typography.labelLarge,
                color = DaylightColors.Ivory,
                modifier = Modifier
                    .fillMaxWidth()
                    .heightIn(min = 48.dp)
                    .clickable(role = Role.Button) { visibleCount += 15 }
                    .padding(vertical = 14.dp)
                    .testTag("aussprache_more")
            )
        }
    }
}

@Composable
private fun PronunciationFrame(chapter: Float, onBack: () -> Unit, modifier: Modifier, content: @Composable ColumnScope.() -> Unit) {
    val compact = LocalDensity.current.fontScale > 1.2f
    val camera = rememberSonareCinematicChapter(chapter)
    EditorialPinnedPracticeRoom("laneh-back", onBack, artwork = {
        SonareCinematicBay(camera, if (compact) 168.dp else 212.dp, theatreAlpha = if (compact) .43f else .63f,
            modifier = Modifier.align(Alignment.TopCenter).widthIn(max = 620.dp).statusBarsPadding()
                .padding(top = 56.dp, start = 12.dp, end = 12.dp),
            photoRes = com.example.R.drawable.photo_speak_munich, textLegibilityFade = .63f,
            surfaceTag = "aussprache_room_scene")
    }) {
        Box(modifier.fillMaxSize(), contentAlignment = Alignment.TopCenter) {
            Column(Modifier.widthIn(max = 620.dp).fillMaxWidth().verticalScroll(rememberScrollState())
                .padding(horizontal = 20.dp).padding(top = if (compact) 24.dp else 58.dp, bottom = 36.dp),
                verticalArrangement = Arrangement.spacedBy(14.dp)) {
                Text("SPRECHEN · AUSSPRACHE", style = DaylightLabel, color = Color(0xFFB4A9FA))
                Text("Wörter hören, Laute lesen.", style = daylightSerif(if (compact) 30.sp else 41.sp, lineHeightEm = 1.12f),
                    color = DaylightColors.Ivory, modifier = Modifier.semantics { heading() })
                Text("Hör ein Wort und lies die Lautschrift (IPA). Hier wird keine Stimme aufgenommen oder bewertet.",
                    style = MaterialTheme.typography.bodyMedium, color = DaylightColors.Ivory.copy(alpha = .8f))
                Text("Foto: Bahnfrend · CC BY-SA\u00A04.0", style = MaterialTheme.typography.bodySmall,
                    color = DaylightColors.Ivory.copy(alpha = .70f), modifier = Modifier.testTag("aussprache_room_photo_credit"))
                content()
            }
        }
    }
}

@Composable
internal fun FocusChip(label: String, selected: Boolean, tag: String, onClick: () -> Unit) {
    Text(
        text = label,
        style = MaterialTheme.typography.labelLarge,
        maxLines = 1,
        softWrap = false,
        // Reference spec 5: selected = violet 16% fill + violet text, idle = Surface 2, no white pill.
        color = if (selected) Color(0xFFB4A9FA) else DaylightColors.Ivory,
        modifier = Modifier
            .widthIn(min = 48.dp).heightIn(min = 48.dp)
            .clip(RoundedCornerShape(24.dp))
            .background(if (selected) Color(0xFF8B7CF6).copy(alpha = 0.16f) else Color(0xFF161C33))
            .selectable(selected = selected, role = Role.RadioButton, onClick = onClick)
            .padding(horizontal = 16.dp, vertical = 13.dp)
            .testTag(tag)
    )
}

/**
 * Display names for the pronunciation focus keys (5 Dec 2026, worker 4, UNCOMPILED). Unknown keys
 * fall back to a prettified raw name: underscores to " / " pairs or spaces, first letter upper-case.
 */
internal fun ausspracheFocusLabel(key: String): String = when (key) {
    "ei_ie" -> "ei / ie"
    "ss_s" -> "ß / s"
    "auslautverhaertung" -> "Auslautverhärtung"
    "r" -> "R-Laute"
    "oe" -> "ö"
    "ue" -> "ü"
    "ich_ach", "ich_ach_ch" -> "ich / ach"
    "fremdwort_akzent" -> "Fremdwortakzent"
    "st_sp" -> "st / sp"
    else -> {
        val parts = key.split('_').filter { it.isNotBlank() }
        val joined = if (parts.size == 2 && parts.all { it.length <= 3 }) parts.joinToString(" / ") else parts.joinToString(" ")
        joined.replaceFirstChar { it.uppercase() }.ifBlank { key }
    }
}
