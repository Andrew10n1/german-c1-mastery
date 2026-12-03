package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.height
import androidx.compose.ui.draw.clip
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.shape.RoundedCornerShape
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
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.domain.engine.MasterControlState
import com.example.ui.ds.DsIconAction
import com.example.ui.ds.DsPhaseRibbon
import com.example.ui.ds.DsSpace
import com.example.ui.icons.AppIcon
import com.example.ui.theme.LocalVibePalette

/**
 * Unified session shell: a quiet ambient backdrop plus ONE compact contextual
 * line and a quiet phase indicator. The learning activity keeps the dominant
 * space; chrome never duplicates progress, time or phase information.
 *
 * Legibility contract (G9, 29 Nov 2026 — see
 * docs/qa/session-stage-legibility-2026-11-29.md): the backdrop is atmosphere,
 * never competition. Art is capped at 0.12 alpha, the header sits on a
 * 0.92-opaque surface, and a canvas-coloured gradient scrim (0.00 → 0.15 →
 * 0.35) deepens toward the bottom. If a backdrop ever reduces the legibility
 * of the sentence or the task, the backdrop loses.
 */
@Composable
fun ThemedSessionWrapper(
    controlState: MasterControlState,
    activeBeat: com.example.domain.engine.DailySessionBeat? = null,
    /** Remaining minutes from the live session controller; falls back to the directive estimate. */
    etaMinutes: Int? = null,
    content: @Composable () -> Unit,
    modifier: Modifier = Modifier,
    onExit: (() -> Unit)? = null,
    /**
     * Whether the session header (contextual line, phase ribbon, "Warum
     * dieser Schritt?") renders. Default true — every other call site is
     * unchanged. SessionPlayerScreen passes false while the weakness-led
     * editorial cover is up, so the cover is the first screen with no
     * dashboard chrome above it; the cover owns its own minimal exit.
     */
    showHeader: Boolean = true
) {
    val palette = LocalVibePalette.current
    val eta = etaMinutes ?: controlState.directive.estimatedMinutes

    Box(
        modifier = modifier.fillMaxSize(),
        contentAlignment = Alignment.TopCenter
    ) {
        SessionAmbientBackdrop(palette = palette)

        // On wide viewports the session becomes a two-column stage: the beat
        // content keeps the left column, the compact session meta sits beside it.
        val viewportWidth = LocalConfiguration.current.screenWidthDp
        val twoColumn = viewportWidth >= 600

        // The cover owns the whole stage: on wide viewports the header
        // column would otherwise leave an empty rail beside the cover.
        if (twoColumn && showHeader) {
            Row(
                modifier = Modifier
                    .fillMaxSize()
                    .widthIn(max = 980.dp)
            ) {
                Column(
                    modifier = Modifier
                        .weight(0.62f)
                        .fillMaxHeight()
                ) {
                    Column(
                        modifier = Modifier
                            .weight(1f)
                            .fillMaxWidth()
                    ) {
                        content()
                    }
                }
                Column(
                    modifier = Modifier
                        .weight(0.38f)
                        .fillMaxHeight()
                        .padding(top = DsSpace.lg, end = DsSpace.lg)
                ) {
                    SessionHeader(
                        controlState = controlState,
                        activeBeat = activeBeat,
                        etaMinutes = eta,
                        onExit = onExit
                    )
                }
            }
        } else {
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .widthIn(max = 620.dp)
            ) {
                if (showHeader) {
                    SessionHeader(
                        controlState = controlState,
                        activeBeat = activeBeat,
                        etaMinutes = eta,
                        onExit = onExit
                    )
                }

                Column(
                    modifier = Modifier
                        .weight(1f)
                        .fillMaxWidth()
                ) {
                    content()
                }
            }
        }
    }
}

/**
 * G9 legibility contract (29 Nov 2026): atmosphere, not competition. The
 * [EnergyFlowBackdrop] art is capped at 0.12 alpha and the vertical scrim
 * (canvasBg 0.00 → 0.15 → 0.35) only deepens the ink toward the bottom —
 * no backdrop element may reduce the legibility of the sentence or the task
 * on stage. All geometry is size-relative (fillMaxSize canvas), so the
 * backdrop covers wide/tablet stages exactly like narrow ones.
 */
