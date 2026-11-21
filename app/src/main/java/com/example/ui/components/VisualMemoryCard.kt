package com.example.ui.components

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.scaleOut
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.Lightbulb
import androidx.compose.material.icons.rounded.VolumeUp
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.font.FontStyle
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.R
import com.example.domain.model.C1Pillar
import com.example.domain.model.C1VocabCard
import com.example.domain.model.VisualDiagramType
import com.example.ui.theme.LocalVibePalette
import com.example.ui.theme.AmberGold
import com.example.ui.theme.contentColorOnAccent
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.sin

/**
 * Visual Memory Card - Imprint/Headway Style SRS
 *
 * Replaces text-heavy flashcards with:
 * - Visual scene as primary cue (not text)
 * - Diagram type determines visual metaphor
 * - Minimal text - only expression + one-line meaning
 * - Visual stability battery instead of abstract intervals
 * - Theme-specific visual identity
 */
@Composable
fun VisualMemoryCard(
    card: C1VocabCard,
    pillarColor: Color,
    stabilityDays: Float,
    onRate: (Int) -> Unit, // 1=Again, 2=Hard, 3=Good, 4=Easy
    onSpeak: () -> Unit,
    modifier: Modifier = Modifier
) {
    val palette = LocalVibePalette.current
    val haptic = LocalHapticFeedback.current

    var showAnswer by remember { mutableStateOf(false) }
    var showInsight by remember { mutableStateOf(false) }
    var isLoadingAudio by remember { mutableStateOf(false) }

    val sceneRes = visualIllustrationResFor(card.diagramType)
    val diagramType = card.diagramType

    Column(
        modifier = modifier
            .fillMaxSize()
            .padding(horizontal = 16.dp, vertical = 12.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp)
    ) {
        // Visual Scene Header - full width illustration
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .height(200.dp)
                .clip(RoundedCornerShape(24.dp))
        ) {
            Image(
                painter = painterResource(id = sceneRes),
                contentDescription = card.expression,
                contentScale = ContentScale.Crop,
                modifier = Modifier.fillMaxSize()
            )
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .background(
                        Brush.verticalGradient(
                            listOf(
                                palette.imprintStageBg.copy(alpha = 0.05f),
                                palette.imprintStageBg.copy(alpha = 0.3f),
                                palette.imprintStageBg.copy(alpha = 0.9f)
                            )
                        )
                    )
            )

            // Top: Pillar badge + Stability battery
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(16.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.Top
            ) {
                Surface(
                    shape = RoundedCornerShape(99.dp),
                    color = pillarColor
                ) {
                    Text(
                        text = card.pillar.shortLabel,
                        style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                        color = contentColorOnAccent(pillarColor),
                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp)
                    )
                }

                VisualMemoryBatteryBar(
                    stabilityDays = stabilityDays,
                    accent = pillarColor
                )
            }

            // Center: Expression (question side) or Meaning (answer side)
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(horizontal = 24.dp),
                verticalArrangement = Arrangement.Center,
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                AnimatedVisibility(
                    visible = !showAnswer,
                    enter = fadeIn(tween(300)) + scaleIn(
                        animationSpec = spring(dampingRatio = 0.8f, stiffness = 200f)
                    ),
                    exit = fadeOut(tween(200)) + scaleOut(
                        animationSpec = spring(dampingRatio = 0.8f, stiffness = 200f)
                    )
                ) {
                    // QUESTION SIDE - Visual prompt
                    Column(
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Text(
                            text = "WAS BEDEUTET DAS?",
                            style = MaterialTheme.typography.labelSmall.copy(
                                fontWeight = FontWeight.Bold,
                                letterSpacing = 0.8.sp
                            ),
                            color = palette.imprintStageSubtext
                        )
                        Text(
                            text = "„${card.expression}“",
                            style = MaterialTheme.typography.headlineMedium.copy(fontWeight = FontWeight.Bold),
                            color = palette.imprintStageText,
                            textAlign = TextAlign.Center,
                            maxLines = 2
                        )

                        // Register tag
                        Surface(
                            shape = RoundedCornerShape(99.dp),
                            color = pillarColor.copy(alpha = 0.15f),
                            border = BorderStroke(1.dp, pillarColor.copy(alpha = 0.4f))
                        ) {
                            Text(
                                text = card.register,
                                style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.SemiBold),
                                color = pillarColor,
                                modifier = Modifier.padding(horizontal = 12.dp, vertical = 4.dp)
                            )
                        }
                    }
                }

                AnimatedVisibility(
                    visible = showAnswer,
                    enter = fadeIn(tween(300, delayMillis = 100)) + scaleIn(
                        animationSpec = spring(dampingRatio = 0.8f, stiffness = 200f)
                    ),
                    exit = fadeOut(tween(200)) + scaleOut(
                        animationSpec = spring(dampingRatio = 0.8f, stiffness = 200f)
                    )
                ) {
                    // ANSWER SIDE - Meaning + Visual insight
                    Column(
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        // Meaning
                        Column(
                            horizontalAlignment = Alignment.CenterHorizontally,
                            verticalArrangement = Arrangement.spacedBy(4.dp)
                        ) {
                            Text(
                                text = card.meaningEn,
                                style = MaterialTheme.typography.titleLarge.copy(fontWeight = FontWeight.Medium),
                                color = palette.imprintStageText,
                                textAlign = TextAlign.Center
                            )

                            // Audio button
                            Surface(
                                modifier = Modifier
                                    .size(44.dp)
                                    .clip(CircleShape)
                                    .clickable {
                                        haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                        onSpeak()
                                    },
                                color = pillarColor,
                                border = BorderStroke(1.dp, pillarColor)
                            ) {
                                Box(contentAlignment = Alignment.Center) {
                                    if (isLoadingAudio) {
                                        CircularProgressIndicator(
                                            color = contentColorOnAccent(pillarColor),
                                            strokeWidth = 2.dp,
                                            modifier = Modifier.size(20.dp)
                                        )
                                    } else {
                                        Icon(
                                            Icons.Rounded.VolumeUp,
                                            contentDescription = "Anhören",
                                            tint = contentColorOnAccent(pillarColor),
                                            modifier = Modifier.size(22.dp)
                                        )
                                    }
                                }
                            }
                        }

                        // Example sentence
                        Surface(
                            modifier = Modifier.fillMaxWidth(),
                            shape = RoundedCornerShape(16.dp),
                            color = palette.imprintStageSurface,
                            border = BorderStroke(1.dp, pillarColor.copy(alpha = 0.3f))
                        ) {
                            Column(
                                modifier = Modifier.padding(16.dp),
                                verticalArrangement = Arrangement.spacedBy(6.dp)
                            ) {
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                                ) {
                                    Text(
                                        text = "BEISPIEL",
                                        style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                                        color = pillarColor
                                    )
                                    Box(
                                        modifier = Modifier
                                            .width(24.dp)
                                            .height(2.dp)
                                            .background(pillarColor.copy(alpha = 0.4f))
                                    )
                                }
                                Text(
                                    text = "„${card.exampleDe}“",
                                    style = MaterialTheme.typography.bodyMedium.copy(
                                        fontStyle = FontStyle.Italic,
                                        fontWeight = FontWeight.Medium
                                    ),
                                    color = palette.textPrimary,
                                    textAlign = TextAlign.Center
                                )
                            }
                        }

                        // Visual Insight Toggle
                        Surface(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(RoundedCornerShape(12.dp))
                                .clickable {
                                    haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                    showInsight = !showInsight
                                },
                            color = palette.cardSurface,
                            border = BorderStroke(1.dp, pillarColor.copy(alpha = 0.3f))
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = 16.dp, vertical = 12.dp),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                                ) {
                                    Icon(
                                        Icons.Rounded.Lightbulb,
                                        contentDescription = null,
                                        tint = AmberGold,
                                        modifier = Modifier.size(20.dp)
                                    )
                                    Text(
                                        text = showInsight ? "Insight ausblenden" : "Visuellen Eselsbrücke anzeigen",
                                        style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.SemiBold),
                                        color = palette.textPrimary
                                    )
                                }
                                Icon(
                                    Icons.Rounded.VolumeUp, // Chevron substitute
                                    contentDescription = null,
                                    tint = palette.textSecondary,
                                    modifier = Modifier.size(20.dp)
                                )
                            }
                        }
                    }
                }
            }
        }

        // Insight Card - Visual metaphor explanation
        AnimatedVisibility(
            visible = showInsight && showAnswer,
            enter = fadeIn(tween(300)) + slideInVertically(
                animationSpec = spring(dampingRatio = 0.8f, stiffness = 200f)
            ) { it / 2 },
            exit = fadeOut(tween(200)) + slideOutVertically(tween(200)) { -it / 2 }
        ) {
            VisualInsightCard(
                card = card,
                pillarColor = pillarColor
            )
        }

        // Rating Buttons - Visual, large touch targets
        if (showAnswer) {
            Column(
                modifier = Modifier.fillMaxWidth(),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    VisualRatingButton(
                        label = "Wieder",
                        subtitle = "< 1 min",
                        color = palette.warningRed,
                        icon = Icons.Rounded.Close,
                        onClick = { haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove); onRate(1) }
                    )
                    VisualRatingButton(
                        label = "Schwer",
                        subtitle = "< 10 min",
                        color = palette.goldAccent,
                        icon = Icons.Rounded.VolumeUp, // Substitute
                        onClick = { haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove); onRate(2) }
                    )
                }
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    VisualRatingButton(
                        label = "Gut",
                        subtitle = "~ 1 Tag",
                        color = pillarColor,
                        icon = Icons.Rounded.CheckCircle,
                        isPrimary = true,
                        onClick = { haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove); onRate(3) }
                    )
                    VisualRatingButton(
                        label = "Leicht",
                        subtitle = "> 3 Tage",
                        color = palette.tertiaryAccent,
                        icon = Icons.Rounded.Lightbulb,
                        onClick = { haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove); onRate(4) }
                    )
                }
            }
        } else {
            // Reveal answer button
            Surface(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(56.dp)
                    .clip(RoundedCornerShape(16.dp))
                    .clickable {
                        haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                        showAnswer = true
                    },
                color = pillarColor
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(horizontal = 24.dp),
                    horizontalArrangement = Arrangement.Center,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = "Antwort enthüllen",
                        style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
                        color = contentColorOnAccent(pillarColor)
                    )
                    Spacer(Modifier.width(8.dp))
                    Icon(
                        Icons.AutoMirrored.Rounded.ArrowForward,
                        contentDescription = null,
                        tint = contentColorOnAccent(pillarColor),
                        modifier = Modifier.size(20.dp)
                    )
                }
            }
        }
    }
}

