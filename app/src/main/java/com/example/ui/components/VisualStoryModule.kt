package com.example.ui.components

import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.animateContentSize
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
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
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowForward
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.PlayCircle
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
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.font.FontStyle
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.R
import com.example.domain.model.ContextTrack
import com.example.domain.model.VisualSceneType
import com.example.ui.theme.AmberGold
import com.example.ui.theme.CobaltBright
import com.example.ui.theme.CoralCrimson
import com.example.ui.theme.EmeraldSage
import com.example.ui.theme.LocalVibePalette
import com.example.ui.theme.contentColorOnAccent
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.sin

/**
 * Visual Story Module - Imprint/Headway Style Learning Sequences
 *
 * Transforms grammar lessons into visual narratives with:
 * - Scene illustrations as primary content (not text)
 * - Animated diagram sequences showing transformations
 * - Interactive visual metaphors (pipelines, spectrums, matrices)
 * - Minimal text - only key labels and insights
 * - Theme-specific visual identity per pillar
 */
@Composable
fun VisualStoryModule(
    sceneType: VisualSceneType,
    title: String,
    visualMetaphor: VisualMetaphor,
    keyInsight: String,
    beforeAfter: BeforeAfterTransform? = null,
    spectrumData: SpectrumVisualData? = null,
    matrixData: MatrixVisualData? = null,
    pipelineData: PipelineVisualData? = null,
    pillarColor: Color,
    onSceneComplete: () -> Unit,
    modifier: Modifier = Modifier
) {
    val palette = LocalVibePalette.current
    var currentStep by remember { mutableStateOf(0) }
    var showInsight by remember { mutableStateOf(false) }
    val steps = visualMetaphor.steps
    val totalSteps = steps.size

    Column(
        modifier = modifier
            .fillMaxSize()
            .padding(horizontal = 16.dp, vertical = 12.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp)
    ) {
        // Scene illustration header - full width visual
        VisualSceneHeader(
            sceneType = sceneType,
            title = title,
            pillarColor = pillarColor,
            progress = (currentStep + 1).toFloat() / totalSteps
        )

        // Main visual metaphor area - animated, interactive
        AnimatedContent(
            targetState = currentStep,
            transitionSpec = {
                (fadeIn(tween(400, easing = FastOutSlowInEasing)) +
                    slideInVertically(
                        animationSpec = spring(dampingRatio = 0.8f, stiffness = 200f)
                    ) { it / 4 }) togetherWith
                (fadeOut(tween(250)) + slideOutVertically(tween(250)) { -it / 4 })
            },
            label = "visualMetaphorStep"
        ) { stepIndex ->
            when (visualMetaphor.type) {
                VisualMetaphorType.TRANSFORM_FLOW -> {
                    beforeAfter?.let { transform ->
                        TransformFlowVisual(
                            transform = transform,
                            stepIndex = stepIndex,
                            totalSteps = totalSteps,
                            pillarColor = pillarColor
                        )
                    }
                }
                VisualMetaphorType.SPECTRUM -> {
                    spectrumData?.let { data ->
                        SpectrumVisual(
                            data = data,
                            stepIndex = stepIndex,
                            totalSteps = totalSteps,
                            pillarColor = pillarColor
                        )
                    }
                }
                VisualMetaphorType.MATRIX -> {
                    matrixData?.let { data ->
                        MatrixVisual(
                            data = data,
                            stepIndex = stepIndex,
                            totalSteps = totalSteps,
                            pillarColor = pillarColor
                        )
                    }
                }
                VisualMetaphorType.PIPELINE -> {
                    pipelineData?.let { data ->
                        PipelineVisual(
                            data = data,
                            stepIndex = stepIndex,
                            totalSteps = totalSteps,
                            pillarColor = pillarColor
                        )
                    }
                }
                VisualMetaphorType.PYRAMID -> {
                    PyramidVisual(
                        steps = steps,
                        currentStep = stepIndex,
                        pillarColor = pillarColor
                    )
                }
                VisualMetaphorType.NETWORK -> {
                    NetworkVisual(
                        nodes = steps.map { it.label },
                        currentStep = stepIndex,
                        pillarColor = pillarColor
                    )
                }
            }
        }

        // Step indicator - visual dots
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.Center,
            verticalAlignment = Alignment.CenterVertically
        ) {
            steps.forEachIndexed { index, _ ->
                val isActive = index == currentStep
                val isCompleted = index < currentStep
                Box(
                    modifier = Modifier
                        .size(if (isActive) 12.dp else 8.dp)
                        .clip(CircleShape)
                        .animateContentSize()
                        .background(
                            if (isActive) pillarColor
                            else if (isCompleted) pillarColor.copy(alpha = 0.6f)
                            else palette.borderStroke.copy(alpha = 0.4f)
                        )
                ) { }
                Spacer(Modifier.width(6.dp))
            }
        }

        // Key insight reveal card
        AnimatedVisibility(
            visible = showInsight,
            enter = fadeIn(tween(300)) + slideInVertically(
                animationSpec = spring(dampingRatio = 0.8f, stiffness = 200f)
            ) { it / 2 },
            exit = fadeOut(tween(200)) + slideOutVertically(tween(200)) { -it / 2 }
        ) {
            Surface(
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(20.dp),
                color = pillarColor.copy(alpha = 0.1f),
                border = BorderStroke(1.5.dp, pillarColor.copy(alpha = 0.5f))
            ) {
                Column(
                    modifier = Modifier.padding(20.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Box(
                            modifier = Modifier.size(32.dp).clip(CircleShape),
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
                            text = "DER KERN-GEDANKE",
                            style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                            color = pillarColor
                        )
                    }
                    Text(
                        text = keyInsight,
                        style = MaterialTheme.typography.bodyLarge.copy(fontWeight = FontWeight.Medium),
                        color = palette.imprintStageText
                    )
                }
            }
        }

        // Navigation controls
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            // Previous
            if (currentStep > 0) {
                Surface(
                    modifier = Modifier
                        .height(48.dp)
                        .padding(horizontal = 16.dp)
                        .clip(RoundedCornerShape(99.dp))
                        .clickable { currentStep-- },
                    color = palette.cardSurface,
                    border = BorderStroke(1.dp, palette.borderStroke)
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 16.dp, vertical = 8.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        Icon(Icons.Rounded.ArrowForward, contentDescription = null, tint = palette.textSecondary, modifier = Modifier.size(18.dp).graphicsLayer(rotationZ = 180f))
                        Text("Zurück", style = MaterialTheme.typography.labelMedium, color = palette.textSecondary)
                    }
                }
            } else {
                Spacer(Modifier.width(100.dp))
            }

            // Insight toggle / Next
            if (currentStep < totalSteps - 1) {
                Surface(
                    modifier = Modifier
                        .height(48.dp)
                        .padding(horizontal = 16.dp)
                        .clip(RoundedCornerShape(99.dp))
                        .clickable { currentStep++ },
                    color = pillarColor,
                    border = BorderStroke(1.dp, pillarColor)
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 16.dp, vertical = 8.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        Text("Weiter", style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold), color = contentColorOnAccent(pillarColor))
                        Icon(Icons.AutoMirrored.Rounded.ArrowForward, contentDescription = null, tint = contentColorOnAccent(pillarColor), modifier = Modifier.size(18.dp))
                    }
                }
            } else if (!showInsight) {
                // Reveal insight on final step
                Surface(
                    modifier = Modifier
                        .height(48.dp)
                        .padding(horizontal = 16.dp)
                        .clip(RoundedCornerShape(99.dp))
                        .clickable { showInsight = true },
                    color = AmberGold
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 16.dp, vertical = 8.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        Icon(Icons.Rounded.PlayCircle, contentDescription = null, tint = contentColorOnAccent(AmberGold), modifier = Modifier.size(18.dp))
                        Text("Insight enthüllen", style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold), color = contentColorOnAccent(AmberGold))
                    }
                }
            } else {
                // Complete
                Surface(
                    modifier = Modifier
                        .height(48.dp)
                        .padding(horizontal = 16.dp)
                        .clip(RoundedCornerShape(99.dp))
                        .clickable { onSceneComplete() },
                    color = pillarColor
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 16.dp, vertical = 8.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        Icon(Icons.Rounded.CheckCircle, contentDescription = null, tint = contentColorOnAccent(pillarColor), modifier = Modifier.size(18.dp))
                        Text("Verstanden", style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold), color = contentColorOnAccent(pillarColor))
                    }
                }
            }
        }
    }
}

