package com.example.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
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
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.ui.ds.AppButton
import com.example.ui.ds.AppButtonStyle
import com.example.ui.ds.DaylightColors
import com.example.ui.ds.Immersive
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
 * (no discs, no decorative scenes). A rating is a local choice, not a schedule receipt.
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
    var index by rememberSaveable(words) { mutableIntStateOf(0) }
    val i = index.coerceIn(0, words.lastIndex)
    val word = words[i]
    val gloss = word.gloss?.takeIf(String::isNotBlank)
    // Reopening another word asks again, but extra taps on the same reveal aren't a new answer.
    var revealed by rememberSaveable(words, i) { mutableStateOf(false) }
    var submitted by rememberSaveable(words, i) { mutableStateOf<Int?>(null) }
    val rated = remember(words) { mutableStateListOf<Int>() }
    fun rate(rating: Int) {
        if (index != i || !revealed || gloss == null || submitted != null) return
        submitted = rating
        if (i !in rated) rated += i
        onRate?.invoke(word, rating)
        if (i < words.lastIndex) index = i + 1
    }
    BoxWithConstraints(modifier.fillMaxWidth().testTag("vocab_word_cards")) {
        val stacked = maxWidth < 300.dp || LocalDensity.current.fontScale > 1.25f
        Column(Modifier.fillMaxWidth(), verticalArrangement = Arrangement.spacedBy(12.dp)) {
            Text("Wort ${i + 1} von ${words.size}", color = DaylightColors.Ivory, modifier = Modifier.testTag("vocab_word_progress"))
            Row(Modifier.fillMaxWidth().clearAndSetSemantics { }, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                words.forEachIndexed { k, _ ->
                    Box(Modifier.weight(1f).height(4.dp).clip(RoundedCornerShape(2.dp)).background(
                        when {
                            k in rated -> DaylightColors.Ivory.copy(alpha = .90f)
                            k <= i -> DaylightColors.Ivory.copy(alpha = .45f)
                            else -> DaylightColors.Ivory.copy(alpha = .15f)
                        }
                    ))
                }
            }
            Column(Modifier.fillMaxWidth().clip(RoundedCornerShape(14.dp))
                .background(Brush.verticalGradient(listOf(Immersive.Violet.copy(alpha = .16f), Immersive.Surface2)))
                .padding(horizontal = 14.dp, vertical = 16.dp).testTag("vocab_word_card"),
                verticalArrangement = Arrangement.spacedBy(13.dp), horizontalAlignment = Alignment.CenterHorizontally) {
                Text(word.phrase,
                    modifier = Modifier.heightIn(min = 48.dp).clickable(role = Role.Button, onClickLabel = "Wort anhören") { onSpeak(word.phrase) },
                    style = TextStyle(fontFamily = InstrumentSerifFamily, fontSize = 34.sp, lineHeight = 40.sp,
                        color = DaylightColors.Ivory, textAlign = androidx.compose.ui.text.style.TextAlign.Center))
                if (word.source.isNotBlank()) Text(word.source,
                    style = TextStyle(fontFamily = InterDaylightFamily, fontSize = 13.sp, color = DaylightColors.Ivory.copy(alpha = .75f),
                        textAlign = androidx.compose.ui.text.style.TextAlign.Center), modifier = Modifier.testTag("vocab_word_source"))
                when {
                    gloss == null -> Text("Keine Bedeutung hinterlegt.", color = DaylightColors.Ivory,
                        modifier = Modifier.testTag("vocab_word_no_gloss"))
                    !revealed -> AppButton("Bedeutung zeigen", { revealed = true }, style = AppButtonStyle.Secondary,
                        fullWidth = false, tag = "vocab_reveal")
                    else -> {
                        Text(gloss, style = TextStyle(fontFamily = InterDaylightFamily, fontSize = 16.sp,
                            color = DaylightColors.Ivory, textAlign = androidx.compose.ui.text.style.TextAlign.Center),
                            modifier = Modifier.testTag("vocab_gloss"))
                        val rating = submitted
                        if (rating != null) Text(if (rating == 3) "Selbsteinschätzung: Gewusst" else "Selbsteinschätzung: Nochmal",
                            color = DaylightColors.Ivory, modifier = Modifier.testTag("vocab_word_self_rating"))
                        else {
                            val again: @Composable (Modifier) -> Unit = { m -> AppButton("Nochmal", { rate(1) },
                                modifier = m, style = AppButtonStyle.Secondary, tag = "vocab_rate_again") }
                            val known: @Composable (Modifier) -> Unit = { m -> AppButton("Gewusst", { rate(3) },
                                modifier = m, tag = "vocab_rate_known") }
                            if (stacked) Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                                again(Modifier); known(Modifier)
                            } else Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                again(Modifier.weight(1f)); known(Modifier.weight(1f))
                            }
                        }
                    }
                }
            }
            val prev: @Composable (Modifier) -> Unit = { m -> AppButton("Zurück", { if (index == i && i > 0) index = i - 1 },
                modifier = m, style = AppButtonStyle.Secondary, enabled = i > 0, tag = "vocab_prev") }
            val next: @Composable (Modifier) -> Unit = { m -> AppButton("Nächstes Wort", {
                if (index == i && i < words.lastIndex) index = i + 1
            }, modifier = m, style = AppButtonStyle.Secondary, enabled = i < words.lastIndex, tag = "vocab_next") }
            if (stacked) Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                prev(Modifier); next(Modifier)
            } else Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                prev(Modifier.weight(1f)); next(Modifier.weight(1.4f))
            }
        }
    }
}
