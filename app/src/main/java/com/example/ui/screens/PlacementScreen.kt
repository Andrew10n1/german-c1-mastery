package com.example.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.domain.engine.PlacementEngine
import com.example.ui.MainViewModel
import com.example.ui.ds.DsGlowButton
import com.example.ui.ds.DsKickerStyle
import com.example.ui.ds.DsSkeletonLines
import com.example.ui.ds.DsSpace
import com.example.ui.theme.LocalVibePalette
import com.example.ui.theme.SpectralReadingFamily
import com.example.ui.theme.VibePalette

/**
 * Sonare placement: a short editorial assessment, not a generic quiz form.
 * It remains an orientation signal for the six assessed grammar pillars only.
 * Answers still flow through PlacementEngine and the existing diagnostic model.
 */
@Composable
private fun PlacementResultScreen(
    r: PlacementEngine.PlacementResult,
    palette: VibePalette,
    onFinished: () -> Unit
) {
        DaylightProfilePage(topPadding = DsSpace.lg) {
            Column(verticalArrangement = Arrangement.spacedBy(DsSpace.md)) {
                Text("DEIN STARTPUNKT", style = DsKickerStyle, color = palette.primaryAccent)
                Text(
                    "Ab hier wird dein Weg persönlicher.",
                    style = MaterialTheme.typography.displaySmall.copy(
                        fontFamily = SpectralReadingFamily,
                        fontWeight = FontWeight.Medium
                    ),
                    color = palette.textPrimary
                )
                Text(
                    "Die Einstufung hilft Sonare, deine ersten Grammatik-Schwerpunkte zu setzen. Sie ist eine Orientierung, keine Note und keine vollständige GER-Einstufung.",
                    style = MaterialTheme.typography.bodyMedium,
                    color = palette.textSecondary
                )

                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(palette.visualStyle.cardRadiusDp.dp))
                        .background(palette.cardSurface)
                        .padding(DsSpace.lg),
                    verticalArrangement = Arrangement.spacedBy(DsSpace.xs)
                ) {
                    Text("GRAMMATIK · ORIENTIERUNGSINDEX", style = DsKickerStyle, color = palette.textSecondary)
                    Text(
                        "${r.overallGrammarMastery.toInt()} / 100",
                        style = MaterialTheme.typography.headlineLarge.copy(fontWeight = FontWeight.Medium),
                        color = palette.textPrimary
                    )
                    Text(
                        if (r.calibrated) {
                            "Ausreichend beantwortete Aufgaben für einen ersten Grammatik-Ausgangspunkt."
                        } else {
                            "Vorläufig. Für eine belastbarere Kalibrierung braucht jeder der sechs Grammatikbereiche mindestens zwei beantwortete Aufgaben."
                        },
                        style = MaterialTheme.typography.bodySmall,
                        color = palette.textSecondary
                    )
                }

                DaylightSectionHeader(title = "SECHS GRAMMATIKBEREICHE")
                r.placedPillars.sortedBy { it.masteryScore }.forEachIndexed { index, pillar ->
                    Column(verticalArrangement = Arrangement.spacedBy(DsSpace.xs)) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(
                                pillar.pillar.name.lowercase().replaceFirstChar { it.uppercase() },
                                modifier = Modifier.weight(1f),
                                style = MaterialTheme.typography.bodyMedium,
                                color = palette.textPrimary
                            )
                            Text(
                                "${pillar.masteryScore.toInt()} / 100",
                                style = MaterialTheme.typography.labelLarge,
                                color = palette.textSecondary
                            )
                        }
                        Box(
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(3.dp)
                                .clip(RoundedCornerShape(2.dp))
                                .background(palette.elevatedSurface)
                        ) {
                            Box(
                                modifier = Modifier
                                    .fillMaxWidth((pillar.masteryScore / 100f).coerceIn(0f, 1f))
                                    .fillMaxHeight()
                                    .background(if (index == 0) palette.primaryAccent else palette.secondaryAccent)
                            )
                        }
                    }
                }

                Text(
                    "Hören, Lesen, Schreiben und Sprechen werden durch diese Kurzeinstufung nicht bewertet.",
                    style = MaterialTheme.typography.bodySmall,
                    color = palette.textSecondary
                )
                DsGlowButton(
                    text = "Weiter zu Heute",
                    onClick = onFinished,
                    testTag = "placement_continue"
                )
            }
        }
}

@Composable
private fun PlacementLoadingScreen(palette: VibePalette) {
        DaylightProfilePage(topPadding = DsSpace.lg) {
            Column(verticalArrangement = Arrangement.spacedBy(DsSpace.md)) {
                Text("SONARE · EINSTUFUNG", style = DsKickerStyle, color = palette.primaryAccent)
                Text(
                    "Dein Ausgangspunkt.",
                    style = MaterialTheme.typography.displaySmall.copy(fontFamily = SpectralReadingFamily),
                    color = palette.textPrimary
                )
                DsSkeletonLines(Modifier.fillMaxWidth(0.7f), lineCount = 4)
            }
        }
}

