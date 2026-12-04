package com.example.ui.screens

import android.media.MediaPlayer
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.produceState
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.dp
import com.example.data.curriculum.SpokenClip
import com.example.data.curriculum.SpokenClipLoader
import com.example.ui.ds.DaylightColors
import com.example.ui.ds.DsSpace
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import kotlin.random.Random

/**
 * Satzordnung mit Aufnahme (4 Dec 2026, Instinct; UNCOMPILED until CI). Trial format on the Spoken
 * Wikipedia clips: hear one real sentence, then tap the shuffled words in the order you heard them.
 * Nothing is saved or generated. [clips] is injectable for tests.
 */
internal fun shuffledWords(clip: SpokenClip): List<String> {
    val words = clip.textDe.trim().split(Regex("\\s+"))
    if (words.toSet().size < 2) return words
    var out = words.shuffled(Random(clip.id.hashCode()))
    var salt = 1
    while (out == words && salt < 8) { out = words.shuffled(Random(clip.id.hashCode() + salt)); salt++ }
    return out
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun SatzordnungScreen(
    onBack: () -> Unit,
    clips: List<SpokenClip>? = null,
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    val loaded by produceState(clips ?: emptyList(), clips) {
        if (clips == null) value = withContext(Dispatchers.IO) { SpokenClipLoader.load(context) }
    }
    var index by remember { mutableStateOf(0) }
    val clip = loaded.getOrNull(index % loaded.size.coerceAtLeast(1))
    val player = remember { arrayOfNulls<MediaPlayer>(1) }
    DisposableEffect(Unit) { onDispose { player[0]?.release(); player[0] = null } }

    fun play(c: SpokenClip) {
        player[0]?.release()
        player[0] = runCatching {
            context.assets.openFd("${SpokenClipLoader.AUDIO_DIR}/${c.audioFile}").use { fd ->
                MediaPlayer().apply {
                    setDataSource(fd.fileDescriptor, fd.startOffset, fd.length)
                    prepare()
                    start()
                }
            }
        }.getOrNull()
    }

    androidx.compose.runtime.key(clip?.id) {
        val pool = remember(clip?.id) { clip?.let { shuffledWords(it) }.orEmpty() }
        val picked = remember(clip?.id) { mutableStateListOf<Int>() }
        var checked by remember(clip?.id) { mutableStateOf(false) }
        val reference = clip?.textDe?.trim()?.split(Regex("\\s+")).orEmpty()
        val built = picked.map { pool[it] }
        val correct = built == reference

        LaneHDaylightScreen(
            kicker = "Satzordnung",
            hero = LaneHHero.DIKTAT,
            title = "Hör den Satz, ordne die Wörter.",
            subtitle = "Echte Aufnahme aus Wikipedia. Tippe die Wörter in der Reihenfolge, die du hörst.",
            onBack = onBack,
            modifier = modifier,
        ) {
            if (clip == null) {
                DaylightCard {
                    Text(
                        text = "Noch keine Aufnahme verfügbar.",
                        style = MaterialTheme.typography.titleMedium,
                        color = DaylightColors.Ivory,
                    )
                }
                return@LaneHDaylightScreen
            }
            DaylightPrimaryButton(
                text = "Satz anhören",
                onClick = { play(clip) },
                mood = com.example.ui.ds.DsMood.SECONDARY,
                testTag = "satzordnung-play",
            )
            DaylightCard {
                Text(
                    text = "DEIN SATZ",
                    style = MaterialTheme.typography.labelSmall,
                    color = DaylightColors.Cream.copy(alpha = 0.85f),
                )
                Text(
                    text = if (built.isEmpty()) "Tippe unten auf Wörter." else built.joinToString(" "),
                    style = MaterialTheme.typography.bodyLarge,
                    color = DaylightColors.Ivory,
                    modifier = Modifier.fillMaxWidth().heightIn(min = 72.dp).testTag("satzordnung-built"),
                )
                FlowRow(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(DsSpace.sm),
                    verticalArrangement = Arrangement.spacedBy(DsSpace.xs),
                ) {
                    pool.forEachIndexed { i, w ->
                        com.example.ui.ds.DsChip(
                            text = w,
                            selected = i in picked,
                            onClick = {
                                if (!checked) { if (i in picked) picked.remove(i) else picked.add(i) }
                            },
                            modifier = Modifier.heightIn(min = 48.dp),
                            tag = "satzordnung-word-$i"
                        )
                    }
                }
            }
            if (!checked) {
                DaylightPrimaryButton(
                    text = "Prüfen",
                    onClick = { checked = true },
                    enabled = picked.size == pool.size,
                    testTag = "satzordnung-check",
                )
            } else {
                DaylightCard {
                    Text(
                        text = if (correct) "Richtig." else "Noch nicht ganz.",
                        style = MaterialTheme.typography.titleMedium,
                        color = DaylightColors.Ivory,
                    )
                    if (!correct) {
                        Text(
                            text = "Lösung: ${clip.textDe}",
                            style = MaterialTheme.typography.bodyMedium,
                            color = DaylightColors.Ivory.copy(alpha = 0.85f),
                            modifier = Modifier.testTag("satzordnung-solution"),
                        )
                    }
                }
                DaylightPrimaryButton(
                    text = "Nochmal",
                    onClick = { picked.clear(); checked = false },
                    testTag = "satzordnung-retry",
                )
                if (loaded.size > 1) {
                    DaylightPrimaryButton(
                        text = "Nächster Satz",
                        onClick = { index = (index + 1) % loaded.size },
                        mood = com.example.ui.ds.DsMood.SECONDARY,
                        testTag = "satzordnung-next",
                    )
                }
                Text(
                    text = "Quelle: ${clip.attributionDe}",
                    style = MaterialTheme.typography.labelSmall,
                    color = DaylightColors.Ivory.copy(alpha = 0.6f),
                    modifier = Modifier.testTag("satzordnung-attribution"),
                )
            }
        }
    }
}
