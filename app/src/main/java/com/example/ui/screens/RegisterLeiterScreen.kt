package com.example.ui.screens

import com.example.ui.ds.GlassPanel
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.wrapContentHeight
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.foundation.layout.padding
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.domain.registerladder.RegisterLadder
import com.example.domain.registerladder.RegisterLevel
import com.example.ui.ds.DaylightColors
import com.example.ui.ds.DsSpace
import com.example.ui.ds.daylightSerif

/**
 * Register-Leiter screen — Lane H, 2 Dec 2026 (Instinct). UNCOMPILED locally.
 *
 * Two modes: browse the authored ladders, or quiz yourself on which
 * expression fits a register. Content comes from [RegisterLadder.entries].
 */

internal fun registerLevelLabel(level: RegisterLevel): String = when (level) {
    RegisterLevel.COLLOQUIAL -> "Umgangssprachlich"
    RegisterLevel.NEUTRAL -> "Neutral"
    RegisterLevel.FORMAL -> "Formell"
}

internal const val REGISTER_PAGE_SIZE = 4

@Composable
fun RegisterLeiterScreen(
    onBack: () -> Unit,
    modifier: Modifier = Modifier,
) {
    var quizMode by remember { mutableStateOf(false) }

    LaneHDaylightScreen(
        kicker = "Register-Leiter",
        hero = LaneHHero.LADDER,
        title = if (quizMode) "Welches Wort passt?" else "Drei Leitern, ein Wissen.",
        subtitle = if (quizMode) "Wähle den Ausdruck, der zum Register passt."
        else "Dieselbe Sache, dreimal gesagt: locker, neutral, formell.",
        onBack = onBack,
        modifier = modifier,
    ) {
        if (quizMode) {
            RegisterQuiz(onExitQuiz = { quizMode = false })
        } else {
            // Render ladders in pages: a short first screen keeps the tree small.
            var visibleCount by remember { mutableIntStateOf(REGISTER_PAGE_SIZE) }
            RegisterLadder.entries.take(visibleCount).forEach { entry ->
                var showDetails by remember(entry.concept) { mutableStateOf(false) }
                GlassPanel {
                    Text(
                        text = entry.concept.uppercase(),
                        style = MaterialTheme.typography.labelSmall,
                        color = DaylightColors.Cream,
                    )
                    RegisterLevel.entries.forEach { level ->
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(DsSpace.md),
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            Text(
                                text = registerLevelLabel(level),
                                style = MaterialTheme.typography.labelMedium,
                                color = DaylightColors.Ivory.copy(alpha = 0.78f),
                                modifier = Modifier.weight(0.38f),
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                            )
                            Text(
                                text = entry.expressionFor(level),
                                style = daylightSerif(18.sp),
                                color = DaylightColors.Ivory,
                                modifier = Modifier.weight(0.62f),
                                maxLines = 2,
                                overflow = TextOverflow.Ellipsis,
                            )
                        }
                    }
                    com.example.ui.ds.AppButton(
                        text = if (showDetails) "Details ausblenden" else "Details",
                        onClick = { showDetails = !showDetails },
                        style = com.example.ui.ds.AppButtonStyle.Tertiary,
                        tag = "register-details-toggle",
                        fullWidth = false,
                    )
                    if (showDetails) {
                        Text(
                            text = entry.note,
                            style = MaterialTheme.typography.bodyMedium,
                            color = DaylightColors.Ivory.copy(alpha = 0.92f),
                        )
                    }
                }
            }
            if (visibleCount < RegisterLadder.entries.size) {
                DaylightPrimaryButton(
                    text = "Mehr Leitern zeigen",
                    onClick = { visibleCount += REGISTER_PAGE_SIZE },
                    testTag = "register-show-more",
                )
            }
            DaylightPrimaryButton(
                text = "Quiz starten",
                onClick = { quizMode = true },
                testTag = "register-start-quiz",
            )
        }
        // Audit fix (3 Dec 2026, Instinct): the ladder content is marked as
        // machine-reviewed so nobody reads it as an editor-curated source.
        Text(
            text = RegisterLadder.CONTENT_REVIEW_NOTE,
            style = MaterialTheme.typography.bodySmall,
            color = DaylightColors.Ivory.copy(alpha = 0.72f),
            modifier = Modifier.testTag("register-review-note"),
        )
    }
}

