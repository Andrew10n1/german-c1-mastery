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
                .clickable { onSpeak(word.phrase) }
                .padding(vertical = 8.dp)
                .testTag("vocab_word_card"),
            verticalArrangement = Arrangement.spacedBy(14.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            WordScene(seed = word.phrase, modifier = Modifier.fillMaxWidth().height(230.dp))
            Text(
                word.phrase,
                style = TextStyle(fontFamily = InstrumentSerifFamily, fontSize = 32.sp, lineHeight = 38.sp, color = DaylightColors.Ivory, textAlign = androidx.compose.ui.text.style.TextAlign.Center)
            )
            if (word.gloss != null) {
                Text(
                    word.gloss,
                    maxLines = 1,
                    style = TextStyle(fontFamily = InterDaylightFamily, fontSize = 16.sp, color = DaylightColors.Ivory.copy(alpha = 0.7f), textAlign = androidx.compose.ui.text.style.TextAlign.Center)
                )
            }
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
            androidx.compose.material3.Button(
                onClick = { index = i + 1 }, enabled = i < words.lastIndex,
                colors = androidx.compose.material3.ButtonDefaults.buttonColors(containerColor = DaylightColors.Ember, contentColor = DaylightColors.Charcoal, disabledContainerColor = DaylightColors.Ember.copy(alpha = 0.25f), disabledContentColor = DaylightColors.Charcoal),
                modifier = Modifier.weight(1.4f).heightIn(min = 48.dp).testTag("vocab_next")
            ) { Text("Nächstes Wort") }
        }
    }
}

/**
 * Abstract drawn scene per word (Lane J, 3 Dec 2026 Berlin, Instinct): a sun disc on a horizon with
 * layered hills and a few stars, seeded by the word so each card looks different. Ember and ivory only.
 */
@Composable
private fun WordScene(seed: String, modifier: Modifier = Modifier) {
    val h = seed.hashCode()
    val sunX = 0.25f + ((h and 0xFF) / 255f) * 0.5f
    val sunY = 0.30f + (((h shr 8) and 0xFF) / 255f) * 0.18f
    val hill = 0.62f + (((h shr 16) and 0x3F) / 63f) * 0.12f
    val ember = DaylightColors.Ember
    val ivory = DaylightColors.Ivory
    androidx.compose.foundation.Canvas(modifier.testTag("word_scene")) {
        val w = size.width; val ht = size.height
        val sun = androidx.compose.ui.geometry.Offset(w * sunX, ht * sunY)
        drawCircle(ember.copy(alpha = 0.18f), radius = ht * 0.34f, center = sun)
        drawCircle(ember, radius = ht * 0.17f, center = sun)
        repeat(7) { i ->
            val sx = w * (((h shr (i + 3)) and 0x7F) / 127f)
            val sy = ht * (0.06f + (((h shr (i + 9)) and 0x3F) / 63f) * 0.3f)
            drawCircle(ivory.copy(alpha = 0.6f), radius = 2.dp.toPx(), center = androidx.compose.ui.geometry.Offset(sx, sy))
        }
        val far = androidx.compose.ui.graphics.Path().apply {
            moveTo(0f, ht * (hill - 0.04f)); quadraticBezierTo(w * 0.3f, ht * (hill - 0.2f), w * 0.6f, ht * (hill - 0.05f)); quadraticBezierTo(w * 0.85f, ht * (hill + 0.05f), w, ht * (hill - 0.08f)); lineTo(w, ht); lineTo(0f, ht); close()
        }
        drawPath(far, ivory.copy(alpha = 0.14f))
        val near = androidx.compose.ui.graphics.Path().apply {
            moveTo(0f, ht * (hill + 0.12f)); quadraticBezierTo(w * 0.35f, ht * (hill - 0.02f), w * 0.7f, ht * (hill + 0.14f)); quadraticBezierTo(w * 0.88f, ht * (hill + 0.2f), w, ht * (hill + 0.1f)); lineTo(w, ht); lineTo(0f, ht); close()
        }
        drawPath(near, ivory.copy(alpha = 0.3f))
        drawLine(ivory.copy(alpha = 0.5f), androidx.compose.ui.geometry.Offset(0f, ht - 1.dp.toPx()), androidx.compose.ui.geometry.Offset(w, ht - 1.dp.toPx()), strokeWidth = 1.dp.toPx())
    }
}