/**
 * Scene header with illustration
 */
@Composable
private fun VisualSceneHeader(
    sceneType: VisualSceneType,
    title: String,
    pillarColor: Color,
    progress: Float
) {
    val palette = LocalVibePalette.current
    val illustrationRes = visualIllustrationResFor(sceneType)

    Box(
        modifier = Modifier
            .fillMaxWidth()
            .height(180.dp)
            .clip(RoundedCornerShape(24.dp))
    ) {
        Image(
            painter = painterResource(id = illustrationRes),
            contentDescription = sceneType.name,
            contentScale = ContentScale.Crop,
            modifier = Modifier.fillMaxSize()
        )
        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(
                    Brush.verticalGradient(
                        listOf(
                            palette.imprintStageBg.copy(alpha = 0.1f),
                            palette.imprintStageBg.copy(alpha = 0.4f),
                            palette.imprintStageBg.copy(alpha = 0.9f)
                        )
                    )
                )
        )

        // Top badge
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
                    text = sceneType.displayName.uppercase(),
                    style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                    color = contentColorOnAccent(pillarColor),
                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp)
                )
            }

            // Progress ring
            Box(
                modifier = Modifier.size(44.dp),
                contentAlignment = Alignment.Center
            ) {
                Canvas(modifier = Modifier.fillMaxSize()) {
                    val strokeWidth = 3.dp.toPx()
                    val radius = (size.minDimension - strokeWidth) / 2f
                    val center = Offset(size.width / 2f, size.height / 2f)
                    drawArc(
                        color = palette.elevatedSurface,
                        startAngle = -90f,
                        sweepAngle = 360f,
                        useCenter = false,
                        style = Stroke(width = strokeWidth, cap = StrokeCap.Round)
                    )
                    drawArc(
                        color = pillarColor,
                        startAngle = -90f,
                        sweepAngle = 360f * progress,
                        useCenter = false,
                        style = Stroke(width = strokeWidth, cap = StrokeCap.Round)
                    )
                }
                Text(
                    text = "${(progress * 100).toInt()}%",
                    style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                    color = palette.textPrimary
                )
            }
        }

        // Title at bottom
        Column(
            modifier = Modifier
                .align(Alignment.BottomStart)
                .padding(horizontal = 20.dp, vertical = 16.dp)
        ) {
            Text(
                text = title,
                style = MaterialTheme.typography.titleLarge.copy(fontWeight = FontWeight.Bold),
                color = palette.imprintStageText,
                maxLines = 2
            )
        }
    }
}

