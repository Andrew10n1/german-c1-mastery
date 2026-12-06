package com.example.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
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
import com.example.ui.ds.InstrumentSerifFamily
import com.example.ui.ds.InterDaylightFamily

/** One word or phrase for the vocabulary stage. [gloss] is the short meaning, [source] where it came from.
 * [cardId] is the real curriculum SRS card id when the phrase IS a card (6 Dec 2026, worker 3):
 * null keeps the word browse/self-check only — the host forwards no rating it cannot ground. */
data class VocabWord(val phrase: String, val gloss: String?, val source: String, val cardId: String? = null)

/** Splits an engine expression "phrase – meaning" into a card. */
fun vocabWordFrom(expression: String, source: String): VocabWord {
    val phrase = expression.substringBefore(" – ").trim()
    val gloss = expression.substringAfter(" – ", "").trim().ifEmpty { null }
    return VocabWord(phrase, gloss, source)
}

/**
 * Vocabulary as recall, not browse (6 Dec 2026, worker 2; owner directive: interaction-first).
 * The phrase is the prompt; the gloss stays hidden until "Bedeutung zeigen"; only then does
 * the learner self-rate (Nochmal / Gewusst — the 1/3 scale VisualMemoryCard feeds the SRS
 * with). Zurück / Nächstes Wort stay pure navigation = Viewed only; a word counts as
 * practised only after a rating, reported through [onRate] for the host's SRS. One word at
 * a time, the word itself is the visual — the drawn sun-and-hills scene is retired
 * (no discs, no decorative scenes).
 */
@Composable
fun VocabWordCards(
    words: List<VocabWord>,
    onSpeak: (String) -> Unit,
    modifier: Modifier = Modifier,
    /** Self-rating after reveal: (word, rating), 1 = Nochmal, 3 = Gewusst. Null = browse only. */
    onRate: ((VocabWord, Int) -> Unit)? = null
) {
    if (words.isEmpty()) return
    var index by rememberSaveable(words.size) { mutableIntStateOf(0) }
    val i = index.coerceIn(0, words.lastIndex)
    val word = words[i]
    // Reveal resets with the word; a rated word re-opened via Zurück asks again.
    var revealed by rememberSaveable(words.size, i) { mutableStateOf(false) }
    // Rated this run, for the dashes; the durable record is the host's, via onRate.
    val rated = remember(words.size) { mutableStateListOf<Int>() }
    fun rate(rating: Int) {
        if (i !in rated) rated += i
        onRate?.invoke(word, rating)
        if (i < words.lastIndex) index = i + 1
    }
    Column(modifier.fillMaxWidth().testTag("vocab_word_cards"), verticalArrangement = Arrangement.spacedBy(12.dp)) {
        Column(
            Modifier
                .fillMaxWidth()
                .padding(vertical = 8.dp)
                .testTag("vocab_word_card"),
            verticalArrangement = Arrangement.spacedBy(14.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            // 6 Dec 2026 (worker 2, owner direction): the drawn sun-and-hills scene is
            // retired (no discs, no decorative scenes) — the word itself is the visual.
            // rc-7 fix (worker 3): the speak-tap target is the phrase alone. When the
            // whole card Column was clickable, its merged semantics swallowed the gloss
            // node (exists but never displayed) and a tap on the gloss fired TTS.
            Text(
                word.phrase,
                modifier = Modifier.clickable { onSpeak(word.phrase) },
                style = TextStyle(fontFamily = InstrumentSerifFamily, fontSize = 34.sp, lineHeight = 40.sp, color = DaylightColors.Ivory, textAlign = androidx.compose.ui.text.style.TextAlign.Center)
            )
            if (!revealed && word.gloss != null) {
                com.example.ui.ds.AppButton(
                    text = "Bedeutung zeigen",
                    onClick = { revealed = true },
                    style = com.example.ui.ds.AppButtonStyle.Secondary,
                    fullWidth = false,
                    tag = "vocab_reveal"
                )
            } else {
                if (word.gloss != null) {
                    Text(
                        word.gloss,
                        maxLines = 2,
                        style = TextStyle(fontFamily = InterDaylightFamily, fontSize = 16.sp, color = DaylightColors.Ivory.copy(alpha = 0.7f), textAlign = androidx.compose.ui.text.style.TextAlign.Center),
                        modifier = Modifier.testTag("vocab_gloss")
                    )
                }
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    com.example.ui.ds.AppButton(
                        text = "Nochmal",
                        onClick = { rate(1) },
                        style = com.example.ui.ds.AppButtonStyle.Secondary,
                        fullWidth = false,
                        tag = "vocab_rate_again"
                    )
                    com.example.ui.ds.AppButton(
                        text = "Gewusst",
                        onClick = { rate(3) },
                        style = com.example.ui.ds.AppButtonStyle.Primary,
                        fullWidth = false,
                        tag = "vocab_rate_known"
                    )
                }
            }
        }
        Row(horizontalArrangement = Arrangement.spacedBy(6.dp), modifier = Modifier.fillMaxWidth()) {
            words.forEachIndexed { k, _ ->
                Box(
                    Modifier.weight(1f).height(4.dp).clip(RoundedCornerShape(2.dp))
                        .background(
                            when {
                                k in rated -> DaylightColors.Ivory.copy(alpha = 0.9f)
                                k <= i -> DaylightColors.Ivory.copy(alpha = 0.45f)
                                else -> DaylightColors.Ivory.copy(alpha = 0.15f)
                            }
                        )
                )
            }
        }
        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            com.example.ui.ds.ImmersiveButton(
                text = "Zurück", onClick = { if (i > 0) index = i - 1 },
                tag = "vocab_prev", primary = false,
                modifier = Modifier.weight(1f)
            )
            com.example.ui.ds.ImmersiveButton(
                text = "Nächstes Wort", onClick = { if (i < words.lastIndex) index = i + 1 },
                tag = "vocab_next", modifier = Modifier.weight(1.4f)
            )
        }
    }
}
