package com.example.ui.screens

import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.animateContentSize
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInHorizontally
import androidx.compose.animation.slideOutHorizontally
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.BorderStroke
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
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowForward
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.Pause
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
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
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.font.FontStyle
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import kotlinx.coroutines.launch
import com.example.domain.model.C1Pillar
import com.example.domain.model.VisualLessonModule
import com.example.domain.model.VisualSlide
import com.example.ui.components.ImprintMentalModelCanvas
import com.example.ui.components.VisualConceptInfographic
import com.example.ui.theme.AppVibeTheme
import com.example.ui.theme.LocalVibePalette
import com.example.ui.theme.contentColorOnAccent
import com.example.ui.theme.paletteForVibe
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.sin

/**
 * Visual-First Lesson Module Screen - Imprint/Headway Style
 *
 * Presents C1 grammar concepts as immersive visual stories with:
 * - Full-screen illustrated scenes per concept
 * - Animated diagram sequences with minimal text
 * - Interactive visual metaphors (not text explanations)
 * - Theme-specific visual identity (Porsche/AMG/EQ/BVB)
 * - Progress as visual journey, not percentage bars
 */
@Composable
fun VisualLessonModuleScreen(
    module: VisualLessonModule,
    onComplete: () -> Unit,
    onExit: () -> Unit,
    modifier: Modifier = Modifier
) {
    val palette = LocalVibePalette.current
    val haptic = LocalHapticFeedback.current
    val themeSpec = paletteForVibe(AppVibeTheme.valueOf(module.pillar.name)) // Approximate theme mapping
    val pillarColor = com.example.ui.components.pillarAccentColor(module.pillar)

    var currentSlideIndex by remember { mutableIntStateOf(0) }
    var showInsight by remember { mutableStateOf(false) }
    var insightExpanded by remember { mutableStateOf(false) }
    val scrollState = rememberScrollState()
    val scrollScope = rememberCoroutineScope()

    val slide = module.slides[currentSlideIndex]
    val totalSlides = module.slides.size
    val progress = (currentSlideIndex + 1).toFloat() / totalSlides

    val animatedProgress by animateFloatAsState(
        targetValue = progress,
        animationSpec = spring(dampingRatio = Spring.DampingRatioMediumBouncy, stiffness = Spring.StiffnessLow),
        label = "lessonProgress"
    )

    // Auto-advance after viewing insight
    LaunchedEffect(showInsight) {
        if (showInsight) {
            // Brief pause then auto-advance or wait for user
        }
    }

    fun goToNextSlide() {
        haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
        if (currentSlideIndex < totalSlides - 1) {
            currentSlideIndex++
            showInsight = false
            insightExpanded = false
            scrollScope.launch { scrollState.scrollTo(0) }
        } else {
            onComplete()
        }
    }

    fun goToPreviousSlide() {
        haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
        if (currentSlideIndex > 0) {
            currentSlideIndex--
            showInsight = false
            insightExpanded = false
            scrollScope.launch { scrollState.scrollTo(0) }
        }
    }

    DisposableEffect(Unit) {
        onDispose { }
    }

    Box(modifier = modifier.fillMaxSize()) {
        // Theme-specific ambient backdrop
        SessionAmbientBackdrop(palette = palette, pillarColor = pillarColor)

        Column(modifier = Modifier.fillMaxSize()) {
            // Minimal top bar with visual progress
            VisualLessonTopBar(
                module = module,
                currentSlide = currentSlideIndex + 1,
                totalSlides = totalSlides,
                animatedProgress = animatedProgress,
                pillarColor = pillarColor,
                onClose = { haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove); onExit() }
            )

            // Main visual content area - full screen immersive
            Column(
                modifier = Modifier
                    .weight(1f)
                    .fillMaxWidth()
                    .verticalScroll(scrollState)
                    .padding(bottom = 100.dp), // Space for bottom controls
                verticalArrangement = Arrangement.spacedBy(0.dp)
            ) {
                VisualSlideScene(
                    slide = slide,
                    module = module,
                    pillarColor = pillarColor,
                    onInsightToggle = { showInsight = !showInsight },
                    insightExpanded = insightExpanded,
                    onInsightExpand = { insightExpanded = !insightExpanded }
                )
            }

            // Bottom navigation - visual, minimal
            VisualLessonBottomNav(
                currentIndex = currentSlideIndex,
                totalSlides = totalSlides,
                pillarColor = pillarColor,
                showInsight = showInsight,
                onPrevious = { if (currentSlideIndex > 0) goToPreviousSlide() },
                onNext = { goToNextSlide() },
                onInsightToggle = { showInsight = !showInsight }
            )
        }
    }
}

