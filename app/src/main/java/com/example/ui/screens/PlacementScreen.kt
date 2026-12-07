package com.example.ui.screens

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.domain.engine.PlacementEngine
import com.example.ui.MainViewModel
import com.example.ui.ds.BigScore
import com.example.ui.ds.DaylightLabel
import com.example.ui.ds.DaylightRadar
import com.example.ui.ds.DsButton
import com.example.ui.ds.DsButtonTone
import com.example.ui.ds.DsSkeletonLines
import com.example.ui.ds.GlassState
import com.example.ui.ds.GlassTile
import com.example.ui.ds.HeroDecor
import com.example.ui.ds.Immersive
import com.example.ui.ds.ImmersiveBackdrop
import com.example.ui.ds.ImmersiveButton
import com.example.ui.ds.SceneKind
import com.example.ui.ds.SkillAccent
import com.example.ui.ds.SkillScene
import com.example.ui.ds.daylightSerif
import com.example.ui.theme.VibePalette

/**
 * Sonare placement, rebuilt on the Immersive system (4 Dec 2026, Instinct, redesign worker 1;
 * UNCOMPILED until CI). Signature scene: the compass — the placement shows where you start, not a
 * grade. One question per screen on the Pruefung backdrop, big glass answer tiles, a score ring and
 * the six-pillar radar on the result. It remains an orientation signal for the six assessed grammar
 * pillars only; answers still flow through PlacementEngine and the existing diagnostic model. All
 * previous test tags and texts are kept.
 */
@Composable
internal fun PlacementResultScreen(
    r: PlacementEngine.PlacementResult,
    palette: VibePalette,
    onFinished: () -> Unit
) {
    val ac = SkillAccent.Schreiben // violet: Pruefung indigo read as flat navy in renders
    Column(
        Modifier.fillMaxSize().statusBarsPadding().verticalScroll(rememberScrollState()).padding(horizontal = 22.dp, vertical = 20.dp),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Spacer(Modifier.height(18.dp))
        Text("GRAMMATIK · ORIENTIERUNGSINDEX", style = DaylightLabel, color = ac.glow)
        Spacer(Modifier.height(20.dp))
        BigScore(r.overallGrammarMastery.toInt(), 100, ac, "placement_score")
        Spacer(Modifier.height(16.dp))
        Text(
            if (r.calibrated) {
                "Orientierung, keine Note und keine GER-Einstufung."
            } else {
                "Vorläufig. Je Grammatikbereich fehlen noch mindestens zwei Antworten."
            },
            style = DaylightLabel.copy(letterSpacing = 0.sp, fontWeight = FontWeight.Normal, fontSize = 15.sp, lineHeight = 21.sp),
            color = Color.White.copy(alpha = 0.8f),
            textAlign = TextAlign.Center
        )
        Spacer(Modifier.height(28.dp))
        Text("SECHS GRAMMATIKBEREICHE", style = DaylightLabel, color = Color.White.copy(alpha = 0.7f), modifier = Modifier.fillMaxWidth())
        Spacer(Modifier.height(8.dp))
        DaylightRadar(
            values = r.placedPillars.sortedBy { it.masteryScore }.map { it.masteryScore / 100f },
            accent = ac.glow
        )
        Spacer(Modifier.height(10.dp))
        r.placedPillars.sortedBy { it.masteryScore }.forEachIndexed { index, pillar ->
            Column(Modifier.fillMaxWidth().padding(vertical = 7.dp)) {
                Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                    Text(
                        pillar.pillar.titleDe,
                        modifier = Modifier.weight(1f),
                        style = DaylightLabel.copy(letterSpacing = 0.sp, fontWeight = FontWeight.Normal, fontSize = 15.sp, lineHeight = 22.sp),
                        color = Color.White
                    )
                    Text(
                        "${pillar.masteryScore.toInt()} / 100",
                        style = DaylightLabel.copy(letterSpacing = 0.sp, fontWeight = FontWeight.SemiBold, fontSize = 14.sp),
                        color = Color.White.copy(alpha = 0.75f)
                    )
                }
                Spacer(Modifier.height(6.dp))
                Box(Modifier.fillMaxWidth().height(5.dp).clip(RoundedCornerShape(3.dp)).background(Color.White.copy(alpha = 0.14f))) {
                    Box(
                        Modifier.fillMaxWidth((pillar.masteryScore / 100f).coerceIn(0f, 1f)).fillMaxHeight()
                            .background(if (index == 0) Brush.horizontalGradient(listOf(ac.bright, ac.glow)) else Brush.horizontalGradient(listOf(ac.glow, Color.White)))
                    )
                }
            }
        }
        Spacer(Modifier.height(16.dp))
        Text(
            "Nicht bewertet: Hören, Lesen, Schreiben, Sprechen.",
            style = DaylightLabel.copy(letterSpacing = 0.sp, fontWeight = FontWeight.Normal, fontSize = 15.sp, lineHeight = 22.sp),
            color = Color.White.copy(alpha = 0.75f),
            modifier = Modifier.fillMaxWidth()
        )
        Spacer(Modifier.height(18.dp))
        ImmersiveButton("Weiter zu Heute", onFinished, "placement_continue", accent = ac)
        Spacer(Modifier.height(28.dp))
    }
}