/**
 * Transform flow visual - shows before/after with animated transition
 */
@Composable
private fun TransformFlowVisual(
    transform: BeforeAfterTransform,
    stepIndex: Int,
    totalSteps: Int,
    pillarColor: Color
) {
    val palette = LocalVibePalette.current
    val inf = rememberInfiniteTransition(label = "transformPulse")
    val pulseY by inf.animateFloat(
        initialValue = 0.1f,
        targetValue = 0.9f,
        animationSpec = infiniteRepeatable(tween(1500, easing = androidx.compose.animation.core.LinearEasing), RepeatMode.Restart),
        label = "pulseDot"
    )

    Column(
        modifier = Modifier.fillMaxWidth(),
        verticalArrangement = Arrangement.spacedBy(16.dp)
    ) {
        // BEFORE block
        Surface(
            modifier = Modifier.fillMaxWidth(),
            shape = RoundedCornerShape(16.dp),
            color = palette.warningRed.copy(alpha = 0.08f),
            border = BorderStroke(1.dp, palette.warningRed.copy(alpha = 0.4f))
        ) {
            Column(
                modifier = Modifier.padding(16.dp),
                verticalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    Text("B2 FORMALEBEN", style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold), color = palette.warningRed)
                    Box(
                        modifier = Modifier
                            .width(32.dp)
                            .height(2.dp)
                            .background(palette.warningRed.copy(alpha = 0.4f))
                    )
                    Text(transform.beforeLabel, style = MaterialTheme.typography.labelSmall, color = palette.textSecondary)
                }
                Text(
                    text = "„${transform.before}“",
                    style = MaterialTheme.typography.bodyLarge.copy(fontWeight = FontWeight.Medium),
                    color = palette.textPrimary
                )
            }
        }

        // Animated transition arrow
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .height(60.dp)
                .padding(horizontal = 20.dp),
            contentAlignment = Alignment.Center
        ) {
            Canvas(modifier = Modifier.fillMaxSize()) {
                val midX = size.width / 2f
                // Main line
                drawLine(
                    color = palette.secondaryAccent.copy(alpha = 0.5f),
                    start = Offset(midX, 0f),
                    end = Offset(midX, size.height - 40.dp.toPx()),
                    strokeWidth = 3.dp.toPx(),
                    cap = StrokeCap.Round
                )
                // Pulsing dot
                drawCircle(
                    color = pillarColor,
                    radius = 5.dp.toPx(),
                    center = Offset(midX, size.height * pulseY)
                )
            }
            // Transformation label
            Surface(
                modifier = Modifier
                    .align(Alignment.Center)
                    .padding(horizontal = 12.dp),
                shape = RoundedCornerShape(99.dp),
                color = palette.secondaryAccent
            ) {
                Text(
                    text = transform.transformationLabel,
                    style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                    color = contentColorOnAccent(palette.secondaryAccent),
                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp)
                )
            }
        }

        // AFTER block
        Surface(
            modifier = Modifier.fillMaxWidth(),
            shape = RoundedCornerShape(16.dp),
            color = palette.tertiaryAccent.copy(alpha = 0.1f),
            border = BorderStroke(1.5.dp, palette.tertiaryAccent.copy(alpha = 0.5f))
        ) {
            Column(
                modifier = Modifier.padding(16.dp),
                verticalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    Text("C1 NOMINALSTIL", style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold), color = palette.tertiaryAccent)
                    Box(
                        modifier = Modifier
                            .width(32.dp)
                            .height(2.dp)
                            .background(palette.tertiaryAccent.copy(alpha = 0.4f))
                    )
                    Text(transform.afterLabel, style = MaterialTheme.typography.labelSmall, color = palette.textSecondary)
                }
                Text(
                    text = "„${transform.after}“",
                    style = MaterialTheme.typography.bodyLarge.copy(fontWeight = FontWeight.Bold),
                    color = palette.textPrimary
                )
            }
        }

        // Step-specific detail
        if (stepIndex < transform.steps.size) {
            val detail = transform.steps[stepIndex]
            Surface(
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(14.dp),
                color = palette.cardSurface,
                border = BorderStroke(1.dp, pillarColor.copy(alpha = 0.3f))
            ) {
                Column(
                    modifier = Modifier.padding(16.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Box(
                            modifier = Modifier.size(28.dp).clip(CircleShape),
                            contentAlignment = Alignment.Center
                        ) {
                            Text(
                                text = "${stepIndex + 1}",
                                style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                                color = contentColorOnAccent(pillarColor)
                            )
                        }
                        Text(
                            text = detail.title,
                            style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold),
                            color = pillarColor
                        )
                    }
                    Text(detail.description, style = MaterialTheme.typography.bodyMedium, color = palette.textPrimary)
                }
            }
        }
    }
}

