package com.example.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.ui.ds.DaylightLabel
import com.example.ui.ds.InterDaylightFamily
import com.example.ui.ds.PaletteB
import com.example.ui.ds.daylightSerif

/** One scene for the day, picked from the field bank for the learner's mix (3 Dec 2026, Instinct, lane M). */
data class HeuteScene(val fieldLabel: String, val title: String, val topics: List<String>) {
    companion object {
        fun from(item: com.example.data.curriculum.FieldBankItem): HeuteScene {
            val field = item.fieldId?.let { com.example.data.resource.Fachgebiet.byId(it)?.shortDe }.orEmpty()
            val topics = item.tags.filter { com.example.data.resource.Fachgebiet.byId(it) == null }
            return HeuteScene(field, item.json.optString("title"), topics)
        }
    }
}

/**
 * Heute "Szene des Tages": same filled elevated panel language as [HeuteFocusPanel]
 * (no border, no card in card): violet kicker, serif headline with the whole scene title
 * (wraps, never cut), field and topic chips in a wrapping row. PaletteB tokens only.
 */
@OptIn(ExperimentalLayoutApi::class)
@Composable
fun HeuteScenePanel(scene: HeuteScene?, modifier: Modifier = Modifier) {
    if (scene == null || scene.title.isBlank()) return
    val b = PaletteB
    val chips = (listOf(scene.fieldLabel) + scene.topics).filter { it.isNotBlank() }.distinct().take(3)
    Column(
        modifier = modifier
            .padding(top = 12.dp)
            .fillMaxWidth()
            .clip(RoundedCornerShape(20.dp))
            .background(b.ElevatedSurface)
            .drawBehind {
                drawCircle(
                    brush = Brush.radialGradient(
                        listOf(b.GlowLavender.copy(alpha = 0.14f), Color.Transparent),
                        center = Offset(size.width, 0f), radius = size.minDimension
                    ),
                    center = Offset(size.width, 0f), radius = size.minDimension
                )
            }
            .padding(20.dp)
            .testTag("heute_scene_of_day"),
        verticalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        Text("SZENE DES TAGES", style = DaylightLabel, color = b.AccentVioletLight)
        Text(scene.title, style = daylightSerif(24.sp), color = b.TextPrimary)
        if (chips.isNotEmpty()) {
            FlowRow(
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                chips.forEach { chip ->
                    Text(
                        chip,
                        fontFamily = InterDaylightFamily,
                        fontWeight = FontWeight.SemiBold,
                        fontSize = 13.sp,
                        color = b.AccentVioletLight,
                        modifier = Modifier.clip(CircleShape).background(b.CardSurface)
                            .padding(horizontal = 14.dp, vertical = 8.dp)
                    )
                }
            }
        }
    }
}

/** Persona chips for Sprechen: a wrapping row so no chip is cut off (3 Dec 2026, Instinct, lane M). */
@OptIn(ExperimentalLayoutApi::class)
@Composable
fun PersonaChipFlow(modifier: Modifier = Modifier, content: @Composable () -> Unit) {
    FlowRow(
        modifier = modifier.fillMaxWidth().testTag("live_persona_flow"),
        horizontalArrangement = Arrangement.spacedBy(8.dp),
        verticalArrangement = Arrangement.spacedBy(8.dp)
    ) { content() }
}