@Composable
private fun SessionAmbientBackdrop(
    palette: com.example.ui.theme.VibePalette,
    modifier: Modifier = Modifier
) {
    Box(modifier = modifier.fillMaxSize()) {
        EnergyFlowBackdrop(palette = palette)

        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(
                    Brush.verticalGradient(
                        colors = listOf(
                            palette.canvasBg.copy(alpha = 0.0f),
                            palette.canvasBg.copy(alpha = 0.15f),
                            palette.canvasBg.copy(alpha = 0.35f)
                        )
                    )
                )
        )
    }
}

/**
 * Flowing-line atmosphere, drawn size-relative from the canvas size. Art
 * alphas are 0.04–0.06 for the lines and 0.12 at most for the dots (G9:
 * measured in docs/qa/session-stage-legibility-2026-11-29.md). Static by
 * construction — no animation, so safe under reduced motion.
 */
@Composable
private fun EnergyFlowBackdrop(palette: com.example.ui.theme.VibePalette) {
    androidx.compose.foundation.Canvas(
        modifier = Modifier.fillMaxSize()
    ) {
        val width = size.width
        val height = size.height
        val primaryColor = palette.primaryAccent.copy(alpha = 0.06f)
        val secondaryColor = palette.secondaryAccent.copy(alpha = 0.04f)
        val accentColor = palette.heroSecondaryAccent.copy(alpha = 0.05f)

        for (layer in 0..2) {
            val offset = layer * 80f
            val path = androidx.compose.ui.graphics.Path()
            val steps = 30
            for (i in 0..steps) {
                val x = width * i / steps
                val amplitude = 40f + layer * 15f
                val y = height * 0.5f + amplitude * kotlin.math.sin(i * 0.4f + offset * 0.01f)

                if (i == 0) path.moveTo(x, y) else path.lineTo(x, y)
            }
            val colors = listOf(primaryColor, secondaryColor, accentColor)
            drawPath(path, colors[layer], style = Stroke(1.2.dp.toPx()))
        }

        for (i in 0..8) {
            val x = width * (i + 0.5f) / 9f
            val y = height * (0.3f + 0.4f * kotlin.math.sin(i * 0.8f))
            val radius = (3f + 2f * kotlin.math.sin(i * 1.2f)).dp.toPx()
            drawCircle(
                color = palette.primaryAccent.copy(alpha = 0.12f),
                center = androidx.compose.ui.geometry.Offset(x, y),
                radius = radius
            )
        }

        val regenPath = androidx.compose.ui.graphics.Path()
        regenPath.moveTo(width * 0.1f, height * 0.85f)
        regenPath.cubicTo(
            width * 0.3f, height * 0.75f,
            width * 0.7f, height * 0.75f,
            width * 0.9f, height * 0.85f
        )
        drawPath(regenPath, palette.tertiaryAccent.copy(alpha = 0.08f), style = Stroke(1.dp.toPx()))
    }
}

/**
 * One contextual line (step position + remaining time), one quiet phase
 * indicator, and the controller rationale behind an on-demand disclosure.
 * Everything else that used to live here (DEINE SESSION, phase headline,
 * 03/07, profile pill, LIVE, separate progress/N-min row and the telemetry
 * footer) was redundant and is intentionally gone.
 */
