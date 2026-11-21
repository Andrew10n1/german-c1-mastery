package com.example.ui.components

import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.Crossfade
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.shrinkVertically
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.defaultMinSize
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.MenuBook
import androidx.compose.material.icons.rounded.Bolt
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.EditNote
import androidx.compose.material.icons.rounded.ExpandLess
import androidx.compose.material.icons.rounded.ExpandMore
import androidx.compose.material.icons.rounded.GraphicEq
import androidx.compose.material.icons.rounded.Headphones
import androidx.compose.material.icons.rounded.LocalFireDepartment
import androidx.compose.material.icons.rounded.Palette
import androidx.compose.material.icons.rounded.RecordVoiceOver
import androidx.compose.material.icons.rounded.Tune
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
import androidx.compose.ui.draw.scale
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.domain.engine.DailySessionBeat
import com.example.domain.model.GoetheExamModuleAudit
import com.example.ui.theme.AppVibeTheme
import com.example.ui.theme.LocalVibePalette
import com.example.ui.theme.contentColorOnAccent
import com.example.ui.theme.paletteForVibe
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.roundToInt
import kotlin.math.sin

/**
 * Compact 4-vibe quick switcher strip for instant AMG Red / EQ Cyan / Porsche 911 / BVB 09 morphing.
 */
@Composable
fun VibeThemeQuickStrip(
    selectedTheme: AppVibeTheme,
    onSelectTheme: (AppVibeTheme) -> Unit,
    modifier: Modifier = Modifier
) {
    val palette = LocalVibePalette.current
    Row(
        modifier = modifier
            .fillMaxWidth()
            .horizontalScroll(rememberScrollState()),
        horizontalArrangement = Arrangement.spacedBy(8.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Surface(
            shape = CircleShape,
            color = palette.elevatedSurface,
            border = BorderStroke(1.dp, palette.borderStroke),
            modifier = Modifier.size(34.dp)
        ) {
            Box(contentAlignment = Alignment.Center) {
                Icon(
                    Icons.Rounded.Palette,
                    contentDescription = "Theme Vibe",
                    tint = palette.primaryAccent,
                    modifier = Modifier.size(16.dp)
                )
            }
        }
        AppVibeTheme.entries.forEach { theme ->
            val themeSpec = paletteForVibe(theme)
            val isSelected = theme == selectedTheme
            val scale by animateFloatAsState(
                targetValue = if (isSelected) 1.03f else 0.98f,
                animationSpec = spring(dampingRatio = Spring.DampingRatioMediumBouncy, stiffness = Spring.StiffnessMedium),
                label = "vibeScale_${theme.id}"
            )
            val bg by animateColorAsState(
                targetValue = if (isSelected) themeSpec.primaryAccent else palette.cardSurface,
                animationSpec = tween(320),
                label = "vibeBg_${theme.id}"
            )
            Surface(
                modifier = Modifier
                    .scale(scale)
                    .defaultMinSize(minHeight = 36.dp)
                    .clip(RoundedCornerShape(99.dp))
                    .clickable { onSelectTheme(theme) }
                    .testTag("vibe_chip_${theme.id}"),
                shape = RoundedCornerShape(99.dp),
                color = bg,
                border = BorderStroke(
                    width = if (isSelected) 1.5.dp else 1.dp,
                    color = if (isSelected) themeSpec.primaryAccent else palette.borderStroke
                )
            ) {
                Row(
                    modifier = Modifier.padding(horizontal = 11.dp, vertical = 6.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    Box(
                        modifier = Modifier
                            .size(9.dp)
                            .clip(CircleShape)
                            .background(if (isSelected) contentColorOnAccent(bg) else themeSpec.primaryAccent)
                    )
                    Text(
                        text = theme.displayName,
                        style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                        color = if (isSelected) contentColorOnAccent(bg) else palette.textPrimary
                    )
                }
            }
        }
    }
}

/**
 * Full-Artwork Motorsport & BVB Signature Garage Theme Cards for Engine Tab.
 */
@Composable
fun GarageVibeGallerySelector(
    selectedTheme: AppVibeTheme,
    onSelectTheme: (AppVibeTheme) -> Unit,
    modifier: Modifier = Modifier
) {
    val palette = LocalVibePalette.current
    Column(modifier = modifier.fillMaxWidth(), verticalArrangement = Arrangement.spacedBy(10.dp)) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                Icon(Icons.Rounded.Palette, contentDescription = null, tint = palette.primaryAccent, modifier = Modifier.size(18.dp))
                Text(
                    text = "SIGNATUR-DESIGN · DEIN COCKPIT",
                    style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold),
                    color = palette.primaryAccent
                )
            }
            Text(
                text = selectedTheme.badgeTag,
                style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                color = palette.secondaryAccent
            )
        }

        Row(
            modifier = Modifier
                .fillMaxWidth()
                .horizontalScroll(rememberScrollState()),
            horizontalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            AppVibeTheme.entries.forEach { theme ->
                val spec = paletteForVibe(theme)
                val active = theme == selectedTheme
                val cardScale by animateFloatAsState(
                    targetValue = if (active) 1f else 0.95f,
                    animationSpec = spring(dampingRatio = Spring.DampingRatioMediumBouncy, stiffness = Spring.StiffnessMediumLow),
                    label = "garageCard_${theme.id}"
                )
                Surface(
                    modifier = Modifier
                        .width(156.dp)
                        .scale(cardScale)
                        .clip(RoundedCornerShape(18.dp))
                        .clickable { onSelectTheme(theme) }
                        .testTag("garage_vibe_${theme.id}"),
                    shape = RoundedCornerShape(18.dp),
                    color = spec.imprintStageBg,
                    border = BorderStroke(
                        width = if (active) 2.2.dp else 1.dp,
                        color = if (active) spec.primaryAccent else palette.borderStroke
                    )
                ) {
                    Column {
                        Box(
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(68.dp)
                        ) {
                            Image(
                                painter = painterResource(id = spec.heroDrawableRes),
                                contentDescription = theme.displayName,
                                contentScale = ContentScale.Crop,
                                modifier = Modifier.fillMaxSize()
                            )
                            Box(
                                modifier = Modifier
                                    .fillMaxSize()
                                    .background(
                                        Brush.verticalGradient(
                                            listOf(Color.Transparent, spec.imprintStageBg.copy(alpha = 0.88f))
                                        )
                                    )
                            )
                            Surface(
                                shape = RoundedCornerShape(6.dp),
                                color = spec.primaryAccent,
                                modifier = Modifier
                                    .align(Alignment.TopEnd)
                                    .padding(6.dp)
                            ) {
                                Text(
                                    text = theme.badgeTag,
                                    style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                                    color = contentColorOnAccent(spec.primaryAccent),
                                    modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp)
                                )
                            }
                        }
                        Column(
                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 8.dp),
                            verticalArrangement = Arrangement.spacedBy(2.dp)
                        ) {
                            Text(
                                text = theme.displayName,
                                style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold),
                                color = if (active) spec.primaryAccent else spec.imprintStageText,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                            Text(
                                text = theme.subtitle,
                                style = MaterialTheme.typography.labelSmall,
                                color = spec.imprintStageSubtext,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                    }
                }
            }
        }
    }
}