/**
 * Visual Insight Card - Shows the visual metaphor/mnemonic for the card
 */
@Composable
private fun VisualInsightCard(
    card: C1VocabCard,
    pillarColor: Color
) {
    val palette = LocalVibePalette.current

    Surface(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(20.dp),
        color = pillarColor.copy(alpha = 0.08f),
        border = BorderStroke(1.5.dp, pillarColor.copy(alpha = 0.5f))
    ) {
        Column(
            modifier = Modifier.padding(20.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Box(
                    modifier = Modifier.size(36.dp).clip(androidx.compose.foundation.shape.CircleShape),
                    contentAlignment = Alignment.Center
                ) {
                    Canvas(modifier = Modifier.fillMaxSize()) {
                        val cx = size.width / 2f
                        val cy = size.height / 2f
                        drawCircle(color = pillarColor, radius = cx, center = Offset(cx, cy))
                        drawCircle(color = contentColorOnAccent(pillarColor), radius = cx * 0.4f, center = Offset(cx, cy))
                    }
                }
                Text(
                    text = "VISUELLE ESSELSBRÜCKE",
                    style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                    color = pillarColor
                )
            }

            // Diagram-type specific visual
            when (card.diagramType) {
                VisualDiagramType.NOMINAL_TRANSFORM_FLOW -> {
                    NominalFlowInsight(card = card, pillarColor = pillarColor)
                }
                VisualDiagramType.KONJUNKTIV_SPECTRUM -> {
                    KonjunktivSpectrumInsight(card = card, pillarColor = pillarColor)
                }
                VisualDiagramType.MODAL_PARTICLE_MATRIX -> {
                    ModalParticleInsight(card = card, pillarColor = pillarColor)
                }
                VisualDiagramType.COLLOCATION_NETWORK -> {
                    CollocationNetworkInsight(card = card, pillarColor = pillarColor)
                }
                VisualDiagramType.PARTICIPLE_UNPACK_TREE -> {
                    ParticipleTreeInsight(card = card, pillarColor = pillarColor)
                }
                VisualDiagramType.SENTENCE_BRACKET_ARCH -> {
                    SentenceBracketInsight(card = card, pillarColor = pillarColor)
                }
                VisualDiagramType.ARGUMENT_PYRAMID -> {
                    ArgumentPyramidInsight(card = card, pillarColor = pillarColor)
                }
                VisualDiagramType.TEKAMOLO_PIPELINE -> {
                    TekamoloPipelineInsight(card = card, pillarColor = pillarColor)
                }
            }

            // Trap warning
            Surface(
                shape = RoundedCornerShape(12.dp),
                color = palette.warningRed.copy(alpha = 0.1f),
                border = BorderStroke(1.dp, palette.warningRed.copy(alpha = 0.4f))
            ) {
                Row(
                    modifier = Modifier.padding(12.dp),
                    verticalAlignment = Alignment.Top,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Icon(
                        Icons.Rounded.Close,
                        contentDescription = "Stolperstein",
                        tint = palette.warningRed,
                        modifier = Modifier.size(18.dp).padding(top = 2.dp)
                    )
                    Text(
                        text = card.trapWarning,
                        style = MaterialTheme.typography.bodySmall,
                        color = palette.imprintStageText
                    )
                }
            }
        }
    }
}