/**
 * Spectrum visual - for Konjunktiv spectrum, register spectrums
 */
@Composable
private fun SpectrumVisual(
    data: SpectrumVisualData,
    stepIndex: Int,
    totalSteps: Int,
    pillarColor: Color
) {
    val palette = LocalVibePalette.current

    Column(
        modifier = Modifier.fillMaxWidth(),
        verticalArrangement = Arrangement.spacedBy(16.dp)
    ) {
        // Spectrum track
        Canvas(
            modifier = Modifier
                .fillMaxWidth()
                .height(80.dp)
                .padding(horizontal = 16.dp)
        ) {
            val trackY = size.height / 2f
            val leftX = 20f
            val rightX = size.width - 20f
            val trackWidth = rightX - leftX

            // Background track
            drawLine(
                brush = Brush.horizontalGradient(data.zones.map { it.color }),
                start = Offset(leftX, trackY),
                end = Offset(rightX, trackY),
                strokeWidth = 8.dp.toPx(),
                cap = StrokeCap.Round
            )

            // Zone markers
            data.zones.forEachIndexed { index, zone ->
                val zoneLeft = leftX + trackWidth * zone.start
                val zoneRight = leftX + trackWidth * zone.end
                val zoneCenter = (zoneLeft + zoneRight) / 2

                // Zone highlight if current step
                if (index == stepIndex) {
                    drawLine(
                        color = zone.color.copy(alpha = 0.6f),
                        start = Offset(zoneLeft, trackY),
                        end = Offset(zoneRight, trackY),
                        strokeWidth = 14.dp.toPx(),
                        cap = StrokeCap.Round
                    )
                }

                // Zone label
                // Zone marker dot
                drawCircle(
                    color = if (index == stepIndex) zone.color else zone.color.copy(alpha = 0.5f),
                    radius = if (index == stepIndex) 10.dp.toPx() else 6.dp.toPx(),
                    center = Offset(zoneCenter, trackY)
                )
            }

            // Current position indicator
            if (stepIndex < data.zones.size) {
                val zone = data.zones[stepIndex]
                val zoneCenter = leftX + trackWidth * (zone.start + zone.end) / 2
                drawCircle(
                    color = palette.imprintStageBg,
                    radius = 14.dp.toPx(),
                    center = Offset(zoneCenter, trackY)
                )
                drawCircle(
                    color = zone.color,
                    radius = 8.dp.toPx(),
                    center = Offset(zoneCenter, trackY)
                )
            }
        }

        // Current zone detail
        if (stepIndex < data.zones.size) {
            val zone = data.zones[stepIndex]
            Surface(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp),
                shape = RoundedCornerShape(16.dp),
                color = zone.color.copy(alpha = 0.1f),
                border = BorderStroke(1.5.dp, zone.color)
            ) {
                Column(
                    modifier = Modifier.padding(20.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Box(
                            modifier = Modifier.size(36.dp).clip(CircleShape),
                            contentAlignment = Alignment.Center
                        ) {
                            Canvas(modifier = Modifier.fillMaxSize()) {
                                drawCircle(color = zone.color, radius = size.width / 2f, center = Offset(size.width / 2f, size.height / 2f))
                                drawCircle(color = contentColorOnAccent(zone.color), radius = size.width / 4f, center = Offset(size.width / 2f, size.height / 2f))
                            }
                        }
                        Column {
                            Text(zone.label, style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold), color = zone.color)
                            Text(zone.description, style = MaterialTheme.typography.bodyMedium, color = palette.textPrimary)
                        }
                    }
                    if (zone.example.isNotBlank()) {
                        Surface(
                            shape = RoundedCornerShape(10.dp),
                            color = palette.imprintStageSurface
                        ) {
                            Row(
                                modifier = Modifier.padding(12.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                Text("„${zone.example}“", style = MaterialTheme.typography.bodyMedium.copy(fontStyle = androidx.compose.ui.text.font.FontStyle.Italic), color = palette.textPrimary)
                            }
                        }
                    }
                }
            }
        }
    }
}

