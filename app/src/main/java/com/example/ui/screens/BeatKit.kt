package com.example.ui.screens

import androidx.compose.foundation.background
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.geometry.Offset
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.disabled
import androidx.compose.ui.semantics.role
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.domain.model.C1VocabCard
import com.example.ui.ds.DsMood
import com.example.ui.ds.DsSpace
import com.example.ui.ds.Immersive
import com.example.ui.ds.SkillAccent
import com.example.ui.ds.pressScale
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.automirrored.rounded.ArrowForward
import com.example.ui.icons.AppIcon

/**
 * Immersive drop-ins for the session beat screens (4 Dec 2026, redesign worker 1, UNCOMPILED).
 * Same parameter names as the old DsGlowButton / DaylightPrimaryButton / DsGhostAction / DsCard /
 * DaylightCard, so call sites only change the function name. No outlines anywhere:
 * primary = solid white pill, secondary = glass pill, panel = flat glass.
 */
private val BeatAccent = SkillAccent.Pruefung

/** Step headline for every beat and deck card; German compounds hyphenate instead of breaking mid-word. */
// Premium wave 1 (12 Dec 2026): the editorial display serif of Heute and Studio, so a step reads like the
// same publication instead of switching to a heavy sans the moment the session starts.
internal val BeatHeadlineStyle: TextStyle = com.example.ui.ds.daylightSerif(32.sp, lineHeightEm = 1.08f)

@Composable
internal fun BeatPrimary(
    text: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    mood: DsMood = DsMood.PRIMARY,
    icon: AppIcon? = null,
    enabled: Boolean = true,
    testTag: String? = null,
) {
    com.example.ui.ds.AppButton(
        text, onClick, modifier, com.example.ui.ds.AppButtonStyle.Primary,
        trailingIcon = Icons.AutoMirrored.Rounded.ArrowForward,
        enabled = enabled, tag = testTag
    )
}

@Composable
internal fun BeatGhost(
    text: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    testTag: String? = null,
    background: Color? = null,
) {
    val label = text.trim()
    when {
        label.contains("überspringen", ignoreCase = true) -> com.example.ui.ds.AppButton(label, onClick, modifier, com.example.ui.ds.AppButtonStyle.Tertiary, tag = testTag)
        label.startsWith("Zurück") -> com.example.ui.ds.AppButton(
            label, onClick, modifier, com.example.ui.ds.AppButtonStyle.Secondary,
            icon = Icons.AutoMirrored.Rounded.ArrowBack, tag = testTag
        )
        else -> com.example.ui.ds.AppButton(label, onClick, modifier, com.example.ui.ds.AppButtonStyle.Secondary, tag = testTag)
    }
}

/** Beat panel. Since 10 Dec 2026 an alias of [com.example.ui.ds.SonareCard] (design-system consolidation). */
@Composable
internal fun BeatPanel(
    modifier: Modifier = Modifier,
    onClick: (() -> Unit)? = null,
    contentPadding: Dp = DsSpace.lg,
    content: @Composable ColumnScope.() -> Unit,
) {
    com.example.ui.ds.SonareCard(modifier = modifier.fillMaxWidth(), onClick = onClick, contentPadding = contentPadding) {
        Column(verticalArrangement = Arrangement.spacedBy(DsSpace.sm), content = content)
    }
}


/**
 * 6 Dec 2026 (worker 3, owner directive interaction-first): exact normalized phrase →
 * curriculum card id. Deliberately exact only: a fuzzy near-match would feed the SRS
 * evidence for the wrong card, and a fake rating is worse than none.
 */
internal fun matchVocabCardId(phrase: String, cards: List<C1VocabCard>): String? {
    fun normalize(s: String): String = s.trim().lowercase().replace(Regex("\\s+"), " ")
    val wanted = normalize(phrase)
    if (wanted.isEmpty()) return null
    return cards.firstOrNull { normalize(it.expression) == wanted }?.id
}

/**
 * Forward a vocab self-rating (1 = Nochmal, 3 = Gewusst, the VisualMemoryCard scale) to
 * the SRS only when the word carries a real card id from [matchVocabCardId]. Words
 * without one stay self-check; nothing is recorded for them.
 */
internal fun forwardSrsRating(
    cardsById: Map<String, C1VocabCard>,
    onRateSrsCard: (C1VocabCard, Int) -> Unit
): (VocabWord, Int) -> Unit = { word, rating ->
    word.cardId?.let(cardsById::get)?.let { card -> onRateSrsCard(card, rating) }
}

/** Self-contained quiet stage for a beat step: muted accent gradient and one soft top wash. Draws its own ground, so it also holds when no backdrop is behind it. */
internal fun Modifier.beatStage(accent: SkillAccent): Modifier = this
    .clip(RoundedCornerShape(16.dp))
    .background(Immersive.Surface1)
    .drawBehind {
        // Spec 1 and 6: flat Surface 1 with a 2dp skill rule on top. No wash.
        drawRect(accent.bright.copy(alpha = 0.75f), Offset.Zero, androidx.compose.ui.geometry.Size(size.width, 2.dp.toPx()))
    }

/** Response field shared by the production rooms: glass container, no outline, 22 dp corners, 48 dp+ target. */
@Composable
internal fun BeatResponseField(
    value: String,
    onValueChange: (String) -> Unit,
    modifier: Modifier = Modifier,
    label: String? = null,
    enabled: Boolean = true,
    minLines: Int = 4,
) {
    androidx.compose.material3.OutlinedTextField(
        value = value,
        onValueChange = onValueChange,
        modifier = modifier.fillMaxWidth(),
        minLines = minLines,
        enabled = enabled,
        label = label?.let { { Text(it) } },
        shape = RoundedCornerShape(22.dp),
        colors = androidx.compose.material3.OutlinedTextFieldDefaults.colors(
            focusedContainerColor = Immersive.Glass,
            unfocusedContainerColor = Immersive.Glass,
            disabledContainerColor = Immersive.Glass,
            errorContainerColor = Immersive.Glass,
            focusedBorderColor = Color.Transparent,
            unfocusedBorderColor = Color.Transparent,
            disabledBorderColor = Color.Transparent,
            errorBorderColor = Color.Transparent,
            focusedTextColor = Color.White,
            unfocusedTextColor = Color.White,
            disabledTextColor = Color.White.copy(alpha = 0.7f),
            cursorColor = Color.White
        )
    )
}

/** Status line for evaluation states: a quiet glass pill, red text only for errors. */
@Composable
internal fun BeatStatusNote(text: String, isError: Boolean = false, modifier: Modifier = Modifier) {
    val palette = com.example.ui.theme.LocalVibePalette.current
    Text(
        text,
        style = androidx.compose.material3.MaterialTheme.typography.bodySmall,
        color = if (isError) palette.warningRed else palette.textSecondary,
        modifier = modifier.fillMaxWidth().clip(RoundedCornerShape(12.dp)).background(Immersive.Glass).padding(horizontal = 14.dp, vertical = 10.dp)
    )
}