// ============================================================
// Diagram-Type Specific Insight Visuals
// ============================================================

@Composable
private fun NominalFlowInsight(card: C1VocabCard, pillarColor: Color) {
    val palette = LocalVibePalette.current
    val inf = rememberInfiniteTransition(label = "nomFlow")
    val pulseY by inf.animateFloat(
        initialValue = 0.1f,
        targetValue = 0.9f,
        animationSpec = infiniteRepeatable(tween(1500), RepeatMode.Restart),
        label = "pulse"
    )

    Column(
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        // Before
        Surface(
            shape = RoundedCornerShape(14.dp),
            color = palette.warningRed.copy(alpha = 0.08f),
            border = BorderStroke(1.dp, palette.warningRed.copy(alpha = 0.4f))
        ) {
            Column(modifier = Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                Text("VERBALE FORM (B2)", style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold), color = palette.warningRed)
                Text("weil die Temperatur steigt", style = MaterialTheme.typography.bodyMedium, color = palette.textPrimary)
            }
        }

        // Arrow with pulse
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .height(40.dp)
                .padding(horizontal = 20.dp),
            contentAlignment = Alignment.Center
        ) {
            Canvas(modifier = Modifier.fillMaxSize()) {
                val midX = size.width / 2f
                drawLine(
                    color = palette.secondaryAccent.copy(alpha = 0.5f),
                    start = Offset(midX, 0f),
                    end = Offset(midX, size.height),
                    strokeWidth = 3.dp.toPx(),
                    cap = StrokeCap.Round
                )
                drawCircle(
                    color = pillarColor,
                    radius = 5.dp.toPx(),
                    center = Offset(midX, size.height * pulseY)
                )
            }
            Surface(
                shape = RoundedCornerShape(99.dp),
                color = palette.secondaryAccent,
                modifier = Modifier.align(Alignment.Center)
            ) {
                Text(
                    text = "NOMINAL-KOMPRESSION",
                    style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                    color = contentColorOnAccent(palette.secondaryAccent),
                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp)
                )
            }
        }

        // After
        Surface(
            shape = RoundedCornerShape(14.dp),
            color = palette.tertiaryAccent.copy(alpha = 0.1f),
            border = BorderStroke(1.5.dp, palette.tertiaryAccent.copy(alpha = 0.5f))
        ) {
            Column(modifier = Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                Text("NOMINALSTIL (C1)", style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold), color = palette.tertiaryAccent)
                Text("infolge steigender Temperatur", style = MaterialTheme.typography.bodyMedium.copy(fontWeight = FontWeight.Bold), color = palette.textPrimary)
            }
        }
    }
}

