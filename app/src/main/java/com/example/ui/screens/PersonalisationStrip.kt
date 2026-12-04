package com.example.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.compositionLocalOf
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.domain.model.ContextTrack
import com.example.ui.ds.DaylightLabel
import com.example.ui.ds.Immersive
import com.example.ui.ds.SkillAccent
import com.example.ui.ds.daylightSerif

/**
 * Heute: the active field mix as a designed block (4 Dec 2026, worker 3; UNCOMPILED). The mix label
 * arrives as "Name 50 · Name 50"; each part becomes a row with its name and a bar whose length is the
 * weight (0 to 100). A part without a trailing number gets a full-weight name row and no bar, so no
 * number is ever invented. Test tag unchanged (heute_personalisation_strip).
 */
@Composable
fun PersonalisationStrip(mixLabel: String, modifier: Modifier = Modifier) {
    if (mixLabel.isBlank()) return
    val accents = listOf(SkillAccent.Schreiben, SkillAccent.Hoeren, SkillAccent.Lesen, SkillAccent.Sprechen)
    val parts = mixLabel.split("\u00b7").map { it.trim() }.filter { it.isNotEmpty() }.map { part ->
        val weight = part.substringAfterLast(' ', "").toIntOrNull()
        val name = if (weight != null) part.substringBeforeLast(' ').trim() else part
        name to weight
    }
    Column(
        modifier = modifier.fillMaxWidth().padding(vertical = 8.dp)
            .clip(RoundedCornerShape(26.dp))
            .background(Brush.verticalGradient(listOf(Color.White.copy(alpha = 0.10f), Color.White.copy(alpha = 0.05f))))
            .padding(horizontal = 22.dp, vertical = 26.dp)
            .testTag("heute_personalisation_strip"),
        verticalArrangement = Arrangement.spacedBy(18.dp)
    ) {
        Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
            Text("DEIN MIX", style = DaylightLabel, color = Color.White.copy(alpha = 0.85f))
            Text("Deine Felder", style = daylightSerif(26.sp).copy(fontWeight = FontWeight.Bold), color = Color.White)
            Text(
                "Gewichtung deiner Felder",
                style = daylightSerif(15.sp, italic = true),
                color = Color.White.copy(alpha = 0.78f)
            )
        }
        parts.forEachIndexed { i, (name, weight) ->
            val acc = accents[i % accents.size]
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Text(
                        name,
                        style = daylightSerif(22.sp).copy(fontWeight = FontWeight.Bold),
                        color = Color.White,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier.weight(1f)
                    )
                    if (weight != null) {
                        Text("$weight", style = DaylightLabel, color = acc.glow)
                    }
                }
                if (weight != null) {
                    Box(Modifier.fillMaxWidth().height(8.dp).clip(RoundedCornerShape(4.dp)).background(Color.White.copy(alpha = 0.12f))) {
                        Box(
                            Modifier.fillMaxWidth(weight.coerceIn(0, 100) / 100f).fillMaxHeight()
                                .background(Brush.horizontalGradient(listOf(acc.bright, acc.glow)))
                        )
                    }
                }
            }
        }
    }
}

/** Context track of the user's leading Fachgebiet; Entdecken missions read it instead of GENERAL. */
val LocalFieldContextTrack = compositionLocalOf { ContextTrack.GENERAL }
