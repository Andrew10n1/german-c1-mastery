package com.example.ui.components

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp

/**
 * Success-reward layer for learner micro-interactions.
 *
 * Motion rework (29 Nov 2026, recon-opening-motion §B2-15/16, §C2): the
 * particle burst, the expanding ring and the snap pop are gone. A
 * celebration that marks *that* you were right without saying *what* was
 * right fails the bar — it is decoration, not learning. [SuccessBurst]
 * now renders only a quiet static confirmation carrying the rule that was
 * applied ([verdict]); [SnapScale] renders its content unchanged.
 *
 * There is no animation left in this file, so reduced motion and full
 * motion render identically — nothing to gate, nothing that can be missed.
 * Hosts that pass no verdict get no celebration at all: the snap-puzzle
 * host passes none, so its burst is gone too (its solved state is already
 * visible in the puzzle itself).
 */
data class SuccessToken(val id: Long)

/**
 * Quiet static confirmation of a correct answer. Renders only when a
 * [trigger] fired AND the host supplies the rule that was applied as
 * [verdict] (e.g. the CheckStage rule text); otherwise renders nothing.
 * Static by construction — no entrance, no fade, no motion of any kind.
 */
@Composable
fun SuccessBurst(
    trigger: SuccessToken?,
    accent: Color,
    modifier: Modifier = Modifier,
    verdict: String? = null
) {
    if (trigger == null || verdict == null) return
    Surface(
        modifier = modifier,
        shape = RoundedCornerShape(12.dp),
        color = accent.copy(alpha = 0.14f),
        border = BorderStroke(1.dp, accent.copy(alpha = 0.4f))
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp),
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(
                text = "✓",
                style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Bold),
                color = accent,
                // Decorative glyph: the verdict text next to it carries the meaning.
                modifier = Modifier.clearAndSetSemantics { }
            )
            Text(
                text = verdict,
                style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Bold),
                color = accent
            )
        }
    }
}

/**
 * Formerly a springy success pop; the pop is gone (decorative, no
 * information). The wrapper now renders its content unchanged, so existing
 * hosts keep compiling with no behaviour change. Hosts that want a success
 * mark use [SuccessBurst] with a verdict instead.
 */
@Composable
fun SnapScale(
    trigger: SuccessToken?,
    content: @Composable () -> Unit
) {
    content()
}