@Composable
private fun KonjunktivSpectrumInsight(card: C1VocabCard, pillarColor: Color) {
    val palette = LocalVibePalette.current

    Column(
        verticalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        // Spectrum bar
        Canvas(
            modifier = Modifier
                .fillMaxWidth()
                .height(50.dp)
        ) {
            val leftX = 20f
            val rightX = size.width - 20f
            val y = size.height / 2f

            drawLine(
                brush = Brush.horizontalGradient(listOf(palette.tertiaryAccent, palette.secondaryAccent, palette.primaryAccent)),
                start = Offset(leftX, y),
                end = Offset(rightX, y),
                strokeWidth = 8.dp.toPx(),
                cap = StrokeCap.Round
            )

            // Zone markers
            listOf(
                Triple("INDIKATIV", 0.16f, palette.tertiaryAccent),
                Triple("KONJ. I", 0.5f, palette.secondaryAccent),
                Triple("KONJ. II", 0.84f, palette.primaryAccent)
            ).forEach { (label, pos, color) ->
                val x = leftX + (rightX - leftX) * pos
                drawCircle(color = color, radius = 8.dp.toPx(), center = Offset(x, y))
            }
        }

        // Zone labels
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(4.dp)
        ) {
            SpectrumZoneCard("INDIKATIV", "Fakt / Realität", "Das Signal ist stabil.", palette.tertiaryAccent)
            SpectrumZoneCard("KONJ. I", "Neutrale Distanz", "Laut Zulieferer sei das Signal stabil.", palette.secondaryAccent)
            SpectrumZoneCard("KONJ. II", "Irrealis / Höflichkeit", "Wäre hier nicht mehr Hysterese sinnvoll?", palette.primaryAccent)
        }
    }
}