/**
 * Theme-specific ambient backdrop matching the 4 visual identities
 */
@Composable
private fun SessionAmbientBackdrop(
    palette: com.example.ui.theme.VibePalette,
    pillarColor: Color,
    modifier: Modifier = Modifier
) {
    Box(modifier = modifier.fillMaxSize()) {
        when {
            pillarColor == palette.primaryAccent && palette.primaryAccent == Color(0xFFC8102E) -> {
                // Porsche 911 - Track telemetry grid
                TrackTelemetryGrid(palette = palette)
            }
            pillarColor == palette.primaryAccent && palette.primaryAccent == Color(0xFFFF2440) -> {
                // AMG - Dyno graph
                DynoGraphBackdrop(palette = palette)
            }
            pillarColor == palette.primaryAccent && palette.primaryAccent == Color(0xFF2DE6D3) -> {
                // EQ - Energy flow
                EnergyFlowBackdrop(palette = palette)
            }
            pillarColor == palette.primaryAccent && palette.primaryAccent == Color(0xFFFFD52A) -> {
                // BVB - Pitch zones
                PitchZonesBackdrop(palette = palette)
            }
            else -> {
                // Default subtle gradient
                Box(
                    modifier = Modifier.fillMaxSize(),
                    contentAlignment = Alignment.Center
                ) {
                    androidx.compose.foundation.Canvas(modifier = Modifier.fillMaxSize()) {
                        drawRect(
                            brush = Brush.verticalGradient(
                                listOf(
                                    palette.canvasBg,
                                    palette.canvasBg.copy(alpha = 0.95f),
                                    palette.canvasBg
                                )
                            )
                        )
                    }
                }
            }
        }

        // Subtle vignette
        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(
                    Brush.radialGradient(
                        colors = listOf(
                            Color.Transparent,
                            palette.canvasBg.copy(alpha = 0.15f),
                            palette.canvasBg.copy(alpha = 0.35f)
                        ),
                        center = Offset(300f, 180f),
                        radius = 600f
                    )
                )
        )
    }
}

/**
 * Top bar with visual progress indicator
 */
@Composable
private fun VisualLessonTopBar(
    module: VisualLessonModule,
    currentSlide: Int,
    totalSlides: Int,
    animatedProgress: Float,
    pillarColor: Color,
    onClose: () -> Unit
) {
    val palette = LocalVibePalette.current

    Surface(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(bottomStart = 24.dp, bottomEnd = 24.dp),
        color = palette.imprintStageSurface.copy(alpha = 0.92f),
        border = BorderStroke(1.dp, palette.borderStroke.copy(alpha = 0.3f))
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp, vertical = 12.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                IconButton(
                    onClick = onClose,
                    modifier = Modifier.size(44.dp)
                ) {
                    Icon(
                        imageVector = Icons.Rounded.Close,
                        contentDescription = "Lektion verlassen",
                        tint = palette.textPrimary
                    )
                }

                Column(
                    modifier = Modifier.weight(1f),
                    horizontalAlignment = Alignment.CenterHorizontally
                ) {
                    Text(
                        text = module.pillar.shortLabel.uppercase(),
                        style = MaterialTheme.typography.labelSmall.copy(
                            fontWeight = FontWeight.Bold,
                            letterSpacing = 1.2.sp
                        ),
                        color = pillarColor
                    )
                    Text(
                        text = module.title,
                        style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
                        color = palette.imprintStageText,
                        maxLines = 1,
                        textAlign = TextAlign.Center,
                        overflow = TextOverflow.Ellipsis
                    )
                }

                // Visual progress ring
                Box(
                    modifier = Modifier.size(48.dp),
                    contentAlignment = Alignment.Center
                ) {
                    androidx.compose.foundation.Canvas(modifier = Modifier.fillMaxSize()) {
                        val strokeWidth = 4.dp.toPx()
                        val radius = (size.minDimension - strokeWidth) / 2f
                        val center = Offset(size.width / 2f, size.height / 2f)

                        // Track
                        drawArc(
                            color = palette.elevatedSurface,
                            startAngle = -90f,
                            sweepAngle = 360f,
                            useCenter = false,
                            style = Stroke(width = strokeWidth, cap = StrokeCap.Round)
                        )
                        // Progress
                        drawArc(
                            color = pillarColor,
                            startAngle = -90f,
                            sweepAngle = 360f * animatedProgress,
                            useCenter = false,
                            style = Stroke(width = strokeWidth, cap = StrokeCap.Round)
                        )
                    }
                    Text(
                        text = "$currentSlide/$totalSlides",
                        style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                        color = palette.textPrimary
                    )
                }
            }
        }
    }
}

