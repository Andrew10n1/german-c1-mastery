package com.example.ui.components

import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.expandVertically
import androidx.compose.animation.slideInHorizontally
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.togetherWith
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowForward
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.Lock
import androidx.compose.material.icons.rounded.Lightbulb
import androidx.compose.material.icons.rounded.Replay
import androidx.compose.material3.Button
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.domain.model.ContextTrack
import com.example.domain.model.UnitVisualMotionStyle
import com.example.domain.model.UnitVisualDeck
import com.example.ui.theme.LocalVibePalette

@Composable
fun UnitVisualLearningExperience(
    deck: UnitVisualDeck,
    activeContextTrack: ContextTrack,
    accent: Color,
    onSpeakLine: (String) -> Unit,
    onVisualStoryCompleted: () -> Unit,
    onRecallCompleted: () -> Unit,
    modifier: Modifier = Modifier
) {
    val palette = LocalVibePalette.current
    val steps = deck.motionSpec.revealOrder.map(deck.steps::get)
    var revealedThrough by remember(deck.unitId) { mutableIntStateOf(0) }
    var activeStepIndex by remember(deck.unitId) { mutableIntStateOf(0) }
    var branchChoice by remember(deck.unitId, activeContextTrack) { mutableStateOf<Boolean?>(null) }
    var recallChoice by remember(deck.unitId) { mutableIntStateOf(-1) }
    val context = deck.contextTransforms[activeContextTrack]
        ?: deck.contextTransforms.values.first()

    Column(
        modifier = modifier.fillMaxWidth(),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        Surface(
            shape = RoundedCornerShape(22.dp),
            color = palette.imprintStageBg,
            border = BorderStroke(1.dp, accent.copy(alpha = 0.4f))
        ) {
            Column(
                modifier = Modifier.fillMaxWidth().padding(16.dp),
                verticalArrangement = Arrangement.spacedBy(9.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = "VISUAL STORY · ${activeStepIndex + 1}/${steps.size}",
                        style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                        color = accent
                    )
                    Text(
                        text = "${revealedThrough + 1} von ${steps.size} enthüllt",
                        style = MaterialTheme.typography.labelSmall,
                        color = palette.textSecondary
                    )
                }
                Text(
                    text = deck.modelTitle,
                    style = MaterialTheme.typography.titleLarge.copy(fontWeight = FontWeight.Bold),
                    color = palette.textPrimary
                )
                Text(
                    text = deck.visualHook,
                    style = MaterialTheme.typography.bodyMedium,
                    color = palette.textSecondary
                )
                Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    steps.indices.forEach { index ->
                        Box(
                            modifier = Modifier
                                .weight(1f)
                                .height(5.dp)
                                .clip(CircleShape)
                                .background(
                                    if (index <= revealedThrough) accent
                                    else palette.borderStroke
                                )
                        )
                    }
                }
            }
        }

        AnimatedContent(
            targetState = activeStepIndex,
            transitionSpec = {
                val duration = deck.motionSpec.revealDurationMs
                when (deck.motionSpec.style) {
                    UnitVisualMotionStyle.ORBIT -> (
                        fadeIn(tween(duration)) +
                            slideInVertically(tween(duration)) { it / 6 }
                        ) togetherWith fadeOut(tween(duration / 2))
                    UnitVisualMotionStyle.FUNNEL -> (
                        fadeIn(tween(duration)) +
                            slideInVertically(tween(duration)) { -it / 6 }
                        ) togetherWith fadeOut(tween(duration / 2))
                    else -> (
                        fadeIn(tween(duration)) +
                            slideInHorizontally(tween(duration)) { it / 8 }
                        ) togetherWith fadeOut(tween(duration / 2))
                }
            },
            label = "unitVisualConceptReveal"
        ) { visibleStepIndex ->
            val visibleStep = steps[visibleStepIndex]
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                ImprintMentalModelCanvas(
                    diagramType = deck.diagramType,
                    modelTitle = visibleStep.title,
                    visualHook = deck.visualHook,
                    nodes = visibleStep.nodes,
                    highlightIndex = deck.motionSpec.highlightSequence
                        .getOrElse(visibleStepIndex) { visibleStep.highlightIndex }
                        .coerceIn(0, 2),
                    motionSpec = deck.motionSpec,
                    accent = accent
                )
                Surface(
                    shape = RoundedCornerShape(16.dp),
                    color = accent.copy(alpha = 0.1f),
                    border = BorderStroke(1.dp, accent.copy(alpha = 0.3f))
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth().padding(13.dp),
                        horizontalArrangement = Arrangement.spacedBy(10.dp),
                        verticalAlignment = Alignment.Top
                    ) {
                        Icon(
                            Icons.Rounded.Lightbulb,
                            contentDescription = null,
                            tint = accent,
                            modifier = Modifier.size(19.dp)
                        )
                        Column(verticalArrangement = Arrangement.spacedBy(3.dp)) {
                            Text(
                                text = visibleStep.tag.uppercase(),
                                style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                                color = accent
                            )
                            Text(
                                text = visibleStep.caption,
                                style = MaterialTheme.typography.bodyMedium,
                                color = palette.textPrimary
                            )
                        }
                    }
                }
            }
        }

        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            steps.forEachIndexed { index, visibleStep ->
                val isRevealed = index <= revealedThrough
                Surface(
                    modifier = Modifier
                        .weight(1f)
                        .clip(RoundedCornerShape(14.dp))
                        .then(
                            if (isRevealed) {
                                Modifier.clickable { activeStepIndex = index }
                            } else {
                                Modifier
                            }
                        ),
                    shape = RoundedCornerShape(14.dp),
                    color = if (index == activeStepIndex) accent.copy(alpha = 0.14f)
                    else palette.cardSurface,
                    border = BorderStroke(
                        1.dp,
                        if (index == activeStepIndex) accent else palette.borderStroke
                    )
                ) {
                    Column(
                        modifier = Modifier.padding(9.dp),
                        verticalArrangement = Arrangement.spacedBy(4.dp)
                    ) {
                        if (isRevealed) {
                            Text(
                                text = visibleStep.tag,
                                style = MaterialTheme.typography.labelSmall,
                                color = accent
                            )
                            Text(
                                text = visibleStep.title,
                                style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.SemiBold),
                                color = palette.textPrimary,
                                maxLines = 2,
                                overflow = TextOverflow.Ellipsis
                            )
                        } else {
                            Icon(
                                Icons.Rounded.Lock,
                                contentDescription = "Noch nicht enthüllt",
                                tint = palette.textSecondary,
                                modifier = Modifier.size(16.dp)
                            )
                            Text(
                                text = "Nächster Schritt",
                                style = MaterialTheme.typography.labelSmall,
                                color = palette.textSecondary
                            )
                        }
                    }
                }
            }
        }

        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            OutlinedButton(
                onClick = { if (activeStepIndex > 0) activeStepIndex-- },
                enabled = activeStepIndex > 0,
                modifier = Modifier.weight(1f)
            ) {
                Text("Zurück")
            }
            Button(
                onClick = {
                    if (activeStepIndex < revealedThrough) {
                        activeStepIndex++
                    } else if (revealedThrough < steps.lastIndex) {
                        val nextStep = revealedThrough + 1
                        revealedThrough = nextStep
                        activeStepIndex = revealedThrough
                        if (nextStep == steps.lastIndex) onVisualStoryCompleted()
                    }
                },
                enabled = activeStepIndex < revealedThrough || revealedThrough < steps.lastIndex,
                modifier = Modifier.weight(1.4f)
            ) {
                Text(
                    when {
                        activeStepIndex < revealedThrough -> "Nächste Idee"
                        revealedThrough < steps.lastIndex -> "Nächste Idee enthüllen"
                        else -> "Alle Ideen enthüllt"
                    }
                )
                if (activeStepIndex < revealedThrough || revealedThrough < steps.lastIndex) {
                    Spacer(Modifier.width(6.dp))
                    Icon(Icons.AutoMirrored.Rounded.ArrowForward, contentDescription = null)
                }
            }
        }

        IllustratedBranchCard(
            deck = deck,
            contextTrack = activeContextTrack,
            avoidLabel = context.avoidLabel,
            avoidPhrase = context.avoidPhrase,
            targetPhrase = context.c1Phrase,
            selectedTarget = branchChoice,
            onSpeakLine = onSpeakLine,
            onChoose = { branchChoice = it }
        )

        AnimatedVisibility(
            visible = revealedThrough == steps.lastIndex,
            enter = fadeIn() + expandVertically()
        ) {
            VisualRecallCard(
                deck = deck,
                selectedIndex = recallChoice,
                onSelect = { index ->
                    if (index == -1) {
                        recallChoice = -1
                    } else if (recallChoice == -1) {
                        recallChoice = index
                        if (index == deck.microCheck.correctIndex) onRecallCompleted()
                    }
                }
            )
        }
    }
}

