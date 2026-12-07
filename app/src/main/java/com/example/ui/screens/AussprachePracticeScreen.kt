package com.example.ui.screens

import android.media.MediaPlayer
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.selection.selectableGroup
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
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
import com.example.ui.ds.DaylightColors
import com.example.ui.ds.GlassPanel
import com.example.ui.ds.daylightSerif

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
        try {
            val afd = context.assets.openFd(item.assetPath)
            val mp = MediaPlayer()
            mp.setDataSource(afd.fileDescriptor, afd.startOffset, afd.length)
            afd.close()
            mp.setOnCompletionListener { playingId = null }
            mp.prepare()
            mp.start()
            player[0] = mp
            playingId = item.id
        } catch (e: Exception) {
            playingId = null
            error = "Wiedergabe nicht möglich."
        }
    }
    val focuses = remember(items) { items.map { it.focus }.distinct().sorted() }
    val filtered = remember(items, focusFilter) {
        items.filter { focusFilter == null || it.focus == focusFilter }
    }
    LaneHDaylightScreen(
        kicker = "Aussprache",
        hero = LaneHHero.DIKTAT,
        title = "Hören, lesen, nachsprechen.",
        subtitle = "Tippe auf ein Wort, höre es und sprich es laut nach.",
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
        error?.let {
            Text(it, style = MaterialTheme.typography.bodyMedium, color = DaylightColors.Ivory)
        }
        filtered.take(visibleCount).forEach { item ->
            GlassPanel {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = item.wordDe,
                            style = daylightSerif(26.sp),
                            color = DaylightColors.Ivory,
                        )
                        Text(
                            text = item.ipa,
                            style = MaterialTheme.typography.bodyLarge.copy(fontWeight = FontWeight.Medium),
                            color = DaylightColors.Ivory.copy(alpha = 0.92f),
                        )
                        Text(
                            text = "Schwerpunkt: ${ausspracheFocusLabel(item.focus)}",
                            style = MaterialTheme.typography.labelSmall,
                            color = DaylightColors.Cream,
                        )
                    }
                    Spacer(Modifier.width(12.dp))
                    Icon(
                        imageVector = Icons.Rounded.PlayArrow,
                        contentDescription = if (playingId == item.id) "Läuft: ${item.wordDe}" else "Anhören: ${item.wordDe}",
                        tint = DaylightColors.Ivory,
                        modifier = Modifier
                            .heightIn(min = 48.dp)
                            .width(48.dp)
                            .clickable(role = Role.Button) { play(item) }
                            .padding(10.dp)
                            .testTag("aussprache_play_${item.id}")
                    )
                }
                Text(
                    text = buildString {
                        append("Audio: ")
                        append(item.audioAuthor.ifEmpty { "Wikimedia Commons" })
                        append(" · ")
                        append(item.audioLicense)
                        if (item.isCut) append(" · aus einer Lesung geschnitten, kann Satzmelodie tragen")
                    },
                    style = MaterialTheme.typography.bodySmall,
                    color = DaylightColors.Ivory.copy(alpha = 0.8f),
                )
                Text(
                    text = item.audioChecked.ifEmpty { "nicht von Menschen angehört" },
                    style = MaterialTheme.typography.bodySmall,
                    color = DaylightColors.Ivory.copy(alpha = 0.8f),
                )
            }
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
            .heightIn(min = 48.dp)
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