/**
 * Full-screen visual slide scene - the core Imprint-style experience
 */
@Composable
private fun VisualSlideScene(
    slide: VisualSlide,
    module: VisualLessonModule,
    pillarColor: Color,
    onInsightToggle: () -> Unit,
    insightExpanded: Boolean,
    onInsightExpand: () -> Unit
) {
    val palette = LocalVibePalette.current

    Column(
        modifier = Modifier.fillMaxWidth(),
        verticalArrangement = Arrangement.spacedBy(0.dp)
    ) {
        // Hero Visual Area - Full width, immersive
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .height(320.dp)
        ) {
            // Main visual diagram - large, animated, central
            VisualConceptInfographic(
                diagramType = slide.diagramType,
                formulaBefore = slide.formulaBefore,
                formulaAfter = slide.formulaAfter,
                highlightRule = slide.highlightRule,
                modifier = Modifier
                    .fillMaxSize()
                    .padding(horizontal = 16.dp, vertical = 12.dp)
            )
        }

        // Key Insight Card - Expandable, visually prominent
        AnimatedVisibility(
            visible = insightExpanded,
            enter = fadeIn(tween(300, easing = FastOutSlowInEasing)) + slideInHorizontally(
                animationSpec = tween(400, easing = FastOutSlowInEasing)
            ) { -it / 4 },
            exit = fadeOut(tween(200)) + slideOutHorizontally(tween(200)) { it / 4 }
        ) {
            Surface(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp, vertical = 8.dp),
                shape = RoundedCornerShape(20.dp),
                color = pillarColor.copy(alpha = 0.12f),
                border = BorderStroke(1.5.dp, pillarColor.copy(alpha = 0.5f))
            ) {
                Column(
                    modifier = Modifier.padding(20.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Box(
                                modifier = Modifier.size(28.dp).clip(androidx.compose.foundation.shape.CircleShape),
                                contentAlignment = Alignment.Center
                            ) {
                                androidx.compose.foundation.Canvas(modifier = Modifier.fillMaxSize()) {
                                    drawCircle(
                                        color = pillarColor,
                                        radius = size.minDimension / 2f,
                                        center = Offset(size.width / 2f, size.height / 2f)
                                    )
                                    drawCircle(
                                        color = contentColorOnAccent(pillarColor),
                                        radius = size.minDimension / 4f,
                                        center = Offset(size.width / 2f, size.height / 2f)
                                    )
                                }
                            }
                            Text(
                                text = "KERN-INSIGHT",
                                style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                                color = pillarColor
                            )
                        }
                        Text(
                            text = slide.slideIndex.toString() + " / " + module.slides.size,
                            style = MaterialTheme.typography.labelSmall,
                            color = palette.textSecondary
                        )
                    }

                    Text(
                        text = slide.keyInsight,
                        style = MaterialTheme.typography.bodyLarge.copy(fontWeight = FontWeight.Medium),
                        color = palette.imprintStageText
                    )

                    // Micro example with audio hint
                    Surface(
                        shape = RoundedCornerShape(14.dp),
                        color = palette.imprintStageSurface,
                        border = BorderStroke(1.dp, pillarColor.copy(alpha = 0.3f))
                    ) {
                        Column(
                            modifier = Modifier.padding(14.dp),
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
                                        .size(24.dp)
                                        .background(pillarColor.copy(alpha = 0.15f))
                                        .clip(androidx.compose.foundation.shape.CircleShape),
                                    contentAlignment = Alignment.Center
                                ) {
                                    Icon(
                                        Icons.Rounded.PlayArrow,
                                        contentDescription = "Beispiel anhören",
                                        tint = pillarColor,
                                        modifier = Modifier.size(14.dp)
                                    )
                                }
                            }
                            Text(
                                text = "„${slide.microExampleDe}“",
                                style = MaterialTheme.typography.bodyMedium.copy(fontWeight = FontWeight.SemiBold, fontStyle = androidx.compose.ui.text.font.FontStyle.Italic),
                                color = palette.textPrimary
                            )
                            Text(
                                text = slide.microExampleGloss,
                                style = MaterialTheme.typography.bodySmall,
                                color = palette.textSecondary
                            )
                        }
                    }

                    // Common trap warning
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
                                Icons.Rounded.PlayArrow, // Warning icon substitute
                                contentDescription = "Stolperstein",
                                tint = palette.warningRed,
                                modifier = Modifier.size(18.dp).padding(top = 2.dp)
                            )
                            Text(
                                text = slide.commonTrap,
                                style = MaterialTheme.typography.bodySmall,
                                color = palette.imprintStageText
                            )
                        }
                    }
                }
            }
        }

        // Insight toggle button - always visible when not expanded
        AnimatedVisibility(
            visible = !insightExpanded,
            enter = fadeIn(tween(300)),
            exit = fadeOut(tween(200))
        ) {
            Surface(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp, vertical = 16.dp)
                    .fillMaxWidth()
                    .clickable { onInsightExpand() },
                shape = RoundedCornerShape(16.dp),
                color = palette.cardSurface,
                border = BorderStroke(1.dp, pillarColor.copy(alpha = 0.3f))
            ) {
                Row(
                    modifier = Modifier.padding(horizontal = 20.dp, vertical = 14.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Box(
                            modifier = Modifier.size(40.dp).clip(androidx.compose.foundation.shape.CircleShape),
                            contentAlignment = Alignment.Center
                        ) {
                            androidx.compose.foundation.Canvas(modifier = Modifier.fillMaxSize()) {
                                val cx = size.width / 2f
                                val cy = size.height / 2f
                                drawCircle(
                                    color = pillarColor.copy(alpha = 0.15f),
                                    radius = cx,
                                    center = Offset(cx, cy)
                                )
                                drawCircle(
                                    color = pillarColor,
                                    radius = cx * 0.5f,
                                    center = Offset(cx, cy)
                                )
                            }
                        }
                        Column(
                            verticalArrangement = Arrangement.spacedBy(2.dp)
                        ) {
                            Text(
                                text = "Insight entdecken",
                                style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold),
                                color = palette.textPrimary
                            )
                            Text(
                                text = "Tippen für den visuellen Kern-Gedanken",
                                style = MaterialTheme.typography.labelSmall,
                                color = palette.textSecondary
                            )
                        }
                    }
                    Icon(
                        Icons.AutoMirrored.Rounded.ArrowForward,
                        contentDescription = "Insight anzeigen",
                        tint = pillarColor,
                        modifier = Modifier.size(24.dp)
                    )
                }
            }
        }
    }
}