@Composable
private fun RegisterQuiz(onExitQuiz: () -> Unit) {
    val quizEntries = remember { RegisterLadder.fullSpreadEntries() }
    var index by remember { mutableIntStateOf(0) }
    var target by remember { mutableStateOf(RegisterLevel.FORMAL) }
    var picked by remember { mutableStateOf<String?>(null) }

    if (index >= quizEntries.size) {
        GlassPanel {
            Text(
                text = "Geschafft.",
                style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                color = DaylightColors.Ivory,
            )
            Text(
                text = "${quizEntries.size} Registerfragen beantwortet.",
                style = MaterialTheme.typography.bodyMedium,
                color = DaylightColors.Ivory.copy(alpha = 0.92f),
            )
        }
        DaylightPrimaryButton(text = "Zurück zur Leiter", onClick = onExitQuiz, testTag = "register-quiz-done")
        return
    }

    val entry = quizEntries[index]
    val item = remember(entry.id, target) {
        RegisterLadder.quizItem(entry.id, target, shuffleSeed = index)!!
    }

    GlassPanel {
        Text(
            text = "FRAGE ${index + 1} VON ${quizEntries.size}",
            style = MaterialTheme.typography.labelSmall,
            color = DaylightColors.Cream,
        )
        Text(
            text = "„${item.concept}“ · ${registerLevelLabel(item.targetLevel)}?",
            style = daylightSerif(22.sp),
            color = DaylightColors.Ivory,
        )
        item.options.forEach { option ->
            val isCorrect = option == item.correctOption
            val showState = picked != null
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .heightIn(min = 56.dp)
                    .clip(androidx.compose.foundation.shape.RoundedCornerShape(12.dp))
                    .background(
                        when {
                            showState && isCorrect -> DaylightColors.Hoeren.copy(alpha = 0.16f)
                            showState && option == picked -> DaylightColors.Sprechen.copy(alpha = 0.16f)
                            else -> androidx.compose.ui.graphics.Color.White.copy(alpha = 0.06f)
                        }
                    )
                    .clickable(enabled = picked == null, role = Role.Button) { picked = option }
                    .padding(horizontal = 16.dp)
                    .testTag("register-option-$option"),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Text(
                    text = option,
                    style = MaterialTheme.typography.bodyLarge,
                    color = when {
                        showState && isCorrect -> DaylightColors.Hoeren
                        showState && option == picked -> DaylightColors.Sprechen
                        else -> DaylightColors.Ivory
                    },
                    modifier = Modifier.weight(1f),
                )
                // Colour is never the only signal: a mark plus a spoken state (WCAG 1.4.1).
                if (showState && (isCorrect || option == picked)) {
                    Icon(
                        if (isCorrect) Icons.Rounded.Check else Icons.Rounded.Close,
                        contentDescription = if (isCorrect) "Richtig" else "Nicht richtig",
                        tint = if (isCorrect) DaylightColors.Hoeren else DaylightColors.Sprechen,
                        modifier = Modifier.size(24.dp).testTag("register-mark-$option"),
                    )
                }
            }
        }
        if (picked != null) {
            Text(
                text = if (picked == item.correctOption) "Richtig." else "Passend wäre: ${item.correctOption}",
                style = MaterialTheme.typography.bodyMedium.copy(fontWeight = FontWeight.Bold),
                color = DaylightColors.Ivory,
                modifier = Modifier.testTag("register-feedback"),
            )
        }
    }

    if (picked != null) {
        DaylightPrimaryButton(
            text = if (index + 1 < quizEntries.size) "Weiter" else "Ergebnis",
            onClick = {
                index += 1
                target = RegisterLevel.entries[index % RegisterLevel.entries.size]
                picked = null
            },
            testTag = "register-next",
        )
    }
}
