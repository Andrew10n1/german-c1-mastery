package com.example.ui.screens

import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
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
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.Info
import androidx.compose.ui.unit.sp
import com.example.ui.ds.sonareGlass
import com.example.ui.ds.sonareGlow
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.clearAndSetSemantics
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
 * The same illustration stays mounted from the editorial cover through the
 * active beats. Its faint upper-stage camera follows the real queue while
 * the reading column and touch targets retain their normal layout.
 */
@Composable
fun SessionShell(
    controlState: MasterControlState,
    activeBeat: com.example.domain.engine.DailySessionBeat? = null,
    queue: List<com.example.domain.engine.DailySessionBeat> = controlState.dailySessionQueue,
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
    showHeader: Boolean = true,
    rationaleOpen: Boolean,
    onToggleRationale: () -> Unit
) {
    val eta = etaMinutes ?: controlState.directive.estimatedMinutes
    val activeId = activeBeat?.id
    val stages = remember(activeId) { mutableStateOf<TempoEchoStage?>(null) }
    val setStage: (String, TempoEchoStage) -> Unit = remember(activeId) {
        { owner, stage -> if (owner == activeId) stages.value = stage }
    }
    val tempo = stages.value.takeIf { showHeader && activeBeat?.beatType == com.example.domain.engine.DailyBeatType.NATIVE_SPEED_ECHO }
    val stageContent: @Composable () -> Unit = {
        CompositionLocalProvider(LocalSessionDepthStage provides true, LocalTempoStageDispatch provides setStage) { content() }
    }

    Box(
        modifier = modifier.fillMaxSize(),
        contentAlignment = Alignment.TopCenter
    ) {
        val stageIndex = queue.indexOfFirst { it.id == activeBeat?.id }
            .let { if (it < 0) (queue.size - 1).coerceAtLeast(0) else it }
        val base = SessionDepthCamera.frame(cover = !showHeader, index = stageIndex, total = queue.size)
        val offset = tempo?.offset ?: 0f
        SessionDepthStage(if (tempo == null) base else base.copy(
            centerX = base.centerX + offset * .30f, centerY = base.centerY - offset * .12f,
            zoom = base.zoom + offset * .40f, tilt = base.tilt - offset * 20f))
        val subject = rememberSonareCinematicChapter(
            (SessionDepthCamera.sculptureChapter(!showHeader, stageIndex, queue.size) + offset * .60f).coerceIn(0f, 1f))
        val viewport = LocalConfiguration.current
        val compact = viewport.screenHeightDp < 685 || androidx.compose.ui.platform.LocalDensity.current.fontScale > 1.25f
        SonareCinematicBay(subject, if (compact) 170.dp else 232.dp,
            theatreAlpha = if (!showHeader) .74f else if (tempo == null) .24f else .34f + offset * .23f,
            modifier = Modifier.align(Alignment.TopCenter).widthIn(max = 605.dp)
                .padding(top = if (compact) 44.dp else 60.dp, start = 16.dp, end = 16.dp),
            surfaceTag = "session_sound_object_pane")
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
                        stageContent()
                    }
                }
                Column(
                    modifier = Modifier
                        .weight(0.38f)
                        .fillMaxHeight()
                        .padding(top = DsSpace.lg, end = DsSpace.lg)
                ) {
                    SessionHeader(
                        queue = queue,
                        activeBeat = activeBeat,
                        etaMinutes = eta,
                        onExit = onExit,
                        rationaleOpen = rationaleOpen,
                        onToggleRationale = onToggleRationale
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
                        queue = queue,
                        activeBeat = activeBeat,
                        etaMinutes = eta,
                        onExit = onExit,
                        rationaleOpen = rationaleOpen,
                        onToggleRationale = onToggleRationale
                    )
                }

                Column(
                    modifier = Modifier
                        .weight(1f)
                        .fillMaxWidth()
                ) {
                    stageContent()
                }
            }
        }
    }
}

/**
 * One contextual line (step position + remaining time), one quiet phase
 * indicator, and the controller rationale behind an on-demand disclosure.
 * Everything else that used to live here (DEINE SESSION, phase headline,
 * 03/07, profile pill, LIVE, separate progress/N-min row and the telemetry
 * footer) was redundant and is intentionally gone.
 */