/**
 * 240-Degree Porsche/AMG Radial Tachometer Gauge for Live Functional C1 vs. Goethe C1 Readiness.
 */
@Composable
fun ImprintTelemetryTachometer(
    functionalPercent: Int,
    examPercent: Int,
    precisionPercent: Int,
    automaticityPercent: Int?,
    modifier: Modifier = Modifier
) {
    val palette = LocalVibePalette.current
    val animFunc by animateFloatAsState(
        targetValue = (functionalPercent.coerceIn(5, 100) / 100f),
        animationSpec = spring(dampingRatio = 0.7f, stiffness = 95f),
        label = "tachFunc"
    )
    val animExam by animateFloatAsState(
        targetValue = (examPercent.coerceIn(5, 100) / 100f),
        animationSpec = spring(dampingRatio = 0.72f, stiffness = 95f),
        label = "tachExam"
    )

    Surface(
        modifier = modifier.fillMaxWidth(),
        shape = RoundedCornerShape(22.dp),
        color = palette.imprintStageBg,
        border = BorderStroke(1.2.dp, palette.primaryAccent.copy(alpha = 0.45f))
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(16.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            Box(
                modifier = Modifier.size(116.dp),
                contentAlignment = Alignment.Center
            ) {
                Canvas(modifier = Modifier.fillMaxSize()) {
                    val strokeOuter = 9.dp.toPx()
                    val strokeInner = 6.dp.toPx()
                    val cx = size.width / 2f
                    val cy = size.height / 2f
                    val padOuter = strokeOuter / 2f + 4.dp.toPx()
                    val padInner = padOuter + 12.dp.toPx()

                    // Outer track + tick marks
                    drawArc(
                        color = Color.White.copy(alpha = 0.12f),
                        startAngle = 150f,
                        sweepAngle = 240f,
                        useCenter = false,
                        topLeft = Offset(padOuter, padOuter),
                        size = Size(size.width - padOuter * 2, size.height - padOuter * 2),
                        style = Stroke(width = strokeOuter, cap = StrokeCap.Round)
                    )
                    // Redline danger zone at top 85-100%
                    drawArc(
                        color = palette.warningRed.copy(alpha = 0.35f),
                        startAngle = 150f + 240f * 0.85f,
                        sweepAngle = 240f * 0.15f,
                        useCenter = false,
                        topLeft = Offset(padOuter, padOuter),
                        size = Size(size.width - padOuter * 2, size.height - padOuter * 2),
                        style = Stroke(width = strokeOuter, cap = StrokeCap.Round)
                    )
                    // Active Live Functional C1 Sweep
                    drawArc(
                        brush = Brush.sweepGradient(
                            listOf(palette.secondaryAccent, palette.primaryAccent, palette.goldAccent)
                        ),
                        startAngle = 150f,
                        sweepAngle = 240f * animFunc,
                        useCenter = false,
                        topLeft = Offset(padOuter, padOuter),
                        size = Size(size.width - padOuter * 2, size.height - padOuter * 2),
                        style = Stroke(width = strokeOuter, cap = StrokeCap.Round)
                    )

                    // Inner Goethe Exam C1 Arc
                    drawArc(
                        color = Color.White.copy(alpha = 0.10f),
                        startAngle = 150f,
                        sweepAngle = 240f,
                        useCenter = false,
                        topLeft = Offset(padInner, padInner),
                        size = Size(size.width - padInner * 2, size.height - padInner * 2),
                        style = Stroke(width = strokeInner, cap = StrokeCap.Round)
                    )
                    drawArc(
                        color = palette.secondaryAccent,
                        startAngle = 150f,
                        sweepAngle = 240f * animExam,
                        useCenter = false,
                        topLeft = Offset(padInner, padInner),
                        size = Size(size.width - padInner * 2, size.height - padInner * 2),
                        style = Stroke(width = strokeInner, cap = StrokeCap.Round)
                    )

                    // Sweeping Chronograph Needle
                    val angleDeg = 150f + 240f * animFunc
                    val angleRad = (angleDeg * PI / 180.0).toFloat()
                    val needleLen = size.minDimension / 2f - padOuter - 4.dp.toPx()
                    drawLine(
                        color = palette.primaryAccent,
                        start = Offset(cx, cy),
                        end = Offset(cx + cos(angleRad) * needleLen, cy + sin(angleRad) * needleLen),
                        strokeWidth = 2.6.dp.toPx(),
                        cap = StrokeCap.Round
                    )
                    drawCircle(color = palette.imprintStageText, radius = 5.dp.toPx(), center = Offset(cx, cy))
                }

                Column(
                    horizontalAlignment = Alignment.CenterHorizontally,
                    modifier = Modifier.padding(top = 42.dp)
                ) {
                    Text(
                        text = "$functionalPercent%",
                        style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                        color = palette.primaryAccent
                    )
                    Text(
                        text = "LIVE C1",
                        style = MaterialTheme.typography.labelSmall,
                        color = palette.imprintStageSubtext
                    )
                }
            }

            Column(
                modifier = Modifier.weight(1f),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Text(
                    text = "C1-FORTSCHRITT & TEMPO",
                    style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                    color = palette.primaryAccent
                )
                TelemetryGaugeRow("Goethe-Prüfung", examPercent, palette.secondaryAccent)
                TelemetryGaugeRow("Treffer-Präzision", precisionPercent, palette.goldAccent)
                TelemetryGaugeRow("Antwortzeitindex", automaticityPercent, palette.tertiaryAccent)
            }
        }
    }
}

