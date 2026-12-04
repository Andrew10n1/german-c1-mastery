package com.example.ui.components

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.VolumeUp
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.GraphicEq
import androidx.compose.material.icons.rounded.Hearing
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.getValue
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.audio.GermanPhonemeCategory
import com.example.audio.GermanPhonemeReport
import com.example.audio.PhonemeStatus
import com.example.audio.PhonemeWordFeedback
import com.example.ui.ds.DsShape
import com.example.ui.theme.LocalVibePalette
import com.example.ui.theme.VibePalette

/**
 * German phoneme target guide. Scores and timing are shown only when aligned evidence exists.
 */
@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun PhonemeScoreHeader(
    report: GermanPhonemeReport,
    isCloudAnalyzing: Boolean,
    scoreColor: androidx.compose.ui.graphics.Color,
    palette: VibePalette
) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    Surface(
                        shape = CircleShape,
                        color = scoreColor.copy(alpha = 0.16f),
                        modifier = Modifier.size(30.dp)
                    ) {
                        Box(contentAlignment = Alignment.Center) {
                            Icon(Icons.Rounded.GraphicEq, contentDescription = null, tint = scoreColor, modifier = Modifier.size(16.dp))
                        }
                    }
                    Column {
                        Text(
                            text = "PHONEM-CHECK DEUTSCH",
                            style = com.example.ui.ds.DaylightLabel,
                            color = scoreColor
                        )
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            if (isCloudAnalyzing) {
                                CircularProgressIndicator(
                                    color = palette.secondaryAccent,
                                    strokeWidth = 2.dp,
                                    modifier = Modifier.size(10.dp)
                                )
                                Text(
                                    text = "Gemini Audio prüft Laute...",
                                    style = com.example.ui.ds.DaylightLabel,
                                    color = palette.secondaryAccent
                                )
                            } else if (report.hasCloudAudioAssessment) {
                                Icon(Icons.Rounded.AutoAwesome, contentDescription = null, tint = palette.secondaryAccent, modifier = Modifier.size(12.dp))
                                Text(
                                    text = buildString {
                                        append("KI-Audioanalyse · Zeitmarken geschätzt")
                                        report.acousticSummary.estimatedWpm?.let { append(" · $it WPM") }
                                        report.acousticSummary.stressDynamicRangeDb?.let {
                                            append(" · ${"%.1f".format(it)} dB")
                                        }
                                    },
                                    style = com.example.ui.ds.DaylightLabel,
                                    color = palette.secondaryAccent
                                )
                            } else if (report.acousticSummary.estimatedWpm != null) {
                                Text(
                                    text = "${report.acousticSummary.estimatedWpm} WPM · Dauer gemessen",
                                    style = com.example.ui.ds.DaylightLabel,
                                    color = com.example.ui.ds.DaylightColors.Ivory.copy(alpha = 0.7f)
                                )
                            } else {
                                Text(
                                    text = "Sprechtempo nicht messbar",
                                    style = com.example.ui.ds.DaylightLabel,
                                    color = com.example.ui.ds.DaylightColors.Ivory.copy(alpha = 0.7f)
                                )
                            }
                        }
                    }
                }

                Surface(
                    shape = DsShape.pill,
                    color = scoreColor.copy(alpha = 0.16f),
                    border = BorderStroke(1.dp, scoreColor.copy(alpha = 0.55f))
                ) {
                    Text(
                        text = report.overallAccuracyPercent?.let { "$it% Klarheit" }
                            ?: "Noch keine Lautbewertung",
                        style = com.example.ui.ds.DaylightLabel,
                        color = scoreColor,
                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp)
                    )
                }
            }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun PhonemeWordHeatmapChips(
    report: GermanPhonemeReport,
    selectedWord: PhonemeWordFeedback?,
    onSelectWord: (PhonemeWordFeedback?) -> Unit,
    onSpeakWord: (String) -> Unit,
    palette: VibePalette
) {
            if (report.wordBreakdown.isNotEmpty()) {
                FlowRow(
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                    verticalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    report.wordBreakdown.forEach { wf ->
                        val chipColor = when (wf.status) {
                            PhonemeStatus.CLEAR -> palette.tertiaryAccent
                            PhonemeStatus.BORDERLINE -> palette.goldAccent
                            PhonemeStatus.FOCUS -> palette.warningRed
                            PhonemeStatus.UNASSESSED -> com.example.ui.ds.DaylightColors.Ivory.copy(alpha = 0.7f)
                        }
                        val isSelected = selectedWord == wf
                        Surface(
                            modifier = Modifier
                                .clip(RoundedCornerShape(palette.visualStyle.tileRadiusDp.dp))
                                .clickable {
                                    onSelectWord(wf)
                                    onSpeakWord(wf.word)
                                },
                            shape = RoundedCornerShape(palette.visualStyle.tileRadiusDp.dp),
                            color = chipColor.copy(alpha = if (isSelected) 0.24f else 0.12f),
                            border = BorderStroke(if (isSelected) 1.5.dp else 1.dp, chipColor.copy(alpha = if (isSelected) 0.95f else 0.45f))
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = 9.dp, vertical = 5.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(4.dp)
                            ) {
                                Text(
                                    text = wf.word,
                                    style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold),
                                    color = com.example.ui.ds.DaylightColors.Ivory
                                )
                                Text(
                                    text = wf.ipaSymbol,
                                    style = com.example.ui.ds.DaylightLabel,
                                    color = chipColor
                                )
                            }
                        }
                    }
                }
            }

            // Selected Phoneme Articulation Inspector (Mouth/Tongue tip + Play word button)
            AnimatedVisibility(
                visible = selectedWord != null,
                enter = expandVertically(tween(240)) + fadeIn(tween(220))
            ) {
                selectedWord?.let { wf ->
                    val chipColor = when (wf.status) {
                        PhonemeStatus.CLEAR -> palette.tertiaryAccent
                        PhonemeStatus.BORDERLINE -> palette.goldAccent
                        PhonemeStatus.FOCUS -> palette.warningRed
                        PhonemeStatus.UNASSESSED -> com.example.ui.ds.DaylightColors.Ivory.copy(alpha = 0.7f)
                    }
                    Surface(
                        shape = RoundedCornerShape(palette.visualStyle.chipRadiusDp.dp),
                        color = palette.imprintStageBg,
                        border = BorderStroke(1.dp, chipColor.copy(alpha = 0.5f)),
                        modifier = Modifier
                            .fillMaxWidth()
                            .clickable { onSpeakWord(wf.word) }
                    ) {
                        Row(
                            modifier = Modifier.padding(12.dp),
                            horizontalArrangement = Arrangement.spacedBy(10.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Surface(
                                shape = CircleShape,
                                color = chipColor.copy(alpha = 0.22f),
                                modifier = Modifier.size(34.dp)
                            ) {
                                Box(contentAlignment = Alignment.Center) {
                                    Icon(Icons.AutoMirrored.Rounded.VolumeUp, contentDescription = "Wort vorsprechen", tint = chipColor, modifier = Modifier.size(18.dp))
                                }
                            }
                            Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                                Text(
                                    text = buildString {
                                        append("${wf.word} · ${wf.category.labelDe} ${wf.ipaSymbol}")
                                        wf.scorePercent?.let { append(" ($it%)") }
                                        if (wf.startMs != null && wf.endMs != null) append(" ${wf.startMs}-${wf.endMs} ms")
                                    },
                                    style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold),
                                    color = chipColor
                                )
                                Text(
                                    text = wf.tipDe,
                                    style = MaterialTheme.typography.bodySmall,
                                    color = palette.imprintStageText
                                )
                            }
                        }
                    }
                }
            }
}

