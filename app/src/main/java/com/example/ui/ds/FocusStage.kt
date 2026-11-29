package com.example.ui.ds

import androidx.compose.animation.Crossfade
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.IntrinsicSize
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.domain.engine.SessionPhase
import com.example.ui.theme.LocalReducedMotion
import com.example.ui.theme.LocalVibePalette
import com.example.ui.theme.Motion
import com.example.ui.theme.reducedDuration

/**
 * Focus Stage signature pieces (27 Nov 2026): the phase ribbon — Discover to
 * Retain as one thin amber stage — and the quiet amber annotation style for
 * verdicts on the learner's production. The ribbon animates its phase change
 * (a short fill sweep plus label crossfade, item 22) and falls back to the
 * original static render under reduced motion.
 */

/** The seven Focus Stage phases in loop order, with their German labels. */
internal val focusStagePhases: List<SessionPhase> = SessionPhase.LOOP

/**
 * The phase ribbon: one row of seven segments, filled up to and including the
 * current phase in amber, the rest in quiet track color. The current phase's
 * German label sits under the ribbon. [phase] of null renders the full track
 * dimmed (no active phase yet) without reserving different space.
 */
@Composable
fun DsPhaseRibbon(
    phase: SessionPhase?,
    modifier: Modifier = Modifier
) {
    val palette = LocalVibePalette.current
    val reducedMotion = LocalReducedMotion.current
    val currentIndex = phase?.let { focusStagePhases.indexOf(it) } ?: -1
    // Sound language (item 2): a quiet tick when the session moves forward —
    // not on mount (P2-20): the effect used to fire with the initial phase,
    // and on any phase change, not just a forward move.
    var previousPhase by androidx.compose.runtime.remember {
        androidx.compose.runtime.mutableStateOf<SessionPhase?>(null)
    }
    androidx.compose.runtime.LaunchedEffect(phase) {
        val prev = previousPhase
        if (phase != null && prev != null) {
            val prevIndex = focusStagePhases.indexOf(prev)
            val newIndex = focusStagePhases.indexOf(phase)
            if (newIndex > prevIndex) {
                com.example.ui.sound.FocusStageSoundManager.play(
                    com.example.ui.sound.FocusStageSoundManager.Cue.PHASE_TICK
                )
            }
        }
        previousPhase = phase
    }
    // Item 22: each segment sweeps its fill in, the label crossfades. The
    // animation duration collapses to 0 under reduced motion, which restores
    // the original static render.
    val fillDuration = reducedDuration(reducedMotion, Motion.FEEDBACK_MS)

    Column(modifier = modifier.fillMaxWidth(), verticalArrangement = Arrangement.spacedBy(4.dp)) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .semantics {
                    contentDescription = if (phase == null) {
                        "Sitzungsphasen: noch nicht gestartet"
                    } else {
                        "Phase ${currentIndex + 1} von ${focusStagePhases.size}: ${phase.labelDe}"
                    }
                },
            horizontalArrangement = Arrangement.spacedBy(4.dp)
        ) {
            focusStagePhases.forEachIndexed { index, current ->
                val filled = index <= currentIndex
                val fillProgress by animateFloatAsState(
                    targetValue = if (filled) 1f else 0f,
                    animationSpec = tween(fillDuration, delayMillis = fillDuration / 2 * index, easing = Motion.easeEnter),
                    label = "ribbonSegment-$index"
                )
                val segmentColor = when {
                    filled && phase != null -> palette.primaryAccent
                    filled -> palette.primaryAccent.copy(alpha = 0.45f)
                    else -> palette.primaryAccent.copy(alpha = 0.14f)
                }
                Box(
                    modifier = Modifier
                        .weight(1f)
                        .height(3.dp)
                        .clip(RoundedCornerShape(palette.visualStyle.trackRadiusDp.dp))
                        .background(palette.primaryAccent.copy(alpha = 0.14f))
                ) {
                    Box(
                        modifier = Modifier
                            .fillMaxWidth(fillProgress)
                            .height(3.dp)
                            .clip(RoundedCornerShape(palette.visualStyle.trackRadiusDp.dp))
                            .background(segmentColor)
                    )
                }
            }
        }
        Crossfade(
            targetState = phase,
            animationSpec = tween(fillDuration, easing = Motion.easeEnter),
            label = "ribbonLabel",
            modifier = Modifier.fillMaxWidth()
        ) { labelPhase ->
            Text(
                text = if (labelPhase == null) {
                    "Sieben Phasen warten"
                } else {
                    "${labelPhase.labelDe} · ${labelPhase.purposeDe}"
                },
                style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.SemiBold),
                color = if (labelPhase == null) palette.textSecondary else palette.primaryAccent,
                maxLines = 1
            )
        }
    }
}

/**
 * Quiet amber annotation for verdicts on the learner's production: an amber
 * rule, the verdict in amber, optional detail in silver — never a popup.
 */
@Composable
fun DsAmberAnnotation(
    verdict: String,
    detail: String? = null,
    modifier: Modifier = Modifier
) {
    val palette = LocalVibePalette.current
    Row(
        modifier = modifier
            .fillMaxWidth()
            .height(IntrinsicSize.Min)
            .clip(RoundedCornerShape(palette.visualStyle.smallRadiusDp.dp))
            .background(palette.primaryAccent.copy(alpha = 0.10f))
            .padding(horizontal = 12.dp, vertical = 10.dp),
        horizontalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        Box(
            modifier = Modifier
                .width(2.dp)
                // Spans the annotation (P2-21): was a fixed 40 dp while the
                // verdict/detail can wrap to several lines. The Row's
                // IntrinsicSize.Min height makes fillMaxHeight mean the
                // content height, not the incoming max constraint.
                .fillMaxHeight()
                // No radius token (28 Nov 2026): 1.dp is this 40dp bar's near-square edge, not a scale step.
                .clip(RoundedCornerShape(1.dp))
                .background(palette.primaryAccent)
        )
        Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
            Text(
                text = verdict,
                style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold),
                color = palette.primaryAccent
            )
            if (detail != null) {
                Text(
                    text = detail,
                    style = MaterialTheme.typography.bodySmall,
                    color = palette.textSecondary
                )
            }
        }
    }
}