@Composable
private fun SessionHeader(
    controlState: MasterControlState,
    activeBeat: com.example.domain.engine.DailySessionBeat?,
    etaMinutes: Int,
    modifier: Modifier = Modifier,
    onExit: (() -> Unit)? = null
) {
    val palette = LocalVibePalette.current
    val phase = activeBeat?.sessionPhase
    val queue = controlState.dailySessionQueue
    val totalSectors = queue.size.coerceAtLeast(1)
    val activeIdx = queue.indexOfFirst { it.id == activeBeat?.id }
    val currentSector = if (activeIdx >= 0) activeIdx + 1 else 1

    val reason = activeBeat?.controllerReason?.takeIf { it.isNotBlank() }
    val objective = activeBeat?.sessionObjectiveDe?.takeIf { it.isNotBlank() }

    Surface(
        modifier = modifier
            .fillMaxWidth()
            .padding(horizontal = DsSpace.sm, vertical = DsSpace.xs)
            .testTag("session_header"),
        shape = RoundedCornerShape(palette.visualStyle.cardRadiusDp.dp),
        color = com.example.ui.ds.DaylightColors.Night.copy(alpha = 0.97f),
        border = BorderStroke(1.dp, com.example.ui.ds.DaylightColors.Ivory.copy(alpha = 0.14f))
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = DsSpace.md, vertical = DsSpace.sm),
            verticalArrangement = Arrangement.spacedBy(DsSpace.xs)
        ) {
            // ONE contextual metadata line. A single Text wraps at high font
            // scale instead of clipping, so 200% text stays readable at 320 dp.
            // The exit sits on this row: the session is otherwise a full-screen
            // stage, and before this the only way out was the system back gesture.
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = "TEIL $currentSector / $totalSectors  ·  ≈ $etaMinutes min",
                    style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.SemiBold),
                    color = com.example.ui.ds.DaylightColors.Ivory,
                    modifier = Modifier.weight(1f, fill = false)
                )
                onExit?.let { exit ->
                    DsIconAction(
                        icon = AppIcon.CHEVRON_LEFT,
                        contentDescription = "Sitzung verlassen",
                        onClick = exit,
                        size = 40.dp
                    )
                }
            }

            // The phase ribbon is the only phase representation now: the former
            // bold phase headline and 03/07 counter are gone, which de-weights it
            // relative to the stage. DsPhaseRibbon already honours reduced motion
            // and exposes German phase semantics.
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("session_phase_indicator")
            ) {
                // 2 Dec 2026, Instinct (lane A): step rail. Done steps brass, current step bright ivory
                // and taller, next steps dim. Each segment is one real step of the queue.
                val railSemantics = "Schritt $currentSector von $totalSectors" + (phase?.let { ", ${it.labelDe}" } ?: "")
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .heightIn(min = 12.dp)
                        .semantics { contentDescription = railSemantics },
                    horizontalArrangement = Arrangement.spacedBy(4.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    for (n in 1..totalSectors.coerceAtMost(12)) {
                        val done = n < currentSector
                        val current = n == currentSector
                        Box(
                            modifier = Modifier
                                .weight(1f)
                                .height(if (current) 5.dp else 3.dp)
                                .clip(RoundedCornerShape(3.dp))
                                .background(
                                    when {
                                        done -> androidx.compose.ui.graphics.Color(0xFFF1C987)
                                        current -> com.example.ui.ds.DaylightColors.Ivory
                                        else -> com.example.ui.ds.DaylightColors.Ivory.copy(alpha = 0.22f)
                                    }
                                )
                        )
                    }
                }
            }

            if (reason != null || objective != null) {
                var showWhyStep by remember { mutableStateOf(false) }
                val whyLabel = if (showWhyStep) {
                    "Warum dieser Schritt? ausblenden"
                } else {
                    "Warum dieser Schritt?"
                }
                // 48 dp touch target with the German label as its spoken name.
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .heightIn(min = 48.dp)
                        .testTag("session_why_step")
                        .clickable { showWhyStep = !showWhyStep }
                        .semantics { contentDescription = whyLabel },
                    contentAlignment = Alignment.CenterStart
                ) {
                    Text(
                        text = whyLabel,
                        style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                        color = com.example.ui.ds.DaylightColors.Lesen
                    )
                }
                if (showWhyStep) {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("session_why_step_content"),
                        verticalArrangement = Arrangement.spacedBy(DsSpace.xs)
                    ) {
                        objective?.let {
                            Text(
                                it,
                                style = MaterialTheme.typography.bodySmall,
                                color = palette.imprintStageSubtext
                            )
                        }
                        reason?.let {
                            Text(
                                it,
                                style = MaterialTheme.typography.bodySmall,
                                color = palette.textSecondary
                            )
                        }
                    }
                }
            }
        }
    }
}