/**
 * Bottom navigation with visual slide indicators
 */
@Composable
private fun VisualLessonBottomNav(
    currentIndex: Int,
    totalSlides: Int,
    pillarColor: Color,
    showInsight: Boolean,
    onPrevious: () -> Unit,
    onNext: () -> Unit,
    onInsightToggle: () -> Unit
) {
    val palette = LocalVibePalette.current

    Surface(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 16.dp, vertical = 12.dp)
            .height(80.dp),
        shape = RoundedCornerShape(20.dp),
        color = palette.imprintStageSurface.copy(alpha = 0.95f),
        border = BorderStroke(1.dp, palette.borderStroke.copy(alpha = 0.3f))
    ) {
        Row(
            modifier = Modifier
                .fillMaxSize()
                .padding(horizontal = 16.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            // Previous
            if (currentIndex > 0) {
                IconButton(
                    onClick = onPrevious,
                    modifier = Modifier.size(48.dp)
                ) {
                    Icon(
                        Icons.Rounded.Pause, // Using as back indicator
                        contentDescription = "Zurück",
                        tint = palette.textPrimary
                    )
                }
            } else {
                Spacer(Modifier.size(48.dp))
            }

            // Slide indicator dots - visual journey
            Row(
                modifier = Modifier.weight(1f),
                horizontalArrangement = Arrangement.spacedBy(6.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                (0 until totalSlides).forEach { index ->
                    val isActive = index == currentIndex
                    val isCompleted = index < currentIndex

                    Box(
                        modifier = Modifier
                            .size(if (isActive) 14.dp else 10.dp)
                            .clip(androidx.compose.foundation.shape.CircleShape)
                            .background(
                                if (isActive) pillarColor
                                else if (isCompleted) pillarColor.copy(alpha = 0.6f)
                                else palette.borderStroke.copy(alpha = 0.4f)
                            )
                            .animateContentSize()
                    ) { }
                }
            }

            // Next / Complete
            if (currentIndex < totalSlides - 1) {
                IconButton(
                    onClick = onNext,
                    modifier = Modifier.size(48.dp)
                ) {
                    Icon(
                        Icons.AutoMirrored.Rounded.ArrowForward,
                        contentDescription = "Weiter",
                        tint = pillarColor
                    )
                }
            } else {
                // Final completion button
                Surface(
                    modifier = Modifier
                        .height(40.dp)
                        .padding(horizontal = 16.dp)
                        .clip(androidx.compose.foundation.shape.RoundedCornerShape(99.dp)),
                    color = pillarColor
                ) {
                    androidx.compose.material3.Text(
                        text = "Abschließen",
                        style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                        color = contentColorOnAccent(pillarColor),
                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp)
                    )
                }
            }
        }
    }
}