/**
 * Matrix visual - for modal particle matrix, 2x2 comparisons
 */
@Composable
private fun MatrixVisual(
    data: MatrixVisualData,
    stepIndex: Int,
    totalSteps: Int,
    pillarColor: Color
) {
    val palette = LocalVibePalette.current

    Column(
        modifier = Modifier.fillMaxWidth(),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        // Matrix grid
        androidx.compose.foundation.layout.Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp),
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            data.cells.forEachIndexed { rowIndex, row ->
                Column(
                    modifier = Modifier.weight(1f),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    row.forEachIndexed { colIndex, cell ->
                        val isCurrent = stepIndex == (rowIndex * row.size + colIndex)
                        Surface(
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(80.dp)
                                .clip(RoundedCornerShape(14.dp))
                                .background(if (isCurrent) cell.color.copy(alpha = 0.2f) else cell.color.copy(alpha = 0.08f))
                                .border(if (isCurrent) 2.dp else 1.dp, if (isCurrent) cell.color else palette.borderStroke, RoundedCornerShape(14.dp)),
                            shape = RoundedCornerShape(14.dp)
                        ) {
                            Column(
                                modifier = Modifier
                                    .fillMaxSize()
                                    .padding(12.dp),
                                verticalArrangement = Arrangement.spacedBy(4.dp),
                                horizontalAlignment = Alignment.CenterHorizontally
                            ) {
                                Text(cell.label, style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold), color = cell.color)
                                Text(cell.description, style = MaterialTheme.typography.bodySmall, color = palette.textPrimary, textAlign = TextAlign.Center, maxLines = 2)
                            }
                        }
                    }
                }
            }
        }

        // Current cell detail
        if (stepIndex < data.cells.flatMap { it }.size) {
            val flatCells = data.cells.flatMap { it }
            val cell = flatCells[stepIndex]
            Surface(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp),
                shape = RoundedCornerShape(16.dp),
                color = cell.color.copy(alpha = 0.12f),
                border = BorderStroke(1.5.dp, cell.color)
            ) {
                Column(
                    modifier = Modifier.padding(20.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Text(cell.detailTitle, style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold), color = cell.color)
                    Text(cell.detailDescription, style = MaterialTheme.typography.bodyMedium, color = palette.textPrimary)
                    if (cell.example.isNotBlank()) {
                        Surface(shape = RoundedCornerShape(10.dp), color = palette.imprintStageSurface) {
                            Row(modifier = Modifier.padding(12.dp)) {
                                Text("„${cell.example}“", style = MaterialTheme.typography.bodyMedium.copy(fontStyle = androidx.compose.ui.text.font.FontStyle.Italic), color = palette.textPrimary)
                            }
                        }
                    }
                }
            }
        }
    }
}