@Composable
private fun PlacementLoadingScreen() {
    Column(Modifier.fillMaxSize().statusBarsPadding().padding(horizontal = 22.dp, vertical = 20.dp)) {
        Spacer(Modifier.height(24.dp))
        Text("SONARE · EINSTUFUNG", style = DaylightLabel, color = SkillAccent.Pruefung.glow)
        Spacer(Modifier.height(10.dp))
        Text("Dein Ausgangspunkt.", style = daylightSerif(30.sp).copy(fontWeight = FontWeight.Bold), color = Color.White)
        Spacer(Modifier.height(20.dp))
        DsSkeletonLines(Modifier.fillMaxWidth(0.7f), lineCount = 4)
    }
}

@Composable
private fun PlacementStaleScreen(onRestart: () -> Unit) {
    val ac = SkillAccent.Schreiben // violet: Pruefung indigo read as flat navy in renders
    Column(Modifier.fillMaxSize().statusBarsPadding().padding(horizontal = 22.dp, vertical = 20.dp)) {
        Spacer(Modifier.height(24.dp))
        Text("EINSTUFUNG", style = DaylightLabel, color = ac.glow)
        Spacer(Modifier.height(10.dp))
        Text("Die Aufgaben haben sich geändert.", style = daylightSerif(30.sp).copy(fontWeight = FontWeight.Bold), color = Color.White)
        Spacer(Modifier.height(10.dp))
        Text(
            "Die Aufgabenfolge hat sich geändert. Starte die Einstufung neu.",
            style = DaylightLabel.copy(letterSpacing = 0.sp, fontWeight = FontWeight.Normal, fontSize = 15.sp, lineHeight = 22.sp),
            color = Color.White.copy(alpha = 0.8f)
        )
        Spacer(Modifier.height(22.dp))
        ImmersiveButton("Von vorn beginnen", onRestart, "placement_restart", accent = ac)
    }
}

@Composable
private fun PlacementQuestionContent(
    item: PlacementEngine.PlacementItem,
    itemCount: Int,
    index: Int,
    progress: Float,
    chosenOption: Int?,
    onPrevious: (() -> Unit)?,
    onLater: () -> Unit,
    onOptionChosen: (Int) -> Unit
) {
    val ac = SkillAccent.Schreiben // violet: Pruefung indigo read as flat navy in renders
    Column(Modifier.fillMaxSize().statusBarsPadding().verticalScroll(rememberScrollState()).padding(horizontal = 22.dp, vertical = 20.dp)) {
        // Exit and undo (7 Dec 2026, UX audit P1-9): one tap used to advance irreversibly and the
        // screen had no way out. Zurück reopens the previous question (its answer can be changed),
        // Später leaves without scoring; the answers given so far stay saved with the screen state.
        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
            if (onPrevious != null) {
                DsButton("Vorherige Frage", onPrevious, tone = DsButtonTone.Text, tag = "placement_previous")
            } else {
                Spacer(Modifier.height(1.dp))
            }
            DsButton("Später", onLater, tone = DsButtonTone.Text, tag = "placement_later")
        }
        Spacer(Modifier.height(6.dp))
        Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
            Column(Modifier.weight(1f)) {
                Text("SONARE · EINSTUFUNG", style = DaylightLabel, color = ac.glow)
                Spacer(Modifier.height(4.dp))
                Text(
                    "Aufgabe ${index + 1} von $itemCount",
                    style = DaylightLabel.copy(letterSpacing = 0.sp, fontWeight = FontWeight.Normal, fontSize = 14.sp),
                    color = Color.White.copy(alpha = 0.75f)
                )
            }
            Text(
                "${(progress * 100).toInt()} %",
                style = daylightSerif(24.sp).copy(fontWeight = FontWeight.Bold),
                color = Color.White
            )
        }
        Spacer(Modifier.height(14.dp))
        Box(Modifier.fillMaxWidth().height(7.dp).clip(RoundedCornerShape(4.dp)).background(Color.White.copy(alpha = 0.14f)).testTag("placement_progress")) {
            Box(Modifier.fillMaxWidth(progress).fillMaxHeight().background(Brush.horizontalGradient(listOf(ac.glow, Color.White))))
        }
        Spacer(Modifier.height(22.dp))
        SkillScene(SceneKind.Kompass, ac, Modifier.fillMaxWidth().height(120.dp))
        Spacer(Modifier.height(18.dp))
        Text(
            item.pillar.name.lowercase().replaceFirstChar { it.uppercase() },
            style = DaylightLabel,
            color = Color.White.copy(alpha = 0.7f)
        )
        Spacer(Modifier.height(8.dp))
        Text(
            item.promptDe,
            modifier = Modifier.testTag("placement_prompt"),
            style = daylightSerif(28.sp).copy(fontWeight = FontWeight.Bold, lineHeight = 34.sp),
            color = Color.White
        )
        Spacer(Modifier.height(22.dp))
        Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
            item.options.forEachIndexed { optionIndex, option ->
                GlassTile(
                    ('A'.code + optionIndex).toChar().toString(), option,
                    if (chosenOption == optionIndex) GlassState.Selected else GlassState.Idle,
                    ac, { onOptionChosen(optionIndex) }, "placement_option_$optionIndex"
                )
            }
        }
        Spacer(Modifier.height(18.dp))
        Text(
            "Sechs Grammatikbereiche, keine produktiven Fertigkeiten.",
            style = DaylightLabel.copy(letterSpacing = 0.sp, fontWeight = FontWeight.Normal, fontSize = 14.sp),
            color = Color.White.copy(alpha = 0.7f)
        )
        Spacer(Modifier.height(24.dp))
    }
}

