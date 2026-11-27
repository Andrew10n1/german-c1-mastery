package com.example.ui.ds

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.domain.engine.SessionPhase
import com.example.ui.theme.LocalVibePalette

/**
 * Focus Stage signature pieces (27 Nov 2026): the phase ribbon — Discover to
 * Retain as one thin amber stage — and the quiet amber annotation style for
 * verdicts. Both are static (no looping motion), so they are safe under
 * reduced-motion preferences by construction.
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
    val currentIndex = phase?.let { focusStagePhases.indexOf(it) } ?: -1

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
                Box(
                    modifier = Modifier
                        .weight(1f)
                        .height(3.dp)
                        .clip(RoundedCornerShape(2.dp))
                        .background(
                            when {
                                filled && phase != null -> palette.primaryAccent
                                filled -> palette.primaryAccent.copy(alpha = 0.45f)
                                else -> palette.primaryAccent.copy(alpha = 0.14f)
                            }
                        )
                )
            }
        }
        Text(
            text = if (phase == null) {
                "Sieben Phasen warten"
            } else {
                "${phase.labelDe} · ${phase.purposeDe}"
            },
            style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.SemiBold),
            color = if (phase == null) palette.textSecondary else palette.primaryAccent,
            maxLines = 1
        )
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
            .clip(RoundedCornerShape(palette.visualStyle.smallRadiusDp.dp))
            .background(palette.primaryAccent.copy(alpha = 0.10f))
            .padding(horizontal = 12.dp, vertical = 10.dp),
        horizontalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        Box(
            modifier = Modifier
                .width(2.dp)
                .height(40.dp)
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