/**
 * Pipeline visual - for Tekamolo, sentence bracket flow
 */
@Composable
private fun PipelineVisual(
    data: PipelineVisualData,
    stepIndex: Int,
    totalSteps: Int,
    pillarColor: Color
) {
    val palette = LocalVibePalette.current

    Column(
        modifier = Modifier.fillMaxWidth(),
        verticalArrangement = Arrangement.spacedBy(16.dp)
    ) {
        // Pipeline stages
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp),
            horizontalArrangement = Arrangement.spacedBy(4.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            data.stages.forEachIndexed { index, stage ->
                val isCurrent = index == stepIndex
                val isCompleted = index < stepIndex

                Column(
                    modifier = Modifier
                        .weight(1f)
                        .padding(vertical = 8.dp),
                    horizontalAlignment = Alignment.CenterHorizontally
                ) {
                    // Stage block
                    Surface(
                        modifier = Modifier
                            .width(70.dp)
                            .height(70.dp)
                            .clip(RoundedCornerShape(14.dp))
                            .background(if (isCurrent) stage.color else if (isCompleted) stage.color.copy(alpha = 0.6f) else palette.elevatedSurface)
                            .border(if (isCurrent) 2.dp else 1.dp, if (isCurrent) stage.color else palette.borderStroke, RoundedCornerShape(14.dp)),
                        shape = RoundedCornerShape(14.dp)
                    ) {
                        Column(
                            modifier = Modifier.fillMaxSize(),
                            verticalArrangement = Arrangement.Center,
                            horizontalAlignment = Alignment.CenterHorizontally
                        ) {
                            Text(stage.icon, style = MaterialTheme.typography.titleLarge, color = if (isCurrent || isCompleted) contentColorOnAccent(stage.color) else palette.textSecondary)
                            Text(stage.shortLabel, style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold), color = if (isCurrent || isCompleted) contentColorOnAccent(stage.color) else palette.textSecondary)
                        }
                    }

                    // Connection line (except last)
                    if (index < data.stages.lastIndex) {
                        Box(
                            modifier = Modifier
                                .width(16.dp)
                                .height(4.dp)
                                .background(if (isCompleted) stage.color.copy(alpha = 0.6f) else palette.borderStroke.copy(alpha = 0.4f))
                                .align(Alignment.CenterHorizontally)
                        ) { }
                    }
                }
            }
        }

        // Current stage detail
        if (stepIndex < data.stages.size) {
            val stage = data.stages[stepIndex]
            Surface(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp),
                shape = RoundedCornerShape(16.dp),
                color = stage.color.copy(alpha = 0.12f),
                border = BorderStroke(1.5.dp, stage.color)
            ) {
                Column(
                    modifier = Modifier.padding(20.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Box(
                            modifier = Modifier.size(40.dp).clip(CircleShape),
                            contentAlignment = Alignment.Center
                        ) {
                            Text(stage.icon, style = MaterialTheme.typography.titleLarge)
                        }
                        Column {
                            Text(stage.label, style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold), color = stage.color)
                            Text(stage.description, style = MaterialTheme.typography.bodyMedium, color = palette.textPrimary)
                        }
                    }

                    // Examples
                    FlowRow(
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        stage.examples.forEach { example ->
                            Surface(
                                shape = RoundedCornerShape(10.dp),
                                color = palette.imprintStageSurface,
                                border = BorderStroke(1.dp, stage.color.copy(alpha = 0.4f))
                            ) {
                                Row(modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp)) {
                                    Text("„$example“", style = MaterialTheme.typography.bodySmall, color = palette.textPrimary)
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}

/**
 * Pyramid visual - for argument pyramid, rhetoric layers
 */
@Composable
private fun PyramidVisual(
    steps: List<VisualMetaphorStep>,
    currentStep: Int,
    pillarColor: Color
) {
    val palette = LocalVibePalette.current

    Column(
        modifier = Modifier.fillMaxWidth(),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        steps.forEachIndexed { index, step ->
            val isCurrent = index == currentStep
            val isCompleted = index < currentStep
            val widthFraction = 0.5f + (steps.size - 1 - index) * 0.1f

            Surface(
                modifier = Modifier
                    .fillMaxWidth(widthFraction)
                    .padding(horizontal = 16.dp),
                shape = RoundedCornerShape(14.dp),
                color = when {
                    isCurrent -> pillarColor.copy(alpha = 0.15f)
                    isCompleted -> palette.tertiaryAccent.copy(alpha = 0.12f)
                    else -> palette.elevatedSurface.copy(alpha = 0.5f)
                },
                border = BorderStroke(
                    if (isCurrent) 2.dp else 1.dp,
                    if (isCurrent) pillarColor else if (isCompleted) palette.tertiaryAccent else palette.borderStroke
                )
            ) {
                Column(
                    modifier = Modifier.padding(horizontal = 16.dp, vertical = 12.dp),
                    verticalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    Row(
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(step.label, style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold), color = if (isCurrent) pillarColor else if (isCompleted) palette.tertiaryAccent else palette.textSecondary)
                        if (isCurrent) {
                            Box(
                                modifier = Modifier.size(8.dp).clip(CircleShape),
                                contentAlignment = Alignment.Center
                            ) {
                                Canvas(modifier = Modifier.fillMaxSize()) {
                                    drawCircle(color = pillarColor, radius = size.width / 2f, center = Offset(size.width / 2f, size.height / 2f))
                                }
                            }
                        }
                    }
                    Text(step.description, style = MaterialTheme.typography.bodySmall, color = palette.textPrimary, maxLines = 2)
                }
            }
        }
    }
}

/**
 * Network visual - for collocation networks
 */
@Composable
private fun NetworkVisual(
    nodes: List<String>,
    currentStep: Int,
    pillarColor: Color
) {
    val palette = LocalVibePalette.current

    Column(
        modifier = Modifier.fillMaxWidth(),
        verticalArrangement = Arrangement.spacedBy(16.dp)
    ) {
        // Central node
        Surface(
            modifier = Modifier
                .fillMaxWidth()
                .height(100.dp)
                .padding(horizontal = 16.dp),
            shape = RoundedCornerShape(16.dp),
            color = palette.cardSurface,
            border = BorderStroke(1.dp, palette.borderStroke)
        ) {
            Box(
                modifier = Modifier.fillMaxSize(),
                contentAlignment = Alignment.Center
            ) {
                // Draw connections to surrounding nodes
                Canvas(modifier = Modifier.fillMaxSize()) {
                    val center = Offset(size.width / 2f, size.height / 2f)
                    val radius = size.minDimension * 0.35f

                    nodes.forEachIndexed { index, node ->
                        val angle = (-PI / 2.0 + index * (2 * PI / nodes.size)).toFloat()
                        val endX = center.x + radius * cos(angle)
                        val endY = center.y + radius * sin(angle)

                        drawLine(
                            color = if (index == currentStep) pillarColor else palette.borderStroke.copy(alpha = 0.4f),
                            start = center,
                            end = Offset(endX, endY),
                            strokeWidth = if (index == currentStep) 3.dp.toPx() else 1.5.dp.toPx(),
                            cap = StrokeCap.Round
                        )

                        // Peripheral node
                        drawCircle(
                            color = if (index == currentStep) pillarColor else palette.elevatedSurface,
                            radius = 24.dp.toPx(),
                            center = Offset(endX, endY)
                        )
                        drawCircle(
                            color = if (index == currentStep) contentColorOnAccent(pillarColor) else pillarColor,
                            radius = 20.dp.toPx(),
                            center = Offset(endX, endY)
                        )
                    }

                    // Central node
                    drawCircle(
                        color = palette.primaryAccent,
                        radius = 32.dp.toPx(),
                        center = center
                    )
                }

                // Central label
                Text(
                    text = "KERN\nNOMEN",
                    style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                    color = contentColorOnAccent(palette.primaryAccent),
                    textAlign = TextAlign.Center
                )
            }
        }

        // Current node detail
        if (currentStep < nodes.size) {
            val node = nodes[currentStep]
            Surface(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp),
                shape = RoundedCornerShape(16.dp),
                color = pillarColor.copy(alpha = 0.12f),
                border = BorderStroke(1.5.dp, pillarColor)
            ) {
                Column(
                    modifier = Modifier.padding(20.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Box(
                            modifier = Modifier.size(40.dp).clip(CircleShape),
                            contentAlignment = Alignment.Center
                        ) {
                            Text(
                                text = "${currentStep + 1}",
                                style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Bold),
                                color = contentColorOnAccent(pillarColor)
                            )
                        }
                        Text(node, style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold), color = pillarColor)
                    }
                    Text("Kollokation mit dem Kern-Nomen", style = MaterialTheme.typography.bodyMedium, color = palette.textPrimary)
                }
            }
        }
    }
}