private fun stripLabel(category: GermanPhonemeCategory): String = when (category) {
    GermanPhonemeCategory.C1_WORD_STRESS -> "Akzent"
    GermanPhonemeCategory.AUSLAUTVERHAERTUNG -> "-b/-d/-g"
    GermanPhonemeCategory.Z_TS -> "[ts]"
    GermanPhonemeCategory.W_V -> "[v]/[f]"
    else -> category.ipaBadge.substringBefore(" ")
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun PhonemeCategoryStrip(
    report: GermanPhonemeReport,
    palette: VibePalette
) {
            // 4 Dec 2026 (Instinct): nine categories wrap into rows of five instead of nine equal columns.
            FlowRow(
                modifier = Modifier.fillMaxWidth().testTag("phoneme_category_strip"),
                horizontalArrangement = Arrangement.spacedBy(6.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp),
                maxItemsInEachRow = 5
            ) {
                report.categoryScores.forEach { catScore ->
                    val frac by animateFloatAsState(
                        targetValue = ((catScore.scorePercent ?: 0) / 100f).coerceIn(0f, 1f),
                        animationSpec = tween(480, easing = FastOutSlowInEasing),
                        label = "cat_${catScore.category.id}"
                    )
                    val scorePercent = catScore.scorePercent
                    val col = when {
                        scorePercent == null -> com.example.ui.ds.DaylightColors.Ivory.copy(alpha = 0.7f)
                        scorePercent >= 84 -> palette.tertiaryAccent
                        scorePercent >= 70 -> palette.goldAccent
                        else -> palette.warningRed
                    }
                    Column(
                        modifier = Modifier.weight(1f),
                        verticalArrangement = Arrangement.spacedBy(3.dp),
                        horizontalAlignment = Alignment.CenterHorizontally
                    ) {
                        Text(
                            text = stripLabel(catScore.category),
                            style = com.example.ui.ds.DaylightLabel,
                            color = col,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                        Box(
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(5.dp)
                                .clip(DsShape.pill)
                                .background(com.example.ui.ds.DaylightColors.Ivory.copy(alpha = 0.12f))
                        ) {
                            Box(
                                modifier = Modifier
                                    .fillMaxWidth(frac)
                                    .height(5.dp)
                                    .clip(DsShape.pill)
                                    .background(col)
                            )
                        }
                        Text(
                            text = scorePercent?.let { "$it%" } ?: "—",
                            style = com.example.ui.ds.DaylightLabel,
                            color = com.example.ui.ds.DaylightColors.Ivory.copy(alpha = 0.7f)
                        )
                    }
                }
            }
}

@Composable
fun PhonemeFeedbackVisualCard(
    report: GermanPhonemeReport,
    isCloudAnalyzing: Boolean = false,
    onSpeakWord: (String) -> Unit,
    modifier: Modifier = Modifier
) {
    val palette = LocalVibePalette.current
    val overallAccuracyPercent = report.overallAccuracyPercent
    val geminiAudioFeedbackDe = report.geminiAudioFeedbackDe
    var selectedWord by remember(report.transcriptAnalyzed) {
        mutableStateOf<PhonemeWordFeedback?>(
            report.wordBreakdown.minByOrNull { it.scorePercent ?: Int.MAX_VALUE }
        )
    }

    val scoreColor = when {
        overallAccuracyPercent != null && overallAccuracyPercent >= 84 -> palette.tertiaryAccent
        overallAccuracyPercent != null && overallAccuracyPercent >= 70 -> palette.goldAccent
        overallAccuracyPercent == null -> com.example.ui.ds.DaylightColors.Ivory.copy(alpha = 0.7f)
        else -> palette.warningRed
    }

    Surface(
        modifier = modifier
            .fillMaxWidth()
            .testTag("phoneme_feedback_card"),
        shape = RoundedCornerShape(28.dp),
        color = com.example.ui.ds.DaylightColors.Ivory.copy(alpha = 0.08f),
        border = BorderStroke(1.dp, com.example.ui.ds.DaylightColors.Ivory.copy(alpha = 0.16f))
    ) {
        Column(
            modifier = Modifier.padding(14.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            // Header row: assessment status and measured speech telemetry
            PhonemeScoreHeader(
                report = report,
                isCloudAnalyzing = isCloudAnalyzing,
                scoreColor = scoreColor,
                palette = palette
            )

            // Interactive Word / Phoneme Heatmap Chips
            PhonemeWordHeatmapChips(
                report = report,
                selectedWord = selectedWord,
                onSelectWord = { selectedWord = it },
                onSpeakWord = onSpeakWord,
                palette = palette
            )

            // Compact 5-Category Micro Progress Strip
            PhonemeCategoryStrip(
                report = report,
                palette = palette
            )

            if (!geminiAudioFeedbackDe.isNullOrBlank()) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    Icon(Icons.Rounded.Hearing, contentDescription = null, tint = palette.secondaryAccent, modifier = Modifier.size(15.dp))
                    Text(
                        text = geminiAudioFeedbackDe,
                        style = com.example.ui.ds.daylightSerif(18.sp),
                        color = com.example.ui.ds.DaylightColors.Ivory
                    )
                }
            }
        }
    }
}
