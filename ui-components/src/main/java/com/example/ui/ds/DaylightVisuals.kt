package com.example.ui.ds

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.ui.Alignment
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.Role
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.background
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.unit.sp
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.unit.dp

/** What an empty state is waiting for; picks the drawing. */
enum class EmptyVisualKind { WORDS, EAR, CURVE }

/**
 * Lane N (3 Dec 2026, Instinct): small drawn picture for empty states, so the screen
 * shows what will appear instead of explaining it. Ivory line work with one ember
 * accent, so it follows the dark Sonare tokens. Decorative: hidden from accessibility.
 */
@Composable
fun DaylightEmptyVisual(
    kind: EmptyVisualKind,
    modifier: Modifier = Modifier,
    line: Color = DaylightColors.Ivory.copy(alpha = 0.38f),
    accent: Color = PaletteB.AccentVioletLight,
) {
    Canvas(
        modifier = modifier
            .fillMaxWidth()
            .height(92.dp)
            .clearAndSetSemantics { }
    ) {
        val w = size.width
        val h = size.height
        val stroke = Stroke(width = 2.dp.toPx(), cap = StrokeCap.Round)
        when (kind) {
            EmptyVisualKind.WORDS -> {
                // A soft violet glow with three filled word bars; no outlines.
                drawCircle(
                    brush = androidx.compose.ui.graphics.Brush.radialGradient(
                        colors = listOf(accent.copy(alpha = 0.30f), Color.Transparent),
                        center = Offset(w / 2f, h / 2f),
                        radius = h * 0.95f,
                    ),
                    radius = h * 0.95f,
                    center = Offset(w / 2f, h / 2f),
                )
                val bw = w.coerceAtMost(220.dp.toPx()) * 0.5f
                val x0 = (w - bw) / 2f
                val bh = 6.dp.toPx()
                val fracs = floatArrayOf(1f, 0.7f, 0.45f)
                for (i in 0..2) {
                    drawRoundRect(
                        color = if (i == 0) accent else line,
                        topLeft = Offset(x0, h * 0.30f + i * 16.dp.toPx()),
                        size = Size(bw * fracs[i], bh),
                        cornerRadius = CornerRadius(bh / 2f),
                    )
                }
            }
            EmptyVisualKind.EAR -> {
                // A waveform: ivory bars with an ember peak.
                val bars = 21
                val gap = w / (bars + 1)
                for (i in 0 until bars) {
                    val t = i / (bars - 1f)
                    val env = (1f - kotlin.math.abs(t - 0.5f) * 1.7f).coerceAtLeast(0.12f)
                    val amp = h * 0.42f * env * (0.55f + 0.45f * kotlin.math.sin(i * 1.7f).let { kotlin.math.abs(it) })
                    val x = gap * (i + 1)
                    drawLine(
                        color = if (i == bars / 2) accent else line,
                        start = Offset(x, h / 2f - amp),
                        end = Offset(x, h / 2f + amp),
                        strokeWidth = 3.dp.toPx(),
                        cap = StrokeCap.Round,
                    )
                }
            }
            EmptyVisualKind.CURVE -> {
                // A dashed rising curve that ends in an ember dot: the line that will fill in.
                val path = Path().apply {
                    moveTo(w * 0.08f, h * 0.82f)
                    cubicTo(w * 0.35f, h * 0.80f, w * 0.55f, h * 0.55f, w * 0.92f, h * 0.16f)
                }
                drawPath(
                    path = path,
                    color = line,
                    style = Stroke(
                        width = 2.dp.toPx(),
                        cap = StrokeCap.Round,
                        pathEffect = PathEffect.dashPathEffect(floatArrayOf(10.dp.toPx(), 8.dp.toPx())),
                    ),
                )
                drawLine(line.copy(alpha = line.alpha * 0.6f), Offset(w * 0.04f, h * 0.92f), Offset(w * 0.96f, h * 0.92f), strokeWidth = 1.dp.toPx())
                drawCircle(accent, radius = 5.dp.toPx(), center = Offset(w * 0.92f, h * 0.16f))
            }
        }
    }
}

/**
 * Lane N: one proportional bar for a split of time or effort. [weights] are relative;
 * segments take ember at stepped opacity (no extra hues) with a thin gap between them.
 */
@Composable
fun DaylightSplitBar(
    weights: List<Float>,
    modifier: Modifier = Modifier,
    accent: Color = PaletteB.AccentVioletLight,
) {
    val total = weights.sum().takeIf { it > 0f } ?: return
    Row(
        modifier = modifier
            .fillMaxWidth()
            .height(10.dp)
            .clip(RoundedCornerShape(5.dp))
            .clearAndSetSemantics { },
        horizontalArrangement = Arrangement.spacedBy(3.dp),
    ) {
        weights.forEachIndexed { i, wgt ->
            val alpha = 1f - (i.toFloat() / weights.size.coerceAtLeast(1)) * 0.6f
            Box(
                modifier = Modifier
                    .weight(wgt / total)
                    .height(10.dp)
                    .background(accent.copy(alpha = alpha))
            )
        }
    }
}

/**
 * Lane N: radar for a handful of 0..1 values (for example the six grammar areas).
 * Ivory web, ember filled shape, no labels: the list below the radar names the axes.
 */