@Composable
private fun TelemetryGaugeRow(label: String, percent: Int?, color: Color) {
    val palette = LocalVibePalette.current
    val frac by animateFloatAsState(
        targetValue = ((percent ?: 0).coerceIn(0, 100) / 100f),
        animationSpec = tween(550, easing = FastOutSlowInEasing),
        label = label
    )
    Column(verticalArrangement = Arrangement.spacedBy(3.dp)) {
        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
            Text(label, style = MaterialTheme.typography.labelSmall, color = palette.imprintStageSubtext)
            Text(percent?.let { "$it%" } ?: "—", style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold), color = color)
        }
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .height(6.dp)
                .clip(RoundedCornerShape(99.dp))
                .background(Color.White.copy(alpha = 0.12f))
        ) {
            Box(
                modifier = Modifier
                    .fillMaxWidth(if (percent == null) 0f else frac.coerceAtLeast(0.05f))
                    .height(6.dp)
                    .clip(RoundedCornerShape(99.dp))
                    .background(color)
            )
        }
    }
}

/**
 * Graphical 4-Card Goethe C1 Coverage Matrix (replaces dense text rows in Engine Audit).
 */
@OptIn(ExperimentalLayoutApi::class)
@Composable
fun ImprintGoetheVisualMatrix(
    modules: List<GoetheExamModuleAudit>,
    modifier: Modifier = Modifier
) {
    val palette = LocalVibePalette.current
    val icons = listOf(
        Icons.AutoMirrored.Rounded.MenuBook,
        Icons.Rounded.Headphones,
        Icons.Rounded.EditNote,
        Icons.Rounded.RecordVoiceOver
    )
    val accents = listOf(
        palette.primaryAccent,
        palette.secondaryAccent,
        palette.goldAccent,
        palette.tertiaryAccent
    )

    Column(modifier = modifier.fillMaxWidth(), verticalArrangement = Arrangement.spacedBy(8.dp)) {
        modules.chunked(2).forEachIndexed { rowIdx, pair ->
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                pair.forEachIndexed { colIdx, mod ->
                    val idx = rowIdx * 2 + colIdx
                    val col = accents[idx % accents.size]
                    val ico = icons[idx % icons.size]
                    Surface(
                        modifier = Modifier.weight(1f),
                        shape = RoundedCornerShape(16.dp),
                        color = palette.imprintStageSurface,
                        border = BorderStroke(1.dp, col.copy(alpha = 0.45f))
                    ) {
                        Column(
                            modifier = Modifier.padding(12.dp),
                            verticalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Surface(
                                    shape = CircleShape,
                                    color = col.copy(alpha = 0.18f),
                                    modifier = Modifier.size(30.dp)
                                ) {
                                    Box(contentAlignment = Alignment.Center) {
                                        Icon(ico, contentDescription = null, tint = col, modifier = Modifier.size(16.dp))
                                    }
                                }
                                Surface(
                                    shape = RoundedCornerShape(99.dp),
                                    color = col
                                ) {
                                    Text(
                                        text = "${mod.embeddedPracticeCount}×",
                                        style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                                        color = contentColorOnAccent(col),
                                        modifier = Modifier.padding(horizontal = 7.dp, vertical = 2.dp)
                                    )
                                }
                            }
                            Text(
                                text = mod.moduleCode,
                                style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Bold),
                                color = palette.imprintStageText,
                                maxLines = 1
                            )
                            Text(
                                text = mod.officialFormatDe,
                                style = MaterialTheme.typography.labelSmall,
                                color = palette.imprintStageSubtext,
                                maxLines = 2,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                    }
                }
            }
        }
    }
}

