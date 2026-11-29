package com.example.ui.components.visuallearning

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.audio.HybridC1AudioController
import com.example.ui.ds.DsCard
import com.example.ui.ds.DsGhostAction
import com.example.ui.ds.DsKickerStyle
import com.example.ui.ds.DsMood
import com.example.ui.ds.DsPill
import com.example.ui.ds.DsSpace
import com.example.ui.theme.DsArticleTitle
import com.example.ui.theme.DsReadingBody
import com.example.ui.theme.LocalVibePalette

/**
 * Partnerwahl (29 Nov 2026, innovation run): the collocation partner
 * choice for the card on stage. The learner completes the
 * dictionary-form frame by choosing the natural partner from four real
 * bank words, then sees the full attested sentence as evidence.
 *
 * How it teaches: the blank forces retrieval of the partner from the
 * learner's own collocation knowledge — the answer is never displayed
 * before the choice. The distractors are real partners of other
 * collocations (same form: verbs among verbs, adjectives among
 * adjectives), so the choice tests which partner belongs to THIS noun,
 * not which word class fits the blank. The reveal then teaches twice:
 * the full expression with the partner emphasised, and the attested
 * example sentence ("Beleg") showing the collocation inflected in real
 * use. A wrong pick teaches a third time: the bank's own trap warning
 * names the error to avoid ("Nicht ‚Kritik machen‘ – immer üben.").
 *
 * Honesty rules (all enforced here, not just documented):
 * - The first tap locks: `selected` is set only once, so later taps
 *   change nothing — the chip stays clickable (so the lock is
 *   observable in tests and by assistive tech) but the tap is ignored
 *   once a choice is made. No re-tap, no timer, no points, no percentage.
 * - The choice writes nothing to SRS and shows no score. The
 *   `VisualMemoryCard` rating buttons below stay the ONLY SRS input.
 * - The evidence is the task's own verbatim `exampleDe` / `meaningEn` /
 *   `register`; the trap warning appears only on a wrong pick and only
 *   when the bank wrote one — nothing is invented when it is absent.
 * - "Anhören" speaks the full expression through the passed controller
 *   (`speakPhrase`) — never a fake audio state. No button at all when
 *   the controller is null; the controller's error is shown verbatim by
 *   the parent beat's existing error line, not duplicated here.
 * - State is keyed on the card id (`rememberSaveable(task.cardId)`),
 *   so flipping to the next card resets the choice.
 * - Correct / wrong is marked by border + a text label ("Richtig" /
 *   "Nicht ganz"), never by colour alone.
 *
 * `isDue` / `retrievabilityPercent` are the diagnostic controller's own
 * values for the card on stage, shown as one quiet line only when due
 * ("Fällig · Abruf 62%") — no other weakness copy is invented.
 */