@Composable
private fun SpectrumZoneCard(label: String, sub: String, example: String, color: Color) {
    val palette = LocalVibePalette.current
    Surface(
        modifier = Modifier.weight(1f),
        shape = RoundedCornerShape(12.dp),
        color = color.copy(alpha = 0.1f),
        border = BorderStroke(1.dp, color.copy(alpha = 0.4f))
    ) {
        Column(
            modifier = Modifier.padding(12.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(4.dp)
        ) {
            Text(label, style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold), color = color)
            Text(sub, style = MaterialTheme.typography.labelSmall, color = palette.textSecondary)
            Text("„$example“", style = MaterialTheme.typography.bodySmall.copy(fontStyle = androidx.compose.ui.text.style.FontStyle.Italic), color = palette.textPrimary, textAlign = TextAlign.Center)
        }
    }
}

@Composable
private fun ModalParticleInsight(card: C1VocabCard, pillarColor: Color) {
    val palette = LocalVibePalette.current

    Column(
        verticalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        // 2x2 Matrix
        androidx.compose.foundation.layout.Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            MatrixParticleCell("doch mal", "Einladend\nabmildern", palette.tertiaryAccent)
            MatrixParticleCell("halt / eben", "Pragmatische\nAkzeptanz", palette.goldAccent)
        }
        androidx.compose.foundation.layout.Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            MatrixParticleCell("wohl", "Höfliche\nVermutung", palette.secondaryAccent)
            MatrixParticleCell("fei (schwäb.)", "Wichtiger\nHinweis", palette.warningRed)
        }
    }
}

@Composable
private fun MatrixParticleCell(particle: String, meaning: String, color: Color) {
    val palette = LocalVibePalette.current
    Surface(
        modifier = Modifier.weight(1f).height(70.dp),
        shape = RoundedCornerShape(14.dp),
        color = color.copy(alpha = 0.12f),
        border = BorderStroke(1.5.dp, color)
    ) {
        Column(
            modifier = Modifier.padding(12.dp),
            verticalArrangement = Arrangement.Center,
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Text(particle, style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold), color = color)
            Text(meaning, style = MaterialTheme.typography.labelSmall, color = palette.textSecondary, textAlign = TextAlign.Center)
        }
    }
}

