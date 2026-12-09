package com.example.ui.screens

import android.content.Context
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.selection.toggleable
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.compositionLocalOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.produceState
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.semantics.stateDescription
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.core.content.edit
import com.example.data.local.AppDatabase
import com.example.domain.vocabulary.KnowledgeAnalysis
import com.example.domain.vocabulary.KnownWordEntry
import com.example.domain.vocabulary.WordKnowledge
import com.example.ui.ds.DaylightLabel
import com.example.ui.ds.GlassChip
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.flowOn
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.withContext

/**
 * Known-word highlighting plumbing for the readers (9 Dec 2026). Tests (and previews) can provide the saved-word entries
 * through [LocalWordKnowledgeEntries]; null (the default) reads the learner's saved words and their FSRS state from Room.
 */
internal val LocalWordKnowledgeEntries = compositionLocalOf<List<KnownWordEntry>?> { null }

internal object KnownWordsPrefs {
    private const val KEY = "known_words_highlight"
    fun enabled(context: Context): Boolean =
        context.getSharedPreferences(ReadingState.PREFS, Context.MODE_PRIVATE).getBoolean(KEY, true)

    fun setEnabled(context: Context, on: Boolean) {
        context.getSharedPreferences(ReadingState.PREFS, Context.MODE_PRIVATE).edit { putBoolean(KEY, on) }
    }
}

internal class KnownWordsState(val analysis: KnowledgeAnalysis?, val enabled: Boolean, val setEnabled: (Boolean) -> Unit) {
    /** Unknown-word ranges of paragraph [index]; empty while computing or when highlighting is off. */
    fun unknownRanges(index: Int): List<Pair<Int, Int>> =
        if (!enabled || analysis == null) emptyList() else analysis.unknownRanges(index)
}

/**
 * Analyses [paragraphs] against the learner's saved words and the frequency list off the main thread. [analysis] is null
 * until the first result (the text is shown meanwhile, unhighlighted). The saved-word flow keeps it current after a tap-save.
 */
@Composable
internal fun rememberKnownWordsState(paragraphs: List<String>): KnownWordsState {
    val context = LocalContext.current
    val ranks = rememberFrequencyRanks()
    val override = LocalWordKnowledgeEntries.current
    var enabled by rememberSaveable { mutableStateOf(KnownWordsPrefs.enabled(context)) }
    val entries by produceState<List<KnownWordEntry>?>(null, override) {
        if (override != null) { value = override; return@produceState }
        try {
            AppDatabase.getInstance(context.applicationContext).savedVocabularyDao().observeKnowledgeRows()
                .map { rows -> rows.map { KnownWordEntry(it.word, it.lemma, it.stabilityDays, it.repetitions ?: 0, it.lapses ?: 0) } }
                .catch { emit(emptyList()) }
                .flowOn(Dispatchers.IO)
                .collect { value = it }
        } catch (e: kotlinx.coroutines.CancellationException) {
            throw e
        } catch (e: Exception) {
            // No database (preview/tests): everything not frequent simply counts as unknown.
            value = emptyList()
        }
    }
    val analysis by produceState<KnowledgeAnalysis?>(null, entries, paragraphs, ranks) {
        val e = entries
        if (e == null || ranks.isEmpty()) { value = null; return@produceState }
        value = withContext(Dispatchers.Default) { WordKnowledge(e, ranks).analyze(paragraphs) }
    }
    return remember(analysis, enabled) {
        KnownWordsState(analysis, enabled) { on -> enabled = on; KnownWordsPrefs.setEnabled(context, on) }
    }
}

/** "72 % bekannt" chip, a switch for the underline marking and an honest explanation. Renders nothing until there is a result. */
@Composable
internal fun KnownWordsBar(state: KnownWordsState, tagPrefix: String, color: Color = Color.White, modifier: Modifier = Modifier) {
    val a = state.analysis ?: return
    val percent = a.percentKnown ?: return
    var help by rememberSaveable { mutableStateOf(false) }
    val label = "$percent % bekannt"
    Column(modifier.padding(top = 6.dp)) {
        Row(
            Modifier.heightIn(min = 48.dp)
                .toggleable(value = state.enabled, role = Role.Switch, onValueChange = { state.setEnabled(it) })
                .semantics(mergeDescendants = true) {
                    contentDescription = "$percent Prozent bekannt, Schätzung. Unbekannte Wörter unterstreichen"
                    stateDescription = if (state.enabled) "an" else "aus"
                }
                .testTag("${tagPrefix}_known_toggle"),
            horizontalArrangement = Arrangement.spacedBy(10.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            GlassChip(label, Modifier.testTag("${tagPrefix}_known_chip"))
            Text(
                if (state.enabled) "Unbekannte unterstrichen" else "Markierung aus",
                style = DaylightLabel.copy(letterSpacing = 0.sp, fontWeight = FontWeight.Normal, fontSize = 13.sp),
                color = color.copy(alpha = 0.7f)
            )
        }
        Text(
            "${a.learned + a.assumedKnown} von ${a.total} Wörtern bekannt · ${a.uniqueUnknown} verschiedene unbekannt (Schätzung)",
            style = DaylightLabel.copy(letterSpacing = 0.sp, fontWeight = FontWeight.Normal, fontSize = 13.sp),
            color = color.copy(alpha = 0.6f),
            modifier = Modifier.testTag("${tagPrefix}_known_counts")
        )
        Text(
            if (help) "Zuklappen" else "Wie wird das geschätzt?",
            style = DaylightLabel.copy(letterSpacing = 0.sp, fontSize = 13.sp),
            color = color.copy(alpha = 0.8f),
            modifier = Modifier.heightIn(min = 48.dp).clickable(role = Role.Button) { help = !help }
                .padding(vertical = 14.dp).testTag("${tagPrefix}_known_help_btn")
        )
        if (help) {
            Text(
                "Das ist eine Schätzung aus deinen eigenen gespeicherten Wörtern und der Worthäufigkeit. Als bekannt gelten die " +
                    "${WordKnowledge.DEFAULT_ASSUMED_KNOWN_RANK} häufigsten deutschen Wörter (eine Annahme, keine Messung) und " +
                    "gespeicherte Wörter, deren Karte stabil ist (mindestens ${WordKnowledge.LEARNED_STABILITY_DAYS.toInt()} Tage). " +
                    "Gespeicherte Wörter in Wiederholung zählen noch nicht als bekannt, werden aber nicht unterstrichen. Gebeugte " +
                    "Formen werden nur teilweise erkannt, Eigennamen können als unbekannt erscheinen. Tippe ein unterstrichenes Wort, " +
                    "um es nachzuschlagen und zu speichern.",
                style = DaylightLabel.copy(letterSpacing = 0.sp, fontWeight = FontWeight.Normal, fontSize = 13.sp, lineHeight = 19.sp),
                color = color.copy(alpha = 0.7f),
                modifier = Modifier.testTag("${tagPrefix}_known_help")
            )
        }
    }
}