@Composable
private fun IllustratedBranchCard(
    deck: UnitVisualDeck,
    contextTrack: ContextTrack,
    avoidLabel: String,
    avoidPhrase: String,
    targetPhrase: String,
    selectedTarget: Boolean?,
    onSpeakLine: (String) -> Unit,
    onChoose: (Boolean) -> Unit
) {
    val palette = LocalVibePalette.current
    Surface(
        shape = RoundedCornerShape(22.dp),
        color = palette.cardSurface,
        border = BorderStroke(1.dp, palette.borderStroke)
    ) {
        Column(verticalArrangement = Arrangement.spacedBy(0.dp)) {
            Box(
                modifier = Modifier.fillMaxWidth().height(160.dp)
            ) {
                Image(
                    painter = painterResource(contextTrack.artworkRes),
                    contentDescription = contextTrack.titleDe,
                    contentScale = ContentScale.Crop,
                    modifier = Modifier.fillMaxSize()
                )
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .background(
                            Brush.verticalGradient(
                                listOf(Color.Transparent, palette.dockSurface.copy(alpha = 0.95f))
                            )
                        )
                )
                Column(
                    modifier = Modifier.align(Alignment.BottomStart).padding(14.dp),
                    verticalArrangement = Arrangement.spacedBy(3.dp)
                ) {
                    Text(
                        text = "${contextTrack.shortLabel.uppercase()} · ${deck.contextTransforms[contextTrack]?.sceneLabel.orEmpty()}",
                        style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                        color = palette.primaryAccent
                    )
                    Text(
                        text = "Welche Formulierung passt zu dieser Situation?",
                        style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                        color = Color.White
                    )
                }
            }
            Column(
                modifier = Modifier.padding(14.dp),
                verticalArrangement = Arrangement.spacedBy(9.dp)
            ) {
                BranchOption(
                    label = avoidLabel,
                    phrase = avoidPhrase,
                    selected = selectedTarget == false,
                    isTarget = false,
                    onClick = {
                        onChoose(false)
                        onSpeakLine(avoidPhrase)
                    }
                )
                BranchOption(
                    label = "C1-Transfer",
                    phrase = targetPhrase,
                    selected = selectedTarget == true,
                    isTarget = true,
                    onClick = {
                        onChoose(true)
                        onSpeakLine(targetPhrase)
                    }
                )
                if (selectedTarget != null) {
                    Surface(
                        shape = RoundedCornerShape(12.dp),
                        color = if (selectedTarget) palette.tertiaryAccent.copy(alpha = 0.12f)
                        else palette.errorColor.copy(alpha = 0.1f)
                    ) {
                        Text(
                            text = if (selectedTarget) {
                                "Gute Wahl. ${deck.contextTransforms[contextTrack]?.grammarHint.orEmpty()}"
                            } else {
                                "$avoidLabel. Vergleiche die zweite Route und achte darauf, wie sie den Ton oder die Präzision verändert."
                            },
                            style = MaterialTheme.typography.bodySmall,
                            color = palette.textPrimary,
                            modifier = Modifier.padding(11.dp)
                        )
                    }
                }
                Text(
                    text = "GLEICHE IDEE · VIER KONTEXTE",
                    style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                    color = palette.textSecondary
                )
                ContextContrastMap(deck = deck, selectedTrack = contextTrack)
            }
        }
    }
}