// ============================================================
// Theme-specific backdrop components (copied from ThemedSessionWrapper)
// ============================================================

@Composable
private fun TrackTelemetryGrid(palette: com.example.ui.theme.VibePalette) {
    androidx.compose.foundation.Canvas(modifier = Modifier.fillMaxSize()) {
        val width = size.width
        val height = size.height
        val strokeWidth = 0.5.dp.toPx()
        val color = palette.heroSecondaryAccent.copy(alpha = 0.06f)
        val gridSpacing = (width / 12).coerceAtLeast(40f)

        for (i in 0..12) {
            val x = i * gridSpacing
            drawLine(
                color = color,
                start = Offset(x, 0f),
                end = Offset(x, height),
                strokeWidth = strokeWidth
            )
        }
        for (i in 1..5) {
            val y = height * i / 6f
            drawLine(
                color = color.copy(alpha = 0.04f),
                start = Offset(0f, y),
                end = Offset(width, y),
                strokeWidth = strokeWidth
            )
        }
        for (i in 1..11) {
            val x = i * gridSpacing
            drawLine(
                color = palette.heroSecondaryAccent.copy(alpha = 0.15f),
                start = Offset(x, 0f),
                end = Offset(x, 30.dp.toPx()),
                strokeWidth = 1.5.dp.toPx()
            )
        }
    }
}

@Composable
private fun DynoGraphBackdrop(palette: com.example.ui.theme.VibePalette) {
    androidx.compose.foundation.Canvas(modifier = Modifier.fillMaxSize()) {
        val width = size.width
        val height = size.height
        val color = palette.primaryAccent.copy(alpha = 0.05f)
        val secondaryColor = palette.secondaryAccent.copy(alpha = 0.04f)

        val path = Path()
        val steps = 20
        for (i in 0..steps) {
            val x = width * i / steps
            val torqueY = height * (0.7f - 0.3f * sin(i * 0.6f + 0.5f))
            if (i == 0) path.moveTo(x, torqueY) else path.lineTo(x, torqueY)
        }
        drawPath(path, color, style = Stroke(1.5.dp.toPx()))

        val powerPath = Path()
        for (i in 0..steps) {
            val x = width * i / steps
            val powerY = height * (0.35f - 0.15f * cos(i * 0.8f))
            if (i == 0) powerPath.moveTo(x, powerY) else powerPath.lineTo(x, powerY)
        }
        drawPath(powerPath, secondaryColor, style = Stroke(1.dp.toPx()))
    }
}