/**
 * Animated Imprint Equalizer Canvas used inside Native Media Broadcast Decks.
 */
@Composable
fun ImprintLiveWaveformBars(
    isPlaying: Boolean,
    accent: Color,
    modifier: Modifier = Modifier
) {
    val inf = rememberInfiniteTransition(label = "mediaEq")
    val phase by inf.animateFloat(
        initialValue = 0f,
        targetValue = 6.283f,
        animationSpec = infiniteRepeatable(tween(if (isPlaying) 900 else 2800, easing = LinearEasing), RepeatMode.Restart),
        label = "eqPhase"
    )
    Canvas(modifier = modifier.height(34.dp)) {
        val barCount = 24
        val step = size.width / barCount
        for (i in 0 until barCount) {
            val wave = sin(phase + i * 0.55f)
            val amp = if (isPlaying) 0.30f + 0.68f * kotlin.math.abs(wave) else 0.16f + 0.18f * (i % 4) / 3f
            val bh = size.height * amp
            drawLine(
                color = if (i % 4 == 0) accent else accent.copy(alpha = 0.62f),
                start = Offset(i * step + step / 2f, (size.height - bh) / 2f),
                end = Offset(i * step + step / 2f, (size.height + bh) / 2f),
                strokeWidth = (step * 0.55f).coerceIn(3f, 8f),
                cap = StrokeCap.Round
            )
        }
    }
}

/**
 * Tactile Visual Difficulty Speed-Bars (L1-L4) replacing plain "TIER L3" text.
 */
@Composable
fun ImprintTierMeterPills(
    tier: Int,
    accent: Color,
    modifier: Modifier = Modifier
) {
    val palette = LocalVibePalette.current
    Row(
        modifier = modifier,
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(3.dp)
    ) {
        for (level in 1..4) {
            Box(
                modifier = Modifier
                    .width(12.dp)
                    .height((6 + level * 2).dp)
                    .clip(RoundedCornerShape(3.dp))
                    .background(if (level <= tier) accent else palette.borderStroke.copy(alpha = 0.55f))
            )
        }
        Spacer(Modifier.width(4.dp))
        Text(
            text = "L$tier",
            style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
            color = accent
        )
    }
}