@Composable
private fun CollocationNetworkInsight(card: C1VocabCard, pillarColor: Color) {
    val palette = LocalVibePalette.current

    Column(
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        // Central noun with connections
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .height(120.dp)
                .padding(horizontal = 16.dp),
            contentAlignment = Alignment.Center
        ) {
            Canvas(modifier = Modifier.fillMaxSize()) {
                val center = Offset(size.width / 2f, size.height / 2f)
                val radius = 60f

                // Example connections for "in Kraft treten" type
                val connections = listOf(
                    "treten" to palette.tertiaryAccent,
                    "setzen" to palette.secondaryAccent,
                    "kommen" to palette.primaryAccent,
                    "geraten" to palette.warningRed
                )

                connections.forEachIndexed { index, (verb, color) ->
                    val angle = (-PI / 2.0 + index * (2 * PI / connections.size)).toFloat()
                    val endX = center.x + radius * cos(angle)
                    val endY = center.y + radius * sin(angle)

                    drawLine(
                        color = color.copy(alpha = 0.5f),
                        start = center,
                        end = Offset(endX, endY),
                        strokeWidth = 2.dp.toPx(),
                        cap = StrokeCap.Round
                    )

                    // Verb node
                    drawCircle(color = color, radius = 22.dp.toPx(), center = Offset(endX, endY))
                }

                // Central noun
                drawCircle(color = palette.goldAccent, radius = 32.dp.toPx(), center = center)
            }

            Text("KERN\nNOMEN", style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold), color = contentColorOnAccent(palette.goldAccent), textAlign = TextAlign.Center)
        }

        // Visual hint from card
        Surface(
            shape = RoundedCornerShape(12.dp),
            color = palette.imprintStageSurface,
            border = BorderStroke(1.dp, pillarColor.copy(alpha = 0.3f))
        ) {
            Row(
                modifier = Modifier.padding(16.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Text("💡", fontSize = 24.sp)
                Text(
                    text = card.visualHint,
                    style = MaterialTheme.typography.bodyMedium.copy(fontWeight = FontWeight.Medium),
                    color = palette.textPrimary
                )
            }
        }
    }
}

@Composable
private fun ParticipleTreeInsight(card: C1VocabCard, pillarColor: Color) {
    val palette = LocalVibePalette.current

    Column(
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        // Article -> Participle -> Noun visual
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 24.dp),
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            VisualNode("die", palette.secondaryAccent, "Artikel")
            Icon(Icons.AutoMirrored.Rounded.ArrowForward, contentDescription = null, tint = palette.primaryAccent, modifier = Modifier.size(20.dp))
            VisualNode("[ im Fahrversuch\n  ermittelte ]", palette.goldAccent, "Partizipial-\nattribut")
            Icon(Icons.AutoMirrored.Rounded.ArrowForward, contentDescription = null, tint = palette.primaryAccent, modifier = Modifier.size(20.dp))
            VisualNode("Kennlinie", palette.tertiaryAccent, "Nomen")
        }

        // Rule
        Surface(
            shape = RoundedCornerShape(12.dp),
            color = pillarColor.copy(alpha = 0.1f),
            border = BorderStroke(1.dp, pillarColor.copy(alpha = 0.4f))
        ) {
            Row(
                modifier = Modifier.padding(16.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Text("📐", fontSize = 20.sp)
                Text(
                    text = "[ Artikel ] + [ Kontext + Partizip ] + [ Nomen ]",
                    style = MaterialTheme.typography.bodyMedium.copy(fontWeight = FontWeight.Bold),
                    color = pillarColor
                )
            }
        }
    }
}

@Composable
private fun VisualNode(text: String, color: Color, label: String) {
    val palette = LocalVibePalette.current
    Column(
        modifier = Modifier.weight(1f),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(4.dp)
    ) {
        Surface(
            shape = RoundedCornerShape(12.dp),
            color = color.copy(alpha = 0.15f),
            border = BorderStroke(1.5.dp, color)
        ) {
            Text(
                text = text,
                style = MaterialTheme.typography.bodyMedium.copy(fontWeight = FontWeight.Bold),
                color = palette.textPrimary,
                modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp)
            )
        }
        Text(label, style = MaterialTheme.typography.labelSmall, color = color)
    }
}

