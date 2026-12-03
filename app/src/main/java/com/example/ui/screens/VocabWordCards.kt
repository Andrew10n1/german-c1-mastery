package com.example.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.ui.ds.DaylightColors
import com.example.ui.ds.DaylightLabel
import com.example.ui.ds.DaylightSkill
import com.example.ui.ds.InstrumentSerifFamily
import com.example.ui.ds.InterDaylightFamily

/** One word or phrase for the vocabulary stage. [gloss] is the short meaning, [source] where it came from. */
data class VocabWord(val phrase: String, val gloss: String?, val source: String)

/** Splits an engine expression "phrase – meaning" into a card. */
fun vocabWordFrom(expression: String, source: String): VocabWord {
    val phrase = expression.substringBefore(" – ").trim()
    val gloss = expression.substringAfter(" – ", "").trim().ifEmpty { null }
    return VocabWord(phrase, gloss, source)
}

/**
 * Vocabulary as one word card at a time (Lane J, 3 Dec 2026 Berlin, Instinct): one concept per
 * visual, large phrase, short meaning, tap the card to hear it. Daylight look, no lime, no figures.
 */
@Composable
fun VocabWordCards(
    words: List<VocabWord>,
    onSpeak: (String) -> Unit,
    modifier: Modifier = Modifier
) {
    if (words.isEmpty()) return
    var index by rememberSaveable(words.size) { mutableIntStateOf(0) }
    val i = index.coerceIn(0, words.lastIndex)
    val word = words[i]
    val shape = RoundedCornerShape(22.dp)
    Column(modifier.fillMaxWidth().testTag("vocab_word_cards"), verticalArrangement = Arrangement.spacedBy(12.dp)) {
        Column(
            Modifier
                .fillMaxWidth()
                .clip(shape)
                .background(DaylightColors.Night.copy(alpha = 0.38f))
                .border(1.dp, DaylightColors.Ivory.copy(alpha = 0.22f), shape)
                .clickable { onSpeak(word.phrase) }
                .padding(24.dp)
                .heightIn(min = 220.dp)
                .testTag("vocab_word_card"),
            verticalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                Box(Modifier.size(10.dp).clip(CircleShape).background(DaylightSkill.LESEN.color))
                Text("${word.source.uppercase()} · ${i + 1} VON ${words.size}", style = DaylightLabel, color = DaylightColors.Ivory.copy(alpha = 0.72f))
            }
            Text(
                word.phrase,
                style = TextStyle(fontFamily = InstrumentSerifFamily, fontSize = 30.sp, lineHeight = 36.sp, color = DaylightColors.Ivory)
            )
            if (word.gloss != null) {
                Text(
                    word.gloss,
                    style = TextStyle(fontFamily = InterDaylightFamily, fontSize = 16.sp, lineHeight = 22.sp, color = DaylightColors.Ivory.copy(alpha = 0.78f))
                )
            }
            Text("Antippen zum Anhören", style = DaylightLabel, color = DaylightColors.Ivory.copy(alpha = 0.6f))
        }
        Row(horizontalArrangement = Arrangement.spacedBy(6.dp), modifier = Modifier.fillMaxWidth()) {
            words.forEachIndexed { k, _ ->
                Box(
                    Modifier.weight(1f).height(4.dp).clip(RoundedCornerShape(2.dp))
                        .background(if (k <= i) DaylightColors.Ivory.copy(alpha = 0.75f) else DaylightColors.Ivory.copy(alpha = 0.15f))
                )
            }
        }
        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            OutlinedButton(
                onClick = { index = i - 1 }, enabled = i > 0,
                modifier = Modifier.weight(1f).heightIn(min = 48.dp).testTag("vocab_prev")
            ) { Text("Zurück") }
            OutlinedButton(
                onClick = { index = i + 1 }, enabled = i < words.lastIndex,
                modifier = Modifier.weight(1.4f).heightIn(min = 48.dp).testTag("vocab_next")
            ) { Text("Nächstes Wort") }
        }
    }
}