@Composable
private fun PlacementStaleScreen(
    palette: VibePalette,
    onRestart: () -> Unit
) {
        DaylightProfilePage(topPadding = DsSpace.lg) {
            Column(verticalArrangement = Arrangement.spacedBy(DsSpace.md)) {
                Text("EINSTUFUNG", style = DsKickerStyle, color = palette.primaryAccent)
                Text(
                    "Die Aufgaben haben sich geändert.",
                    style = MaterialTheme.typography.headlineMedium.copy(fontFamily = SpectralReadingFamily),
                    color = palette.textPrimary
                )
                Text(
                    "Deine bisherigen Antworten wurden nicht in eine neue Aufgabenfolge übertragen. Starte die kurze Einstufung erneut.",
                    style = MaterialTheme.typography.bodyMedium,
                    color = palette.textSecondary
                )
                DsGlowButton(
                    text = "Von vorn beginnen",
                    onClick = onRestart
                )
            }
        }
}

@Composable
private fun PlacementQuestionContent(
    item: PlacementEngine.PlacementItem,
    itemCount: Int,
    index: Int,
    chosenOptions: Map<String, Int>,
    progress: Float,
    palette: VibePalette,
    onOptionChosen: (Int) -> Unit
) {
        Column(verticalArrangement = Arrangement.spacedBy(DsSpace.md)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(3.dp)) {
                    Text("SONARE · EINSTUFUNG", style = DsKickerStyle, color = palette.primaryAccent)
                    Text(
                        "Aufgabe ${index + 1} von $itemCount",
                        style = MaterialTheme.typography.labelMedium,
                        color = palette.textSecondary
                    )
                }
                Text(
                    "${(progress * 100).toInt()} %",
                    style = MaterialTheme.typography.labelLarge,
                    color = palette.textSecondary
                )
            }
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(3.dp)
                    .clip(RoundedCornerShape(2.dp))
                    .background(palette.elevatedSurface)
                    .testTag("placement_progress")
            ) {
                Box(
                    modifier = Modifier
                        .fillMaxWidth(progress)
                        .fillMaxHeight()
                        .background(palette.primaryAccent)
                )
            }

            Text(
                item.pillar.name.lowercase().replaceFirstChar { it.uppercase() },
                style = DsKickerStyle,
                color = palette.textSecondary
            )
            Text(
                item.promptDe,
                modifier = Modifier.testTag("placement_prompt"),
                style = MaterialTheme.typography.headlineSmall.copy(
                    fontFamily = SpectralReadingFamily,
                    fontWeight = FontWeight.Medium
                ),
                color = palette.textPrimary
            )
            Text(
                "Wähle die sprachlich passende Antwort.",
                style = MaterialTheme.typography.bodySmall,
                color = palette.textSecondary
            )

            item.options.forEachIndexed { optionIndex, option ->
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .heightIn(min = 60.dp)
                        .clip(RoundedCornerShape(palette.visualStyle.optionRadiusDp.dp))
                        .background(palette.cardSurface)
                        .border(
                            width = 1.dp,
                            color = palette.borderStroke,
                            shape = RoundedCornerShape(palette.visualStyle.optionRadiusDp.dp)
                        )
                        .clickable(
                            role = Role.Button,
                            onClick = { onOptionChosen(optionIndex) }
                        )
                        .testTag("placement_option_$optionIndex")
                        .padding(horizontal = DsSpace.md, vertical = DsSpace.md),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(DsSpace.md)
                ) {
                    Text(
                        ('A'.code + optionIndex).toChar().toString(),
                        style = MaterialTheme.typography.labelLarge,
                        color = palette.primaryAccent
                    )
                    Text(
                        option,
                        modifier = Modifier.weight(1f),
                        style = MaterialTheme.typography.bodyLarge,
                        color = palette.textPrimary,
                        maxLines = 4,
                        overflow = TextOverflow.Ellipsis
                    )
                }
            }

            Text(
                "Diese kurze Einstufung erfasst sechs Grammatikbereiche. Sie bewertet keine produktiven Sprachfertigkeiten.",
                style = MaterialTheme.typography.bodySmall,
                color = palette.textSecondary
            )
        }
}

@Composable
fun PlacementScreen(
    viewModel: MainViewModel,
    onFinished: () -> Unit
) {
    val items by viewModel.placementItems.collectAsStateWithLifecycle()
    val result by viewModel.placementResult.collectAsStateWithLifecycle()
    val palette = daylightNightPalette(LocalVibePalette.current)

    val r = result
    if (r != null) {
        DaylightProfilePage(topPadding = DsSpace.lg) {
            PlacementResultScreen(r = r, palette = palette, onFinished = onFinished)
        }
        return
    }

    // Index and answers survive process death. Answers are rebuilt from the
    // current item bank at submission time, preserving its pillar and tier data.
    var index by rememberSaveable { mutableStateOf(0) }
    var chosenOptions by rememberSaveable { mutableStateOf(mapOf<String, Int>()) }

    if (items.isEmpty()) {
        DaylightProfilePage(topPadding = DsSpace.lg) {
            PlacementLoadingScreen(palette)
        }
        return
    }

    val item = items.getOrNull(index)
    if (item == null) {
        DaylightProfilePage(topPadding = DsSpace.lg) {
            PlacementStaleScreen(
                palette = palette,
                onRestart = {
                    chosenOptions = emptyMap()
                    index = 0
                }
            )
        }
        return
    }

    val progress = ((index + 1f) / items.size).coerceIn(0f, 1f)
    DaylightProfilePage(topPadding = DsSpace.lg) {
        PlacementQuestionContent(
            item = item,
            itemCount = items.size,
            index = index,
            chosenOptions = chosenOptions,
            progress = progress,
            palette = palette,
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