@Composable
fun PlacementScreen(
    viewModel: MainViewModel,
    onFinished: () -> Unit,
    /** "Später": leave without finishing; defaults to [onFinished] (back to Heute). */
    onLater: () -> Unit = onFinished
) {
    val items by viewModel.placementItems.collectAsStateWithLifecycle()
    val result by viewModel.placementResult.collectAsStateWithLifecycle()
    val ac = SkillAccent.Schreiben // violet: Pruefung indigo read as flat navy in renders

    Box(Modifier.fillMaxSize().testTag("placement")) {
        ImmersiveBackdrop(ac, decor = HeroDecor.Dots) {
            val r = result
            when {
                r != null -> PlacementResultScreen(r = r, palette = com.example.ui.theme.LocalVibePalette.current, onFinished = onFinished)
                items.isEmpty() -> PlacementLoadingScreen()
                else -> {
                    // Index and answers survive process death. Answers are rebuilt from the
                    // current item bank at submission time, preserving its pillar and tier data.
                    var index by rememberSaveable { mutableStateOf(0) }
                    var chosenOptions by rememberSaveable { mutableStateOf(mapOf<String, Int>()) }
                    val item = items.getOrNull(index)
                    if (item == null) {
                        PlacementStaleScreen(
                            onRestart = {
                                chosenOptions = emptyMap()
                                index = 0
                            }
                        )
                    } else {
                        // Progress is answered/total, so question 1 reads 0 % rather than ~7 %.
                        val progress = placementProgress(items.count { chosenOptions.containsKey(it.id) }, items.size)
                        // Hardware Back steps to the previous question first, then leaves.
                        BackHandler { if (index > 0) index -= 1 else onLater() }
                        PlacementQuestionContent(
                            item = item,
                            itemCount = items.size,
                            index = index,
                            progress = progress,
                            chosenOption = chosenOptions[item.id],
                            onPrevious = if (index > 0) ({ index -= 1 }) else null,
                            onLater = onLater,
                            onOptionChosen = { optionIndex ->
                                val updated = chosenOptions + (item.id to optionIndex)
                                chosenOptions = updated
                                if (index + 1 < items.size) {
                                    index += 1
                                } else {
                                    viewModel.submitPlacement(
                                        items.mapNotNull { entry ->
                                            updated[entry.id]?.let { chosen ->
                                                PlacementEngine.PlacementAnswer(
                                                    itemId = entry.id,
                                                    pillar = entry.pillar,
                                                    difficultyTier = entry.difficultyTier,
                                                    correct = chosen == entry.correctIndex
                                                )
                                            }
                                        }
                                    )
                                }
                            }
                        )
                    }
                }
            }
        }
    }
}

/** Share of questions answered (0..1). Scoring is unchanged; this only drives the progress bar. */
internal fun placementProgress(answered: Int, total: Int): Float =
    if (total <= 0) 0f else (answered.toFloat() / total).coerceIn(0f, 1f)