// ============================================================
// Data Classes for Visual Metaphors
// ============================================================

enum class VisualMetaphorType {
    TRANSFORM_FLOW,  // Before/After transformation (Nominalisierung)
    SPECTRUM,        // Spectrum/gradient (Konjunktiv, Register)
    MATRIX,          // 2x2 or 4-quadrant (Modalpartikeln)
    PIPELINE,        // Linear flow (Tekamolo, Satzklammer)
    PYRAMID,         // Layered argument (Rhetorik)
    NETWORK          // Hub and spoke (Kollokationen)
}

data class VisualMetaphor(
    val type: VisualMetaphorType,
    val steps: List<VisualMetaphorStep>
)

data class VisualMetaphorStep(
    val label: String,
    val description: String,
    val icon: String = "",
    val color: Color = MaterialTheme.colorScheme.primary
)

data class BeforeAfterTransform(
    val before: String,
    val after: String,
    val beforeLabel: String,
    val afterLabel: String,
    val transformationLabel: String,
    val steps: List<TransformStep>
)

data class TransformStep(
    val title: String,
    val description: String
)

data class SpectrumVisualData(
    val zones: List<SpectrumZone>
)

data class SpectrumZone(
    val label: String,
    val description: String,
    val example: String,
    val color: Color,
    val start: Float, // 0-1
    val end: Float    // 0-1
)