@OptIn(ExperimentalLayoutApi::class)
@Composable
internal fun SessionHeader(
    queue: List<com.example.domain.engine.DailySessionBeat>,
    activeBeat: com.example.domain.engine.DailySessionBeat?,
    etaMinutes: Int,
    modifier: Modifier = Modifier,
    onExit: (() -> Unit)? = null,
    rationaleOpen: Boolean,
    onToggleRationale: () -> Unit
) {
    val palette = LocalVibePalette.current
    val phase = activeBeat?.sessionPhase
    val totalSectors = queue.size.coerceAtLeast(1)
    val activeIdx = queue.indexOfFirst { it.id == activeBeat?.id }
    val currentSector = if (activeIdx >= 0) activeIdx + 1 else totalSectors

    val reason = activeBeat?.let(SessionPlayerTransitions::visibleBeatReason)
    val objective = activeBeat?.let(SessionPlayerTransitions::visibleBeatObjective)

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
            val configuration = LocalConfiguration.current
            val compactMeta = LocalDensity.current.fontScale > 1.25f || configuration.screenWidthDp < 350
            val hasWhy = reason != null || objective != null
            val showWhyStep = rationaleOpen && hasWhy
            val whyLabel = if (showWhyStep) "Warum dieser Schritt? ausblenden" else "Warum dieser Schritt?"
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(DsSpace.sm),
                verticalAlignment = if (compactMeta) Alignment.CenterVertically else Alignment.Top
            ) {
                onExit?.let { SessionExitDisc(it) }
                Column(modifier = Modifier.weight(1f).padding(top = if (compactMeta) 0.dp else 4.dp), verticalArrangement = Arrangement.spacedBy(3.dp)) {
                    Text(
                        text = if (compactMeta) "Schritt $currentSector von $totalSectors"
                        else "SCHRITT $currentSector VON $totalSectors" + (if (activeBeat != null) " · ≈ $etaMinutes MIN" else ""),
                        style = if (compactMeta) com.example.ui.ds.DaylightLabel.copy(letterSpacing = 0.15.sp)
                            else com.example.ui.ds.DaylightLabel,
                        color = com.example.ui.ds.SonareColor.TextSecondary,
                        modifier = Modifier.testTag("session_step_position")
                    )
                    if (!compactMeta) phase?.let {
                        Text(it.labelDe, style = com.example.ui.ds.daylightSerif(18.sp, lineHeightEm = 1.15f),
                            color = com.example.ui.ds.SonareColor.TextPrimary)
                    }
                }
                if (hasWhy) {
                    Box(
                        modifier = Modifier.heightIn(min = 48.dp).then(if (compactMeta) Modifier.size(48.dp) else Modifier)
                            .clip(androidx.compose.foundation.shape.CircleShape)
                            .testTag("session_why_step")
                            .clickable(role = androidx.compose.ui.semantics.Role.Button, onClick = onToggleRationale)
                            .semantics { contentDescription = whyLabel },
                        contentAlignment = Alignment.Center
                    ) {
                        val tint = com.example.ui.ds.SonareColor.AccentText
                        val badge = Modifier.clip(androidx.compose.foundation.shape.CircleShape)
                            .background(com.example.ui.ds.SonareColor.Accent.copy(alpha = if (showWhyStep) 0.28f else 0.14f))
                        if (compactMeta) {
                            Box(badge.size(36.dp), contentAlignment = Alignment.Center) {
                                androidx.compose.material3.Icon(androidx.compose.material.icons.Icons.Rounded.Info, contentDescription = null,
                                    modifier = Modifier.size(20.dp), tint = tint)
                            }
                        } else {
                            Text("Warum?", style = com.example.ui.ds.DaylightLabel, color = tint, modifier = badge.padding(horizontal = 12.dp, vertical = 7.dp))
                        }
                    }
                }
            }

            // Give phase and remaining time the full measure at large text,
            // instead of placing two tall labels between the fixed controls.
            if (compactMeta && activeBeat != null) FlowRow(Modifier.fillMaxWidth().testTag("session_compact_meta"),
                horizontalArrangement = Arrangement.spacedBy(14.dp, Alignment.CenterHorizontally),
                verticalArrangement = Arrangement.spacedBy(2.dp)) {
                phase?.let {
                    Text(it.labelDe, style = com.example.ui.ds.daylightSerif(16.sp, lineHeightEm = 1.15f),
                        color = com.example.ui.ds.SonareColor.TextPrimary)
                }
                Text("Ca. $etaMinutes Min.", style = MaterialTheme.typography.bodySmall,
                    modifier = Modifier.clearAndSetSemantics { contentDescription = "Ca. $etaMinutes Minuten verbleibend" },
                    color = com.example.ui.ds.SonareColor.TextSecondary)
            }

            // The rail is position, not a score or a timer.
            val trackCount = totalSectors.coerceAtMost(SessionRailLight.MAX_TRACKS)
            val railPosition = SessionRailLight.displayPosition(currentSector, totalSectors)
            val motionActive = com.example.ui.ds.LocalSonareReveal.current && !com.example.ui.theme.renderAnimationsStatic
            val railLight by animateFloatAsState(
                targetValue = railPosition,
                animationSpec = tween(if (motionActive) 235 else 0, easing = com.example.ui.ds.SonareMotion.EaseEnter),
                label = "real_session_phase_light"
            )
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
                    for (n in 1..trackCount) {
                        val realTrack = kotlin.math.round(railPosition).toInt() + 1
                        val done = n < realTrack
                        val current = n == realTrack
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
                // The state rail remains readable and accessible at rest. A separate light
                // travels on top; it doesn't intercept taps or imply elapsed time or mastery.
                Canvas(Modifier.matchParentSize()) {
                    val x = SessionRailLight.centerX(size.width, 4.dp.toPx(), trackCount, railLight)
                    val center = Offset(x, size.height / 2f)
                    val halo = com.example.ui.ds.SonareColor.AccentText
                    val radius = minOf(size.height * 0.85f, 10.dp.toPx())
                    if (radius > 0f) {
                        drawCircle(Brush.radialGradient(listOf(halo.copy(alpha = 0.54f), halo.copy(alpha = 0f)),
                            center = center, radius = radius), radius, center)
                        drawCircle(halo, radius = minOf(2.dp.toPx(), size.height / 4f), center = center)
                    }
                }
            }

            if (hasWhy) {
                if (showWhyStep) {
                    val rationaleScroll = rememberScrollState()
                    Box(
                        modifier = Modifier.fillMaxWidth()
                            .heightIn(max = (configuration.screenHeightDp * .22f).coerceIn(80f, 180f).dp)
                            .clip(RoundedCornerShape(12.dp))
                            .background(com.example.ui.ds.SonareColor.Canvas.copy(alpha = .86f)),
                    ) {
                        Column(
                            modifier = Modifier.fillMaxWidth()
                                .testTag("session_why_step_content")
                                .verticalScroll(rationaleScroll)
                                .padding(start = DsSpace.sm, end = DsSpace.lg, top = DsSpace.sm, bottom = DsSpace.sm),
                            verticalArrangement = Arrangement.spacedBy(DsSpace.xs)
                        ) {
                            objective?.let {
                                Text(it, style = MaterialTheme.typography.bodySmall, color = palette.imprintStageSubtext)
                            }
                            reason?.let {
                                Text(it, style = MaterialTheme.typography.bodySmall, color = palette.textSecondary,
                                    modifier = Modifier.testTag("session_why_step_reason"))
                            }
                        }
                        Canvas(Modifier.matchParentSize()) {
                            val overflow = rationaleScroll.maxValue
                            if (overflow > 0 && overflow < Int.MAX_VALUE && size.height > 20.dp.toPx()) {
                                val track = size.height - 16.dp.toPx()
                                val thumb = (track * size.height / (size.height + overflow)).coerceIn(12.dp.toPx(), track)
                                val x = size.width - 8.dp.toPx()
                                val top = 8.dp.toPx() + (track - thumb) * rationaleScroll.value / overflow
                                drawLine(com.example.ui.ds.SonareColor.TextSecondary.copy(alpha = .72f),
                                    Offset(x, top), Offset(x, top + thumb), 2.dp.toPx(), androidx.compose.ui.graphics.StrokeCap.Round)
                            }
                        }
                    }
                }
            }
        }
    }
}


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
