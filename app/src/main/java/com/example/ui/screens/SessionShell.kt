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
import androidx.compose.foundation.layout.size
import androidx.compose.material.icons.rounded.Close
import androidx.compose.ui.unit.sp
import com.example.ui.ds.sonareGlass
import com.example.ui.ds.sonareGlow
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
import com.example.ui.ds.DsPhaseRibbon
import com.example.ui.ds.DsSpace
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
fun SessionShell(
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
    // Lane J (3 Dec 2026 Berlin, Instinct): one flat charcoal field, no drifting lines, no palette tint.
    // 12 Dec 2026 (premium wave 1): the canvas carries the same violet hero wash as Heute, kept to the
    // top third so the task area below stays pure canvas (G9 legibility contract unchanged: no art, no motion).
    Box(
        modifier = modifier
            .fillMaxSize()
            .background(com.example.ui.ds.DaylightColors.Charcoal)
            .com_sonare_sessionWash()
    )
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
        // Lane J (3 Dec 2026 Berlin, Instinct): no box, no border; the header sits on the charcoal canvas.
        color = androidx.compose.ui.graphics.Color.Transparent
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
            var showWhyStep by remember { mutableStateOf(false) }
            val hasWhy = reason != null || objective != null
            val whyLabel = if (showWhyStep) "Warum dieser Schritt? ausblenden" else "Warum dieser Schritt?"
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(DsSpace.sm),
                verticalAlignment = Alignment.CenterVertically
            ) {
                onExit?.let { SessionExitDisc(it) }
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = "SCHRITT $currentSector VON $totalSectors  ·  ≈ $etaMinutes MIN",
                        style = com.example.ui.ds.DaylightLabel,
                        color = com.example.ui.ds.SonareColor.TextSecondary
                    )
                    phase?.let {
                        Text(
                            text = it.labelDe,
                            style = com.example.ui.ds.daylightSerif(18.sp, lineHeightEm = 1.15f),
                            color = com.example.ui.ds.SonareColor.TextPrimary,
                            maxLines = 1,
                            overflow = androidx.compose.ui.text.style.TextOverflow.Ellipsis
                        )
                    }
                }
                // The disclosure shares the meta row (was its own 48 dp row that left a loose gap above
                // the controls). Same tag and spoken label; the touch target stays 48 dp tall.
                if (hasWhy) {
                    Box(
                        modifier = Modifier
                            .heightIn(min = 48.dp)
                            .testTag("session_why_step")
                            .clickable { showWhyStep = !showWhyStep }
                            .semantics { contentDescription = whyLabel },
                        contentAlignment = Alignment.CenterEnd
                    ) {
                        Text(
                            text = "Warum?",
                            style = com.example.ui.ds.DaylightLabel,
                            color = com.example.ui.ds.SonareColor.AccentText,
                            modifier = Modifier
                                .clip(androidx.compose.foundation.shape.CircleShape)
                                .background(com.example.ui.ds.SonareColor.Accent.copy(alpha = if (showWhyStep) 0.28f else 0.14f))
                                .padding(horizontal = 12.dp, vertical = 7.dp)
                        )
                    }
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
                        // A segment is a dim track with a violet fill that sweeps in when the step completes
                        // (the engine exposes no in-step progress, so the current step is a lit track, not a
                        // fake partial fill). Tracks keep their height; the current one is lit and taller.
                        val fill = com.example.ui.ds.rememberSonareFill(if (done) 1f else 0f, durationMs = 400)
                        // Premium wave 1: done = solid violet, current = lit violet gradient with a soft halo,
                        // next = faint track. One hue family, so the rail reads as one instrument.
                        Box(
                            modifier = Modifier
                                .weight(1f)
                                .height(if (current) 5.dp else 3.dp)
                                .then(
                                    if (current) Modifier.sonareGlow(
                                        color = com.example.ui.ds.SonareColor.Accent,
                                        alpha = 0.55f, centerX = 0.5f, centerY = 0.5f, radiusFraction = 0.9f
                                    ) else Modifier
                                )
                                .clip(RoundedCornerShape(3.dp))
                                .background(
                                    if (current) androidx.compose.ui.graphics.Brush.horizontalGradient(
                                        listOf(com.example.ui.ds.SonareColor.Accent, com.example.ui.ds.SonareColor.AccentText)
                                    ) else androidx.compose.ui.graphics.SolidColor(
                                        androidx.compose.ui.graphics.Color.White.copy(alpha = 0.12f)
                                    )
                                )
                        ) {
                            Box(
                                Modifier
                                    .fillMaxHeight()
                                    .fillMaxWidth(fill)
                                    .background(com.example.ui.ds.SonareColor.Accent)
                            )
                        }
                    }
                }
            }

            if (hasWhy) {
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


/** Session wash: a deep-violet glow at the top edge fading into the canvas by ~40 % of the height. */
private fun Modifier.com_sonare_sessionWash(): Modifier = this
    .background(
        androidx.compose.ui.graphics.Brush.verticalGradient(
            0f to com.example.ui.ds.SonareColor.Top.copy(alpha = 0.85f),
            0.38f to androidx.compose.ui.graphics.Color.Transparent,
            1f to androidx.compose.ui.graphics.Color.Transparent
        )
    )
    .sonareGlow(color = com.example.ui.ds.SonareColor.AccentDeep, alpha = 0.30f, centerX = 0.5f, centerY = 0f, radiusFraction = 0.75f)

/** Quiet round exit: a 40 dp glass disc with a close glyph inside a 48 dp touch target. */
@Composable
private fun SessionExitDisc(onExit: () -> Unit) {
    Box(
        modifier = Modifier
            .size(48.dp)
            .clip(androidx.compose.foundation.shape.CircleShape)
            .clickable(role = androidx.compose.ui.semantics.Role.Button, onClick = onExit)
            .semantics { contentDescription = "Sitzung verlassen" }
            .testTag("session_exit"),
        contentAlignment = Alignment.Center
    ) {
        Box(
            Modifier
                .size(40.dp)
                .sonareGlass(androidx.compose.foundation.shape.CircleShape),
            contentAlignment = Alignment.Center
        ) {
            androidx.compose.material3.Icon(
                androidx.compose.material.icons.Icons.Rounded.Close,
                contentDescription = null,
                tint = com.example.ui.ds.SonareColor.TextPrimary,
                modifier = Modifier.size(20.dp)
            )
        }
    }
}