data class MatrixVisualData(
    val cells: List<List<MatrixCell>>
)

data class MatrixCell(
    val label: String,
    val description: String,
    val color: Color,
    val detailTitle: String = "",
    val detailDescription: String = "",
    val example: String = ""
)

data class PipelineVisualData(
    val stages: List<PipelineStage>
)

data class PipelineStage(
    val label: String,
    val shortLabel: String,
    val description: String,
    val icon: String,
    val color: Color,
    val examples: List<String>
)

// Helper function for scene illustrations
fun visualIllustrationResFor(sceneType: VisualSceneType): Int {
    return when (sceneType) {
        VisualSceneType.RECEIPT_REGISTER_MORPH -> R.drawable.img_visual_kasse_alltag
        VisualSceneType.MULTI_SPEAKER_TABLE -> R.drawable.img_visual_swabia_roundtable
        VisualSceneType.PARTICLE_TONE_DIAL -> R.drawable.img_visual_swabia_roundtable
        VisualSceneType.WAVEFORM_RADAR -> R.drawable.img_visual_swabia_roundtable
        VisualSceneType.POWERTRAIN_SIGNAL_FLOW -> R.drawable.img_amg_911_cockpit
        VisualSceneType.FUNINO_PITCH_SPLIT -> R.drawable.img_bvb_yellow_pitch
        else -> R.drawable.img_visual_kasse_alltag
    }
}

enum class VisualSceneType {
    RECEIPT_REGISTER_MORPH,
    MULTI_SPEAKER_TABLE,
    PARTICLE_TONE_DIAL,
    WAVEFORM_RADAR,
    POWERTRAIN_SIGNAL_FLOW,
    FUNINO_PITCH_SPLIT
}

fun VisualSceneType.displayName: String = when (this) {
    RECEIPT_REGISTER_MORPH -> "Kasse & Alltag"
    MULTI_SPEAKER_TABLE -> "Runde Tisch"
    PARTICLE_TONE_DIAL -> "Partikel Ton"
    WAVEFORM_RADAR -> "Sprach Radar"
    POWERTRAIN_SIGNAL_FLOW -> "Antriebsstrang"
    FUNINO_PITCH_SPLIT -> "FUNiño Platz"
    else -> "Fachkontext"
}