@Composable
fun CollocationPartnerChoice(
    task: CollocationPartnerTask,
    audioController: HybridC1AudioController?,
    isDue: Boolean,
    retrievabilityPercent: Int,
    modifier: Modifier = Modifier
) {
    val palette = LocalVibePalette.current
    var selected by rememberSaveable(task.cardId) { mutableStateOf<String?>(null) }
    val revealed = selected != null
    val fullExpression = listOf(task.frameBefore, task.correctPartner, task.frameAfter)
        .filter { it.isNotBlank() }
        .joinToString(" ")

    DsCard(modifier = modifier.testTag("collocation_partner_choice")) {
        Text(
            text = "PARTNERWAHL",
            style = DsKickerStyle,
            color = palette.primaryAccent
        )
        if (isDue) {
            Text(
                text = "Fällig · Abruf $retrievabilityPercent%",
                style = MaterialTheme.typography.bodySmall,
                color = palette.textSecondary
            )
        }
        // The frame: large serif, the partner blanked until the choice.
        // After the reveal the blank shows the correct partner, so the
        // frame itself becomes the full expression with the partner
        // emphasised — the learner sees what they chose (or should have).
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .testTag("collocation_partner_frame"),
            horizontalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            if (task.frameBefore.isNotBlank()) {
                Text(
                    text = task.frameBefore,
                    style = DsArticleTitle,
                    color = palette.textPrimary
                )
            }
            Text(
                text = if (revealed) task.correctPartner else "___",
                style = DsArticleTitle.copy(fontWeight = FontWeight.Bold),
                color = palette.primaryAccent
            )
            if (task.frameAfter.isNotBlank()) {
                Text(
                    text = task.frameAfter,
                    style = DsArticleTitle,
                    color = palette.textPrimary
                )
            }
        }
        Column(verticalArrangement = Arrangement.spacedBy(DsSpace.sm)) {
            for (option in task.options) {
                val isCorrectOption = option == task.correctPartner
                val isChosen = option == selected
                val borderColor = when {
                    revealed && isCorrectOption -> palette.primaryAccent
                    revealed && isChosen -> palette.warningRed
                    else -> palette.borderStroke
                }
                Surface(
                    modifier = Modifier
                        .fillMaxWidth()
                        .heightIn(min = 48.dp)
                        .testTag("collocation_partner_option_$option")
                        .clickable {
                            // First tap only: later taps are ignored, so the
                            // choice locks. The chip stays clickable (see
                            // KDoc) so the lock is observable, not a dead
                            // node — tapping again changes nothing.
                            if (selected == null) selected = option
                        },
                    shape = RoundedCornerShape(DsSpace.md),
                    color = palette.elevatedSurface,
                    border = BorderStroke(1.dp, borderColor)
                ) {
                    Row(
                        modifier = Modifier.padding(
                            horizontal = DsSpace.md, vertical = DsSpace.sm
                        ),
                        horizontalArrangement = Arrangement.spacedBy(DsSpace.sm)
                    ) {
                        Text(
                            text = option,
                            style = MaterialTheme.typography.bodyMedium,
                            color = palette.textPrimary
                        )
                        if (revealed && isCorrectOption) {
                            Text(
                                text = "Richtig",
                                style = MaterialTheme.typography.labelMedium,
                                color = palette.primaryAccent
                            )
                        } else if (revealed && isChosen) {
                            Text(
                                text = "Nicht ganz",
                                style = MaterialTheme.typography.labelMedium,
                                color = palette.warningRed
                            )
                        }
                    }
                }
            }
        }
        if (revealed) {
            Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                Text(
                    text = "Beleg",
                    style = DsKickerStyle,
                    color = palette.primaryAccent
                )
                Text(
                    text = "„${task.exampleDe}“",
                    style = DsReadingBody,
                    color = palette.textPrimary,
                    modifier = Modifier.testTag("collocation_partner_evidence")
                )
                if (task.meaningEn.isNotBlank()) {
                    Text(
                        text = task.meaningEn,
                        style = MaterialTheme.typography.bodySmall,
                        color = palette.textSecondary
                    )
                }
                Row(horizontalArrangement = Arrangement.spacedBy(DsSpace.sm)) {
                    val domain = task.register
                        .substringAfter(" / ", task.register).trim()
                    if (domain.isNotBlank()) {
                        DsPill(text = domain, mood = DsMood.NEUTRAL)
                    }
                    DsPill(
                        text = "Quelle: ${task.sourceLabel}",
                        mood = DsMood.NEUTRAL
                    )
                }
                // The trap warning only on a wrong pick, and only when the
                // bank wrote one — a correct pick needs no warning, and an
                // absent warning is never invented.
                if (selected != task.correctPartner) {
                    task.trapWarning?.takeIf { it.isNotBlank() }?.let { warning ->
                        Text(
                            text = warning,
                            style = MaterialTheme.typography.bodyMedium,
                            color = palette.warningRed,
                            modifier = Modifier.testTag("collocation_partner_trap")
                        )
                    }
                }
            }
            if (audioController != null) {
                DsGhostAction(
                    text = "Anhören",
                    onClick = { audioController.speakPhrase(fullExpression) },
                    background = palette.elevatedSurface,
                    modifier = Modifier.testTag("collocation_partner_listen")
                )
            }
        }
    }
}
