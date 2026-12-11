package com.example.ui.screens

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
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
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
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.Role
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
    val state by produceState<AusspracheLoadState>(AusspracheLoadState.Loading, attempt) {
        value = AusspracheLoadState.Loading
        value = withContext<AusspracheLoadState>(Dispatchers.IO) {
            val list = runCatching { AussprachePracticeLoader.load(context.applicationContext) }.getOrNull()
            if (list.isNullOrEmpty()) AusspracheLoadState.Failed else AusspracheLoadState.Ready(list)
        }
    }
    when (val st = state) {
        is AusspracheLoadState.Ready -> AussprachePracticeScreen(items = st.items, onBack = onBack, modifier = modifier)
        else -> LaneHDaylightScreen(
            kicker = "Aussprache",
            hero = LaneHHero.DIKTAT,
            title = "Wörter hören, Laute lesen.",
            onBack = onBack,
            modifier = modifier,
        ) {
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
    val context = LocalContext.current
    var focusFilter by remember { mutableStateOf<String?>(null) }
    var visibleCount by remember { mutableIntStateOf(15) }
    var playingId by remember { mutableStateOf<String?>(null) }
    var error by remember { mutableStateOf<String?>(null) }
    val player = remember { arrayOfNulls<MediaPlayer>(1) }
    DisposableEffect(Unit) {
        onDispose {
            runCatching { player[0]?.release() }
            player[0] = null
        }
    }
    fun play(item: AussprachePracticeItem) {
        runCatching { player[0]?.release() }
        player[0] = null
        error = null
        var created: MediaPlayer? = null
        try {
            // Bug sweep 8 Dec 2026: a failed prepare() used to leak the MediaPlayer and the
            // asset descriptor; both are released on every path now.
            val mp = MediaPlayer()
            created = mp
            context.assets.openFd(item.assetPath).use { afd ->
                mp.setDataSource(afd.fileDescriptor, afd.startOffset, afd.length)
            }
            mp.setOnCompletionListener { playingId = null }
            mp.prepare()
            mp.start()
            player[0] = mp
            playingId = item.id
        } catch (e: Exception) {
            runCatching { created?.release() }
            playingId = null
            error = "Wiedergabe nicht möglich."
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
    LaneHDaylightScreen(
        kicker = "Aussprache",
        hero = LaneHHero.DIKTAT,
        // Honest copy (7 Dec 2026): this screen plays words and shows IPA. It records and scores
        // nothing; the real shadowing round with scoring is "Nachsprechen" in Studio.
        title = "Wörter hören, Laute lesen.",
        subtitle = "Tippe auf ein Wort, höre es und lies die Lautschrift (IPA). Aufnehmen und Auswerten gibt es unter Nachsprechen.",
        onBack = onBack,
        modifier = modifier,
    ) {
        if (items.isEmpty()) {
            GlassPanel {
                Text(
                    text = "Noch keine Aussprache-Wörter.",
                    style = MaterialTheme.typography.titleMedium,
                    color = DaylightColors.Ivory,
                )
            }
            return@LaneHDaylightScreen
        }
        LazyRow(modifier = Modifier.selectableGroup(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            item {
                FocusChip("Alle", focusFilter == null, "aussprache_filter_all") {
                    focusFilter = null; visibleCount = 15
                }
            }
            items(focuses) { f ->
                FocusChip(ausspracheFocusLabel(f), focusFilter == f, "aussprache_filter_$f") {
                    focusFilter = f; visibleCount = 15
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
        error?.let {
            Text(it, style = MaterialTheme.typography.bodyMedium, color = DaylightColors.Ivory)
        }
        // 11 Dec 2026: bare rows on the canvas (no box per word). The play disc is the one action of a row; IPA is the
        // violet-lit line, the focus sits beside it, the credit is one quiet footer line.
        filtered.take(visibleCount).forEach { item ->
            val playing = playingId == item.id
            Row(Modifier.fillMaxWidth().padding(vertical = 4.dp), verticalAlignment = Alignment.CenterVertically) {
                Box(
                    Modifier.size(52.dp).clip(androidx.compose.foundation.shape.CircleShape)
                        .background(Color(0xFF8B7CF6).copy(alpha = if (playing) 0.34f else 0.18f))
                        .clickable(role = Role.Button, onClickLabel = "Anhören") { play(item) }
                        .testTag("aussprache_play_${item.id}"),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        imageVector = Icons.Rounded.PlayArrow,
                        contentDescription = if (playing) "Läuft: ${item.wordDe}" else "Anhören: ${item.wordDe}",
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
                        color = DaylightColors.Ivory.copy(alpha = 0.5f),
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
