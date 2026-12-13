package com.example.ui.ds

import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp

/** Outcome of one answer option. */
enum class SonareChoiceState { Open, Correct, Wrong, Dimmed }

/**
 * One answer option, the shared look of every multiple-choice surface (premium transformation,
 * 12 Dec 2026): a glass row with a letter disc; the outcome lights it with the success or error
 * token, adds an icon and a word (never colour alone), dims the rest, and shakes a wrong pick once
 * (not under reduced motion or in static renders). [modifier] carries the caller's test tag.
 */
@Composable
fun SonareChoiceRow(
    letter: Char,
    text: String,
    state: SonareChoiceState,
    enabled: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val tone: Color? = when (state) {
        SonareChoiceState.Correct -> SonareColor.SuccessText
        SonareChoiceState.Wrong -> SonareColor.ErrorText
        else -> null
    }
    val shape = RoundedCornerShape(16.dp)
    val fill by animateColorAsState(
        tone?.copy(alpha = 0.16f) ?: SonareColor.Surface2.copy(alpha = 0.72f),
        tween(SonareMotion.FEEDBACK_MS), label = "choiceFill"
    )
    val rim by animateColorAsState(
        tone?.copy(alpha = 0.70f) ?: Color.White.copy(alpha = 0.10f),
        tween(SonareMotion.FEEDBACK_MS), label = "choiceRim"
    )
    val shake = remember { Animatable(0f) }
    val reveal = LocalSonareReveal.current
    LaunchedEffect(state) {
        if (state == SonareChoiceState.Wrong && reveal && !com.example.ui.theme.renderAnimationsStatic) {
            for (dx in listOf(10f, -8f, 6f, -4f, 0f)) shake.animateTo(dx, tween(45))
        }
    }
    Box(
        modifier = modifier
            .fillMaxWidth()
            .heightIn(min = 52.dp)
            .graphicsLayer {
                translationX = shake.value * density
                alpha = if (state == SonareChoiceState.Dimmed) 0.55f else 1f
            }
            .clip(shape)
            .background(fill, shape)
            .border(1.dp, rim, shape)
            .clickable(enabled = enabled, role = Role.Button, onClick = onClick)
    ) {
        Row(Modifier.padding(horizontal = 12.dp, vertical = 12.dp), verticalAlignment = Alignment.CenterVertically) {
            Box(
                Modifier
                    .size(28.dp)
                    .clip(CircleShape)
                    .background(tone?.copy(alpha = 0.28f) ?: SonareColor.Accent.copy(alpha = 0.16f)),
                contentAlignment = Alignment.Center
            ) {
                Text("$letter", style = DaylightLabel, color = tone ?: SonareColor.AccentText)
            }
            Text(
                text,
                style = MaterialTheme.typography.bodyLarge,
                color = SonareColor.TextPrimary,
                modifier = Modifier.weight(1f).padding(start = 12.dp)
            )
            if (tone != null) {
                Icon(
                    if (state == SonareChoiceState.Correct) Icons.Rounded.Check else Icons.Rounded.Close,
                    contentDescription = null,
                    tint = tone,
                    modifier = Modifier.padding(start = 10.dp).size(18.dp)
                )
                Text(
                    if (state == SonareChoiceState.Correct) "Richtig" else "Nicht richtig",
                    style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                    color = tone,
                    modifier = Modifier.padding(start = 4.dp)
                )
            }
        }
    }
}