@Composable
private fun SentenceBracketInsight(card: C1VocabCard, pillarColor: Color) {
    val palette = LocalVibePalette.current

    Column(
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        // Bracket arch
        Canvas(
            modifier = Modifier
                .fillMaxWidth()
                .height(80.dp)
                .padding(horizontal = 16.dp)
        ) {
            val leftX = size.width * 0.15f
            val rightX = size.width * 0.85f
            val baseY = size.height * 0.8f

            val archPath = Path().apply {
                moveTo(leftX, baseY)
                cubicTo(leftX, 20.dp.toPx(), rightX, 20.dp.toPx(), rightX, baseY)
            }
            drawPath(
                path = archPath,
                brush = Brush.horizontalGradient(listOf(palette.secondaryAccent, palette.tertiaryAccent)),
                style = Stroke(width = 4.dp.toPx(), cap = StrokeCap.Round)
            )
            drawCircle(palette.secondaryAccent, radius = 8.dp.toPx(), center = Offset(leftX, baseY))
            drawCircle(palette.tertiaryAccent, radius = 8.dp.toPx(), center = Offset(rightX, baseY))
        }

        // Slot labels
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp),
            horizontalArrangement = Arrangement.spacedBy(4.dp)
        ) {
            BracketSlot("Vorfeld", palette.goldAccent, "Thema / Fokus")
            BracketSlot("Verb II", palette.secondaryAccent, "Finites Verb")
            BracketSlot("Mittelfeld", palette.primaryAccent, "Ergänzungen")
            BracketSlot("Ende", palette.tertiaryAccent, "Infinitiv / Partizip")
        }
    }
}

@Composable
private fun BracketSlot(label: String, color: Color, description: String) {
    val palette = LocalVibePalette.current
    Surface(
        modifier = Modifier.weight(1f).height(60.dp),
        shape = RoundedCornerShape(12.dp),
        color = color.copy(alpha = 0.12f),
        border = BorderStroke(1.dp, color.copy(alpha = 0.5f))
    ) {
        Column(
            modifier = Modifier.padding(8.dp),
            verticalArrangement = Arrangement.Center,
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Text(label, style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold), color = color)
            Text(description, style = MaterialTheme.typography.labelSmall, color = palette.textSecondary, textAlign = TextAlign.Center)
        }
    }
}

@Composable
private fun ArgumentPyramidInsight(card: C1VocabCard, pillarColor: Color) {
    val palette = LocalVibePalette.current

    Column(
        modifier = Modifier.fillMaxWidth(),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(6.dp)
    ) {
        PyramidLayer("4 · Synthese", "Abwägend lässt sich festhalten…", palette.tertiaryAccent, 0.6f)
        PyramidLayer("3 · Replik", "Dem ist jedoch entgegenzuhalten…", palette.secondaryAccent, 0.75f)
        PyramidLayer("2 · Konzession", "Zwar lässt sich anführen…", palette.goldAccent, 0.9f)
        PyramidLayer("1 · These", "Aus der Grafik geht hervor…", palette.primaryAccent, 1.0f)
    }
}

@Composable
private fun PyramidLayer(number: String, text: String, color: Color, widthFraction: Float) {
    val palette = LocalVibePalette.current
    Surface(
        modifier = Modifier
            .fillMaxWidth(widthFraction)
            .padding(horizontal = 16.dp),
        shape = RoundedCornerShape(12.dp),
        color = color.copy(alpha = 0.12f),
        border = BorderStroke(1.dp, color.copy(alpha = 0.5f))
    ) {
        Column(
            modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp),
            verticalArrangement = Arrangement.spacedBy(2.dp)
        ) {
            Text(number, style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold), color = color)
            Text(text, style = MaterialTheme.typography.bodySmall, color = palette.textPrimary, maxLines = 1)
        }
    }
}

@Composable
private fun TekamoloPipelineInsight(card: C1VocabCard, pillarColor: Color) {
    val palette = LocalVibePalette.current

    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 16.dp),
        horizontalArrangement = Arrangement.spacedBy(6.dp)
    ) {
        TekamoloStage("TE", "Wann?", "temporal", palette.secondaryAccent, "heute / gestern / jetzt")
        TekamoloStage("KA", "Warum?", "kausal", palette.warningRed, "deshalb / daher / daher")
        TekamoloStage("MO", "Wie?", "modal", palette.goldAccent, "schnell / gut / gerne")
        TekamoloStage("LO", "Wo?", "lokal", palette.tertiaryAccent, "hier / dort / oben")
    }
}