@Composable
fun DaylightRadar(
    values: List<Float>,
    modifier: Modifier = Modifier,
    line: Color = DaylightColors.Ivory.copy(alpha = 0.28f),
    accent: Color = PaletteB.AccentVioletLight,
) {
    if (values.size < 3) return
    Canvas(
        modifier = modifier
            .fillMaxWidth()
            .height(180.dp)
            .clearAndSetSemantics { }
    ) {
        val n = values.size
        val cx = size.width / 2f
        val cy = size.height / 2f
        val r = minOf(size.width, size.height) / 2f - 10.dp.toPx()
        fun point(i: Int, f: Float): Offset {
            val a = (-Math.PI / 2.0 + 2.0 * Math.PI * i / n).toFloat()
            return Offset(cx + r * f * kotlin.math.cos(a), cy + r * f * kotlin.math.sin(a))
        }
        for (ring in listOf(0.33f, 0.66f, 1f)) {
            val web = Path()
            for (i in 0 until n) {
                val p = point(i, ring)
                if (i == 0) web.moveTo(p.x, p.y) else web.lineTo(p.x, p.y)
            }
            web.close()
            drawPath(web, line, style = Stroke(width = 1.dp.toPx()))
        }
        for (i in 0 until n) drawLine(line, Offset(cx, cy), point(i, 1f), strokeWidth = 1.dp.toPx())
        val shape = Path()
        for (i in 0 until n) {
            val p = point(i, values[i].coerceIn(0.04f, 1f))
            if (i == 0) shape.moveTo(p.x, p.y) else shape.lineTo(p.x, p.y)
        }
        shape.close()
        drawPath(shape, accent.copy(alpha = 0.22f))
        drawPath(shape, accent, style = Stroke(width = 2.dp.toPx(), cap = StrokeCap.Round))
        for (i in 0 until n) drawCircle(accent, radius = 3.5.dp.toPx(), center = point(i, values[i].coerceIn(0.04f, 1f)))
    }
}

/**
 * Lane N: a full-width action tile (icon chip, one label, arrow) for navigation rows
 * that used to be bare text links. Filled elevated tile, no outline (4 Dec 2026).
 */
@Composable
fun DsActionTile(
    text: String,
    icon: com.example.ui.icons.AppIcon,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    testTag: String? = null,
) {
    // 6 Dec 2026 (worker 3, rc-3 critique): radius 20 -> 16, the spec's tile radius (s3).
    // Only caller is the Coach hub (CoachHubScreen), so this changes no other lane.
    val shape = RoundedCornerShape(16.dp)
    Row(
        modifier = modifier
            .fillMaxWidth()
            .then(if (testTag != null) Modifier.testTag(testTag) else Modifier)
            .clip(shape)
            .background(PaletteB.ElevatedSurface)
            .clickable(role = Role.Button, onClick = onClick)
            .heightIn(min = 64.dp)
            .padding(horizontal = 16.dp, vertical = 12.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        DsIconChip(icon = icon, mood = DsMood.PRIMARY, size = 36.dp)
        Text(
            text = text,
            modifier = Modifier.weight(1f),
            style = MaterialTheme.typography.titleSmall,
            color = DaylightColors.Ivory,
        )
    }
}

/**
 * Lane N: editorial cover for a hub screen. Navy field, one violet glow orb, a huge serif
 * headline bottom-left and a small kicker above it. All colours from PaletteB.
 */
@Composable
fun DsGlowCover(
    kicker: String,
    title: String,
    modifier: Modifier = Modifier,
    glowAtEnd: Boolean = true,
) {
    Box(
        modifier = modifier
            .fillMaxWidth()
            .height(240.dp)
            .clip(RoundedCornerShape(28.dp))
            .background(
                androidx.compose.ui.graphics.Brush.verticalGradient(listOf(PaletteB.BgTop, PaletteB.BgMid))
            )
            .drawBehind {
                val c = Offset(if (glowAtEnd) size.width * 0.82f else size.width * 0.18f, size.height * 0.28f)
                drawCircle(
                    brush = androidx.compose.ui.graphics.Brush.radialGradient(
                        colors = listOf(PaletteB.AccentViolet.copy(alpha = 0.55f), Color.Transparent),
                        center = c,
                        radius = size.width * 0.62f,
                    ),
                    radius = size.width * 0.62f,
                    center = c,
                )
                drawCircle(PaletteB.GlowLavender.copy(alpha = 0.85f), radius = 7.dp.toPx(), center = c)
            }
    ) {
        androidx.compose.foundation.layout.Column(
            modifier = Modifier
                .align(Alignment.BottomStart)
                .padding(start = 22.dp, end = 22.dp, bottom = 22.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Text(
                text = kicker.uppercase(),
                style = MaterialTheme.typography.labelSmall.copy(
                    fontWeight = androidx.compose.ui.text.font.FontWeight.Bold,
                    letterSpacing = 2.sp
                ),
                color = PaletteB.AccentVioletLight
            )
            Text(
                text = title,
                style = daylightHero(46.sp),
                color = PaletteB.TextPrimary
            )
        }
    }
}
