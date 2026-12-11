package com.example.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.automirrored.rounded.ArrowForward
import androidx.compose.material3.FilledIconButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButtonDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.R
import com.example.domain.engine.DailySessionBeat
import com.example.domain.engine.MasterControlState
import com.example.ui.ds.AppButton
import com.example.ui.ds.AppButtonStyle
import com.example.ui.ds.DaylightLabel
import com.example.ui.ds.DaylightPhoto
import com.example.ui.ds.Immersive
import com.example.ui.ds.daylightSerif

/** A fresh session opens on one lesson sentence and one action, with the full itinerary on demand. */
@Composable
fun SessionCover(
    beat: DailySessionBeat,
    controlState: MasterControlState,
    heroSentence: String,
    totalBeats: Int,
    etaMinutes: Int,
    onBegin: () -> Unit,
    onExit: () -> Unit,
    modifier: Modifier = Modifier,
    stepTitles: List<String> = emptyList()
) {
    val why = beat.sessionObjectiveDe?.takeIf(String::isNotBlank)
        ?: beat.controllerReason.takeIf(String::isNotBlank)
        ?: controlState.dominantErrorArchetype?.labelDe?.let { "Wichtigste Korrektur: $it" }
    val title = heroSentence.ifBlank { SessionStepTitles.display(beat.beatType, beat.title) }
    val steps = stepTitles.filter(String::isNotBlank)
    val count = totalBeats.coerceAtLeast(1)
    val art = routeSkillPhoto(beat.beatType) ?: R.drawable.photo_heute_stuttgart
    var showPlan by rememberSaveable(beat.id) { mutableStateOf(false) }
    val ink = Color.White
    val softer = ink.copy(alpha = 0.74f)
    val canvas = Immersive.Base

    BoxWithConstraints(modifier.fillMaxSize().background(canvas).testTag("session_cover")) {
        val compact = maxWidth < 360.dp || maxHeight < 630.dp
        val cap = (maxHeight * 0.44f).coerceIn(if (compact) 145.dp else 210.dp, if (compact) 240.dp else 440.dp)
        Column(Modifier.fillMaxSize()) {
            Box(Modifier.weight(1f).fillMaxWidth()) {
                Column(Modifier.fillMaxSize().verticalScroll(rememberScrollState()), horizontalAlignment = Alignment.CenterHorizontally) {
                    Box(Modifier.fillMaxWidth().height(cap).testTag("session_cover_art")) {
                        // Existing city/architecture art is a masthead, not a claim about the topic source.
                        DaylightPhoto(
                            imageRes = art,
                            wash = listOf(0f to canvas.copy(alpha = 0.32f), 1f to Color.Transparent),
                            scrim = listOf(0f to canvas.copy(alpha = 0.32f), 0.62f to Color.Transparent, 1f to canvas),
                            modifier = Modifier.matchParentSize()
                        )
                        Column(
                            Modifier.align(Alignment.TopCenter).widthIn(max = 620.dp).fillMaxWidth().padding(horizontal = 20.dp, vertical = 8.dp)
                        ) {
                            FilledIconButton(
                                onClick = onExit,
                                modifier = Modifier.size(48.dp).testTag("session_cover_exit"),
                                colors = IconButtonDefaults.filledIconButtonColors(containerColor = canvas.copy(alpha = 0.78f), contentColor = ink)
                            ) { Icon(Icons.AutoMirrored.Rounded.ArrowBack, contentDescription = "Zurück") }
                        }
                        Text("DEINE SITZUNG", style = DaylightLabel, color = ink,
                            modifier = Modifier.align(Alignment.BottomCenter).widthIn(max = 620.dp).fillMaxWidth().padding(horizontal = 24.dp, vertical = 12.dp))
                    }
                    Column(
                        Modifier.widthIn(max = 620.dp).fillMaxWidth().padding(horizontal = 24.dp, vertical = 8.dp),
                        verticalArrangement = Arrangement.spacedBy(14.dp)
                    ) {
                        Text(title, style = daylightSerif(if (compact) 28.sp else 34.sp, lineHeightEm = 1.12f),
                            color = ink, modifier = Modifier.testTag("session_cover_hero"))
                        Row(Modifier.fillMaxWidth().testTag("session_cover_meta"), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                            Text("Ca. $etaMinutes Min. · $count ${if (count == 1) "Schritt" else "Schritte"}", color = softer, style = DaylightLabel)
                        }
                        if (why != null || steps.isNotEmpty()) {
                            AppButton(if (showPlan) "Plan ausblenden" else "Dein Plan", { showPlan = !showPlan },
                                style = AppButtonStyle.Tertiary, fullWidth = false, tag = "session_cover_plan_toggle")
                        }
                        if (showPlan) {
                            why?.let { Text(it, style = MaterialTheme.typography.bodyMedium, color = softer, modifier = Modifier.testTag("session_cover_why")) }
                            steps.forEachIndexed { index, step ->
                                Row(horizontalArrangement = Arrangement.spacedBy(12.dp), modifier = Modifier.heightIn(min = 32.dp)) {
                                    Text((index + 1).toString().padStart(2, '0'), style = DaylightLabel.copy(fontWeight = FontWeight.Bold), color = softer)
                                    Text(step, style = MaterialTheme.typography.bodyMedium, color = ink, modifier = Modifier.testTag("session_cover_step_$index"))
                                }
                            }
                        }
                    }
                }
            }
            Column(Modifier.fillMaxWidth().background(canvas), horizontalAlignment = Alignment.CenterHorizontally) {
                HorizontalDivider(color = ink.copy(alpha = 0.12f))
                AppButton("Beginnen", onBegin,
                    modifier = Modifier.widthIn(max = 620.dp).fillMaxWidth().padding(horizontal = 24.dp, vertical = 12.dp),
                    trailingIcon = Icons.AutoMirrored.Rounded.ArrowForward, tag = "session_cover_begin")
            }
        }
    }
}