@Composable
private fun TekamoloStage(code: String, question: String, type: String, color: Color, examples: String) {
    val palette = LocalVibePalette.current
    Column(
        modifier = Modifier.weight(1f),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(4.dp)
    ) {
        Surface(
            shape = RoundedCornerShape(12.dp),
            color = color.copy(alpha = 0.15f),
            border = BorderStroke(1.5.dp, color)
        ) {
            Column(
                modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(2.dp)
            ) {
                Text(code, style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold), color = color)
                Text(question, style = MaterialTheme.typography.labelSmall, color = palette.textSecondary)
            }
        }
        Text(type, style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold), color = color)
        Text(examples, style = MaterialTheme.typography.labelSmall, color = palette.textSecondary, textAlign = TextAlign.Center)
    }
}

/**
 * Visual Rating Button - Large touch target with clear visual hierarchy
 */
@Composable
private fun VisualRatingButton(
    label: String,
    subtitle: String,
    color: Color,
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    isPrimary: Boolean = false,
    onClick: () -> Unit
) {
    val palette = LocalVibePalette.current

    Surface(
        modifier = Modifier
            .weight(1f)
            .height(64.dp)
            .clip(RoundedCornerShape(16.dp))
            .clickable { onClick() },
        color = if (isPrimary) color else color.copy(alpha = 0.12f),
        border = BorderStroke(if (isPrimary) 0.dp else 1.5.dp, if (isPrimary) color else color.copy(alpha = 0.5f))
    ) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(horizontal = 12.dp, vertical = 8.dp),
            verticalArrangement = Arrangement.Center,
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                Icon(icon, contentDescription = null, tint = if (isPrimary) contentColorOnAccent(color) else color, modifier = Modifier.size(18.dp))
                Text(
                    text = label,
                    style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold),
                    color = if (isPrimary) contentColorOnAccent(color) else color
                )
            }
            Text(
                text = subtitle,
                style = MaterialTheme.typography.labelSmall,
                color = if (isPrimary) contentColorOnAccent(color).copy(alpha = 0.8f) else color.copy(alpha = 0.7f)
            )
        }
    }
}

/**
 * Visual Memory Battery Bar - 5 segments showing stability
 */
@Composable
fun VisualMemoryBatteryBar(
    stabilityDays: Float,
    accent: Color,
    modifier: Modifier = Modifier
) {
    val filledSegments = when {
        stabilityDays >= 21f -> 5
        stabilityDays >= 12f -> 4
        stabilityDays >= 6f -> 3
        stabilityDays >= 2f -> 2
        else -> 1
    }

    Row(
        modifier = modifier,
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(3.dp)
    ) {
        for (i in 1..5) {
            Box(
                modifier = Modifier
                    .width(9.dp)
                    .height(14.dp)
                    .clip(RoundedCornerShape(3.dp))
                    .background(if (i <= filledSegments) accent else accent.copy(alpha = 0.16f))
            )
        }
        Spacer(Modifier.width(4.dp))
        // Battery outline
        Box(
            modifier = Modifier
                .width(24.dp)
                .height(14.dp)
                .border(1.5.dp, accent.copy(alpha = 0.5f), RoundedCornerShape(3.dp))
        ) { }
    }
}

/**
 * Helper for diagram-type specific scene illustrations
 */
fun visualIllustrationResFor(diagramType: VisualDiagramType): Int {
    return when (diagramType) {
        VisualDiagramType.NOMINAL_TRANSFORM_FLOW -> R.drawable.img_visual_kasse_alltag
        VisualDiagramType.KONJUNKTIV_SPECTRUM -> R.drawable.img_visual_swabia_roundtable
        VisualDiagramType.MODAL_PARTICLE_MATRIX -> R.drawable.img_visual_swabia_roundtable
        VisualDiagramType.COLLOCATION_NETWORK -> R.drawable.img_amg_911_cockpit
        VisualDiagramType.PARTICIPLE_UNPACK_TREE -> R.drawable.img_visual_powertrain_lab
        VisualDiagramType.SENTENCE_BRACKET_ARCH -> R.drawable.img_visual_kasse_alltag
        VisualDiagramType.ARGUMENT_PYRAMID -> R.drawable.img_bvb_yellow_pitch
        VisualDiagramType.TEKAMOLO_PIPELINE -> R.drawable.img_visual_kasse_alltag
    }
}