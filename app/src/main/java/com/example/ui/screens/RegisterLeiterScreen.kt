package com.example.ui.screens

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.saveable.rememberSaveableStateHolder
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.LiveRegionMode
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.liveRegion
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.domain.registerladder.RegisterLadder
import com.example.domain.registerladder.RegisterLadderEntry
import com.example.domain.registerladder.RegisterLevel
import com.example.domain.registerladder.RegisterQuizItem
import com.example.ui.ds.AppButton
import com.example.ui.ds.AppButtonStyle
import com.example.ui.ds.DaylightColors
import com.example.ui.ds.DaylightLabel
import com.example.ui.ds.DaylightPlaces
import com.example.ui.ds.GlassPanel
import com.example.ui.ds.Immersive
import com.example.ui.ds.SonareColor
import com.example.ui.ds.daylightSerif
import com.example.ui.ds.screenHeading
import java.util.Locale

internal fun registerLevelLabel(level: RegisterLevel): String = when (level) {
    RegisterLevel.COLLOQUIAL -> "Umgangssprachlich"
    RegisterLevel.NEUTRAL -> "Neutral"
    RegisterLevel.FORMAL -> "Formell"
}

internal const val REGISTER_PAGE_SIZE = 4

/** Compare the same thought in three registers, then check a choice privately in the same room. */
@Composable
fun RegisterLeiterScreen(onBack: () -> Unit, modifier: Modifier = Modifier) {
    val questions = remember { RegisterLadder.fullSpreadEntries() }
    var quizMode by rememberSaveable { mutableStateOf(false) }
    var roundsStarted by rememberSaveable { mutableStateOf(false) }
    var index by rememberSaveable { mutableIntStateOf(0) }
    var correctCount by rememberSaveable { mutableIntStateOf(0) }
    var picked by rememberSaveable { mutableStateOf<String?>(null) }
    val entry = if (quizMode) questions.getOrNull(index) else null
    val done = quizMode && entry == null
    val item = entry?.let {
        val target = if (index == 0) RegisterLevel.FORMAL else RegisterLevel.entries[index % RegisterLevel.entries.size]
        remember(it.id, index) { requireNotNull(RegisterLadder.quizItem(it.id, target, shuffleSeed = index)) }
    }
    val chosen = picked?.takeIf { it in item?.options.orEmpty() }
    val leave = { if (quizMode) quizMode = false else onBack() }
    BackHandler(enabled = quizMode, onBack = leave)
    val compact = LocalDensity.current.fontScale > 1.2f
    val chapter = rememberSonareCinematicChapter(when {
        !quizMode -> .24f
        done -> .96f
        chosen != null -> .68f + .22f * index / questions.size.coerceAtLeast(1)
        else -> .44f + .24f * index / questions.size.coerceAtLeast(1)
    })
    val pages = rememberSaveableStateHolder()
    Box(modifier.fillMaxSize()) {
        EditorialPinnedPracticeRoom("laneh-back", leave, artwork = {
            Box(Modifier.matchParentSize().statusBarsPadding()) {
                SonareCinematicBay(chapter, if (compact) 140.dp else 226.dp, if (compact) .52f else .82f,
                    modifier = Modifier.padding(start = 14.dp, end = 14.dp, top = 42.dp),
                    photoRes = DaylightPlaces.stuttgartSchillerplatz, surfaceTag = "register-scene",
                    textLegibilityFade = if (compact) .94f else .81f)
            }
        }) {
            Box(Modifier.fillMaxSize(), contentAlignment = Alignment.TopCenter) {
                if (!quizMode) {
                    pages.SaveableStateProvider("register-shelf") {
                        RegisterShelf(questions.isNotEmpty(), when {
                            !roundsStarted -> "Quiz starten"
                            index >= questions.size -> "Quizergebnis ansehen"
                            else -> "Quiz fortsetzen"
                        }, onQuiz = { roundsStarted = true; quizMode = true })
                    }
                } else key(index) {
                    val shownIndex = index
                    val confirm: (() -> Unit)? = when {
                        done -> leave
                        item != null && chosen != null -> {
                            {
                                if (index == shownIndex && picked == chosen) {
                                    if (chosen == item.correctOption) correctCount++
                                    picked = null
                                    index++
                                }
                            }
                        }
                        else -> null
                    }
                    Column(Modifier.widthIn(max = 620.dp).fillMaxSize().testTag("register-quiz")) {
                        Column(Modifier.weight(1f).fillMaxWidth().verticalScroll(rememberScrollState())
                            .padding(start = 21.dp, end = 21.dp, top = 9.dp, bottom = 14.dp),
                            verticalArrangement = Arrangement.spacedBy(13.dp)) {
                            if (item != null) {
                                RegisterTitle("FRAGE ${index + 1} VON ${questions.size}", "Was passt?")
                                RegisterQuestion(item, chosen) { option ->
                                    if (index == shownIndex && picked == null) picked = option
                                }
                            } else {
                                RegisterTitle("QUIZ · ERGEBNIS", "Deine Runde")
                                GlassPanel {
                                    Text("$correctCount von ${questions.size} passend", style = daylightSerif(27.sp),
                                        color = SonareColor.TextPrimary, modifier = Modifier.testTag("register-quiz-total")
                                            .semantics { liveRegion = LiveRegionMode.Polite })
                                    Text("Nur dieses Quiz. Keine Niveauwertung.", style = MaterialTheme.typography.bodyMedium,
                                        color = SonareColor.TextSecondary)
                                }
                                AppButton("Neue Runde", { index = 0; correctCount = 0; picked = null },
                                    style = AppButtonStyle.Secondary, tag = "register-quiz-restart")
                            }
                            RegisterCredits()
                        }
                        if (confirm != null) {
                            Column(Modifier.fillMaxWidth().background(Immersive.Base)
                                .padding(start = 21.dp, end = 21.dp, top = 8.dp, bottom = 10.dp),
                                verticalArrangement = Arrangement.spacedBy(6.dp)) {
                                if (item != null) Text(
                                    if (chosen == item.correctOption) "Richtig." else "Passend wäre: ${item.correctOption}",
                                    style = MaterialTheme.typography.bodyMedium.copy(fontWeight = FontWeight.Bold),
                                    color = SonareColor.TextPrimary, modifier = Modifier.heightIn(max = 112.dp)
                                        .verticalScroll(rememberScrollState()).testTag("register-feedback")
                                        .semantics { liveRegion = LiveRegionMode.Polite },
                                )
                                AppButton(when {
                                    done -> "Zurück zur Leiter"
                                    index + 1 == questions.size -> "Ergebnis"
                                    else -> "Weiter"
                                }, confirm, tag = if (done) "register-quiz-done" else "register-next")
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun RegisterShelf(quizAvailable: Boolean, quizLabel: String, onQuiz: () -> Unit) {
    var visibleCount by rememberSaveable { mutableIntStateOf(REGISTER_PAGE_SIZE) }
    Column(Modifier.widthIn(max = 620.dp).fillMaxSize().verticalScroll(rememberScrollState())
        .padding(start = 21.dp, end = 21.dp, top = 9.dp, bottom = 24.dp).testTag("register-shelf"),
        verticalArrangement = Arrangement.spacedBy(14.dp)) {
        RegisterTitle("REGISTER-LEITER", "Ein Gedanke. Drei Töne.")
        Text("Locker, neutral oder formell.",
            style = MaterialTheme.typography.bodyMedium, color = SonareColor.TextSecondary)
        if (quizAvailable) AppButton(quizLabel, onQuiz, tag = "register-start-quiz")
        RegisterLadder.entries.take(visibleCount).forEach { entry -> key(entry.id) { RegisterCard(entry) } }
        if (visibleCount < RegisterLadder.entries.size) AppButton("Mehr Leitern zeigen", { visibleCount += REGISTER_PAGE_SIZE },
            style = AppButtonStyle.Secondary, tag = "register-show-more")
        RegisterCredits()
    }
}

@Composable
private fun RegisterTitle(kicker: String, title: String) {
    Text(kicker, style = DaylightLabel, color = SonareColor.AccentText)
    Text(title, style = daylightSerif(39.sp, lineHeightEm = 1.05f), color = SonareColor.TextPrimary,
        modifier = Modifier.screenHeading())
}

@Composable
private fun RegisterCard(entry: RegisterLadderEntry) {
    var contextOpen by rememberSaveable { mutableStateOf(false) }
    val fontScale = LocalDensity.current.fontScale
    GlassPanel(modifier = Modifier.testTag("register-entry-${entry.id}")) {
        Text(entry.concept.uppercase(Locale.ROOT), style = DaylightLabel, color = SonareColor.AccentText,
            modifier = Modifier.screenHeading())
        BoxWithConstraints(Modifier.fillMaxWidth()) {
            val stacked = fontScale > 1.25f || maxWidth < 340.dp
            Column(Modifier.fillMaxWidth(), verticalArrangement = Arrangement.spacedBy(9.dp)) {
                RegisterLevel.entries.forEach { level ->
                    val title = @Composable { labelModifier: Modifier ->
                        Text(registerLevelLabel(level), color = SonareColor.TextSecondary,
                            style = MaterialTheme.typography.labelLarge, modifier = labelModifier)
                    }
                    val phrase = @Composable { phraseModifier: Modifier ->
                        Text(entry.expressionFor(level), style = daylightSerif(19.sp, lineHeightEm = 1.15f),
                            color = SonareColor.TextPrimary, modifier = phraseModifier.testTag("register-phrase-${entry.id}-${level.name}"))
                    }
                    val edge = SonareColor.Accent.copy(alpha = .28f + .22f * level.ordinal)
                    Row(Modifier.fillMaxWidth().clip(RoundedCornerShape(8.dp)).background(Immersive.Surface2)
                        .padding(horizontal = 10.dp, vertical = 8.dp),
                        horizontalArrangement = Arrangement.spacedBy(9.dp), verticalAlignment = Alignment.Top) {
                        Box(Modifier.padding(top = 5.dp).width(3.dp).heightIn(min = 24.dp)
                            .clip(RoundedCornerShape(2.dp)).background(edge))
                        if (stacked) Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                            title(Modifier)
                            phrase(Modifier)
                        } else {
                            title(Modifier.weight(.42f))
                            phrase(Modifier.weight(.58f))
                        }
                    }
                }
            }
        }
        AppButton(if (contextOpen) "Gebrauch ausblenden" else "Zum Gebrauch", { contextOpen = !contextOpen },
            style = AppButtonStyle.Tertiary, tag = "register-details-${entry.id}", fullWidth = false)
        if (contextOpen) Text(entry.note, style = MaterialTheme.typography.bodyMedium, color = SonareColor.TextSecondary,
            modifier = Modifier.testTag("register-usage-${entry.id}"))
    }
}

@Composable
private fun RegisterQuestion(item: RegisterQuizItem, chosen: String?, onPick: (String) -> Unit) {
    GlassPanel {
        Text("„${item.concept}“ · ${registerLevelLabel(item.targetLevel)}?", style = daylightSerif(23.sp, lineHeightEm = 1.12f),
            color = SonareColor.TextPrimary, modifier = Modifier.screenHeading().testTag("register-question"))
        item.options.forEach { option ->
            val correct = chosen != null && option == item.correctOption
            val wrong = option == chosen && !correct
            val markColor = if (correct) SonareColor.SuccessText else SonareColor.ErrorText
            Row(Modifier.fillMaxWidth().heightIn(min = 52.dp).clip(RoundedCornerShape(12.dp))
                .background(if (correct || wrong) markColor.copy(alpha = .12f) else Immersive.Surface2)
                .clickable(enabled = chosen == null, role = Role.Button) { onPick(option) }
                .padding(horizontal = 12.dp, vertical = 9.dp).testTag("register-option-$option"),
                horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.CenterVertically) {
                Text(option, style = MaterialTheme.typography.bodyLarge, color = SonareColor.TextPrimary, modifier = Modifier.weight(1f))
                if (correct || wrong) Icon(if (correct) Icons.Rounded.Check else Icons.Rounded.Close,
                    contentDescription = if (correct) "Richtig" else "Nicht richtig", tint = markColor,
                    modifier = Modifier.size(24.dp).testTag("register-mark-$option"))
            }
        }
    }
}

@Composable
private fun RegisterCredits() {
    Text(RegisterLadder.CONTENT_REVIEW_NOTE, color = SonareColor.TextSecondary, style = MaterialTheme.typography.bodySmall,
        modifier = Modifier.testTag("register-review-note"))
    Text("Foto: Julian Herzog · CC BY 4.0", color = DaylightColors.Ivory.copy(alpha = .72f), style = MaterialTheme.typography.bodySmall)
}
