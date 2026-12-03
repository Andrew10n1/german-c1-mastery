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