@Composable
private fun EnergyFlowBackdrop(palette: com.example.ui.theme.VibePalette) {
    androidx.compose.foundation.Canvas(modifier = Modifier.fillMaxSize()) {
        val width = size.width
        val height = size.height
        val primaryColor = palette.primaryAccent.copy(alpha = 0.06f)
        val secondaryColor = palette.secondaryAccent.copy(alpha = 0.04f)
        val accentColor = palette.heroSecondaryAccent.copy(alpha = 0.05f)

        for (layer in 0..2) {
            val offset = layer * 80f
            val path = Path()
            val steps = 30
            for (i in 0..steps) {
                val x = width * i / steps
                val amplitude = 40f + layer * 15f
                val y = height * 0.5f + amplitude * sin(i * 0.4f + offset * 0.01f)
                if (i == 0) path.moveTo(x, y) else path.lineTo(x, y)
            }
            val colors = listOf(primaryColor, secondaryColor, accentColor)
            drawPath(path, colors[layer], style = Stroke(1.2.dp.toPx()))
        }

        for (i in 0..8) {
            val x = width * (i + 0.5f) / 9f
            val y = height * (0.3f + 0.4f * sin(i * 0.8f))
            val radius = (3f + 2f * sin(i * 1.2f)).dp.toPx()
            drawCircle(
                color = palette.primaryAccent.copy(alpha = 0.12f),
                center = Offset(x, y),
                radius = radius
            )
        }
    }
}

@Composable
private fun PitchZonesBackdrop(palette: com.example.ui.theme.VibePalette) {
    androidx.compose.foundation.Canvas(modifier = Modifier.fillMaxSize()) {
        val width = size.width
        val height = size.height
        val color = palette.primaryAccent.copy(alpha = 0.04f)
        val accentColor = palette.secondaryAccent.copy(alpha = 0.05f)

        val marginX = width * 0.08f
        val marginY = height * 0.12f
        val pitchWidth = width - 2 * marginX
        val pitchHeight = height - 2 * marginY

        drawCircle(
            color = color,
            center = Offset(width / 2f, height / 2f),
            radius = (pitchWidth * 0.12f).coerceAtMost(60.dp.toPx()),
            style = Stroke(1.dp.toPx())
        )

        drawLine(
            color = color,
            start = Offset(width / 2f, marginY),
            end = Offset(width / 2f, height - marginY),
            strokeWidth = 0.5.dp.toPx()
        )

        val boxWidth = pitchWidth * 0.18f
        val boxHeight = pitchHeight * 0.35f
        val leftBoxX = marginX
        val rightBoxX = width - marginX - boxWidth
        val boxY = (height - boxHeight) / 2f

        val leftPath = Path().apply {
            moveTo(leftBoxX, boxY)
            lineTo(leftBoxX + boxWidth, boxY)
            lineTo(leftBoxX + boxWidth, boxY + boxHeight)
            lineTo(leftBoxX, boxY + boxHeight)
            close()
        }
        drawPath(leftPath, color, style = Stroke(0.8.dp.toPx()))

        val rightPath = Path().apply {
            moveTo(rightBoxX, boxY)
            lineTo(rightBoxX + boxWidth, boxY)
            lineTo(rightBoxX + boxWidth, boxY + boxHeight)
            lineTo(rightBoxX, boxY + boxHeight)
            close()
        }
        drawPath(rightPath, color, style = Stroke(0.8.dp.toPx()))

        drawLine(
            color = accentColor,
            start = Offset(marginX, boxY),
            end = Offset(marginX, boxY + boxHeight),
            strokeWidth = 2.dp.toPx()
        )
        drawLine(
            color = accentColor,
            start = Offset(width - marginX, boxY),
            end = Offset(width - marginX, boxY + boxHeight),
            strokeWidth = 2.dp.toPx()
        )
    }
}