@Composable
private fun BranchOption(
    label: String,
    phrase: String,
    selected: Boolean,
    isTarget: Boolean,
    onClick: () -> Unit
) {
    val palette = LocalVibePalette.current
    val tint = if (isTarget) palette.tertiaryAccent else palette.errorColor
    Surface(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(14.dp))
            .clickable(onClick = onClick),
        shape = RoundedCornerShape(14.dp),
        color = if (selected) tint.copy(alpha = 0.14f) else palette.elevatedSurface,
        border = BorderStroke(
            if (selected) 1.5.dp else 1.dp,
            if (selected) tint else palette.borderStroke
        )
    ) {
        Column(
            modifier = Modifier.padding(11.dp),
            verticalArrangement = Arrangement.spacedBy(3.dp)
        ) {
            Text(
                text = label,
                style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                color = tint
            )
            Text(
                text = phrase,
                style = MaterialTheme.typography.bodyMedium.copy(fontWeight = FontWeight.Medium),
                color = palette.textPrimary
            )
        }
    }
}

@Composable
private fun ContextContrastMap(
    deck: UnitVisualDeck,
    selectedTrack: ContextTrack
) {
    val palette = LocalVibePalette.current
    Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
        ContextTrack.entries.forEach { track ->
            val pair = deck.contextTransforms[track] ?: return@forEach
            val selected = track == selectedTrack
            Surface(
                shape = RoundedCornerShape(12.dp),
                color = if (selected) palette.primaryAccent.copy(alpha = 0.1f)
                else palette.elevatedSurface,
                border = BorderStroke(
                    1.dp,
                    if (selected) palette.primaryAccent.copy(alpha = 0.55f)
                    else palette.borderStroke
                )
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth().padding(10.dp),
                    horizontalArrangement = Arrangement.spacedBy(9.dp),
                    verticalAlignment = Alignment.Top
                ) {
                    Box(
                        modifier = Modifier
                            .padding(top = 5.dp)
                            .size(7.dp)
                            .clip(CircleShape)
                            .background(if (selected) palette.primaryAccent else palette.textSecondary)
                    )
                    Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                        Text(
                            text = track.shortLabel,
                            style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                            color = if (selected) palette.primaryAccent else palette.textSecondary
                        )
                        Text(
                            text = pair.c1Phrase,
                            style = MaterialTheme.typography.bodySmall,
                            color = palette.textPrimary
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun VisualRecallCard(
    deck: UnitVisualDeck,
    selectedIndex: Int,
    onSelect: (Int) -> Unit
) {
    val palette = LocalVibePalette.current
    Surface(
        shape = RoundedCornerShape(22.dp),
        color = palette.imprintStageBg,
        border = BorderStroke(1.5.dp, palette.primaryAccent.copy(alpha = 0.45f))
    ) {
        Column(
            modifier = Modifier.padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Icon(Icons.Rounded.Replay, contentDescription = null, tint = palette.primaryAccent)
                Text(
                    text = "ERINNERE DICH OHNE HINZUSEHEN",
                    style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                    color = palette.primaryAccent
                )
            }
            Text(
                text = deck.microCheck.prompt,
                style = MaterialTheme.typography.titleSmall,
                color = palette.textPrimary
            )
            deck.microCheck.options.forEachIndexed { index, option ->
                val isAnswer = index == deck.microCheck.correctIndex
                val isSelected = index == selectedIndex
                val tint = when {
                    selectedIndex == -1 -> palette.borderStroke
                    isAnswer -> palette.tertiaryAccent
                    isSelected -> palette.errorColor
                    else -> palette.borderStroke
                }
                Surface(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(12.dp))
                        .clickable(enabled = selectedIndex == -1) { onSelect(index) },
                    shape = RoundedCornerShape(12.dp),
                    color = if (selectedIndex != -1 && isAnswer) palette.tertiaryAccent.copy(alpha = 0.14f)
                    else if (isSelected) palette.errorColor.copy(alpha = 0.12f)
                    else palette.elevatedSurface,
                    border = BorderStroke(1.dp, tint)
                ) {
                    Text(
                        text = option,
                        style = MaterialTheme.typography.bodySmall,
                        color = palette.textPrimary,
                        modifier = Modifier.padding(12.dp)
                    )
                }
            }
            if (selectedIndex != -1) {
                Text(
                    text = deck.microCheck.explanation,
                    style = MaterialTheme.typography.bodySmall,
                    color = if (selectedIndex == deck.microCheck.correctIndex) palette.tertiaryAccent
                    else palette.textSecondary
                )
                if (selectedIndex != deck.microCheck.correctIndex) {
                    OutlinedButton(onClick = { onSelect(-1) }) {
                        Text("Noch einmal versuchen")
                    }
                } else {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        Icon(
                            Icons.Rounded.CheckCircle,
                            contentDescription = null,
                            tint = palette.tertiaryAccent,
                            modifier = Modifier.size(18.dp)
                        )
                        Text(
                            text = "Erinnerung bestätigt",
                            style = MaterialTheme.typography.labelMedium,
                            color = palette.tertiaryAccent
                        )
                    }
                }
            }
        }
    }
}
